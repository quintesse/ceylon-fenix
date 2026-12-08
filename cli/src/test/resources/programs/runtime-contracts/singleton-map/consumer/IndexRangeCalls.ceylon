shared class IndexRangeCalls() {
    shared Range<Integer>|[] indexes(Iterable<Integer,Null> input) => input.indexes();

    shared Range<Integer> sequence(Sequence<Integer> input) => input.indexes();

    shared Range<Integer> keys(Sequence<Integer> input) => input.keys;

    shared Integer[] sequentialKeys(Integer[] input) => input.keys;

    shared Range<Integer>|[] text(String input) => input.indexes();

    shared Integer[] textKeys(String input) => input.keys;

    shared [] emptyIndexes([] input) => input.indexes();

    shared [] emptyKeys([] input) => input.keys;

    shared Integer guarded(Range<Integer>|[] input) {
        value saved = input;
        if (is Range<Integer> selected = saved) {
            return selected[1] else -7;
        }
        return -8;
    }

    shared Integer walk(Range<Integer>|[] input) {
        variable Integer sum = 0;
        for (index in input) {
            sum = sum * 10 + index;
        }
        return sum;
    }

    shared Range<Character> characters(Character first, Character last) => span(first, last);

    shared Range<Integer>|[] counted(Integer first, Integer length) => measure(first, length);

    shared Boolean contains(Range<Integer> input, Integer key) => input.contains(key);

    shared Integer rangeHash(Range<Integer> input) => input.hash;

    shared String rendered(Range<Integer> input) => input.string;

    shared Boolean shorter(Range<Integer> input, Integer threshold) => input.shorterThan(threshold);

    shared Integer textKeyScore(String input) {
        value keys = input.keys;
        value saved = keys;
        return 10 * saved.size + (saved[1] else -1);
    }

    shared Integer savedSlices(Range<Integer> input) {
        value byMethod = input.span(2, 0);
        value bySubscript = input[0..2];
        return 10 * (byMethod[0] else -1) + (bySubscript[0] else -1);
    }
}
