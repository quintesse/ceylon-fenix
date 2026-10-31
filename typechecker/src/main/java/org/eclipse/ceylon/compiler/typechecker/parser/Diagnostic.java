package org.eclipse.ceylon.compiler.typechecker.parser;

/** Positions are 1-based UTF-16 code units; zero denotes an unknown coordinate. */
public record Diagnostic(String sourceName, Severity severity, Origin origin,
                         int line, int column, String message, int code) {
    public enum Severity { ERROR, WARNING }
    public enum Origin { LEXER, PARSER, GRAMMAR, SEMANTIC, UNSUPPORTED, CODEGEN, DEPENDENCY }
}

