package org.eclipse.ceylon.fenix.cli;

import java.io.StringWriter;
import java.util.Comparator;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.util.PrintVisitor;

/** Invocation-owned, user-unit inspection only. Buffer output so traversal failures cannot look complete. */
final class TypecheckReports {
    private TypecheckReports() {}

    static String render(TypecheckResult result, boolean ast) {
        var report = new StringBuilder();
        for (var unit : result.units().stream().sorted(Comparator.comparing(CheckedUnit::sourceName)).toList()) {
            report.append(ParseCommand.escape(unit.sourceName()));
            if (!result.analysisCompleted()) report.append(" (syntax-only; semantic information unavailable)");
            else if (!result.successful()) report.append(" (incomplete: source errors)");
            report.append('\n');
            if (!ast && !result.analysisCompleted()) {
                report.append("  Semantic information unavailable: semantic analysis did not complete.\n");
            } else if (unit.compilationUnit() == null) {
                report.append(ast ? "  AST unavailable.\n" : "  Semantic information unavailable: AST unavailable.\n");
            } else if (ast) {
                var tree = new StringWriter();
                unit.compilationUnit().visit(new PrintVisitor(tree, false) {
                    @Override public void handleException(Exception exception, Node node) {
                        throw new IllegalStateException("Failed to print annotated AST", exception);
                    }
                });
                report.append(tree);
            } else {
                unit.compilationUnit().visit(new DeclarationReport(report));
            }
        }
        return report.toString();
    }
}
