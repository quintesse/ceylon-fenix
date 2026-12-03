class TraceCursor(String side, Integer count, Integer scale) satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        print(side + " pull");
        if (index >= count) { return finished; }
        return ++index * scale;
    }
}

class ExactSource(String side, Integer scale) satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print(side + " open");
        return TraceCursor(side, 1, scale);
    }
}

class MaybeSource(String side, Integer count, Integer scale) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print(side + " open");
        return TraceCursor(side, count, scale);
    }
}

Integer total(Integer left, Integer right) {
    print("map");
    return left + right;
}

{Integer+} forward({Integer+} mapped) {
    print("forwarded");
    return mapped;
}

{Integer+} makeExact()
        => mapPairs(ExactSource("left", 1), ExactSource("right", 10), total);
{Integer*} makeLeftMaybe()
        => mapPairs(MaybeSource("left", 1, 1), ExactSource("right", 10), total);
{Integer*} makeRightMaybe()
        => mapPairs(ExactSource("left", 1), MaybeSource("right", 0, 10), total);
{Integer*} makeBothMaybe()
        => mapPairs(MaybeSource("left", 1, 1), MaybeSource("right", 1, 10), total);

shared void run() {
    value listed = mapPairs({1,2,3}, {10,20}, total);
    print("listed built");
    {Integer*} widened = forward(listed);
    for (item in widened) { print(item); }

    value exact = makeExact();
    print("exact built");
    for (item in exact) { print(item); }
    value left = makeLeftMaybe();
    print("left built");
    for (item in left) { print(item); }
    value right = makeRightMaybe();
    print("right built");
    for (item in right) { print(item); }
    value both = makeBothMaybe();
    print("both built");
    for (item in both) { print(item); }
}
