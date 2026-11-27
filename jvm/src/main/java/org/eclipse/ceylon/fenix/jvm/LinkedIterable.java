package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Checked transport for source-library Iterable and its separately projected slots. */
final class LinkedIterable {
    static final ScalarIr.Reference INTEGER = new ScalarIr.Reference(LanguageRuntime.ITERABLE,
            List.of(ScalarIr.Kind.INTEGER));
    static final ScalarIr.Reference OPTIONAL = new ScalarIr.Reference(LanguageRuntime.ITERABLE,
            List.of(LinkedSingleton.OPTIONAL_ELEMENT));

    static final ScalarIr.Reference FLOAT = new ScalarIr.Reference(LanguageRuntime.ITERABLE,
            List.of(ScalarIr.Kind.FLOAT));

    static final ScalarIr.Reference INTEGER_NONEMPTY = new ScalarIr.Reference(LanguageRuntime.ITERABLE,
            List.of(ScalarIr.Kind.INTEGER, ScalarIr.Kind.BOTTOM));
    static final ScalarIr.Reference FLOAT_NONEMPTY = new ScalarIr.Reference(LanguageRuntime.ITERABLE,
            List.of(ScalarIr.Kind.FLOAT, ScalarIr.Kind.BOTTOM));
    static final String MAPPED_ABSENCE = "$mappedAbsentType$";

    final Interface owner;
    final Function map;
    final Function collect;
    final boolean collectDefault;
    final Function iterator;

    final boolean floatSource;

    final boolean floatNonempty;
    final boolean integerNonempty;

    LinkedIterable(Interface owner, boolean floatSource, boolean floatNonempty, boolean collectDefault, boolean integerNonempty) {
        this.owner = owner;
        this.collectDefault = collectDefault;
        collect = (Function) owner.getDirectMember("collect", null, false);
        this.floatSource = floatSource;
        this.floatNonempty = floatNonempty;
        this.integerNonempty = integerNonempty;
        map = (Function) owner.getDirectMember("map", null, false);
        iterator = (Function) owner.getDirectMember("iterator", null, false);
    }

    static boolean projected(ScalarIr.Kind kind) {
        return integerTransport(kind) || floatTransport(kind) || INTEGER_NONEMPTY.equals(kind);
    }

    static boolean floatTransport(ScalarIr.Kind kind) {
        return FLOAT.equals(kind) || FLOAT_NONEMPTY.equals(kind);
    }

    static boolean integerTransport(ScalarIr.Kind kind) {
        return INTEGER.equals(kind) || OPTIONAL.equals(kind);
    }

    ScalarIr.Reference carrier(Type input) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (type.getDeclaration() != owner || !type.getVarianceOverrides().isEmpty()) return null;
        var unit = owner.getUnit();
        var arguments = type.getTypeArgumentList();
        if (arguments.size() != 2) return null;
        var element = arguments.getFirst();
        var absent = arguments.getLast();
        if (integerNonempty && absent.isNothing() && element.isExactly(unit.getIntegerType())) return INTEGER_NONEMPTY;
        if (floatNonempty && absent.isNothing() && element.isExactly(unit.getFloatType())) return FLOAT_NONEMPTY;
        if (!absent.isExactly(unit.getNullType())) return null;
        if (element.isExactly(unit.getIntegerType())) return INTEGER;
        if (floatSource && element.isExactly(unit.getFloatType())) return FLOAT;
        return element.isExactly(unit.getOptionalType(unit.getIntegerType())) ? OPTIONAL : null;
    }

    ScalarIr.Reference sourceProducer(Type input) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (!(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class producer)
                || producer.getSatisfiedTypes().size() != 1) return null;
        return carrier(producer.getSatisfiedTypes().getFirst());
    }

    boolean slot(Tree.StaticMemberOrTypeExpression member, Function slot) {
        if (member.getDeclaration() != slot) return false;
        return switch (member) {
            case Tree.QualifiedMemberExpression qualified -> !qualified.getStaticMethodReference()
                    && qualified.getMemberOperator() instanceof Tree.MemberOp;
            case Tree.BaseMemberExpression base -> slot == map && sourceProducer(receiverType(base)) != null;
            default -> false;
        };
    }

    Type receiverType(Tree.StaticMemberOrTypeExpression member) {
        if (member instanceof Tree.QualifiedMemberExpression qualified) return qualified.getPrimary().getTypeModel();
        var enclosing = ModelUtil.getContainingClassOrInterface(member.getScope());
        return enclosing == null ? null : enclosing.getType();
    }

    boolean inheritsCollectOnSelf(Tree.StaticMemberOrTypeExpression member) {
        // Source-library classes are emitted final. Select their own inherited bodies on self.
        if (!(member instanceof Tree.BaseMemberExpression)
                && !(member instanceof Tree.QualifiedMemberExpression qualified
                        && qualified.getPrimary() instanceof Tree.This && slot(member, collect))) return false;
        var receiver = receiverType(member);
        if (!integerTransport(sourceProducer(receiver))) return false;
        var producer = receiver.getDeclaration();
        return producer.getMember("collect", null, false) == collect && producer.getMember("map", null, false) == map;
    }

    boolean nullableIntegerCollect(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member) {
        var target = member.getTarget();
        var unit = owner.getUnit();
        var result = unit.getOptionalType(unit.getIntegerType());
        return target != null && target.getTypeArgumentList().size() == 1
                && target.getTypeArgumentList().getFirst().isExactly(result)
                && call.getTypeModel().isSubtypeOf(unit.getSequentialType(result));
    }

    boolean integerMap(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member) {
        var target = member.getTarget();
        return INTEGER.equals(carrier(call.getTypeModel())) && target != null && target.getTypeArgumentList().size() == 1
                && target.getTypeArgumentList().getFirst().isExactly(owner.getUnit().getIntegerType());
    }
}
