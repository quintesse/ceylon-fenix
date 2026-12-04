Map<Integer,Integer> frequencies({Integer*} numbers) => numbers.frequencies();

void report(Map<Integer,Integer> counts) {
    for (row in counts) {
        print(row.key * 10 + row.item);
    }
}

Integer? lookup(Map<Integer,Integer> counts, Object key) => counts.get(key);

shared void run() {
    report(frequencies(3..5));
    value counts = (3..5).frequencies();
    print((lookup(counts, 4) else -11) + 10);
    print(lookup(counts, 6) else -1);
    print(lookup(counts, "4") else -1);
    print(counts[4] else -1);
    print(counts[6] else -1);
}
