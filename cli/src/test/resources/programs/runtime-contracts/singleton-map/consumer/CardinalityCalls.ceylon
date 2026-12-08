shared class CardinalityCalls() {
    shared Boolean arrayAny(Array<Integer?> source, Iterable<Integer,Null> keys) => source.definesAny(keys);
    shared Boolean arrayEvery(Array<Integer?> source, Iterable<Integer,Null> keys) => source.definesEvery(keys);
    shared Iterable<Integer?,Null> arrayAll(Array<Integer?> source, Iterable<Integer,Null> keys) => source.getAll(keys);
    shared Boolean stringAny(String source, Iterable<Integer,Null> keys) => source.definesAny(keys);
    shared Boolean stringEvery(String source, Iterable<Integer,Null> keys) => source.definesEvery(keys);
    shared Iterable<Character?,Nothing> stringAll(String source, Iterable<Integer,Nothing> keys) => source.getAll(keys);
    shared Integer stringCount(String source) => source.getAll { keys={0,2,4}; }.size;
    shared Boolean stringEmptyKeys(String source) {
        if (source.definesEvery({})) {
            if (source.definesAny([])) { return false; }
            return source.getAll { keys={}; }.empty;
        }
        return false;
    }
    shared Boolean buildNullableArray(Integer size) {
        value source = Array<Integer?>.ofSize(size, null);
        if (source.definesAny({0})) { return source.getAll({0,4}).size == 2; }
        return false;
    }
    shared Boolean observeArrayAlias(Array<Integer?> source) {
        value saved = source;
        value aliasOfSaved = saved;
        value keys = {1,0,2};
        return aliasOfSaved.definesAny(keys) && aliasOfSaved.getAll(keys).size == 3;
    }
    Array<Integer?> chooseArray(Array<Integer?> source, Boolean replace) {
        if (replace) {
            print(32);
            return Array<Integer?>.ofSize(2, null);
        }
        value saved = source;
        return saved;
    }
    shared Boolean arrayFromFactory(Array<Integer?> previous, Boolean replace)
            => chooseArray(previous, replace).definesEvery({0,1});
    shared Integer observedStringCodePoint(String source, Iterable<Integer,Nothing> keys) {
        value results = source.getAll(keys);
        variable Integer valueOrMissing = 0;
        for (item in results) {
            if (exists character = item) { valueOrMissing = valueOrMissing + character.integer; }
            else { valueOrMissing = valueOrMissing - 1; }
        }
        return valueOrMissing;
    }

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

    shared Boolean arrayOccursAt(Array<Integer?> source, Integer index, Integer? item)
        => source.occursAt(index, item);

    shared Boolean arrayIncludesAt(Array<Integer?> source, Integer index, Array<Integer?> sublist)
        => source.includesAt(index, sublist);

    shared Boolean stringOccursAt(String source, Integer index, Character item)
        => source.occursAt(index, item);

    shared Boolean stringIncludesAt(String source, Integer index, String sublist)
        => source.includesAt(index, sublist);

    shared Boolean characterIncludesAt(String source, Integer index, Array<Character> sublist) {
        value saved = sublist;
        return source.includesAt { sublist=saved; index=index; };
    }

    shared Boolean characterFactory(String source, Integer index, Character ch, Integer size)
        => source.includesAt(index, Array<Character>.ofSize(size, ch));

    shared Boolean arrayEmptyPattern(Integer index, Integer length)
        => Array<Integer>.ofSize(length, 137).includesAt(index, []);

    shared Boolean searchOrder(String source, Integer index)
        => splitReceiver(source).includesAt {
            sublist = Array<Character>.ofSize(mark(1), 'z');
            index = mark(index);
        };

    shared Boolean emptyPattern(String source, Integer index, Empty pattern)
        => source.includesAt(index, pattern);

    shared Boolean savedEmptyPattern(String source, Integer index, Boolean forward) {
        value pattern = [];
        value saved = pattern;
        if (forward) { return emptyPattern(source, index, saved); }
        return source.includesAt(index, saved);
    }

    shared Integer? arrayFirstRange(Array<Integer?> source, Array<Integer?> pattern, Integer from)
        => source.firstInclusion(pattern, from);

    shared Integer? arrayLastRange(Array<Integer?> source, Array<Integer?> pattern, Integer from)
        => source.lastInclusion(pattern, from);

    shared Integer? arrayLastDefault(Array<Integer?> source, Array<Integer?> pattern)
        => source.lastInclusion(pattern);

    shared Boolean arrayRangeIncludes(Array<Integer?> source, Array<Integer?> pattern)
        => source.includes(pattern);

    shared Integer? stringFirstRange(String source, String pattern, Integer from)
        => source.firstInclusion(pattern, from);

    shared Integer? stringLastDefault(String source, String pattern)
        => source.lastInclusion(pattern);

    shared Boolean stringRangeIncludes(String source, String pattern, Integer from)
        => source.includes(pattern, from);

    shared Integer? characterFirstRange(String source, Array<Character> pattern, Integer from)
        => source.firstInclusion(pattern, from);

    shared Integer? characterLastRange(String source, Array<Character> pattern, Integer from)
        => source.lastInclusion { from=from; sublist=pattern; };

    shared Integer? characterFirstDefault(String source, Array<Character> pattern)
        => source.firstInclusion(pattern);

    shared Integer characterIndexOr(String source, Array<Character> pattern, Integer from) {
        value index = source.firstInclusion { from=from; sublist=pattern; };
        value saved = index;
        return if (exists present = saved) then present else -1;
    }

    shared Boolean characterRangeIncludes(String source, Array<Character> pattern)
        => source.includes(pattern);

    shared Integer searchRangeOrder(String source, Integer from)
        => splitReceiver(source).firstInclusion {
            from=mark(from);
            sublist=Array<Character>.ofSize(mark(1), 'z');
        } else -1;
}
