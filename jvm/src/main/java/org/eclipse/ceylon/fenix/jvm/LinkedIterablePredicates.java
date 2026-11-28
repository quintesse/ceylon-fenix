package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Exact checked callers of the registered predicate-stream slots. */
final class LinkedIterablePredicates {
    static final Reference SEQUENCE = new Reference(LanguageRuntime.SEQUENTIAL);

    record Call(Tree.QualifiedMemberExpression member, IterablePredicateProduct.Operation operation, Type element) {}

    static Map<IterablePredicateProduct.Operation, CheckedOrderingRuntimeProduct.Slot> slots(LanguageRuntime runtime) {
        if (!runtime.hasIterablePredicates()) return Map.of();
        var owners = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        var record = new String(runtime.checkedBindingEntry("checked-iterable-predicate-streams.tsv"), StandardCharsets.UTF_8);
        var slots = new EnumMap<IterablePredicateProduct.Operation, CheckedOrderingRuntimeProduct.Slot>(IterablePredicateProduct.Operation.class);
        for (var operation : IterablePredicateProduct.Operation.values()) {
            var body = operation.body();
            var boundary = operation.checked();
            var slot = operation.slot(LanguageRuntime.ITERABLE);
            var row = "\t" + body.owner() + "\t" + body.member() + "\t" + body.descriptor() + "\t";
            var checkedRow = "\t" + boundary.owner() + "\t" + boundary.member() + "\t" + boundary.descriptor() + "\t";
            if (record.lines().noneMatch(line -> line.startsWith("body-entry\t") && line.contains(row))
                    || record.lines().noneMatch(line -> line.startsWith("checked-boundary\t") && line.contains(checkedRow))
                    || java.util.stream.Stream.of(slot, body, boundary).anyMatch(entry -> owners.methods().stream().noneMatch(method ->
                            method.methodName().equalsString(entry.member()) && method.methodType().equalsString(entry.descriptor())
                            && method.code().isPresent())))
                throw new IllegalStateException("Missing authenticated Iterable predicate slot " + slot);
            slots.put(operation, boundary);
        }
        return Map.copyOf(slots);
    }

    static Call call(Tree.InvocationExpression site) {
        return site.getPrimary() instanceof Tree.QualifiedMemberExpression member ? member(member) : null;
    }

    static Call member(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getDeclaration() == null) return null;
        var unit = member.getUnit();
        var type = member.getPrimary().getTypeModel();
        if (type == null) return null;
        type = type.resolveAliases();
        if (!LinkedString.exact(type, unit) && !tuple(type) && LinkedSearchableList.array(type, unit) == null
                && LinkedIterableCardinality.stream(type, unit, true) == null) return null;
        var view = type.getSupertype(unit.getIterableDeclaration());
        if (view == null) return null;
        var element = view.getTypeArgumentList().getFirst();
        if (elementBox(element, unit) == null) return null;
        var declaration = member.getDeclaration();
        for (var operation : IterablePredicateProduct.Operation.values()) {
            var formal = unit.getIterableDeclaration().getDirectMember(operation.method, null, false);
            if (declaration == formal || declaration.getRefinedDeclaration() == formal && type.getDeclaration().getMember(operation.method, null, false) == declaration)
                return new Call(member, operation, element);
        }
        return null;
    }

    static boolean tuple(Type type) { return LinkedTuple.TUPLE.equals(LinkedTuple.carrier(type)); }

    static boolean sequence(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        return type.getDeclaration() == unit.getSequentialDeclaration() && type.getTypeArgumentList().size() == 1
                && type.getVarianceOverrides().isEmpty() && elementBox(type.getTypeArgumentList().getFirst(), unit) != null;
    }

    static SourceLibrarySymbols.TypeUse sequenceSignature(Type raw, Unit unit) {
        if (!sequence(raw, unit)) return null;
        var box = elementBox(raw.resolveAliases().getTypeArgumentList().getFirst(), unit);
        return new SourceLibrarySymbols.TypeUse(LanguageRuntime.SEQUENTIAL + "<? extends " + box + ">", LanguageRuntime.SEQUENTIAL,
                raw.asString(), Set.of(LanguageRuntime.SEQUENTIAL, box));
    }

    static String sequenceProperty(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !sequence(member.getPrimary().getTypeModel(), member.getUnit()) || member.getDeclaration() == null) return null;
        var name = member.getDeclaration().getName();
        return Set.of("size", "empty", "first").contains(name) ? name : null;
    }

    static Callable callback(Type raw, Unit unit) {
        if (raw == null || raw.resolveAliases().getDeclaration() != unit.getCallableDeclaration()
                || !unit.getCallableReturnType(raw).isExactly(unit.getBooleanType())) return null;
        var args = unit.getCallableArgumentTypes(raw);
        if (args.size() != 1) return null;
        var selected = LinkedIterableLoops.callback(raw, unit, false);
        return selected != null && selected.parameters().size() == 1 ? selected : null;
    }

    static boolean exactCallback(Type raw, Type element, Unit unit) {
        return callback(raw, unit) != null && unit.getCallableArgumentTypes(raw).getFirst().isExactly(element);
    }

    static boolean callback(Kind kind) {
        return kind instanceof Callable callable && LinkedIterableLoops.callback(callable)
                && callable.result().carrier() == Kind.BOOLEAN && callable.parameters().size() == 1;
    }

    static String elementBox(Type element, Unit unit) {
        if (element.isExactly(unit.getIntegerType()) || element.isExactly(unit.getOptionalType(unit.getIntegerType())))
            return LanguageRuntime.INTEGER;
        if (element.isExactly(unit.getCharacterType())) return LanguageRuntime.CHARACTER;
        return null;
    }

    private LinkedIterablePredicates() {}
}

