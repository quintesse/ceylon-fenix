package org.eclipse.ceylon.compiler.typechecker.parser;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Diagnostics are immutable; the recovered AST is mutable and has no semantic analysis. */
public record ParseResult(Tree.CompilationUnit compilationUnit, List<Diagnostic> diagnostics) {
    public ParseResult { diagnostics = List.copyOf(diagnostics); }
    public boolean successful() {
        return compilationUnit != null && diagnostics.stream().noneMatch(d -> d.severity() == Diagnostic.Severity.ERROR);
    }
}
