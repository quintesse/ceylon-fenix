package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

final class LinkedSummary {
    private static final String CALLBACK = "$summaryCallback";
    static final Reference INTEGER_ARRAY = new Reference(FloatArrayRuntimeProduct.OWNER, List.of(Kind.INTEGER));

    static boolean integerArray(Type type, Unit unit) {
        var source = type.resolveAliases();
        if (source.getDeclaration() != unit.getArrayDeclaration()) return false;
        return source.getVarianceOverrides().isEmpty() && source.getTypeArgumentList().size() == 1
                && source.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType());
    }

    static org.eclipse.ceylon.model.typechecker.model.Function integerArraySize(Tree.InvocationExpression site, boolean nullable) {
        return arraySize(site, nullable, false);
    }

    static org.eclipse.ceylon.model.typechecker.model.Function arraySize(Tree.InvocationExpression site, boolean nullable, boolean searchable) {
        var unit = site.getUnit();
        var array = unit.getArrayDeclaration();
        if (!(array.getDirectMember("ofSize", null, false) instanceof org.eclipse.ceylon.model.typechecker.model.Function size)
                || !(site.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getDeclaration() != size)
            return null;
        var receiver = site.getTypeModel().getSupertype(array);
        return receiver != null && (integerArray(receiver, unit) || nullable && LinkedIterableLoops.array(receiver, unit)
                || searchable && LinkedSearchableList.array(receiver, unit) != null) ? size : null;
    }

    record Calls(Slot summarize, Slot factory, Slot omitted) {}

    static Calls calls(LanguageRuntime runtime) {
        if (!runtime.hasSummary()) return null;
        var rows = new String(runtime.checkedBindingEntry(SummaryRuntimeProduct.BINDINGS), StandardCharsets.UTF_8).lines()
                .skip(1).map(row -> row.split("\t", -1)).toList();
        return new Calls(binding(runtime, rows, "checked-default", SummaryRuntimeProduct.ITERABLE,
                        "ceylon.language::Iterable.summarize", SummaryRuntimeProduct.SUMMARIZE, false),
                binding(runtime, rows, "checked-static", SummaryRuntimeProduct.MAP,
                        "ceylon.language::map", SummaryRuntimeProduct.FACTORY, true),
                binding(runtime, rows, "omitted-chooser", SummaryRuntimeProduct.MAP,
                        "ceylon.language::map", SummaryRuntimeProduct.DEFAULT_FACTORY, true));
    }

    static Slot binding(LanguageRuntime runtime, List<String[]> rows, String role, String source, String declaration,
                                String expected, boolean isStatic) {
        var candidates = rows.stream().filter(row -> row.length == 8 && row[0].equals(role) && row[1].equals(source)
                && row[3].equals(declaration) && row[6].equals(expected)).toList();
        if (candidates.size() != 1) throw new IllegalStateException("Missing unique registered Summary binding for " + declaration);
        var row = candidates.getFirst();
        var slot = new Slot(row[4], row[5], row[6]);
        var signature = rows.stream().filter(candidate -> candidate.length == 8 && candidate[0].equals("jvm-signature")
                && candidate[1].equals(row[1]) && candidate[2].equals(row[2]) && candidate[4].equals(slot.owner())
                && candidate[5].equals(slot.member()) && candidate[6].equals(slot.descriptor())).map(candidate -> candidate[3]).toList();
        var file = ClassFile.of().parse(runtime.checkedClassEntry(slot.owner()));
        if (signature.size() != 1 || !file.thisClass().asSymbol().descriptorString().equals(CheckedOrderingRuntimeProduct.descriptor(slot.owner()))
                || file.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                        && method.methodType().equalsString(slot.descriptor()) && method.flags().has(AccessFlag.PUBLIC)
                        && method.flags().has(AccessFlag.STATIC) == isStatic && method.code().isPresent()
                        && method.findAttribute(Attributes.signature()).filter(value -> value.signature().equalsString(signature.getFirst())).isPresent()))
            throw new IllegalStateException("Registered Summary method disagrees with its checked signature: " + slot);
        return slot;
    }

    static boolean summarize(Tree.InvocationExpression site) {
        if (!(site.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp)) return false;
        var iterable = site.getUnit().getIterableDeclaration();
        return member.getDeclaration() == iterable.getDirectMember("summarize", null, false)
                && member.getPrimary().getTypeModel().getSupertype(iterable) != null;
    }

    static boolean map(Tree.InvocationExpression site) {
        return site.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == site.getUnit().getLanguageModuleDeclaration("map");
    }

    static Callable callback(Type original, Unit unit, boolean publicOptionalInteger) {
        var type = original.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty())
            return null;
        var formals = unit.getCallableArgumentTypes(type);
        if (formals.isEmpty() || formals.size() > 2 || !unit.getCallableTuple(type).isExactly(unit.getTupleType(formals, null, -1)))
            return null;
        var positions = new ArrayList<Logical>();
        for (var formal : formals) {
            var carrier = carrier(formal, unit, publicOptionalInteger);
            if (carrier == null) return null;
            positions.add(new Logical(carrier, List.of()));
        }
        var output = carrier(unit.getCallableReturnType(type), unit, publicOptionalInteger);
        return output == null ? null : new Callable(CALLBACK, new Logical(output, List.of()), positions);
    }

    static Kind carrier(Type type, Unit unit, boolean publicOptionalInteger) {
        if (type.isExactly(unit.getIntegerType())) return Kind.INTEGER;
        if (type.isExactly(unit.getOptionalType(unit.getIntegerType()))) return new OptionalValue(Kind.INTEGER, publicOptionalInteger);
        if (type.isExactly(unit.getStringType())) return Kind.STRING;
        if (type.isExactly(unit.getOptionalType(unit.getStringType()))) return Kind.NULLABLE_STRING;
        if (type.isExactly(unit.getCharacterType())) return Kind.CHARACTER;
        if (type.isExactly(unit.getOptionalType(unit.getCharacterType()))) return new OptionalValue(Kind.CHARACTER);
        return null;
    }

    static boolean callback(Kind kind) { return kind instanceof Callable callable && callable.binding().equals(CALLBACK); }

    static String box(Kind kind) {
        var scalar = kind instanceof OptionalValue optional ? optional.present() : kind;
        if (scalar == Kind.BOOLEAN) return LanguageRuntime.BOOLEAN;
        if (scalar == Kind.VOID || scalar == Kind.ERASED || scalar instanceof UnionValue) return "java.lang.Object";
        if (scalar == Kind.INTEGER) return LanguageRuntime.INTEGER;
        if (scalar == Kind.CHARACTER) return LanguageRuntime.CHARACTER;
        if (scalar == Kind.STRING || scalar == Kind.NULLABLE_STRING) return LanguageRuntime.STRING;
        if (LinkedIterableAccumulators.COMPARISON.equals(scalar)) return LanguageRuntime.COMPARISON;
        throw new IllegalArgumentException("Unexpected checked Summary callback carrier: " + kind);
    }

    static boolean nullable(Kind kind) { return kind == Kind.NULLABLE_STRING || kind instanceof OptionalValue; }

    static String logical(Callable signature) {
        return logical(signature.result().carrier()) + "("
                + String.join(",", signature.parameters().stream().map(parameter -> logical(parameter.carrier())).toList()) + ")";
    }

    private static String logical(Kind kind) {
        if (kind instanceof UnionValue union) return "String|Integer" + (union.nullable() ? "|Null" : "");
        if (kind == Kind.VOID || kind == Kind.ERASED) return "Anything";
        var box = box(kind);
        return box.substring(box.lastIndexOf('.') + 1) + (nullable(kind) ? "?" : "");
    }
}
