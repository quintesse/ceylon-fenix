package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import static org.eclipse.ceylon.fenix.jvm.IterableMaterializationProduct.*;

final class LinkedIterableMaterialization {
    static final Reference SEQUENCE = new Reference(LanguageRuntime.SEQUENCE);
    static final Reference SEQUENTIAL = new Reference("ceylon.language.Sequential");

    record Call(Tree.QualifiedMemberExpression member, Tree.Expression argument, Type element, Type absence,
                boolean text, boolean nonemptySort, boolean inPlace) {
        boolean partition() { return member.getDeclaration().getName().equals("partition"); }
        boolean binary() { return !partition(); }
        boolean array() { return LinkedSearchableList.array(member.getPrimary().getTypeModel(), member.getUnit()) != null; }
    }

    static Call call(Tree.InvocationExpression syntax) {
        if (!(syntax.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || !(member.getDeclaration() instanceof Function method)) return null;
        var unit = syntax.getUnit();
        var receiver = member.getPrimary().getTypeModel();
        var iterable = unit.getIterableDeclaration();
        var positional = CheckedArguments.written(syntax, method);
        if (receiver == null || positional == null || positional.size() != 1) return null;
        var operand = positional.values().iterator().next();
        boolean sort = method.refines(iterable.getDirectMember("sort", null, false));
        boolean partition = method.refines(iterable.getDirectMember("partition", null, false));
        boolean inPlace = LinkedSearchableList.array(receiver, unit) != null
                && method.refines(unit.getArrayDeclaration().getDirectMember("sortInPlace", null, false));
        if (!sort && !partition && !inPlace) return null;
        boolean nonemptySort = sort && method.refines(unit.getSequenceDeclaration().getDirectMember("sort", null, false));
        var checked = receiver.getSupertype(iterable);
        if (checked == null) return null;
        var args = checked.getTypeArgumentList();
        if (args.size() != 2 || !materializable(args.getFirst(), unit)
                || !args.getLast().isNull() && !args.getLast().isNothing()) return null;
        boolean text = LinkedString.exact(receiver, unit);
        if (!text && LinkedIterableNested.receiver(receiver, unit) == null && LinkedIterableTables.sequenceElement(receiver, unit) == null
                && !EntryTupleMetamodelProduct.pair(receiver, unit)) return null;
        if (partition ? !operand.getTypeModel().isExactly(unit.getIntegerType())
                : !LinkedIterableAccumulators.callback(LinkedIterableAccumulators.callback(operand.getTypeModel(), unit, true))) return null;
        return new Call(member, operand, args.getFirst(), args.getLast(), text, nonemptySort, inPlace);
    }

    private static boolean materializable(Type type, Unit unit) {
        var definite = unit.getDefiniteType(type);
        return List.of(unit.getIntegerType(), unit.getCharacterType(), unit.getStringType(), unit.getFloatType(),
                unit.getBooleanType(), ((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)
                        unit.getLanguageModuleDeclaration("Byte")).getType()).stream().anyMatch(definite::isExactly);
    }

    static Type chunk(Type type, Unit unit) {
        if (type == null) return null;
        var exact = type.resolveAliases();
        if (exact.getDeclaration() != unit.getIterableDeclaration() || !exact.getVarianceOverrides().isEmpty()) return null;
        var args = exact.getTypeArgumentList();
        return args.size() == 2 && (args.getLast().isNull() || args.getLast().isNothing())
                && LinkedIterableTables.sequenceElement(args.getFirst(), unit) != null ? args.getFirst() : null;
    }

    static Type sortedElement(Type type, Unit unit) {
        if (type == null) return null;
        var exact = type.resolveAliases();
        var applied = exact.getSupertype(unit.getSequentialDeclaration());
        if (applied == null || applied.getTypeArgumentList().size() != 1) return null;
        var element = applied.getTypeArgumentList().getFirst();
        if (!materializable(element, unit)) return null;
        return (exact.getDeclaration() == unit.getSequentialDeclaration() || exact.isUnion()
                && exact.getCaseTypes().stream().allMatch(arm -> arm.isSubtypeOf(unit.getEmptyType())
                        || LinkedIterableTables.sequenceElement(arm, unit) != null)) ? element : null;
    }

    static String partitionProperty(Tree.QualifiedMemberExpression member) {
        return chunk(member.getPrimary().getTypeModel(), member.getUnit()) != null
                ? iterableProperty(member, Set.of("size", "empty")) : null;
    }

    static String sortedProperty(Tree.QualifiedMemberExpression member) {
        return sortedElement(member.getPrimary().getTypeModel(), member.getUnit()) != null
                ? iterableProperty(member, Set.of("first", "size", "empty")) : null;
    }

    private static String iterableProperty(Tree.QualifiedMemberExpression member, Set<String> names) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null) return null;
        var name = member.getDeclaration().getName();
        return names.contains(name) && member.getDeclaration().refines(
                member.getUnit().getIterableDeclaration().getDirectMember(name, null, false)) ? name : null;
    }

    static boolean sortedIndex(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element element
                && element.getExpression().getTypeModel().isExactly(index.getUnit().getIntegerType())
                && sortedElement(index.getPrimary().getTypeModel(), index.getUnit()) != null;
    }

    static boolean sortedGuard(Tree.NonemptyCondition condition) {
        return condition.getVariable() instanceof Tree.Variable variable && variable.getSpecifierExpression() != null
                && sortedElement(variable.getSpecifierExpression().getExpression().getTypeModel(), variable.getUnit()) != null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var chunk = chunk(type, unit);
        if (chunk != null) {
            var sequence = LinkedIterableTables.signature(chunk, unit);
            var absence = type.resolveAliases().getTypeArgumentList().getLast().isNothing() ? "java.lang.Void" : LanguageRuntime.NULL_CLASS;
            var references = new java.util.HashSet<>(sequence.references());
            references.add(LanguageRuntime.ITERABLE);
            references.add(absence);
            return new SourceLibrarySymbols.TypeUse(LanguageRuntime.ITERABLE + "<? extends " + sequence.javaName()
                    + "," + absence + ">", LanguageRuntime.ITERABLE, type.asString(), references);
        }
        var element = sortedElement(type, unit);
        if (element == null) return null;
        var box = LinkedIterableViews.elementBinding(element, unit);
        if (box == null) return null;
        return new SourceLibrarySymbols.TypeUse(SEQUENTIAL.binding() + "<? extends " + box + ">", SEQUENTIAL.binding(),
                type.asString(), Set.of(SEQUENTIAL.binding(), box));
    }

    static boolean transport(Type actual, Type expected, Unit unit) {
        if (actual == null || !actual.isSubtypeOf(expected)) return false;
        var target = chunk(expected, unit);
        if (target != null) {
            var source = chunk(actual, unit);
            return source != null && source.isExactly(target);
        }
        target = sortedElement(expected, unit);
        if (target == null) target = LinkedIterableTables.sequenceElement(expected, unit);
        if (target == null) return false;
        var source = sortedElement(actual, unit);
        if (source == null) source = LinkedIterableTables.sequenceElement(actual, unit);
        return source != null && source.isExactly(target) || actual.isEmpty();
    }

    static void verify(LanguageRuntime runtime) {
        var record = new String(runtime.checkedBindingEntry("checked-iterable-materialization.tsv"), StandardCharsets.UTF_8);
        for (var slot : List.of(PARTITION_BOUNDARY, SORT_BOUNDARY, CheckedSortBody.IN_PLACE)) {
            var owner = ClassFile.of().parse(runtime.checkedClassEntry(slot.owner()));
            var row = "\t" + slot.owner() + "\t" + slot.member() + "\t" + slot.descriptor() + "\t";
            if (record.lines().noneMatch(line -> line.contains(row)) || owner.methods().stream().noneMatch(method ->
                    method.methodName().equalsString(slot.member()) && method.methodType().equalsString(slot.descriptor())
                            && method.flags().has(AccessFlag.PUBLIC) && method.code().isPresent()))
                throw new IllegalStateException("Missing authenticated Iterable materialization slot " + slot);
        }
    }
}
