class KeysCursor() satisfies Iterator<String> {
    variable Integer offset = 0;
    shared actual String|Finished next() {
        print("keys pull");
        ++offset;
        if (offset == 1) { return "a"; }
        if (offset == 2) { return "b"; }
        return finished;
    }
}
class Keys() satisfies {String+} {
    shared actual Iterator<String> iterator() {
        print("keys open");
        return KeysCursor();
    }
}
Integer number(Integer n) { print(n); return n; }
String text(String label) { print("text " + label); return label; }

{String+} keys() {
    value zipped = zipEntries(Keys(), {number(11), number(22)});
    return zipped.map(Entry<String,Integer>.key);
}
{String*} maybeKeys({String*} source) {
    value zipped = zipEntries(source, {11});
    return zipped.map(Entry<String,Integer>.key);
}
{String*} emptyKeys() => maybeKeys([]);
{String?+} items({String?+} source) {
    value indexed = source.indexed;
    return indexed.map(Entry<Integer,String?>.item);
}

shared void run() {
    value view = keys();
    print("keys built");
    value first = view.iterator();
    value second = view.iterator();
    print("keys opened");
    if (!is Finished item = first.next()) { print(item); }
    if (!is Finished item = second.next()) { print(item); }
    if (!is Finished item = first.next()) { print(item); }
    if (!is Finished item = second.next()) { print(item); }
    if (is Finished item = first.next()) { print("keys finished"); }

    value nullable = items({text("left"), null, text("right")});
    print("items built");
    value left = nullable.iterator();
    value right = nullable.iterator();
    print("items opened");
    while (!is Finished item = left.next()) { print(item else "missing"); }
    while (!is Finished item = right.next()) { print(item else "missing"); }

    value listed = {"one"->1, "two"->2};
    {Integer+} numbers = listed.map(Entry<String,Integer>.item);
    for (item in numbers) { print(item); }

    value noKeys = emptyKeys();
    print("empty built");
    for (item in noKeys) { print(item); }
    else { print("empty end"); }

    print("direct indexed");
    for (item in {"direct", null, "tail"}.indexed.map(Entry<Integer,String?>.item)) {
        print(item else "missing");
    }
    print("saved indexed");
    value indexed = {"saved", null, "tail"}.indexed;
    value projected = indexed.map(Entry<Integer,String?>.item);
    for (item in projected) { print(item else "missing"); }
}
