class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print("compare");
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Comparable<Rank> viewed(Rank rank) => rank;
shared void run() {
    value low = Rank(1);
    value high = Rank(2);
    print(viewed(low).compare(high).string);
    print(viewed(high).largerThan(low));
    print(low.smallerThan(high));
    print(viewed(low).notSmallerThan(low));
    print(high.notLargerThan(low));
}
