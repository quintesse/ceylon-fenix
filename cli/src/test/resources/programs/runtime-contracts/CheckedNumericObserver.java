import ceylon.language.Binary;
import ceylon.language.Byte;
import ceylon.language.Exponentiable;
import ceylon.language.Integral;
import ceylon.language.Invertible;
import ceylon.language.Number;
import ceylon.language.Numeric;
import ceylon.language.Scalable;
import ceylon.language.equal_;
import ceylon.language.larger_;
import ceylon.language.plus_;
import ceylon.language.smaller_;
import ceylon.language.times_;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.metadata.Defaulted;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import producer.addFrom_;
import producer.multiplyFrom_;

public final class CheckedNumericObserver {
    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        CategoryObserver.origin(CheckedNumericObserver.class, observer);
        CategoryObserver.origin(addFrom_.class, producer);
        CategoryObserver.origin(multiplyFrom_.class, producer);
        for (var type : List.of(Binary.class, Byte.class, Exponentiable.class, Integral.class, Invertible.class, Number.class,
                Numeric.class, Scalable.class, plus_.class, times_.class)) CategoryObserver.origin(type, runtime);
        var scaleParameters = Scalable.class.getAnnotation(TypeParameters.class).value();
        check(scaleParameters[0].variance() == Variance.IN && scaleParameters[1].variance() == Variance.OUT, "Scalable variance");
        check(Scalable.class.getAnnotation(CaseTypes.class).of().equals("Value"), "Scalable second self case");
        check(Exponentiable.class.getAnnotation(CaseTypes.class).of().equals("This"), "Exponentiable first self case");

        check(Binary.class.getMethod("set", long.class, boolean.class).getParameters()[1].isAnnotationPresent(Defaulted.class),
                "Binary.set records its checked defaulted parameter");

        var trace = new Trace();
        var a = new Whole(trace, -7);
        var b = new Whole(trace, 3);
        Invertible<Whole> invertible = a;
        check(invertible.minus(b).value == -10, "inherited minus result");
        trace.expect("negate:3", "plus:-7:-3");
        check(addFrom_.addFrom(a, b).value == -4, "Ceylon plus caller");
        trace.expect("plus:-7:3");
        check(multiplyFrom_.multiplyFrom(a, b).value == -21, "Ceylon times caller");
        trace.expect("times:3:-7");
        check(addFrom_.addFrom(Byte.instance((byte) 127), Byte.instance((byte) 1)).byteValue() == (byte) -128,
                "Ceylon plus caller uses actual native Byte bridge");

        Number<Whole> number = a;
        check(number.getMagnitude().value == 7 && number.getSign() == -1, "negative magnitude and sign");
        trace.expect("negative:-7", "negate:-7", "positive:-7", "negative:-7");
        var same = new Whole(trace, 3);
        number = b;
        check(number.getMagnitude() == b && number.getSign() == 1, "positive magnitude identity and sign");
        trace.expect("negative:3", "positive:3");
        Number<Whole> zero = new Whole(trace, 0);
        check(zero.getMagnitude() == zero && zero.getSign() == 0, "zero magnitude identity and sign");
        trace.expect("negative:0", "positive:0", "negative:0");
        check(number.compare(a) == larger_.get_(), "positive difference");
        trace.expect("negate:-7", "plus:3:7", "positive:10");
        check(number.compare(same) == equal_.get_(), "zero difference");
        trace.expect("negate:3", "plus:3:-3", "positive:0", "negative:0");
        number = a;
        check(number.compare(b) == smaller_.get_(), "negative difference");
        trace.expect("negate:3", "plus:-7:-3", "positive:-10", "negative:-10");

