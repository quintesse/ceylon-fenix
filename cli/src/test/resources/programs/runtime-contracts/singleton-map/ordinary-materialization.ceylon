Integer partitionSize(Iterable<Sequence<Character>,Null> result) {
    value saved = result;
    if (saved.empty) { return -1; }
    return saved.size;
}

Integer?[] orderedResult(Array<Integer?> source, Boolean ascending, Boolean enabled) {
    if (enabled) {
        return source.sort((Integer? left, Integer? right) => if (ascending)
            then (left else -1) <=> (right else -1) else (right else -1) <=> (left else -1));
    }
    Integer?[] none = [];
    value saved = none;
    return saved;
}

shared Integer sortedSize(Integer?[] values) {
    value saved = values;
    if (saved.empty) { return -100; }
    return saved.size;
}

Integer nonnullableStats(Integer[] values) => values.size + (values.first else -1);

shared Integer checkedMaterialization(String text, Array<Integer?> source, Integer leftSeed, Integer rightSeed) {
    variable Integer score = leftSeed + rightSeed;
    value chunks = text.partition { length = 2; };
    value stored = chunks;
    score += partitionSize(stored);
    if (stored.empty) { score += 1000; }
    for (chunk in stored) {
        score += chunk.size + chunk.first.integer;
    }
    value ordered = orderedResult(source, true, true);
    value absent = orderedResult(source, true, false);
    if (absent.empty) { score += 11; }
    value saved = ordered;
    score += sortedSize(saved) + (saved.first else 10) + (saved[1] else -1000);
    if (saved.empty) { score += 1000; }
    if (nonempty present = saved) { score += present.size + (present.first else 20); }
    Integer?[] noItems = [];
    if (sortedSize(noItems) == -100) { score += 13; }
    for (item in saved) {
        score += item else 0;
    }
    value pair = [1, 3];
    value descending = pair.sort((Integer left, Integer right) => right <=> left);
    score += nonnullableStats(descending);
    return score;
}
