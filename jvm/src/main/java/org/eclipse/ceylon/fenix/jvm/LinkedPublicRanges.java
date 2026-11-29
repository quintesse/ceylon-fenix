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
import static org.eclipse.ceylon.fenix.jvm.PublicRangeProduct.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** Selected source binding to the registered public range hierarchy. */
final class LinkedPublicRanges {
    static final Reference NONEMPTY = new Reference(RANGE);
    static final Reference RESULT = new Reference(LanguageRuntime.SEQUENTIAL);
    static final Reference EMPTY = LinkedEmptySequence.EMPTY;
    private static final Set<String> MEMBERS = Set.of("first", "last", "lastIndex", "size", "empty", "rest", "string", "hash",
            "increasing", "decreasing", "coalesced", "distinct", "reversed", "contains", "containsElement", "includesRange",
            "shifted", "longerThan", "shorterThan", "get", "getFromFirst", "equals", "span", "spanFrom", "spanTo", "measure");
    private static final Set<String> SEQUENTIAL_MEMBERS = Set.of("rest", "reversed", "span", "spanFrom", "spanTo", "measure");

    enum Indexes { STREAM, SEQUENCE, SEQUENTIAL, EMPTY, STRING }

    record Factory(Function declaration, boolean measure, Type element) {}
    record Slice(String member, List<Tree.Term> bounds) {}

    static boolean widens(ScalarIr.Kind source, ScalarIr.Kind target) {
        return target.equals(RESULT) && (source.equals(NONEMPTY) || source.equals(EMPTY));
    }

