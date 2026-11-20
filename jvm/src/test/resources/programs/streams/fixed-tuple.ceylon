Integer number() { print("first"); return 7; }
String label() { print("second"); return "seven"; }
String? optional(Boolean present) { print("nullable"); return present then "present"; }
Integer? optionalNumber() { print("number"); return 8; }
[] canonical() => [];

[Integer, String?] pairFrom([Integer, String?] items) => items;
[String?] suffix([Integer, String?] items) { return items.rest; }
[] endOf([String?] items) => items.rest;
Integer|String|Null readAt([Integer, String?] items, Integer i) => items[i];
void readWide(<Integer|String|Null>[] seq) {
    if (nonempty seq) {
        if (is Integer first = seq.first) { print(first); }
        if (is Integer first = seq[0]) { print(first); }
        if (is Integer first = seq.getFromFirst(0)) { print(first); }
        if (is Integer first = seq.get(0)) { print(first); }
        if (exists last = seq.last) { print("widened last should be null"); }
        print(seq.size);
    }
}
void replay({Integer|String|Null*} input) {
    for (item in input) {
        if (is Integer item) { print(item); }
        else if (is String item) { print(item); }
        else { print("tuple null"); }
    }
}
Integer[] oldSpan(Integer[] items) => items[1..0];
Integer[] oldExcept(Integer[] items) => items.exceptLast;

shared void run() {
    [Integer, String] pair = [number(), let (text=label()) text];
    value copy = pair;
    Integer head = pair.first;
    Integer indexedHead = copy[0];
    String second = pair[+1];
    print(head + indexedHead);
    print(second);
    print(pair.size);
    if (is String last = pair.last) { print(last); }
    [Integer?, String?] nullable = [optionalNumber(), optional(false)];
    print(nullable.first else -1);
    print(nullable[1] else "missing");
    if (exists last = nullable.last) { print("present"); }
    else { print("null last"); }
    Null high = [number(), label()][9223372036854775807];
    Null below = pair[-9223372036854775808];
    String? missing = pair[2];
    print(missing else "out of bounds");
    value singleton = [null];
    Null only = singleton.first;
    print(singleton.size);
    print([11].last);
    print(canonical().size);
    value sequence = {9, 10}.sequence();
    print(sequence[1] else -1);
    value passed = pairFrom([12, null]);
    print(passed.first);
    value rest = suffix(passed);
    print(rest.first else "tail null");
    print(endOf(rest).size);
    if (is Integer item = readAt(passed, 0)) { print(item); }
    if (exists item = readAt(passed, 1)) { print("expected null"); }
    if (exists item = readAt(passed, -9223372036854775808)) { print("wrapped minimum"); }
    if (exists item = readAt(passed, 4294967296)) { print("narrowed index"); }
    if (exists item = readAt(passed, 9223372036854775807)) { print("wrapped maximum"); }
    value present = pairFrom([13, "tuple string"]);
    if (is String item = readAt(present, 1)) { print(item); }
    readWide(passed);
    replay(passed);
    replay(passed);
    replay(present);
    value old = oldSpan(sequence);
    print(old[0] else -1);
    print(oldExcept(sequence).size);
    value range = 3..6;
    value rangeSlice = range[2..1];
    print(rangeSlice[0] else -1);
}
