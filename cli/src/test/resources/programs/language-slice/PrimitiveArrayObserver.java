import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.IndexedCorrespondenceMutator;
import ceylon.language.empty_;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.BooleanArray;
import org.eclipse.ceylon.compiler.java.language.ByteArray;
import org.eclipse.ceylon.compiler.java.language.CharArray;
import org.eclipse.ceylon.compiler.java.language.DoubleArray;
import org.eclipse.ceylon.compiler.java.language.FloatArray;
import org.eclipse.ceylon.compiler.java.language.IntArray;
import org.eclipse.ceylon.compiler.java.language.LongArray;
import org.eclipse.ceylon.compiler.java.language.ShortArray;
import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
import org.eclipse.ceylon.compiler.java.metadata.Defaulted;
import org.eclipse.ceylon.compiler.java.metadata.Ignore;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
import org.eclipse.ceylon.compiler.java.metadata.ValueType;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

/** Separately compiled caller of the selected original primitive-array methods. */
public final class PrimitiveArrayObserver {
    public static void verify(Path runtime, Path observer) throws Exception {
        check(origin(PrimitiveArrayObserver.class).equals(observer.toRealPath()), "relocated observer");
        for (var owner : List.of(BooleanArray.class, ByteArray.class, CharArray.class, DoubleArray.class,
                FloatArray.class, IntArray.class, LongArray.class, ShortArray.class)) {
            check(origin(owner).equals(runtime.toRealPath()), "relocated owner: " + owner);
            check(owner.getAnnotation(Ceylon.class).major() == 8 && owner.isAnnotationPresent(ValueType.class)
                    && owner.getAnnotation(org.eclipse.ceylon.compiler.java.metadata.Class.class).constructors(),
                    "original metadata: " + owner);
            check(owner.getField("$TypeDescriptor$").get(null).equals(TypeDescriptor.klass(owner)),
                    "nominal descriptor: " + owner);
        }
        check(IntArray.class.getConstructor(int.class, int.class).getParameters()[1].isAnnotationPresent(Defaulted.class),
                "defaulted element metadata");
        var data = new int[4];
        check(data[2] == 0, "Java default initialization");
        data[0] = 11;
        data[1] = -123456;
        data[2] = 2_000_000_001;
        data[3] = 72;
        check(data[1] == -123456 && data[2] == 2_000_000_001, "primitive indexed access");

        var destination = new int[5];
        IntArray.copyTo(data, destination);
        same(destination, 11, -123456, 2_000_000_001, 72, 0);
        Arrays.fill(destination, 0);
        IntArray.copyTo(data, destination, 2);
        same(destination, 2_000_000_001, 72, 0, 0, 0);
        Arrays.fill(destination, 0);
        IntArray.copyTo(data, destination, 1, 2);
        same(destination, 0, 0, -123456, 2_000_000_001, 72);
        IntArray.copyTo(data, destination, 3, 1, 1);
        same(destination, 0, 72, -123456, 2_000_000_001, 72);
        try {
            IntArray.copyTo(data, destination, 3, 0, 2);
            throw new AssertionError("invalid copy returned");
        } catch (IndexOutOfBoundsException expected) {
            same(destination, 0, 72, -123456, 2_000_000_001, 72);
        }

        var initial = IntArray.$clone(data);
        check(initial != data && !IntArray.equals(data, initial) && IntArray.equals(data, data)
                && IntArray.hashCode(data) == data.hashCode() && IntArray.toString(data).equals(data.toString()),
                "array clone and direct Object methods");
        IntArray.copyTo(data, data, 0, 1, 3);
        same(data, 11, 11, -123456, 2_000_000_001);
        same(initial, 11, -123456, 2_000_000_001, 72);

        var first = originalGuard(() -> new IntArray(4));
        check(first != originalGuard(() -> new IntArray(4, 8)), "fresh original guard");
        originalGuard(() -> IntArray.instance(data));
        originalGuard(() -> IntArray.get(data, 0));
        originalGuard(() -> IntArray.set(data, 0, 99));
        check(data[0] == 11, "guarded setter never stores");

        for (var owner : List.of(Array.class, ArraySequence.class, empty_.class, finished_.class, IndexedCorrespondenceMutator.class))
            check(origin(owner).equals(runtime.toRealPath()), "relocated view dependency: " + owner);
        views();
    }

