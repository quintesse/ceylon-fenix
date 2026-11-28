Integer recordCardinality(Integer n, Boolean emit) {
    if (emit) { print(n); }
    return n;
}

Iterable<Integer,Nothing> ordinaryListing(Integer tag, Boolean lazily) {
    if (lazily) {
        return { recordCardinality(tag, true), recordCardinality(tag+1, true) };
    }
    return { 71, 72 };
}

Iterable<String,Nothing> ordinaryTokens(String text, Character separator, Boolean discard, Boolean group)
    => text.split((Character ch) => ch==separator, discard, group, null);

Integer ordinaryCardinality(Iterable<Integer?,Null> input, Integer length, Integer emptyResult) {
    if (input.empty) { return emptyResult; }
    if (input.longerThan(length) && !input.shorterThan(length)) { return input.size; }
    return 0;
}

Iterable<Integer,Nothing> ordinaryBoundTail(Boolean prefix) {
    value original = { 2, 3 };
    value saved = original;
    value tail = saved;
    if (prefix) {
        Iterable<Integer,Nothing> items = { 1, *tail };
        return items;
    }
    return { *tail };
}

Integer ordinaryMaybe(Iterable<Integer,Null> input) => input.size;

Integer ordinaryWiden(Integer tag, Boolean store, Boolean useTail) {
    if (store) {
        Iterable<Integer,Null> maybe = ordinaryListing(tag, false);
        return ordinaryMaybe(maybe);
    }
    if (useTail) { return ordinaryMaybe(ordinaryBoundTail(true)); }
    return ordinaryMaybe({ 2, 3 });
}

Iterable<Integer,Nothing> ordinaryChoose(Boolean own, Iterable<Integer,Nothing> original) {
    if (own) { return { 97 }; }
    return original;
}

Iterable<Integer,Nothing> ordinarySharedLazy(Boolean prefixed, Integer n) {
    value original = { recordCardinality(n, true), recordCardinality(n+1, true) };
    value saved = original;
    if (prefixed) { return { 1, *saved }; }
    return ordinaryChoose(false, saved);
}

Integer ordinaryPrivateMapping(Integer increment, Character control) {
    if (control=='h') {
        value fromHelper = ordinaryPrivateSource().map((Integer item) => item+increment);
        for (item in fromHelper) { return item; }
    }
    Iterable<Integer,Nothing> items = { 40 };
    value mapped = items.map((Integer item) => item+increment);
    if (control=='p') {
        for (item in mapped) { return item; }
    }
    return 0;
}

Iterable<Integer,Nothing> ordinaryPrivateSource() => { 40 };

String ordinarySplitReceiver(String text, Integer tag) {
    print(tag);
    return text;
}

Boolean ordinarySplitFlag(Integer tag, Boolean flag) {
    print(tag);
    return flag;
}

Integer? ordinarySplitLimit(Boolean bounded) {
    print(92);
    if (bounded) { return 1; }
    return null;
}

Iterable<String,Nothing> ordinaryNamedTokens(String text, Character separator, Boolean bounded) {
    value delimiter = separator;
    value predicate = (Character ch) => ch==delimiter;
    value saved = predicate;
    return ordinarySplitReceiver(text, 91).split {
        limit = ordinarySplitLimit(bounded);
        groupSeparators = ordinarySplitFlag(93, true);
        splitting = saved;
        discardSeparators = ordinarySplitFlag(94, true);
    };
}

void ordinaryNativeTraversal(Character separator, Integer mode) {
    if (mode==0) {
        for (token in "a,b".split((Character ch) => ch==separator, true, true, null)) { print(token); }
        else { print("done"); }
        return;
    }
    if (mode==1) {
        value items = { 1, 2 };
        print(items.size);
        for (item in items) { print(item); }
        return;
    }
    if (mode==2) {
        value tail = { 2, 3 };
        for (item in { 1, *tail }) { print(item); }
        return;
    }
    value chars = { 'a', 'b' };
    print(chars.size);
    for (ch in chars) { print(ch.integer); break; }
    else { print("unreachable"); }
}

void ordinaryNullableTraversal(Iterable<Integer?,Null> items, Character control) {
    if (control!='n') { return; }
    print(items.size);
    for (item in items) { print(item else -1); }
}

Integer ordinaryCompanionSlice(String text, Integer count, Boolean prefix) {
    if (prefix) {
        return text.take(count).size;
    }
    return text.skip(count).size;
}

Boolean ordinaryArrayCorrespondence(Array<Integer?> source, Iterable<Integer,Null> keys, Boolean every) {
    if (every) { return source.definesEvery(keys); }
    return source.definesAny(keys);
}

Boolean ordinaryStringCorrespondence(String source, Iterable<Integer,Null> keys, Boolean every) {
    if (every) { return source.definesEvery { keys=keys; }; }
    return source.definesAny(keys);
}

Iterable<Integer?,Null> ordinaryArrayLookups(Array<Integer?> source, Iterable<Integer,Null> keys)
        => source.getAll(keys);

Iterable<Character?,Nothing> ordinaryStringLookups(String source, Iterable<Integer,Nothing> keys)
        => source.getAll(keys);

Boolean ordinaryNullableArrayEmpty(Integer size) {
    value source = Array<Integer?>.ofSize(size, null);
    return source.definesEvery({}) && !source.definesAny([])
            && source.getAll { keys={}; }.empty && source.definesAny({0});
}

Integer ordinaryNativeArrayHelper(Array<Integer?> source) {
    value saved = source;
    value aliasOfSaved = saved;
    value keys = {1,0,2};
    if (aliasOfSaved.definesAny(keys)) { return aliasOfSaved.getAll(keys).size; }
    return -1;
}

Array<Integer?> ordinaryNativeArrayFactory(Integer size) {
    print(31);
    return Array<Integer?>.ofSize(size, null);
}

Array<Integer?> ordinaryChooseArray(Array<Integer?> source, Boolean replace) {
    if (replace) { return ordinaryNativeArrayFactory(0); }
    value saved = source;
    return saved;
}

Integer ordinaryNativeArrayCaller(Integer size, String operation) {
    if (operation == "lookup") {
        return ordinaryNativeArrayHelper(ordinaryChooseArray(ordinaryNativeArrayFactory(size), false));
    }
    if (operation == "direct") {
        return ordinaryNativeArrayFactory(size).getAll({0,-1,0}).size;
    }
    return -1;
}

Integer ordinaryPrivateArrayTraversal(Integer number, Integer offset) {
    value stream = { number + offset };
    value items = Array(stream);
    for (item in items) { return item; }
    return -1;
}
