package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CeylonJvmCompilerTest {
    @TempDir Path temp;

    @Test void jvmNativeSelectionIgnoresDynamicJavascriptBodies() throws Exception {
        run("""
                native Integer answer();
                native("jvm") Integer answer() => 42;
                native("js") Integer answer() { dynamic { return unavailable.answer; } }
                shared void run() { print(answer()); }
                """, "42\n");
    }

    @Test void libraryPreservesCaseDistinctPublicOwners() throws Exception {
        Path jar = temp.resolve("case.jar");
        var library = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("Case.ceylon", "api",
                "shared Integer parseUri() => 1; shared Integer parseURI() => 2;")), RuntimeTestInputs.libraryOptions(jar));
        assertTrue(library.successful(), library.diagnostics()::toString);
        var client = CeylonJvmCompiler.compile(List.of(new SourceUnit("run.ceylon", "client",
                "import api { parseUri, parseURI } shared void run() { print(parseUri()+parseURI()); }")),
                RuntimeTestInputs.options(new EntryPoint("client", "run"), temp.resolve("client"),
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(jar))));
        assertTrue(client.successful(), client.diagnostics()::toString);
        try (var loader = RuntimeTestInputs.loader(jar)) {
            assertEquals(1L, loader.loadClass("api.parseUri_").getMethod("parseUri").invoke(null));
            assertEquals(2L, loader.loadClass("api.parseURI_").getMethod("parseURI").invoke(null));
        }
    }

    @Test void primitiveTypeTestsAndJavaComprehensionBindingsRun() throws Exception {
        run("""
                import java.nio.file { Paths { path=get } }
                native shared void run();
                native("jvm") shared void run() {
                    Object val = "text";
                    print((val is String).string);
                    print([for (part in path("alpha/beta")) part.string]);
                }
                """, "true\n[alpha, beta]\n");
    }

    @Test void checkedJavaCatchesPreserveOrderAndIdentityAcrossCeylonCalls() throws Exception {
        run("""
                import java.nio.file { NoSuchFileException }
                import java.io { IOException }
                native shared void run();
                native("jvm") shared void run() {
                    value original = NoSuchFileException("missing");
                    void fail() { throw original; }
                    try { fail(); }
                    catch (NoSuchFileException caught) { print(caught === original); }
                    catch (IOException caught) { print("wrong catch"); }
                }
                """, "true\n");
    }

    @Test void sourceCovarianceAndContravariantMutationShareOneRuntimeValue() throws Exception {
        run("""
                interface Read<out T> { shared formal T get(); }
                interface Write<in T> satisfies Read<Anything> { shared formal void set(T item); }
                interface ReadWrite<T> satisfies Read<T> & Write<T> {}
                class Cell<T>(variable T item) satisfies ReadWrite<T> {
                    shared actual T get() => item;
                    shared actual void set(T next) { item = next; }
                }
                shared void run() {
                    value cell = Cell(1);
                    Read<Integer> reader = cell;
                    Write<Integer> writer = cell;
                    writer.set(42);
                    Read<Anything> wide = writer;
                    print(reader.get()); print(wide.get());
                }
                """, "42\n42\n");
    }

    @Test void separatelyCompiledInterfacesRetainFormalAndDefaultMembers() throws Exception {
        Path api = temp.resolve("api.jar"), client = temp.resolve("client.jar");
        var library = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("Counter.ceylon", "api", """
                shared interface Counter {
                    shared formal Integer count;
                    shared default String label => "base";
                }
                shared Integer offset => 2;
                """)), RuntimeTestInputs.libraryOptions(api));
        assertTrue(library.successful(), library.diagnostics()::toString);
        var consumer = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("Answer.ceylon", "client", """
                import api { Counter, offset }
                class Impl() satisfies Counter {
                    count => 7;
                    shared actual String label => "client";
                }
                shared Integer answer() {
                    value counter = Impl();
                    assert (counter.label == "client");
                    return counter.count + offset;
                }
                """)), RuntimeTestInputs.libraryOptions(client, new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(api))));
        assertTrue(consumer.successful(), consumer.diagnostics()::toString);
        try (var loader = RuntimeTestInputs.loader(api, client)) {
            assertEquals(9L, loader.loadClass("client.answer_").getMethod("answer").invoke(null));
        }
    }

    @Test void constructorGetterWrappersKeepTheirInterfaceResult() throws Exception {
        run("""
                final class Choice of left|right {
                    shared actual String string;
                    shared new left { string => "left"; }
                    shared new right { string => "right"; }
                }
                shared void run() { print(Choice.left.string); print(Choice.right.string); }
                """, "left\nright\n");
    }

    @Test void javaObjectArrayValueAccessAndVariadicConversionsRun() throws Exception {
        run("""
                import java.math { BigDecimal }
                import java.nio.file { CopyOption, StandardCopyOption }
                import java.util { ArrayList, Collections { addAll } }
                native shared void run();
                native("jvm") shared void run() {
                    value values = BigDecimal("7").divideAndRemainder(BigDecimal("2")).array;
                    print(values[0]?.string);
                    print(values[1]?.string);
                    value options = ArrayList<CopyOption>();
                    addAll(options, *[StandardCopyOption.copyAttributes, StandardCopyOption.replaceExisting]);
                    print(options.size());
                }
                """, "3\n1\n2\n");
    }

    @Test void entrylessLibraryPublishesAJarUsableByJavaAndCeylon() throws Exception {
        Path jar = temp.resolve("library.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("Answer.ceylon", "api",
                "shared class Answer(shared Integer number) { shared Integer twice() => number*2; }")),
                RuntimeTestInputs.libraryOptions(jar));
        assertTrue(result.successful(), result.diagnostics()::toString);
        assertNull(result.mainClass());
        assertEquals(List.of(jar), result.artifacts());
        Path javaSource = temp.resolve("Consumer.java");
        Files.writeString(javaSource, "public class Consumer { public static void main(String[] args) { System.out.println(new api.Answer(21L).twice()); } }");
        Path classes = Files.createDirectory(temp.resolve("consumer"));
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-proc:none", "-classpath", RuntimeTestInputs.classPath(jar.toString()),
                "-d", classes.toString(), javaSource.toString()));
        Path log = temp.resolve("java.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", RuntimeTestInputs.classPath(classes+java.io.File.pathSeparator+jar), "Consumer")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue(), Files.readString(log));
            assertEquals("42\n", Files.readString(log).replace("\r\n", "\n"));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
        var client = CeylonJvmCompiler.compile(List.of(new SourceUnit("run.ceylon", "client",
                "import api { Answer } native shared void run(); native(\"jvm\") shared void run() { print(Answer(21).twice()); }")),
                RuntimeTestInputs.options(new EntryPoint("client", "run"), temp.resolve("client"),
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(jar))));
        assertTrue(client.successful(), client.diagnostics()::toString);
        assertThrows(FileAlreadyExistsException.class, () -> CeylonJvmCompiler.compileLibrary(
                List.of(new SourceUnit("unused.ceylon", "api", "shared class Unused() {}")), RuntimeTestInputs.libraryOptions(jar)));
    }

    @Test void stockJavaGenericErasurePreservesSlicesAndIterableDefaults() throws Exception {
        run("""
                class Numbers() satisfies {Integer*} {
                    shared actual Iterator<Integer> iterator() => [1,2].iterator();
                }
                shared void run() {
                    print([1,2,3][1..2]);
                    print(Numbers().map((Integer n) => n*2).sequence());
                    value calls = Numbers()*.plus;
                    print(calls(10).sequence());
                }
                """, "[2, 3]\n[2, 4]\n[11, 12]\n");
    }

    @Test void byteConversionParsesTheMinimumIntegerWithItsSign() throws Exception {
        run("shared void run() { print(-9223372036854775808); print(Byte(-9223372036854775808).signed); }",
                "-9223372036854775808\n0\n");
    }

    @Test void nativeSmallResultsUseCeylonArithmeticWidth() throws Exception {
        run("shared void run() { Character face='\\{#01F600}'; print(face.hash*face.hash); print(face.integer*face.integer); variable Integer count=0; print(count++); print(++count); print(--count); print(count--); print(count); }",
                "16515334144\n16515334144\n0\n2\n1\n1\n0\n");
    }

    @Test void covariantEmptyTailKeepsItsRuntimeConversion() throws Exception {
        run("Empty tail([Integer] input) => input.rest; shared void run() { print(tail([1]).empty); }", "true\n");
    }

    @Test void genericNamedCallRetainsItsErasedJavaResultBeforeUnboxing() throws Exception {
        run("""
                Absent|Value first<Value,Absent>(Iterable<Value,Absent> values)
                        given Absent satisfies Null => values.first;
                shared void run() { Integer selected=first { for (x in 1..5) x }; print(selected); }
                """, "1\n");
    }

    @Test void languageSourceModelsUseTheHistoricalBoxingConvention() throws Exception {
        run("""
                shared void run() {
                    String text = "hello";
                    String upper = text.uppercased;
                    print(upper);
                    Integer power = 2^0;
                    print(power);
                    Integer ordinal = 'a'.integer;
                    print(ordinal);
                }
                """, "HELLO\n1\n97\n");
    }

    @Test void languageInterfacesWithoutBinaryCompanionsDoNotRequireThem() throws Exception {
        run("""
                class Amount(shared Integer amount) satisfies Summable<Amount> {
                    shared actual Amount plus(Amount other) => Amount(amount+other.amount);
                }
                shared void run() { print((Amount(2)+Amount(3)).amount); }
                """, "5\n");
    }

    @Test void genericCallsRetainInstanceOuterInterfaceAndDefaultDelegateReceivers() throws Exception {
        run("""
                T top<T>(T item, Boolean unused=true) => item;
                interface Supply {
                    shared default T supply<T>(T item, Boolean unused=true) => item;
                    T hidden<T>(T item) => item;
                    shared String expose() => hidden("private");
                }
                class Outer() satisfies Supply {
                    T identity<T>(T item, Boolean unused=true) => item;
                    shared class Inner() { shared String text() => identity("outer"); }
                    shared String text() => identity("instance")+":"+supply("interface")+":"+expose()+":"+Inner().text();
                }
                shared void run() { print(top("top")); print(Outer().text()); }
                """, "top\ninstance:interface:private:outer\n");
    }

    @Test void binaryErasureFlagsKeepSpreadElementResultsScalar() throws Exception {
        run("""
                shared void run() {
                    value plus = [1,2]*.plus;
                    for (n in plus(5)) { print(n); }
                    value times = plus(5)*.times;
                    for (n in times(2)) { print(n); }
                }
                """, "6\n7\n12\n14\n");
    }

    @Test void keywordPackageUsesTheLegacyBinaryNamespace() throws Exception {
        run("shared void run() { print(\"keyword-ok\"); }", "keyword-ok\n", "sample.static.goto");
    }

    @Test void helloWorld() throws Exception {
        run("shared void run() { print(\"Hello, world!\"); }", "Hello, world!\n");
    }

    @Test void nativeHeaderRunsOnlyTheJvmImplementation() throws Exception {
        run("native shared Integer answer(); "
                + "native(\"jvm\") shared Integer answer() => 42; "
                + "native(\"js\") shared Integer answer() => 0; "
                + "shared void run() { print(answer()); }", "42\n");
    }

    @Test void descriptorsAndExplicitSourceModuleImportsRun() throws Exception {
        run(List.of(
                new SourceUnit("helper/module.ceylon", "helper", "module helper \"1\" {}"),
                new SourceUnit("helper/package.ceylon", "helper", "shared package helper;"),
                new SourceUnit("helper/answer.ceylon", "helper", "shared Integer answer => 42;"),
                new SourceUnit("app/module.ceylon", "app", "module app \"1\" { import helper \"1\"; }"),
                new SourceUnit("app/package.ceylon", "app", "shared package app;"),
                new SourceUnit("app/run.ceylon", "app", "import helper { answer } shared void run() { print(answer); }")),
                "42\n", "app");
    }

    @Test void arithmeticAndTemplate() throws Exception {
        run("""
                Integer calculate(Integer a, Integer b) => a * 2 + b;
                shared void run() {
                    value result = calculate(6, 3);
                    print("result = ``result``");
                }
                """, "result = 15\n");
    }

    @Test void classAttributeAndMethod() throws Exception {
        run("""
                shared class Greeting(shared String name) {
                    shared String greeting = "Hello, ``name``!";
                    shared String message() => greeting;
                }
                shared void run() { print(Greeting("Ceylon").message()); }
                """, "Hello, Ceylon!\n");
    }

    @Test void rangeLoop() throws Exception {
        run("shared void run() { for (i in 1..3) { print(i); } }", "1\n2\n3\n");
    }

    private void run(String source, String expected) throws Exception {
        run(source, expected, "taskfour");
    }

    private void run(String source, String expected, String packageName) throws Exception {
        run(List.of(new SourceUnit("run.ceylon", packageName, source)), expected, packageName);
    }

    private void run(List<SourceUnit> sources, String expected, String packageName) throws Exception {
        var output = temp.resolve("output");
        var result = CeylonJvmCompiler.compile(sources,
                RuntimeTestInputs.options(new EntryPoint(packageName, "run"), output));
        assertTrue(result.successful(), () -> result.diagnostics().toString());
        var log = temp.resolve("run.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", RuntimeTestInputs.classPath(output.resolve("classes").toString()), result.mainClass())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "Program timed out");
            String text = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text);
            assertEquals(expected, text);
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
        if (!packageName.equals("taskfour")) return;
        // Retain a reviewable generated source sample under the ignored build directory.
        var sample = Path.of("build/task4-samples", expected.startsWith("Hello, world") ? "hello" :
                expected.startsWith("result") ? "arithmetic" : expected.startsWith("Hello") ? "class" : "range");
        Files.createDirectories(sample);
        try (var files = Files.walk(output.resolve("src"))) {
            for (var file : files.filter(Files::isRegularFile).toList())
                Files.copy(file, sample.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
