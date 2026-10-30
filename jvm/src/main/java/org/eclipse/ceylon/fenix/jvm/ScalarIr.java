package org.eclipse.ceylon.fenix.jvm;

import java.util.List;

/** Invocation-owned typed operations. No frontend trees or user names reach the emitter. */
final class ScalarIr {
    enum Kind { INTEGER, BOOLEAN, STRING, VOID }
    record Location(String source, int line, int column) {}
    record Expr(Kind type, String operation, String value, List<Expr> operands, Location location) {
        Expr { operands = List.copyOf(operands); }
    }
    record Statement(String operation, String binding, Kind type, Expr expression,
                     List<Statement> body, List<Statement> alternative, Location location) {
        Statement { body = List.copyOf(body); alternative = List.copyOf(alternative); }
    }
    record Parameter(Kind type, String binding) {}
    record Function(String binding, Kind result, List<Parameter> parameters,
                    List<Statement> body, Location location) {
        Function { parameters = List.copyOf(parameters); body = List.copyOf(body); }
    }
    record Application(List<Function> functions, String entry) {
        Application { functions = List.copyOf(functions); }
    }
}
