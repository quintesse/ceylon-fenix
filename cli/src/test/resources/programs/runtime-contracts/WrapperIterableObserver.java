import ceylon.language.Array;
import ceylon.language.Boolean;
import ceylon.language.Byte;
import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Float;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Tuple;
import ceylon.language.emptyIterator_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.eclipse.ceylon.common.NonNull;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.language.BooleanArray;
import org.eclipse.ceylon.compiler.java.language.ByteArray;
import org.eclipse.ceylon.compiler.java.language.CharArray;
import org.eclipse.ceylon.compiler.java.language.DoubleArray;
import org.eclipse.ceylon.compiler.java.language.FloatArray;
import org.eclipse.ceylon.compiler.java.language.IntArray;
import org.eclipse.ceylon.compiler.java.language.LongArray;
import org.eclipse.ceylon.compiler.java.language.ShortArray;
import org.eclipse.ceylon.compiler.java.metadata.ConstructorName;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

@SuppressWarnings("unchecked")
final class WrapperIterableObserver {
    static void verify(Path runtime, Path observer) throws Exception {
        CategoryObserver.origin(WrapperIterableObserver.class, observer);
        CategoryObserver.origin(NonNull.class, runtime.resolveSibling("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"));
        var booleans = new boolean[]{true, false, true, false, true};
        family(runtime, BooleanArray.class, boolean[].class, BooleanArray.getIterable(booleans),
                BooleanArray.getIterable(new boolean[0]), Boolean.$TypeDescriptor$, boolean[].class,
                List.of(Boolean.instance(true), Boolean.instance(false), Boolean.instance(true), Boolean.instance(false), Boolean.instance(true)),
                () -> booleans[0] = false, Boolean.instance(false));
        var bytes = new byte[]{-128, 0, 1, 73, 127};
        family(runtime, ByteArray.class, byte[].class, ByteArray.getIterable(bytes), ByteArray.getIterable(new byte[0]),
                Byte.$TypeDescriptor$, byte[].class, List.of(Byte.instance((byte)-128), Byte.instance((byte)0),
                        Byte.instance((byte)1), Byte.instance((byte)73), Byte.instance((byte)127)),
                () -> bytes[0] = -7, Byte.instance((byte)-7));
        var chars = new char[]{0xd83d, 'b', 'c', 'd', 0xde80};
        family(runtime, CharArray.class, char[].class, CharArray.getIterable(chars), CharArray.getIterable(new char[0]),
                Character.$TypeDescriptor$, int[].class, List.of(Character.instance(0xd83d), Character.instance('b'),
                        Character.instance('c'), Character.instance('d'), Character.instance(0xde80)),
                () -> chars[0] = 'z', Character.instance('z'));
        var shorts = new short[]{-32768, -2, 0, 3, 32767};
        family(runtime, ShortArray.class, short[].class, ShortArray.getIterable(shorts), ShortArray.getIterable(new short[0]),
                Integer.$TypeDescriptor$, long[].class, List.of(Integer.instance(-32768), Integer.instance(-2),
                        Integer.instance(0), Integer.instance(3), Integer.instance(32767)),
                () -> shorts[0] = -7, Integer.instance(-7));
        var ints = new int[]{-2147483648, -2, 0, 3, 2147483647};
        family(runtime, IntArray.class, int[].class, IntArray.getIterable(ints), IntArray.getIterable(new int[0]),
                Integer.$TypeDescriptor$, long[].class, List.of(Integer.instance(-2147483648L), Integer.instance(-2),
                        Integer.instance(0), Integer.instance(3), Integer.instance(2147483647L)),
                () -> ints[0] = -7, Integer.instance(-7));
        var longs = new long[]{Long.MIN_VALUE, -2, 0, 3, Long.MAX_VALUE};
        family(runtime, LongArray.class, long[].class, LongArray.getIterable(longs), LongArray.getIterable(new long[0]),
                Integer.$TypeDescriptor$, long[].class, List.of(Integer.instance(Long.MIN_VALUE), Integer.instance(-2),
                        Integer.instance(0), Integer.instance(3), Integer.instance(Long.MAX_VALUE)),
                () -> longs[0] = -7, Integer.instance(-7));
        var floats = new float[]{-2.5f, -1, 0.25f, 3, java.lang.Math.nextUp(1.0f)};
        family(runtime, FloatArray.class, float[].class, FloatArray.getIterable(floats), FloatArray.getIterable(new float[0]),
                Float.$TypeDescriptor$, double[].class, List.of(Float.instance(-2.5), Float.instance(-1),
                        Float.instance(0.25), Float.instance(3), Float.instance(java.lang.Math.nextUp(1.0f))),
                () -> floats[0] = -7, Float.instance(-7));
        var doubles = new double[]{-2.5, -1, 0.25, 3, 0x1.0000000000001p0};
        family(runtime, DoubleArray.class, double[].class, DoubleArray.getIterable(doubles), DoubleArray.getIterable(new double[0]),
                Float.$TypeDescriptor$, double[].class, List.of(Float.instance(-2.5), Float.instance(-1),
                        Float.instance(0.25), Float.instance(3), Float.instance(0x1.0000000000001p0)),
                () -> doubles[0] = -7, Float.instance(-7));
        var floatNan = base(FloatArray.getIterable(new float[]{java.lang.Float.NaN, -0.0f}));
        var doubleNan = base(DoubleArray.getIterable(new double[]{java.lang.Double.NaN, -0.0}));
        for (var values : List.of(floatNan, doubleNan)) {
            check(!values.contains(Float.instance(java.lang.Double.NaN)) && values.contains(Float.instance(0.0)), "native primitive == NaN and signed zero");
            check(java.lang.Double.isNaN(((Float) values.sequence().getFromFirst(0)).doubleValue()), "snapshot preserves NaN");
            check(java.lang.Double.doubleToRawLongBits(((Float) values.sequence().getFromFirst(1)).doubleValue())
                    == java.lang.Double.doubleToRawLongBits(-0.0), "snapshot preserves signed zero");
        }

        var text = new Array<Character>(Character.$TypeDescriptor$, ceylon.language.String.instance("A\uD83D\uDE80B"));
        check(text.getSize() == 3 && text.getFromFirst(1).codePoint == 0x1f680
                && ((int[]) text.toArray())[1] == 0x1f680, "String uses native code-point constructor path");
    }

