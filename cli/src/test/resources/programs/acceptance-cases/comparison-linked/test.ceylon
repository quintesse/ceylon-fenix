import ceylon.language { low=smaller }

Comparison reverse(Comparison c) => c.reversed;
Comparison read(Comparison c) { print("read"); return c; }
void classify(Comparison c) {
    switch (read(c))
    case (low) { print("down"); }
    case (equal) { print("same"); }
    case (larger) { print("up"); }
}
String mark(String text) { print("arm " + text); return text; }
String direction(Comparison c) =>
    switch (read(c))
    case (low) mark("below")
    case (equal) mark("equal")
    case (larger) mark("above");
Integer markNumber(String label, Integer number) { print(label); return number; }
Integer failChosenArm() { print("chosen failure"); throw OverflowException("choice"); }
Integer sum(Integer first, Integer selected, Integer last) {
    print("callee");
    return first + selected + last;
}
void numericSwitches() {
    print(switch (markNumber("numeric selector", 1) <=> 2)
        case (low) mark("numeric below")
        case (equal) mark("unexpected equal")
        case (larger) mark("unexpected larger"));
    try {
        print(sum(markNumber("before failing switch", 0),
            switch (markNumber("failing selector", 2) <=> 1)
            case (low) markNumber("unexpected low", 0)
            case (equal) markNumber("unexpected equal", 1)
            case (larger) failChosenArm(),
            markNumber("unexpected later argument", 3)));
    } catch (OverflowException failure) {
        print("caught chosen arm");
    }
}
shared void run() { linkedOperations();
    print(reverse(smaller).string);
    print(reverse(larger).string);
    print(reverse(equal).string);
    print(identical(reverse(equal), equal));
    print(reverse(reverse(smaller)) === smaller);
    print(reverse(larger) === larger);
    classify(low);
    classify(equal);
    classify(larger);
    print(direction(low));
    print(direction(equal));
    print(direction(larger));
    numericSwitches();
}

class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) => n <=> other.n;
}
Comparison runtimeLow() => 1 <=> 2;
void linkedOperations() {
    print(runtimeLow() === low);
    print((3.5 <=> 2.5) === larger);
    print(decreasing(Rank(1), Rank(2)) === larger);
    print(increasing(Rank(1), Rank(2)) === low);
    print(Rank(1).smallerThan(Rank(2)));
    value project = byIncreasing<Rank,Rank>((Rank r) => r);
    print(project(Rank(1), Rank(2)) === low);
    Integer[] sorted = {3, 1, 2}.sequence().sort((Integer a, Integer b) => a <=> b);
    for (item in sorted) { print(item); }
}
