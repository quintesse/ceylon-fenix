shared class Consumer() {
    shared String classify(Iterator<Integer?> source) {
        if (!is Finished element = source.next()) {
            if (exists item = element) { return item.string; }
            return "null";
        }
        return "finished";
    }

    shared Boolean same(Iterator<Integer?> left, Iterator<Integer?> right) {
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
