package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import static org.eclipse.ceylon.fenix.jvm.IterableTableProduct.Operation;

final class LinkedIterableTables {
    private static final Reference SEQUENCE = new Reference(LanguageRuntime.SEQUENCE);

    record Call(Operation operation, Tree.QualifiedMemberExpression member, LinkedIterableNested.Shape shape,
                Type applied, Map<Parameter, Tree.Expression> supplied) {}
    record Mapping(Tree.QualifiedMemberExpression member, Type result, Map<Parameter, Tree.Expression> supplied) {}

    private LinkedIterableTables() {}

    static Call property(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null || !member.getDeclaration().refines(
                        unit.getIterableDeclaration().getDirectMember(Operation.DISTINCT.source, null, false))) return null;
        var shape = receiver(member);
        return shape == null ? null : new Call(Operation.DISTINCT, member, shape, null, Map.of());
    }

    static Call call(Tree.InvocationExpression syntax) {
        if (!(syntax.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || !(member.getDeclaration() instanceof Function method)) return null;
        var unit = syntax.getUnit();
        var iterable = unit.getIterableDeclaration();
        var op = method.refines(iterable.getDirectMember(Operation.TABULATE.source, null, false)) ? Operation.TABULATE
                : method.refines(iterable.getDirectMember(Operation.GROUP.source, null, false)) ? Operation.GROUP : null;
        if (op == null) return null;
        var shape = receiver(member);
        var args = member.getTarget().getTypeArgumentList();
        var written = CheckedArguments.written(syntax, method);
        if (shape == null || args.size() != 1 || written == null || written.size() != 1
                || LinkedSummary.carrier(args.getFirst(), unit, true) == null) return null;
        return new Call(op, member, shape, args.getFirst(), written);
    }

    static Mapping mapping(Tree.InvocationExpression syntax) {
        if (!(syntax.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || !(member.getDeclaration() instanceof Function method)) return null;
        var unit = syntax.getUnit();
        if (!method.refines(unit.getMapDeclaration().getDirectMember("mapItems", null, false))
                || LinkedMapRuntime.face(member.getPrimary().getTypeModel(), unit) != LinkedMapRuntime.MAP) return null;
        var written = CheckedArguments.written(syntax, method);
        var args = member.getTarget().getTypeArgumentList();
        if (written == null || written.size() != 1 || args.size() != 1 || LinkedSummary.carrier(args.getFirst(), unit, true) == null)
            return null;
        return new Mapping(member, args.getFirst(), written);
    }

    private static LinkedIterableNested.Shape receiver(Tree.QualifiedMemberExpression member) {
        var type = member.getPrimary().getTypeModel();
        var unit = member.getUnit();
        if (type == null) return null;
        var shape = LinkedIterableNested.receiver(type, unit);
        if (shape == null && EntryTupleMetamodelProduct.pair(type, unit))
            shape = LinkedIterableNested.stream(type.getSupertype(unit.getIterableDeclaration()), unit);
        return shape != null && LinkedIterableNested.element(shape.element(), member.getUnit()) != null ? shape : null;
    }

    static Type sequenceElement(Type original, Unit unit) {
        var type = original.resolveAliases();
        return type.getDeclaration() == unit.getSequenceDeclaration() && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().size() == 1 && LinkedIterableNested.element(type.getTypeArgumentList().getFirst(), unit) != null
                ? type.getTypeArgumentList().getFirst() : null;
    }

    static Kind sequence(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (sequenceElement(type, unit) != null) return SEQUENCE;
        return type.isUnion() && unit.getNullType().isSubtypeOf(type) && sequenceElement(unit.getDefiniteType(type), unit) != null
                ? new OptionalReference(SEQUENCE) : null;
    }

    static boolean groupMap(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getMapDeclaration() || !type.getVarianceOverrides().isEmpty()) return false;
        var args = type.getTypeArgumentList();
        return args.size() == 2 && !args.getFirst().isNothing() && args.getFirst().isSubtypeOf(unit.getObjectType())
                && LinkedMapRuntime.box(args.getFirst(), unit) != null && sequenceElement(args.getLast(), unit) != null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit) {
        if (groupMap(raw, unit)) {
            var args = raw.resolveAliases().getTypeArgumentList();
            var key = LinkedMapRuntime.box(args.getFirst(), unit);
            var item = signature(args.getLast(), unit);
            var references = new java.util.HashSet<>(item.references());
            references.add(LinkedMapRuntime.MAP.binding());
            references.add(key);
            return new SourceLibrarySymbols.TypeUse(LinkedMapRuntime.MAP.binding() + "<? extends " + key + ",? extends "
                    + item.javaName() + ">", LinkedMapRuntime.MAP.binding(), raw.asString(), references);
        }
        if (sequence(raw, unit) == null) return null;
        var element = sequenceElement(unit.getDefiniteType(raw), unit);
        var box = LinkedIterableViews.elementBinding(element, unit);
        if (box == null) box = "java.lang.Object";
        return new SourceLibrarySymbols.TypeUse(LanguageRuntime.SEQUENCE + "<? extends " + box + ">", LanguageRuntime.SEQUENCE,
                raw.asString(), Set.of(LanguageRuntime.SEQUENCE, box));
    }

    static String sequenceProperty(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || sequenceElement(member.getPrimary().getTypeModel(), member.getUnit()) == null || member.getDeclaration() == null) return null;
        var name = member.getDeclaration().getName();
        return Set.of("first", "size").contains(name) ? name : null;
    }

    static boolean optionalSequenceTest(Tree.Condition condition) {
        return condition instanceof Tree.ExistsCondition exists && !exists.getNot()
                && exists.getVariable() instanceof Tree.Variable variable && variable.getSpecifierExpression() != null
                && sequence(variable.getSpecifierExpression().getExpression().getTypeModel(), variable.getUnit()) instanceof OptionalReference;
    }

    static boolean sequenceIndex(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element element
                && element.getExpression().getTypeModel().isExactly(index.getUnit().getIntegerType())
                && sequenceElement(index.getPrimary().getTypeModel(), index.getUnit()) != null;
    }

    static void verify(LanguageRuntime runtime) {
        var host = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        var map = ClassFile.of().parse(runtime.checkedClassEntry(LinkedMapRuntime.MAP.binding()));
        var record = new String(runtime.checkedBindingEntry("checked-iterable-tables.tsv"), java.nio.charset.StandardCharsets.UTF_8);
        for (var op : Operation.values()) check(host, record, op.boundary(), true);
        check(map, record, CheckedMappedItemsBody.MAP_ITEMS, false);
    }

    private static void check(java.lang.classfile.ClassModel model, String record, CheckedOrderingRuntimeProduct.Slot slot, boolean isStatic) {
        var marker = "\t" + slot.owner() + "\t" + slot.member() + "\t" + slot.descriptor() + "\t";
        if (record.lines().noneMatch(row -> row.contains(marker)) || model.methods().stream()
                .noneMatch(method -> method.methodName().equalsString(slot.member()) && method.methodType().equalsString(slot.descriptor())
                        && method.flags().has(AccessFlag.STATIC) == isStatic && method.flags().has(AccessFlag.PUBLIC) && method.code().isPresent()))
            throw new IllegalStateException("Missing authenticated Iterable table slot " + slot);
    }
}
