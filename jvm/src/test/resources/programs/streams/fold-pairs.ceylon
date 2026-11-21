import demo { PairMode }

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

{Integer*} source(String side, Integer count, Integer scale) {
    print(side + " argument");
    return PairInput(side, count, scale);
}

Integer initial() {
    print("initial");
    return 7;
}

Integer(Integer,Integer,Integer) callback(Boolean fail) {
    print("callback factory");
    return (Integer partial, Integer left, Integer right) {
        print(partial);
        print(left);
        print(right);
        if (fail) { return right / (left - left); }
        return 100 * partial + 10 * left + right;
    };
}

shared void run() {
    if (PairMode.fail()) {
        print(foldPairs(source("left", 3, 1), source("right", 2, 10), initial(), callback(true)));
        print("after callback");
    } else {
        print(foldPairs({1,2,3}, {10,20}, 0, (Integer p, Integer x, Integer y) => p+x+y));
        print(foldPairs(source("left", 3, 1), source("right", 2, 10), initial(), callback(false)));
        print(foldPairs(source("left", 0, 1), source("right", 2, 10), initial(), callback(false)));
        print(foldPairs(source("left", 2, 1), source("right", 0, 10), initial(), callback(false)));
        print(foldPairs<Integer,Integer,Integer>(empty, {10}, 1703, (Integer p, Integer x, Integer y) => p+x+y));
    }
}
