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
import org.eclipse.ceylon.compiler.java.metadata.ValueType;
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

