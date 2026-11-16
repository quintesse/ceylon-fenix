class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print("compare");
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Comparable<Rank> viewed(Rank rank) => rank;
class Marked() satisfies Comparable<Marked> {
    shared actual Comparison compare(Marked other) { print("compare marked"); return equal; }
    shared actual Boolean smallerThan(Marked other) { print("override"); return false; }
}
Rank mark(String label, Integer n) { print(label); return Rank(n); }
shared void run() {
    value low = Rank(1);
    value high = Rank(2);
    print(viewed(low).compare(high).string);
    print(viewed(high).largerThan(low));
    print(low.smallerThan(high));
    print(viewed(low).notSmallerThan(low));
    print(high.notLargerThan(low));
    print((viewed(mark("left",1)) <=> mark("right",2)).reversed.string);
    print(Rank(2) > Rank(1));
    print(viewed(Rank(1)) <= Rank(1));
    print(Rank(1) >= Rank(2));
    print(Marked() < Marked());
    print(false && mark("skip",1) < Rank(2));
}
