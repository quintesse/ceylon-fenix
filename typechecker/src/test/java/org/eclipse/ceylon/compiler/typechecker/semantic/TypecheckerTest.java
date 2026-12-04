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

    @Test void nestedFlowFactsPreserveDeclarationDiagnosticsAcrossUnitsAndChecks() {
        var valid = new SourceUnit("good.ceylon", "good", """
            void loops(Boolean b){Integer a;Integer c;for(i in 1..3){if(b){continue;}a=i;c=i;break;}print(a);print(c);}
            void inner(Boolean b){Integer x;for(i in 1..2){for(j in 1..2){if(b){continue;}}x=i;break;}print(x);}
            Integer choose(Boolean a,Boolean b){Integer n;if(a){if(b){n=1;}else{return 2;}}else{throw Exception("x");}return n;}
            Integer switched(Boolean b){Integer x;switch(b)case(true){x=1;}case(false){return 2;}return x;}
            """);
        var invalid = new SourceUnit("flow.ceylon", "flow",
            "void run(Boolean b){Integer a;Integer c;while(b){if(b){a=1;continue;}else{c=2;break;}}print(a);print(c);}"
            + "void adjacent(){Integer a;a=1;print(a);}\n"
            + "void guaranteed({Integer+} items) { Integer n; for (i in items) { n=i; break; } print(n); }\n"
            + "void maybe({Integer*} items) { Integer n; for (i in items) { n=i; break; } print(n); }");
        var expected = List.of(
            new Diagnostic("flow.ceylon", Diagnostic.Severity.ERROR, Diagnostic.Origin.SEMANTIC, 1, 56,
                "value is neither variable nor late and is not definitely unspecified in loop: 'a'", 803),
            new Diagnostic("flow.ceylon", Diagnostic.Severity.ERROR, Diagnostic.Origin.SEMANTIC, 1, 93,
                "not definitely specified: 'a' has not been assigned a value by every conditional branch", 0),
            new Diagnostic("flow.ceylon", Diagnostic.Severity.ERROR, Diagnostic.Origin.SEMANTIC, 1, 102,
                "not definitely specified: 'c' has not been assigned a value by every conditional branch", 0),
            new Diagnostic("flow.ceylon", Diagnostic.Severity.ERROR, Diagnostic.Origin.SEMANTIC, 3, 82,
                "not definitely specified: 'n' has not been assigned a value by every conditional branch", 0));
        var first = CeylonTypechecker.check(List.of(valid, invalid));
        var second = CeylonTypechecker.check(List.of(invalid, valid));
        assertTrue(first.analysisCompleted()); assertFalse(first.successful());
        assertEquals(expected, first.diagnostics()); assertEquals(expected, second.diagnostics());
        assertNotSame(first.units().getFirst().compilationUnit(), second.units().getFirst().compilationUnit());
    }

    @Test void structuralFlowFactsRejectCrossUnitAndClosedReuse() {
        var checked = CeylonTypechecker.check(List.of(
            new SourceUnit("a.ceylon", "a", "void alpha(){Integer n;n=1;print(n);}"),
            new SourceUnit("b.ceylon", "b", "void beta(){Integer n;n=2;print(n);}")));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var a = checked.units().getFirst().compilationUnit();
        var b = checked.units().getLast().compilationUnit();
        var declaration = a.getDeclarations().getFirst().getDeclarationModel();
        var other = b.getDeclarations().getFirst().getDeclarationModel();
        var facts = new org.eclipse.ceylon.compiler.typechecker.analyzer.SpecificationVisitor.FlowFacts(a);
        assertThrows(IllegalArgumentException.class,
            () -> new org.eclipse.ceylon.compiler.typechecker.analyzer.SpecificationVisitor(other, facts));
        var visitor = new org.eclipse.ceylon.compiler.typechecker.analyzer.SpecificationVisitor(declaration, facts);
        assertThrows(IllegalStateException.class, () -> SemanticPipeline.visit(b, visitor));
        assertDoesNotThrow(() -> SemanticPipeline.visit(a, visitor));
        facts.close();
        assertThrows(IllegalStateException.class,
            () -> new org.eclipse.ceylon.compiler.typechecker.analyzer.SpecificationVisitor(declaration, facts));
        assertThrows(IllegalStateException.class, () -> SemanticPipeline.visit(a, visitor));
        assertDoesNotThrow(() -> SemanticPipeline.visit(a,
            new org.eclipse.ceylon.compiler.typechecker.analyzer.SpecificationVisitor(declaration)));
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
                "module demo \"1\" {}", "shared package demo;", "shared void run() { dynamic { missing(); } }",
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
        for (String pkg : List.of("ceylon.language", "ceylon.language.inject", "a..b", "a/b", "a\\b", "\\ifoo", "Upper", "a.", ".a", "a b"))
            assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(new SourceUnit("x.ceylon", pkg, ""))), pkg);
        for (String name : List.of("", "x.txt", ".ceylon", "dir/", "x\n.ceylon"))
            assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(new SourceUnit(name, "", ""))), name);
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(source(""), source(""))));
        assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(new SourceUnit("a/x.ceylon", "", ""),new SourceUnit("b/x.ceylon", "", ""))));
        assertDoesNotThrow(() -> CeylonTypechecker.validatePackageName("café.élève"));
    }

    @Test void escapedKeywordImportsUseUnescapedPackageIdentities() {
        var result = CeylonTypechecker.check(List.of(
                new SourceUnit("let/answer.ceylon", "let", "shared Integer answer => 42;"),
                source("import \\ilet { answer } shared Integer result => answer;")));
        assertTrue(result.successful(), result.diagnostics().toString());
    }

    @Test void nativeHeadersSelectJvmImplementationsAndDiagnoseMissingBodies() {
        var result = check("native shared Integer answer(); "
                + "native(\"jvm\") shared Integer answer() => 42; "
                + "native(\"js\") shared Integer answer() => 0; "
                + "shared Integer result => answer();");
        assertTrue(result.successful(), result.diagnostics().toString());
        var missing = check("native shared Integer answer(); shared Integer result => answer();");
        assertFalse(missing.successful());
        assertTrue(missing.analysisCompleted());
        assertTrue(missing.diagnostics().stream().anyMatch(d -> d.message().contains("no native implementation for backend")),
                missing.diagnostics().toString());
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
