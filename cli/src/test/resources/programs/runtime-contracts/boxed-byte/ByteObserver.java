import ceylon.language.Binary;
import ceylon.language.Byte;
import ceylon.language.Enumerable;
import ceylon.language.Invertible;
import ceylon.language.Ordinal;
import ceylon.language.Summable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class ByteObserver {
    private static final long[] EDGES = {Long.MIN_VALUE, -257, -9, -8, -1, 0, 1, 6, 7, 8, 9, 255, 256, Long.MAX_VALUE};

    public static void main(String[] args) {
        var all = new Byte[256];
        for (int i = 0; i < all.length; i++) all[i] = Byte.instance((byte) i);
        for (int i = 0; i < all.length; i++) {
            var value = all[i];
            byte signed = (byte) i;
            var recreated = new Byte(i + 256L);
            check(recreated != value && value.equals(recreated) && recreated.equals(value), "boxed value equality");
            check(new Byte(signed).byteValue() == signed && Byte.equals(signed, recreated), "constructor and primitive equality");
            check(Byte.valueOf(java.lang.Byte.toString(signed)).equals(value), "Java valueOf");
            check(value.getSigned() == signed && Byte.getSigned(signed) == signed, "signed value");
            check(value.byteValue() == signed && value.getUnsigned() == i && Byte.getUnsigned(signed) == i, "unsigned value");
            check(value.getEven() == ((i & 1) == 0) && Byte.getEven(signed) == value.getEven(), "even");
            check(value.getZero() == (i == 0) && Byte.getZero(signed) == value.getZero(), "zero");
            check(value.getUnit() == (i == 1) && Byte.getUnit(signed) == value.getUnit(), "unit");
            check(value.hashCode() == signed && Byte.hashCode(signed) == signed, "hash");
            check(value.toString().equals(java.lang.Integer.toString(i)) && Byte.toString(signed).equals(value.toString()), "text");
            check(value.$getType$() == Byte.$TypeDescriptor$
                    && value.$getType$().equals(TypeDescriptor.klass(Byte.class)), "nominal reification");
            var integer = ceylon.language.Integer.instance(signed);
            var floating = ceylon.language.Float.instance(signed);
            check(!value.equals(integer) && !integer.equals(value) && !value.equals(floating)
                    && !floating.equals(value) && !value.equals(null), "nominal equality");
            Binary<Byte> bits = value;
            Invertible<Byte> inverse = value;
            Ordinal<Byte> ordinal = value;
            check(bits.getNot().byteValue() == (byte) ~signed && Byte.getNot(signed) == (byte) ~signed, "not");
            check(inverse.getNegated().byteValue() == (byte) -signed && Byte.getNegated(signed) == (byte) -signed, "negation");
            check(ordinal.getSuccessor().byteValue() == (byte) (signed + 1)
                    && Byte.getSuccessor(signed) == (byte) (signed + 1), "successor");
            check(ordinal.getPredecessor().byteValue() == (byte) (signed - 1)
                    && Byte.getPredecessor(signed) == (byte) (signed - 1), "predecessor");
            for (var other : all) checkPair(value, other);
            for (long edge : EDGES) checkIndex(value, edge);
        }
        for (long edge : EDGES) check(new Byte(edge).byteValue() == (byte) edge, "long congruence");
        var byteZero = all[0];
        expectMixinFailure(byteZero::$ceylon$language$Binary$impl);
        expectMixinFailure(byteZero::$ceylon$language$Enumerable$impl);
        expectMixinFailure(byteZero::$ceylon$language$Invertible$impl);
        System.out.println("native Byte verified across 256 carriers");
    }

    private static void checkPair(Byte left, Byte right) {
        byte a = left.byteValue();
        byte b = right.byteValue();
        Summable<Byte> sum = left;
        Invertible<Byte> inverse = left;
        Enumerable<Byte> cyclic = left;
        Binary<Byte> bits = left;
        check(left.equals(right) == (a == b) && Byte.equals(a, right) == (a == b), "equality of carrier pairs");
        check(sum.plus(right).byteValue() == (byte) (a + b) && Byte.plus(a, b) == (byte) (a + b), "addition");
        check(inverse.minus(right).byteValue() == (byte) (a - b) && Byte.minus(a, b) == (byte) (a - b), "subtraction");
        check(bits.and(right).byteValue() == (byte) (a & b) && Byte.and(a, b) == (byte) (a & b), "and");
        check(bits.or(right).byteValue() == (byte) (a | b) && Byte.or(a, b) == (byte) (a | b), "or");
        check(bits.xor(right).byteValue() == (byte) (a ^ b) && Byte.xor(a, b) == (byte) (a ^ b), "xor");
        int offset = (a - b) & 255;
        check(cyclic.offset(right) == offset && Byte.offset(a, b) == offset, "cyclic offset");
        check(cyclic.offsetSign(right) == (a == b ? 0 : 1)
                && Byte.offsetSign(a, b) == (a == b ? 0 : 1), "cyclic offset sign");
    }

    private static void checkIndex(Byte value, long index) {
        byte a = value.byteValue();
        int unsigned = a & 255;
        int shift = (int) (index & 7);
        Binary<Byte> bits = value;
        Enumerable<Byte> cyclic = value;
        check(bits.leftLogicalShift(index).byteValue() == (byte) (a << shift)
                && Byte.leftLogicalShift(a, index) == (byte) (a << shift), "left shift");
        check(bits.rightLogicalShift(index).byteValue() == (byte) (unsigned >>> shift)
                && Byte.rightLogicalShift(a, index) == (byte) (unsigned >>> shift), "logical right shift");
        check(bits.rightArithmeticShift(index).byteValue() == (byte) (a >> shift)
                && Byte.rightArithmeticShift(a, index) == (byte) (a >> shift), "arithmetic right shift");
        check(cyclic.neighbour(index).byteValue() == (byte) (a + index)
                && Byte.neighbour(a, index) == (byte) (a + index), "neighbour");
        boolean valid = index >= 0 && index < 8;
        int mask = valid ? 1 << (int) index : 0;
        byte cleared = (byte) (unsigned & ~mask);
        byte set = (byte) (unsigned | mask);
        byte flipped = (byte) (unsigned ^ mask);
        check(bits.get(index) == ((unsigned & mask) != 0) && Byte.get(a, index) == bits.get(index), "get");
        check(bits.clear(index).byteValue() == cleared && Byte.clear(a, index) == cleared, "clear");
        check(bits.flip(index).byteValue() == flipped && Byte.flip(a, index) == flipped, "flip");
        check(bits.set$bit(index) && bits.set(index).byteValue() == set
                && bits.set(index, true).byteValue() == set && Byte.set(a, index) == set
                && Byte.set(a, index, true) == set, "omitted and explicit set");
        check(bits.set(index, false).byteValue() == cleared && Byte.set(a, index, false) == cleared, "explicit unset");
        if (!valid)
            check(bits.set(index) == value && bits.clear(index) == value && bits.flip(index) == value, "ignored index receiver identity");
    }

    private static void expectMixinFailure(Runnable call) {
        try {
            call.run();
        } catch (RuntimeException expected) {
            check("Internal error: should never be called".equals(expected.getMessage()), "native mixin failure");
            return;
        }
        throw new AssertionError("unexpected native mixin access");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
