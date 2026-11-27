package org.eclipse.ceylon.fenix.jvm;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

final class LinkedKeyViews {
    static final Reference SET = new Reference(KeyViewsRuntimeProduct.SET);
    static final Reference CATEGORY = new Reference(KeyViewsRuntimeProduct.CATEGORY);
    record Calls(Slot map, Slot correspondence, Slot full, Slot omitted, Slot identity) {}
    enum Member {
        CONTAINS("contains", 1), ANY("containsAny", 1), EVERY("containsEvery", 1),
        SIZE("getSize", 0), EMPTY("getEmpty", 0), CLONE("$clone", 0), HASH("getHash", 0),
        SUBSET("subset", 1), SUPERSET("superset", 1), EQUALS("equals", 1);

        final String javaName;
        final int arity;

        Member(String javaName, int arity) {
            this.javaName = javaName;
            this.arity = arity;
        }
    }

    static Calls calls(LanguageRuntime runtime) {
        if (!runtime.hasKeyViews()) return null;
        var rows = new String(runtime.checkedBindingEntry(KeyViewsRuntimeProduct.BINDINGS), StandardCharsets.UTF_8).lines()
                .skip(1).map(row -> row.split("\t", -1)).toList();
        return new Calls(bind(runtime, rows, "checked-refinement", SummaryRuntimeProduct.MAP, "Map.keys", KeyViewsRuntimeProduct.MAP_KEYS_DESC, false),
                bind(runtime, rows, "checked-default", KeyViewsRuntimeProduct.CORRESPONDENCE_SOURCE, "Correspondence.keys",
                        KeyViewsRuntimeProduct.CORRESPONDENCE_KEYS_DESC, false),
                bind(runtime, rows, "checked-static", KeyViewsRuntimeProduct.SET_SOURCE, "set", KeyViewsRuntimeProduct.FACTORY, true),
                bind(runtime, rows, "omitted-chooser", KeyViewsRuntimeProduct.SET_SOURCE, "set", KeyViewsRuntimeProduct.OMITTED, true),
                bind(runtime, rows, "checked-static", KeyViewsRuntimeProduct.IDENTITY_SOURCE, "identity", KeyViewsRuntimeProduct.IDENTITY_DESC, true));
    }

    private static Slot bind(LanguageRuntime runtime, List<String[]> rows, String role, String source, String declaration,
                             String descriptor, boolean isStatic) {
        return LinkedSummary.binding(runtime, rows, role, source, "ceylon.language::" + declaration, descriptor, isStatic);
    }

    static Reference face(Type original, Unit unit) {
        var type = original.resolveAliases();
        var owner = type.getDeclaration();
        if (!type.getVarianceOverrides().isEmpty() || type.getTypeArgumentList().size() != 1
                || LinkedMapRuntime.box(type.getTypeArgumentList().getFirst(), unit) == null) return null;
        if (owner == unit.getLanguageModuleDeclaration("Set")) return SET;
        return owner == unit.getCategoryDeclaration() ? CATEGORY : null;
    }

    static boolean widens(ScalarIr.Kind actual, ScalarIr.Kind expected) {
        return actual.equals(SET) && (expected.equals(CATEGORY) || expected.equals(LinkedMapRuntime.COLLECTION)
                    || expected.equals(LinkedMapRuntime.ITERABLE))
                || actual.equals(LinkedMapRuntime.MAP) && expected.equals(LinkedMapRuntime.CORRESPONDENCE)
                || (actual.equals(LinkedMapRuntime.MAP) || actual.equals(LinkedMapRuntime.COLLECTION))
                    && (expected.equals(CATEGORY) || expected.equals(LinkedMapRuntime.ITERABLE));
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var face = face(type, unit);
        if (face == null) return null;
        var parameter = LinkedMapRuntime.box(type.resolveAliases().getTypeArgumentList().getFirst(), unit);
        var variance = face == SET ? "? extends " : "? super ";
        return new SourceLibrarySymbols.TypeUse(face.binding() + "<" + variance + parameter + ">",
                face.binding(), type.asString(), Set.of(face.binding(), parameter));
    }

    static boolean factory(Tree.InvocationExpression call) {
        return names(call, "set");
    }

    static boolean publicIdentity(Tree.InvocationExpression call) {
        if (!names(call, "identity")) return false;
        var argument = CheckedArguments.single(call);
        return argument != null && publicIdentityType(call.getTypeModel(), call.getUnit())
                && publicIdentityType(argument.getTypeModel(), call.getUnit());
    }

    private static boolean publicIdentityType(Type type, Unit unit) {
        var model = type.resolveAliases();
        if (EntryTupleMetamodelProduct.component(model, unit) != null) return true;
        return identityFace(model, unit) != null && model.getTypeArgumentList().stream()
                .allMatch(argument -> argument.isObject() || argument.isAnything() || publicIdentityType(argument, unit));
    }

    static Reference identityFace(Type type, Unit unit) {
        var view = face(type, unit);
        return view != null ? view : LinkedMapRuntime.face(type, unit);
    }

    static boolean optionalInteger(Type type, Unit unit) {
        return type.isExactly(unit.getOptionalType(unit.getIntegerType()));
    }

    static boolean optionalIdentity(Tree.Term expression) {
        while (expression instanceof Tree.Expression grouped) expression = grouped.getTerm();
        return expression instanceof Tree.InvocationExpression call
                && optionalInteger(call.getTypeModel(), call.getUnit()) && publicIdentity(call);
    }

    static boolean optionalIdentityMethod(Tree.AnyMethod method) {
        class UsesIdentity extends Visitor {
            boolean found;

            @Override public void visit(Tree.InvocationExpression call) {
                if (optionalIdentity(call)) found = true;
                else if (!found) super.visit(call);
            }
        }
        var search = new UsesIdentity();
        method.visit(search);
        return search.found;
    }

    private static boolean names(Tree.InvocationExpression call, String name) {
        return call.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == call.getUnit().getLanguageModuleDeclaration(name);
    }

    static Member member(Tree.QualifiedMemberExpression access) {
        var type = access.getPrimary().getTypeModel().resolveAliases();
        var face = face(type, access.getUnit());
        if (face == null || access.getStaticMethodReference() || !(access.getMemberOperator() instanceof Tree.MemberOp)
                || !(type.getDeclaration() instanceof ClassOrInterface owner)) return null;
        var declaration = access.getDeclaration();
        var name = declaration.getName();
        if (owner.getMember(name, null, false) != declaration) return null;
        return switch (name) {
            case "contains" -> Member.CONTAINS;
            case "containsAny" -> Member.ANY;
            case "containsEvery" -> Member.EVERY;
            case "size" -> face == SET ? Member.SIZE : null;
            case "empty" -> face == SET ? Member.EMPTY : null;
            case "clone" -> face == SET ? Member.CLONE : null;
            case "subset" -> face == SET ? Member.SUBSET : null;
            case "superset" -> face == SET ? Member.SUPERSET : null;
            case "equals" -> face == SET ? Member.EQUALS : null;
            case "hash" -> face == SET ? Member.HASH : null;
            default -> null;
        };
    }
}
