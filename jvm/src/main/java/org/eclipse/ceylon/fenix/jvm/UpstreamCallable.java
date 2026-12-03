package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** The erased JVM Callable convention for checked scalar parameters and results. */
final class UpstreamCallable {
    private static final String BINDING = "$upstreamCallable";

    private UpstreamCallable() {}

    static Callable signature(Type original, Unit unit) {
        var type = original.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty())
            return null;
        var formals = unit.getCallableArgumentTypes(type);
        if (formals.isEmpty() || formals.size() > 2
                || !unit.getCallableTuple(type).isExactly(unit.getTupleType(formals, null, -1)))
            return null;
        var positions = new ArrayList<Logical>();
        for (var formal : formals) {
            var carrier = carrier(formal, unit);
            if (carrier == null) return null;
            positions.add(new Logical(carrier, List.of()));
        }
        var result = carrier(unit.getCallableReturnType(type), unit);
        return result == null ? null : new Callable(BINDING, new Logical(result, List.of()), positions);
    }

    private static Kind carrier(Type type, Unit unit) {
        if (type.isExactly(unit.getIntegerType())) return Kind.INTEGER;
        if (type.isExactly(unit.getOptionalType(unit.getIntegerType()))) return new OptionalValue(Kind.INTEGER, true);
        if (type.isExactly(unit.getCharacterType())) return Kind.CHARACTER;
        if (type.isExactly(unit.getOptionalType(unit.getCharacterType()))) return new OptionalValue(Kind.CHARACTER);
        if (type.isExactly(unit.getBooleanType())) return Kind.BOOLEAN;
        if (type.isExactly(unit.getStringType())) return Kind.STRING;
        return type.isExactly(unit.getOptionalType(unit.getStringType())) ? Kind.NULLABLE_STRING : null;
    }

    static Callable fixed(Callable signature) {
        return new Callable(BINDING, signature.result(), signature.parameters());
    }

    static boolean accepts(Kind kind) {
        return kind instanceof Callable callable && callable.binding().equals(BINDING);
    }

    static String box(Kind kind) {
        if (kind instanceof OptionalValue optional) kind = optional.present();
        if (kind instanceof OptionalReference optional) kind = optional.element();
        if (kind == Kind.BOOLEAN) return LanguageRuntime.BOOLEAN;
        if (kind == Kind.INTEGER) return LanguageRuntime.INTEGER;
        if (kind == Kind.BYTE) return LanguageRuntime.BYTE;
        if (kind == Kind.FLOAT) return LanguageRuntime.FLOAT;
        if (kind == Kind.CHARACTER) return LanguageRuntime.CHARACTER;
        if (kind == Kind.STRING || kind == Kind.NULLABLE_STRING) return LanguageRuntime.STRING;
        if (kind == Kind.VOID || kind == Kind.ERASED || kind instanceof UnionValue || kind instanceof Variable)
            return "java.lang.Object";
        if (kind instanceof Reference reference) return reference.binding();
        throw new IllegalArgumentException("Unexpected Callable carrier " + kind);
    }

    static boolean nullable(Kind kind) {
        return kind == Kind.NULLABLE_STRING || kind instanceof OptionalValue || kind instanceof OptionalReference;
    }

    static String logical(Callable signature) {
        return logical(signature.result().carrier()) + "("
                + String.join(",", signature.parameters().stream().map(parameter -> logical(parameter.carrier())).toList()) + ")";
    }

    private static String logical(Kind kind) {
        if (kind == Kind.VOID || kind == Kind.ERASED) return "Anything";
        var owner = box(kind);
        return owner.substring(owner.lastIndexOf('.') + 1) + (nullable(kind) ? "?" : "");
    }
}
