package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Binds checked caller applications to the authenticated native Iterable slots. */
final class LinkedIterableLoops {
    static final Reference STREAM = new Reference(LanguageRuntime.ITERABLE);
    static final Reference ARRAY = LinkedSummary.INTEGER_ARRAY;
    static final Reference PREDICATE_RECEIVER = new Reference(LanguageRuntime.ITERABLE, List.of(Kind.ERASED, Kind.ERASED));
    private static final String CALLBACK = "$iterableLoopCallback";
    private static final String UPSTREAM_PREDICATE = "$upstreamIterablePredicate";

    enum PredicateOperation {
        COUNT("count", Kind.INTEGER),
        FILTER("filter", LinkedMapRuntime.ITERABLE);

        final String method;
        final Kind result;

        PredicateOperation(String method, Kind result) {
            this.method = method;
            this.result = result;
        }

        static PredicateOperation of(String method) {
            return switch (method) {
                case "count" -> COUNT;
                case "filter" -> FILTER;
                case null, default -> null;
            };
        }
    }

    private LinkedIterableLoops() {}

    static Map<String, Slot> slots(LanguageRuntime runtime) {
        if (!runtime.hasIterableLoops()) return Map.of();
        var rows = new String(runtime.checkedBindingEntry(IterableLoopsProduct.BINDINGS), java.nio.charset.StandardCharsets.UTF_8)
                .lines().filter(row -> row.startsWith("checked\t")).map(row -> row.split("\t", -1)).toList();
        var owner = ClassFile.of().parse(runtime.checkedClassEntry(LanguageRuntime.ITERABLE));
        var slots = new HashMap<String, Slot>();
        for (var row : rows) {
            var name = row[5];
            var signature = IterableLoopsProduct.descriptor(name);
            if (!IterableLoopsProduct.METHODS.contains(name) || !row[4].equals(LanguageRuntime.ITERABLE)
                    || !row[6].equals(signature) || !row[3].equals("ceylon.language::Iterable." + name)
                    || owner.methods().stream().noneMatch(method -> method.methodName().equalsString(name)
                            && method.methodType().equalsString(signature) && method.code().isPresent())
                    || slots.putIfAbsent(name, new Slot(row[4], name, signature)) != null)
                throw new IllegalStateException("Invalid checked Iterable loop binding " + name);
        }
        if (slots.size() != IterableLoopsProduct.METHODS.size()) throw new IllegalStateException("Missing checked Iterable loop bindings");
        return Map.copyOf(slots);
    }

    static boolean receiver(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        var arguments = type.getTypeArgumentList();
        return type.getDeclaration() == unit.getIterableDeclaration() && type.getVarianceOverrides().isEmpty()
                && arguments.size() == 2 && (arguments.getLast().isNothing() || arguments.getLast().isNull())
                && (arguments.getFirst().isExactly(unit.getIntegerType()) || arguments.getFirst().isExactly(unit.getOptionalType(unit.getIntegerType())));
    }

    static boolean array(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        return type.getDeclaration() == unit.getArrayDeclaration() && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().size() == 1
                && integerElement(type.getTypeArgumentList().getFirst(), unit);
    }

    private static boolean integerElement(Type type, Unit unit) {
        return type.isExactly(unit.getIntegerType()) || type.isExactly(unit.getOptionalType(unit.getIntegerType()));
    }

    static boolean inSignature(org.eclipse.ceylon.model.typechecker.model.Function function) {
        return function.getParameterLists().stream().flatMap(list -> list.getParameters().stream())
                .anyMatch(parameter -> receiver(parameter.getType(), function.getUnit()) || array(parameter.getType(), function.getUnit()));
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit) {
        if (array(raw, unit))
            return new SourceLibrarySymbols.TypeUse(ARRAY.binding() + "<" + LanguageRuntime.INTEGER + ">",
                    ARRAY.binding(), raw.asString(), Set.of(ARRAY.binding(), LanguageRuntime.INTEGER));
        if (!receiver(raw, unit)) return null;
        var absent = raw.resolveAliases().getTypeArgumentList().getLast().isNothing() ? "java.lang.Void" : LanguageRuntime.NULL_CLASS;
        return new SourceLibrarySymbols.TypeUse(LanguageRuntime.ITERABLE + "<" + LanguageRuntime.INTEGER + "," + absent + ">",
                LanguageRuntime.ITERABLE, raw.asString(), Set.of(LanguageRuntime.ITERABLE, LanguageRuntime.INTEGER, absent));
    }

