Integer walkPublicIndexes(Range<Integer>|[] source) {
    variable Integer total = 0;
    for (index in source) {
        total = 10 * total + index;
    }
    return total;
}

shared Integer indexRangeScore(Array<Integer> input, Sequence<Integer> tuple, String text) {
    value positions = input.indexes();
    if (is Range<Integer> actual = positions) {
        value fixed = tuple.keys;
        if (is Range<Integer> textual = text.indexes()) {
            value textKeys = text.keys;
            value savedKeys = textKeys;
            if (savedKeys.size != 2 || (savedKeys[1] else -1) != 1) {
                return -3;
            }
            value descending = 9..5;
            value bounds = descending.span(2, 0);
            value bracket = descending[0..2];
            variable Integer sliceScore = 0;
            for (index in bounds) {
                sliceScore = 10 * sliceScore + index;
            }
            for (index in bracket) {
                sliceScore = 10 * sliceScore + index;
            }
            if (sliceScore != 789987 || walkPublicIndexes(6..4) != 654 || !descending.shorterThan(0)) {
                return -4;
            }
            return 100 * actual.size + 10 * fixed.last + textual.last;
        }
    }
    if (is [] noPositions = positions) {
        return -1;
    }
    return -2;
}