        Integral<Whole> integral = a;
        check(integral.modulo(b).value == 2, "negative remainder adjustment");
        trace.expect("positive:3", "remainder:-7:3", "negative:-1", "plus:-1:3");
        integral = new Whole(trace, 7);
        check(integral.modulo(b).value == 1, "positive remainder retains original result");
        trace.expect("positive:3", "remainder:7:3", "negative:1");
        for (long invalid : new long[]{0, -6}) {
            try {
                integral.modulo(new Whole(trace, invalid));
                throw new AssertionError("nonpositive modulus accepted");
            } catch (ceylon.language.AssertionError failure) {
                check(failure.getMessage().equals("modulus must be positive: ceylon:" + invalid), "exact assertion message");
            }
            trace.expect("positive:" + invalid, "string:" + invalid);
        }
        integral = b;
        check(integral.divides(new Whole(trace, 12)) && !integral.divides(new Whole(trace, 11)), "divides results");
        trace.expect("remainder:12:3", "zero:0", "remainder:11:3", "zero:2");
        var factor = new Factor(4);
        Exponentiable<Whole, Factor> power = b;
        Scalable<Factor, Whole> scale = b;
        check(power.power(factor).value == 81 && scale.scale(factor).value == 12, "distinct base/exponent and scale/value");
        trace.expect("power:3:4", "scale:3:4");

