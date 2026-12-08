shared class Consumer() {
    shared String classify(Iterator<Character?> source) {
        if (!is Finished element = source.next()) {
            if (exists item = element) { return item.string; }
            return "null";
        }
        return "finished";
    }

    shared Boolean same(Iterator<Character?> left, Iterator<Character?> right) {
        if (!is Finished lhs = left.next()) {
            if (!is Finished rhs = right.next()) {
                if (exists a = lhs) {
                    if (exists b = rhs) { return a == b; }
                }
            }
        }
        return false;
    }
}
