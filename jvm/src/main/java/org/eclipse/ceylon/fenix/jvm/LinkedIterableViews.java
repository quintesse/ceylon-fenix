package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.IterableViewProduct.Operation;

final class LinkedIterableViews {
    record Call(Tree.QualifiedMemberExpression member, Operation operation, Type element, Type absence) {}
    record Shape(Type element, Type absence) {}

    static Map<Operation, CheckedOrderingRuntimeProduct.Slot> slots(LanguageRuntime runtime) {
        if (!runtime.hasIterableViews()) return Map.of();
        var model = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        var record = new String(runtime.checkedBindingEntry("checked-iterable-views.tsv"), StandardCharsets.UTF_8);
        var slots = new EnumMap<Operation, CheckedOrderingRuntimeProduct.Slot>(Operation.class);
        for (var op : Operation.values()) {
            var entry = op.checked();
            var row = "\t" + entry.owner() + "\t" + entry.member() + "\t" + entry.descriptor() + "\t";
            if (record.lines().noneMatch(line -> line.startsWith("checked-boundary\t") && line.contains(row))
                    || model.methods().stream().noneMatch(method -> method.methodName().equalsString(entry.member())
                            && method.methodType().equalsString(entry.descriptor()) && method.code().isPresent()
                            && method.flags().has(AccessFlag.STATIC)))
                throw new IllegalStateException("Missing authenticated iterable view " + entry);
            slots.put(op, entry);
        }
        var defaultEntry = IterableViewProduct.OMITTED;
        var row = "\t" + defaultEntry.owner() + "\t" + defaultEntry.member() + "\t" + defaultEntry.descriptor() + "\t";
        if (record.lines().noneMatch(line -> line.startsWith("checked-boundary\t") && line.contains(row))
                || model.methods().stream().noneMatch(method -> method.methodName().equalsString(defaultEntry.member())
                        && method.methodType().equalsString(defaultEntry.descriptor()) && method.code().isPresent()
                        && method.flags().has(AccessFlag.STATIC)))
            throw new IllegalStateException("Missing authenticated omitted interpose slot " + defaultEntry);
        return Map.copyOf(slots);
    }

    static Call call(Tree.InvocationExpression call) {
        var selected = call.getPrimary() instanceof Tree.QualifiedMemberExpression member ? resolve(member) : null;
        return selected != null && (selected.operation() == Operation.BY || selected.operation() == Operation.INTERPOSE) ? selected : null;
    }

    static Call property(Tree.QualifiedMemberExpression member) {
        var selected = resolve(member);
        return selected == null || selected.operation() == Operation.BY || selected.operation() == Operation.INTERPOSE ? null : selected;
    }

    static boolean arraySlice(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null || LinkedSearchableList.array(member.getPrimary().getTypeModel(), member.getUnit()) == null)
            return false;
        var name = member.getDeclaration().getName();
        return Set.of("skip", "take").contains(name)
                && refines(member.getDeclaration(), member.getUnit().getIterableDeclaration().getDirectMember(name, null, false));
    }

    static String streamMeasure(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null || stream(member.getPrimary().getTypeModel(), member.getUnit()) == null)
            return null;
        var name = member.getDeclaration().getName();
        return Set.of("size", "empty").contains(name)
                && refines(member.getDeclaration(), member.getUnit().getIterableDeclaration().getDirectMember(name, null, false))
                ? name : null;
    }

    private static Call resolve(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null) return null;
        var type = member.getPrimary().getTypeModel();
        var unit = member.getUnit();
        if (type == null) return null;
        type = type.resolveAliases();
        if (!LinkedString.exact(type, unit) && !LinkedIterablePredicates.tuple(type)
                && LinkedSearchableList.array(type, unit) == null && stream(type, unit) == null) return null;
        var model = type.getSupertype(unit.getIterableDeclaration());
        if (model == null || model.getTypeArgumentList().size() != 2) return null;
        var args = model.getTypeArgumentList();
        if (elementBinding(args.getFirst(), unit) == null) return null;
        for (var op : Operation.values()) {
            if (refines(member.getDeclaration(), unit.getIterableDeclaration().getDirectMember(op.source, null, false)))
                return new Call(member, op, args.getFirst(), args.getLast());
        }
        return null;
    }

    static Shape stream(Type type, Unit unit) {
        if (type == null) return null;
        var exact = type.resolveAliases();
        if (exact.getDeclaration() != unit.getIterableDeclaration() || !exact.getVarianceOverrides().isEmpty()) return null;
        var args = exact.getTypeArgumentList();
        if (args.size() != 2 || !args.getLast().isNothing() && !args.getLast().isNull()
                || elementBinding(args.getFirst(), unit) == null) return null;
        return new Shape(args.getFirst(), args.getLast());
    }

    static boolean characterSource(Type type, Unit unit) {
        var shape = stream(type, unit);
        return shape != null && shape.element().isExactly(unit.getCharacterType())
                || LinkedSearchableList.CHARACTERS.equals(LinkedSearchableList.array(type, unit));
    }

    static boolean pairIndex(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element
                && EntryTupleMetamodelProduct.pair(index.getPrimary().getTypeModel(), index.getUnit());
    }

    static boolean transport(Type actual, Type expected, Unit unit) {
        if (actual == null) return false;
        var source = stream(actual.getSupertype(unit.getIterableDeclaration()), unit);
        var target = stream(expected, unit);
        return source != null && target != null && actual.isSubtypeOf(expected) && source.element().isExactly(target.element());
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var shape = stream(type, unit);
        if (shape == null) return null;
        var element = elementBinding(shape.element(), unit);
        var absent = shape.absence().isNothing() ? "java.lang.Void" : LanguageRuntime.NULL_CLASS;
        var binding = LanguageRuntime.ITERABLE;
        return new SourceLibrarySymbols.TypeUse(binding + "<" + element + "," + absent + ">",
                binding, type.asString(), Set.of(binding, absent));
    }

    static String elementBinding(Type type, Unit unit) {
        var scalar = LinkedIterablePredicates.elementBox(type, unit);
        if (scalar != null) return scalar;
        var exact = type.resolveAliases();
        if (EntryTupleMetamodelProduct.entry(exact, unit) && exact.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType())) {
            var item = elementBinding(exact.getTypeArgumentList().getLast(), unit);
            return item == null ? null : "ceylon.language.Entry<" + LanguageRuntime.INTEGER + "," + item + ">";
        }
        if (EntryTupleMetamodelProduct.pair(exact, unit)) {
            var element = elementBinding(exact.getTypeArgumentList().getFirst(), unit);
            var first = elementBinding(exact.getTypeArgumentList().get(1), unit);
            return element == null || first == null ? null : LanguageRuntime.TUPLE + "<" + element + "," + first + ",?>";
        }
        if (exact.isExactly(unit.getStringType()) || exact.isExactly(unit.getOptionalType(unit.getStringType())))
            return LanguageRuntime.STRING;
        if (exact.isUnion() && exact.getCaseTypes().stream().allMatch(arm -> arm.isExactly(unit.getIntegerType())
                || arm.isExactly(unit.getCharacterType()) || arm.isExactly(unit.getNullType()) || arm.isExactly(unit.getStringType())))
            return "java.lang.Object";
        return null;
    }

    private static boolean refines(Declaration member, Declaration formal) {
        while (member != null) {
            if (member == formal) return true;
            var next = member.getRefinedDeclaration();
            if (next == member) return false;
            member = next;
        }
        return false;
    }
}
