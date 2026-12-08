shared class AccumulatorCalls() {
    shared Integer foldArray(Array<Integer?> input, Integer initial)
        => input.fold(initial, (Integer partial, Integer? item) => partial+(item else 0));
    Integer? namedAccumulator(Integer? partial, Integer? item)
        => if (exists item) then (partial else 0)+item else null;
    shared Integer? foldNamed(Array<Integer?> input) => input.fold<Integer?>(3, namedAccumulator);
    shared Iterable<Integer?,Nothing> scanArray(Array<Integer?> input, Integer bonus) {
        value step = (Integer? partial, Integer? item)
            => if (exists item) then (partial else 0)+item+bonus else null;
        return input.scan<Integer?>(41, step);
    }
    shared Integer? maxArray(Array<Integer?> input)
        => input.max((Integer? left, Integer? right) => (left else -1)<=>(right else -1));
    shared Integer foldString(String input) => input.fold(3, (Integer partial, Character item) => partial+item.integer);
    shared Iterable<Integer,Nothing> scanString(String input) => input.scan(2, (Integer partial, Character item) => partial+item.integer);
    shared Character? maxString(String input) => input.max((Character left, Character right) => left<=>right);
    shared Integer foldTuple([Integer] input) => input.fold(2, (Integer partial, Integer item) => partial+item);
    shared Iterable<Integer,Nothing> scanTuple([Integer] input) => input.scan(1, (Integer partial, Integer item) => partial+item);

    shared Integer? foldIndependent(Iterable<Integer?,Null> input, Integer? initial,
            Integer? accumulating(Integer? partial, Integer? item)) => input.fold(initial, accumulating);
    shared Iterable<Integer?,Nothing> scanIndependent(Iterable<Integer?,Null> input, Integer? initial,
            Integer? accumulating(Integer? partial, Integer? item)) => input.scan(initial, accumulating);
    shared Integer? maxOptional(Iterable<Integer?,Null> input, Comparison comparing(Integer? candidate, Integer? current))
        => input.max(comparing);
    shared Integer maxNonempty(Iterable<Integer,Nothing> input, Comparison comparing(Integer candidate, Integer current))
        => input.max(comparing);
    shared Integer? maxWidened(Iterable<Integer,Nothing> input) {
        Iterable<Integer,Null> widened = input;
        return widened.max((Integer candidate,Integer current) => candidate<=>current);
    }
    shared Integer? constantTie(Iterable<Integer?,Null> input)
        => input.max((Integer? candidate,Integer? current) => equal);
}
