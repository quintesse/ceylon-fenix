class TextCursor() satisfies Iterator<String?> {
    variable Integer position = 0;
    shared actual String?|Finished next() {
        print("pull");
        ++position;
        if (position == 1) { return "left"; }
        if (position == 2) { return null; }
        if (position == 3) { return "right"; }
        return finished;
    }
}
class TextSource() satisfies {String?+} {
    shared actual Iterator<String?> iterator() {
        print("open");
        return TextCursor();
    }
}
class EmptyCursor() satisfies Iterator<String?> {
    shared actual String?|Finished next() {
        print("empty pull");
        return finished;
    }
}
class NoText() satisfies {String?*} {
    shared actual Iterator<String?> iterator() {
        print("empty open");
        return EmptyCursor();
    }
}

{<Integer->String?>+} index({String?+} source) => source.indexed;
{<Integer->String?>*} maybeIndex({String?*} source) => source.indexed;
[{Integer+},{String?+}] project({<Integer->String?>+} indexed) {
    print("project");
    return [indexed.map(Entry<Integer,String?>.key), indexed.map(Entry<Integer,String?>.item)];
}
[{Integer+},{String?+}] forward([{Integer+},{String?+}] pair) => pair;
[{Integer*},{String?+}] mixed({<Integer->String?>*} keys, {<Integer->String?>+} items)
    => [keys.map(Entry<Integer,String?>.key), items.map(Entry<Integer,String?>.item)];
[{Integer+},{String?+}] literal() => [
    {"literal", null}.indexed.map(Entry<Integer,String?>.key),
    {"literal", null}.indexed.map(Entry<Integer,String?>.item)
];
{<Integer->String?>+} unzipSource() {
    print("unzip argument");
    return index(TextSource());
}

shared void run() {
    value pair = forward(project(index(TextSource())));
    print("pair constructed");
    let ([indices, items] = pair);
    print("pair bound");
    value keys = indices.iterator();
    value values = items.iterator();
    print("both open");
    if (!is Finished key = keys.next()) { print(key); }
    if (!is Finished item = values.next()) { print(item else "missing"); }
    if (!is Finished key = keys.next()) { print(key); }
    if (!is Finished item = values.next()) { print(item else "missing"); }
    while (!is Finished key = keys.next()) { print(key); }
    while (!is Finished item = values.next()) { print(item else "missing"); }

    print("items replay");
    for (item in items) { print(item else "missing"); }

    value other = mixed(maybeIndex(NoText()), {"saved", null}.indexed);
    print("mixed constructed");
    let ([emptyKeys, remainingItems] = other);
    for (key in emptyKeys) { print(key); }
    else { print("empty done"); }
    for (item in remainingItems) { print(item else "missing"); }

    let ([literalKeys, literalItems] = literal());
    for (key in literalKeys) { print(key); }
    for (item in literalItems) { print(item else "missing"); }

    [{Integer+},{String?+}] original = unzipEntries(unzipSource());
    print("unzip built");
    let ([firstKeys, firstItems] = original);
    print("unzip keys first");
    for (key in firstKeys) { print(key); }
    print("unzip keys replay");
    for (key in firstKeys) { print(key); }
    print("unzip items first");
    for (item in firstItems) { print(item else "missing"); }

    [{Integer*},{String?*}] empty = unzipEntries(maybeIndex(NoText()));
    print("unzip empty built");
    let ([noKeys, noItems] = empty);
    for (key in noKeys) { print(key); }
    else { print("unzip no keys"); }
    for (item in noItems) { print(item else "missing"); }
    else { print("unzip no items"); }

    let ([chainedKeys, chainedItems] = unzipEntries({"chained", null}.indexed));
    for (key in chainedKeys) { print(key); }
    for (item in chainedItems) { print(item else "missing"); }
}
