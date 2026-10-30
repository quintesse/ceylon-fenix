package org.eclipse.ceylon.compiler.typechecker.parser;

import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.io.TempDir;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.*;

class ParserTest {
    private ParseResult parse(String text) { return CeylonParserFacade.parse("fixture.ceylon", text); }
    private List<Node> nodes(ParseResult result) {
        var nodes = new ArrayList<Node>();
        result.compilationUnit().visit(new Visitor() {
            @Override public void handleException(Exception e, Node n) { throw new AssertionError(e); }
            @Override public void visitAny(Node n) { nodes.add(n); super.visitAny(n); }
        });
        return nodes;
    }
    @Test void functionHasBodyAndInvocation() {
        var r = parse("shared void run() { print(\"Hello\"); }");
        assertTrue(r.successful(), r.diagnostics().toString());
        assertEquals(1, r.compilationUnit().getDeclarations().size());
        var f = assertInstanceOf(Tree.MethodDefinition.class, r.compilationUnit().getDeclarations().getFirst());
        assertEquals("run", f.getIdentifier().getText());
        assertNotNull(f.getBlock());
        assertNull(f.getDeclarationModel());
        assertNull(f.getScope());
        assertNull(f.getUnit());
        assertTrue(nodes(r).stream().anyMatch(Tree.InvocationExpression.class::isInstance));
        assertThrows(UnsupportedOperationException.class, () -> r.diagnostics().clear());
    }
    @Test void empty() {
        var r = parse(""); assertTrue(r.successful()); assertTrue(r.compilationUnit().getDeclarations().isEmpty());
    }
    @Test void unresolvedNamesAndModuleImportsAreSyntaxOnly() {
        var r = parse("import missing.pkg { Thing } shared void run() { nonexistent(); }");
        assertTrue(r.successful(), r.diagnostics().toString());
        assertEquals(1, r.compilationUnit().getImportList().getImports().size());
        var m = parse("module demo \"1.0\" { import absent \"2.0\"; }");
        assertTrue(m.successful(), m.diagnostics().toString());
        assertEquals(1, m.compilationUnit().getModuleDescriptors().size());
        assertEquals(1, m.compilationUnit().getModuleDescriptors().getFirst().getImportModuleList().getImportModules().size());
    }
    @Test void unicodeSurvivesFileLoading(@TempDir Path dir) throws Exception {
        var p = dir.resolve("unicode.ceylon");
        Files.writeString(p, "shared void café() { print(\"héllo 世界\"); }");
        var r = CeylonParserFacade.parse(p);
        assertTrue(r.successful(), r.diagnostics().toString());
        assertEquals("café", r.compilationUnit().getDeclarations().getFirst().getIdentifier().getText());
        assertTrue(nodes(r).stream().anyMatch(n -> n instanceof Tree.StringLiteral && n.getText().contains("世界")));
    }
    @ParameterizedTest @ValueSource(strings = {
        "shared void run( { print(\"Hello\"); }", "shared void run() { print(\"Hi\"); } }",
        "shared void run() { print(\"unterminated); }"
    }) void invalidSyntax(String text) {
        var r = parse(text); assertFalse(r.successful());
        assertTrue(r.diagnostics().stream().anyMatch(d -> d.severity() == Severity.ERROR));
    }
    @Test void recoveredAstDoesNotMeanSuccess() {
        var r = parse("shared void run() { print(1) }");
        assertNotNull(r.compilationUnit()); assertFalse(r.successful());
    }
    @Test void lexerOnlyFailure() {
        var r = parse("\u0001shared void run() {}");
        assertFalse(r.successful());
        assertEquals(1, r.diagnostics().size());
        var d = r.diagnostics().getFirst();
        assertEquals(Origin.LEXER, d.origin()); assertEquals(1, d.line()); assertEquals(1, d.column());
        assertEquals("fixture.ceylon", d.sourceName());
    }
    @Test void interpolationHasTemplate() {
        var r = parse("shared void run() { print(\"Hello \\{name}\"); }");
        assertTrue(r.successful(), r.diagnostics().toString());
        assertTrue(nodes(r).stream().anyMatch(Tree.StringTemplate.class::isInstance));
    }
    @ParameterizedTest @ValueSource(strings = {
        "shared void run() { print(\"Hello \\{name\u0001}\"); }",
        "// prefix\nshared void run() { print(\"Hello \\{name\u0001}\"); }",
        "// prefix\r\nshared void run() { print(\"Hello \\{name\u0001}\"); }",
        "shared void run() { print(\"Hello\nthere \\{name\u0001}\"); }",
        "shared void run() { print(\"Hello\r\nthere \\{name\u0001}\"); }",
        "shared void run() { print(\"Hello \\{name\n\u0001}\"); }",
        "shared void run() { print(\"Hello \\{first} again \\{name\u0001}\"); }",
        "shared void run() { print(\"Hello \\{first\u0001} again \\{name\u0001}\"); }"
    }) void interpolationErrorsKeepOriginalCoordinates(String text) {
        var r = parse(text); assertFalse(r.successful(), r.diagnostics().toString());
        var errors = r.diagnostics().stream().filter(d -> d.origin() == Origin.LEXER).toList();
        assertEquals(text.chars().filter(c -> c == 1).count(), errors.size(), r.diagnostics().toString());
        int next = 0;
        for (var d : errors) {
            int index = text.indexOf('\u0001', next); next = index + 1;
            assertEquals(1 + text.substring(0,index).chars().filter(c -> c == '\n').count(), d.line());
            assertEquals(index - text.lastIndexOf('\n', index), d.column());
        }
    }
    @Test void nestedErrorsPreserveAbsoluteUtf16Offsets() {
        String text = "shared void run() { print(\"😀 \\{first\u0001}\r\nnext \\{name\u0001}\"); }";
        var lexer = new CeylonLexer(new org.antlr.runtime.ANTLRStringStream(text));
        var tokens = new org.antlr.runtime.CommonTokenStream(new CeylonInterpolatingLexer(lexer));
        tokens.fill();
        assertEquals(2, lexer.getErrors().size());
        int next = 0;
        for (var error : lexer.getErrors()) {
            int index = text.indexOf('\u0001', next); next = index + 1;
            assertEquals(index, error.getRecognitionException().index);
            assertEquals(index - text.lastIndexOf('\n', index) - 1, error.getCharacterInLine());
        }
        var r = parse(text);
        assertFalse(r.successful());
        assertEquals(2, r.diagnostics().stream().filter(d -> d.origin() == Origin.LEXER).count());
    }
    @Test void truncatedPatternKeepsTraversableRecoveredAst() {
        var r = parse("shared void run() { value [a,");
        assertFalse(r.successful());
        assertTrue(r.diagnostics().stream().anyMatch(d -> d.origin() == Origin.PARSER));
        assertTrue(nodes(r).stream().anyMatch(Tree.MethodDefinition.class::isInstance));
    }
    @ParameterizedTest @ValueSource(strings = {
        "shared void run() { print(\"Hello \\{x\u0001 + }\"); }",
        "shared void run() { print(\"😀\r\nHello \\{x\u0001 + 1} again \\{x\u0001 + }\"); }",
        "shared void run() { print(\"Hello \\{x\u0001\n + 1} again \\{x\u0001\r\n + }\"); }",
        "shared void run() { print(\u0001\"Hello \\{x\u0001} again \\{x + }\"); }",
        "shared void run() { print(\"Hello \\{x\u0001} again \\{x\u0001}\"); }"
    }) void skippedInterpolationCharactersPreserveTokenAstAndParserCoordinates(String text) {
        var lexer = new CeylonLexer(new org.antlr.runtime.ANTLRStringStream(text));
        var tokens = new org.antlr.runtime.CommonTokenStream(new CeylonInterpolatingLexer(lexer));
        tokens.fill();
        int cursor = 0;
        for (var token : tokens.getTokens()) {
            if (token.getType() == org.antlr.runtime.Token.EOF) continue;
            var t = (org.antlr.runtime.CommonToken) token;
            int expected = text.indexOf(t.getText(), cursor);
            assertTrue(expected >= cursor, t.toString());
            assertEquals(expected, t.getStartIndex(), t.toString());
            assertEquals(expected + t.getText().length() - 1, t.getStopIndex(), t.toString());
            assertEquals(1 + text.substring(0, expected).chars().filter(c -> c == '\n').count(), t.getLine());
            assertEquals(expected - text.lastIndexOf('\n', expected - 1) - 1, t.getCharPositionInLine());
            cursor = expected + t.getText().length();
        }
        var r = parse(text);
        assertFalse(r.successful());
        if (text.contains("+ }")) {
            int end = text.lastIndexOf("}\"");
            var diagnostic = r.diagnostics().stream().filter(d -> d.origin() == Origin.PARSER).findFirst().orElseThrow();
            assertEquals(1 + text.substring(0, end).chars().filter(c -> c == '\n').count(), diagnostic.line());
            assertEquals(end - text.lastIndexOf('\n', end), diagnostic.column());
        }
        var sourceTokens = tokens.getTokens().stream()
                .filter(t -> t.getType() != org.antlr.runtime.Token.EOF).toList();
        // AST tokens must retain the exact positions of the independently lexed source tokens.
        for (var node : nodes(r)) {
            if (node.getToken() instanceof org.antlr.runtime.CommonToken t && t.getTokenIndex() >= 0) {
                var original = (org.antlr.runtime.CommonToken) sourceTokens.get(t.getTokenIndex());
                assertEquals(original.getStartIndex(), t.getStartIndex(), node.getNodeType());
                assertEquals(original.getStopIndex(), t.getStopIndex(), node.getNodeType());
            }
        }
    }
    @Test void grammarWarningsAreCollectedFromChildren() {
        var r = parse("shared void run() { value [a,b] = [1,2]; }");
        assertTrue(r.successful(), r.diagnostics().toString());
        assertFalse(r.diagnostics().isEmpty());
        assertTrue(r.diagnostics().stream().allMatch(d -> d.severity() == Severity.WARNING && d.origin() == Origin.GRAMMAR));
        assertTrue(r.diagnostics().stream().allMatch(d -> d.line() == 1 && d.column() > 1));
    }
    @Test void stateDoesNotLeakAndOrderingIsDeterministic() {
        String text = "\u0001shared void run() { print(1) }";
        var first = parse(text); assertFalse(first.successful());
        assertTrue(parse("shared void run() {}").diagnostics().isEmpty());
        assertEquals(first.diagnostics(), parse(text).diagnostics());
        var sorted = new ArrayList<>(first.diagnostics());
        sorted.sort(Comparator.comparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column));
        assertEquals(sorted, first.diagnostics());
    }
}
