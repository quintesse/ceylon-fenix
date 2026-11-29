import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Sequential;
import ceylon.language.String;
import ceylon.language.Tuple;
import ceylon.language.apply_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.unflatten_;
import consumer.ArgumentSequenceCalls;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.Util;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.FixedCallableProvider;

public final class ArgumentSequenceActuals {
    private static final TypeDescriptor INTEGER = Integer.$TypeDescriptor$;
    private static final TypeDescriptor EMPTY = Empty.$TypeDescriptor$;
    private static final TypeDescriptor ANYTHING = TypeDescriptor.klass(ceylon.language.Anything.class);

    public static void verify() {
        var caller = new ArgumentSequenceCalls();
        var provider = new FixedCallableProvider();
        var escaped = provider.captured(7);
        var supplied = provider.arguments(8);
        require(caller.five(escaped, supplied) == 830 && caller.five(escaped, supplied) == 830, "separate provider and repeat");

        var source = new ArrayList<java.lang.String>();
        var nested = Tuple.instance(INTEGER, new Object[]{Integer.instance(33)});
        var values = new Object[]{Integer.instance(11), String.instance("message"), ceylon.language.Character.instance(120), nested, null};
        for (int arity = 0; arity <= values.length; arity++) {
            var prefix = Arrays.copyOf(values, arity);
            var arguments = sequence(source, prefix);
            var target = new Target(source, prefix, (short) -1);
            require(apply_.apply(INTEGER, EMPTY, target, arguments).longValue() == arity, "checked apply " + arity);
            require(source.equals(trace(arity)), "physical apply dispatch " + source);
            source.clear();
            var wrapped = unflatten_.unflatten(INTEGER, EMPTY, target);
            require(wrapped.$call$(arguments).longValue() == arity, "original unflatten " + arity);
            require(source.equals(trace(arity)), "physical unflatten dispatch " + source);
            source.clear();
        }
        var zero = new Target(source, new Object[0], (short) -1);
        require(caller.zero(zero) == 0 && source.equals(List.of("index", "arity:0")), "canonical empty in separate Ceylon");
        source.clear();
        for (int n = 1; n <= 4; n++) {
            var prefix = n == 4 ? Arrays.copyOf(new Object[]{values[0], values[1], values[2], Integer.instance(4)}, n)
                    : Arrays.copyOf(values, n);
            var target = new Target(source, prefix, (short) -1);
            var args = Tuple.instance(ANYTHING, prefix);
            var result = switch (n) {
                case 1 -> caller.one(target, args);
                case 2 -> caller.two(target, args);
                case 3 -> caller.three(target, args);
                case 4 -> caller.four(target, args);
                default -> throw new AssertionError(n);
            };
            require(result == n && source.equals(List.of("index", "arity:" + n)), "separate exact arity " + n);
            if (n == 2) {
                source.clear();
                require(caller.wrapped(target, args) == n && source.equals(List.of("index", "arity:2")), "separate native wrapper");
            }
            source.clear();
        }
        var unary = new CallableIdentity();
        require(caller.nested(unary, Tuple.instance(ANYTHING, new Object[]{nested})) == nested, "nested argument identity");
        require(caller.nestedRead(unary, Tuple.instance(ANYTHING, new Object[]{nested})) == 33,
                "separate nested result and immutable alias read");
        require(caller.nestedParameter(34) == 34, "separate nested callback parameter read");
        require(caller.forwardedNested(nested) == 33, "separate nested callback argument enters checked helper");
        optionalInteger(caller, source);
        var nullable = new Target(source, new Object[]{null}, (short) -1);
        require(caller.optional(nullable, Tuple.instance(TypeDescriptor.klass(Null.class), new Object[]{null})) == 1, "null cell");
        source.clear();
        optionalText(caller, source);

        var outer = unflatten_.unflatten(INTEGER, EMPTY, zero);
        var tuple = TypeDescriptor.klass(Tuple.class, EMPTY, EMPTY, EMPTY);
        require(((ReifiedType) outer).$getType$().equals(TypeDescriptor.klass(AbstractCallable.class, INTEGER, tuple)), "original outer descriptor");
        refused(UnsupportedOperationException.class, outer::$call$);
        refused(UnsupportedOperationException.class, () -> outer.$call$(null, null));
        refused(UnsupportedOperationException.class, () -> outer.$call$(null, null, null));
        refused(UnsupportedOperationException.class, () -> outer.$call$(new Object[]{empty_.get_()}));
        require(source.isEmpty(), "invalid outer arity never invokes target");
        require(outer.$call$(empty_.get_()).longValue() == 0, "original unary entry with empty inner sequence");
        source.clear();

        var variadic = new Target(source, new Object[0], (short) 0);
        var observed = sequence(source, values);
        refused(IllegalArgumentException.class, () -> Util.apply(variadic, observed, null));
        require(source.equals(List.of("index")), "variadic index before touching sequence");
        source.clear();
        refused(IllegalArgumentException.class, () -> Util.apply(zero, observed, INTEGER));
        require(source.equals(List.of("index")), "non-null variadic descriptor before size");
        source.clear();

        var failure = new IllegalStateException("callback sentinel");
        var throwing = new AbstractCallable<Integer>(INTEGER, EMPTY, "throwing", (short) -1) {
            @Override public Integer $call$() { throw failure; }
        };
        try {
            caller.zero(throwing);
            throw new AssertionError("callback failure required");
        } catch (IllegalStateException ex) {
            require(ex == failure, "exact callback exception identity");
        }
    }

