Integer indexed(Integer offset) => (9..5)[offset] else -7;

Integer indexedMeasure(Integer size, Integer offset) {
    value measured = 4:size;
    if (is Range<Integer> actual = measured) {
        return actual[offset] else -7;
    }
    return -8;
}

void runIndexed() {
    print(indexed(1));
    print(indexed(-1));
    print(indexed(5));
    print(indexedMeasure(3, 1));
    print(indexedMeasure(3, -1));
    print(indexedMeasure(3, 3));
    print(indexedMeasure(0, 0));
}

Integer traceSliceOperand(Integer operand) {
    print(operand);
    return operand;
}

void runInclusiveSlices() {
    show((traceSliceOperand(9)..traceSliceOperand(5))[traceSliceOperand(1)..traceSliceOperand(3)]);
    show((9..5)[3..1]);
}
