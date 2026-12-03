Map<Character,Integer> histogram({Character*} letters) => letters.frequencies();

void report(Map<Character,Integer> counts) {
    for (entry in counts) {
        print("``entry.key``=``entry.item``");
    }
}

shared void run() {
    for (label in process.arguments) {
        value counts = histogram(label);
        report(counts);
    }
}