    private static List<java.lang.String> trace(int arity) {
        var result = new ArrayList<>(List.of("index", "size"));
        if (arity < 4) for (int i = 0; i < arity; i++) result.add("read:" + i);
        else {
            result.add("size");
            result.add("iterator");
            for (int i = 0; i <= arity; i++) result.add("pull:" + i);
        }
        result.add("arity:" + arity);
        return result;
    }

    private static void optionalText(ArgumentSequenceCalls caller, List<java.lang.String> trace) {
        var optional = TypeDescriptor.union(String.$TypeDescriptor$, TypeDescriptor.klass(Null.class));
        var target = new AbstractCallable<String>(optional, EMPTY, "text effect", (short) -1) {
            @Override public String $call$(Object argument) {
                trace.add("call");
                return (String) argument;
            }
        };
        for (var text : Arrays.asList(String.instance("present"), null)) {
            var arguments = Tuple.instance(optional, new Object[]{text});
            var wrapped = caller.wrappedText(target, arguments);
            require(java.util.Objects.equals(wrapped, text == null ? null : text.toString()), "wrapped optional text");
            require(trace.equals(List.of("call")), "one wrapped optional callback");
            trace.clear();
            var supplier = new AbstractCallable<String>(optional, EMPTY, "supplier effect", (short) -1) {
                @Override public String $call$() { trace.add("supply"); return text; }
            };
            for (var spread : List.of(false, true)) {
                var result = caller.listedText(target, supplier, spread);
                require(java.util.Objects.equals(result, text == null ? null : text.toString()), "optional text argument");
                require(trace.equals(List.of("supply", "call")), "once-only optional supplier and callback");
                trace.clear();
            }
        }
    }

