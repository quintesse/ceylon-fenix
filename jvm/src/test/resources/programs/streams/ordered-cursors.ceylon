import demo { CursorTrace }

class TraceCursor(String label, Integer count, Integer step) satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        CursorTrace.hit(label + " pull");
        if (index >= count) { return finished; }
        return ++index * step;
    }
}

class TraceStream(String label, Integer count, Integer step) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        CursorTrace.hit(label + " open");
        return TraceCursor(label, count, step);
    }
}

Integer sumPairs({Integer*} left, {Integer*} right) {
    value first = left.iterator();
    value second = right.iterator();
    variable Integer total = 0;
    while (!is Finished x = first.next(), !is Finished y = second.next()) {
        total += x + y;
    }
    return total;
}

Iterator<Integer> forValue(Integer x, Iterator<Integer> right) {
    print(x);
    return right;
}

void firstPair({Integer*} left, {Integer*} right) {
    value first = left.iterator();
    value second = right.iterator();
    if (!is Finished x = first.next(), !is Finished y = forValue(x, second).next()) {
        print(x + y);
    } else {
        print("unpaired");
    }
}

shared void run() {
    value mode = CursorTrace.mode();
    if (mode == 0) {
        print(sumPairs({1,2,3}, {10,20}));
        print(sumPairs(TraceStream("left", 3, 1), TraceStream("right", 2, 10)));
        print(sumPairs(TraceStream("left", 2, 1), TraceStream("right", 3, 10)));
        firstPair(TraceStream("left", 1, 1), TraceStream("right", 1, 10));
        firstPair(TraceStream("left", 1, 1), TraceStream("right", 0, 10));
        firstPair(TraceStream("left", 0, 1), TraceStream("right", 1, 10));
    }
    if (mode == 1) {
        print(sumPairs(TraceStream("left", 1, 1), TraceStream("right", 1, 10)));
    }
    if (mode == 2) {
        firstPair(TraceStream("left", 1, 1), TraceStream("right", 1, 10));
    }
    if (mode == 3) {
        print(sumPairs(TraceStream("left", 0, 1), TraceStream("right", 1, 10)));
        firstPair(TraceStream("left", 0, 1), TraceStream("right", 1, 10));
    }
}
