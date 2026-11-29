package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.IterableNestedProduct.Operation;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

final class LinkedIterableNested {
    private static final String CALLBACK = "$nestedIterableCallback";

    record Call(Tree.QualifiedMemberExpression member, Operation operation, Type element, Type absence) {}
    record Shape(Type element, Type absence) {}

    static void verify(LanguageRuntime runtime) {
        var slots = java.util.Arrays.stream(Operation.values()).map(Operation::checked).toList();
        var iterable = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        var expand = ClassFile.of().parse(runtime.checkedClassEntry(IterableNestedProduct.EXPAND));
        for (var slot : slots) verifySlot(iterable, slot);
        verifySlot(iterable, IterableNestedProduct.CHECKED_CONTAINS);
        verifySlot(expand, IterableNestedProduct.EXPAND_SLOT);
    }

    private static void verifySlot(java.lang.classfile.ClassModel model, CheckedOrderingRuntimeProduct.Slot slot) {
        if (model.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                && method.methodType().equalsString(slot.descriptor()) && method.flags().has(AccessFlag.STATIC)
                && method.code().isPresent())) throw new IllegalStateException("Missing checked nested Iterable slot " + slot);
    }

    static Call call(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.QualifiedMemberExpression member ? resolve(member, false) : null;
    }

    static Call property(Tree.QualifiedMemberExpression member) { return resolve(member, true); }

    private static Call resolve(Tree.QualifiedMemberExpression member, boolean property) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null) return null;
        var unit = member.getUnit();
        var shape = receiver(member.getPrimary().getTypeModel(), unit);
        if (shape == null) return null;
        for (var operation : Operation.values()) {
            if ((operation == Operation.CYCLED) == property
                    && refines(member.getDeclaration(), unit.getIterableDeclaration().getDirectMember(operation.source, null, false)))
                return new Call(member, operation, shape.element(), shape.absence());
        }
        return null;
    }

    static boolean expand(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == call.getUnit().getLanguageModuleDeclaration("expand")
                && stream(call.getTypeModel(), call.getUnit()) != null;
    }

    static boolean contains(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null) return false;
        var unit = member.getUnit();
        var root = unit.getIterableDeclaration().getDirectMember("contains", null, false);
        return receiver(member.getPrimary().getTypeModel(), unit) != null
                && refines(member.getDeclaration(), root);
    }

    static Shape receiver(Type type, Unit unit) {
        if (type == null) return null;
        var shape = stream(type, unit);
        if (shape != null) return shape;
        if (LinkedString.exact(type, unit) || LinkedSearchableList.array(type, unit) != null || LinkedIterablePredicates.tuple(type))
            return stream(type.getSupertype(unit.getIterableDeclaration()), unit);
        if (type.resolveAliases().isUnion() && type.resolveAliases().getCaseTypes().stream().anyMatch(arm -> emptyStream(arm, unit))) {
            var projected = stream(type.getSupertype(unit.getIterableDeclaration()), unit);
            if (projected != null && projected.absence().isNull() && type.resolveAliases().getCaseTypes().stream()
                    .allMatch(arm -> emptyStream(arm, unit) || sameElement(arm, projected, unit))) return projected;
        }
        return null;
    }

    private static boolean sameElement(Type type, Shape expected, Unit unit) {
        var shape = stream(type.getSupertype(unit.getIterableDeclaration()), unit);
        return shape != null && shape.element().isExactly(expected.element());
    }

    private static boolean emptyStream(Type type, Unit unit) {
        if (type.isEmpty()) return true;
        var shape = stream(type, unit);
        return shape != null && shape.element().isNothing() && shape.absence().isNull();
    }

    static Shape stream(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getIterableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var args = type.getTypeArgumentList();
        return args.size() == 2 && (args.getLast().isNull() || args.getLast().isNothing())
                && element(args.getFirst(), unit) != null ? new Shape(args.getFirst(), args.getLast()) : null;
    }

    static Shape streamResult(Type raw, Unit unit) {
        return raw != null && raw.resolveAliases().isUnion() ? receiver(raw, unit) : stream(raw, unit);
    }

    static String element(Type type, Unit unit) {
        var simple = LinkedIterableViews.elementBinding(type, unit);
        if (simple != null) return simple;
        if (type.isNull()) return "java.lang.Object";
        if (type.isNothing()) return "java.lang.Void";
        var tuple = type.resolveAliases();
        if (tuple.getDeclaration() == unit.getTupleDeclaration() && uninhabitedPair(tuple, unit))
            return LanguageRuntime.TUPLE + "<?,?,?>";
        var nested = stream(type, unit);
        return nested == null ? null : java(nested, unit);
    }

    private static boolean uninhabitedPair(Type tuple, Unit unit) {
        var parts = tuple.getTypeArgumentList();
        if (parts.size() != 3) return false;
        var tail = parts.getLast().resolveAliases();
        if (tail.getDeclaration() != unit.getTupleDeclaration() || tail.getTypeArgumentList().size() != 3) return false;
        var tailParts = tail.getTypeArgumentList();
        return (parts.get(1).isNothing() || tailParts.get(1).isNothing()) && tailParts.getLast().isEmpty();
    }

    static String measure(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null || stream(member.getPrimary().getTypeModel(), member.getUnit()) == null) return null;
        var name = member.getDeclaration().getName();
        return Set.of("size", "empty").contains(name)
                && refines(member.getDeclaration(), member.getUnit().getIterableDeclaration().getDirectMember(name, null, false)) ? name : null;
    }

    private static String java(Shape shape, Unit unit) {
        return LanguageRuntime.ITERABLE + "<" + element(shape.element(), unit) + ","
                + (shape.absence().isNothing() ? "java.lang.Void" : LanguageRuntime.NULL_CLASS) + ">";
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var shape = streamResult(type, unit);
        if (shape == null) return null;
        return new SourceLibrarySymbols.TypeUse(java(shape, unit), LanguageRuntime.ITERABLE, type.asString(), Set.of(LanguageRuntime.ITERABLE));
    }

    static boolean transport(Type actual, Type expected, Unit unit) {
        if (actual == null) return false;
        var target = streamResult(expected, unit);
        if (target == null || !actual.isSubtypeOf(expected)) return false;
        if (actual.isEmpty()) return target.absence().isNull();
        var source = receiver(actual, unit);
        return source != null && (source.element().isExactly(target.element()) || source.element().isNothing());
    }

    static Callable callback(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var result = unit.getCallableReturnType(type);
        var args = unit.getCallableArgumentTypes(type);
        if (receiver(result, unit) == null || args.size() != 1
                || !unit.getCallableTuple(type).isExactly(unit.getTupleType(args, null, -1))) return null;
        var input = args.getFirst();
        Kind kind = input.isExactly(unit.getIntegerType()) ? Kind.INTEGER
                : input.isExactly(unit.getOptionalType(unit.getIntegerType())) ? new OptionalValue(Kind.INTEGER, true)
                : input.isExactly(unit.getCharacterType()) ? Kind.CHARACTER
                : input.isExactly(unit.getStringType()) ? Kind.STRING : null;
        return kind == null ? null : new Callable(CALLBACK, new Logical(LinkedIterableLoops.STREAM, List.of()),
                List.of(new Logical(kind, List.of())));
    }

    static boolean callback(Kind kind) { return kind instanceof Callable callable && callable.binding().equals(CALLBACK); }

    static boolean localCollector(Declaration declaration) {
        return declaration instanceof Function function && !function.isToplevel() && !function.isClassOrInterfaceMember()
                && function.getTypeParameters().isEmpty() && function.getParameterLists().size() == 1
                && callback(function.getTypedReference().getFullType(), function.getUnit()) != null;
    }

    static boolean empty(Tree.Term raw) {
        var term = raw;
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        if (LinkedEmptySequence.literal(term)) return true;
        return term instanceof Tree.SequenceEnumeration listing && (listing.getSequencedArgument() == null
                || listing.getSequencedArgument().getPositionalArguments().isEmpty());
    }

    static boolean conditional(Tree.IfExpression expression) {
        var unit = expression.getUnit();
        var expected = receiver(expression.getTypeModel(), unit);
        if (expected == null) return false;
        var yes = expression.getIfClause().getExpression();
        var no = expression.getElseClause().getExpression();
        return arm(yes, expected, unit) && arm(no, expected, unit)
                && yes.getTypeModel().isSubtypeOf(expression.getTypeModel()) && no.getTypeModel().isSubtypeOf(expression.getTypeModel());
    }

    private static boolean arm(Tree.Term branch, Shape target, Unit unit) {
        if (empty(branch)) return target.absence().isNull();
        var projected = branch.getTypeModel().getSupertype(unit.getIterableDeclaration());
        var source = stream(projected, unit);
        return source != null && source.element().isExactly(target.element());
    }

    static LinkedIterableCardinality.Enumeration enumeration(Tree.SequenceEnumeration syntax) {
        var unit = syntax.getUnit();
        var type = syntax.getTypeModel().getSupertype(unit.getIterableDeclaration());
        var shape = stream(type, unit);
        var listing = syntax.getSequencedArgument();
        if (shape == null || stream(shape.element(), unit) == null || listing == null
                || listing.getPositionalArguments().isEmpty()) return null;
        var values = new java.util.ArrayList<Tree.Term>();
        for (var argument : listing.getPositionalArguments()) {
            if (!(argument instanceof Tree.ListedArgument supplied)) return null;
            var element = supplied.getExpression();
            if (!transport(element.getTypeModel(), shape.element(), unit)) return null;
            values.add(element);
        }
        return new LinkedIterableCardinality.Enumeration(new LinkedIterableCardinality.Stream(shape.element(),
                LanguageRuntime.ITERABLE, shape.absence().isNothing()), List.copyOf(values), null, false);
    }

    private static boolean refines(Declaration member, Declaration root) {
        for (var current = member; current != null; current = current.getRefinedDeclaration()) {
            if (current == root || current == root.getRefinedDeclaration()) return true;
            if (current == current.getRefinedDeclaration()) return false;
        }
        return false;
    }
}
