package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.tree.*;

final class SemanticDiagnostics {
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private final Set<Message> seen = Collections.newSetFromMap(new IdentityHashMap<>());

    void parsed(CheckedUnit unit, List<Diagnostic> parsed) {
        diagnostics.addAll(parsed);
        if (unit.compilationUnit() != null) SemanticPipeline.visit(unit.compilationUnit(), new Visitor() {
            @Override public void visitAny(Node node) { seen.addAll(node.getErrors()); super.visitAny(node); }
        });
    }

    void unsupported(String name, Node node, String text) {
        diagnostics.add(at(name, node, Diagnostic.Severity.ERROR, Diagnostic.Origin.UNSUPPORTED, text, 0));
    }

    void collect(List<CheckedUnit> units) {
        for (var unit : units) if (unit.compilationUnit() != null) SemanticPipeline.visit(unit.compilationUnit(), new Visitor() {
            @Override public void visitAny(Node node) {
                for (var message : node.getErrors()) {
                    if (message instanceof UnexpectedError) throw new IllegalStateException("Unexpected semantic failure: " + message);
                    if (seen.add(message)) diagnostics.add(at(unit.sourceName(),
                            message instanceof AnalysisMessage analysis ? analysis.getTreeNode() : node,
                            message.isWarning() ? Diagnostic.Severity.WARNING : Diagnostic.Severity.ERROR,
                            Diagnostic.Origin.SEMANTIC, message.getMessage(), message.getCode()));
                }
                super.visitAny(node);
            }
        });
    }

    private static Diagnostic at(String name, Node node, Diagnostic.Severity severity,
                                 Diagnostic.Origin origin, String text, int code) {
        var token = node.getToken();
        int line = token == null ? 0 : Math.max(0, token.getLine());
        int column = token == null || line == 0 ? 0 : Math.max(0, token.getCharPositionInLine() + 1);
        return new Diagnostic(name, severity, origin, line, column, text, code);
    }

    boolean hasErrors() { return diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR); }
    List<Diagnostic> sorted() {
        return diagnostics.stream().sorted(Comparator.comparing(Diagnostic::sourceName)
                .thenComparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column)).toList();
    }
}
