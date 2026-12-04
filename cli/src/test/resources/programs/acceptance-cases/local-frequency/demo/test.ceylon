Map<String,Integer> tally({String*} ballots) => ballots.frequencies();

void report(Map<String,Integer> counts) {
    for (entry in counts) {
        print("``entry.key``=``entry.item``");
    }
}

shared void run() {
    report(tally([]));
    value counts = tally(["literal", "literal"]);
    report(counts);
    print(counts.get("literal") else 0);
    print(counts.get("absent") else 0);
    print({"a", "a"}.frequencies().get("a") else 0);
    report(process.arguments.frequencies());
}
