shared class CompleteIntegerCalls() {
    shared Integral<Integer> keep(Integral<Integer> input) => input;
    shared Integer modulo(Integral<Integer> input, Integer modulus) => input.modulo(modulus);
    shared Integer set(Binary<Integer> input, Integer index) => input.set(index);
    shared Integer power(Exponentiable<Integer,Integer> input, Integer exponent) => input.power(exponent);
    shared String formatValue(Integer input, Integer radix, Character separator) => Integer.format(input, radix, separator);
    shared Integer sumValues(Iterable<Integer,Null> input) => Integer.sum(input);
    shared Integer productValues(Iterable<Integer,Null> input) => Integer.product(input);
    shared Integer lowestOr(Iterable<Integer,Null> input, Integer fallback) {
        if (exists lowest = Integer.min(input)) { return lowest; }
        return fallback;
    }
    shared Integer strictMin(Iterable<Integer,Nothing> input) => Integer.min(input);
}

