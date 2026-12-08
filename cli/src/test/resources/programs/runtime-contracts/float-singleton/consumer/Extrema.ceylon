import ceylon.language { Floating=Float }

shared interface ExtremaInputs {
    shared formal Iterable<Float,Null> create();
}

shared class Extrema() {
    shared Float? least(Iterable<Float,Null> input) => Floating.min(input);
    shared Float? greatest(Iterable<Float,Null> input) => Floating.max(input);
    shared Float leastNonempty(Iterable<Float,Nothing> input) => Floating.min(input);
    shared Float greatestNonempty(Iterable<Float,Nothing> input) => Floating.max(input);
    shared Float? widened(Iterable<Float,Nothing> input) => Floating.min<Null>(input);
    shared Iterable<Float,Null> asNullable(Iterable<Float,Nothing> input) => input;
    shared Float? from(ExtremaInputs input) => Floating.min(input.create());
    shared Float? leastEmpty() => Floating.min(empty);
    shared Float greatestSingleton(Singleton<Float> input) => Floating.max(input);
    shared Float total(Iterable<Float,Nothing> input) => Floating.sum(input);
    shared Float orElse(Iterable<Float,Null> input) {
        if (exists result = Floating.max(input)) {
            return result;
        }
        return -1.0;
    }
}
