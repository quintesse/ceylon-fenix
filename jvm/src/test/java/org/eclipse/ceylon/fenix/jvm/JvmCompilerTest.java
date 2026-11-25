package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class JvmCompilerTest {
    @TempDir Path dir;
    private int sequence;
    private SourceUnit source(String text) { return new SourceUnit("test.ceylon", "", text); }
    private JvmCompileOptions options(String name) {
        return new JvmCompileOptions(new EntryPoint("", name), dir.resolve("app" + sequence++));
    }
    private JvmCompileResult compile(String text) throws Exception {
        return CeylonJvmCompiler.compile(List.of(source(text)), options("run"));
    }
    private String run(JvmCompileResult result) throws Exception {
        assertTrue(result.successful(), result.diagnostics().toString());
        Path classes = result.artifacts().stream().filter(p -> p.toString().endsWith("Program.class")).findFirst().orElseThrow();
        classes = classes.getParent().getParent().getParent().getParent().getParent().getParent();
        var log = dir.resolve("run" + sequence++ + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "--class-path", classes.toString(), result.mainClass()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Application timed out"); }
        assertEquals(0, process.exitValue(), Files.readString(log));
        return Files.readString(log).replace("\r\n", "\n");
    }
    private void output(String body, String expected) throws Exception { assertEquals(expected, run(compile(body))); }

    @Test void protocolDemandOmitsDocumentationEdgesAndNativeInputs() throws Exception {
        var selected=new ArrayList<String>();
        var source=source("""
            class Step() satisfies Ordinal<Step>{shared actual Step successor=>this;shared actual Step predecessor=>this;}
            class Bits() satisfies Binary<Bits>{shared actual Bits not=>this;
                shared actual Bits leftLogicalShift(Integer k)=>this;shared actual Bits rightLogicalShift(Integer k)=>this;
                shared actual Bits rightArithmeticShift(Integer k)=>this;shared actual Bits and(Bits x)=>this;shared actual Bits or(Bits x)=>this;
                shared actual Bits xor(Bits x)=>this;shared actual Boolean get(Integer i)=>true;shared actual Bits set(Integer i,Boolean bit)=>this;shared actual Bits flip(Integer i)=>this;}
            shared void run(){value x=Bits();print(x.set(2)===x);print(x.clear(1)===x);value step=Step();print(step.successor===step);}
            """);
        var result=CeylonJvmCompiler.compile(List.of(source),options("run"),app->{
            for(var object:app.objects()) if(object.location().source().contains("bootstrap/")) selected.add(object.location().source().substring(object.location().source().lastIndexOf('/')+1));
            assertTrue(app.boxes().isEmpty());return new JavaEmitter().emit(app);
        },stage->{});
        assertEquals("true\ntrue\ntrue\n",run(result));assertEquals(Set.of("Ordinal.ceylon","Binary.ceylon"),new HashSet<>(selected));
        var output=result.artifacts().stream().filter(p->p.toString().endsWith("source-map.tsv")).findFirst().orElseThrow().getParent();
        assertFalse(Files.exists(output.resolve("classes/ceylon")));assertFalse(Files.exists(output.resolve("native-origins.tsv")));
        var map=Files.readString(output.resolve("source-map.tsv"));assertTrue(map.contains("/Binary.ceylon\t77\t"));assertTrue(map.contains("/Binary.ceylon\t83\t"));
    }

    @Test void squaresAndHello() throws Exception {
        var squares = compile(Files.readString(Path.of("../examples/jvm/squares.ceylon")));
        assertEquals("sum of squares: 55\ntrue\n-2\n-1\n", run(squares));
        Path generated = squares.artifacts().stream().filter(p -> p.toString().endsWith("Program.java")).findFirst().orElseThrow();
        String java = Files.readString(generated);
        assertTrue(java.contains("\"sum of squares: \" + "));
        assertFalse(java.contains("StringBuilder"), java);
        output(Files.readString(Path.of("../examples/hello.ceylon")), "Hello\n");
    }
    @Test void typedCatchSupportsFallthroughAndRethrowsTheOriginalInstance() throws Exception {
        var witness = new SourceUnit("overflow-oracle.ceylon", "", """
                import ceylon.language { Failure=OverflowException }
                String message() { print("message"); return "once"; }
                shared void run() {
                    value saved = Failure(message());
                    try { print("normal"); } catch (Failure ignored) { print("wrong"); }
                    try {
                        try { throw saved; } catch (Failure first) {
                            print(first === saved);
                            throw first;
                        } finally {
                            print("rethrow cleanup");
                        }
                    } catch (Failure last) {
                        print(last === saved);
                    } finally {
                        try { throw saved; } catch (Failure local) { print(local === saved); }
                        print("matched cleanup");
                    }
                    try { print("fallthrough"); } catch (Failure ignored) { print("wrong"); }
                    finally {
                        value label = () { return "normal cleanup"; };
                        print(label());
                        for (index in 0..2) {
                            if (index == 0) { continue; }
                            print(index);
                            break;
                        }
                    }
                    print("done");
                }
                """);
        var options = options("run");
        var compiled = CeylonJvmCompiler.compile(List.of(witness), options);
        assertEquals("message\nnormal\ntrue\nrethrow cleanup\ntrue\ntrue\nmatched cleanup\nfallthrough\nnormal cleanup\n1\ndone\n",
                run(compiled));
        var map = Files.readString(options.outputDirectory().resolve("source-map.tsv"));
        for (String position : List.of("7\t15", "7\t30", "9\t13", "10\t11", "11\t13", "13\t7", "15\t7", "20\t5"))
            assertTrue(map.contains("\toverflow-oracle.ceylon\t" + position + "\n"), map);
    }

    @Test void unsupportedExceptionShapesStopBeforeEmissionAndPublication() throws Exception {
        var bodies = List.of(
                "try { print(1); } catch (Exception failure) {}",
                "try { print(1); } catch (Throwable failure) {}",
                "try { print(1); } catch (value failure) {}",
                "try { print(1); } catch (OverflowException first) {} catch (Exception second) {}",
                "try { print(1); } catch (OverflowException|AssertionError failure) {}",
                "try (value resource = nothing) { print(1); } finally {}",
                "try { print(1); } finally { return; }",
                "try { print(1); } finally { throw AssertionError(\"escaping\"); }",
                "while (true) { try {} finally { break; } }",
                "while (true) { try {} finally { continue; } }",
                "try { print(1); } catch (Exception failure) {} finally {}",
                "try { print(1); } catch (OverflowException first) {} catch (Exception second) {} finally {}",
                "try { print(1); } catch (OverflowException failure) {} finally { return; }",
                "try { print(1); } catch (OverflowException failure) {} finally { throw OverflowException(\"escaping\"); }",
                "try { print(1); } catch (OverflowException failure) {} finally { try { throw OverflowException(\"inner\"); } catch (OverflowException inner) { throw inner; } }",
                "try {} catch (OverflowException ignored) {} finally { try { throw AssertionError(\"escapes\"); } catch (OverflowException wrong) {} }",
                "try {} catch (AssertionError ignored) {} finally { try { throw OverflowException(\"escapes\"); } catch (AssertionError wrong) {} }",
                "while (true) { try {} catch (OverflowException failure) {} finally { break; } }",
                "while (true) { try {} catch (OverflowException failure) {} finally { continue; } }",
                "try (value resource = nothing) {} catch (OverflowException failure) {}",
                "try (value resource = nothing) {} catch (OverflowException failure) {} finally {}",
                "throw;",
                "value failure = OverflowException();",
                "value failure = OverflowException { message = \"named\"; };",
                "variable OverflowException failure = OverflowException(\"mutable\");",
                "value failure = AssertionError(\"cause\", null);",
                "value failure = AssertionError { message = \"named\"; };",
                "variable AssertionError failure = AssertionError(\"mutable\");",
                "try { assert (false); } catch (AssertionError failure) { print(failure.message); }");
        var program = new StringBuilder();
        for (int i = 0; i < bodies.size(); i++) {
            program.append("void probe").append(i).append("() { ").append(bodies.get(i)).append(" }\n");
        }
        program.append("shared void run() {}");
        var batch = options("run");
        var result = CeylonJvmCompiler.compile(List.of(source(program.toString())), batch,
                app -> fail("Unsupported exception shape reached emission"), stage -> fail("Unsupported exception shape published"));
        assertFalse(result.successful());
        assertTrue(result.artifacts().isEmpty());
        assertFalse(Files.exists(batch.outputDirectory()));
        for (int i = 0; i < bodies.size(); i++) {
            int line = i + 1;
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.severity() == Diagnostic.Severity.ERROR && d.sourceName().equals("test.ceylon")
                    && d.line() == line && d.column() > 0), () -> bodies.get(line - 1) + " " + result.diagnostics());
        }

        var options = options("run");
        var sibling = CeylonJvmCompiler.compile(List.of(source("""
                shared void run() {
                    try {} finally {
                        try { throw OverflowException("protected"); }
                        catch (OverflowException caught) { throw AssertionError("escapes"); }
                        catch (AssertionError sibling) {}
                    }
                }
                """)), options, app -> fail("Sibling catch escape reached emission"),
                stage -> fail("Sibling catch escape published"));
        assertFalse(sibling.successful());
        assertTrue(sibling.artifacts().isEmpty());
        assertFalse(Files.exists(options.outputDirectory()));
        assertTrue(sibling.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.line() == 4 && d.column() > 0 && d.message().contains("Explicit throw cannot leave a finally block")),
                sibling.diagnostics()::toString);

        var duplicateOptions = options("run");
        var duplicate = CeylonJvmCompiler.compile(List.of(source("""
                import ceylon.language { Overflow = OverflowException }
                shared void run() {
                    try {}
                    catch (OverflowException first) {}
                    catch (Overflow second) {}
                }
                """)), duplicateOptions, app -> fail("Duplicate catch reached emission"),
                stage -> fail("Duplicate catch published"));
        assertFalse(duplicate.successful());
        assertTrue(duplicate.artifacts().isEmpty());
        assertFalse(Files.exists(duplicateOptions.outputDirectory()));
        assertTrue(duplicate.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC
                && d.line() == 5 && d.column() > 0 && d.message().contains("already handled by earlier catch clause")),
                duplicate.diagnostics()::toString);
    }

    @Test void multipleExactCatchesCoverOnlyTheirProtectedBlockAndKeepIdentity() throws Exception {
        output("""
                import ceylon.language { Overflow = OverflowException, Assertion = AssertionError }
                shared void run() {
                    value overflow = Overflow("overflow");
                    value assertion = Assertion("assertion");
                    try {
                        try {
                            try { print("protected"); throw assertion; }
                            catch (Overflow wrong) { print("BAD"); }
                        } catch (Assertion first) {
                            print(first === assertion);
                            throw first;
                        } catch (Overflow wrong) { print("BAD"); }
                        finally { print("rethrow cleanup"); }
                    } catch (Assertion last) { print(last === assertion); }

                    try {
                        try { throw overflow; }
                        catch (Overflow first) { print(first === overflow); throw assertion; }
                        catch (Assertion wrong) { print("BAD"); }
                        finally { print("sibling cleanup"); }
                    } catch (Assertion escaped) { print(escaped === assertion); }

                    try { print("normal"); }
                    catch (Overflow ignored) { print("BAD"); }
                    catch (Assertion ignored) { print("BAD"); }
                    finally {
                        for (index in 0..1) {
                            try {
                                if (index == 0) { throw overflow; }
                                throw assertion;
                            } catch (Overflow local) { print(local === overflow); }
                            catch (Assertion local) { print(local === assertion); }
                            finally { print("matched cleanup"); }
                        }
                        try {
                            try { throw overflow; }
                            catch (Overflow local) { throw assertion; }
                            catch (Assertion wrong) { print("BAD"); }
                        } catch (Assertion enclosing) { print(enclosing === assertion); }
                    }
                    print("done");
                }
                """, """
                protected
                true
                rethrow cleanup
                true
                true
                sibling cleanup
                true
                normal
                true
                matched cleanup
                true
                matched cleanup
                true
                done
                """);
    }

    @Test void exactAssertionErrorCatchPreservesIdentityAndCleanupAcrossOtherHandlers() throws Exception {
        var compiled = compile("""
                import ceylon.language { Failure=AssertionError }
                class AssertionError(shared String text) {}
                String message() { print("message"); return "once"; }
                Integer fail(Failure failure) { throw failure; }
                void enforce(Boolean passes) {
                    "generated failure"
                    assert (passes);
                }
                shared void run() {
                    print(AssertionError("source homonym").text);
                    value saved = Failure(message());
                    try {
                        try {
                            try {
                                print("protected");
                                print(fail(saved));
                                print("unexpected tail");
                            } catch (OverflowException wrong) { print("wrong overflow handler"); }
                        } catch (Failure first) {
                            print(first === saved);
                            throw first;
                        } finally { print("rethrow cleanup"); }
                    } catch (Failure last) {
                        print(last === saved);
                    } finally {
                        try {
                            try { throw saved; } catch (OverflowException wrong) { print("wrong cleanup handler"); }
                        } catch (Failure local) { print(local === saved); }
                        print("matched cleanup");
                    }
                    try {
                        enforce(false);
                        print("unexpected after assert");
                    } catch (Failure generated) { print("assertion handler"); }
                    print("done");
                }
                """);
        assertEquals("source homonym\nmessage\nprotected\ntrue\nrethrow cleanup\ntrue\ntrue\nmatched cleanup\nassertion handler\ndone\n",
                run(compiled));
        assertEquals(4, compiled.diagnostics().stream().filter(d -> d.severity() == Diagnostic.Severity.WARNING
                && d.line() > 0 && d.column() > 0 && d.message().contains("discouraged 'catch' type")
                && d.message().contains("is not a subtype of 'Exception'")).count(), compiled.diagnostics()::toString);
    }

    @Test void resourceProtocolDemandUsesIdentityAndThrowableMembersStayBounded() throws Exception {
        var homonyms = compile("""
                interface Destroyable { shared formal void destroy(String message); }
                class Lease() satisfies Destroyable {
                    shared actual void destroy(String message) { print(message); }
                }
                class Throwable(shared String cause) {}
                shared void run() {
                    Destroyable lease = Lease();
                    lease.destroy(Throwable("homonym").cause);
                }
                """);
        assertEquals("homonym\n", run(homonyms));
        var map = homonyms.artifacts().stream().filter(p -> p.endsWith("source-map.tsv")).findFirst().orElseThrow();
        var locations = Files.readString(map);
        for (String original : List.of("Usable", "Destroyable", "Obtainable"))
            assertFalse(locations.contains("ceylon/language/" + original + ".ceylon"), locations);
        var app = map.getParent().resolve("classes/ceylon/language");
        assertFalse(Files.exists(app));

        for (var example : Map.of(
                "throw failure;", "Explicit throw requires",
                "print(failure.message);", "Unsupported JVM scalar expression").entrySet()) {
            var target = options("run");
            var result = CeylonJvmCompiler.compile(List.of(source(
                    "void unsupported(Throwable failure) { " + example.getKey() + " } shared void run() {}")),
                    target, candidate -> fail("Unsupported Throwable operation reached emission"),
                    stage -> fail("Unsupported Throwable operation published"));
            assertFalse(result.successful());
            assertTrue(result.artifacts().isEmpty());
            assertFalse(Files.exists(target.outputDirectory()));
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.line() == 1 && d.column() > 0 && d.message().contains(example.getValue())),
                    result.diagnostics()::toString);
        }
    }

    @Test void destroyableResourcesPreserveAcquisitionCleanupAndFailureIdentity() throws Exception {
        var helper = new JavaInteropCompilerTest();
        helper.temp = dir;
        var dependency = dir.resolve("probe");
        helper.javac(dependency, "demo.ResourceProbe", """
                package demo;
                public final class ResourceProbe {
                    static RuntimeException primary;
                    static Error cleanup;
                    public static void failPrimary() { throw primary; }
                    public static void failCleanup() { throw cleanup; }
                }
                """);
        var observer = dir.resolve("observer");
        helper.javac(observer, "demo.ResourceObserver", """
                package demo;
                import java.lang.reflect.*;
                import java.util.*;
                import static demo.ResourceProbe.*;
                public final class ResourceObserver {
                    private static void arm() throws Exception {
                        primary = (RuntimeException) Class.forName("ceylon.language.OverflowException")
                                .getConstructor(String.class).newInstance("primary");
                        cleanup = (Error) Class.forName("ceylon.language.AssertionError")
                                .getConstructor(String.class).newInstance("cleanup");
                        primary.initCause(new Exception("cause"));
                    }
                    private static void check(Method operation, long mode, boolean fails, String label) throws Exception {
                        arm();
                        try {
                            operation.invoke(null, mode, fails);
                            throw new AssertionError("Expected " + label);
                        } catch (InvocationTargetException failure) {
                            var actual = failure.getCause();
                            var expected = fails ? primary : cleanup;
                            Throwable[] suppressed = actual.getSuppressed();
                            boolean correctSuppression = fails && mode == 1
                                    ? suppressed.length == 1 && suppressed[0] == cleanup : suppressed.length == 0;
                            if (actual != expected || !correctSuppression)
                                throw new AssertionError(label, actual);
                            System.out.println(label);
                        }
                    }
                    public static void main(String[] args) throws Exception {
                        arm();
                        Class<?> program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
                        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                        var operation = Arrays.stream(program.getDeclaredMethods())
                                .filter(m -> m.getReturnType() == void.class && Arrays.equals(m.getParameterTypes(),
                                        new Class<?>[] {long.class, boolean.class})).findFirst().orElseThrow();
                        operation.setAccessible(true);
                        check(operation, 1, false, "cleanup only");
                        check(operation, 1, true, "suppressed identity");
                        check(operation, 2, true, "self suppression skipped");
                    }
                }
                """, dependency);
        String source;
        try (var fixture = getClass().getResourceAsStream("/programs/single-destroyable.ceylon")) {
            source = new String(fixture.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        var compiled = helper.compile(source, dependency);
        var classes = helper.classes(compiled);
        var observed = helper.tool("java", "--limit-modules", "java.base", "--class-path",
                classes + File.pathSeparator + dependency + File.pathSeparator + observer, "demo.ResourceObserver");
        assertEquals(0, observed.exit(), observed.output());
        assertEquals("""
                argument fallthrough
                acquire fallthrough
                fallthrough
                destroy fallthrough normal
                acquire return
                destroy return normal
                return
                acquire loop 0
                destroy loop 0 normal
                acquire loop 1
                destroy loop 1 normal
                after loop
                acquire handler
                destroy handler failure
                user catch
                user finally
                acquire constructor failure
                constructor caught
                constructor finally
                argument failed
                argument caught
                argument finally
                acquire probe
                body
                destroy probe normal
                cleanup only
                acquire probe
                body
                destroy probe failure
                has cause
                suppressed identity
                acquire probe
                body
                destroy probe failure
                has cause
                self suppression skipped
                """, observed.output());
    }

    @Test void destroyableResourceAdmissionRejectsDeferredResourceForms() throws Exception {
        String prefix = """
                import ceylon.language { Reusable = Obtainable }
                class Lease() satisfies Destroyable { shared actual void destroy(Throwable? error) {} }
                class Lock() satisfies Reusable {
                    shared actual void obtain() {}
                    shared actual void release(Throwable? error) {}
                }
                class OtherLock() satisfies Reusable {
                    shared actual void obtain() {}
                    shared actual void release(Throwable? error) {}
                }
                Lease factory() => Lease();
                """;
        var unsupported = Map.of(
                "shared void run() { try (Reusable lock = Lock(), Lease()) {} }", "Obtainable resource must be the last",
                "shared void run() { Reusable first = Lock(); Reusable second = OtherLock(); try (first, second) {} }",
                       "Obtainable resource must be the last",
                "void use(Lock|OtherLock lock) { try (lock) {} } shared void run() {}", "exact admitted resource type",
                "shared void run() { try (lease = factory()) {} }", "resource must be obtainable",
                "shared void run() { Lease lease = Lease(); try (lease) {} }", "resource must be obtainable");
        long line = prefix.lines().count() + 1;
        for (var example : unsupported.entrySet()) {
            var target = options("run");
            var result = CeylonJvmCompiler.compile(List.of(source(prefix + example.getKey())), target,
                    app -> fail("Unsupported resource reached emission"), stage -> fail("Unsupported resource published"));
            assertFalse(result.successful());
            assertTrue(result.artifacts().isEmpty());
            assertFalse(Files.exists(target.outputDirectory()));
            var origin = example.getValue().equals("resource must be obtainable")
                    ? Diagnostic.Origin.SEMANTIC : Diagnostic.Origin.UNSUPPORTED;
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == origin
                    && d.line() == line && d.column() > 0 && d.message().contains(example.getValue())),
                    () -> example.getKey() + " " + result.diagnostics());
        }
    }

    @Test void obtainableResourcesReuseReceiversAndReleaseOnlyAfterSuccessfulObtain() throws Exception {
        output("""
                import ceylon.language { Reusable = Obtainable }
                class Lock(Boolean fail) satisfies Reusable {
                    variable Integer attempts = 0;
                    shared actual void obtain() {
                        attempts++;
                        print("obtain " + attempts.string);
                        if (fail) { throw OverflowException("obtain"); }
                    }
                    shared actual void release(Throwable? error) {
                        if (exists failure = error) { print("release failure " + attempts.string); }
                        else { print("release normal " + attempts.string); }
                    }
                }
                Lock observe(Lock item) { print("read"); return item; }
                Lock cannotRead() { print("read failed"); throw OverflowException("read"); }
                shared void run() {
                    Lock saved = Lock(false);
                    try (lock = observe(saved)) { print(lock === saved); }
                    Reusable protocol = saved;
                    value failure = OverflowException("body");
                    try (protocol) { print("body failure"); throw failure; }
                    catch (OverflowException observed) { print(observed === failure); }
                    finally { print("user finally"); }
                    try (lock = Lock(true)) { print("BAD"); }
                    catch (OverflowException problem) { print("failed obtain"); }
                    finally { print("obtain finally"); }
                    try (cannotRead()) { print("BAD"); }
                    catch (OverflowException problem) { print("failed expression"); }
                    try (Lock(false)) { print("fresh"); }
                }
                """, """
                read
                obtain 1
                true
                release normal 1
                obtain 2
                body failure
                release failure 2
                true
                user finally
                obtain 1
                failed obtain
                obtain finally
                read failed
                failed expression
                obtain 1
                fresh
                release normal 1
                """);
    }

    @Test void orderedResourceListsNestAcquisitionsAndPreserveSuppressionOrder() throws Exception {
        var helper = new JavaInteropCompilerTest();
        helper.temp = dir;
        var dependency = dir.resolve("probe");
        helper.javac(dependency, "demo.OrderedResourceProbe", """
                package demo;
                public final class OrderedResourceProbe {
                    static RuntimeException primary;
                    static Error destroyFailure;
                    static Error releaseFailure;
                    public static void failPrimary() { throw primary; }
                    public static void failDestroy() { throw destroyFailure; }
                    public static void failRelease() { throw releaseFailure; }
                }
                """);
        var observer = dir.resolve("observer");
        helper.javac(observer, "demo.OrderedResourceObserver", """
                package demo;
                import java.lang.reflect.*;
                import java.util.*;
                import static demo.OrderedResourceProbe.*;
                public final class OrderedResourceObserver {
                    private static void observe(Method operation, boolean bodyFails) throws Exception {
                        primary = (RuntimeException) Class.forName("ceylon.language.OverflowException")
                                .getConstructor(String.class).newInstance("primary");
                        var assertion = Class.forName("ceylon.language.AssertionError").getConstructor(String.class);
                        destroyFailure = (Error) assertion.newInstance("destroy");
                        releaseFailure = (Error) assertion.newInstance("release");
                        try {
                            operation.invoke(null, bodyFails);
                            throw new AssertionError("Expected a resource failure");
                        } catch (InvocationTargetException failure) {
                            var actual = failure.getCause();
                            var suppressed = actual.getSuppressed();
                            var expected = bodyFails ? primary : releaseFailure;
                            boolean suppression = bodyFails ? suppressed.length == 2
                                    && suppressed[0] == releaseFailure && suppressed[1] == destroyFailure
                                    : suppressed.length == 1 && suppressed[0] == destroyFailure;
                            if (actual != expected || !suppression)
                                throw new AssertionError("Wrong primary or suppression order", actual);
                            System.out.println(bodyFails ? "suppressed in order" : "cleanup became primary");
                        }
                    }
                    public static void main(String[] args) throws Exception {
                        Class<?> program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
                        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                        var operation = Arrays.stream(program.getDeclaredMethods())
                                .filter(m -> m.getReturnType() == void.class && Arrays.equals(m.getParameterTypes(),
                                        new Class<?>[] {boolean.class})).findFirst().orElseThrow();
                        operation.setAccessible(true);
                        observe(operation, true);
                        observe(operation, false);
                    }
                }
                """, dependency);
        String source;
        try (var fixture = getClass().getResourceAsStream("/programs/ordered-resources.ceylon")) {
            source = new String(fixture.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        var compiled = helper.compile(source, dependency);
        var classes = helper.classes(compiled);
        var observed = helper.tool("java", "--limit-modules", "java.base", "--class-path",
                classes + File.pathSeparator + dependency + File.pathSeparator + observer, "demo.OrderedResourceObserver");
        assertEquals(0, observed.exit(), observed.output());
        assertEquals("""
                acquire first
                acquire first second
                read first second
                obtain
                return body
                release normal
                destroy first second normal
                destroy first normal
                first second
                acquire outer
                acquire failed constructor
                destroy outer failure
                constructor caught
                constructor finally
                acquire argument outer
                argument failed
                destroy argument outer failure
                argument caught
                acquire left
                acquire right
                read right
                obtain
                destroy right failure
                destroy left failure
                obtain caught
                obtain finally
                acquire old
                acquire new
                obtain
                suppression body
                release failure
                destroy new failure
                destroy old failure
                suppressed in order
                acquire old
                acquire new
                obtain
                suppression body
                release normal
                destroy new failure
                destroy old failure
                cleanup became primary
                """, observed.output());
    }

    @Test void nothingBlockGettersUseCheckedIdentityAndTheirOwnAssertionSource() throws Exception {
        var witness = new SourceUnit(VerifiedNothingGetter.SOURCE, "", """
                import ceylon.language { unused=nothing }
                Nothing unavailable {
                    print("source getter");
                    "source failure"
                    assert (false);
                }
                Nothing nothing {
                    print("source homonym");
                    throw OverflowException("homonym");
                }
                String readSource() => unavailable;
                String readHomonym() => nothing;
                shared void run() {
                    try { print(readSource()); } catch (AssertionError e) { print("source caught"); }
                    try { print(readHomonym()); } catch (OverflowException e) { print("homonym caught"); }
                }
                """);
        var options = options("run");
        var compiled = CeylonJvmCompiler.compile(List.of(witness), options, app -> {
            assertEquals(3, app.values().size());
            assertTrue(app.values().stream().noneMatch(ScalarIr.TopLevelValue::stored));
            var original = app.values().stream().map(ScalarIr.TopLevelValue::initializer)
                    .filter(getter -> getter.location().source().equals(VerifiedNothingGetter.SOURCE))
                    .findFirst().orElseThrow();
            assertEquals(1, original.body().size());
            var raise = original.body().getFirst();
            assertEquals("throw", raise.operation());
            assertEquals(new ScalarIr.Location(VerifiedNothingGetter.SOURCE, 21, 13), raise.location());
            var error = assertInstanceOf(ScalarIr.ConstructExpr.class, raise.expression());
            assertEquals(LanguageRuntime.ASSERTION_ERROR, error.binding());
            var message = assertInstanceOf(ScalarIr.StringTemplate.class, error.arguments().getFirst());
            assertEquals(3, message.parts().size());
            assertEquals("Assertion failed: nothing may not be evaluated",
                    assertInstanceOf(ScalarIr.StringLiteral.class, message.parts().getFirst()).value());
            assertInstanceOf(ScalarIr.LineSeparator.class, message.parts().get(1));
            assertEquals("\tviolated false", assertInstanceOf(ScalarIr.StringLiteral.class, message.parts().getLast()).value());
            return new JavaEmitter().emit(app);
        }, stage -> {});
        assertEquals("source getter\nsource caught\nsource homonym\nhomonym caught\n", run(compiled));
        var map = Files.readString(options.outputDirectory().resolve("source-map.tsv"));
        assertTrue(map.contains("\t" + VerifiedNothingGetter.SOURCE + "\t21\t13\n"), map);
        assertTrue(map.contains("\tuser:" + VerifiedNothingGetter.SOURCE + "\t11\t24\n"), map);

        var invalid = options("run");
        var rejected = CeylonJvmCompiler.compile(List.of(source("""
                String normalGetter { return "ok"; }
                Nothing unsupportedGetter { assert (true, false); }
                shared void run() {}
                """)), invalid, app -> fail("Rejected getters reached emission"), stage -> fail("Rejected getters published"));
        assertFalse(rejected.successful(), rejected.diagnostics().toString());
        assertTrue(rejected.artifacts().isEmpty());
        assertFalse(Files.exists(invalid.outputDirectory()));
        for (int line = 1; line <= 2; line++) {
            int target = line;
            assertTrue(rejected.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.line() == target && d.column() > 0), rejected.diagnostics().toString());
        }
    }

    @Test void catchlessFinallyHandlesBodyCompletionAndCleanupFailure() throws Exception {
        output("""
                Integer marked() { print("calculate"); return 7; }
                Integer getResult() {
                    try {
                        try { return marked(); }
                        finally { print("return inner cleanup"); }
                    } finally { print("return outer cleanup"); }
                }
                void fail(OverflowException problem) {
                    print("throw");
                    throw problem;
                }
                Integer replaceReturn(OverflowException replacement) {
                    try { return marked(); }
                    finally { fail(replacement); }
                }
                shared void run() {
                    try { value scoped = "body"; print(scoped); }
                    finally { value scoped = "fallthrough cleanup"; print(scoped); }
                    print(getResult());
                    for (index in 0..3) {
                        try {
                            if (index == 0) { continue; }
                            if (index == 2) { break; }
                            print("loop body " + index.string);
                        } finally { print("loop cleanup " + index.string); }
                        print("loop tail " + index.string);
                    }
                    value original = OverflowException("original");
                    value replacement = OverflowException("replacement");
                    try {
                        try { fail(original); }
                        finally { print("error cleanup"); }
                    } catch (OverflowException caught) { print(caught === original); }
                    try {
                        try { fail(original); }
                        finally { fail(replacement); }
                    } catch (OverflowException caught) { print(caught === replacement); }
                    try { print(replaceReturn(replacement)); }
                    catch (OverflowException caught) { print(caught === replacement); }
                    try {
                        for (index in 0..2) {
                            try { print("continue " + index.string); continue; }
                            finally { fail(replacement); }
                        }
                    } catch (OverflowException caught) { print(caught === replacement); }
                    print("done");
                }
                """, """
                body
                fallthrough cleanup
                calculate
                return inner cleanup
                return outer cleanup
                7
                loop cleanup 0
                loop body 1
                loop cleanup 1
                loop tail 1
                loop cleanup 2
                throw
                error cleanup
                true
                throw
                throw
                true
                calculate
                throw
                true
                continue 0
                throw
                true
                done
                """);
    }

    @Test void scalarAssertionFailureIncludesLegacyOperandDetails() throws Exception {
        var options = options("run");
        var compiled = CeylonJvmCompiler.compile(List.of(source("""
                void different() { assert (1 == 2.0); }
                void truth() { assert (true == false); }
                void bounds() { assert (2 < 1 < 3); }
                void first() { assert (false, true); }
                shared void run() {}
                """)), options);
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var map = Files.readString(options.outputDirectory().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t1\t"), map);
        var java = Files.readAllLines(options.outputDirectory().resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        var methods = java.stream().filter(line -> line.startsWith("private static void ") && line.endsWith("() {"))
                .map(line -> line.substring("private static void ".length(), line.indexOf('('))).toList();
        assertEquals(5, methods.size());
        var messages = List.of(List.of(
                        "Assertion failed", "\tviolated 1 == 2.0", "\t\tleft-hand expression is 1", "\t\tright-hand expression is 2.0",
                        "\t\tleft-hand expression has type ceylon.language::Integer", "\t\tright-hand expression has type ceylon.language::Float"),
                List.of("Assertion failed", "\tviolated true == false", "\t\tleft-hand expression is true", "\t\tright-hand expression is false",
                        "\t\tleft-hand expression has type ceylon.language::true", "\t\tright-hand expression has type ceylon.language::false"),
                List.of("Assertion failed", "\tviolated 2 < 1 < 3", "\t\tleft-hand expression is 2",
                        "\t\tmiddle expression is 1", "\t\tright-hand expression is 3"),
                List.of("Assertion failed", "\tviolated false", "\tuntested true"));
        var urls = new java.net.URL[]{options.outputDirectory().resolve("classes").toUri().toURL()};
        try (var loader = new java.net.URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            var program = loader.loadClass(compiled.mainClass());
            var error = loader.loadClass("ceylon.language.AssertionError");
            for (int i = 0; i < messages.size(); i++) {
                var method = program.getDeclaredMethod(methods.get(i));
                method.setAccessible(true);
                var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(null)).getCause();
                assertSame(error, failure.getClass());
                assertEquals(String.join(System.lineSeparator(), messages.get(i)), failure.getMessage());
            }
        }
    }

    @Test void assertionRequiresScalarBooleanConditionsAndLiteralDescription() throws Exception {
        for (var example : List.of(
                Map.entry("String? text = null; assert (!exists text);", "positive exists or is bindings"),
                Map.entry("String? text = null; assert (true, !exists text);", "positive exists or is bindings"),
                Map.entry("Integer? number = 1; assert (exists number);", "exact String? input"),
                Map.entry("String? text = null; assert (is String text);", "exact Integer|String input"),
                Map.entry("Integer|String token = 1; assert (true, !is Integer token);", "positive exists or is bindings"),
                Map.entry("Integer|String token = 1; assert (is String token, true);", "exact Integer|String input"),
                Map.entry("Integer? token = 1; assert (is Integer token);", "exact Integer|String input"),
                Map.entry("Integer i = 1; assert (i);", "not assignable"),
                Map.entry("\"computed ``1``\" assert (true);", "literal anonymous description"))) {
            var options = options("run");
            var compiled = CeylonJvmCompiler.compile(List.of(source("shared void run() { " + example.getKey() + " }")),
                    options, app -> fail("Rejected assertion reached emission"), stage -> fail("Rejected assertion published"));
            assertFalse(compiled.successful());
            assertFalse(Files.exists(options.outputDirectory()));
            assertTrue(compiled.artifacts().isEmpty());
            assertTrue(compiled.diagnostics().stream().anyMatch(d -> d.line() == 1 && d.column() > 0
                    && d.message().contains(example.getValue())), compiled.diagnostics()::toString);
        }
        for (var prefix : List.of("", " assert (true);")) {
            var options = options("run");
            var compiled = CeylonJvmCompiler.compile(List.of(source("""
                    String? readLabel() => "available";
                    class Example() {%s
                        assert (exists label = readLabel());
                        shared String show() => label;
                    }
                    shared void run() { print(Example().show()); }
                    """.formatted(prefix))), options, app -> fail("Initializer binding reached emission"),
                    stage -> fail("Initializer binding published"));
            assertFalse(compiled.successful());
            assertFalse(Files.exists(options.outputDirectory()));
            assertTrue(compiled.artifacts().isEmpty());
            assertTrue(compiled.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.line() == 3 && d.column() > 0 && d.message().contains("local binding in an executable block")),
                    compiled.diagnostics()::toString);
        }
    }

    @Test void existsAssertionBindsExactTextForFollowingCodeAndClosures() throws Exception {
        output("""
                String? readLabel(String name) { print("read " + name); return name; }
                String implicit(String? label) {
                    assert (exists label);
                    value saved = () => label;
                    return saved();
                }
                shared void run() {
                    variable String? source = readLabel("snapshot");
                    assert (exists label = source);
                    source = null;
                    print(label);
                    value saved = (String prefix) => prefix + label;
                    print(saved("captured "));
                    assert (exists direct = readLabel("direct"));
                    print(direct);
                    print(implicit(readLabel("implicit")));
                }
                """, "read snapshot\nsnapshot\ncaptured snapshot\nread direct\ndirect\nread implicit\nimplicit\n");
    }

    @Test void mixedAssertionsMakeBothCheckedBindingsAvailableToLaterConditionsAndClosures() throws Exception {
        output("""
                String? readLabel() { print("label"); return "label value"; }
                Integer|String readToken(String label, Boolean numeric) {
                    print("token for " + label);
                    if (numeric) { return 5; }
                    return "text value";
                }
                Boolean check(String label, Integer score) {
                    print("check " + label + ": " + score.string);
                    return score > 0;
                }
                void implicit(Integer|String token) {
                    assert (is Integer token);
                    print(token + 1);
                }
                shared void run() {
                    variable String? original = readLabel();
                    assert (exists label = original,
                        is Integer score = readToken(label, true),
                        check(label, score));
                    original = null;
                    value saved = () => label + " " + score.string;
                    print(saved());
                    implicit(readToken(label, true));
                }
                """, "label\ntoken for label value\ncheck label value: 5\nlabel value 5\ntoken for label value\n6\n");
    }
    @Test void readableStringLiteralsRoundTripThroughJavac() throws Exception {
        String slash = String.valueOf((char)92);
        var value = new StringBuilder("Hello café 😀 \" '\n\r\t\b\f");
        for (int i = 1; i <= 4; i++) value.append(slash.repeat(i)).append("u000a");
        for (char c = 0; c < 160; c++) if (Character.isISOControl(c)) value.append(c).append('7');
        value.append((char)0x2028).append((char)0x2029).append((char)0x200e)
                .append((char)0xd800).append('x').append((char)0xdc00).append(slash);
        String literal = JavaEmitter.quote(value.toString());
        assertTrue(literal.startsWith("\"Hello café 😀 "));
        Path source = dir.resolve("Literal.java");
        Files.writeString(source, "public class Literal { public static void main(String[] args) { String s = "
                + literal + "; for (int i = 0; i < s.length(); i++) System.out.print(Integer.toHexString(s.charAt(i)) + \",\"); } }");
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "25", "-proc:none", "-encoding", "UTF-8", "-d", dir.toString(), source.toString()));
        Path log = dir.resolve("literal.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "--class-path", dir.toString(), "Literal").redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Literal round trip timed out"); }
        assertEquals(0, process.exitValue());
        var expected = new StringBuilder();
        value.chars().forEach(c -> expected.append(Integer.toHexString(c)).append(','));
        assertEquals(expected.toString(), Files.readString(log));
    }
    @Test void scalarControlFlowAndRecursion() throws Exception {
        output("""
            Integer factorial(Integer n) {
                if (n <= 1) { return 1; } else { return n * factorial(n - 1); }
            }
            Boolean even(Integer n) => n == 0 || odd(n - 1);
            Boolean odd(Integer n) => n != 0 && even(n - 1);
            Integer forever() { while (true) { return 7; } }
            shared void run() {
                variable Integer n = 0;
                while (false) { print("bad"); }
                while (n < 3) { n = n + 1; }
                if (false) { Integer scoped = 90; print(scoped); }
                else { String scoped = "ok"; print(scoped); }
                print(n); print(factorial(5)); print(even(8)); print(forever());
                value yes = true; Boolean no = false; print(yes && !no);
            }
            """, "ok\n3\n120\ntrue\n7\ntrue\n");
    }
    @Test void exactIntegerOperationsAndLiterals() throws Exception {
        output("""
            shared void run() {
                Integer max = 9223372036854775807;
                Integer min = -9223372036854775808;
                print(max); print(min); print(max + 1); print(-min); print(min / -1);
                print(-7 / 3); print(-7 % 3); print(#8000000000000000);
                print($1000000000000000000000000000000000000000000000000000000000000000);
                print(1_000 + 2k + 1M); print(+2); print(-(9223372036854775807));
                print(-(-1)); print(-(-9223372036854775808));
            }
            """, "9223372036854775807\n-9223372036854775808\n-9223372036854775808\n-9223372036854775808\n-9223372036854775808\n-2\n-1\n-9223372036854775808\n-9223372036854775808\n1003000\n2\n-9223372036854775807\n1\n-9223372036854775808\n");
        for (String n : List.of("9223372036854775808", "-(9223372036854775808)", "+9223372036854775808",
                "#10000000000000000", "$1" + "0".repeat(64), "999999999999999999999P")) {
            var r = compile("shared void run() { print(" + n + "); }");
            assertFalse(r.successful(), n); assertNull(r.mainClass()); assertTrue(r.artifacts().isEmpty());
            assertTrue(r.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.CODEGEN), r.toString());
        }
    }
    @Test void stringValuesEscapesTemplatesAndOrder() throws Exception {
        output("""
            String label(String s) { print(s); return s; }
            Integer number(Integer n) { print(n); return n; }
            Boolean effect() { print("bad"); return true; }
            String combine(String a, String b) => a + b;
            shared void run() {
                print(combine(label("a"), label("b")) == "ab");
                print(combine("a", "b") != combine("a", "c"));
                print("x ~~number(1) + number(2)~~ / ~~label("z")~~ / ~~true~~");
                print("~~number(4)~~~~number(5)~~");
                print("~~true~~/~~false~~");
                print(false && effect()); print(true || effect());
                print("quote: \\" slash: \\\\ literal: \\\\u0041");
                print("emoji: 😀");
                print("a\\n\\t\\{#0000}b");
            }
            """.replace("~~", String.valueOf((char)96).repeat(2)),
            "a\nb\ntrue\ntrue\n1\n2\nz\nx 3 / z / true\n4\n5\n45\ntrue/false\nfalse\ntrue\nquote: \" slash: \\ literal: \\u0041\nemoji: 😀\na\n\t\0b\n");
    }
    @Test void verbatimStrings() throws Exception {
        String q = "\"\"\"";
        output("shared void run() { print(" + q + "first\n" + " ".repeat(29) + "second\\u0041" + q + "); }", "first\nsecond\\u0041\n");
    }
    @Test void crossPackageAliasesAndEscapedNames() throws Exception {
        var a = new SourceUnit("demo/run.ceylon", "demo", """
            import helpers { answer=\\iinterface }
            import ceylon.language { say=print }
            shared void run() { say(answer(3)); }
            """);
        var b = new SourceUnit("helpers/answer.ceylon", "helpers", """
            shared Integer \\iinterface(Integer \\iint) {
                Integer café = \\iint + 1;
                return café;
            }
            """);
        var wildcard = new SourceUnit("demo/wild.ceylon", "demo",
                "import helpers { ... } shared void run() { print(\\iinterface(4)); }");
        var opts = new JvmCompileOptions(new EntryPoint("demo", "run"), dir.resolve("packages"));
        assertEquals("4\n", run(CeylonJvmCompiler.compile(List.of(b, a), opts)));
        assertEquals("4\n", run(CeylonJvmCompiler.compile(List.of(a, b),
                new JvmCompileOptions(new EntryPoint("demo", "run"), dir.resolve("reverse")))));
        assertEquals("5\n", run(CeylonJvmCompiler.compile(List.of(b, wildcard),
                new JvmCompileOptions(new EntryPoint("demo", "run"), dir.resolve("wildcard")))));
        output("import ceylon.language { say=print } void print(String text) { say(\"user\"); } shared void run() { print(\"ignored\"); }", "user\n");
        output("void helper() => print(\"void\"); shared void run() => helper();", "void\n");
    }
    @Test void bootstrapAliasesAndSameNamesInDifferentPackages() throws Exception {
        var main = new SourceUnit("main.ceylon", "", """
            import ceylon.language { Text=String, say=print, visible=shared, mutable=variable, truth=true }
            import left { first=answer }
            import right { second=answer }
            visible void run() {
                mutable Text text = "a";
                text = text + "b";
                say(text); say(truth); say(first() + second());
            }
            """);
        var left = new SourceUnit("left.ceylon", "left", "shared Integer answer() => 1; shared void run() {}");
        var right = new SourceUnit("right.ceylon", "right", "shared Integer answer() => 2; shared void run() {}");
        assertEquals("ab\ntrue\n3\n", run(CeylonJvmCompiler.compile(List.of(right, left, main), options("run"))));
    }

    @Test void frontendFailuresAndEntries() throws Exception {
        for (var text : List.of("shared void run() { missing(); }", "shared Integer run() { }",
                "shared void run() { print(1 + true); }", "shared void run( {", "shared void run() { @; }")) {
            var result = compile(text); assertFalse(result.successful());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() != Diagnostic.Origin.UNSUPPORTED));
        }
        for (var text : List.of("void run() {}", "shared Integer run() => 1;",
                "shared void run(Integer n) {}", "shared void other() {}", "shared Integer run = 1;")) {
            var result = compile(text); assertFalse(result.successful());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED));
            if (text.equals("shared Integer run = 1;"))
                assertTrue(result.diagnostics().stream().anyMatch(d -> d.message().startsWith("Entry must") && d.line() == 1 && d.column() > 0));
        }
        assertFalse(CeylonJvmCompiler.compile(List.of(source("shared void run() {}")),
                new JvmCompileOptions(new EntryPoint("wrong", "run"), dir.resolve("wrong"))).successful());
    }
    @Test void largeStringExplicitLimitAndNoConcatFolding() throws Exception {
        var tooLarge = compile("shared void run() { print(\"" + "a".repeat(60001) + "\"); }");
        assertFalse(tooLarge.successful()); assertTrue(tooLarge.diagnostics().toString().contains("size limit"));
        String text = "a".repeat(35000);
        var large = compile("shared void run() { print(\"" + text + "\" + \"" + text + "\"); }");
        assertEquals(text + text + "\n", run(large));
        Path generated = large.artifacts().stream().filter(p -> p.toString().endsWith("Program.java")).findFirst().orElseThrow();
        assertTrue(Files.readString(generated).contains("StringBuilder"));
        // Dynamic templates can also overflow javac's concatenation recipe constants.
        String unicode = "€".repeat(11000);
        String ticks = String.valueOf((char)96).repeat(2);
        var template = compile("shared void run() { value n = 7; print(\"" + unicode + ticks + "n" + ticks + unicode + "\"); }");
        assertEquals(unicode + "7" + unicode + "\n", run(template));
        Path templateJava = template.artifacts().stream().filter(p -> p.toString().endsWith("Program.java")).findFirst().orElseThrow();
        assertTrue(Files.readString(templateJava).contains("StringBuilder"));
        assertEquals(text + text + text + "\n", run(compile("shared void run() { print((\"" + text + "\" + \"" + text + "\") + \"" + text + "\"); }")));
    }
    @Test void divisionByZeroRemainsRuntimeFailure() throws Exception {
        var result = compile("shared void run() { print(1 / 0); }");
        assertTrue(result.successful(), result.diagnostics().toString());
        Path classes = result.artifacts().stream().filter(p -> p.toString().endsWith("Program.class"))
                .findFirst().orElseThrow().getParent().getParent().getParent().getParent().getParent().getParent();
        Path log = dir.resolve("zero.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "--class-path", classes.toString(), result.mainClass()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Runtime timeout"); }
        assertNotEquals(0, process.exitValue()); assertTrue(Files.readString(log).contains("ArithmeticException"));
    }
    @Test void noOutputOnFailureExistingDestinationAndRace() throws Exception {
        Path output = dir.resolve("destination");
        var options = new JvmCompileOptions(new EntryPoint("", "run"), output);
        var result = CeylonJvmCompiler.compile(List.of(source("shared void run() { missing(); }")), options);
        assertFalse(result.successful()); assertFalse(Files.exists(output));
        Files.createDirectory(output); Files.writeString(output.resolve("sentinel"), "keep");
        assertThrows(FileAlreadyExistsException.class, () -> CeylonJvmCompiler.compile(List.of(source("shared void run() {}")), options));
        assertEquals("keep", Files.readString(output.resolve("sentinel")));
        Path race = dir.resolve("race");
        assertThrows(FileAlreadyExistsException.class, () -> CeylonJvmCompiler.compile(
                List.of(source("shared void run() {}")), new JvmCompileOptions(new EntryPoint("", "run"), race),
                new JavaEmitter()::emit, staging -> {
                    try { Files.createDirectory(race); Files.writeString(race.resolve("sentinel"), "race"); }
                    catch (IOException e) { throw new UncheckedIOException(e); }
                }));
        assertEquals("race", Files.readString(race.resolve("sentinel")));
        assertFalse(Files.exists(race.resolve("classes")));
    }
    @Test void internalJavacFailureRetainsSourceMapAndDetails() throws Exception {
        var opts = options("run");
        var error = assertThrows(IllegalStateException.class, () -> CeylonJvmCompiler.compile(
                List.of(source("shared void run() {}")), opts,
                app -> new JavaEmitter.Output("not Java", "1\ttest.ceylon\t1\t1\n"), stage -> {}));
        assertTrue(error.getMessage().contains("diagnostic staging retained"));
        assertFalse(Files.exists(opts.outputDirectory()));
        try (var files = Files.walk(dir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().equals("INTERNAL-FAILURE.txt")));
        }
        assertThrows(IllegalStateException.class, () -> CeylonJvmCompiler.compile(
                List.of(source("shared void run() {}")), options("run"),
                app -> { throw new IllegalStateException("injected emitter"); }, stage -> {}));
    }
    @Test void publicationRetryPublishesCompleteArtifactsWithoutRecompiling() throws Exception {
        var opts = options("run");
        int[] calls = {0, 0, 0, 0};
        var delays = new ArrayList<Long>();
        var result = CeylonJvmCompiler.compile(List.of(source("shared void run() { print(42); }")), opts,
                app -> { calls[0]++; return new JavaEmitter().emit(app); }, stage -> { calls[1]++; },
                sources -> { calls[2]++; return CeylonTypechecker.check(sources); },
                new OutputPublication((stage, output) -> {
                    assertTrue(Files.isRegularFile(stage.resolve("classes/org/eclipse/ceylon/fenix/generated/Program.class")));
                    if (++calls[3] == 1) throw new AccessDeniedException(stage.toString());
                    Files.move(stage, output);
                }, delays::add));
        assertArrayEquals(new int[]{1, 1, 1, 2}, calls); assertEquals(List.of(25L), delays);
        assertEquals("42\n", run(result));
        try (var files = Files.walk(opts.outputDirectory())) {
            assertEquals(files.filter(Files::isRegularFile).sorted().toList(), result.artifacts());
        }
        assertTrue(result.artifacts().stream().anyMatch(p -> p.endsWith("source-map.tsv")));
        assertTrue(result.artifacts().stream().anyMatch(p -> p.endsWith("Program.java")));
        try (var files = Files.list(dir)) { assertFalse(files.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-"))); }
    }
    @Test void publicationFailuresCleanStagingAndNeverPublish() throws Exception {
        for (String mode : List.of("denied", "unrelated", "interrupted", "destination")) {
            var opts = options("run");
            int[] attempts = {0}, delays = {0};
            var denied = new AccessDeniedException(opts.outputDirectory().toString());
            var unrelated = new IOException("unrelated");
            var publication = new OutputPublication((stage, output) -> {
                attempts[0]++;
                assertTrue(Files.exists(stage.resolve("source-map.tsv")));
                if (mode.equals("unrelated")) throw unrelated;
                throw denied;
            }, millis -> {
                delays[0]++;
                if (mode.equals("interrupted")) throw new InterruptedException("stop");
                if (mode.equals("destination")) {
                    try { Files.writeString(opts.outputDirectory(), "keep"); }
                    catch (IOException e) { throw new UncheckedIOException(e); }
                }
            });
            try {
                var failure = assertThrows(IOException.class, () -> CeylonJvmCompiler.compile(
                        List.of(source("shared void run() {}")), opts, new JavaEmitter()::emit, stage -> {},
                        CeylonTypechecker::check, publication));
                switch (mode) {
                    case "denied" -> { assertSame(denied, failure); assertEquals(5, attempts[0]); assertEquals(4, delays[0]); }
                    case "unrelated" -> { assertSame(unrelated, failure); assertEquals(1, attempts[0]); assertEquals(0, delays[0]); }
                    case "interrupted" -> { assertInstanceOf(InterruptedIOException.class, failure); assertTrue(Thread.currentThread().isInterrupted()); assertEquals(1, attempts[0]); }
                    case "destination" -> { assertInstanceOf(FileAlreadyExistsException.class, failure); assertEquals("keep", Files.readString(opts.outputDirectory())); assertEquals(1, attempts[0]); }
                }
                if (!mode.equals("destination")) assertFalse(Files.exists(opts.outputDirectory()));
                try (var files = Files.list(dir)) { assertFalse(files.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-"))); }
            } finally { Thread.interrupted(); }
        }
    }
    @Test void snapshotsAndInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> CeylonJvmCompiler.compile(List.of(), options("run")));
        assertThrows(IllegalArgumentException.class, () -> CeylonJvmCompiler.compile(List.of(source("")), null));
        assertThrows(IllegalArgumentException.class, () -> CeylonJvmCompiler.compile(
                List.of(source(""), source("")), options("run")));
        var ds = new ArrayList<Diagnostic>(); var paths = new ArrayList<Path>();
        var r = new JvmCompileResult(false, ds, null, paths); paths.add(dir); assertTrue(r.artifacts().isEmpty());
    }
    private JvmCompileResult withoutSemantics(List<SourceUnit> sources, JvmCompileOptions opts) throws Exception {
        return CeylonJvmCompiler.compile(sources, opts,
                app -> { throw new AssertionError("Rejected source reached emitter"); },
                stage -> { throw new AssertionError("Rejected source reached publication"); },
                inputs -> { throw new AssertionError("Rejected source reached semantic checker/bootstrap"); });
    }
    @Test void originalSyntaxRejectionCollectsWholeBatchWithoutSemantics() throws Exception {
        var unsupported = new SourceUnit("z.ceylon", "", "object box { object inner {} } shared void run() { missing(); }");
        var parser = new SourceUnit("a.ceylon", "", "shared void broken( {");
        var lexer = new SourceUnit("b.ceylon", "", "\u0001shared void other() {}");
        var warning = new SourceUnit("c.ceylon", "", "void unused() { value [x,y] = [1,2]; }");
        var batch = List.of(unsupported, warning, lexer, parser);
        var opts = options("run");
        var result = withoutSemantics(batch, opts);
        assertFalse(result.successful()); assertNull(result.mainClass()); assertTrue(result.artifacts().isEmpty());
        assertFalse(Files.exists(opts.outputDirectory()));
        for (var input : List.of(parser, lexer, warning)) {
            var parsed = org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade.parse(input.sourceName(), input.source());
            assertFalse(parsed.diagnostics().isEmpty());
            assertTrue(result.diagnostics().containsAll(parsed.diagnostics()), result.toString());
        }
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.sourceName().equals("z.ceylon") && d.line() == 1 && d.column() == 14));
        assertTrue(result.diagnostics().stream().noneMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC));
        var reversed = new ArrayList<>(batch); Collections.reverse(reversed);
        assertEquals(result.diagnostics(), withoutSemantics(reversed, options("run")).diagnostics());
        assertEquals(result.diagnostics().stream().sorted(Comparator.comparing(Diagnostic::sourceName)
                .thenComparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column)).toList(), result.diagnostics());
        assertFalse(withoutSemantics(List.of(unsupported), options("run")).successful());
        assertFalse(withoutSemantics(List.of(parser, lexer), options("run")).successful());
        try (var files = Files.list(dir)) { assertEquals(0, files.count(), "Rejection created output/staging"); }
    }
    @Test void rejectionStillValidatesAllInputsAndOptions() {
        var rejected = source("object box { object inner {} }");
        for (var invalid : Arrays.asList(null, new SourceUnit(null, "", ""), new SourceUnit("other.ceylon", null, ""),
                new SourceUnit("other.ceylon", "", null), new SourceUnit(".ceylon", "", ""),
                new SourceUnit("bad.txt", "", ""), new SourceUnit("bad\u0001.ceylon", "", ""),
                new SourceUnit("other.ceylon", "if", ""), new SourceUnit("other.ceylon", "ceylon.language", ""),
                rejected, new SourceUnit("sub/test.ceylon", "", ""))) {
            assertThrows(IllegalArgumentException.class, () -> withoutSemantics(Arrays.asList(rejected, invalid), options("run")));
        }
        for (java.util.function.Supplier<JvmCompileOptions> invalid : List.<java.util.function.Supplier<JvmCompileOptions>>of(
                () -> null, () -> new JvmCompileOptions(null, dir.resolve("app")),
                () -> new JvmCompileOptions(new EntryPoint("", "run"), null),
                () -> new JvmCompileOptions(new EntryPoint(null, "run"), dir.resolve("app")),
                () -> new JvmCompileOptions(new EntryPoint("", null), dir.resolve("app")),
                () -> new JvmCompileOptions(new EntryPoint("", " "), dir.resolve("app")),
                () -> new JvmCompileOptions(new EntryPoint("if", "run"), dir.resolve("app")))) {
            assertThrows(IllegalArgumentException.class, () -> withoutSemantics(List.of(rejected), invalid.get()));
        }
        // Preserve existing option/output precedence over full identity validation.
        var badIdentity = List.of(new SourceUnit("bad.txt", "", "class Box() {}"));
        assertThrows(FileAlreadyExistsException.class, () -> withoutSemantics(badIdentity,
                new JvmCompileOptions(new EntryPoint("", "run"), dir)));
        assertThrows(IllegalArgumentException.class, () -> withoutSemantics(null, options("run")));
        assertThrows(IllegalArgumentException.class, () -> withoutSemantics(List.of(), options("run")));
    }
    @Test void admittedBatchChecksOnceAndRejectionDoesNotDuplicateWarnings() throws Exception {
        int[] checks = {0};
        var input = List.of(source("shared void run() {}"));
        var result = CeylonJvmCompiler.compile(input, options("run"), new JavaEmitter()::emit, stage -> {}, sources -> {
            checks[0]++; return CeylonTypechecker.check(sources);
        });
        assertTrue(result.successful(), result.toString()); assertEquals(1, checks[0]);
        // A grammar warning in rejected destructuring is retained exactly once.
        var warned = source("void unused() { value [x,y] = [1,2]; } shared void run() {}");
        var parsed = org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade.parse(warned.sourceName(), warned.source());
        var rejected = withoutSemantics(List.of(warned), options("run"));
        for (var diagnostic : parsed.diagnostics())
            assertEquals(1, Collections.frequency(rejected.diagnostics(), diagnostic));
    }
    @Test void requiredNativeSourcesArePinnedBeforePublication() throws Exception {
        for(var name:NativeNumbers.inputs()) for(var mode:List.of("missing","changed","unreadable")) {
            var destination=dir.resolve("native-pin-"+name+mode);
            assertThrows(IllegalStateException.class,()->NativeNumbers.stage(destination,resource->{
                var input=NativeNumbers.class.getResourceAsStream("numeric/"+resource);
                if(!resource.equals(name)) return input;
                if(!mode.equals("changed")) {
                    try{input.close();}catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
                    if(mode.equals("missing")) return null;
                    return new java.io.InputStream(){ @Override public int read() throws java.io.IOException { throw new java.io.IOException("injected native read failure"); } };
                }
                try(input){var bytes=input.readAllBytes();bytes[0]^=1;return new java.io.ByteArrayInputStream(bytes);}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
            }));
        }
    }

    @Test void floatLiteralDiagnosticsAndScalarIsolation() throws Exception {
        var result=compile("shared void run(){print(-1.0e-999);print(-1.0e-9999999999999999);print(0.0e-9999999999999999);}");
        assertEquals("-0.0\n-0.0\n0.0\n",run(result));
        assertEquals(2,result.diagnostics().stream().filter(d->d.severity()==Diagnostic.Severity.WARNING&&d.line()==1&&d.column()>0&&d.message().contains("underflows")).count());
        var rejected=compile("shared void run(){print(1.0e9999999999999999);}");
        assertFalse(rejected.successful());assertTrue(rejected.diagnostics().stream().anyMatch(d->d.line()==1&&d.column()>0&&d.message().contains("binary64")));
        var isolated=CeylonJvmCompiler.compile(List.of(source("shared void run(){print(1.5+2);}")),options("run"),app->{
            assertTrue(app.boxes().isEmpty());assertTrue(app.functions().stream().noneMatch(f->f.location().source().contains("bootstrap")));
            return new JavaEmitter().emit(app);
        },stage->{});
        assertEquals("3.5\n",run(isolated));
    }

}
