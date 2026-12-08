shared class Consumer() {
    shared Boolean matching(Iterable<Character,Null> left, Iterable<Character?,Null> right,
                            Boolean selecting(Character first, Character? second))
            => everyPair(left, right, selecting);

    shared Boolean nullableLeft(Iterable<Character?,Null> left, Iterable<Character,Null> right,
                                Boolean(Character?,Character) selecting)
            => everyPair(left, right, selecting);

    shared Boolean listShape(Iterable<Character,Null> left, Iterable<Anything,Null> right,
                             Boolean(Character,Anything) selecting)
            => everyPair(left, right, selecting);

    shared Boolean direct(Character left, Character? right, Boolean(Character,Character?) selecting)
            => selecting(left, right);
}