    static String call(Tree.InvocationExpression site) {
        if (!(site.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getDeclaration() == null) return null;
        var unit = site.getUnit();
        var type = member.getPrimary().getTypeModel();
        if (!receiver(type, unit) && !array(type, unit) && !LinkedString.exact(type, unit)) return null;
        var declaration = member.getDeclaration();
        var name = declaration.getName();
        if (!IterableLoopsProduct.METHODS.contains(name)) return null;
        var formal = unit.getIterableDeclaration().getDirectMember(name, null, false);
        return declaration == formal || declaration.getRefinedDeclaration() == formal
                && type.getDeclaration().getMember(name, null, false) == declaration ? name : null;
    }

    static boolean callback(Kind kind) {
        return kind instanceof Callable signature && (signature.binding().equals(CALLBACK) || upstreamPredicate(kind));
    }

    static boolean upstreamPredicate(Kind kind) {
        return kind instanceof Callable signature && signature.binding().equals(UPSTREAM_PREDICATE);
    }

    static Callable upstreamPredicate(Type type, Unit unit) {
        var predicate = LinkedIterablePredicates.callback(type, unit);
        return new Callable(UPSTREAM_PREDICATE, predicate.result(), predicate.parameters());
    }

    static PredicateOperation upstreamPredicateOperation(Tree.QualifiedMemberExpression member) {
        var declaration = member.getDeclaration();
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || declaration == null) return null;
        var operation = PredicateOperation.of(declaration.getName());
        return operation != null && LinkedRuntimeIteration.slot(declaration, member.getUnit(), operation.method)
                ? operation : null;
    }

    static Type upstreamPredicateElement(Type type, Unit unit) {
        var element = LinkedRuntimeIteration.element(type, unit);
        return element != null && (element.isExactly(unit.getCharacterType()) || element.isExactly(unit.getIntegerType()))
                ? element : null;
    }

    static boolean mixed(Type raw, Unit unit) {
        return raw.isExactly(ModelUtil.union(List.of(unit.getStringType(), unit.getIntegerType(), unit.getNullType()), unit))
                || raw.isExactly(ModelUtil.union(List.of(unit.getStringType(), unit.getIntegerType()), unit));
    }

    static Callable callback(Type raw, Unit unit, boolean isVoid) {
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var parameters = unit.getCallableArgumentTypes(type);
        if (parameters.isEmpty() || parameters.size() > 2
                || !unit.getCallableTuple(type).isExactly(unit.getTupleType(parameters, null, -1))) return null;
        var element = parameters.getLast();
        var elementKind = element.isExactly(unit.getIntegerType()) ? Kind.INTEGER
                : element.isExactly(unit.getOptionalType(unit.getIntegerType())) ? new OptionalValue(Kind.INTEGER, true)
                : element.isExactly(unit.getCharacterType()) ? Kind.CHARACTER
                : isVoid && parameters.size() == 1 && element.isExactly(unit.getStringType()) ? Kind.STRING : null;
        if (elementKind == null) return null;
        var output = unit.getCallableReturnType(type);
        Kind result;
        List<Logical> inputs;
        if (parameters.size() == 1) {
            result = isVoid && output.isExactly(unit.getAnythingType()) ? Kind.VOID
                    : output.isExactly(unit.getBooleanType()) ? Kind.BOOLEAN : null;
            inputs = List.of(new Logical(elementKind, List.of()));
        } else {
            if (!output.isExactly(unit.getStringType()) || !integerElement(element, unit) || !mixed(parameters.getFirst(), unit))
                return null;
            result = Kind.STRING;
            var partial = new UnionValue(Set.of(Kind.STRING, Kind.INTEGER), unit.getNullType().isSubtypeOf(parameters.getFirst()), Kind.INTEGER);
            inputs = List.of(new Logical(partial, List.of()), new Logical(elementKind, List.of()));
        }
        return result == null ? null : new Callable(CALLBACK, new Logical(result, List.of()), inputs);
    }
}
