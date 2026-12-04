Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
void show(Integer[] xs) { for (x in xs) { print(x); } }
void scenario0() {
    value left = {2,3}.sequence();
    value right = {4,5}.sequence();
    value t = [0,1,*left.append(right)];
    let ([before,after] = split(t,2));
    show(before);
    show(after);
    show(t[3..1]);
    show(t[2:2]);
    value tagged = ["tag",1,2];
    Integer n = tagged[1...].first;
    print(n);
}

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

Integer requiredTally(Integer seed, Integer+ values) {
    Integer first = values.first;
    print("required body first ``first``");
    variable Integer total = seed;
    for (n in values) {
        print("first ``n``");
        total += n;
    }
    for (n in values) {
        print("again ``n``");
        total += n;
    }
    return total;
}

Integer[] announce(String label, Integer[] saved) {
    print(label);
    return saved;
}

[Integer+] announceNonempty(String label, [Integer+] saved) {
    print(label);
    return saved;
}

Integer[] failSpread() {
    print("throwing spread");
    throw OverflowException("spread");
}

void scenario1() {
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

    Integer[] none = [];
    Integer[] saved = {4, 5}.sequence();
    [Integer+] sure = [2, 3];
    print(requiredTally(10, note("listed plus one", 1)));
    print(requiredTally(10, 2, 3));
    print(tally(20, *announce("star empty", none)));
    print(tally(note("star seed", 20), note("star prefix", 1), *announce("star spread", saved)));
    print(requiredTally(note("plus seed", 30), *announceNonempty("plus spread", sure)));
    print(requiredTally(30, note("plus prefix", 4), *sure));
    print(requiredTally(30, note("plus listed", 4), *announce("plus empty spread", none)));
    print(requiredTally(30, 1, *announce("plus populated spread", saved)));
    try {
        requiredTally(note("before spread failure", 5), note("listed before spread failure", 1), *failSpread());
    } catch (OverflowException e) {
        print("caught spread");
    }
}

shared void run() {scenario0();scenario1();}