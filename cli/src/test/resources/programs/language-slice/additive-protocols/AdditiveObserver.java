import ceylon.language.Invertible;
import ceylon.language.Summable;
import witness.Step;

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
        if (Step.class.getMethod("minus", Object.class).getDeclaringClass() != Invertible.class)
            throw new AssertionError("Step must inherit the runtime default");
        if (Summable.class.getProtectionDomain().getCodeSource().getLocation()
                .equals(Step.class.getProtectionDomain().getCodeSource().getLocation()))
            throw new AssertionError("Runtime and witness require separate artifacts");
        System.out.println("independent additive dispatch");
    }

    private static void check(long actual, long expected) {
        if (actual != expected) throw new AssertionError(actual + " != " + expected);
    }
}
