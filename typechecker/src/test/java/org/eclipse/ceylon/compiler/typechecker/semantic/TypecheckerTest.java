package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import static org.junit.jupiter.api.Assertions.*;

class TypecheckerTest {
    static SourceUnit source(String text) { return new SourceUnit("test.ceylon", "", text); }
    static TypecheckResult check(String text) { return CeylonTypechecker.check(List.of(source(text))); }

    @Test void validBatchHasTypedExpressionsAcrossPackagesAndOrder() {
        var sources = new ArrayList<>(List.of(
                new SourceUnit("helper/answer.ceylon", "helper", "shared Integer answer() => 42;"),
                source("import helper { answer } shared Integer twice(Integer x) => x + x; "
                        + "shared String greet(String name) => \"Hello \\{name}\"; "
                        + "shared void run() { Integer n = twice(answer()); print(greet(\"Ada\")); } "
                        + "shared Integer? maybe(Boolean flag) => flag then 1 else null; "
                        + "shared String describe(Integer? n) { if (exists n) { return n.string; } return \"none\"; } "
                        + "shared [Integer,String] pair() => [1,\"one\"]; "
                        + "shared class Box<T>(shared T item) {} shared Box<String> box() => Box(\"s\");")));
        var result = CeylonTypechecker.check(sources);
        assertTrue(result.successful(), result.diagnostics().toString());
        var types = new ArrayList<String>();
        for (var unit : result.units()) SemanticPipeline.visit(unit.compilationUnit(), new Visitor() {
            @Override public void visit(Tree.SumOp node) { types.add(node.getTypeModel().asString()); super.visit(node); }
            @Override public void visit(Tree.StringTemplate node) { types.add(node.getTypeModel().asString()); super.visit(node); }
            @Override public void visit(Tree.Tuple node) { types.add(node.getTypeModel().asString()); super.visit(node); }
        });
        assertTrue(types.contains("Integer"), types.toString());
        assertTrue(types.contains("String"), types.toString());
        assertTrue(types.stream().anyMatch(s -> s.contains("Integer") && s.contains("String")), types.toString());
        Collections.reverse(sources);
        var reversed = CeylonTypechecker.check(sources);
        assertEquals(result.diagnostics(), reversed.diagnostics());
        assertEquals(result.units().stream().map(CheckedUnit::sourceName).toList(), reversed.units().stream().map(CheckedUnit::sourceName).toList());
        assertNotSame(result.units().getFirst().compilationUnit(), reversed.units().getFirst().compilationUnit());
    }

