package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

final class LinkedIterableCardinality {
    private static final Map<String, String> SLOTS = Map.of("empty", "()Z", "size", "()J", "longerThan", "(J)Z", "shorterThan", "(J)Z");
    record Stream(Type element, String box, boolean nonempty) {}
    record Enumeration(Stream stream, List<Tree.Term> elements, Tree.Term tail, boolean constant) {}
    record SeparatorBindings(Set<Declaration> predicates, Set<Declaration> characterCaptures) {}

    private LinkedIterableCardinality() {}

    static void verify(LanguageRuntime runtime) {
        var rows = new String(runtime.checkedBindingEntry("checked-iterable-cardinality.tsv"), StandardCharsets.UTF_8)
                .lines().filter(row -> row.startsWith("checked\t")).map(row -> row.split("\t", -1)).toList();
        var iterable = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        var remaining = new java.util.HashSet<>(SLOTS.keySet());
        for (var row : rows) {
            var name = row[3].substring(row[3].lastIndexOf('.') + 1);
            var slot = slot(name);
            if (!remaining.remove(name) || !row[3].equals("ceylon.language::Iterable." + name)
                    || !row[4].equals(slot.owner()) || !row[5].equals(slot.member()) || !row[6].equals(slot.descriptor())
                    || iterable.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                            && method.methodType().equalsString(slot.descriptor()) && method.code().isPresent()))
                throw new IllegalStateException("Invalid checked Iterable cardinality binding " + name);
        }
        if (!remaining.isEmpty()) throw new IllegalStateException("Missing checked Iterable cardinality bindings " + remaining);
    }

    private static Slot slot(String name) {
        if (!SLOTS.containsKey(name)) return null;
        var member = name.equals("empty") || name.equals("size") ? SourceLibrarySymbols.getter(name) : name;
        return new Slot(LanguageRuntime.ITERABLE, member, SLOTS.get(name));
    }

    static Stream stream(Type raw, Unit unit) {
        return stream(raw, unit, false);
    }

    static Stream stream(Type raw, Unit unit, boolean optionalCharacter) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getIterableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var parameters = type.getTypeArgumentList();
        if (parameters.size() != 2 || !parameters.getLast().isNothing() && !parameters.getLast().isNull()) return null;
        var element = parameters.getFirst();
        var box = element.isExactly(unit.getIntegerType()) || element.isExactly(unit.getOptionalType(unit.getIntegerType()))
                ? LanguageRuntime.INTEGER : element.isExactly(unit.getCharacterType())
                    || optionalCharacter && element.isExactly(unit.getOptionalType(unit.getCharacterType())) ? LanguageRuntime.CHARACTER
                : element.isExactly(unit.getStringType()) ? LanguageRuntime.STRING : null;
        return box == null ? null : new Stream(element, box, parameters.getLast().isNothing());
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit, boolean optionalCharacter) {
        var stream = stream(raw, unit, optionalCharacter);
        if (stream == null) return null;
        var absent = stream.nonempty() ? "java.lang.Void" : LanguageRuntime.NULL_CLASS;
        return new SourceLibrarySymbols.TypeUse(LanguageRuntime.ITERABLE + "<" + stream.box() + "," + absent + ">",
                LanguageRuntime.ITERABLE, raw.asString(), Set.of(LanguageRuntime.ITERABLE, stream.box(), absent));
    }

    static boolean transport(Type actual, Type expected, Unit unit, boolean optionalCharacter) {
        var from = stream(actual, unit, optionalCharacter);
        var to = stream(expected, unit, optionalCharacter);
        return from != null && to != null && from.element().isExactly(to.element())
                && (from.nonempty() || !to.nonempty());
    }

    static Slot member(Tree.QualifiedMemberExpression access, boolean optionalCharacter) {
        if (access.getStaticMethodReference() || !(access.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var unit = access.getUnit();
        var receiver = access.getPrimary().getTypeModel();
        if (stream(receiver, unit, optionalCharacter) == null && !LinkedIterableLoops.array(receiver, unit)) return null;
        var model = access.getDeclaration();
        if (model == null) return null;
        var slot = slot(model.getName());
        var formal = slot == null ? null : unit.getIterableDeclaration().getDirectMember(model.getName(), null, false);
        return formal == null || model != formal && model.getRefinedDeclaration() != formal ? null : slot;
    }

    static boolean split(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !LinkedString.exact(member.getPrimary().getTypeModel(), call.getUnit())) return false;
        return member.getDeclaration() == call.getUnit().getStringDeclaration().getDirectMember("split", null, false);
    }

    static String stringSlice(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !LinkedString.exact(member.getPrimary().getTypeModel(), call.getUnit())) return null;
        var declaration = member.getDeclaration();
        if (declaration == null) return null;
        var name = declaration.getName();
        if (!name.equals("take") && !name.equals("skip")) return null;
        var expected = call.getUnit().getIterableDeclaration().getDirectMember(name, null, false);
        var result = stream(call.getTypeModel(), call.getUnit());
        return (declaration == expected || declaration.getRefinedDeclaration() == expected)
                && result != null && result.box().equals(LanguageRuntime.CHARACTER) && !result.nonempty() ? name : null;
    }

    static LinkedHashMap<Parameter, Tree.Expression> splitArguments(Tree.InvocationExpression call) {
        var member = (Tree.QualifiedMemberExpression) call.getPrimary();
        var function = (Function) member.getDeclaration();
        var supplied = CheckedArguments.written(call, function);
        return supplied != null && supplied.size() == 4 ? supplied : null;
    }

    static boolean immutableLocal(Value value) {
        return !value.isVariable() && !value.isTransient() && !value.isLate()
                && !value.isToplevel() && !value.isClassOrInterfaceMember();
    }

    static Callable separator(Type type, Unit unit) {
        if (type == null || type.resolveAliases().getDeclaration() != unit.getCallableDeclaration()) return null;
        var inputs = unit.getCallableArgumentTypes(type);
        return inputs.size() == 1 && inputs.getFirst().isExactly(unit.getCharacterType())
                ? LinkedIterableLoops.callback(type, unit, false) : null;
    }

    static SeparatorBindings storedSeparators(List<CheckedUnit> units) {
        var bindings = new IdentityHashMap<Declaration, Tree.Term>();
        var demands = new ArrayList<Tree.Term>();
        var scan = new Visitor() {
            @Override public void visit(Tree.AnnotationList ignored) {}
            @Override public void visit(Tree.AttributeDeclaration node) {
                var value = node.getDeclarationModel();
                var init = node.getSpecifierOrInitializerExpression();
                if (immutableLocal(value) && init instanceof Tree.SpecifierExpression
                        && !(init instanceof Tree.LazySpecifierExpression) && separator(value.getType(), node.getUnit()) != null)
                    bindings.put(value, init.getExpression());
                super.visit(node);
            }
            @Override public void visit(Tree.InvocationExpression node) {
                if (split(node)) {
                    var supplied = splitArguments(node);
                    if (supplied != null) {
                        var target = (Function) ((Tree.QualifiedMemberExpression) node.getPrimary()).getDeclaration();
                        demands.add(supplied.get(target.getFirstParameterList().getParameters().getFirst()));
                    }
                }
                super.visit(node);
            }
        };
        for (var unit : units) unit.compilationUnit().visit(scan);
        var result = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var captures = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var demand : demands) {
            var locals = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            var term = ungroup(demand);
            while (term instanceof Tree.BaseMemberExpression read && bindings.containsKey(read.getDeclaration())
                    && locals.add(read.getDeclaration())) {
                term = ungroup(bindings.get(read.getDeclaration()));
            }
            if (term instanceof Tree.FunctionArgument lambda) {
                result.addAll(locals);
                lambda.visit(new Visitor() {
                    @Override public void visit(Tree.BaseMemberExpression read) {
                        if (read.getDeclaration() instanceof Value value && immutableLocal(value)
                                && value.getType().isExactly(read.getUnit().getCharacterType()))
                            captures.add(value);
                        super.visit(read);
                    }
                });
            }
        }
        return new SeparatorBindings(result, captures);
    }

    static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term;
    }

    static Enumeration enumeration(Tree.SequenceEnumeration site) {
        var unit = site.getUnit();
        if (site.getSequencedArgument() == null) return null;
        var stream = stream(site.getTypeModel().getSupertype(unit.getIterableDeclaration()), unit);
        if (stream == null || !Set.of(LanguageRuntime.INTEGER, LanguageRuntime.CHARACTER).contains(stream.box())) return null;
        var elements = new ArrayList<Tree.Term>();
        Tree.Term tail = null;
        var arguments = site.getSequencedArgument().getPositionalArguments();
        for (var item : arguments) {
            if (item instanceof Tree.ListedArgument listed) {
                var term = listed.getExpression().getTerm();
                if (!term.getTypeModel().isSubtypeOf(stream.element())) return null;
                elements.add(term);
            } else if (item == arguments.getLast() && item instanceof Tree.SpreadArgument spread
                    && spread.getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                    && stream(read.getTypeModel(), unit) != null) {
                tail = read;
            } else return null;
        }
        if (elements.isEmpty() && tail == null) return null;
        boolean pureTail = tail == null || tail instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() instanceof Value value
                && (value.isParameter() && !value.isVariable() || immutableLocal(value));
        return new Enumeration(stream, List.copyOf(elements), tail, pureTail && elements.stream().allMatch(term ->
                term instanceof Tree.NaturalLiteral || term instanceof Tree.CharLiteral
                        || term instanceof Tree.NegativeOp sign && sign.getTerm() instanceof Tree.NaturalLiteral));
    }
}
