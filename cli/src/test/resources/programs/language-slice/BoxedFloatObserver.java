import ceylon.language.Float;
import ceylon.language.Integer;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.NumericValue;

public final class BoxedFloatObserver {
    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        require(Path.of(Float.class.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(runtime)
                && Float.class.getClassLoader() == Integer.class.getClassLoader(), "runtime owner");

        var negativeZero = new Float(-0.0);
        var positiveZero = Float.instance(0.0);
        require(Double.doubleToRawLongBits(negativeZero.doubleValue()) == Long.MIN_VALUE, "unbox negative zero");
        require(Double.doubleToRawLongBits(positiveZero.doubleValue()) == 0, "unbox positive zero");
        ReifiedType reified = negativeZero;
        var descriptor = reified.$getType$();
        require(descriptor == Float.$TypeDescriptor$ && descriptor == positiveZero.$getType$()
                && descriptor.getKlass() == Float.class && descriptor.arguments().isEmpty()
                && descriptor.equals(TypeDescriptor.klass(Float.class)), "nominal Float descriptor");

        var zero = Integer.instance(0);
        require(negativeZero.equals(positiveZero) && positiveZero.equals(negativeZero), "signed zero equality");
        sameNumber(zero, negativeZero);
        sameNumber(zero, positiveZero);
        long limit = 1L << 53;
        for (long sign : new long[] {-1, 1}) {
            long inner = sign * (limit - 1);
            sameNumber(Integer.instance(inner), Float.instance(inner));
            for (long outer : new long[] {sign * limit, sign * (limit + 2)}) {
                var integer = Integer.instance(outer);
                var floating = Float.instance(outer);
                require(integer.equals(Integer.instance(outer)), "large Integer equality");
                require(floating.equals(Float.instance(outer)), "large Float equality");
                require(!floating.equals(integer) && !integer.equals(floating), "strict mixed precision limit " + outer);
                require(!Float.equals(outer, integer) && !Integer.equals(outer, floating), "static mixed precision limit " + outer);
            }
        }

        var half = Float.instance(0.5);
        var equalHalf = Float.instance(0.5);
        require(half.doubleValue() == 0.5 && half.equals(equalHalf)
                && half.hashCode() == equalHalf.hashCode() && half.hashCode() == Double.hashCode(0.5), "fractional hash");
        require(!half.equals(Float.instance(0.75)) && !half.equals(zero) && !zero.equals(half), "fractional equality");
        require(!half.equals(Double.valueOf(0.5)) && !half.equals(null), "non-Ceylon values");
        var nan = Float.instance(Double.NaN);
        require(!nan.equals(nan) && !nan.equals(Float.instance(Double.NaN)) && !nan.equals(zero)
                && !zero.equals(nan) && nan.hashCode() == Double.hashCode(Double.NaN), "NaN rules");
        var infinity = Float.instance(Double.POSITIVE_INFINITY);
        var negativeInfinity = Float.instance(Double.NEGATIVE_INFINITY);
        require(infinity.equals(Float.instance(Double.POSITIVE_INFINITY))
                && infinity.hashCode() == Double.hashCode(Double.POSITIVE_INFINITY)
                && negativeInfinity.equals(Float.instance(Double.NEGATIVE_INFINITY))
                && negativeInfinity.hashCode() == Double.hashCode(Double.NEGATIVE_INFINITY)
                && !infinity.equals(negativeInfinity) && !infinity.equals(zero) && !zero.equals(infinity), "infinity rules");

        for (var carrier : new Carrier[] {new Carrier(false), new Carrier(true)}) {
            require(!negativeZero.equals(carrier) && !zero.equals(carrier), "public equality rejects implementation carriers");
            require(Float.equals(0.0, carrier) && Integer.equals(0L, carrier), "static helper compatibility");
        }
        System.out.println("linked Float boxes, nominal descriptor and native numeric equality");
    }

    private record Carrier(boolean integer) implements NumericValue {
        public boolean $integer() { return integer; }
        public long $long() { return 0L; }
        public double $double() { return 0.0; }
    }

    private static void sameNumber(Integer integer, Float floating) {
        require(integer.equals(floating) && floating.equals(integer), "symmetric mixed equality");
        require(integer.hashCode() == floating.hashCode(), "mixed hash consistency");
        require(Integer.equals(integer.longValue(), floating) && Float.equals(floating.doubleValue(), integer),
                "static helpers accept runtime boxes");
    }

    private static void require(boolean truth, String message) {
        if (!truth) throw new AssertionError(message);
    }
}
