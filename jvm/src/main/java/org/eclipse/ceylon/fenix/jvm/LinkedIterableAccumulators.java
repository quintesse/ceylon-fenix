package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import static org.eclipse.ceylon.fenix.jvm.IterableAccumulatorProduct.Operation;

/** Typechecked caller selection for the registered accumulator boundary. */
final class LinkedIterableAccumulators {
    private static final String CALLBACK = "$iterableAccumulatorCallback";
    static final Reference COMPARISON = new Reference(LanguageRuntime.COMPARISON);

    record Call(Operation operation, Tree.QualifiedMemberExpression member, Function method,
                LinkedIterableNested.Shape shape, Type result, Map<Parameter, Tree.Expression> supplied) {
        boolean tupleMax() { return operation == Operation.MAX && LinkedIterablePredicates.tuple(member.getPrimary().getTypeModel()); }
    }

    static Call call(Tree.InvocationExpression syntax) {
        if (!(syntax.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || !(member.getDeclaration() instanceof Function method)) return null;
        var unit = syntax.getUnit();
        Operation operation = null;
        for (var slot : Operation.values()) {
            if (method.getName().equals(slot.source) && method.refines(unit.getIterableDeclaration().getDirectMember(slot.source, null, false))) {
                operation = slot;
                break;
            }
        }
        if (operation == null) return null;
        var shape = LinkedIterableNested.receiver(member.getPrimary().getTypeModel(), unit);
        if (shape == null || LinkedSummary.carrier(shape.element(), unit, true) == null) return null;
        var written = CheckedArguments.written(syntax, method);
        var args = member.getTarget().getTypeArgumentList();
        if (written == null || written.size() != (operation == Operation.MAX ? 1 : 2)
                || args.size() != (operation == Operation.MAX ? 0 : 1)) return null;
        var result = operation == Operation.MAX ? syntax.getTypeModel() : args.getFirst();
        if (LinkedSummary.carrier(result, unit, true) == null) return null;
        return new Call(operation, member, method, shape, result, written);
    }

    static Callable callback(Type raw, Unit unit, boolean publicBox) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var operands = unit.getCallableArgumentTypes(type);
        if (operands.size() != 2 || !unit.getCallableTuple(type).isExactly(unit.getTupleType(operands, null, -1))) return null;
        var left = LinkedSummary.carrier(operands.getFirst(), unit, publicBox);
        var right = LinkedSummary.carrier(operands.getLast(), unit, publicBox);
        var output = unit.getCallableReturnType(type);
        var comparison = (org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) unit.getLanguageModuleDeclaration("Comparison");
        if (output.isNothing() || !output.isSubtypeOf(comparison.getType())) return LinkedSummary.callback(type, unit, publicBox);
        return left == null || right == null ? null : new Callable(CALLBACK, new Logical(COMPARISON, List.of()),
                List.of(new Logical(left, List.of()), new Logical(right, List.of())));
    }

    static boolean callback(Kind kind) { return kind instanceof Callable callable && CALLBACK.equals(callable.binding()); }

    static boolean callableCarrier(Kind kind) { return callback(kind) || LinkedSummary.callback(kind); }

    static boolean compatibleCarrier(Kind actual, Kind expected) {
        return callableCarrier(actual) && callableCarrier(expected)
                && LinkedCallable.javaResult(actual).equals(LinkedCallable.javaResult(expected));
    }

    static boolean comparison(Kind kind) {
        return COMPARISON.equals(kind) || kind instanceof Reference reference
                && java.util.Set.of("ceylon.language.smaller_", "ceylon.language.equal_", "ceylon.language.larger_").contains(reference.binding());
    }

    static void verify(LanguageRuntime runtime) {
        var owner = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        for (var operation : Operation.values()) {
            var slot = operation.boundary();
            if (owner.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                    && method.methodType().equalsString(slot.descriptor()) && method.flags().has(AccessFlag.STATIC)
                    && method.code().isPresent())) throw new IllegalStateException("Missing checked Iterable accumulator slot " + slot);
        }
    }
}
