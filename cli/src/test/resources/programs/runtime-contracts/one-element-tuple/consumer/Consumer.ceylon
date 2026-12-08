shared class Consumer() {
    shared Integer size(Sequence<Integer> sequence) => sequence.size;
    shared Integer first(Sequence<Integer> sequence) => sequence.first;
    shared Integer? at(Sequence<Integer> sequence, Integer index) => sequence[index];
    shared Empty rest([Integer] tuple) => tuple.rest;
    shared Iterator<Integer> cursor(Sequence<Integer> sequence) => sequence.iterator();
    shared Integer|Finished pull(Iterator<Integer> cursor) => cursor.next();
}
