package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.fenix.interop.JavaStaticTarget;

/** Invocation-owned typed operations. No frontend trees or user names reach the emitter. */
final class ScalarIr {
    sealed interface Kind permits Scalar, Reference, Identity, Erased, Variable, Callable {
        Kind INTEGER = Scalar.INTEGER, BOOLEAN = Scalar.BOOLEAN, STRING = Scalar.STRING,
                NULLABLE_STRING = Scalar.NULLABLE_STRING, NULL = Scalar.NULL, VOID = Scalar.VOID,
                ERASED = Erased.INSTANCE;
    }
    enum Scalar implements Kind { INTEGER, BOOLEAN, STRING, NULLABLE_STRING, NULL, VOID }
    enum Identity implements Kind { IDENTIFIABLE }
    enum Erased implements Kind { INSTANCE }
    // Invocation-owned declaration identity, never a frontend model or source spelling.
    record Variable(String declaration, int position) implements Kind {}
    record Reference(String binding) implements Kind {}
    // Logical applications are retained independently of their erased carriers.
    enum Projection { INVARIANT, IN, OUT }
    record Logical(Kind carrier, List<Logical> arguments, List<Projection> projections) {
        Logical(Kind carrier, List<Logical> arguments) { this(carrier, arguments, List.of()); }
        Logical { arguments = List.copyOf(arguments); projections = List.copyOf(projections); }
    }
    record Callable(String binding, Logical result, List<Logical> parameters) implements Kind {
        Callable { parameters = List.copyOf(parameters); }
    }
    record Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                   boolean ownerCapture, Location location) {
        Closure { captures = List.copyOf(captures); }
    }
    record State(String field, Kind type, boolean mutable, Location location, Function getter) {}
    record ObjectType(Reference type, boolean formal, boolean enumerated, Reference superclass,
                      List<Reference> interfaces,
                      List<State> state, List<Parameter> parameters, List<Statement> initializer, List<Function> members, Location location) {
        String singletonHolder() { return type.binding() + "$holder"; }
        ObjectType { interfaces = List.copyOf(interfaces); state = List.copyOf(state); parameters = List.copyOf(parameters); initializer = List.copyOf(initializer); members = List.copyOf(members); }
    }
    record Location(String source, int line, int column) {}
    record Region(List<Statement> statements, Expr value) {
        Region { statements = List.copyOf(statements); }
    }
    record Expr(Kind type, String operation, String value, List<Expr> operands, Location location,
                JavaStaticTarget externalTarget, Region region) {
        Expr(Kind type, String operation, String value, List<Expr> operands, Location location, JavaStaticTarget target) {
            this(type, operation, value, operands, location, target, null);
        }
        Expr(Kind type, String operation, String value, List<Expr> operands, Location location) {
            this(type, operation, value, operands, location, null, null);
        }
        Expr {
            operands = List.copyOf(operands);
            if (operation.equals("externalStaticCall") != (externalTarget != null))
                throw new IllegalArgumentException("Only external static calls carry a physical target");
        }
    }
    record Capture(String binding, Expr value) {}
    // Each source loop owns one target; transfers retain that exact object.
    static final class Loop {
        final int id;
        Loop(int id) { this.id = id; }
    }
    record IntegerSpan(long first, long last, String binding) {}
    record Statement(String operation, String binding, Kind type, Expr expression,
                     List<Statement> body, List<Statement> alternative, Location location, Capture capture, Loop loop,
                     IntegerSpan span) {
        Statement(String operation, String binding, Kind type, Expr expression,
                  List<Statement> body, List<Statement> alternative, Location location, Capture capture, Loop loop) {
            this(operation, binding, type, expression, body, alternative, location, capture, loop, null);
        }
        Statement(String operation, String binding, Kind type, Expr expression,
                  List<Statement> body, List<Statement> alternative, Location location, Capture capture) {
            this(operation, binding, type, expression, body, alternative, location, capture, null);
        }
        Statement(String operation, String binding, Kind type, Expr expression,
                  List<Statement> body, List<Statement> alternative, Location location) {
            this(operation, binding, type, expression, body, alternative, location, null);
        }
        Statement { body = List.copyOf(body); alternative = List.copyOf(alternative); }
    }
    record Parameter(Kind type, String binding) {}
    enum BodyKind { ABSTRACT, IMPLEMENTED, OVERRIDABLE }
    // Dispatch slot and source implementation identity are deliberately independent.
    record Function(String binding, Kind result, List<Parameter> parameters,
                    List<Statement> body, Location location, BodyKind bodyKind, String implementation) {
        Function(String binding, Kind result, List<Parameter> parameters, List<Statement> body, Location location) {
            this(binding, result, parameters, body, location, BodyKind.IMPLEMENTED, binding);
        }
        Function { parameters = List.copyOf(parameters); body = List.copyOf(body); }
    }
    record Application(List<Function> functions, String entry, List<ObjectType> objects,
                       List<Callable> signatures, List<Closure> closures) {
        Application(List<Function> functions, String entry, List<ObjectType> objects) {
            this(functions, entry, objects, List.of(), List.of());
        }
        Application(List<Function> functions, String entry) { this(functions, entry, List.of()); }
        Application { functions = List.copyOf(functions); objects = List.copyOf(objects);
            signatures = List.copyOf(signatures); closures = List.copyOf(closures); }
    }
}
