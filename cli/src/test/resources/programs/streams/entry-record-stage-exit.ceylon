String->Integer hold(String->Integer entry) => entry;
{<String->Integer>+} keep({<String->Integer>+} entries) => entries;
Integer->String? indexed(Integer key, String? item) => key->item;

shared void run() {
    value direct = hold("seed"->7);
    let ([label, number] = direct.pair);
    print(label);
    print(number);

    value entries = keep({"a"->1, "b"->2});
    for (key->item in entries) {
        print(key);
        print(item);
    }

    for (key->item in {indexed(0, null), indexed(1, "right")}) {
        print(key);
        print(item else "missing");
    }
}
