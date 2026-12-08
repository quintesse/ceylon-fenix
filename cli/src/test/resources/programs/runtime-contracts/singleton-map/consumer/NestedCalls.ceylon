shared class NestedCalls() {
    shared Iterable<Integer|Character|Null,Null> chainArray(Array<Integer?> input) => input.chain("ab");
    shared Iterable<[Integer?,Character],Null> productArray(Array<Integer?> input) => input.product("ab");
    shared Iterable<Integer,Null> flattenArray(Array<Integer?> input) {
        value collecting = (Integer? item) => { item else 11, 21 };
        return input.flatMap(collecting);
    }
    Iterable<Integer,Nothing> collectOne(Integer? item) => { item else 7 };
    shared Iterable<Integer,Null> flattenNamed(Array<Integer?> input) {
        value saved = collectOne;
        return input.flatMap { collecting = saved; };
    }
    shared Iterable<Integer,Null> flattenConditional(Array<Integer?> input)
        => input.flatMap((Integer? item) => if (exists item) then {item} else {5});
    shared Iterable<Integer,Null> flattenEmptyArm(Array<Integer?> input)
        => input.flatMap((Integer? item) {
            if (exists item) { return {item}; }
            return {};
        });
    Iterable<Integer,Null> collectMaybe(Integer? item) {
        value selected = if (exists item) then {item} else {};
        return selected;
    }
    Iterable<Integer,Null> forwardMaybe(Integer? item) => collectMaybe(item);
    shared Iterable<Integer,Null> flattenForwarded(Array<Integer?> input) => input.flatMap(forwardMaybe);
    shared Iterable<Integer,Null> flattenLocal(Array<Integer?> input) {
        Iterable<Integer,Null> collectPresent(Integer? item) {
            if (exists item) { return {item}; }
            return {};
        }
        value saved = collectPresent;
        return input.flatMap(saved);
    }
    shared Iterable<Integer?,Null> cycleArray(Array<Integer?> input) => input.cycled;
    shared Iterable<Character,Null> chainText(String input) => input.chain("c");
    shared Iterable<[Character,Integer],Null> productText(String input) => input.product({2});
    shared Iterable<Integer,Null> flattenText(String input) => input.flatMap((Character character) => { character.integer });
    shared Iterable<Character,Null> cycleText(String input) => input.cycled;
    shared Iterable<Integer,Nothing> chainTuple([Integer] input) => input.chain({8});
    shared Iterable<[Integer,Character],Null> productTuple([Integer] input) => input.product("ab");
    shared Iterable<Integer,Nothing> flattenTuple([Integer] input) => input.flatMap((Integer item) => { item+2 });
    shared Iterable<Integer,Nothing> cycleTuple([Integer] input) => input.cycled;
    shared Iterable<Integer,Null> exactExpand(Iterable<Iterable<Integer,Null>,Null> nested) => expand(nested);
    shared Boolean emptyExpand() => expand<Integer,Null,Null>([]).empty;
    shared Boolean emptyProduct(Array<Integer?> input) => input.product([]).empty;
    shared Iterable<Integer|Character,Nothing> chainExact(Iterable<Integer,Nothing> input, Iterable<Character,Null> other)
        => input.chain(other);
    shared Iterable<Integer?,Null> chainNullable(Iterable<Integer?,Null> input, Iterable<Integer?,Null> other)
        => input.chain(other);
    shared Iterable<[Integer,Character],Null> productExact(Iterable<Integer,Nothing> input, Iterable<Character,Null> other)
        => input.product(other);
    shared Iterable<Integer,Null> flatExact(Iterable<Integer,Nothing> input, Iterable<Integer,Null> collecting(Integer item))
        => input.flatMap(collecting);
    shared Iterable<Integer,Nothing> cycleExact(Iterable<Integer,Nothing> input) => input.cycled;
    shared Iterable<Integer,Null> cycleNullable(Iterable<Integer,Null> input) => input.cycled;
    shared Boolean includesValue(Iterable<Integer,Null> input) => input.contains(23);
}
