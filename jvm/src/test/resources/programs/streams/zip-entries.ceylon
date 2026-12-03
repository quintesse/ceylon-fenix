import ceylon.language { zipRecords=zipEntries }

class KeyCursor(Integer limit) satisfies Iterator<String> {
    variable Integer position = 0;
    shared actual String|Finished next() {
        print("keys pull");
        if (position >= limit) { return finished; }
        ++position;
        return if (position == 1) then "a" else if (position == 2) then "b" else "c";
    }
}

class ItemCursor(Integer limit) satisfies Iterator<Integer> {
    variable Integer position = 0;
    shared actual Integer|Finished next() {
        print("items pull");
        if (position >= limit) { return finished; }
        return ++position;
    }
}

class Keys(Integer limit) satisfies {String+} {
    shared actual Iterator<String> iterator() {
        print("keys open");
        return KeyCursor(limit);
    }
}

class Items(Integer limit) satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print("items open");
        return ItemCursor(limit);
    }
}

{<String->Integer>+} make() => zipEntries({"a", "b"}, {1, 2, 3});
{<String->Integer>+} keep({<String->Integer>+} entries) => entries;
{<String->Integer>*} maybe({String*} keys, {Integer+} items) => zipRecords(keys, items);
Iterator<String->Integer> open({<String->Integer>*} entries) => entries.iterator();
<String->Integer>|Finished pull(Iterator<String->Integer> cursor) => cursor.next();

shared void run() {
    {<String->Integer>*} saved = keep(zipRecords(Keys(2), Items(3)));
    print("built");
    for (key->item in saved) {
        print(key);
        print(item);
    } else { print("left end"); }

    print("replay");
    for (key->item in saved) {
        print(key);
        print(item);
    } else { print("left end"); }

    print("right short");
    for (key->item in zipEntries(Keys(3), Items(2))) {
        print(key);
        print(item);
    } else { print("right end"); }

    print("left empty");
    for (key->item in maybe(empty, Items(1))) { print(key); }
    else { print("empty left end"); }
    print("right empty");
    for (key->item in zipEntries<String,Integer,Nothing,Null>(Keys(1), empty)) { print(item); }
    else { print("empty right end"); }
    print("both empty");
    for (key->item in zipEntries<String,Integer,Null,Null>(empty, empty)) { print(key); }
    else { print("both end"); }

    for ([key, item] in zipPairs({"d"}, {4})) {
        print(key);
        print(item);
    }
}
