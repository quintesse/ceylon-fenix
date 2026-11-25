shared void withFloatAggregates() {
    withFloat();
    print(Float.sum(empty));
    print(Float.product(Singleton<Float>(-0.0)));
}