    private static void views() throws Exception {
        var booleans = new boolean[]{false, true, false};
        var emptyBooleans = new boolean[0];
        Array<Boolean> booleanView = BooleanArray.getArray(booleans);
        verifyView(BooleanArray.class, Boolean.class, booleans, emptyBooleans, booleanView, BooleanArray.getArray(booleans),
                BooleanArray.getArray(emptyBooleans), BooleanArray.getArray((boolean[]) null), false, true);

        var bytes = new byte[]{Byte.MIN_VALUE, 0, Byte.MAX_VALUE};
        var emptyBytes = new byte[0];
        Array<Byte> byteView = ByteArray.getArray(bytes);
        verifyView(ByteArray.class, Byte.class, bytes, emptyBytes, byteView, ByteArray.getArray(bytes),
                ByteArray.getArray(emptyBytes), ByteArray.getArray((byte[]) null), (byte) 27, (byte) -17);

        var chars = new char[]{'\0', '\ud83d', '\uffff'};
        var emptyChars = new char[0];
        Array<Character> charView = CharArray.getArray(chars);
        verifyView(CharArray.class, Character.class, chars, emptyChars, charView, CharArray.getArray(chars),
                CharArray.getArray(emptyChars), CharArray.getArray((char[]) null), '\ufffe', '\u00e9');

        var shorts = new short[]{Short.MIN_VALUE, 0, Short.MAX_VALUE};
        var emptyShorts = new short[0];
        Array<Short> shortView = ShortArray.getArray(shorts);
        verifyView(ShortArray.class, Short.class, shorts, emptyShorts, shortView, ShortArray.getArray(shorts),
                ShortArray.getArray(emptyShorts), ShortArray.getArray((short[]) null), (short) 313, (short) -117);

        var ints = new int[]{Integer.MIN_VALUE, 0, Integer.MAX_VALUE};
        var emptyInts = new int[0];
        Array<Integer> intView = IntArray.getArray(ints);
        verifyView(IntArray.class, Integer.class, ints, emptyInts, intView, IntArray.getArray(ints),
                IntArray.getArray(emptyInts), IntArray.getArray((int[]) null), 123456, -222);
        invalidBoxes(intView, ints);

        var longs = new long[]{Long.MIN_VALUE, 9_000_000_017L, Long.MAX_VALUE};
        var emptyLongs = new long[0];
        Array<Long> longView = LongArray.getArray(longs);
        verifyView(LongArray.class, Long.class, longs, emptyLongs, longView, LongArray.getArray(longs),
                LongArray.getArray(emptyLongs), LongArray.getArray((long[]) null), 6_000_000_017L, -7_000_000_000L);

        var floats = new float[]{Float.NaN, -0.0f, Float.MAX_VALUE};
        var emptyFloats = new float[0];
        Array<Float> floatView = FloatArray.getArray(floats);
        verifyView(FloatArray.class, Float.class, floats, emptyFloats, floatView, FloatArray.getArray(floats),
                FloatArray.getArray(emptyFloats), FloatArray.getArray((float[]) null), 0.0f, -0.0f);

        var doubles = new double[]{Double.NaN, -0.0, Double.MAX_VALUE};
        var emptyDoubles = new double[0];
        Array<Double> doubleView = DoubleArray.getArray(doubles);
        verifyView(DoubleArray.class, Double.class, doubles, emptyDoubles, doubleView, DoubleArray.getArray(doubles),
                DoubleArray.getArray(emptyDoubles), DoubleArray.getArray((double[]) null), 0.0, -0.0);
    }

