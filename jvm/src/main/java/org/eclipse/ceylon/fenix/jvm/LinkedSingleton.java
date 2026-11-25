package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked uses of the public source-defined Singleton. */
final class LinkedSingleton {
    static final ScalarIr.Reference OWNER = new ScalarIr.Reference(LanguageRuntime.SINGLETON_CLASS);
    enum Numeric {
        FLOAT(ScalarIr.Kind.FLOAT, "Float", LanguageRuntime.FLOAT, "doubleValue"),
        BYTE(ScalarIr.Kind.BYTE, "Byte", LanguageRuntime.BYTE, "byteValue");

        final ScalarIr.Kind primitive;
        final String logical;
        final ScalarIr.Reference box;
        final String read;
        final ScalarIr.Reference singleton;
        final ScalarIr.Reference cursor;
        final ScalarIr.NextResult next;

        Numeric(ScalarIr.Kind primitive, String logical, String binary, String read) {
            this.primitive = primitive;
            this.logical = logical;
            this.box = new ScalarIr.Reference(binary);
            this.read = read;
            singleton = new ScalarIr.Reference(LanguageRuntime.SINGLETON_CLASS, List.of(primitive));
            cursor = new ScalarIr.Reference(LanguageRuntime.ITERATOR, List.of(primitive));
            next = new ScalarIr.NextResult(primitive, true);
        }

        Type element(Unit unit) {
            return ((TypeDeclaration) unit.getLanguageModuleDeclaration(logical)).getType();
        }

        static Numeric forPrimitive(ScalarIr.Kind kind) {
            return kind == ScalarIr.Kind.FLOAT ? FLOAT : kind == ScalarIr.Kind.BYTE ? BYTE : null;
        }

        static Set<Numeric> admitted(LanguageRuntime runtime) {
            if (runtime == null || !runtime.hasFloatSingleton()) return Set.of();
            return runtime.hasByteSingleton() ? Set.of(FLOAT, BYTE) : Set.of(FLOAT);
        }
    }
    static final ScalarIr.OptionalValue OPTIONAL_ELEMENT = new ScalarIr.OptionalValue(ScalarIr.Kind.INTEGER);
    static final ScalarIr.Reference OPTIONAL_OWNER = optional(LanguageRuntime.SINGLETON_CLASS);
    static final ScalarIr.Reference OPTIONAL_SEQUENCE = optional(LanguageRuntime.SEQUENCE);
    static final ScalarIr.Reference OPTIONAL_SEQUENTIAL = optional(LanguageRuntime.SEQUENTIAL);
    static final ScalarIr.Reference OPTIONAL_CURSOR = optional(LanguageRuntime.ITERATOR);

    private LinkedSingleton() {}

    private static ScalarIr.Reference optional(String binding) {
        return new ScalarIr.Reference(binding, List.of(OPTIONAL_ELEMENT));
    }

    static boolean owner(Declaration declaration, Unit unit) {
        return declaration != null && declaration == unit.getLanguageModuleDeclaration("Singleton");
    }

    static boolean application(Type input) {
        return OWNER.equals(carrier(input, false));
    }

    static ScalarIr.Reference carrier(Type input, boolean optional) {
        return carrier(input, optional, Set.of());
    }

    static ScalarIr.Reference carrier(Type input, boolean optional, Set<Numeric> numeric) {
        if (input == null) return null;
        var type = input.resolveAliases();
        var declaration = type.getDeclaration();
        if (declaration == null || declaration.getUnit() == null || !type.getVarianceOverrides().isEmpty()) return null;
        var unit = declaration.getUnit();
        if (declaration != unit.getSequenceDeclaration() && declaration != unit.getSequentialDeclaration()
                && declaration != unit.getIteratorDeclaration() && !owner(declaration, unit)) return null;
        var arguments = type.getTypeArgumentList();
        if (arguments.size() != 1) return null;
        var element = arguments.getFirst();
        if (owner(declaration, unit) && element.isExactly(unit.getIntegerType())) return OWNER;
        for (var transport : numeric) if (element.isExactly(transport.element(unit))) {
            if (owner(declaration, unit)) return transport.singleton;
            if (declaration == unit.getIteratorDeclaration()) return transport.cursor;
        }
        if (!optional || !element.isExactly(unit.getOptionalType(unit.getIntegerType()))) return null;
        if (declaration == unit.getSequenceDeclaration()) return OPTIONAL_SEQUENCE;
        if (declaration == unit.getSequentialDeclaration()) return OPTIONAL_SEQUENTIAL;
        if (declaration == unit.getIteratorDeclaration()) return OPTIONAL_CURSOR;
        return OPTIONAL_OWNER;
    }

