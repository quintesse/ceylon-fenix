import ceylon.language { Real=Float }

Array<Float> aggregateArray(String label, Array<Float> input) {
    print(label);
    return input;
}

shared void withNativeAggregates() {
    withArray();
    print(Real.sum(aggregateArray("sum array once", Array({16777216.0, 1.0, -16777216.0}))));
    print(Real.product(aggregateArray("product array once", Array({1.00000011920928955078125, 0.99999988079071044921875}))));
    value zeros = Array.ofSize(1, 0.0);
    zeros.set(0, -0.0);
    List<Float> list = zeros;
    print(Real.sum(list));
    print(Real.product(zeros));
}
