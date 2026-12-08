shared class MixedFloatCalls() {
    shared Number<Float> keep(Number<Float> input) => input;
    shared Float magnitude(Number<Float> input) => input.magnitude;
    shared Float powerOfInteger(Number<Float> input, Integer exponent) => input.powerOfInteger(exponent);
    shared Float power(Exponentiable<Float,Float> input, Float exponent) => input.power(exponent);
    shared Comparison compare(Number<Float> input, Float other) => input.compare(other);
    shared Float|ParseException parse(String text) => Float.parse(text);
    shared String format(Float input) => Float.format(input);
    shared Float? lowest(Iterable<Float,Null> source) => Float.min(source);
    shared Float strictMin(Iterable<Float,Nothing> source) => Float.min(source);
}

