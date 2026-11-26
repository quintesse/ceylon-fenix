package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Closed Float collection calls and source-list satisfaction. */
final class LinkedFloatIndex {
    static final Reference LIST = new Reference(LanguageRuntime.LIST, List.of(Kind.FLOAT));
    enum Slot { LIST_INDEX, ITERABLE_INDEX, SIZE, REST }

    private LinkedFloatIndex() {}

    static boolean list(Type source, Unit unit) {
        if (source == null) return false;
        var type = source.resolveAliases();
        return type.getDeclaration() == unit.getListDeclaration() && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().size() == 1 && type.getTypeArgumentList().getFirst().isExactly(unit.getFloatType());
    }

    static boolean implementation(Declaration declaration) {
        if (!(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class model)) return false;
        return model.getTypeParameters().isEmpty() && model.getSatisfiedTypes().size() == 1
                && model.getExtendedType().getDeclaration() == model.getUnit().getObjectDeclaration()
                && list(model.getSatisfiedTypes().getFirst(), model.getUnit());
    }

    static boolean receiver(Type type, Unit unit) {
        return type != null && (list(type, unit) || implementation(type.resolveAliases().getDeclaration()));
    }

    static boolean explicitObject(Tree.ClassDefinition syntax) {
        var extended = syntax.getExtendedType();
        if (extended == null || !implementation(syntax.getDeclarationModel())) return false;
        var call = extended.getInvocationExpression();
        return call != null && call.getPrimary() instanceof Tree.ExtendedTypeExpression base
                && base.getDeclaration() == syntax.getUnit().getObjectDeclaration()
                && call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null
                && call.getPositionalArgumentList().getPositionalArguments().isEmpty();
    }

    static String refinementOwner(Declaration declaration) {
        if (!declaration.isActual() || !(declaration.getContainer() instanceof ClassOrInterface owner)
                || !switch (declaration.getName()) {
                    case "size", "rest", "getFromFirst", "lastIndex", "iterator" -> true;
                    default -> false;
                } || !implementation(owner)) return null;
        var unit = declaration.getUnit();
        return switch (declaration.getName()) {
            case "size", "rest", "getFromFirst", "lastIndex" ->
                    refines(declaration, unit.getListDeclaration()) ? LanguageRuntime.LIST : null;
            case "iterator" -> refines(declaration, unit.getListDeclaration())
                    || refines(declaration, unit.getIterableDeclaration()) ? LanguageRuntime.ITERABLE : null;
            default -> null;
        };
    }

    private static boolean refines(Declaration declaration, ClassOrInterface owner) {
        var slot = owner.getMember(declaration.getName(), null, false);
        return slot != null && declaration.getRefinedDeclaration() == slot.getRefinedDeclaration();
    }

    static Slot slot(Tree.QualifiedMemberExpression access) {
        if (access.getStaticMethodReference() || !(access.getMemberOperator() instanceof Tree.MemberOp)
                || access.getDeclaration() == null) return null;
        var unit = access.getUnit();
        var declaration = access.getDeclaration();
        var name = declaration.getName();
        if (!name.equals("getFromFirst") && !name.equals("size") && !name.equals("rest")) return null;
        var input = access.getPrimary().getTypeModel();
        if (input == null) return null;
        var type = input.resolveAliases();
        if (receiver(type, unit)) {
            var list = unit.getListDeclaration();
            if (declaration == list.getDirectMember("getFromFirst", null, false)) return Slot.LIST_INDEX;
            if (declaration == list.getDirectMember("rest", null, false)) return Slot.REST;
            if (declaration == list.getDirectMember("size", null, false)) return Slot.SIZE;
        }
        if (!name.equals("getFromFirst")) return null;
        var iterable = unit.getIterableDeclaration();
        var checked = type.getSupertype(iterable);
        if (checked != null && declaration == iterable.getDirectMember("getFromFirst", null, false)
                && checked.getVarianceOverrides().isEmpty() && checked.getTypeArgumentList().size() == 2
                && checked.getTypeArgumentList().getFirst().isExactly(unit.getFloatType())
                && (checked.getTypeArgumentList().getLast().isNothing()
                    || checked.getTypeArgumentList().getLast().isExactly(unit.getNullType()))) return Slot.ITERABLE_INDEX;
        return null;
    }
}
