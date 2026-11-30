Map<String,Integer> tally({String*} ballots) => ballots.frequencies();

void report(Map<String,Integer> counts) {
    for (entry in counts) {
        print("``entry.key``=``entry.item``");
    }
}

shared void run() {
    report(tally(process.arguments));
}
