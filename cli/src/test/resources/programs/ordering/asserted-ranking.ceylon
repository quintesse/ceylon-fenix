import ceylon.language {
    Order=Comparable, minimum=smallest, maximum=largest
}

class Rank(shared String label, shared Integer score, Boolean reflexive)
        satisfies Order<Rank> {
    shared actual Boolean equals(Object other) {
        print("equals " + label);
        return reflexive;
    }
    shared actual Comparison compare(Rank other) {
        print("compare " + label);
        return score <=> other.score;
    }
}

String? readLabel(String? label) { print("read label"); return label; }
Integer|String readToken(Integer|String token) { print("read token"); return token; }
Boolean positive(Integer score) { print("positive " + score.string); return score > 0; }

Rank parseRank(String? label, Integer|String token) {
    "need a positive, labeled integer"
    assert (exists name = readLabel(label), is Integer score = readToken(token), positive(score));
    return Rank(name, score, true);
}

void report(String? label, Integer|String token) {
    try {
        try {
            value rank = parseRank(label, token);
            value baseline = Rank("baseline", 3, true);
            print("minimum " + minimum(rank, baseline).label);
            print("maximum " + maximum(rank, baseline).label);
        } finally { print("cleanup"); }
    } catch (AssertionError failure) { print("invalid"); }
}

Rank mark(String message, Rank rank) { print(message); return rank; }
Rank failArgument(OverflowException failure) { print("argument failed"); throw failure; }

shared void run() {
    report("new", 2);
    report("tie", 3);
    report(null, 2);
    report("text", "invalid token");
    report("zero", 0);

    value odd = Rank("odd", 4, false);
    value right = Rank("right", 5, true);
    print("shortcut " + minimum(mark("left", odd), mark("right", right)).label);
    value failure = OverflowException("argument failed");
    try {
        minimum(failArgument(failure), mark("unexpected argument", right));
        print("unexpected tail");
    } catch (OverflowException caught) { print(caught === failure); }
}
