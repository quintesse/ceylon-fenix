import demo { PairMode }
import ceylon.language { visit = eachPair }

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

void show(Integer left, Integer right) {
    print(left + right);
}

shared void run() {
    if (PairMode.fail()) {
        visit(source("left", 3, 1), source("right", 2, 10), void (Integer left, Integer right) {
            print(left + right);
            print(right / (left - left));
        });
        print("after callback");
    } else {
        visit({1,2,3}, {10,20}, (Integer left, Integer right) => print(left + right));
        visit(source("left", 3, 1), source("right", 2, 10), show);
        visit(PairInput("left", 2, 1), PairInput("right", 3, 10), show);
        visit(PairInput("left", 0, 1), PairInput("right", 2, 10), show);
        visit(PairInput("left", 3, 1), PairInput("right", 0, 10), show);
        print("done");
    }
}
