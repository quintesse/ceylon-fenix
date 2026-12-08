shared class Consumer() {
    shared Integer size(Sequence<Integer?> input) => input.size;
    shared Integer? first(Sequence<Integer?> input) => input.first;
    shared Integer? at(Sequential<Integer?> input, Integer index) => input[index];
    shared Empty rest(Singleton<Integer?> input) => input.rest;
    shared Sequence<Integer?> widen(Singleton<Integer?> input) => input;
    shared Sequential<Integer?> sequential(Sequence<Integer?> input) => input;
    shared Sequential<Integer?> widenSequential(Sequential<Integer> input) => input;
    shared Iterator<Integer?> cursor(Sequence<Integer?> input) => input.iterator();
    shared Iterator<Integer?> sequentialCursor(Sequential<Integer?> input) => input.iterator();
    shared Iterator<Integer?> widenCursor(Iterator<Integer> input) => input;
    shared Integer?|Finished pull(Iterator<Integer?> input) => input.next();
}
