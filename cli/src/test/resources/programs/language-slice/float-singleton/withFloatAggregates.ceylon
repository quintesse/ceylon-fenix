shared void withFloatAggregates() {
    floatWitnessPrelude();
    print(Float.sum(empty));
    print(Float.smallest(Float.product(Singleton<Float>(-0.0)), Float.largest(-1.0, 0.0)));
}