    private static <Box> void verifyView(Class<?> wrapper, Class<Box> box, Object backing, Object emptyBacking,
            Array<Box> view, Array<Box> peer, Array<Box> empty, Array<Box> absent, Box external, Box write) throws Exception {
        var wrapperFactory = wrapper.getMethod("getArray", backing.getClass());
        var nativeFactory = Array.class.getMethod("instance", backing.getClass());
        var guard = wrapper.getMethod("getArray");
        var generic = "ceylon.language.Array<" + box.getName() + ">";
        check(wrapperFactory.getGenericReturnType().getTypeName().equals(generic)
                && nativeFactory.getGenericReturnType().getTypeName().equals(generic)
                && guard.getGenericReturnType().getTypeName().equals(generic), "exact Java-boxed signatures " + wrapper);
        check(wrapperFactory.isAnnotationPresent(Ignore.class) && nativeFactory.isAnnotationPresent(Ignore.class)
                && guard.getAnnotation(TypeInfo.class).value().equals("ceylon.language::Array<java.lang::" + box.getSimpleName() + ">"),
                "original view metadata " + wrapper);

        var element = TypeDescriptor.klass(box);
        var arrayType = TypeDescriptor.klass(Array.class, element);
        check(absent == null && empty.toArray() == emptyBacking && empty.getEmpty() && empty.getSize() == 0
                && empty.$getType$().equals(arrayType), "null and zero-length carrier " + wrapper);
        var emptySequence = empty.sequence();
        check((Object) emptySequence == empty_.get_() && emptySequence.getSize() == 0 && emptySequence.getFromFirst(0) == null
                && emptySequence.iterator().next() == finished_.get_(), "canonical Empty sequence " + wrapper);
        check(view != peer && view.toArray() == backing && peer.toArray() == backing && view.getSize() == 3
                && view.$getType$().equals(arrayType) && peer.$getType$().equals(arrayType), "fresh aliases " + wrapper);

        var first = java.lang.reflect.Array.get(backing, 0);
        var second = java.lang.reflect.Array.get(backing, 1);
        var last = java.lang.reflect.Array.get(backing, 2);
        check(sameBox(view.getFirst(), first) && view.getFromFirst(Long.MIN_VALUE) == null
                && view.getFromFirst(3) == null && view.getFromFirst(Long.MAX_VALUE) == null, "native read bounds and first " + wrapper);
        values(view, first, second, last);
        var liveTail = view.getRest();
        var liveCursor = view.iterator();
        check(sameBox(liveCursor.next(), first), "live cursor starts at original value " + wrapper);
        var snapshot = view.sequence();
        var reversed = view.span(index(2), index(0));
        var measured = view.measure(index(1), 2);
        var clipped = view.span(index(-5), index(1));
        var clippedMeasure = view.measure(index(-1), 3);
        var emptySlice = view.span(index(5), index(7));
        var emptyMeasure = view.measure(index(8), 1);
        check(((ReifiedType) snapshot).$getType$().equals(TypeDescriptor.klass(ArraySequence.class, element)),
                "sequence retains element descriptor " + wrapper);
        for (var copy : List.of(reversed, measured, clipped, clippedMeasure)) {
            check(copy.toArray() != backing && copy.toArray().getClass() == backing.getClass()
                    && copy.$getType$().equals(arrayType), "native copied carrier and descriptor " + wrapper);
        }
        for (var slice : List.of(emptySlice, emptyMeasure)) {
            check(slice.getEmpty() && slice.$getType$().equals(arrayType)
                    && (Object) slice.sequence() == empty_.get_() && slice.iterator().next() == finished_.get_(),
                    "empty slices retain element descriptor " + wrapper);
        }

        java.lang.reflect.Array.set(backing, 1, external);
        IndexedCorrespondenceMutator<Box> mutator = view;
        check(mutator.set(2, write) == null && sameBox(java.lang.reflect.Array.get(backing, 2), write),
                "checked mutator writes primitive backing " + wrapper);
        values(view, first, external, write);
        values(peer, first, external, write);
        values(liveTail, external, write);
        check(sameBox(liveCursor.next(), external) && sameBox(liveCursor.next(), write)
                && liveCursor.next() == finished_.get_(), "prior cursor sees writes and finishes " + wrapper);
        badWrite(view, -1, write, "array index -1 may not be negative");
        badWrite(view, 3, write, "array index 3 must be less than size of array 3");
        values(view, first, external, write);
        values(snapshot, first, second, last);
        values(reversed, last, second, first);
        values(measured, second, last);
        values(clipped, first, second);
        values(clippedMeasure, first, second);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void invalidBoxes(Array<Integer> view, int[] backing) {
        int value = backing[1];
        try {
            view.set(1, null);
            throw new AssertionError("invalid null unboxing returned");
        } catch (NullPointerException expected) {
            check(backing[1] == value, "null unboxing leaves the backing unchanged");
        }
        try {
            ((IndexedCorrespondenceMutator) view).set(1, "wrong box");
            throw new AssertionError("invalid box conversion returned");
        } catch (ClassCastException expected) {
            check(backing[1] == value, "wrong box leaves the backing unchanged");
        }
        try {
            new Array<>(TypeDescriptor.klass(Integer.class), view);
            throw new AssertionError("admitted Java box descriptor in iterable constructor");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().equals("Array requires the Integer|Null element descriptor"),
                    "original iterable constructor admission");
        }
    }

    private static <Box> void badWrite(Array<Box> view, long index, Box value, String message) {
        try {
            view.set(index, value);
            throw new AssertionError("out-of-range write returned");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().equals(message), "original native write bounds");
        }
    }

    private static ceylon.language.Integer index(long value) { return ceylon.language.Integer.instance(value); }

    private static void values(ceylon.language.List<?> view, Object... expected) {
        var cursor = view.iterator();
        check(view.getSize() == expected.length, "view size");
        for (int i = 0; i < expected.length; i++)
            check(sameBox(view.getFromFirst(i), expected[i]) && sameBox(cursor.next(), expected[i]), "indexed and cursor order at " + i);
        check(cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "canonical terminal sentinel");
    }

    private static boolean sameBox(Object actual, Object expected) {
        if (actual == null || actual.getClass() != expected.getClass()) return false;
        if (expected instanceof Float value) {
            float observed = (Float) actual;
            return Float.isNaN(value) ? Float.isNaN(observed) : Float.floatToRawIntBits(observed) == Float.floatToRawIntBits(value);
        }
        if (expected instanceof Double value) {
            double observed = (Double) actual;
            return Double.isNaN(value) ? Double.isNaN(observed) : Double.doubleToRawLongBits(observed) == Double.doubleToRawLongBits(value);
        }
        return actual.equals(expected);
    }

    private static RuntimeException originalGuard(Runnable call) {
        try {
            call.run();
            throw new AssertionError("original guard returned");
        } catch (RuntimeException failure) {
            check(failure.getClass() == RuntimeException.class
                    && "Internal error: should never be called".equals(failure.getMessage()), "original guard failure");
            return failure;
        }
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void same(int[] actual, int... expected) {
        check(Arrays.equals(actual, expected), "unexpected array values: " + Arrays.toString(actual));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

