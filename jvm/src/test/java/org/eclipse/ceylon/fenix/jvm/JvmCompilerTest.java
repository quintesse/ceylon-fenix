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
        return RuntimeTestInputs.options(new EntryPoint("", name), dir.resolve("app" + sequence++));
    }
    private JvmCompileResult compile(String text) throws Exception {
        return CeylonJvmCompiler.compile(List.of(source(text)), options("run"));
    }
    private String run(JvmCompileResult result) throws Exception {
        assertTrue(result.successful(), result.diagnostics().toString());
        var helper = new JavaInteropCompilerTest();
        Path classes = helper.classes(result);
        var log = dir.resolve("run" + sequence++ + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "--class-path", RuntimeTestInputs.classPath(classes.toString()), result.mainClass()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Application timed out"); }
        assertEquals(0, process.exitValue(), Files.readString(log));
        return Files.readString(log).replace("\r\n", "\n");
    }
    private void output(String body, String expected) throws Exception { assertEquals(expected, run(compile(body))); }

    @Test void sourceProtocolDefaultsExecuteWithExternalRuntime() throws Exception {
        var source=source("""
            class Step() satisfies Ordinal<Step>{shared actual Step successor=>this;shared actual Step predecessor=>this;}
            class Bits() satisfies Binary<Bits>{shared actual Bits not=>this;
                shared actual Bits leftLogicalShift(Integer k)=>this;shared actual Bits rightLogicalShift(Integer k)=>this;
                shared actual Bits rightArithmeticShift(Integer k)=>this;shared actual Bits and(Bits x)=>this;shared actual Bits or(Bits x)=>this;
                shared actual Bits xor(Bits x)=>this;shared actual Boolean get(Integer i)=>true;shared actual Bits set(Integer i,Boolean bit)=>this;shared actual Bits flip(Integer i)=>this;}
            shared void run(){value x=Bits();print(x.set(2)===x);print(x.clear(1)===x);value step=Step();print(step.successor===step);}
            """);
        var options = options("run");
        var result = CeylonJvmCompiler.compile(List.of(source), options);
        assertEquals("true\ntrue\ntrue\n", run(result));
        assertFalse(Files.exists(options.outputDirectory().resolve("classes/ceylon/language")));
    }

    @Test void squaresAndHello() throws Exception {
        var squares = compile(Files.readString(Path.of("src/test/resources/programs/basic/squares.ceylon")));
        assertEquals("sum of squares: 55\ntrue\n-2\n-1\n", run(squares));
        output(Files.readString(Path.of("src/test/resources/programs/basic/hello.ceylon")), "Hello\n");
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
                    private static void arm(boolean withCause) {
                        primary = withCause
                                ? new ceylon.language.Exception(ceylon.language.String.instance("primary"), new Exception("cause"))
                                : new ceylon.language.OverflowException("primary");
                        cleanup = new ceylon.language.AssertionError("cleanup");
                    }
                    private static void check(Method operation, long mode, boolean fails, String label) throws Exception {
                        arm(true);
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
                        arm(false);
                        Class<?> program = Class.forName("run_");
                        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                        var operation = Arrays.stream(Class.forName("observeFailure_").getDeclaredMethods())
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
        var observed = helper.runJava("--class-path",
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
                        Class<?> program = Class.forName("run_");
                        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                        var operation = Arrays.stream(Class.forName("observeSuppression_").getDeclaredMethods())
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
        var observed = helper.runJava("--class-path",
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
        var compiled = CeylonJvmCompiler.compile(List.of(witness), options);
        assertEquals("source getter\nsource caught\nsource homonym\nhomonym caught\n", run(compiled));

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
        var methods = List.of("different", "truth", "bounds", "first");
        var messages = List.of(List.of(
                        "Assertion failed", "\tviolated 1 == 2.0", "\t\tleft-hand expression is 1", "\t\tright-hand expression is 2.0",
                        "\t\tleft-hand expression has type ceylon.language::Integer", "\t\tright-hand expression has type ceylon.language::Float"),
                List.of("Assertion failed", "\tviolated true == false", "\t\tleft-hand expression is true", "\t\tright-hand expression is false",
                        "\t\tleft-hand expression has type ceylon.language::true", "\t\tright-hand expression has type ceylon.language::false"),
                List.of("Assertion failed", "\tviolated 2 < 1 < 3", "\t\tleft-hand expression is 2",
                        "\t\tmiddle expression is 1", "\t\tright-hand expression is 3"),
                List.of("Assertion failed", "\tviolated false", "\tuntested true"));
        try (var loader = RuntimeTestInputs.loader(options.outputDirectory().resolve("classes"))) {
            var program = loader.loadClass(compiled.mainClass());
            var error = loader.loadClass("ceylon.language.AssertionError");
            for (int i = 0; i < messages.size(); i++) {
                var method = loader.loadClass(methods.get(i)+"_").getDeclaredMethod(methods.get(i));
                method.setAccessible(true);
                var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(null)).getCause();
                assertSame(error, failure.getClass());
                assertEquals(String.join(System.lineSeparator(), messages.get(i)), failure.getMessage());
            }
        }
    }

    @Test void assertionRequiresScalarBooleanConditionsAndLiteralDescription() throws Exception {
        assertEquals("1\ncaught\n", run(compile("""
                shared void run() {
                    Integer? number = 1;
                    assert (exists number);
                    print(number);
                    Integer? absent = null;
                    try {
                        assert (exists absent);
                        print("unexpected");
                    } catch (AssertionError failure) {
                        print("caught");
                    }
                }
                """)));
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
        var opts = RuntimeTestInputs.options(new EntryPoint("demo", "run"), dir.resolve("packages"));
        assertEquals("4\n", run(CeylonJvmCompiler.compile(List.of(b, a), opts)));
        assertEquals("4\n", run(CeylonJvmCompiler.compile(List.of(a, b),
                RuntimeTestInputs.options(new EntryPoint("demo", "run"), dir.resolve("reverse")))));
        assertEquals("5\n", run(CeylonJvmCompiler.compile(List.of(b, wildcard),
                RuntimeTestInputs.options(new EntryPoint("demo", "run"), dir.resolve("wildcard")))));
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

    @Test void largeStringExplicitLimitAndNoConcatFolding() throws Exception {
        var tooLarge = compile("shared void run() { print(\"" + "a".repeat(60001) + "\"); }");
        assertEquals("a".repeat(60001)+"\n",run(tooLarge));
        String text = "a".repeat(35000);
        var large = compile("shared void run() { print(\"" + text + "\" + \"" + text + "\"); }");
        assertEquals(text + text + "\n", run(large));
        // Dynamic templates can also overflow javac's concatenation recipe constants.
        String unicode = "€".repeat(11000);
        String ticks = String.valueOf((char)96).repeat(2);
        var template = compile("shared void run() { value n = 7; print(\"" + unicode + ticks + "n" + ticks + unicode + "\"); }");
        assertEquals(unicode + "7" + unicode + "\n", run(template));
        assertEquals(text + text + text + "\n", run(compile("shared void run() { print((\"" + text + "\" + \"" + text + "\") + \"" + text + "\"); }")));
    }
    @Test void divisionByZeroRemainsRuntimeFailure() throws Exception {
        var result = compile("shared void run() { print(1 / 0); }");
        assertTrue(result.successful(), result.diagnostics().toString());
        Path classes = new JavaInteropCompilerTest().classes(result);
        Path log = dir.resolve("zero.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "--class-path", RuntimeTestInputs.classPath(classes.toString()), result.mainClass()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(15, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Runtime timeout"); }
        assertNotEquals(0, process.exitValue()); assertTrue(Files.readString(log).contains("ArithmeticException"));
    }
    @Test void noOutputOnFailureExistingDestinationAndRace() throws Exception {
        Path output = dir.resolve("destination");
        var options = RuntimeTestInputs.options(new EntryPoint("", "run"), output);
        var result = CeylonJvmCompiler.compile(List.of(source("shared void run() { missing(); }")), options);
        assertFalse(result.successful()); assertFalse(Files.exists(output));
        Files.createDirectory(output); Files.writeString(output.resolve("sentinel"), "keep");
        assertThrows(FileAlreadyExistsException.class, () -> CeylonJvmCompiler.compile(List.of(source("shared void run() {}")), options));
        assertEquals("keep", Files.readString(output.resolve("sentinel")));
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
        return CeylonJvmCompiler.compile(sources, opts);
    }

    @Test void rejectionStillValidatesAllInputsAndOptions() {
        var rejected = source("object box { object inner {} }");
        for (var invalid : Arrays.asList(null, new SourceUnit(null, "", ""), new SourceUnit("other.ceylon", null, ""),
                new SourceUnit("other.ceylon", "", null), new SourceUnit(".ceylon", "", ""),
                new SourceUnit("bad.txt", "", ""), new SourceUnit("bad\u0001.ceylon", "", ""),
                new SourceUnit("other.ceylon", "a..b", ""), new SourceUnit("other.ceylon", "ceylon.language", ""),
                rejected, new SourceUnit("sub/test.ceylon", "", ""))) {
            assertThrows(IllegalArgumentException.class, () -> withoutSemantics(Arrays.asList(rejected, invalid), options("run")));
        }
        for (java.util.function.Supplier<JvmCompileOptions> invalid : List.<java.util.function.Supplier<JvmCompileOptions>>of(
                () -> null, () -> RuntimeTestInputs.options(null, dir.resolve("app")),
                () -> RuntimeTestInputs.options(new EntryPoint("", "run"), null),
                () -> RuntimeTestInputs.options(new EntryPoint(null, "run"), dir.resolve("app")),
                () -> RuntimeTestInputs.options(new EntryPoint("", null), dir.resolve("app")),
                () -> RuntimeTestInputs.options(new EntryPoint("", " "), dir.resolve("app")),
                () -> RuntimeTestInputs.options(new EntryPoint("a..b", "run"), dir.resolve("app")))) {
            assertThrows(IllegalArgumentException.class, () -> withoutSemantics(List.of(rejected), invalid.get()));
        }
        // Preserve existing option/output precedence over full identity validation.
        var badIdentity = List.of(new SourceUnit("bad.txt", "", "class Box() {}"));
        assertThrows(FileAlreadyExistsException.class, () -> withoutSemantics(badIdentity,
                RuntimeTestInputs.options(new EntryPoint("", "run"), dir)));
        assertThrows(IllegalArgumentException.class, () -> withoutSemantics(null, options("run")));
        assertThrows(IllegalArgumentException.class, () -> withoutSemantics(List.of(), options("run")));
    }

    @Test void floatLiteralDiagnosticsAndScalarIsolation() throws Exception {
        var result=compile("shared void run(){print(-1.0e-999);print(-1.0e-9999999999999999);print(0.0e-9999999999999999);}");
        assertEquals("-0.0\n-0.0\n0.0\n",run(result));
        var underflows=result.diagnostics().stream().filter(d->d.severity()==Diagnostic.Severity.WARNING
                &&d.origin()==Diagnostic.Origin.CODEGEN&&d.message().contains("'1.0e-")).toList();
        assertEquals(2,underflows.size(),result.diagnostics().toString());
        assertTrue(underflows.stream().allMatch(d->d.line()==1&&d.column()>0
                &&d.message().contains("indistinguishable from zero")));
        var rejected=compile("shared void run(){print(1.0e9999999999999999);}");
        assertFalse(rejected.successful());assertTrue(rejected.diagnostics().stream().anyMatch(d->d.line()==1&&d.column()>0&&d.origin()==Diagnostic.Origin.CODEGEN));
        var isolated=CeylonJvmCompiler.compile(List.of(source("shared void run(){print(1.5+2);}")),options("run"));
        assertEquals("3.5\n",run(isolated));
    }

    @Test void publicationRetryPublishesCompleteArtifactsWithoutRecompiling() throws Exception {
        var opts=options("run");int[] checked={0};
        var result=CeylonJvmCompiler.compile(List.of(source("shared void run(){print(42);}")),opts,
                new CeylonJvmCompiler.Observer(){@Override public void checked(TypecheckResult result){checked[0]++;}});
        Path target=dir.resolve("retried");int[] moves={0};var delays=new ArrayList<Long>();
        assertTrue(target.toAbsolutePath().normalize().startsWith(dir.toAbsolutePath().normalize()));
        new OutputPublication((stage,output)->{
            if(++moves[0]==1)throw new AccessDeniedException(stage.toString());
            Files.move(stage,output);
        },delays::add).publish(opts.outputDirectory(),target);
        assertEquals(1,checked[0]);assertEquals(2,moves[0]);assertEquals(List.of(25L),delays);
        var artifacts=result.artifacts().stream().map(p->target.resolve(opts.outputDirectory().relativize(p))).toList();
        var relocated=new JvmCompileResult(true,result.diagnostics(),result.mainClass(),artifacts);
        assertEquals("42\n",run(relocated));
        try(var files=Files.walk(target)){assertEquals(files.filter(Files::isRegularFile).sorted().toList(),relocated.artifacts());}
    }
}
