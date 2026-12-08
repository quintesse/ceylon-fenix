Iterable<Integer,Nothing> nestedCollectOne(Integer? item) => { item else 7 };

Iterable<Integer,Null> nestedMaybe(Integer? item) {
    value selected = if (exists item) then {item} else {};
    return selected;
}

Iterable<Integer,Null> nestedForward(Integer? item) => nestedMaybe(item);

Boolean ordinaryNestedRepairs(Array<Integer?> array) {
    Iterable<Integer,Null> collectPresent(Integer? item) {
        if (exists item) { return {item}; }
        return {};
    }
    value named = nestedCollectOne;
    value local = collectPresent;
    variable Integer checks = 0;
    for (item in array.flatMap { collecting = named; }) { checks += item; }
    for (item in array.flatMap(local)) { checks += item; }
    for (item in array.flatMap((Integer? item) => if (exists item) then {item} else {5})) { checks += item; }
    for (item in array.flatMap((Integer? item) {
        if (exists item) { return {item}; }
        return {};
    })) { checks += item; }
    for (item in array.flatMap(nestedForward)) { checks += item; }
    Iterable<Integer,Null> left = {1,2};
    value right = Array<Integer>.ofSize(1,3);
    for (item in left.chain(right)) { checks += item; }
    for (item in right.chain({1,2})) { checks += item; }
    Iterable<Integer,Null> privateLeft = {1,2};
    Iterable<Integer,Null> privateRight = {3,4};
    for (item in privateLeft.chain(privateRight).chain({5})) { checks += item; }
    return checks == 249;
}

Integer ordinaryNestedResult(Array<Integer?> array, String text) {
    variable Integer result = 0;
    for (item in array.chain({1})) { result += item else 0; }
    for (pair in array.product("ab")) { result += (pair[0] else 0) + pair[1].integer; }
    value collecting = (Integer? item) => { item else 0 };
    value saved = collecting;
    for (item in array.flatMap(saved)) { result += item; }
    for (item in array.cycled) { result += item else 0; break; }
    for (item in text.chain("c")) { result += item.integer; }
    for (pair in text.product({2})) { result += pair[0].integer + pair[1]; }
    for (item in text.flatMap((Character item) => { item.integer })) { result += item; }
    for (item in text.cycled) { result += item.integer; break; }
    for (item in [7].chain({8})) { result += item; }
    for (pair in [7].product({3})) { result += pair[0] + pair[1]; }
    for (item in [7].flatMap((Integer item) => { item+2 })) { result += item; }
    for (item in [7].cycled) { result += item; break; }
    Iterable<Integer,Null> first = Array<Integer>.ofSize(1,3).by(1);
    Iterable<Integer,Null> second = Array<Integer>.ofSize(1,5).by(1);
    for (item in expand({ first, second })) { result += item; }
    if (!expand<Integer,Null,Null>([]).empty || array.chain([]).size != 3 || !array.product([]).empty
            || !ordinaryNestedRepairs(array)) {
        return -1;
    }
    return result;
}
