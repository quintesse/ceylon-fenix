import ceylon.language { Stream=Iterable, FloatCursor=Iterator, Float { total=sum, least=min } }

class StandaloneFloatValues(Integer count, Float firstItem, Boolean fail) satisfies Stream<Float,Null> {
    shared actual FloatCursor<Float> iterator() {
        print("source cursor");
        return StandaloneFloatCursor(count, firstItem, fail);
    }
}

class StandaloneNonemptyFloats(Float firstItem, Boolean fail) satisfies Stream<Float,Nothing> {
    shared actual FloatCursor<Float> iterator() {
        print("source nonempty cursor");
        return StandaloneFloatCursor(2, firstItem, fail);
    }
}

class StandaloneFloatCursor(Integer count, Float firstItem, Boolean fail) satisfies FloatCursor<Float> {
    variable Integer offset = 0;
    shared actual Float|Finished next() {
        if (offset == count) {
            print("source finished");
            return finished;
        }
        if (offset == 0) {
            offset++;
            print("source first");
            return firstItem;
        }
        offset++;
        print("source second");
        if (fail) { offset = 1 / (count - count); }
        return 2.75;
    }
}

class PriorConcreteFloatValues() satisfies Stream<Float,Null> {
    shared actual FloatCursor<Float> iterator() => priorConcreteFloatCursor();
}

class PriorConcreteFloatTraversal() satisfies Stream<Float,Null> {
    shared actual FloatCursor<Float> iterator() => PriorConcreteFloatCursor();
}

FloatCursor<Float> priorConcreteFloatCursor() => PriorConcreteFloatCursor();

class PriorConcreteFloatCursor() satisfies FloatCursor<Float> {
    variable Integer count = 0;
    shared actual Float|Finished next() {
        if (count == 0) { count++; return -0.0; }
        return finished;
    }
}

class CapturedLegacyFloatValues(FloatCursor<Float> captured) satisfies Stream<Float,Null> {
    shared actual FloatCursor<Float> iterator() => captured;
}

class UnrelatedLegacyFloatCursor() satisfies FloatCursor<Float> {
    variable Integer offset = 0;
    shared actual Float|Finished next() {
        if (offset == 0) { offset++; return -0.0; }
        return finished;
    }
}

Boolean inspectLegacyCursor(FloatCursor<Float> cursor) {
    if (!is Finished item = cursor.next()) { return item.strictlyNegative; }
    return false;
}

Boolean inspectNamedLegacyStream(Stream<Float,Null> items) => items.any((Float item) => item.strictlyNegative);

class PriorNonemptyFloatValues() satisfies Stream<Float,Nothing> {
    shared actual FloatCursor<Float> iterator() => PriorConcreteFloatCursor();
}

Stream<Float,Null> widenLegacyFloatStream(Stream<Float,Nothing> input) => input;

Boolean inspectLegacyNonemptyStream(Stream<Float,Nothing> items) => inspectLegacyCursor(items.iterator());
Boolean inspectLegacyNullableStream(Stream<Float,Null> items) => inspectLegacyCursor(items.iterator());

Stream<Float,Nothing> returnLegacyListing() {
    Stream<Float,Nothing> listing = {-0.0,2.75};
    return listing;
}

Float streamItem(String marker, Float item) {
    print(marker);
    return item;
}

Stream<Float,Null> widenFloatStream(Stream<Float,Nothing> input) => input;
Float sumFloatStream(Stream<Float,Null> input) => total(input);

Stream<Float,Null> publicArrayView(Array<Float> array) {
    List<Float> list = array;
    Stream<Float,Null> result = list;
    return result;
}

shared void withStandaloneFloatStreams() {
    withCheckedFloatCalls();
    if (exists item = PriorConcreteFloatValues().first) {
        print(item.strictlyNegative);
    }
    print(PriorConcreteFloatValues().any((Float item) => item.strictlyNegative));
    FloatCursor<Float> legacyCursor = PriorConcreteFloatTraversal().iterator();
    if (!is Finished item = legacyCursor.next()) {
        print(item.strictlyNegative);
    }
    if (is Finished end = legacyCursor.next()) {
        print(end === finished);
    }
    if (exists item = CapturedLegacyFloatValues(UnrelatedLegacyFloatCursor()).first) {
        print(item.strictlyNegative);
    }
    print(inspectLegacyCursor(UnrelatedLegacyFloatCursor()));
    print(inspectNamedLegacyStream(PriorConcreteFloatValues()));
    print(total(StandaloneFloatValues(2,-0.0,false)));
    print(Float.max(StandaloneFloatValues(0,-0.0,false)));
    Stream<Float,Nothing> source = StandaloneNonemptyFloats(-0.0,false);
    Stream<Float,Null> widened = widenFloatStream(source);
    // Historical Float.min's general-Iterable path uses Math.max. Its List
    // path implements minimum; keep the numeric oracle against that path.
    print(least(source.sequence()).strictlyNegative);
    print(sumFloatStream(widened));
    if (!is Finished item = StandaloneFloatValues(1,-0.0,false).iterator().next()) {
        print(item.strictlyNegative);
    }
    FloatCursor<Float> cursor = widened.iterator();
    if (!is Finished item = cursor.next()) {
        print(item.strictlyNegative);
    }
    if (!is Finished item = cursor.next()) {
        print(item);
    }
    if (is Finished end = cursor.next()) {
        print(end === finished);
    }
    try {
        print(least(StandaloneNonemptyFloats(-infinity,true)));
    }
    catch (e) {
        print("decisive tail escaped");
    }
    try {
        print(Float.max(StandaloneNonemptyFloats(0.0/0.0,true)));
    }
    catch (e) {
        print("NaN tail escaped");
    }
    Stream<Float,Nothing> listed = {streamItem("list first",-0.0), streamItem("list second",2.75)};
    print("listed constructed");
    for (item in listed) {
        print(item.strictlyNegative);
        break;
    }
    print(Float.product(listed));
    print(total(widenFloatStream(listed)));
    print(total({1.0,2.0}));
    print(sumFloatStream(publicArrayView(Array([-0.0,2.0]))));
    Stream<Float,Nothing> priorListed = {-0.0,2.75};
    print(inspectLegacyNonemptyStream(priorListed));
    Stream<Float,Null> priorNullableListed = {-0.0,2.75};
    print(inspectLegacyNullableStream(priorNullableListed));
    for (item in returnLegacyListing()) { print(item); }
    print(inspectLegacyNullableStream(widenLegacyFloatStream(PriorNonemptyFloatValues())));
}
