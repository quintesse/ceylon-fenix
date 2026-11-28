package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked callers for the three registered required initializer applications. */
final class LinkedAppliedClass {
    private static final String MODEL = "ceylon.language.meta.model";
    static final Reference CLASS = new Reference(MODEL + ".Class");
    static final Reference CLASS_MODEL = new Reference(MODEL + ".ClassModel");
    static final Reference APPLICABLE = new Reference(MODEL + ".Applicable");
    static final Reference CALLABLE = new Reference(LanguageRuntime.CALLABLE);
    static final Reference ARGUMENTS = new Reference("ceylon.language.Sequential");
    static final Reference NAMED = new Reference("ceylon.language.Iterable");
    static final Reference SINGLETON = new Reference(LanguageRuntime.SINGLETON_CLASS);

    enum Application { CHARACTER, SINGLETON_CHARACTER, SINGLETON_NOTHING }
    enum Invocation { POSITIONAL, NAMED, CALLABLE }
    record Call(Invocation invocation, Tree.Term receiver, Tree.Term argument) {}
    record Positional(List<Tree.Term> prefix, Tree.Term spread) {}

    private LinkedAppliedClass() {}

    private static Declaration model(Unit unit, String name) {
        return EntryTupleMetamodelProduct.model(unit, MODEL, name);
    }

