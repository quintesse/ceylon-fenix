shared void run() {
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
