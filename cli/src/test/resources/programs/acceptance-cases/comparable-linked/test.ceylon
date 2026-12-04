import ceylon.language {
    Contract=Comparable, Result=Comparison, low=smaller, same=equal,
    first=smallest, last=largest
}
interface Comparable<in T> given T satisfies Comparable<T> {
    shared formal Result compare(T other);
    shared default Boolean smallerThan(T other) => compare(other) === low;
}
class Homonym() satisfies Comparable<Homonym> {
    shared actual Result compare(Homonym other) { print("local"); return low; }
}
class Rank(shared Integer n) satisfies Contract<Rank> {
    shared actual Result compare(Rank other) {
        print("compare " + n.string);
        return n <=> other.n;
    }
}
class Flip() satisfies Contract<Flip> {
    shared actual Result compare(Flip other) => same;
    shared actual Boolean smallerThan(Flip other) { print("override"); return true; }
}
Contract<Rank> witness() => Rank(4);
Contract<Rank> asContract(Rank rank) => rank;
Contract<Integer> numeric(Integer n) => n;
Result bounded<T>(T a, T b) given T satisfies Contract<T> => a <=> b;
Integer smallest(Integer input) => input + 100;
shared void run() {
    value x = Rank(1);
    value y = Rank(2);
    print(x.compare(y) === low);
    print(asContract(y).largerThan(x));
    print(x.smallerThan(y));
    print(y.notLargerThan(x));
    print(asContract(x).notSmallerThan(x));
    value call = asContract(y).smallerThan;
    print(call(x));
    print(bounded(x, y) === low);
    print(x < y);
    print(first(y, x) === x);
    print(last(x, y) === y);
    value selector = first<Rank>;
    print(selector(y, x) === x);
    value a = Flip();
    value b = Flip();
    print(a.smallerThan(b));
    print(first(a, b) === b);
    print(numeric(1).smallerThan(2));
    print(Homonym().smallerThan(Homonym()));
    print(smallest(7));
}
