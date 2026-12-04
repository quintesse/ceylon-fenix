class Rank() satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) => equal;
}
Comparable<Rank> rank() => Rank();
shared void run() { print(rank().smallerThan(Rank())); }
