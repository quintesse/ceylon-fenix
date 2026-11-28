shared class CardinalityCalls() {
    shared Integer slice(String text, Integer count, Boolean prefix) {
        if (prefix) {
            return text.take(count).size;
        }
        return text.skip(count).size;
    }

    shared Integer sumTailCodePoints(String text, Integer count) {
        value tail = text.skip(count);
        variable Integer sum = 0;
        for (character in tail) {
            sum = sum + character.integer;
        }
        return sum;
    }

    shared Boolean isEmpty(Iterable<Integer?,Null> source) => source.empty;
    shared Integer measure(Iterable<Integer?,Null> source) => source.size;
    shared Integer measureNonempty(Iterable<Integer,Nothing> source) => source.size;
    shared Boolean longer(Iterable<Integer?,Null> source, Integer length) => source.longerThan(length);
    shared Boolean shorter(Iterable<Integer?,Null> source, Integer length) => source.shorterThan(length);

    shared Iterable<Integer,Nothing> constants() => { 1, -2, 3 };
    shared Iterable<Character,Nothing> characters() => { 'a', 'b' };
    shared Iterable<Integer,Nothing> lazy(Integer n) => { mark(n), mark(n+1) };
    shared Iterable<Integer,Nothing> spread(Integer n, Iterable<Integer,Null> tail) => { mark(n), *tail };
    shared Iterable<Integer,Nothing> spreadNonempty(Integer n, Iterable<Integer,Nothing> tail) => { mark(n), *tail };
    shared Iterable<Integer,Null> tailOnly(Iterable<Integer,Null> tail) => { *tail };
    shared Iterable<Integer,Nothing> failing(Integer divisor) => { mark(21), 9/divisor };

    shared Iterable<Integer,Nothing> boundTail() {
        value original = { 2, 3 };
        value saved = original;
        value tail = saved;
        Iterable<Integer,Nothing> items = { 1, *tail };
        return items;
    }

    shared Integer measureMaybe(Iterable<Integer,Null> input) => input.size;
    shared Integer countLiteral() => measureMaybe({ 2, 3 });
    shared Integer widen(Boolean store) {
        if (store) {
            value saved = boundTail();
            Iterable<Integer,Null> maybe = saved;
            return measureMaybe(maybe);
        }
        return measureMaybe(boundTail());
    }
    shared Iterable<Integer,Nothing> choose(Boolean own, Iterable<Integer,Nothing> original) {
        if (own) { return { 97 }; }
        return original;
    }
    shared Iterable<Integer,Nothing> sharedLazy(Boolean prefixed, Integer n) {
        value original = { mark(n), mark(n+1) };
        value saved = original;
        if (prefixed) { return { 1, *saved }; }
        return choose(false, saved);
    }

    shared Iterable<String,Nothing> splitText(String text, Character separator, Boolean discard, Boolean group, Integer? limit)
        => text.split((Character ch) => markSeparator(ch, separator), discard, group, limit);
    shared Iterable<String,Nothing> namedSplit(String text, Character separator, Boolean bounded) {
        value delimiter = separator;
        value predicate = (Character ch) => ch==delimiter;
        value saved = predicate;
        return splitReceiver(text).split {
            limit = splitLimit(bounded);
            groupSeparators = splitFlag(93, true);
            splitting = saved;
            discardSeparators = splitFlag(94, true);
        };
    }
    shared Integer tokenCount(Iterable<String,Nothing> tokens) => tokens.size;

    String splitReceiver(String text) {
        print(91);
        return text;
    }

    Boolean splitFlag(Integer tag, Boolean flag) {
        print(tag);
        return flag;
    }

    Integer? splitLimit(Boolean bounded) {
        print(92);
        if (bounded) { return 1; }
        return null;
    }

    Integer mark(Integer item) {
        print(item);
        return item;
    }

    Boolean markSeparator(Character ch, Character separator) {
        print(ch.integer);
        return ch==separator;
    }
}
