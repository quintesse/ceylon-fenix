import ceylon.language { some=anyPair }

class PairCursor(String side, Integer count, Integer scale) satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        print(side + " pull");
        if (index >= count) { return finished; }
        return ++index * scale;
    }
}

class PairInput(String side, Integer count, Integer scale) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print(side + " open");
        return PairCursor(side, count, scale);
    }
}

Boolean match(Integer left, Integer right) {
    print(left);
    print(right);
    return left + right == 22;
}

shared void run() {
    print(some({1,2,3}, {10,20}, (Integer x, Integer y) => x + y == 22));
    print(some(PairInput("left", 3, 1), PairInput("right", 2, 10), match));
    print(everyPair(PairInput("left", 3, 1), PairInput("right", 2, 10), match));
    print(some(PairInput("left", 0, 1), PairInput("right", 2, 10), match));
    print(everyPair(PairInput("left", 3, 1), PairInput("right", 0, 10), match));
    print(some<Integer,Integer>(empty, {10}, match));
    print(everyPair<Integer,Integer>({1}, empty, match));
}
