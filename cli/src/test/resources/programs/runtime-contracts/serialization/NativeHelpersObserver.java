package ceylon.language.serialization;

import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.Map;
import org.eclipse.ceylon.compiler.java.language.Getter;
import org.eclipse.ceylon.compiler.java.language.GetterBoolean;
import org.eclipse.ceylon.compiler.java.language.GetterByte;
import org.eclipse.ceylon.compiler.java.language.GetterChar;
import org.eclipse.ceylon.compiler.java.language.GetterDouble;
import org.eclipse.ceylon.compiler.java.language.GetterFloat;
import org.eclipse.ceylon.compiler.java.language.GetterInt;
import org.eclipse.ceylon.compiler.java.language.GetterLong;
import org.eclipse.ceylon.compiler.java.language.VariableBox;
import org.eclipse.ceylon.compiler.java.language.VariableBoxBoolean;
import org.eclipse.ceylon.compiler.java.language.VariableBoxByte;
import org.eclipse.ceylon.compiler.java.language.VariableBoxDouble;
import org.eclipse.ceylon.compiler.java.language.VariableBoxInt;
import org.eclipse.ceylon.compiler.java.language.VariableBoxLong;

public final class NativeHelpersObserver {
    public static void main(String[] args) throws Exception {
        verify(Path.of(args[0]).toRealPath(), Path.of(args[1]).toRealPath());
    }

    static void verify(Path runtime, Path observer) throws Exception {
        check(!runtime.equals(observer) && origin(NativeHelpersObserver.class).equals(observer), "independent observer origin");
        var getters = Map.of(Getter.class, Object.class, GetterBoolean.class, boolean.class, GetterByte.class, byte.class,
                GetterChar.class, char.class, GetterDouble.class, double.class, GetterFloat.class, float.class,
                GetterInt.class, int.class, GetterLong.class, long.class);
        for (var entry : getters.entrySet()) {
            var owner = entry.getKey();
            var method = owner.getDeclaredMethod("get_");
            check(origin(owner).equals(runtime) && Modifier.isPublic(owner.getModifiers()) && owner.isInterface()
                    && owner.getDeclaredMethods().length == 1 && Modifier.isAbstract(method.getModifiers())
                    && method.getReturnType() == entry.getValue(), "getter ABI and origin " + owner);
        }
        check(Getter.class.getTypeParameters().length == 1
                && Getter.class.getMethod("get_").getGenericReturnType().equals(Getter.class.getTypeParameters()[0]),
                "reference getter's original type parameter");
        check(VariableBox.class.getTypeParameters().length == 1
                && VariableBox.class.getField("ref").getGenericType().equals(VariableBox.class.getTypeParameters()[0])
                && VariableBox.class.getConstructor(Object.class).getGenericParameterTypes()[0].equals(VariableBox.class.getTypeParameters()[0]),
                "reference box field and constructor type");
        box(runtime, VariableBox.class, Object.class, -7838884087749794052L);
        box(runtime, VariableBoxBoolean.class, boolean.class, 6775651874196114832L);
        box(runtime, VariableBoxByte.class, byte.class, 5937898843933134093L);
        box(runtime, VariableBoxDouble.class, double.class, -865429594096963247L);
        box(runtime, VariableBoxInt.class, int.class, -8191517797249618409L);
        box(runtime, VariableBoxLong.class, long.class, -6894579505815283454L);
        capture();
    }

    private static void capture() {
        var first = new java.lang.String("equal");
        var second = new java.lang.String("equal");
        var references = new VariableBox<java.lang.String>(first);
        Getter<java.lang.String> readReference = () -> references.ref;
        check(new VariableBox<>().ref == null && new VariableBox<>(null).ref == null && readReference.get_() == first,
                "reference constructors and original identity");
        references.ref = second;
        check(first != second && readReference.get_() == second, "captured reference follows mutation by identity");
        references.ref = null;
        check(readReference.get_() == null, "captured null");

        var flags = new VariableBoxBoolean(true);
        GetterBoolean readBoolean = () -> flags.ref;
        check(!new VariableBoxBoolean().ref && readBoolean.get_(), "boolean constructors");
        flags.ref = false;
        check(!readBoolean.get_(), "boolean mutation");

        var bytes = new VariableBoxByte((byte) -97);
        GetterByte readByte = () -> bytes.ref;
        check(new VariableBoxByte().ref == 0 && readByte.get_() == -97, "byte constructors");
        bytes.ref = (byte) 81;
        check(readByte.get_() == 81, "byte mutation");

        var doubles = new VariableBoxDouble(-5.25);
        GetterDouble readDouble = () -> doubles.ref;
        check(Double.doubleToRawLongBits(new VariableBoxDouble().ref) == 0L && readDouble.get_() == -5.25,
                "double constructors");
        doubles.ref = -0.0;
        check(Double.doubleToRawLongBits(readDouble.get_()) == Long.MIN_VALUE, "double mutation");

        var ints = new VariableBoxInt(-17);
        GetterInt readInt = () -> ints.ref;
        check(new VariableBoxInt().ref == 0 && readInt.get_() == -17, "int constructors");
        ints.ref = 91;
        check(readInt.get_() == 91, "int mutation");

        var longs = new VariableBoxLong(72_593_082_145L);
        GetterLong readLong = () -> longs.ref;
        check(new VariableBoxLong().ref == 0 && readLong.get_() == 72_593_082_145L, "long constructors");
        longs.ref = -13_194_139_533_313L;
        check(readLong.get_() == -13_194_139_533_313L, "long mutation");

        GetterChar readChar = () -> (char) 0xd7ff;
        GetterFloat readFloat = () -> -4.25f;
        check(readChar.get_() == 0xd7ff && Float.floatToRawIntBits(readFloat.get_()) == Float.floatToRawIntBits(-4.25f),
                "char and float getters");
    }

    private static void box(Path runtime, Class<?> owner, Class<?> component, long expectedSerial) throws Exception {
        var serial = owner.getDeclaredField("serialVersionUID");
        var ref = owner.getField("ref");
        check(origin(owner).equals(runtime) && Modifier.isPublic(owner.getModifiers()) && Serializable.class.isAssignableFrom(owner)
                && serial.getModifiers() == (Modifier.PRIVATE | Modifier.STATIC | Modifier.FINAL) && serial.getType() == long.class
                && ObjectStreamClass.lookup(owner).getSerialVersionUID() == expectedSerial
                && ref.getModifiers() == Modifier.PUBLIC && ref.getType() == component
                && owner.getConstructor() != null && owner.getConstructor(component) != null,
                "box constructors, mutable field, serialization and origin " + owner);
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean result, String detail) {
        if (!result) throw new AssertionError(detail);
    }
}