    static boolean singleton(ScalarIr.Kind kind) {
        return OWNER.equals(kind) || OPTIONAL_OWNER.equals(kind);
    }

    static Numeric numericSingleton(ScalarIr.Kind kind) {
        return Numeric.FLOAT.singleton.equals(kind) ? Numeric.FLOAT : Numeric.BYTE.singleton.equals(kind) ? Numeric.BYTE : null;
    }

    static Numeric numericCursor(ScalarIr.Kind kind) {
        return Numeric.FLOAT.cursor.equals(kind) ? Numeric.FLOAT : Numeric.BYTE.cursor.equals(kind) ? Numeric.BYTE : null;
    }

    static String numericApplications(Set<Numeric> numeric) {
        return String.join("", numeric.stream().sorted().map(transport -> " or Singleton<" + transport.logical + ">").toList());
    }

    static boolean optionalSequence(ScalarIr.Kind kind) {
        return OPTIONAL_OWNER.equals(kind) || OPTIONAL_SEQUENCE.equals(kind) || OPTIONAL_SEQUENTIAL.equals(kind);
    }

    static boolean widens(ScalarIr.Kind source, ScalarIr.Kind target) {
        if (OPTIONAL_OWNER.equals(target)) return OWNER.equals(source);
        if (OPTIONAL_SEQUENCE.equals(target))
            return singleton(source) || LinkedTuple.sequence(source);
        if (OPTIONAL_SEQUENTIAL.equals(target))
            return singleton(source) || LinkedTuple.sequence(source) || OPTIONAL_SEQUENCE.equals(source)
                    || LinkedEmptyOrSingleton.RESULT.equals(source) || LinkedEmptySequence.EMPTY.equals(source)
                    || LinkedEmptySequence.SEQUENTIAL.equals(source);
        return OPTIONAL_CURSOR.equals(target) && LinkedEmptySequence.CURSOR.equals(source);
    }

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type && owner(type.getDeclaration(), call.getUnit());
    }

    static boolean map(Tree.QualifiedMemberExpression member) {
        var owner = member.getUnit().getLanguageModuleDeclaration("Singleton");
        return owner instanceof org.eclipse.ceylon.model.typechecker.model.Class singleton
                && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && member.getDeclaration() == singleton.getDirectMember("map", null, false);
    }

    static boolean integerMap(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var unit = call.getUnit();
        var target = member.getTarget();
        return singleton(carrier(member.getPrimary().getTypeModel(), true)) && OWNER.equals(carrier(call.getTypeModel(), true))
                && target != null && target.getTypeArgumentList().size() == 1
                && target.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType());
    }

    static Type projection(Tree.MemberOrTypeExpression member) {
        var map = (Function) member.getDeclaration();
        return member.getTarget().getTypedParameter(map.getFirstParameterList().getParameters().getFirst()).getFullType();
    }

    static boolean indexed(Tree.IndexExpression index, boolean optional) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element
                && sequence(carrier(index.getPrimary().getTypeModel(), optional));
    }

    static LinkedEmptySequence.Slot slot(Tree.QualifiedMemberExpression member, boolean optional, Set<Numeric> numeric) {
        var receiver = carrier(member.getPrimary().getTypeModel(), optional, numeric);
        var cursor = numericCursor(receiver);
        var singleton = numericSingleton(receiver);
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || (!sequence(receiver) && cursor == null && singleton == null) || member.getDeclaration() == null) return null;
        var unit = member.getUnit();
        var owner = member.getPrimary().getTypeModel().resolveAliases().getDeclaration();
        var declaration = member.getDeclaration();
        if (cursor != null)
            return declaration == unit.getIteratorDeclaration().getDirectMember("next", null, false)
                    ? LinkedEmptySequence.Slot.NEXT : null;
        for (var slot : LinkedEmptySequence.Slot.values()) {
            if (singleton != null && slot != LinkedEmptySequence.Slot.FIRST && slot != LinkedEmptySequence.Slot.ITERATOR)
                continue;
            if (slot == LinkedEmptySequence.Slot.NEXT
                    || slot == LinkedEmptySequence.Slot.FIRST && OPTIONAL_SEQUENTIAL.equals(receiver)) continue;
            if (declaration == owner.getMember(slot.name, null, false)
                    || declaration == unit.getListDeclaration().getDirectMember(slot.name, null, false)) return slot;
        }
        return null;
    }

    private static boolean sequence(ScalarIr.Kind kind) {
        return OWNER.equals(kind) || optionalSequence(kind);
    }
}
