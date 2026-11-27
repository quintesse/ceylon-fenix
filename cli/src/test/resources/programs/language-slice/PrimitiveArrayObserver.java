import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.IndexedCorrespondenceMutator;
import ceylon.language.empty_;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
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
        ceylonViews();
        numericOwners(runtime);
    }

    private record Views<Box>(Array<Box> live, Array<Box> empty, Array<Box> absent) {}

    private static void ceylonViews() {
        var flags = new boolean[]{false, true, false};
        var emptyFlags = new boolean[0];
        Array<ceylon.language.Boolean> booleanView = BooleanArray.getBooleanArray(flags);
        check(booleanView.getFromFirst(0) == ceylon.language.false_.get_()
                && booleanView.getFromFirst(1) == ceylon.language.true_.get_(), "canonical Boolean boxes");
        verifyAliases(Boolean.class, ceylon.language.Boolean.class, ceylon.language.Boolean::instance, flags, emptyFlags,
                new Views<>(BooleanArray.getArray(flags), BooleanArray.getArray(emptyFlags), BooleanArray.getArray((boolean[]) null)),
                new Views<>(booleanView, BooleanArray.getBooleanArray(emptyFlags), BooleanArray.getBooleanArray((boolean[]) null)),
                BooleanArray.getBooleanArray(flags), false, true, true);

        var bytes = new byte[]{(byte) 0xff, 0, Byte.MAX_VALUE};
        var emptyBytes = new byte[0];
        Array<ceylon.language.Byte> byteView = ByteArray.getByteArray(bytes);
        check(byteView.getFromFirst(0).getSigned() == -1 && byteView.getFromFirst(0).getUnsigned() == 255, "real signed and unsigned Byte");
        verifyAliases(Byte.class, ceylon.language.Byte.class, ceylon.language.Byte::instance, bytes, emptyBytes,
                new Views<>(ByteArray.getArray(bytes), ByteArray.getArray(emptyBytes), ByteArray.getArray((byte[]) null)),
                new Views<>(byteView, ByteArray.getByteArray(emptyBytes), ByteArray.getByteArray((byte[]) null)),
                ByteArray.getByteArray(bytes), (byte) 15, (byte) -12, (byte) 8);

        var doubles = new double[]{Double.NaN, -0.0, 2.5};
        var emptyDoubles = new double[0];
        Array<ceylon.language.Float> floatView = DoubleArray.getFloatArray(doubles);
        verifyAliases(Double.class, ceylon.language.Float.class, ceylon.language.Float::instance, doubles, emptyDoubles,
                new Views<>(DoubleArray.getArray(doubles), DoubleArray.getArray(emptyDoubles), DoubleArray.getArray((double[]) null)),
                new Views<>(floatView, DoubleArray.getFloatArray(emptyDoubles), DoubleArray.getFloatArray((double[]) null)),
                DoubleArray.getFloatArray(doubles), 0.0, -0.0, 1.25);

        var points = new int[]{0x1f642, 'a', 0x10ffff};
        var emptyPoints = new int[0];
        Array<ceylon.language.Character> pointView = IntArray.getCodePointArray(points);
        check(pointView.getFromFirst(0).codePoint == 0x1f642, "supplementary code point");
        verifyAliases(Integer.class, ceylon.language.Character.class, ceylon.language.Character::instance, points, emptyPoints,
                new Views<>(IntArray.getArray(points), IntArray.getArray(emptyPoints), IntArray.getArray((int[]) null)),
                new Views<>(pointView, IntArray.getCodePointArray(emptyPoints), IntArray.getCodePointArray((int[]) null)),
                IntArray.getCodePointArray(points), 0x1f4a9, 0x10000, (int) 'x');

        var longs = new long[]{(1L << 53) + 1, -17, Long.MIN_VALUE};
        var emptyLongs = new long[0];
        Array<ceylon.language.Integer> integerView = LongArray.getIntegerArray(longs);
        check(integerView.getFromFirst(0).longValue() == (1L << 53) + 1, "integer above binary64 precision");
        verifyAliases(Long.class, ceylon.language.Integer.class, ceylon.language.Integer::instance, longs, emptyLongs,
                new Views<>(LongArray.getArray(longs), LongArray.getArray(emptyLongs), LongArray.getArray((long[]) null)),
                new Views<>(integerView, LongArray.getIntegerArray(emptyLongs), LongArray.getIntegerArray((long[]) null)),
                LongArray.getIntegerArray(longs), 1L << 56, Long.MAX_VALUE, -24L);
    }

    private static <JavaBox, Box> void verifyAliases(Class<JavaBox> javaBox, Class<Box> box, Function<JavaBox, Box> boxing,
            Object backing, Object emptyBacking, Views<JavaBox> javaViews, Views<Box> ceylonViews, Array<Box> peer,
            JavaBox rawWrite, JavaBox ceylonWrite, JavaBox javaWrite) {
        var javaView = javaViews.live();
        var ceylon = ceylonViews.live();
        var element = TypeDescriptor.klass(box);
        var descriptor = TypeDescriptor.klass(Array.class, element);
        var javaDescriptor = TypeDescriptor.klass(Array.class, TypeDescriptor.klass(javaBox));
        check(javaView.toArray() == backing && ceylon.toArray() == backing && peer.toArray() == backing
                && (Object) ceylon != javaView && ceylon != peer, "fresh aliases over one backing " + box);
        check(ceylon.$getType$().equals(descriptor) && peer.$getType$().equals(descriptor)
                && javaView.$getType$().equals(javaDescriptor), "exact alias descriptors " + box);
        check(javaViews.absent() == null && ceylonViews.absent() == null
                && javaViews.empty().toArray() == emptyBacking && ceylonViews.empty().toArray() == emptyBacking
                && javaViews.empty().$getType$().equals(javaDescriptor) && ceylonViews.empty().$getType$().equals(descriptor)
                && (Object) ceylonViews.empty().sequence() == empty_.get_()
                && (Object) javaViews.empty().sequence() == empty_.get_(), "null and supplied empty carriers " + box);

        var before = List.of(javaView.getFromFirst(0), javaView.getFromFirst(1), javaView.getFromFirst(2));
        var first = boxing.apply(before.get(0));
        var second = boxing.apply(before.get(1));
        var last = boxing.apply(before.get(2));
        check(box.isInstance(first) && sameBox(ceylon.getFirst(), first), "exact Ceylon first box " + box);
        values(javaView, before.toArray());
        values(ceylon, first, second, last);
        var tail = ceylon.getRest();
        var javaTail = javaView.getRest();
        var cursor = ceylon.iterator();
        check(sameBox(cursor.next(), first), "live named cursor " + box);

        var snapshot = ceylon.sequence();
        var reversed = ceylon.span(index(2), index(0));
        var measured = ceylon.measure(index(1), 2);
        var empty = ceylon.span(index(7), index(8));
        var emptyMeasure = ceylon.measure(index(-9), 1);
        check(((ReifiedType) snapshot).$getType$().equals(TypeDescriptor.klass(ArraySequence.class, element)),
                "named sequence keeps the Ceylon element " + box);
        check(reversed.toArray() != backing && measured.toArray() != backing && reversed.toArray() != measured.toArray()
                && reversed.toArray().getClass() == backing.getClass() && measured.toArray().getClass() == backing.getClass()
                && reversed.$getType$().equals(descriptor) && measured.$getType$().equals(descriptor), "native copied carriers " + box);
        check(empty.toArray().getClass() == backing.getClass() && empty.toArray() != emptyBacking
                && empty.toArray() == emptyMeasure.toArray() && empty.getEmpty() && emptyMeasure.getEmpty()
                && empty.$getType$().equals(descriptor) && emptyMeasure.$getType$().equals(descriptor)
                && (Object) empty.sequence() == empty_.get_(), "native typed empty sentinel " + box);

        java.lang.reflect.Array.set(backing, 1, rawWrite);
        IndexedCorrespondenceMutator<Box> checked = ceylon;
        check(checked.set(2, boxing.apply(ceylonWrite)) == null && javaView.set(0, javaWrite) == null,
                "checked and Java writes use the common carrier " + box);
        values(javaView, javaWrite, rawWrite, ceylonWrite);
        values(ceylon, boxing.apply(javaWrite), boxing.apply(rawWrite), boxing.apply(ceylonWrite));
        values(peer, boxing.apply(javaWrite), boxing.apply(rawWrite), boxing.apply(ceylonWrite));
        values(tail, boxing.apply(rawWrite), boxing.apply(ceylonWrite));
        values(javaTail, rawWrite, ceylonWrite);
        check(sameBox(cursor.next(), boxing.apply(rawWrite)) && sameBox(cursor.next(), boxing.apply(ceylonWrite))
                && cursor.next() == finished_.get_(), "prior named cursor sees writes and canonical Finished");
        check(ceylon.getFromFirst(-1) == null && ceylon.getFromFirst(3) == null && javaView.getFromFirst(Long.MAX_VALUE) == null,
                "both bounds routes remain native " + box);
        badWrite(ceylon, -1, first, "array index -1 may not be negative");
        badWrite(ceylon, 3, first, "array index 3 must be less than size of array 3");
        refuseRaw(ceylon, rawWrite);
        refuseRaw(javaView, boxing.apply(rawWrite));
        values(snapshot, first, second, last);
        values(reversed, last, second, first);
        values(measured, second, last);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void refuseRaw(Array<?> view, Object wrong) {
        var expected = view.getFromFirst(1);
        var raw = (IndexedCorrespondenceMutator) view;
        try {
            raw.set(1, null);
            throw new AssertionError("null unbox returned");
        } catch (NullPointerException acceptable) {
            check(sameBox(view.getFromFirst(1), expected), "null write preserves backing");
        }
        try {
            raw.set(1, wrong);
            throw new AssertionError("wrong box write returned");
        } catch (ClassCastException acceptable) {
            check(sameBox(view.getFromFirst(1), expected), "wrong box write preserves backing");
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void numericOwners(Path runtime) throws Exception {
        var one = ceylon.language.Byte.instance((byte) 1);
        ceylon.language.Binary<ceylon.language.Byte> binary = one;
        var erased = (ceylon.language.Binary) binary;
        check(binary.set(7).getSigned() == -127 && ((ceylon.language.Byte) erased.clear(0)).getZero()
                && ((ceylon.language.Byte) ((ceylon.language.Summable) one).plus(one)).getUnsigned() == 2
                && ((ceylon.language.Byte) ((ceylon.language.Invertible) one).minus(one)).getZero(), "real and erased Byte protocols");
        var integer = index(31);
        var floating = ceylon.language.Float.instance(31.0);
        check(integer.equals(floating) && floating.equals(integer)
                && ceylon.language.Float.plus(floating.doubleValue(), 0.25) == 31.25, "mixed scalar equality and Float call");
        var precise = index((1L << 53) + 1);
        var rounded = ceylon.language.Float.instance(0x1.0p53);
        check(!precise.equals(rounded) && !rounded.equals(precise), "strict mixed precision bound");
        check(integer.$getType$() == ceylon.language.Integer.$TypeDescriptor$
                && floating.$getType$() == ceylon.language.Float.$TypeDescriptor$
                && one.$getType$() == ceylon.language.Byte.$TypeDescriptor$, "scalar owner reification");
        for (var owner : List.of(ceylon.language.Boolean.class, ceylon.language.Character.class, ceylon.language.Byte.class,
                ceylon.language.Integer.class, ceylon.language.Float.class, ceylon.language.Binary.class,
                ceylon.language.Invertible.class, TypeDescriptor.class))
            check(origin(owner).equals(runtime.toRealPath()), "selected numeric owner " + owner);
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
        if (expected instanceof ceylon.language.Float value) {
            double observed = ((ceylon.language.Float) actual).doubleValue();
            double number = value.doubleValue();
            return Double.isNaN(number) ? Double.isNaN(observed)
                    : Double.doubleToRawLongBits(observed) == Double.doubleToRawLongBits(number);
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

