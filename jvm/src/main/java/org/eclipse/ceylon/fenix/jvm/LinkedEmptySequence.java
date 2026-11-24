package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked uses of the public shared-empty projection, separate from private sequence lowering. */
final class LinkedEmptySequence {
    static final ScalarIr.Reference LIST = new ScalarIr.Reference(LanguageRuntime.LIST);
    static final ScalarIr.Reference SEQUENTIAL = new ScalarIr.Reference(LanguageRuntime.SEQUENTIAL);
    static final ScalarIr.Reference EMPTY = new ScalarIr.Reference(LanguageRuntime.EMPTY);
    static final ScalarIr.Reference CURSOR = new ScalarIr.Reference(LanguageRuntime.ITERATOR);

    private LinkedEmptySequence() {}

    static ScalarIr.Reference carrier(Type input) {
        if (input == null) return null;
        var type = input.resolveAliases();
        var declaration = type.getDeclaration();
        if (declaration == null || declaration.getUnit() == null) return null;
        var unit = declaration.getUnit();
        if (declaration == unit.getEmptyDeclaration()
                || declaration == ((Value) unit.getLanguageModuleDeclaration("empty")).getType().getDeclaration()) return EMPTY;
        if (declaration == ((Value) unit.getLanguageModuleDeclaration("emptyIterator")).getType().getDeclaration()) return CURSOR;
        if (!type.getVarianceOverrides().isEmpty() || type.getTypeArgumentList().size() != 1
                || !type.getTypeArgumentList().getFirst().isNothing()) return null;
        if (declaration == unit.getSequentialDeclaration()) return SEQUENTIAL;
        if (declaration == unit.getListDeclaration()) return LIST;
        if (declaration == unit.getIteratorDeclaration()) return CURSOR;
        return null;
    }

    static boolean sequence(ScalarIr.Kind kind) {
        return EMPTY.equals(kind) || SEQUENTIAL.equals(kind) || LIST.equals(kind);
    }

    static boolean widens(ScalarIr.Kind source, ScalarIr.Kind target) {
        return sequence(source) && (LIST.equals(target) || EMPTY.equals(source) && SEQUENTIAL.equals(target));
    }

    static String singleton(Declaration declaration, Unit unit) {
        if (declaration == unit.getLanguageModuleDeclaration("empty")) return LanguageRuntime.EMPTY_SINGLETON;
        if (declaration == unit.getLanguageModuleDeclaration("emptyIterator")) return LanguageRuntime.EMPTY_ITERATOR;
        return null;
    }

    static boolean languageOwner(Declaration declaration, Unit unit) {
        return declaration == unit.getEmptyDeclaration() || declaration == unit.getSequentialDeclaration()
                || declaration == unit.getListDeclaration() || singleton(declaration, unit) != null;
    }

    static Slot slot(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var receiver = carrier(member.getPrimary().getTypeModel());
        if (receiver == null) return null;
        var declaration = member.getDeclaration();
        if (declaration == null) return null;
        var unit = member.getUnit();
        for (var slot : Slot.values()) {
            var name = slot.name;
            if (CURSOR.equals(receiver)) {
                if (slot == Slot.NEXT && declaration.getRefinedDeclaration()
                        == unit.getIteratorDeclaration().getDirectMember(name, null, false))
                    return slot;
            } else if (slot != Slot.NEXT && slot != Slot.FIRST && (declaration == unit.getListDeclaration().getDirectMember(name, null, false)
                    || declaration == unit.getSequentialDeclaration().getDirectMember(name, null, false)
                    || declaration == unit.getEmptyDeclaration().getDirectMember(name, null, false))) {
                return slot;
            }
        }
        return null;
    }

    static boolean indexed(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element
                && sequence(carrier(index.getPrimary().getTypeModel()));
    }

    static boolean exactEmptyRest(Tree.StaticMemberOrTypeExpression source) {
        return source instanceof Tree.QualifiedMemberExpression member
                && slot(member) == Slot.REST && EMPTY.equals(carrier(member.getPrimary().getTypeModel()))
                && EMPTY.equals(carrier(member.getTypeModel()));
    }

    static boolean literal(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return EMPTY.equals(carrier(term.getTypeModel())) && (term instanceof Tree.Tuple
                || term instanceof Tree.BaseMemberExpression member
                    && LanguageRuntime.EMPTY_SINGLETON.equals(singleton(member.getDeclaration(), member.getUnit())));
    }

    static boolean emptyTest(Type input, Type tested) {
        if (!sequence(carrier(input))) return false;
        var type = tested.resolveAliases();
        return type.getDeclaration() == type.getDeclaration().getUnit().getEmptyDeclaration();
    }

    enum Slot {
        SIZE("size", "getSize"), REST("rest", "getRest"), INDEXED("getFromFirst", "getFromFirst"),
        GET("get", "get"), ITERATOR("iterator", "iterator"), NEXT("next", "next"), FIRST("first", "getFirst");

        final String name;
        final String method;

        Slot(String name, String method) {
            this.name = name;
            this.method = method;
        }
    }
}