    static Application application(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.isExactly(unit.getCharacterType())) return Application.CHARACTER;
        if (type.getDeclaration() != unit.getLanguageModuleDeclaration("Singleton") || type.getTypeArgumentList().size() != 1
                || !type.getVarianceOverrides().isEmpty()) return null;
        var element = type.getTypeArgumentList().getFirst();
        return element.isExactly(unit.getCharacterType()) ? Application.SINGLETON_CHARACTER
                : element.isNothing() ? Application.SINGLETON_NOTHING : null;
    }

    static boolean bottomTuple(Type raw) {
        return raw.resolveAliases().getTypeArgumentList().getFirst().isNothing();
    }

    private static boolean argumentType(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getTupleDeclaration() || type.getTypeArgumentList().size() != 3
                || !type.getVarianceOverrides().isEmpty() || !type.getTypeArgumentList().getLast().isExactly(unit.getEmptyType())) return false;
        var args = type.getTypeArgumentList();
        return args.getFirst().isExactly(args.get(1))
                && (args.getFirst().isNothing() || args.getFirst().isExactly(unit.getCharacterType()));
    }

    static Reference face(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        var declaration = type.getDeclaration();
        if (declaration != model(unit, "Class") && declaration != model(unit, "ClassModel")
                && declaration != model(unit, "Applicable")) return null;
        var args = type.getTypeArgumentList();
        if (args.size() != 2 || !type.getVarianceOverrides().isEmpty()) return null;
        var applied = application(args.getFirst(), unit);
        if (applied == null || !argumentType(args.getLast(), unit)) return null;
        return declaration == model(unit, "Class") ? CLASS : declaration == model(unit, "ClassModel") ? CLASS_MODEL : APPLICABLE;
    }

    static boolean closedType(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        return type.getDeclaration() == model(unit, "Type") && type.getTypeArgumentList().size() == 1
                && application(type.getTypeArgumentList().getFirst(), unit) != null && type.getVarianceOverrides().isEmpty();
    }

    static boolean classTest(Type tested, Unit unit) {
        var face = face(tested, unit);
        return CLASS.equals(face) || CLASS_MODEL.equals(face);
    }

    static Reference carrier(Type raw, Unit unit) {
        if (closedType(raw, unit)) return EntryTupleMetamodelProduct.CLOSED_TYPE;
        var face = face(raw, unit);
        if (face != null) return face;
        var applied = application(raw, unit);
        if (applied == Application.SINGLETON_NOTHING) return SINGLETON;
        var sequence = characterSequence(raw, unit);
        return sequence != null ? sequence : namedCharacters(raw, unit) ? NAMED : null;
    }

    static Reference characterSequence(Type raw, Unit unit) {
        if (raw == null) return null;
        if (LinkedString.SINGLETON.equals(LinkedString.carrier(raw, unit))) return LinkedString.SINGLETON;
        if (characterTuple(raw, unit)) return LinkedTuple.TUPLE;
        return sequentialCharacters(raw, unit) ? ARGUMENTS : null;
    }

    static boolean characterTuple(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getTupleDeclaration() || !type.getVarianceOverrides().isEmpty()
                || unit.isTupleLengthUnbounded(type)) return false;
        var items = unit.getTupleElementTypes(type);
        return !items.isEmpty() && items.stream().allMatch(item -> item.isExactly(unit.getCharacterType()))
                && type.isExactly(unit.getTupleType(items, null, -1));
    }

    private static boolean sequentialCharacters(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        return type.getDeclaration() == unit.getSequentialDeclaration() && type.getTypeArgumentList().size() == 1
                && type.getTypeArgumentList().getFirst().isExactly(unit.getCharacterType()) && type.getVarianceOverrides().isEmpty();
    }

    private static boolean namedCharacters(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        return type.getDeclaration() == unit.getIterableDeclaration() && type.getTypeArgumentList().size() == 2
                && type.getTypeArgumentList().getLast().isNull() && type.getVarianceOverrides().isEmpty()
                && entry(type.getTypeArgumentList().getFirst(), unit);
    }

    private static boolean entry(Type type, Unit unit) {
        return type.getDeclaration() == unit.getEntryDeclaration() && type.getTypeArgumentList().size() == 2
                && type.getTypeArgumentList().getFirst().isExactly(unit.getStringType())
                && type.getTypeArgumentList().getLast().isExactly(unit.getCharacterType()) && type.getVarianceOverrides().isEmpty();
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit) {
        var applied = application(raw, unit);
        if (applied == Application.SINGLETON_CHARACTER || applied == Application.SINGLETON_NOTHING) {
            var element = applied == Application.SINGLETON_CHARACTER ? LanguageRuntime.CHARACTER : "java.lang.Void";
            return new SourceLibrarySymbols.TypeUse(LanguageRuntime.SINGLETON_CLASS + "<" + element + ">",
                    LanguageRuntime.SINGLETON_CLASS, raw.asString(), Set.of(LanguageRuntime.SINGLETON_CLASS, element));
        }
        var carrier = carrier(raw, unit);
        if (carrier == null) return null;
        var binary = carrier.binding();
        var suffix = carrier.equals(CLASS) || carrier.equals(CLASS_MODEL) || carrier.equals(APPLICABLE) ? "<?,?>"
                : carrier.equals(EntryTupleMetamodelProduct.CLOSED_TYPE) || carrier.equals(ARGUMENTS) ? "<?>"
                : carrier.equals(LinkedTuple.TUPLE) ? "<?,?,?>" : "<?,?>";
        return new SourceLibrarySymbols.TypeUse(binary + suffix, binary, raw.asString(), Set.of(binary));
    }

    static boolean importable(Declaration declaration, Unit unit) {
        return declaration != null && Set.of("Class", "ClassModel", "Applicable").contains(declaration.getName())
                && declaration == model(unit, declaration.getName());
    }

    static boolean standalone(String binding) {
        return CLASS.binding().equals(binding) || CLASS_MODEL.binding().equals(binding) || APPLICABLE.binding().equals(binding)
                || CALLABLE.binding().equals(binding);
    }

    static boolean typeMethod(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        var receiver = member.getPrimary().getTypeModel();
        var target = member.getDeclaration();
        return target != null && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && target.getContainer() == model(unit, "Type")
                && Set.of("typeOf", "exactly", "supertypeOf", "subtypeOf", "union", "intersection").contains(target.getName())
                && (closedType(receiver, unit) || classTest(receiver, unit));
    }

    static boolean widens(Kind from, Kind to) {
        if (ARGUMENTS.equals(to) && (LinkedTuple.TUPLE.equals(from) || LinkedString.SINGLETON.equals(from)
                || LinkedEmptySequence.EMPTY.equals(from))) return true;
        if (CLASS.equals(from) && (CLASS_MODEL.equals(to) || APPLICABLE.equals(to))) return true;
        return (CLASS.equals(from) || CLASS_MODEL.equals(from)) && (to.equals(EntryTupleMetamodelProduct.CLOSED_TYPE)
                || to.equals(LinkedMapItems.GENERIC) || to.equals(new Reference(MODEL + ".Model"))
                || to.equals(new Reference(MODEL + ".Declared")));
    }

    static LinkedTypeParameterMaps.Member member(Tree.QualifiedMemberExpression site) {
        var receiver = site.getPrimary().getTypeModel();
        var unit = site.getUnit();
        if (!classTest(receiver, unit) || site.getStaticMethodReference() || !(site.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var declaration = site.getDeclaration();
        var name = declaration.getName();
        if (receiver.getDeclaration().getMember(name, null, false) != declaration) return null;
        if (declaration.getContainer() == model(unit, "Generic"))
            return new LinkedTypeParameterMaps.Member(LinkedMapItems.GENERIC.binding(), SourceLibrarySymbols.getter(name), 0);
        if (name.equals("declaration") && declaration.getContainer() == model(unit, "ClassModel"))
            return new LinkedTypeParameterMaps.Member(CLASS_MODEL.binding(), "getDeclaration", 0);
        if (name.equals("container") && declaration.getContainer() == model(unit, "Model"))
            return new LinkedTypeParameterMaps.Member(MODEL + ".Model", "getContainer", 0);
        return null;
    }

    static Call call(Tree.InvocationExpression call) {
        var unit = call.getUnit();
        var primary = call.getPrimary();
        var positional = call.getPositionalArgumentList();
        if (positional == null) return null;
        var items = positional.getPositionalArguments();
        var argument = items.size() == 1 && items.getFirst() instanceof Tree.ListedArgument single
                ? single.getExpression().getTerm() : null;
        if (primary instanceof Tree.QualifiedMemberExpression access && !access.getStaticMethodReference()
                && access.getMemberOperator() instanceof Tree.MemberOp) {
            var face = face(access.getPrimary().getTypeModel(), unit);
            if (!CLASS.equals(face) && !APPLICABLE.equals(face)) return null;
            var target = access.getDeclaration();
            var applicable = model(unit, "Applicable");
            if (target == ((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) applicable).getDirectMember("apply", null, false))
                return new Call(Invocation.POSITIONAL, access.getPrimary(), argument);
            if (argument != null && target == ((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) applicable).getDirectMember("namedApply", null, false))
                return new Call(Invocation.NAMED, access.getPrimary(), argument);
        }
        if (argument != null && CLASS.equals(face(primary.getTypeModel(), unit))
                && argument.getTypeModel().isExactly(unit.getCharacterType()))
            return new Call(Invocation.CALLABLE, primary, argument);
        return null;
    }

    static Positional positional(Tree.InvocationExpression call) {
        var prefix = new ArrayList<Tree.Term>();
        var unit = call.getUnit();
        var items = call.getPositionalArgumentList().getPositionalArguments();
        for (var item : items) {
            if (item instanceof Tree.ListedArgument listed) {
                var term = core(listed.getExpression().getTerm());
                if (!term.getTypeModel().isExactly(unit.getCharacterType()) && !term.getTypeModel().isSubtypeOf(unit.getNullType())
                        && characterSequence(term.getTypeModel(), unit) == null
                        && listed(term, Invocation.POSITIONAL, unit) == null) return null;
                prefix.add(term);
            } else if (item == items.getLast() && item instanceof Tree.SpreadArgument spread) {
                var term = core(spread.getExpression().getTerm());
                var literal = listed(term, Invocation.POSITIONAL, unit);
                if (literal != null) {
                    prefix.addAll(literal);
                    break;
                }
                return characterSequence(term.getTypeModel(), unit) != null ? new Positional(List.copyOf(prefix), term) : null;
            } else return null;
        }
        return new Positional(List.copyOf(prefix), null);
    }

    private static Tree.Term core(Tree.Term term) {
        while (term instanceof Tree.Expression nested) term = nested.getTerm();
        return term;
    }

    static List<Tree.Term> listed(Tree.Term term, Invocation mode, Unit unit) {
        if (!(term instanceof Tree.Tuple tuple)) return null;
        var items = tuple.getSequencedArgument() == null ? List.<Tree.PositionalArgument>of()
                : tuple.getSequencedArgument().getPositionalArguments();
        if (!items.stream().allMatch(Tree.ListedArgument.class::isInstance)) return null;
        var values = items.stream().map(item -> ((Tree.ListedArgument) item).getExpression().getTerm()).toList();
        if (mode == Invocation.NAMED && values.size() > 2) return null;
        return values.stream().allMatch(value -> mode == Invocation.NAMED
                ? value instanceof Tree.EntryOp && entry(value.getTypeModel(), unit)
                : value.getTypeModel().isExactly(unit.getCharacterType())) ? values : null;
    }
}
