import ceylon.language.Comparable;
import ceylon.language.Exponentiable;
import ceylon.language.Invertible;
import ceylon.language.Multiplicable;
import ceylon.language.Number;
import ceylon.language.Numeric;
import ceylon.language.equal_;
import ceylon.language.larger_;
import ceylon.language.smaller_;
import java.nio.file.Path;
import protocolvalues.Count;
import protocolvalues.Step;

public final class NumberProtocolObserver {
    private static void require(boolean condition, String check) {
        if (!condition) throw new AssertionError(check);
    }

    public static void main(String[] args) throws Exception {
        var negative = new Step(-2);
        var zero = new Step(0);
        var positive = new Step(2);
        var exponent = new Count(3);
        Number<Step> number = negative;
        Comparable<Step> ordered = number;
        Invertible<Step> invertible = number;
        Multiplicable<Step> multiplicable = number;
        Numeric<Count> count = exponent;
        Exponentiable<Step, Count> power = negative;

        require(negative.signOf(negative) == -1 && negative.signOf(zero) == 0 && negative.signOf(positive) == 1,
                "Ceylon sign");
        require(number.getSign() == -1 && zero.getSign() == 0 && positive.getSign() == 1, "Java sign");
        require(negative.magnitudeOf(negative).getN() == 2 && negative.magnitudeOf(positive) == positive,
                "Ceylon magnitude");
        require(number.getMagnitude().getN() == 2 && positive.getMagnitude() == positive
                && zero.getMagnitude() == zero, "Java magnitude");
        require(negative.compareThroughNumber(number, zero) == smaller_.get_()
                && negative.compareThroughNumber(number, negative) == equal_.get_()
                && negative.compareThroughNumber(positive, negative) == larger_.get_()
                && negative.ordered(number, zero), "Ceylon comparison");
        require(ordered.compare(zero) == smaller_.get_() && number.compare(negative) == equal_.get_()
                && positive.compare(negative) == larger_.get_(), "Java comparison");
        require(ordered.smallerThan(zero) && ordered.notLargerThan(negative)
                && !ordered.largerThan(zero) && !ordered.notSmallerThan(zero), "Comparable defaults");
        require(invertible.minus(positive).getN() == -4 && multiplicable.times(positive).getN() == -4
                && count.divided(new Count(1)).getN() == 3, "shared numeric ancestors");
        require(negative.scaled(number, 3).getN() == -6 && number.timesInteger(3).getN() == -6,
                "primitive Integer formal");
        require(negative.raised(power, exponent).getN() == -8 && power.power(exponent).getN() == -8,
                "distinct exponent and erased dispatch");

        var runtime = Path.of(args[0]).toRealPath();
        var library = Path.of(args[1]).toRealPath();
        for (var owner : new Class<?>[] {Number.class, Exponentiable.class, Numeric.class, Multiplicable.class,
                Comparable.class, smaller_.class})
            require(origin(owner).equals(runtime), "runtime owner " + owner.getName());
        require(origin(Step.class).equals(library) && origin(Count.class).equals(library), "source owners");
        System.out.println("linked numeric defaults and distinct exponent dispatch");
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }
}
