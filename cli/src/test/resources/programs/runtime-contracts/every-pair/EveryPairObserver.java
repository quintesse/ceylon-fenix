import ceylon.language.Anything;
import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Tuple;
import ceylon.language.finished_;
import consumer.Consumer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.NullCursor;
import producer.Producer;

public final class EveryPairObserver {
    private static final int SMILE = 0x1f600;
    private static final Character SUPPLEMENTARY = Character.instance(SMILE);
    private static final Character BMP = Character.instance('A');
    private final List<String> trace = new ArrayList<>();
    private final Producer producer = new Producer();
    private final Consumer consumer = new Consumer();

    public static void main(String[] args) throws Exception {
        new EveryPairObserver().verify(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]));
        System.out.println("everyPair preserves binary descriptors, pull order, data null and failure identity");
    }

    private void verify(Path runtime, Path producerJar, Path consumerJar) throws Exception {
        var matching = producer.matching(SMILE);
        var nullableLeft = producer.acceptsNull(SMILE);
        var fallback = producer.listShape(SMILE);
        var character = TypeDescriptor.klass(Character.class);
        var optional = TypeDescriptor.union(character, TypeDescriptor.klass(Null.class));
        var anything = TypeDescriptor.klass(Anything.class);
        var bool = TypeDescriptor.klass(Boolean.class);
        check(optional.equals(TypeDescriptor.union(TypeDescriptor.klass(Null.class), character)), "unordered Character union");
        check(!anything.equals(TypeDescriptor.klass(Object.class)), "distinct logical Anything identity");
        var rightOptional = verifyDescriptor(matching, bool, optional, character, optional);
        verifyDescriptor(nullableLeft, bool, optional, optional, character);
        verifyDescriptor(fallback, bool, anything, character, anything);
        check(matching.getClass().getMethod("$call$", Object.class, Object.class).getReturnType() == Boolean.class,
                "native binary bridge result");
        check(origin(matching.getClass()).equals(producerJar.toRealPath())
                && origin(Consumer.class).equals(consumerJar.toRealPath())
                && origin(Callable.class).equals(runtime.toRealPath())
                && origin(ceylon.language.everyPair_.class).equals(runtime.toRealPath()), "independent defining artifacts");

        check(consumer.direct(SMILE, SUPPLEMENTARY, matching) && !consumer.direct(SMILE, null, matching), "direct Ceylon invocation");
        check(consumer.matching(ceylon.language.String.instance("😀"), input("R", SUPPLEMENTARY), matching),
                "supplementary pair through native String");
        expect("R open", "R pull 0");
        check(consumer.matching(input("L", SUPPLEMENTARY), input("R", SUPPLEMENTARY), matching), "equal pair");
        expect("L open", "R open", "L pull 0", "R pull 0", "L pull 1");

        check(!consumer.matching(input("L", SUPPLEMENTARY, BMP), input("R", null, SUPPLEMENTARY), matching),
                "a null value on the right is passed to the callback and makes it false");
        expect("L open", "R open", "L pull 0", "R pull 0");
        check(consumer.nullableLeft(input("L", (Character) null), input("R", SUPPLEMENTARY), nullableLeft),
                "a null on the left reaches the other logical position");
        expect("L open", "R open", "L pull 0", "R pull 0", "L pull 1");
        var nullableSource = new ceylon.language.impl.BaseIterable<Character, Null>(optional, Null.$TypeDescriptor$) {
            public Iterator<? extends Character> iterator() { return new NullCursor(); }
        };
        check(consumer.nullableLeft(nullableSource, input("R", SUPPLEMENTARY), nullableLeft),
                "separately compiled Ceylon Iterator yields data null before Finished");
        expect("R open", "R pull 0");
        check(consumer.listShape(input("L", SUPPLEMENTARY), input("R", new Object()), fallback),
                "List-compatible Anything argument is erased without a Character cast");
        expect("L open", "R open", "L pull 0", "R pull 0", "L pull 1");

        check(consumer.matching(input("L"), input("R", SUPPLEMENTARY), matching), "empty left");
        expect("L open", "R open", "L pull 0");
        check(consumer.matching(input("L", BMP), input("R"), matching), "empty right");
        expect("L open", "R open", "L pull 0", "R pull 0");
        check(consumer.matching(input("L", SUPPLEMENTARY, BMP), input("R", SUPPLEMENTARY), matching), "right exhausts first");
        expect("L open", "R open", "L pull 0", "R pull 0", "L pull 1", "R pull 1");
        check(consumer.matching(input("L", SUPPLEMENTARY), input("R", SUPPLEMENTARY, BMP), matching), "left exhausts first");
        expect("L open", "R open", "L pull 0", "R pull 0", "L pull 1");

        var failure = new IllegalStateException("predicate failed");
        var throwing = new AbstractCallable<Boolean>(bool, rightOptional, "throwing predicate", (short) -1) {
            @Override public Boolean $call$(Object left, Object right) {
                check(left == SUPPLEMENTARY && right == null, "ordered throwing predicate operands");
                trace.add("predicate");
                throw failure;
            }
        };
        try {
            consumer.matching(input("L", SUPPLEMENTARY, BMP), input("R", null, SUPPLEMENTARY), throwing);
            throw new AssertionError("expected predicate failure");
        } catch (IllegalStateException caught) {
            check(caught == failure, "same exception");
        }
        expect("L open", "R open", "L pull 0", "R pull 0", "predicate");
    }

    private static TypeDescriptor verifyDescriptor(Callable<Boolean> callback, TypeDescriptor result,
            TypeDescriptor element, TypeDescriptor left, TypeDescriptor right) {
        var descriptor = (TypeDescriptor.Class) ((AbstractCallable<?>) callback).$getType$();
        check(descriptor.getKlass() == Callable.class && descriptor.getTypeArgument(0).equals(result), "Callable result");
        var pair = descriptor.getTypeArgument(1);
        var tail = TypeDescriptor.klass(Tuple.class, right, right, TypeDescriptor.klass(Empty.class));
        check(pair.equals(TypeDescriptor.klass(Tuple.class, element, left, tail)), "ordered two-position Tuple descriptor");
        return pair;
    }

    @SafeVarargs
    private final <T> Iterable<T,Null> input(String side, T... values) {
        return new ceylon.language.impl.BaseIterable<T, Null>(Anything.$TypeDescriptor$, Null.$TypeDescriptor$) {
            public Iterator<T> iterator() {
                trace.add(side + " open");
                return new Iterator<>() {
                    private int position;

                    @Override public Object next() {
                        trace.add(side + " pull " + position);
                        return position < values.length ? values[position++] : finished_.get_();
                    }
                };
            }
        };
    }

    private void expect(String... expected) {
        check(trace.equals(List.of(expected)), "pull order " + trace + " expected " + List.of(expected));
        trace.clear();
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
