shared class SpanReader() {
    shared Integer?[] rootSpan(Sequence<Integer?> source, Integer from, Integer end) {
        if (is ArraySequence<Anything> proven = source) {
            return source.span(from, end);
        }
        return source;
    }

    shared Integer?[] reverseSpan(Sequence<Integer?> source, Integer from, Integer end) {
        if (is ArraySequence<Anything> proven = source) {
            return source.reversed.span(from, end);
        }
        return source;
    }

    shared Sequence<Integer?> reversedView(Sequence<Integer?> source) {
        if (is ArraySequence<Anything> proven = source) {
            return source.reversed;
        }
        return source;
    }

    shared Sequence<Integer?> doubleReverse(Sequence<Integer?> source) {
        if (is ArraySequence<Anything> proven = source) {
            return source.reversed.reversed;
        }
        return source;
    }

    shared Integer?[] nestedSpan(Sequence<Integer?> source, Integer from, Integer end) {
        if (is ArraySequence<Anything> proven = source) {
            if (nonempty firstView = source.sublist(0, 3)) {
                if (nonempty view = firstView.sublist(1, 3)) {
                    return view.span(from, end);
                }
            }
            return [];
        }
        return source;
    }

    shared Integer?[] reversedSublist(Sequence<Integer?> source, Integer from, Integer end) {
        if (is ArraySequence<Anything> proven = source) {
            if (nonempty view = source.sublist(1, 3)) {
                return view.reversed.span(from, end);
            }
            return [];
        }
        return source;
    }

    shared Integer?[] restSpan(Sequence<Integer?> source, Integer from, Integer end) {
        if (is ArraySequence<Anything> proven = source) {
            if (nonempty view = source.rest) {
                return view.span(from, end);
            }
            return [];
        }
        return source;
    }
}
