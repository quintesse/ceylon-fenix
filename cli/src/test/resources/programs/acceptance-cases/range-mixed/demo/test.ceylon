Integer privateFirst(Range<Integer> range) => range.first;
Range<Integer> keepPrivate(Range<Integer> range) => range;
Range<Integer> relayPrivate(Range<Integer> range) => keepPrivate(range);
Range<Integer> keepUpstream(Range<Integer> range) => range;
Range<Integer> route() => keepUpstream(9..5);
Integer unusedEndpoint(Range<Integer> range) => range.first;
Integer unusedPrivateRelay(Range<Integer> range) => privateFirst(keepPrivate(range));
Range<Integer> unusedUpstreamRelay(Range<Integer> range) => keepUpstream(range);
Range<Integer> selectRange(Range<Integer> range, Range<Integer> spare) => range;
Range<Integer> unusedFirstArgument(Range<Integer> range) => selectRange(range, 9..5);
Range<Integer> unusedSecondArgument(Range<Integer> range) => selectRange(9..5, range);
Integer unusedRecursive(Range<Integer> range, Integer depth) {
    if (depth == 0) { return range.first; }
    return unusedRecursive(range, depth - 1);
}
Range<Integer> unusedRecursiveResult(Range<Integer> range, Integer depth) {
    if (depth == 0) {
        print(range.first);
        return range;
    }
    return unusedRecursiveResult(range, depth - 1);
}
Integer unusedMutualLeft(Range<Integer> range, Integer depth) {
    if (depth == 0) { return range.last; }
    return unusedMutualRight(range, depth - 1);
}
Integer unusedMutualRight(Range<Integer> range, Integer depth) => unusedMutualLeft(range, depth);
Range<Integer> unusedAlternative(Range<Integer> range, Boolean useRange) {
    if (useRange) { return range; }
    return 9..5;
}
Integer[] preserveItems(Integer[] items) => items;
Integer[] unusedPrivateSlice(Range<Integer> range, Boolean useRange) {
    if (useRange) {
        print(range.first);
        value middle = range[1..2];
        return preserveItems(middle);
    }
    return preserveItems([]);
}
Range<Integer> nativeRecursive(Range<Integer> range, Integer depth) {
    if (depth == 0) { return range; }
    return nativeRecursive(range, depth - 1);
}
void mixed(Integer offset) {
    value measured = 4:3;
    if (is Range<Integer> range = measured) {
        print(privateFirst(relayPrivate(range)));
        print(keepPrivate(range).first);
        print(keepPrivate(range)[offset] else -1);
    }
    value outbound = nativeRecursive(route(), 1);
    for (floor in keepUpstream(outbound)[1..3]) {
        print(floor);
    }
}
shared void mixedRange() { mixed(1); }