    private static <E> void family(Path runtime, Class<?> owner, Class<?> carrier, Iterable<E, Null> factory,
                                   Iterable<E, Null> empty, TypeDescriptor valueType, Class<?> storage,
                                   List<E> values, Runnable mutation, E updated) throws Exception {
        CategoryObserver.origin(owner, runtime);
        var view = base(factory);
        var emptyView = base(empty);
        var marker = owner.getDeclaredClasses()[0];
        check(marker.getSimpleName().equals("with_") && marker.getAnnotation(ConstructorName.class).value().equals("with")
                && owner.getField("with_").get(null) == null, "original with marker and field");
        check(owner.getConstructor(marker, Iterable.class).getParameters()[1].isAnnotationPresent(NonNull.class)
                && owner.getMethod("from", Array.class).isAnnotationPresent(NonNull.class), "original native NonNull metadata");
        expectGuard(() -> owner.getConstructor(marker, Iterable.class).newInstance(null, factory));
        expectGuard(() -> owner.getMethod("from", Array.class).invoke(null, (Object) null));
        try {
            owner.getMethod("getIterable", carrier).invoke(null, (Object) null);
            throw new AssertionError("null carrier accepted");
        } catch (java.lang.reflect.InvocationTargetException rejected) {
            check(rejected.getCause() instanceof NullPointerException, "null carrier fails entering native view");
        }
        CategoryObserver.origin(view.getClass(), runtime);
        check(!java.lang.reflect.Modifier.isPublic(view.getClass().getModifiers()), "actual package-private native view");
        var cursor = factory.iterator();
        CategoryObserver.origin(cursor.getClass(), runtime);
        check(cursor.getClass().isAnonymousClass() && cursor.getClass().getEnclosingClass() == view.getClass(),
                "actual wrapper iterator companion");
        check(empty.iterator() == emptyIterator_.get_() && empty.iterator().next() == finished_.get_()
                && (Object) emptyView.sequence() == empty_.get_(), "canonical empty iterator, Finished and sequence");
        var arguments = java.util.List.of(((TypeDescriptor.Generic) view.$getType$()).getTypeArguments());
        check(arguments.getFirst() == valueType && arguments.getLast() == Null.$TypeDescriptor$, "wrapper constructor descriptors");
        check(cursor != factory.iterator() && cursor.next().equals(values.getFirst()) && factory.iterator().next().equals(values.getFirst()),
                "independent native cursors");
        check(read(factory).equals(values) && view.getSize() == 5 && !view.getEmpty()
                && view.getFirst().equals(values.getFirst()) && view.getLast().equals(values.getLast())
                && view.longerThan(4) && !view.longerThan(5) && view.shorterThan(6) && !view.shorterThan(5), "native first/last/size");
        var reads = new AtomicInteger();
        check(view.containsAny(probe(reads, new Object(), values.get(0))) && reads.get() == 2, "membership any exits early");
        reads.set(0);
        check(!view.containsEvery(probe(reads, values.get(0), new Object())) && reads.get() == 2, "membership every exits early");
        check(view.containsEvery(view) && !view.contains(null) && !view.contains(new Object()), "positive and negative native membership");
        var calls = new AtomicInteger();
        check(view.any(predicate(valueType, calls, 2)) && calls.get() == 2, "native Callable.any short circuit");
        calls.set(0);
        check(!view.any(predicate(valueType, calls, 6)) && calls.get() == 5, "native Callable.any exhaustion");
        check(view.defaultNullElements(valueType, values.getFirst()) == view && view.getCoalesced() == view, "native no-null identity");

        check(view.skip(0) == view && view.skip(-1) == view && view.take(5) == view && view.take(6) == view
                && base(view.take(-1)).getEmpty(), "original skip and take boundaries");
        for (long step : new long[]{0, -1}) {
            try {
                view.by(step);
                throw new AssertionError("accepted nonpositive stride");
            } catch (ceylon.language.AssertionError expected) {
                check(expected.getMessage().contains("step size"), "original stride diagnostic");
            }
        }
        var strided = base(view.by(3));
        check(read(strided).equals(List.of(values.get(0), values.get(3))) && strided.getLast().equals(values.get(4))
                && read(strided.getRest()).equals(List.of(values.get(1), values.get(4))), "original end-1 last and start+1 rest");
        var nested = base(view.by(2).skip(1).take(2));
        var nestedCopy = nested.sequence();
        check(nestedCopy.getSize() == 2 && nestedCopy.getFromFirst(0).equals(values.get(2))
                && nestedCopy.getFromFirst(1).equals(values.get(4)), "nested by/skip/take snapshot follows cursor order");

        var snapshot = view.sequence();
        var independent = new Array<E>(TypeDescriptor.klass(((TypeDescriptor.Class) valueType).getKlass()), new Sized<>(values));
        var original = new Array<E>(valueType, factory);
        var copy = new Array<E>(TypeDescriptor.klass(((TypeDescriptor.Class) valueType).getKlass()), original);
        check(independent.toArray().getClass() == storage && copy.toArray().getClass() == storage
                && original.toArray().getClass() == storage && copy.toArray() != original.toArray()
                && read(original).equals(values) && read(independent).equals(values) && read(copy).equals(values),
                "native materialization, sized list and native Array routes agree");
        original.set(0, updated);
        var beforeWrite = factory.iterator();
        mutation.run();
        check(view.getFirst().equals(updated) && beforeWrite.next().equals(updated), "original and existing iterator see carrier mutation");
        check(snapshot.getSize() == 5 && snapshot.getFromFirst(0).equals(values.getFirst())
                && ((TypeDescriptor.Generic) ((ReifiedType) snapshot).$getType$()).getTypeArgument(0) == valueType
                && copy.getFromFirst(0).equals(values.getFirst()) && independent.getFromFirst(0).equals(values.getFirst()),
                "snapshots preserve value and exact descriptor independently");
    }

