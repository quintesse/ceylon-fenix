shared class NativeAggregate() {
    shared Float sumArray(Array<Float> input) => Float.sum(input);
    shared Float productArray(Array<Float> input) => Float.product(input);
    shared Float sumList(List<Float> input) => Float.sum(input);
    shared Float productList(List<Float> input) => Float.product(input);
}
