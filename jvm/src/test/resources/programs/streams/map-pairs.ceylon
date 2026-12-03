import demo { StreamFailure }

class PairCursor(String side, Integer count, Integer scale) satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        StreamFailure.hit(side + " pull");
        if (index >= count) { return finished; }
        return ++index * scale;
    }
}

class PairInput(String side, Integer count, Integer scale) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        StreamFailure.hit(side + " open");
        return PairCursor(side, count, scale);
    }
}

{Integer*} source(String side, Integer count, Integer scale) {
    StreamFailure.hit(side + " source");
    return PairInput(side, count, scale);
}

Integer(Integer,Integer) mapping() {
    StreamFailure.hit("mapper factory");
    return (Integer left, Integer right) {
        StreamFailure.hit("mapper");
        return left + right;
    };
}

void showNext(Iterator<Integer> cursor) {
    if (!is Finished item = cursor.next()) { print(item); }
}

shared void run() {
    value mode = StreamFailure.mode();
    value leftCount = if (mode == 2) then 0 else 3;
    value mapped = mapPairs(source("left", leftCount, 1), source("right", 2, 10), mapping());
    print("constructed");
    value first = mapped.iterator();
    print("first opened");
    showNext(first);
    if (mode == 0) {
        value second = mapped.iterator();
        print("second opened");
        showNext(second);
        showNext(first);
        print(first.next() is Finished);
        print(first.next() is Finished);
        print(first.next() is Finished);
        showNext(second);
        print(second.next() is Finished);
        for (n in mapped) { print(n); }
    }
    print("after pulls");
}
