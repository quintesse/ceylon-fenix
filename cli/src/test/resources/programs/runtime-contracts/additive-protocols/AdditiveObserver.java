import ceylon.language.Invertible;
import java.nio.file.Path;
import ceylon.language.Summable;
import protocolvalues.Step;

public final class AdditiveObserver {
    public static void main(String[] args) throws Exception {
        var left = new Step(31, "left");
        var right = new Step(8, "right");
        Summable<Step> addition = left;
        Invertible<Step> subtraction = left;
        check(left.subtract(subtraction, right).getAmount(), 23);
        check(left.subtractSelf(right).getAmount(), 23);
        check(left.operator(left, right).getAmount(), 23);
        check(subtraction.minus(right).getAmount(), 23);
        check(left.add(addition, right).getAmount(), 39);
        check(left.negateThrough(subtraction).getAmount(), -31);
        check(subtraction.getNegated().getAmount(), -31);
        if (Step.class.getMethod("minus", Invertible.class).getDeclaringClass() != Step.class)
            throw new AssertionError("Step must forward to the runtime default");
        if (!Path.of(Invertible.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(Path.of(args[0]).toRealPath()))
            throw new AssertionError("Invertible must load from the supplied language JAR");
        if (Summable.class.getProtectionDomain().getCodeSource().getLocation()
                .equals(Step.class.getProtectionDomain().getCodeSource().getLocation()))
            throw new AssertionError("Runtime and protocolvalues require separate artifacts");
        System.out.println("independent additive dispatch");
    }

    private static void check(long actual, long expected) {
        if (actual != expected) throw new AssertionError(actual + " != " + expected);
    }
}