        Binary<Word> word = new Word(1, trace);
        check(word.set(3).value == 9 && word.set(0,false).value == 0 && word.clear(0).value == 0, "Binary default, explicit and clear");
        trace.expect("set:3:true", "set:0:false", "set:0:false");
        word = new Word(7, trace) {
            @Override public boolean set$bit(long index) { trace.add("supplier:" + index); return false; }
        };
        check(word.set(1).value == 5, "omitted argument calls overriding supplier first");
        trace.expect("supplier:1", "set:1:false");
        Binary<Byte> nativeByte = Byte.instance((byte) 1);
        check(nativeByte.set(7).byteValue() == Byte.set((byte) 1, 7, true)
                && nativeByte.set(0,false).byteValue() == (byte) 0 && nativeByte.clear(0).byteValue() == (byte) 0,
                "actual native Byte bit ABI");
    }

    private static final class Trace {
        private final List<String> operations = new ArrayList<>();
        void add(String operation) { operations.add(operation); }
        void expect(String... expected) {
            check(operations.equals(List.of(expected)), "operation sequence " + operations + " expected " + List.of(expected));
            operations.clear();
        }
    }

    private static final class Factor implements Numeric<Factor> {
        private final long value;
        private final ceylon.language.Invertible$impl<Factor> invertible =
                new ceylon.language.Invertible$impl<>(TypeDescriptor.klass(Factor.class), this);
        Factor(long value) { this.value = value; }
        public ceylon.language.Invertible$impl<Factor> $ceylon$language$Invertible$impl() { return invertible; }
        public Factor minus(Factor other) { return invertible.minus(other); }
        @Override public Factor plus(Factor other) { return new Factor(value + other.value); }
        @Override public Factor getNegated() { return new Factor(-value); }
        @Override public Factor times(Factor other) { return new Factor(value * other.value); }
        @Override public Factor divided(Factor other) { return new Factor(value / other.value); }
    }

    private static final class Whole implements Integral<Whole>, Exponentiable<Whole, Factor>, Scalable<Factor, Whole> {
        private final Trace trace;
        private final long value;
        private final TypeDescriptor type = TypeDescriptor.klass(Whole.class);
        private final ceylon.language.Invertible$impl<Whole> invertible = new ceylon.language.Invertible$impl<>(type, this);
        private final ceylon.language.Number$impl<Whole> number = new ceylon.language.Number$impl<>(type, this);
        private final ceylon.language.Comparable$impl<Whole> comparable = new ceylon.language.Comparable$impl<>(type, this);
        private final ceylon.language.Enumerable$impl<Whole> enumerable = new ceylon.language.Enumerable$impl<>(type, this);
        private final ceylon.language.Integral$impl<Whole> integral = new ceylon.language.Integral$impl<>(type, this);

        Whole(Trace trace, long value) { this.trace = trace; this.value = value; }
        public ceylon.language.Invertible$impl<Whole> $ceylon$language$Invertible$impl() { return invertible; }
        public ceylon.language.Number$impl<Whole> $ceylon$language$Number$impl() { return number; }
        public ceylon.language.Comparable$impl<Whole> $ceylon$language$Comparable$impl() { return comparable; }
        public ceylon.language.Enumerable$impl<Whole> $ceylon$language$Enumerable$impl() { return enumerable; }
        public ceylon.language.Integral$impl<Whole> $ceylon$language$Integral$impl() { return integral; }
        public Whole minus(Whole other) { return invertible.minus(other); }
        public Whole getMagnitude() { return number.getMagnitude(); }
        public long getSign() { return number.getSign(); }
        public ceylon.language.Comparison compare(Whole other) { return number.compare(other); }
        public boolean largerThan(Whole other) { return comparable.largerThan(other); }
        public boolean smallerThan(Whole other) { return comparable.smallerThan(other); }
        public boolean notLargerThan(Whole other) { return comparable.notLargerThan(other); }
        public boolean notSmallerThan(Whole other) { return comparable.notSmallerThan(other); }
        public Whole getSuccessor() { return enumerable.getSuccessor(); }
        public Whole getPredecessor() { return enumerable.getPredecessor(); }
        public long offsetSign(Whole other) { return enumerable.offsetSign(other); }
        public boolean divides(Whole other) { return integral.divides(other); }
        public Whole modulo(Whole other) { return integral.modulo(other); }
        private Whole changed(long next) { return new Whole(trace, next); }
        @Override public Whole plus(Whole other) { trace.add("plus:" + value + ":" + other.value); return changed(value + other.value); }
        @Override public Whole getNegated() { trace.add("negate:" + value); return changed(-value); }
        @Override public Whole times(Whole other) { trace.add("times:" + value + ":" + other.value); return changed(value * other.value); }
        @Override public Whole divided(Whole other) { return changed(value / other.value); }
        @Override public boolean getPositive() { trace.add("positive:" + value); return value > 0; }
        @Override public boolean getNegative() { trace.add("negative:" + value); return value < 0; }
        @Override public Whole getWholePart() { return this; }
        @Override public Whole getFractionalPart() { return changed(0); }
        @Override public Whole timesInteger(long other) { return changed(value * other); }
        @Override public Whole plusInteger(long other) { return changed(value + other); }
        @Override public Whole powerOfInteger(long other) { return changed((long) Math.pow(value, other)); }
        @Override public Whole remainder(Whole other) { trace.add("remainder:" + value + ":" + other.value); return changed(value % other.value); }
        @Override public boolean getZero() { trace.add("zero:" + value); return value == 0; }
        @Override public boolean getUnit() { return value == 1; }
        @Override public Whole neighbour(long offset) { return changed(value + offset); }
        @Override public long offset(Whole other) { return value - other.value; }
        @Override public String toString() { trace.add("string:" + value); return "ceylon:" + value; }
        @Override public Whole power(Factor other) { trace.add("power:" + value + ":" + other.value); return powerOfInteger(other.value); }
        @Override public Whole scale(Factor other) { trace.add("scale:" + value + ":" + other.value); return timesInteger(other.value); }
    }

    private static class Word implements Binary<Word> {
        final long value;
        final Trace trace;
        Word(long value, Trace trace) { this.value = value; this.trace = trace; }
        private final ceylon.language.Binary$impl<Word> defaults =
                new ceylon.language.Binary$impl<>(TypeDescriptor.klass(Word.class), this);
        public ceylon.language.Binary$impl<Word> $ceylon$language$Binary$impl() { return defaults; }
        public Word set(long index) { return set(index, set$bit(index)); }
        public boolean set$bit(long index) { return defaults.set$bit(index); }
        public Word clear(long index) { return defaults.clear(index); }

        private Word changed(long next) { return new Word(next, trace); }
        @Override public Word getNot() { return changed(~value); }
        @Override public Word leftLogicalShift(long shift) { return changed(value << shift); }
        @Override public Word rightLogicalShift(long shift) { return changed(value >>> shift); }
        @Override public Word rightArithmeticShift(long shift) { return changed(value >> shift); }
        @Override public Word and(Word other) { return changed(value & other.value); }
        @Override public Word or(Word other) { return changed(value | other.value); }
        @Override public Word xor(Word other) { return changed(value ^ other.value); }
        @Override public boolean get(long index) { return (value & (1L << index)) != 0; }
        @Override public Word set(long index, boolean bit) {
            trace.add("set:" + index + ":" + bit);
            return changed(bit ? value | (1L << index) : value & ~(1L << index));
        }
        @Override public Word flip(long index) { return changed(value ^ (1L << index)); }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
