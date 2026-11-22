String->Integer apply(String key, Integer item, String->Integer build(String name, Integer number))
        => build(key, item);

{<Integer->String?>*} indexed({String?*} source) => source.indexed;
String? item() { print("singleton input"); return null; }

shared void run() {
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
