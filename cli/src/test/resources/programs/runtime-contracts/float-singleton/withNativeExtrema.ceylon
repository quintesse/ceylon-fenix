import ceylon.language { Real=Float }

shared void withNativeExtrema() {
    withNativeAggregates();
    value original = Array({2.0, 1.0});
    print(Real.min(aggregateArray("min array once", original)) else -1.0);
    List<Float> list = original;
    print(Real.max(list) else -1.0);
    print(Real.min(Array({0.0, -0.0})) else 9.0);
    print(Real.max(Array({-0.0, 0.0})) else 9.0);
    print(Real.min(Array<Float>(empty)) else -1.0);
}
