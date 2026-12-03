import ceylon.language { testPair = anyPair }

class OptionalCursor(String side, Integer length) satisfies Iterator<Integer?> {
    variable Integer index = 0;
    shared actual Integer?|Finished next() {
        print(side + " pull");
        if (index >= length) { return finished; }
        index++;
        if (index == 1) { return null; }
        return index;
    }
}

class OptionalInput(String side, Integer length) satisfies {Integer?*} {
    shared actual Iterator<Integer?> iterator() {
        print(side + " open");
        return OptionalCursor(side, length);
    }
}

Boolean leftMissing(Integer? x, Integer y) {
    print(x else -1);
    print(y);
    if (exists x) { return false; }
    return y == 10;
}

shared void run() {
    {Integer?+} nullable = {null,2};
    print(anyPair({1,2}, {10,20}, (Integer x, Integer y) => x+y == 22));
    print(testPair(nullable, {10,20}, leftMissing));
    print(anyPair<Integer?,Integer>(empty, {10,20}, leftMissing));
    print(anyPair({10,20}, nullable, (Integer x, Integer? y) {
        print(x);
        print(y else -2);
        return x == 20 && (y else 0) == 2;
    }));
    print(anyPair(OptionalInput("left", 2), OptionalInput("right", 3), (Integer? x, Integer? y) {
        print(x else -3);
        print(y else -4);
        return (x else 0) + (y else 0) < 0;
    }));
    print(anyPair({"a","b"}, {1,2}, (String label, Integer n) {
        print(label);
        print(n);
        return label == "b" && n == 2;
    }));
    print(everyPair(nullable, {10,20}, (Integer? x, Integer y) => (x else 0) < y));
    eachPair(nullable, {10,20}, (Integer? x, Integer y) => print((x else -3) + y));
    {Integer?+} nullableRight = {10,null};
    print(foldPairs(nullable, nullableRight, 17,
        (Integer total, Integer? x, Integer? y) => total + (x else -3) + (y else -5)));
}