    static Factory factory(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.BaseMemberExpression primary) || !(primary.getDeclaration() instanceof Function method))
            return null;
        var unit = call.getUnit();
        boolean measure = method == unit.getLanguageModuleDeclaration("measure");
        if (!measure && method != unit.getLanguageModuleDeclaration("span")) return null;
        var element = element(call.getTypeModel(), unit);
        return element == null || CheckedArguments.written(call, method) == null ? null : new Factory(method, measure, element);
    }

    static Type element(Type type, Unit unit) {
        if (type == null) return null;
        var exact = type.resolveAliases();
        if (exact.isUnion()) {
            Type element = null;
            for (var arm : exact.getCaseTypes()) {
                if (arm.isExactly(unit.getEmptyType())) continue;
                var candidate = nonemptyElement(arm, unit);
                if (candidate == null || element != null && !candidate.isExactly(element)) return null;
                element = candidate;
            }
            return element;
        }
        return nonemptyElement(exact, unit);
    }

    private static Type nonemptyElement(Type type, Unit unit) {
        var asRange = type.getSupertype(unit.getRangeDeclaration());
        if (asRange == null || !asRange.getVarianceOverrides().isEmpty() || asRange.getTypeArgumentList().size() != 1) return null;
        var element = asRange.getTypeArgumentList().getFirst();
        return element.isExactly(unit.getIntegerType()) || element.isExactly(unit.getCharacterType()) ? element : null;
    }

    static Reference carrier(Type type, Unit unit) {
        var element = element(type, unit);
        if (element == null) return null;
        return type.isSubtypeOf(unit.getRangeDeclaration().appliedType(null, List.of(element))) ? NONEMPTY : RESULT;
    }

    static boolean transport(Type value, Type expected, Unit unit) {
        return carrier(expected, unit) != null && value != null && value.isSubtypeOf(expected)
                && (value.isEmpty() || element(value, unit) != null);
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var carrier = carrier(type, unit);
        if (carrier == null) return integerSequence(type, unit) ? LinkedIterableMaterialization.signature(type, unit) : null;
        var scalar = element(type, unit).isExactly(unit.getIntegerType()) ? LanguageRuntime.INTEGER : LanguageRuntime.CHARACTER;
        var applied = carrier.equals(NONEMPTY) ? "<" + scalar + ">" : "<?>";
        return new SourceLibrarySymbols.TypeUse(carrier.binding() + applied, carrier.binding(), type.asString(), Set.of(carrier.binding(), scalar));
    }

    static boolean integerSequence(Type type, Unit unit) {
        var element = LinkedIterableMaterialization.sortedElement(type, unit);
        return element != null && element.isExactly(unit.getIntegerType());
    }

    static Indexes indexes(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression access) || !direct(access)
                || !(access.getDeclaration() instanceof Function method)
                || !method.refines(call.getUnit().getIterableDeclaration().getDirectMember("indexes", null, false))) return null;
        var written = CheckedArguments.written(call, method);
        if (written == null || !written.isEmpty()) return null;
        var source = access.getPrimary().getTypeModel();
        var unit = call.getUnit();
        if (source == null) return null;
        if (LinkedString.exact(source, unit)) return Indexes.STRING;
        if (source.isExactly(unit.getEmptyType())) return Indexes.EMPTY;
        if (source.getSupertype(unit.getSequenceDeclaration()) != null) {
            if (carrier(source, unit) == NONEMPTY || LinkedIterableTables.sequenceElement(source, unit) != null
                    || EntryTupleMetamodelProduct.pair(source, unit) || LinkedIterablePredicates.tuple(source))
                return Indexes.SEQUENCE;
            return null;
        }
        return LinkedIterableNested.receiver(source, unit) != null ? Indexes.STREAM : null;
    }

    static Indexes keys(Tree.QualifiedMemberExpression access) {
        if (!direct(access) || !access.getDeclaration().getName().equals("keys")) return null;
        var unit = access.getUnit();
        var receiver = access.getPrimary().getTypeModel();
        if (receiver == null) return null;
        if (LinkedString.exact(receiver, unit)
                && access.getDeclaration() == unit.getStringDeclaration().getDirectMember("keys", null, false)) return Indexes.STRING;
        if (receiver.isExactly(unit.getEmptyType())
                && access.getDeclaration().refines(unit.getEmptyDeclaration().getDirectMember("keys", null, false))) return Indexes.EMPTY;
        if ((carrier(receiver, unit) == NONEMPTY || LinkedIterableTables.sequenceElement(receiver, unit) != null
                || EntryTupleMetamodelProduct.pair(receiver, unit) || LinkedIterablePredicates.tuple(receiver))
                && access.getDeclaration().refines(unit.getSequenceDeclaration().getDirectMember("keys", null, false))) return Indexes.SEQUENCE;
        if (LinkedIterableMaterialization.sortedElement(receiver, unit) != null
                && access.getDeclaration().refines(unit.getSequentialDeclaration().getDirectMember("keys", null, false)))
            return Indexes.SEQUENTIAL;
        return null;
    }

    static boolean member(Tree.QualifiedMemberExpression access) {
        if (!direct(access) || !MEMBERS.contains(access.getDeclaration().getName())) return false;
        var unit = access.getUnit();
        var source = access.getPrimary().getTypeModel();
        if (carrier(source, unit) != NONEMPTY) return false;
        var root = unit.getRangeDeclaration().getMember(access.getDeclaration().getName(), null, false);
        return root != null && access.getDeclaration().refines(root);
    }

    static boolean indexed(Tree.IndexExpression read) {
        return !read.getAssigned() && read.getElementOrRange() instanceof Tree.Element element
                && element.getExpression().getTypeModel().isExactly(read.getUnit().getIntegerType())
                && carrier(read.getPrimary().getTypeModel(), read.getUnit()) == NONEMPTY;
    }

    static Slice slice(Tree.IndexExpression read) {
        if (read.getAssigned() || !(read.getElementOrRange() instanceof Tree.ElementRange bounds)
                || carrier(read.getPrimary().getTypeModel(), read.getUnit()) != NONEMPTY) return null;
        var from = bounds.getLowerBound();
        var to = bounds.getUpperBound();
        var length = bounds.getLength();
        var integer = read.getUnit().getIntegerType();
        for (var bound : java.util.Arrays.asList(from, to, length))
            if (bound != null && !bound.getTypeModel().isExactly(integer)) return null;
        if (length != null) return from != null && to == null ? new Slice("measure", List.of(from, length)) : null;
        if (from == null) return to == null ? null : new Slice("spanTo", List.of(to));
        return to == null ? new Slice("spanFrom", List.of(from)) : new Slice("span", List.of(from, to));
    }

    static boolean sequentialProducer(Tree.Term term) {
        if (term instanceof Tree.QualifiedMemberExpression access)
            return keys(access) != null || member(access) && SEQUENTIAL_MEMBERS.contains(access.getDeclaration().getName());
        if (term instanceof Tree.InvocationExpression invocation) {
            if (indexes(invocation) != null) return true;
            if (invocation.getPrimary() instanceof Tree.QualifiedMemberExpression access)
                return member(access) && SEQUENTIAL_MEMBERS.contains(access.getDeclaration().getName());
        }
        return term instanceof Tree.IndexExpression sliced && slice(sliced) != null;
    }

    static Reference test(Type input, Type tested, Unit unit) {
        var element = element(input, unit);
        if (element == null || tested == null) return null;
        if (tested.isExactly(unit.getEmptyType())) return EMPTY;
        var narrowed = nonemptyElement(tested.resolveAliases(), unit);
        return narrowed != null && narrowed.isExactly(element) && tested.getDeclaration() == unit.getRangeDeclaration() ? NONEMPTY : null;
    }

    private static boolean direct(Tree.QualifiedMemberExpression member) {
        return !member.getStaticMethodReference() && member.getDeclaration() != null && member.getMemberOperator() instanceof Tree.MemberOp;
    }

    static void verify(LanguageRuntime runtime) {
        var record = new String(runtime.checkedBindingEntry("checked-public-ranges.tsv"), StandardCharsets.UTF_8);
        for (var slot : List.of(ITERABLE_INDEXES, SEQUENCE_INDEXES, SEQUENCE_KEYS, SEQUENTIAL_KEYS, STRING_INDEXES, STRING_KEYS,
                SPAN_FACTORY, MEASURE_FACTORY, TEST_RANGE)) {
            var owner = ClassFile.of().parse(runtime.checkedClassEntry(slot.owner()));
            var row = "\t" + slot.owner() + "\t" + slot.member() + "\t" + slot.descriptor() + "\t";
            if (record.lines().noneMatch(line -> line.contains(row)) || owner.methods().stream().noneMatch(method ->
                    method.methodName().equalsString(slot.member()) && method.methodType().equalsString(slot.descriptor())
                            && method.flags().has(AccessFlag.PUBLIC) && method.code().isPresent()))
                throw new IllegalStateException("Missing authenticated public range slot " + slot);
        }
    }
}
