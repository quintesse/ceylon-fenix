shared class OptionalConsumer() {
    shared Integer size(Sequential<Integer> sequence) => sequence.size;
    shared Integer? at(Sequential<Integer> sequence, Integer index) => sequence[index];
    shared Sequential<Integer> rest(Sequential<Integer> sequence) => sequence.rest;
    shared Iterator<Integer> cursor(Sequential<Integer> sequence) => sequence.iterator();
    shared Integer|Finished pull(Iterator<Integer> cursor) => cursor.next();
    shared Sequential<Integer> choose(Integer? item) => emptyOrSingleton<Integer?>(item);
    shared Sequential<Integer> fromEmpty(Empty input) => input;
    shared Integer sizeOfEmptyLiteral() => size([]);
    shared Integer sizeOfEmptyArm(Integer? item) {
        if (is Empty saved = emptyOrSingleton<Integer?>(item)) {
            return size(saved);
        }
        return -1;
    }
}
