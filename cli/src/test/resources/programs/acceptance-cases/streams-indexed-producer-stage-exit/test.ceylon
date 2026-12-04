String->Integer apply(String key, Integer item, String->Integer build(String name, Integer number))
        => build(key, item);

{<Integer->String?>*} indexed({String?*} source) => source.indexed;
String? item() { print("singleton input"); return null; }

void scenario0() {
    value callback = apply("adapter", 7, Entry<String,Integer>);
    print(callback.key);
    print(callback.item);

    value zipped = zipEntries({"a", "b", "unused"}, {10, 20});
    for (key->number in zipped) { print(key); print(number); }
    else { print("zip end"); }
    for (key->number in zipped) { print(key); print(number); }
    else { print("zip replay end"); }

    for (index->entry in {"left", null}.indexed) {
        print(index);
        print(entry else "missing");
    }

    print([].indexed.empty);
    for (index->entry in indexed([])) { print(index); }
    else { print("empty end"); }

    value singleton = Singleton<String?>(item());
    print("singleton ready");
    for (index->entry in singleton.indexed) { print(index); print(entry else "missing"); }
    for (index->entry in indexed(singleton)) { print(index); print(entry else "missing"); }
}

void scenario1() {
    value direct = "seed"->7;
    let ([label, number] = direct.pair);
    print(label);
    print(number);

    for (key->item in zipEntries({"a","b"},{1,2,3})) {
        print(key);
        print(item);
    }

    value indexed = {"left", null, "right"}.indexed;
    let ([indices, items] = unzipEntries(indexed));
    for (i in indices) { print(i); }
    for (item in items) {
        if (exists item) { print(item); }
        else { print("missing"); }
    }
}

void scenario2() {
    value records = zipPairs({"first","chosen","last"},{1,2,3,4});
    let ([labels, readings] = unzipPairs(records));
    value match = findPair(labels, readings,
        (String label, Integer reading) => label == "chosen");
    if (exists match) {
        let ([label, reading] = match);
        print(label);
        print(reading);
    }
    value miss = findPair(labels, readings,
        (String label, Integer reading) => label == "absent");
    if (exists miss) { print("unexpected match"); }
    else { print("no pair"); }
    for (label in labels) { print(label); }
}

shared void run() {scenario0();scenario1();scenario2();}