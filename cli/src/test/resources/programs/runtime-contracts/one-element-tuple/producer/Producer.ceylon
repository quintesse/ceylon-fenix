shared class Producer() {
    shared [Integer] create(Integer item) => [item];
    shared Tuple<Integer,Integer,Empty> construct(Integer item, Empty tail)
            => Tuple<Integer,Integer,Empty>(item, tail);
}
