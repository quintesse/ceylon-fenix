shared class SliceReader() {
    shared Integer?[] measure(Sequence<Integer?> source, Integer from, Integer length) {
        if (is ArraySequence<Anything> actualSource = source) {
            return source.measure(from, length);
        }
        return source;
    }

    shared Integer?[] spanFrom(Sequence<Integer?> source, Integer from) {
        if (is ArraySequence<Anything> actualSource = source) {
            return source.spanFrom(from);
        }
        return source;
    }

    shared Integer?[] spanTo(Sequence<Integer?> source, Integer end) {
        if (is ArraySequence<Anything> actualSource = source) {
            return source.spanTo(end);
        }
        return source;
    }
}
