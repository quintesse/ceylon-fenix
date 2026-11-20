Integer number() { print("first"); return 7; }
String label() { print("second"); return "seven"; }
String? optional(Boolean present) { print("nullable"); return present then "present"; }
Integer? optionalNumber() { print("number"); return 8; }
[] canonical() => [];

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
}
