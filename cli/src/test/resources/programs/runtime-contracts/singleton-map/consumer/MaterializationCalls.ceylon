shared class MaterializationCalls() {
    shared Iterable<Sequence<Integer?>,Null> chunks(Iterable<Integer?,Null> source, Integer width)
            => source.partition { length = width; };

    shared Integer chunkScore(Array<Integer?> source) {
        value chunks = source.partition(2);
        value stored = chunks;
        variable Integer score = stored.size;
        if (stored.empty) { score = score + 1000; }
        for (chunk in stored) {
            score = score + chunk.size + (chunk.first else -1);
        }
        return score;
    }

    shared Integer sortedProperties(Iterable<Integer?,Null> source) {
        value ordered = source.sort((Integer? left, Integer? right) => (left else -1) <=> (right else -1));
        value saved = ordered;
        value head = saved.first else -1;
        value second = saved[1] else -2;
        value nonemptyHead = if (nonempty present = saved) then (present.first else -3) else -100;
        if (saved.empty) { return -1000 + head + second + nonemptyHead; }
        return saved.size * 100 + head * 10 + second + nonemptyHead;
    }

    shared Integer sortedScore(Iterable<Integer?,Null> source) {
        value ordered = source.sort { comparing = (Integer? left, Integer? right) => (left else -1) <=> (right else -1); };
        variable Integer score = 0;
        for (item in ordered) {
            score = score * 10 + (item else 0);
        }
        return score;
    }

    shared Sequence<Integer> sortSequence(Sequence<Integer> source)
            => source.sort((Integer left, Integer right) => right <=> left);

    shared Sequence<Integer> sortNonempty(Iterable<Integer,Nothing> source)
            => source.sort((Integer left, Integer right) => left <=> right);

    shared Integer?[] sortOrEmpty(Boolean keep, Array<Integer?> source) {
        Integer?[] none = [];
        value held = none;
        if (keep) {
            return source.sort((Integer? left, Integer? right) => (left else -1) <=> (right else -1));
        }
        return held;
    }

    shared void sortHere(Array<Integer?> source) {
        source.sortInPlace((Integer? left, Integer? right) => (left else -1) <=> (right else -1));
    }
}
