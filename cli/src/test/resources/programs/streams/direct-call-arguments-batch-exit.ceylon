Integer note(String label, Integer n) {
    print(label);
    return n;
}

Integer fail(String label) {
    print(label);
    throw OverflowException(label);
}

Integer bounds(Integer first, Integer middle = note("middle default", first + 1),
        Integer last = note("last default", middle + 1)) {
    print("bounds body");
    return first * 100 + middle * 10 + last;
}

Integer tally(Integer seed, Integer* values) {
    print("tally body");
    variable Integer total = seed;
    for (n in values) {
        print("first ``n``");
        total = total + n;
    }
    for (n in values) {
        print("again ``n``");
        total = total + n;
    }
    return total;
}

shared void run() {
    print(bounds(note("positional first", 1)));
    print(bounds { last = note("named last", 9); first = note("named first", 3); });
    print(tally(note("zero seed", 10)));
    print(tally(note("one seed", 10), note("one tail", 1)));
    print(tally(note("many seed", 10), note("many first", 2), note("many second", 3)));
    try {
        tally(note("before failure", 5), note("first kept", 1),
                fail("throwing tail"), note("unreachable later", 4));
    } catch (OverflowException e) {
        print("caught tail");
    }
}
