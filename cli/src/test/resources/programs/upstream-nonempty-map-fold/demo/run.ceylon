Integer square(Integer item) => item * item;

Integer add(Integer partial, Integer item) => partial + item;

{Integer+} squares({Integer+} values) => values.map(square);

void report({Integer+} values) {
    Integer first = values.first;
    print(first);
    print(values.fold(0, add));
}

void reportRunningTotals({Integer*} values) {
    {Integer+} totals = values.scan {
        accumulating = add;
        initial = 10;
    };
    for (total in totals) {
        print(total);
    }
}

class EmptyProjectionCursor() satisfies Iterator<Integer> {
    shared actual Integer|Finished next() => finished;
}

class EmptyProjection() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() => EmptyProjectionCursor();

    shared actual {Result*} map<Result>(Result collecting(Integer element)) {
        print(collecting(5));
        return [];
    }
}

void reportEmptyProjection({Integer*} values) {
    for (item in values.map(square)) {
        print(item);
    }
}

void summarize({Integer+} values) {
    {Integer+} mapped = squares(values);
    report(mapped);
}

shared void run() {
    summarize(2..4);
    summarize(4..2);
    summarize(3..3);
    reportRunningTotals([]);
    reportRunningTotals(1..3);
    reportEmptyProjection(EmptyProjection());
}
