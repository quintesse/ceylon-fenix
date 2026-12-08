class Rank(shared Integer number) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other)
            => if (number < other.number) then smaller
               else if (number > other.number) then larger
               else equal;
}

Comparison compare(Comparable<Character> view, Character other) => view.compare(other);

Character advance(Enumerable<Character> view, Integer amount) => view.neighbour(amount);

Integer distance(Enumerable<Character> view, Character other) => view.offset(other);

Character predecessor(Ordinal<Character> view) => view.predecessor;

shared void run() {
    Character face = '\{#01F600}';
    Character next = advance(face, 1);
    print(face.integer);
    print(face.hash * face.hash);
    print(compare(face, next) === smaller);
    print(distance(face, next));
    print(predecessor(next) == face);
    print(Rank(1).smallerThan(Rank(2)));
    print(Rank(2).notLargerThan(Rank(2)));
}