    @Test void semanticErrorsPreserveLocationsCodesAndCompleteAnalysis() {
        var result = check("shared void café() {\n    print(\"世界😀\");\n    Integer n = \"bad\";\n    missing();\n}\n"
                + "shared Integer wrong() => \"bad\"; shared Integer absent(Boolean flag) { if (flag) { return 1; } } "
                + "shared void flow() { Integer n; print(n); } "
                + "shared void args(Integer x) {} shared void calls() { args(\"bad\"); args(); } "
                + "shared Integer duplicate => 1; shared Integer duplicate => 2;");
        assertTrue(result.analysisCompleted());
        assertFalse(result.successful());
        String messages = result.diagnostics().toString();
        for (var part : List.of("assign", "missing", "return", "argument", "duplicate", "specified"))
            assertTrue(messages.toLowerCase().contains(part), part + ": " + messages);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0 && d.code() != 0), messages);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 4 && d.column() == 5), messages);
        assertTrue(result.diagnostics().stream().allMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC));
    }

    @Test void missingPackagesNeverDiscoverExternalDependencies() {
        for (var pkg : List.of("java.lang", "omitted.local")) {
            var result = check("import " + pkg + " { Thing } shared void run() {}");
            assertFalse(result.successful());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.code() == 7000 && d.message().contains("supplied sources")), result.diagnostics().toString());
        }
    }

    @Test void literalNormalizationIsSemanticAndParserTreesRemainUntouched() {
        String text = "shared String message => \"bad\\q\";";
        var parsed = CeylonParserFacade.parse("test.ceylon", text);
        assertTrue(parsed.successful(), parsed.diagnostics().toString());
        var result = check(text);
        assertTrue(result.analysisCompleted());
        assertFalse(result.successful());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.message().contains("escape")), result.diagnostics().toString());
        assertTrue(parsed.compilationUnit().getUnit() == null);
    }

    @Test void syntaxAndUnsupportedBatchesNeverBootstrap() {
        for (String text : List.of("shared void run( { }", "shared void run() { value [a,",
                "module demo \"1\" {}", "shared package demo;", "native shared void run();",
                "native(\"jvm\") shared void run() {}", "shared void run() { dynamic { missing(); } }",
                "shared void run() { dynamic x = nothing; }", "shared void run() { value x = dynamic []; }")) {
            var result = CeylonTypechecker.check(List.of(source(text)), () -> { throw new AssertionError("Preflight bootstrapped: " + text); }, units -> {});
            assertFalse(result.analysisCompleted(), text);
            assertFalse(result.successful(), text);
            assertFalse(result.diagnostics().isEmpty(), text);
        }
        var mixed = CeylonTypechecker.check(List.of(source("shared void run() { missing(); }"),
                new SourceUnit("broken.ceylon", "", "shared void x( {")));
        assertFalse(mixed.analysisCompleted());
        assertTrue(mixed.diagnostics().stream().noneMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC));
    }

    @Test void nativeWordsInOrdinaryCodeAreAllowedAndWarningsAreNotDuplicated() {
        var result = check("// native dynamic\nshared void native() { print(\"native dynamic\"); } "
                + "shared void run() { native(); value [a,b] = [1,2]; }");
        assertTrue(result.successful(), result.diagnostics().toString());
        assertEquals(1, result.diagnostics().stream().filter(d -> d.origin() == Diagnostic.Origin.GRAMMAR).count());
    }

    @Test void invalidApiInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(null));
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of()));
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(Arrays.asList((SourceUnit)null)));
        for (String pkg : List.of("ceylon.language", "ceylon.language.inject", "a..b", "a/b", "a\\b", "if", "\\ifoo", "Upper", "a.", ".a", "a b"))
            assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(new SourceUnit("x.ceylon", pkg, ""))), pkg);
        for (String name : List.of("", "x.txt", ".ceylon", "dir/", "x\n.ceylon"))
            assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(new SourceUnit(name, "", ""))), name);
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(source(""), source(""))));
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(new SourceUnit("a/x.ceylon", "", ""),new SourceUnit("b/x.ceylon", "", ""))));
        assertDoesNotThrow(() -> CeylonTypechecker.validatePackageName("café.élève"));
    }

    @Test void invocationIsolationAndCacheRestorationIncludingFailures() {
        Boolean previous = TypeCache.setEnabled(true);
        try {
            var first = check("shared Integer isolated => 1;");
            assertTrue(first.successful(), first.diagnostics().toString());
            assertEquals(Boolean.TRUE, TypeCache.setEnabled(true));
            var second = check("shared Integer other => isolated;");
            assertFalse(second.successful());
            assertEquals(Boolean.TRUE, TypeCache.setEnabled(true));
            assertThrows(UnsupportedOperationException.class, () -> first.units().clear());
            assertThrows(UnsupportedOperationException.class, () -> second.diagnostics().clear());
            assertThrows(BootstrapException.class, () -> CeylonTypechecker.check(List.of(source("")),
                    () -> LanguageBootstrap.load(name -> null), units -> {}));
            assertEquals(Boolean.TRUE, TypeCache.setEnabled(true));
            assertThrows(IllegalStateException.class, () -> CeylonTypechecker.check(List.of(source("")), LanguageBootstrap::load,
                    units -> SemanticPipeline.visit(units.getFirst().compilationUnit(), new Visitor() {
                        @Override public void visitAny(Node node) { throw new IllegalArgumentException("injected visitor bug"); }
                    })));
            assertEquals(Boolean.TRUE, TypeCache.setEnabled(true));
            var root = first.units().getFirst().compilationUnit();
            assertThrows(IllegalStateException.class, () -> SemanticPipeline.visit(root, new Visitor() {
                @Override public void visitAny(Node node) { throw new IllegalArgumentException("injected visitor bug"); }
            }));
        } finally { TypeCache.setEnabled(previous); }
    }
}
