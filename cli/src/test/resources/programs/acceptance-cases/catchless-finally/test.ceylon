class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) { print(n); return n <=> other.n; }
}
String? markLabel(String? label) { print("label"); return label; }
Integer|String markToken(Integer|String token) { print("token"); return token; }
Rank parseRank(String? label, Integer|String token) {
    "need a positive, labeled integer"
    assert (exists title = markLabel(label), is Integer n = markToken(token), n > 0);
    print(title);
    return Rank(n);
}
void report(String? label, Integer|String raw) {
    try {
        try {
            value rank = parseRank(label, raw);
            value base = Rank(3);
            print(smallest(rank, base).n);
            print(largest(rank, base).n);
        } finally { print("cleanup"); }
    } catch (AssertionError failure) { print("invalid"); }
}
shared void run() { report("ok", 2); report(null, 2); report("bad", "oops"); }
