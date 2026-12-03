import ceylon.language.Anything;
import ceylon.language.ArraySequence;
import ceylon.language.AssertionError;
import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Exception;
import ceylon.language.Tuple;
import ceylon.language.className_;
import ceylon.language.empty_;
import ceylon.language.printStackTrace_;
import consumer.ThrowableCalls;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.metadata.Defaulted;
import org.eclipse.ceylon.compiler.java.metadata.FunctionalParameter;
import org.eclipse.ceylon.compiler.java.metadata.Name;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class NativeThrowableActuals {
    private static final TypeDescriptor INPUT = TypeDescriptor.klass(Tuple.class,
            ceylon.language.String.$TypeDescriptor$, ceylon.language.String.$TypeDescriptor$, Empty.$TypeDescriptor$);

    public static void verify() throws java.lang.Exception {
        var calls = new ThrowableCalls();
        var cause = new java.lang.IllegalStateException("underlying \u03bb");
        var primary = calls.make(cause);
        var explicit = new Exception(ceylon.language.String.instance("explicit"), cause);
        var one = new Exception(ceylon.language.String.instance("one"));
        var noArgs = new Exception();
        check("explicit".equals(explicit.getMessage()) && explicit.getCause() == cause
                && "one".equals(one.getMessage()) && one.getCause() == null
                && "".equals(noArgs.getMessage()) && noArgs.getCause() == null, "three boxed constructors");
        check(calls.cause(primary) == cause && calls.message(primary).equals(cause.getMessage())
                && calls.recover(primary) == primary && calls.recoverExact(primary) == primary
                && calls.recover(cause) == cause && calls.message(new java.lang.RuntimeException(cause.getCause())).isEmpty(),
                "checked Throwable mapping and same-object rethrow");
        var javaBridge = new Exception((java.lang.String) null);
        check(javaBridge.getMessage() == null && javaBridge.initCause(cause) == javaBridge
                && javaBridge.getCause() == cause && javaBridge.getMessage() == null, "published Java null constructor");
        var javaMessage = new Exception("Java message");
        check("Java message".equals(javaMessage.getMessage()) && javaMessage.initCause(cause) == javaMessage,
                "published Java string and cause initialization");
        var omitted = new Exception((ceylon.language.String) null, cause);
        check(cause.getMessage().equals(omitted.getMessage()) && omitted.getCause() == cause
                && Exception.$default$description() == null && Exception.$default$cause(null) == null,
                "boxed null falls back to cause and retains native suppliers");
        try { omitted.initCause(new java.lang.IllegalStateException()); throw new java.lang.AssertionError("initialized cause accepted"); }
        catch (java.lang.IllegalStateException expected) { check(omitted.getCause() == cause, "explicit cause preserved"); }
        var side = calls.assertion("suppressed \u03c0", null);
        var independentSide = new AssertionError("standalone");
        check(side.getCause() == null && "suppressed \u03c0".equals(side.getMessage())
                && independentSide.getCause() == null && "standalone".equals(independentSide.getMessage())
                && AssertionError.$init$cause() == null && AssertionError.$default$cause("unused") == null
                && AssertionError.$default$description() == null, "both original assertion constructors and suppliers");
        var derived = new Renamed("derived");
        check(derived.toString().equals(className_.className(derived) + " \"derived\"")
                && !derived.toString().startsWith(Exception.class.getName()), "dynamic native class name");
        check(Exception.class.getSuperclass() == RuntimeException.class && AssertionError.class.getSuperclass() == Error.class
                && primary.$getType$().equals(TypeDescriptor.klass(Exception.class))
                && side.$getType$().equals(TypeDescriptor.klass(AssertionError.class)), "concrete JVM superclass and reification");
        var loader = NativeThrowableActuals.class.getClassLoader();
        try { Class.forName("ceylon.language.Throwable", false, loader); throw new java.lang.AssertionError("stub published"); }
        catch (ClassNotFoundException expected) { check(Throwable.class.getClassLoader() == null, "uses java.base"); }
        var full = printStackTrace_.class.getMethod("printStackTrace", Throwable.class, Callable.class);
        var parameters = full.getParameters();
        check(parameters[0].getAnnotation(Name.class).value().equals("exception")
                && parameters[0].getAnnotation(TypeInfo.class).value().equals("ceylon.language::Throwable")
                && parameters[1].getAnnotation(Name.class).value().equals("write")
                && parameters[1].getAnnotation(FunctionalParameter.class).value().equals("!(string)")
                && parameters[1].isAnnotationPresent(Defaulted.class), "original parameter annotations");
        var nativeConstructor = AssertionError.class.getConstructor(java.lang.String.class, Throwable.class);
        check(nativeConstructor.getParameters()[1].isAnnotationPresent(Defaulted.class)
                && nativeConstructor.getParameters()[1].getAnnotation(Name.class).value().equals("cause"), "original constructor annotations");

        var before = calls.suppressed(primary);
        var snapshot = calls.addAndRead(primary, side);
        independentSide.initCause(cause);
        primary.addSuppressed(independentSide);
        check((Object) before == empty_.get_() && snapshot instanceof ArraySequence<?> && snapshot.getSize() == 1
                && snapshot.getFromFirst(0) == side && calls.suppressed(primary).getFromFirst(1) == independentSide
                && primary.getSuppressed()[0] == side, "empty identity, real shallow suppression snapshot, later writes isolated");
        check(((ReifiedType) snapshot).$getType$().equals(TypeDescriptor.klass(ArraySequence.class, TypeDescriptor.klass(Throwable.class))),
                "actual suppression sequence element descriptor");

        var common = new StackTraceElement("test.Shared", "caller", "Shared.ceylon", 71);
        primary.setStackTrace(new StackTraceElement[] {new StackTraceElement("test.Primary", "fail", "Pr\u00edmary.ceylon", 11), common});
        side.setStackTrace(new StackTraceElement[] {new StackTraceElement("test.Side", "close", "Side.ceylon", 19), common});
        cause.setStackTrace(new StackTraceElement[] {new StackTraceElement("test.Cause", "open", "Cause.ceylon", 23), common});
        independentSide.setStackTrace(new StackTraceElement[] {common});
        var expected = trace(primary);
        check(expected.indexOf("Suppressed:") < expected.indexOf("Caused by:") && expected.contains("... 1 more")
                && expected.contains("Pr\u00edmary.ceylon") && expected.endsWith(System.lineSeparator()), "distinct JVM format branches");
        var writer = new Writer();
        calls.writeTrace(primary, writer);
        check(expected.equals(writer.text.toString()) && writer.writes > 1, "strict separate callback equals JDK PrintWriter output");
        var sentinel = new java.lang.IllegalArgumentException("writer failure");
        try {
            calls.writeTrace(primary, new Writer() {
                @Override public Object $call$(Object value) { throw sentinel; }
            });
            throw new java.lang.AssertionError("writer failure swallowed");
        } catch (java.lang.IllegalArgumentException failure) {
            check(failure == sentinel, "writer throwable identity");
        }
        var defaultWriter = printStackTrace_.printStackTrace$writeLine();
        check(defaultWriter instanceof AbstractCallable<?> && ((ReifiedType) defaultWriter).$getType$().equals(
                TypeDescriptor.klass(AbstractCallable.class, Anything.$TypeDescriptor$, INPUT))
                && Anything.$TypeDescriptor$.equals(TypeDescriptor.klass(Anything.class))
                && Empty.$TypeDescriptor$.equals(TypeDescriptor.klass(Empty.class)), "same-loader default callable descriptors");
        try { defaultWriter.$call$(); throw new java.lang.AssertionError("zero arguments accepted"); }
        catch (UnsupportedOperationException expectedArity) { /* original AbstractCallable rejection */ }
        try { defaultWriter.$call$(null, null); throw new java.lang.AssertionError("two arguments accepted"); }
        catch (UnsupportedOperationException expectedArity) { /* original AbstractCallable rejection */ }
        var output = new ByteArrayOutputStream();
        var saved = System.err;
        try (var captured = new PrintStream(output, false, StandardCharsets.UTF_8)) {
            System.setErr(captured);
            calls.defaultTrace(primary);
            check(expected.equals(output.toString(StandardCharsets.UTF_8)), "default stderr output is complete and flushed");
        } finally {
            System.setErr(saved);
        }

        var ordinary = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var application = Arrays.stream(ordinary.getDeclaredMethods())
                .filter(method -> method.getReturnType() == Exception.class && Arrays.equals(method.getParameterTypes(),
                        new Class<?>[] {java.lang.String.class, Throwable.class, Throwable.class, Callable.class}))
                .findFirst().orElseThrow();
        application.setAccessible(true);
        var ordinaryWriter = new Writer();
        var actual = (Exception) application.invoke(null, "ordinary", cause, side, ordinaryWriter);
        check(actual.getCause() == cause && actual.getSuppressed()[0] == side
                && trace(actual).equals(ordinaryWriter.text.toString())
                && ordinaryWriter.text.toString().contains(ordinary.getName() + "."),
                "ordinary native throw/catch and stack frames");
    }

    private static java.lang.String trace(Throwable error) {
        var baseline = new StringWriter();
        try (var writer = new PrintWriter(baseline)) { error.printStackTrace(writer); }
        return baseline.toString();
    }

    private static void check(boolean condition, java.lang.String label) {
        if (!condition) throw new java.lang.AssertionError(label);
    }

    private static class Writer extends AbstractCallable<Object> {
        private final StringBuilder text = new StringBuilder();
        private int writes;
        Writer() { super(Anything.$TypeDescriptor$, INPUT, "test writer", (short) -1); }

        @Override public Object $call$(Object value) {
            check(value instanceof ceylon.language.String && value.getClass().getClassLoader() == Anything.class.getClassLoader(),
                    "callback passes a same-loader boxed Ceylon String");
            text.append(value);
            writes++;
            return null;
        }
    }

    private static final class Renamed extends Exception {
        Renamed(java.lang.String message) { super(ceylon.language.String.instance(message)); }
    }
}
