Iterable<Integer?,Nothing> accumulatedValues(Array<Integer?> source, Integer bonus, Integer starting) {
    value step = (Integer? partial, Integer? item)
        => if (exists item) then (partial else 0)+item+bonus else null;
    return source.scan<Integer?>(starting, step);
}

Integer? namedAccumulator(Integer? partial, Integer? item)
    => if (exists item) then (partial else 0)+item else null;

Integer forwardedFold(Array<Integer?> source, Integer initial, Integer step(Integer partial,Integer? item))
    => source.fold(initial, step);

Iterable<Integer?,Nothing> forwardedScan(Array<Integer?> source, Integer? step(Integer? partial,Integer? item))
    => source.scan<Integer?>(null, step);

class AccumulatorForwarder() {
    shared Integer fold(Array<Integer?> source, Integer step(Integer partial,Integer? item)) => source.fold(17, step);
}

Integer ordinaryAccumulators(String text, Array<Integer?> source) {
    variable Integer total = source.fold(4, (Integer partial, Integer? item) => partial+(item else 0));
    for (item in accumulatedValues(source,1,41)) { total += item else -5; }
    total += text.fold(3, (Integer partial, Character item) => partial+item.integer);
    variable Integer start = 2;
    for (item in text.scan { accumulating = (Integer partial, Character item) => partial+item.integer; initial = start++; }) {
        total += item;
    }
    if (start != 3) { return -1; }
    total += source.fold<Integer?>(3, namedAccumulator) else -5;
    if (exists textMax = text.max((Character left, Character right) => left<=>right)) { total += textMax.integer; }
    if (exists arrayMax = source.max((Integer? left, Integer? right) => (left else -1)<=>(right else -1))) {
        total += arrayMax;
    }
    total += [7].fold(2, (Integer partial, Integer item) => partial+item);
    for (item in [8].scan(1, (Integer partial, Integer item) => partial+item)) { total += item; }
    total += forwardedFold(source, 17, (Integer partial,Integer? item) => partial+(item else 2));
    total += AccumulatorForwarder().fold(source,(Integer partial,Integer? item) => partial+(item else 2));
    for (item in forwardedScan(source, (Integer? partial,Integer? item) => (partial else 3)+(item else 2))) {
        total += item else -1;
    }
    Iterable<Integer,Nothing> tied = {7,9};
    total += tied.max((Integer candidate,Integer current) => equal);
    Iterable<Integer,Null> privateValues = {1,2,3};
    total += privateValues.filter((Integer item) => item>1).fold(0, (Integer partial, Integer item) => partial+item);
    return total;
}