    private static void optionalInteger(ArgumentSequenceCalls caller, List<java.lang.String> trace) {
        var optional = TypeDescriptor.union(INTEGER, TypeDescriptor.klass(Null.class));
        for (var value : Arrays.asList(Integer.instance(37), null)) {
            var sequence = Tuple.instance(optional, new Object[]{value});
            require(java.util.Objects.equals(caller.nestedNullable(sequence, true), value)
                    && caller.nestedNullable(sequence, false) == null, "separate nullable nested read and branch");
            var target = new Target(trace, new Object[]{value}, (short) -1);
            var supplier = new AbstractCallable<Integer>(optional, EMPTY, "supplier effect", (short) -1) {
                @Override public Integer $call$() { trace.add("supply"); return value; }
            };
            require(caller.forwardedOptional(supplier) == value && trace.equals(List.of("supply")), "optional helper identity");
            trace.clear();
            require(caller.forwardedDefinite(supplier) == (value == null ? -1 : value.longValue())
                    && trace.equals(List.of("supply")), "optional helper narrowing");
            trace.clear();
            var unary = new AbstractCallable<Integer>(optional, EMPTY, "wrapped supplier effect", (short) -1) {
                @Override public Integer $call$(Object operand) {
                    require(((Integer) operand).longValue() == 39, "argument via original native wrapper");
                    trace.add("supply");
                    return value;
                }
            };
            require(caller.wrappedOptional(unary, Tuple.instance(INTEGER, new Object[]{Integer.instance(39)}))
                    == (value == null ? -1 : value.longValue()) && trace.equals(List.of("supply")), "wrapped optional into helper");
            trace.clear();
            for (var packed : List.of(false, true)) {
                require(caller.listedInteger(target, supplier, packed) == 1, "native nullable Integer slot");
                require(trace.equals(packed ? List.of("supply", "index", "arity:1")
                        : List.of("supply", "arity:1")), "one nullable supplier and exact native entry");
                trace.clear();
            }
        }
    }

    private static Sequential<?> sequence(List<java.lang.String> log, Object[] payload) {
        return (Sequential<?>) Proxy.newProxyInstance(Sequential.class.getClassLoader(), new Class<?>[]{Sequential.class},
                (receiver, method, args) -> switch (method.getName()) {
                    case "getSize" -> { log.add("size"); yield (long) payload.length; }
                    case "getFromFirst" -> {
                        int index = ((Long) args[0]).intValue();
                        log.add("read:" + index);
                        yield payload[index];
                    }
                    case "iterator" -> {
                        log.add("iterator");
                        yield new Iterator<Object>() {
                            int at;
                            @Override public Object next() {
                                log.add("pull:" + at);
                                return at == payload.length ? finished_.get_() : payload[at++];
                            }
                        };
                    }
                    default -> throw new AssertionError(method);
                });
    }

    private static final class CallableIdentity extends AbstractCallable<Sequential> {
        CallableIdentity() { super(ANYTHING, EMPTY, "identity", (short) -1); }
        @Override public Sequential $call$(Object arg) { return (Sequential) arg; }
    }

    private static final class Target extends AbstractCallable<Integer> {
        private final List<java.lang.String> trace;
        private final Object[] expected;
        Target(List<java.lang.String> trace, Object[] expected, short index) {
            super(INTEGER, EMPTY, "exact", index);
            this.trace = trace;
            this.expected = expected;
        }

        @Override public short $getVariadicParameterIndex$() {
            trace.add("index");
            return super.$getVariadicParameterIndex$();
        }
        @Override public Integer $call$() { return called(); }
        @Override public Integer $call$(Object a) { return called(a); }
        @Override public Integer $call$(Object a, Object b) { return called(a,b); }
        @Override public Integer $call$(Object a, Object b, Object c) { return called(a,b,c); }
        @Override public Integer $call$(Object... args) {
            require(args.length >= 4, "wrong Object[] overload");
            return called(args);
        }
        private Integer called(Object... args) {
            trace.add("arity:" + args.length);
            require(args.length == expected.length, "wrong arity");
            for (int i = 0; i < args.length; i++) require(args[i] == expected[i], "argument identity " + i);
            return Integer.instance(args.length);
        }
    }

    private static void refused(Class<? extends RuntimeException> type, Runnable call) {
        try { call.run(); }
        catch (RuntimeException ex) {
            if (type.isInstance(ex)) return;
            throw ex;
        }
        throw new AssertionError("Expected " + type.getName());
    }
    private static void require(boolean condition, java.lang.String message) {
        if (!condition) throw new AssertionError(message);
    }
}
