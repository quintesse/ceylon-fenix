shared void run() {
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
