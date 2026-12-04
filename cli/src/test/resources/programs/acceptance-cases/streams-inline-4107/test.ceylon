class Cursor() satisfies Iterator<String?> {
    variable Integer position = 0;
    shared actual String?|Finished next() {
        position++;
        if (position == 1) { return null; }
        if (position == 2) { return "right"; }
        return finished;
    }
}
class Source() satisfies {String?+} {
    shared actual Iterator<String?> iterator() { print("open"); return Cursor(); }
}
[Iterable<Text,Absent>,Iterable<Count,Absent>]
project<Item,Text,Count,Absent>(Iterable<Item,Absent> source, Text(Item) text, Count(Item) count)
        given Absent satisfies Null
        => [source.map(text), source.map(count)];
String? text(String? item) { print("text callback"); return item; }
Integer count(String? item) { print("count callback"); return if (exists item) then 1 else 0; }
shared void run() {
    let ([labels,counts] = project<String?,String?,Integer,Nothing>(Source(), text, count));
    print("built");
    for (label in labels) { print(label else "missing"); }
    for (number in counts) { print(number); }
}
