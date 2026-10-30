package org.eclipse.ceylon.fenix.cli;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.junit.jupiter.api.Assertions.*;

class TypecheckReportsTest {
    @Test void missingAstsAreExplicitWithoutCrashing() {
        var result = new TypecheckResult(List.of(new CheckedUnit("missing.ceylon", "", null)), List.of(), false);
        assertTrue(TypecheckReports.render(result, true).contains("AST unavailable"));
        assertTrue(TypecheckReports.render(result, false).contains("Semantic information unavailable"));
    }

    @Test void missingModelsAndTypesNeverBecomeAnything() {
        var parsed = CeylonParserFacade.parse("missing.ceylon", "value inferred = 1; String explicit = \"s\"; void f(Integer p) {}");
        parsed.compilationUnit().visit(new Visitor() {
            @Override public void handleException(Exception exception, Node node) { throw new IllegalStateException(exception); }
            @Override public void visit(Tree.AttributeDeclaration declaration) {
                if (declaration.getIdentifier().getText().equals("explicit")) {
                    var value = new Value(); value.setName("explicit"); declaration.setDeclarationModel(value);
                }
                super.visit(declaration);
            }
        });
        var result = new TypecheckResult(List.of(new CheckedUnit("missing.ceylon", "", parsed.compilationUnit())), List.of(), true);
        var report = TypecheckReports.render(result, false);
        assertTrue(report.contains("inferred : <unavailable> [model unavailable] [inference unavailable]"), report);
        assertTrue(report.contains("explicit : <unavailable>"), report);
        assertTrue(report.contains("f : <unavailable> [model unavailable]"), report);
        assertFalse(report.contains("p :"), report);
        assertFalse(report.contains("Anything"), report);
    }

    @Test void traversalExceptionsPropagateFromBothReportModes() {
        var root = new Tree.CompilationUnit(null) {
            @Override public void visitChildren(Visitor visitor) { throw new IllegalArgumentException("injected traversal failure"); }
        };
        var result = new TypecheckResult(List.of(new CheckedUnit("broken.ceylon", "", root)), List.of(), true);
        for (boolean ast : new boolean[]{true, false}) {
            var error = assertThrows(IllegalStateException.class, () -> TypecheckReports.render(result, ast));
            assertTrue(error.getMessage().contains("Failed to print"));
            assertInstanceOf(IllegalArgumentException.class, error.getCause());
        }
    }
}
