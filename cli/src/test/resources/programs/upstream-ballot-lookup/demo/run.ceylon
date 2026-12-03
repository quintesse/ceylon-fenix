Integer? votesFor(Map<String,Integer> counts, String choice) => counts[choice];

shared void run() {
    value counts = process.arguments.frequencies();
    print(votesFor(counts, "yes") else 0);
    print(votesFor(counts, "no") else 0);
}
