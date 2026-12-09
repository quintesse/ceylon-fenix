package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LegacyCorpusRunnerTest {
    @TempDir Path temp;

    @Test void manifestCoversAllInputsAndMustPassCases() throws Exception {
        var cases = LegacyCorpusRunner.cases();
        var names = new HashSet<String>();
        for (var c : cases) {
            for (var stage : c.batches()) for (String name : stage.split(",")) {
                assertTrue(Files.isRegularFile(LegacyCorpusRunner.INPUT.resolve(name)), c.id() + ": " + name);
                names.add(name);
            }
            for (String run : c.runs().split(";")) if (!run.isEmpty())
                assertTrue(Integer.parseInt(run.substring(0, run.indexOf(':'))) < c.batches().length, c.id());
        }
        try (var files = Files.walk(LegacyCorpusRunner.INPUT)) {
            for (var file : files.filter(p -> p.toString().endsWith(".ceylon")).toList())
                assertTrue(names.contains(LegacyCorpusRunner.INPUT.relativize(file).toString().replace('\\', '/')), file.toString());
        }
        assertTrue(cases.stream().map(LegacyCorpusRunner.Case::id).toList().containsAll(LegacyCorpusRunner.mustPass()));
    }

    @Test void groupsFirstCausesWithoutGeneratedNamesOrLineNumbers() {
        var deferred = new IllegalStateException("visitor", new UnsupportedOperationException("Fenix: D2 java.foo.Bar"));
        assertEquals("Fenix: D2", LegacyCorpusRunner.exceptionCause(deferred, "codegen"));
        assertEquals("Fenix: D2", LegacyCorpusRunner.exceptionCause(new UnsupportedOperationException(
                "Fenix: checked model declaration is unavailable: ceylon.language.serialization.Reference"), "codegen"));
        assertEquals("Fenix: D3", LegacyCorpusRunner.exceptionCause(
                new UnsupportedOperationException("Fenix: unqualified generic invocation needs a model-derived receiver"), "codegen"));
        var stack = new StackOverflowError();
        stack.setStackTrace(new StackTraceElement[]{new StackTraceElement(
                "org.eclipse.ceylon.compiler.java.codegen.ExpressionTransformer", "transform", "ExpressionTransformer.java", 712)});
        assertEquals("codegen exception: java.lang.StackOverflowError @ ExpressionTransformer.transform",
                LegacyCorpusRunner.exceptionCause(new IllegalStateException(stack), "codegen"));
        assertEquals(LegacyCorpusRunner.normalize("undefined: 'Foo$123' in a.b.Foo at 12"),
                LegacyCorpusRunner.normalize("undefined: 'Other$456' in q.r.Other at 42"));
        assertEquals("typechecker error: Duplicate binary name <name> in <source>",
                LegacyCorpusRunner.exceptionCause(new org.eclipse.ceylon.fenix.interop.DependencyInputException(
                        "issues/bug65xx/Bug6547.ceylon", "Duplicate binary name a.b"), "typechecker"));
        assertEquals("ceylon.language.AssertionError", LegacyCorpusRunner.runtimeCause("Exception in thread \"main\" ceylon.language.AssertionError: bad\n"));
        assertTrue(LegacyCorpusRunner.expectedExceptionObserved(1,
                "Exception in thread \"main\" ceylon.language.Exception \"Native-JVM\"\n", "Native-JVM"));
        assertFalse(LegacyCorpusRunner.expectedExceptionObserved(1,
                "Exception in thread \"main\" java.lang.AssertionError: Native-JVM\n", "Native-JVM"));
    }

    @Test void keepsPinnedLibrariesScopedToDescriptorImports() throws Exception {
        Path root = temp.toAbsolutePath();
        Files.createDirectories(root.resolve("sample/sub"));
        Files.writeString(root.resolve("sample/module.ceylon"), """
                native("jvm") module sample "1" {
                    import java.base "7";
                    import maven:"fixture:api" "1.0.Final";
                }
                """);
        var id = new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.ModuleIdentity("fixture:api", "1.0.Final");
        var jar = temp.resolve("api.jar");
        var inputs = new LegacyCorpusInputs(Map.of(id, jar), List.of());
        var files = List.of("sample/sub/run.ceylon");
        assertEquals(Map.of(jar, id), inputs.dependencies(root, files, List.of(), Map.of()).modules());
        assertTrue(inputs.dependencies(root, List.of("other/run.ceylon"), List.of(), Map.of()).classPath().isEmpty());
        var unavailable = new LegacyCorpusInputs(Map.of(), List.of());
        assertTrue(unavailable.dependencies(root, files, List.of(), Map.of()).classPath().isEmpty());
    }

    @Test void prerequisiteRecipesRetainLegacyOrderSeparateStagesAndOriginalExpectations() throws Exception {
        var inputs = LegacyCorpusInputs.configured();
        for (var recipe : inputs.recipes) for (String stage : recipe.stages().split("\\|"))
            for (String file : stage.split(",")) assertTrue(Files.isRegularFile(LegacyCorpusRunner.INPUT.resolve(file)), file);
        for (var context : inputs.contexts) for (String companion : context.companions())
            assertTrue(Files.isRegularFile(LegacyCorpusRunner.INPUT.resolve(companion)), context.origin() + ": " + companion);
        var cases = LegacyCorpusRunner.cases();
        var legacy = cases.stream().filter(c -> c.id().endsWith("/testBug458")).findFirst().orElseThrow();
        assertEquals(List.of(0, 1), inputs.stages(legacy).stream().map(LegacyCorpusInputs.Stage::expectation).toList());
        var single = new LegacyCorpusRunner.Case("fixture", "issues", "issues/bug04xx/bug458/b/b.ceylon", "", "", "", "", "fixture");
        var stages = inputs.stages(single);
        assertEquals(List.of(-1, 0), stages.stream().map(LegacyCorpusInputs.Stage::expectation).toList());
        assertEquals(legacy.batches()[0], stages.getFirst().files());
        assertEquals(single.stages(), stages.getLast().files());
        var special = new LegacyCorpusRunner.Case("fixture", "issues", "", "", "", "", "", "fixture");
        assertEquals("bug2024c", inputs.packageName(special, "issues/bug20xx/bug2024c/Bug2024.ceylon"));
    }

    @Test void restoresJvmSourcePathContextOnlyWithExplicitlyAvailableImports() throws Exception {
        Path root = temp.toAbsolutePath();
        Files.createDirectories(root.resolve("sample/sub"));
        Files.writeString(root.resolve("sample/module.ceylon"), """
                native("jvm") module sample "1" {
                    import java.base "7";
                    import maven:"fixture:api" "1.0.Final";
                }
                """);
        Files.writeString(root.resolve("sample/package.ceylon"), "shared package sample;");
        Files.writeString(root.resolve("sample/sub/package.ceylon"), "shared package sample.sub;");
        var id = new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.ModuleIdentity("fixture:api", "1.0.Final");
        var inputs = new LegacyCorpusInputs(Map.of(id, temp.resolve("api.jar")), List.of());
        assertEquals(List.of("sample/sub/run.ceylon", "sample/module.ceylon", "sample/sub/package.ceylon", "sample/package.ceylon"),
                inputs.files(root, "sample/sub/run.ceylon", Set.of()));
        var unavailable = new LegacyCorpusInputs(Map.of(), List.of());
        assertEquals(List.of("sample/sub/run.ceylon"), unavailable.files(root, "sample/sub/run.ceylon", Set.of()));
        assertTrue(unavailable.files(root, "sample/sub/run.ceylon", Set.of(id)).contains("sample/module.ceylon"));
        Files.writeString(root.resolve("sample/sub/module.ceylon"), """
                native("jvm") module sample.sub "1" { import ceylon.collection "1.3.4-SNAPSHOT"; }
                """);
        assertEquals(List.of("sample/sub/run.ceylon"), inputs.files(root, "sample/sub/run.ceylon", Set.of()));
        Files.delete(root.resolve("sample/sub/module.ceylon"));
        var rooted = new LegacyCorpusInputs(inputs.libraries, List.of(), List.of(new LegacyCorpusInputs.SourceContext(
                "sample/sub/", List.of("sample/sub/Peer.ceylon"), "sample/sub", "overridden source root")));
        assertEquals(List.of("sample/sub/run.ceylon", "sample/sub/Peer.ceylon"), rooted.files(root, "sample/sub/run.ceylon", Set.of()));
        assertEquals("", rooted.packageName(new LegacyCorpusRunner.Case("scope", "sample", "", "", "", "", "", "fixture"), "sample/sub/run.ceylon"));
        var scoped = new LegacyCorpusInputs(inputs.libraries, List.of(), List.of(new LegacyCorpusInputs.SourceContext(
                "sample/sub/", List.of(), "sample/sub", "case-specific source root", "scope")));
        assertEquals(List.of("sample/sub/run.ceylon"), scoped.forCase(new LegacyCorpusRunner.Case(
                "scope", "sample", "", "", "", "", "", "fixture")).files(root, "sample/sub/run.ceylon", Set.of()));
        assertTrue(scoped.forCase(new LegacyCorpusRunner.Case(
                "ordinary", "sample", "", "", "", "", "", "fixture")).files(root, "sample/sub/run.ceylon", Set.of()).contains("sample/module.ceylon"));
    }

    @Test void incrementalOutputsReplaceOlderBinariesAndRetainEarlierDeclarations() throws Exception {
        var old = temp.resolve("old");
        var newer = temp.resolve("newer");
        var first = CeylonJvmCompiler.compile(List.of(
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("module.ceylon", "lib", "module lib \"1\" {}"),
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("package.ceylon", "lib", "shared package lib;"),
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("answer.ceylon", "lib", "shared Integer answer() => 1; shared Integer retained() => 40;")),
                RuntimeTestInputs.options(null, old), CeylonJvmCompiler.Observer.NONE);
        assertTrue(first.successful(), first.diagnostics().toString());
        var second = CeylonJvmCompiler.compile(List.of(
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("module.ceylon", "lib", "module lib \"1\" {}"),
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("answer.ceylon", "lib", "shared Integer answer() => 2;")),
                RuntimeTestInputs.options(null, newer), CeylonJvmCompiler.Observer.NONE);
        assertTrue(second.successful(), second.diagnostics().toString());
        var inputs = LegacyCorpusInputs.overlay(new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(
                List.of(old.resolve("classes"), newer.resolve("classes"))), temp.resolve("view"));
        Path output = temp.resolve("consumer");
        var consumer = CeylonJvmCompiler.compile(List.of(
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("module.ceylon", "app", "module app \"1\" { import lib \"1\"; }"),
                new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("total.ceylon", "app",
                        "import lib { answer, retained } shared Integer total() => answer() + retained();")),
                RuntimeTestInputs.options(null, output, inputs), CeylonJvmCompiler.Observer.NONE);
        assertTrue(consumer.successful(), consumer.diagnostics().toString());
        var paths = new ArrayList<>(inputs.classPath()); paths.add(output.resolve("classes"));
        try (var loader = RuntimeTestInputs.loader(paths.toArray(Path[]::new))) {
            assertEquals(42L, loader.loadClass("app.total_").getMethod("total").invoke(null));
        }
        try (var loader = RuntimeTestInputs.loader(old.resolve("classes"))) {
            assertEquals(1L, loader.loadClass("lib.answer_").getMethod("answer").invoke(null));
        }
    }

    @Test void omittedNativeContextReportsMissingImportsWithoutChangingTheBatch() throws Exception {
        Path root = temp.toAbsolutePath();
        Files.createDirectories(root.resolve("sample/sub"));
        Files.writeString(root.resolve("sample/module.ceylon"), """
                native("jvm") module sample "1" {
                    import java.base "7";
                    import ceylon.math "1.3.4-SNAPSHOT";
                    import maven:"javax.validation:validation-api" "1.1.0.Final";
                }
                """);
        var source = new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("sample/sub/run.ceylon", "sample.sub", "void run() {}");
        var batch = List.of(source);
        var omitted = LegacyCorpusContext.omittedNativeModule(root, batch, source.sourceName(), Set.of());
        assertEquals(List.of("ceylon.math/1.3.4-SNAPSHOT", "javax.validation:validation-api/1.1.0.Final"), omitted.missing());
        assertEquals(List.of(source), batch);
        var descriptor = new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("sample/module.ceylon", "sample", Files.readString(root.resolve("sample/module.ceylon")));
        assertNull(LegacyCorpusContext.omittedNativeModule(root, List.of(source, descriptor), source.sourceName(), Set.of()));
        Files.writeString(root.resolve("sample/module.ceylon"), "module sample \"1\" {}");
        assertNull(LegacyCorpusContext.omittedNativeModule(root, batch, source.sourceName(), Set.of()));
    }

    @Test void timeoutAndAbruptWorkerDeathDoNotLoseFollowingCase() throws Exception {
        var good = LegacyCorpusRunner.cases().stream().filter(c -> c.id().equals("misc/MiscTests/testHelloWorld")).findFirst().orElseThrow();
        for (String mode : List.of("hang", "crash")) {
            Path root = temp.resolve(mode);
            try (var worker = new LegacyCorpusRunner.Worker(0, false, root, 60) {
                boolean first = true;
                @Override ArrayList<String> command() {
                    if (!first) return super.command();
                    first = false;
                    var command = LegacyCorpusRunner.javaCommand();
                    command.add("-cp"); command.add(LegacyCorpusRunner.classPath());
                    command.add(Fault.class.getName()); command.add(mode);
                    return command;
                }
            }) {
                var bad = new LegacyCorpusRunner.Case(mode, "fault", "", "", "", "", "", "fault injection");
                var failure = worker.run(bad);
                assertFalse(failure.passed());
                assertTrue(failure.cause().startsWith(mode.equals("hang") ? "timeout:" : "worker crash:"), failure.toString());
                assertEquals(failure, LegacyCorpusRunner.Result.read(root.resolve("cases/" + mode + "/result.properties")));
                var next = worker.run(good);
                assertTrue(next.passed(), next.cause() + "\n" + next.detail());
            }
        }
    }

    public static class Fault {
        public static void main(String[] args) throws Exception {
            // Wait for dispatch so the parent reliably exercises the case rather than a broken stdin pipe.
            System.in.read();
            if (args[0].equals("crash")) Runtime.getRuntime().halt(17);
            Thread.sleep(180_000);
        }
    }
}
