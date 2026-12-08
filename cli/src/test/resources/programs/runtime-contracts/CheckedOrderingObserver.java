import ceylon.language.Byte;
import ceylon.language.Character;
import ceylon.language.Comparable;
import ceylon.language.Comparison;
import ceylon.language.Enumerable;
import ceylon.language.Ordinal;
import ceylon.language.equal_;
import ceylon.language.larger_;
import ceylon.language.smaller_;
import ceylon.language.smallest_;
import ceylon.language.largest_;
import java.net.URLClassLoader;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import producer.greatest_;
import producer.least_;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class CheckedOrderingObserver {
    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        CategoryObserver.origin(CheckedOrderingObserver.class, observer);
        CategoryObserver.origin(least_.class, producer);
        CategoryObserver.origin(greatest_.class, producer);
        for (var owner : new Class<?>[]{Comparable.class, Comparison.class, Ordinal.class, Enumerable.class,
                Character.class, Byte.class, smallest_.class, largest_.class, equal_.class, smaller_.class, larger_.class})
            CategoryObserver.origin(owner, runtime);
        check(Comparable.class.getAnnotation(TypeParameters.class).value()[0].variance() == Variance.IN, "Comparable variance");
        check(Ordinal.class.getAnnotation(TypeParameters.class).value()[0].variance() == Variance.OUT, "Ordinal variance");
        check(Ordinal.class.getAnnotation(CaseTypes.class).of().equals("Other"), "Ordinal self type");
        check(Enumerable.class.getAnnotation(CaseTypes.class).of().equals("Other"), "Enumerable self type");
        check(Enumerable.class.getAnnotation(SatisfiedTypes.class).value()[0].contains("Ordinal<Other>"), "Enumerable parent");
        check(Comparison.class.getAnnotation(CaseTypes.class).value().length == 3, "Comparison closed cases");
        for (var first : new java.lang.String[]{"smaller", "larger"}) {
            try (var loader = new URLClassLoader(new java.net.URL[]{runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
                var one = loader.loadClass("ceylon.language." + first + "_").getMethod("get_").invoke(null);
                var second = first.equals("smaller") ? "larger" : "smaller";
                var opposite = one.getClass().getMethod("getReversed").invoke(one);
                check(opposite == loader.loadClass("ceylon.language." + second + "_").getMethod("get_").invoke(null), "reverse singleton");
                check(opposite.getClass().getMethod("getReversed").invoke(opposite) == one, "reverse round-trip");
                var equal = loader.loadClass("ceylon.language.equal_").getMethod("get_").invoke(null);
                check(equal.getClass().getMethod("getReversed").invoke(equal) == equal, "equal reverse identity");
                check(one.toString().equals(first), "constructor string");
            }
        }
        var small = Character.instance('A');
        var big = Character.instance(0x1f680);
        Comparable<Character> comparable = small;
        check(comparable.compare(big) == smaller_.get_() && comparable.smallerThan(big)
                && !comparable.largerThan(big) && comparable.notLargerThan(big) && !comparable.notSmallerThan(big), "native Character compare");
        check(least_.least(big, small) == small && greatest_.greatest(big, small) == big, "Ceylon forwarders with native Character");
        Enumerable<Character> characters = big;
        check(characters.neighbour(-1).intValue() == 0x1f67f && characters.offset(small) == 0x1f680 - 'A', "native Character offsets");
        Enumerable<Byte> bytes = Byte.instance((byte) 127);
        Ordinal<Byte> octets = bytes;
        check(octets.getSuccessor().byteValue() == Byte.getSuccessor((byte) 127)
                && octets.getPredecessor().byteValue() == Byte.getPredecessor((byte) 127)
                && bytes.neighbour(2).byteValue() == Byte.neighbour((byte) 127, 2)
                && bytes.offset(Byte.instance((byte) 0)) == Byte.offset((byte) 127, (byte) 0)
                && bytes.offsetSign(Byte.instance((byte) 0)) == Byte.offsetSign((byte) 127, (byte) 0), "native Byte ordinal and Enumerable slots");

        var first = new Rank(8);
        var tie = new Rank(8);
        var last = new Rank(9);
        Comparable<Rank> order = first;
        check(!order.largerThan(tie) && !order.smallerThan(tie)
                && order.notLargerThan(tie) && order.notSmallerThan(tie), "four inherited Comparable defaults");
        check(first.comparisons == 4 && first.other == tie, "virtual compare in inherited defaults");
        check(least_.least(first, tie) == first && tie.comparisons == 1 && tie.other == first, "minimum preserves its first tie operand");
        check(greatest_.greatest(first, tie) == tie && first.comparisons == 5 && first.other == tie, "maximum forwarding swaps source operands");
        check(least_.least(last, first) == first && first.comparisons == 6 && first.other == last, "minimum dispatch direction");
        check(greatest_.greatest(last, first) == last && last.comparisons == 1 && last.other == first, "maximum dispatch direction");
        var unordered = new Rank(10);
        unordered.unordered = true;
        var comparisons = first.comparisons;
        check(least_.least(unordered, first) == first && greatest_.greatest(first, unordered) == first
                && unordered.equalityCalls == 2 && first.comparisons == comparisons, "self inequality short-circuits virtual compare");
        check(first.equalityCalls == 2 && last.equalityCalls == 1 && tie.equalityCalls == 1, "one self-test per ordered left operand");

        Enumerable<Rank> enumerable = first;
        check(enumerable.getSuccessor().value == 9 && first.movement == 1, "successor forwards positive unit once");
        check(enumerable.getPredecessor().value == 7 && first.movement == -1 && first.movements == 2, "predecessor forwards negative unit once");
        check(enumerable.offsetSign(last) == -1 && first.offsetOther == last
                && enumerable.offsetSign(tie) == 0 && enumerable.offsetSign(new Rank(1)) == 1 && first.offsets == 3,
                "offsetSign calls the overridden offset once per input");
    }

    private static final class Rank implements Comparable<Rank>, Enumerable<Rank> {
        final int value;
        Rank other;
        Rank offsetOther;
        int comparisons;
        int equalityCalls;
        int movements;
        long movement;
        int offsets;
        boolean unordered;

        private final ceylon.language.Comparable$impl<Rank> order =
                new ceylon.language.Comparable$impl<>(TypeDescriptor.klass(Rank.class), this);
        private final ceylon.language.Enumerable$impl<Rank> sequence =
                new ceylon.language.Enumerable$impl<>(TypeDescriptor.klass(Rank.class), this);

        Rank(int value) { this.value = value; }
        public ceylon.language.Comparable$impl<Rank> $ceylon$language$Comparable$impl() { return order; }
        public ceylon.language.Enumerable$impl<Rank> $ceylon$language$Enumerable$impl() { return sequence; }
        public boolean largerThan(Rank other) { return order.largerThan(other); }
        public boolean smallerThan(Rank other) { return order.smallerThan(other); }
        public boolean notLargerThan(Rank other) { return order.notLargerThan(other); }
        public boolean notSmallerThan(Rank other) { return order.notSmallerThan(other); }
        public Rank getSuccessor() { return sequence.getSuccessor(); }
        public Rank getPredecessor() { return sequence.getPredecessor(); }
        public long offsetSign(Rank other) { return sequence.offsetSign(other); }
        @Override public Comparison compare(Rank argument) {
            comparisons++;
            other = argument;
            if (value < argument.value) return smaller_.get_();
            if (value > argument.value) return larger_.get_();
            return equal_.get_();
        }
        @Override public boolean equals(Object argument) {
            check(argument == this, "extremum equality uses the same left value twice");
            equalityCalls++;
            return !unordered;
        }
        @Override public int hashCode() { return java.lang.System.identityHashCode(this); }
        @Override public Rank neighbour(long step) {
            movements++;
            movement = step;
            return new Rank(value + (int) step);
        }
        @Override public long offset(Rank argument) {
            offsets++;
            offsetOther = argument;
            return java.lang.Long.compare(value, argument.value) * java.lang.Long.MAX_VALUE;
        }
    }

    private static void check(boolean condition, java.lang.String message) {
        if (!condition) throw new AssertionError(message);
    }
}
