class Sample(shared Integer n) satisfies Numeric<Sample> {
    shared actual Sample plus(Sample other) => Sample(n + other.n);
    shared actual Sample negated => Sample(-n);
    shared actual Sample times(Sample other) => Sample(n * other.n);
    shared actual Sample divided(Sample other) => Sample(n / other.n);
}

class Rank(shared Integer score) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) => score <=> other.score;
}

shared void run() {
    print("A🚀BC".containsEvery("🚀A"));
    print("A🚀BC".containsEvery("CZ"));
    print("A🚀BC".containsEvery(""));
    print("".containsEvery("A"));
    print("A🚀BC".containsAny("Z🚀"));
    print("A🚀BC".containsAny("ZY"));
    print("A🚀BC".containsAny(""));
    print(smallest(Rank(9), Rank(1)).score == 1);
    print(largest(Rank(9), Rank(1)).score == 9);
    print(plus(Sample(4), Sample(3)).n == 7);
    print(times(Sample(4), Sample(3)).n == 12);
}