    private static AbstractCallable<Boolean> predicate(TypeDescriptor type, AtomicInteger calls, int stop) {
        var arguments = TypeDescriptor.klass(Tuple.class, type, type, TypeDescriptor.klass(Empty.class));
        return new AbstractCallable<Boolean>(Boolean.$TypeDescriptor$, arguments, "Boolean(Element)", (short)-1) {
            @Override public Boolean $call$(Object value) { return Boolean.instance(calls.incrementAndGet() == stop); }
        };
    }

    private static Iterable<Object, Null> probe(AtomicInteger reads, Object... values) {
        return new BaseIterable<>(ceylon.language.Anything.$TypeDescriptor$, ceylon.language.Null.$TypeDescriptor$) {
            @Override public Iterator<Object> iterator() {
                return new Iterator<>() {
                    private int index;
                    @Override public Object next() {
                        reads.incrementAndGet();
                        return index < values.length ? values[index++] : finished_.get_();
                    }
                };
            }
        };
    }

    private static List<Object> read(Iterable<?, ?> view) {
        var result = new ArrayList<Object>();
        var cursor = view.iterator();
        for (var value = cursor.next(); value != finished_.get_(); value = cursor.next()) result.add(value);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <E> BaseIterable<E, Null> base(Iterable<E, ?> value) { return (BaseIterable<E, Null>) value; }

    private static final class Sized<E> extends ceylon.language.impl.BaseList<E> {
        private final List<E> values;
        Sized(List<E> values) { super(ceylon.language.Anything.$TypeDescriptor$); this.values = values; }
        @Override public Integer getLastIndex() { return values.isEmpty() ? null : Integer.instance(values.size() - 1); }
        @Override public long getSize() { return values.size(); }
        @Override public E getFromFirst(long index) { return index < 0 || index >= values.size() ? null : values.get((int) index); }
        @Override public ceylon.language.List<E> getRest() { return new Sized<>(values.subList(Math.min(1, values.size()), values.size())); }
        @Override public Iterator<E> iterator() {
            var cursor = values.iterator();
            return () -> cursor.hasNext() ? cursor.next() : finished_.get_();
        }
    }

    @FunctionalInterface private interface Guarded { void run() throws Exception; }

    private static void expectGuard(Guarded action) throws Exception {
        try {
            action.run();
            throw new AssertionError("native wrapper protocolvalues must throw");
        } catch (java.lang.reflect.InvocationTargetException refused) {
            check(refused.getCause() instanceof RuntimeException
                    && "Internal error: should never be called".equals(refused.getCause().getMessage()), "original wrapper guard");
        }
    }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }

}
