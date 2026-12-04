Integer? project(Integer n) {
    print(n);
    if (n == -1) { return null; }
    return n;
}
Boolean zero(Integer n) => n == 0;
Boolean seven(Integer n) => n == 7;
Comparison descendingNullLast(Integer? x, Integer? y) {
    if (exists x) {
        if (exists y) { return y <=> x; }
        return smaller;
    }
    if (exists y) { return larger; }
    return equal;
}
void scenario0() {
    {Integer*} input = {-1,0,4,-1,7,0,-1};
    Integer?[] saved = input.collect<Integer?>(project);
    Integer?[] trimmed = saved.trim(zero);
    print("trimmed");
    print(trimmed.lastIndex else -1);
    print(trimmed.firstIndexWhere(seven) else -1);
    for (index in trimmed.indexesWhere(seven)) { print(index); }
    value sorted = trimmed.sort(descendingNullLast);
    for (item in sorted) { print(item else -1); }
    for (item in trimmed) { print(item else -1); }
}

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
Integer markHead() { print("head"); return 30; }
String? markRegion() { print("region"); return "present"; }
Integer[] markedTail(Integer[] items) { print("tail"); return items; }
[Integer,Integer] markedFixed() { print("fixed tail"); return [40,41]; }
[Integer+] markedReverse([Integer+] items) { print("reverse tail"); return items.reversed; }
Integer[] keep(Integer[] items) => items;
Integer[] emptyForSpread() => [];
Integer[] dropHead([String,Integer*] items) => keep(items.rest);
<Integer|String> mixed(Boolean number) {
    if (number) { return 42; }
    return "mixed";
}

void scenario1() {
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

    value closed = [0,*passed];
    [Integer, String?] closedRest = closed.rest;
    print(closedRest.first);
    if (exists last = closed.last) { print("expected a null last"); }
    else { print("closed null"); }
    value packed = [markHead(), *(let (marker = label()) markedTail(sequence))];
    print(packed.size);
    print(packed[1] else -1);
    print(packed.last);
    value leading = markedTail(sequence).withLeading(if (exists marker = markRegion()) then markHead() else 0);
    print(leading.first);
    print(leading.rest[1] else -1);
    value tupleLeading = passed.withLeading("tuple");
    print(tupleLeading.first);
    print(tupleLeading.rest.first);
    print([].withLeading(null).size);
    value emptySpread = [31,*emptyForSpread()];
    print(emptySpread.rest.size);
    [Integer,Integer+] guaranteed = [32, *{33,34}.sequence()];
    Integer earliest = guaranteed[1];
    print(earliest);
    Integer? later = guaranteed[3];
    print(later else -1);
    [Integer,Integer+] fromDefault = {35,36}.sequence().withLeading(37);
    print(fromDefault[1]);
    value reversed = sequence.reversed;
    value withReverse = [38,39,*reversed];
    print(withReverse.rest.rest[0]);
    print(withReverse.last);
    print(sequence.sort((Integer a, Integer b) => b <=> a).first);
    value rangeTail = dropHead(["range", *rangeSlice]);
    value repacked = ["again", *rangeTail.withLeading(99)];
    replay(repacked);
    replay(repacked);
    value union = [mixed(true), *["word"]];
    if (is Integer number = union.first) { print(number); }
    if (is String word = [mixed(false), *["word"]].first) { print(word); }
    value fixedRegion = [markHead(), *(let (tag = label()) markedFixed())];
    print(fixedRegion[2]);
    value reverseRegion = [markHead(), *(let (tag = label()) markedReverse(sequence))];
    print(reverseRegion[1]);
    value leadingRegion = (let (tag = label()) markedFixed()).withLeading(markHead());
    print(leadingRegion[2]);
}

{Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
{Integer+} after({Integer*} left, {Integer+} right) => left.chain(right);
void scenario2() {
    value joined = together({1,null}, {null,3});
    for (item in joined) { print(item else -1); }
    for (item in { for (item in joined) item }) { print(item else -1); }
    for (item in after([], {4,5})) { print(item); }
    {Integer*} ordinary = {6};
    print(ordinary.size);
    [].chain([]);
}

shared void run() {scenario0();scenario1();scenario2();}