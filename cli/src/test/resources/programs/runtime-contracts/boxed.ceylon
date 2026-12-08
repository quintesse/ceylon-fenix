Integer computed(Integer input) {
    print("integer evaluated");
    return input ^ 3 + 1;
}

{Integer?*} widen({Integer?+} input) => input;

shared void run() {
    print(className(0));
    print(className(computed(3)));
    print(4 + 5);
    print(3 + 0.5);
    print(3 == 3.0 && 3.0 == 3 && 3.hash == 3.0.hash);
    print(Byte(255).string);

    {Integer?+} elements = {null, 8};
    {Integer?*} values = widen(elements);
    for (value element in values) {
        if (exists element) {
            print(element + 1);
        } else {
            print("null data");
        }
    }
    value reduce = elements.reduce<String>;
    String|Integer|Null reduced = reduce((String|Integer|Null partial,Integer? item) =>
        if (is Null partial) then "linked null seed" else "bad");
    if (is String reduced) { print(reduced); }
    value cursor = elements.iterator();
    cursor.next();
    cursor.next();
    if (is Finished end=cursor.next()) {
        if (is Finished repeated=cursor.next()) {
            print(end===finished && end===repeated);
            print(className(end));
        }
    }
    print(className(null));
    value saved = Array(values);
    print(saved.size);
    value savedCursor = saved.iterator();
    savedCursor.next();
    savedCursor.next();
    if (is Finished end = savedCursor.next()) {
        print(end === finished);
    }
    Integer?[] snapshot = saved.sequence();
    print(snapshot.size);
    Iterator<Integer?> snapshotCursor = snapshot.iterator();
    snapshotCursor.next();
    snapshotCursor.next();
    if (is Finished end = snapshotCursor.next()) {
        print(end === finished);
    }
    Integer?[] inherited = values.sequence();
    print(inherited.size);
    if (exists first = inherited.first) { print(first); } else { print("linked sequence null"); }
    value suffix = inherited.spanFrom;
    print(suffix(1)[0] else -1);
    value prefix = inherited[...0];
    print(prefix.size);
    print(prefix.first else -1);
    value span = inherited.span;
    value descending = span(9223372036854775807, -9223372036854775808);
    for (n in descending) { print(n else -1); }
    value measure = inherited.measure;
    for (n in measure(-1,3)) { print(n else -1); }
    print(inherited[1:9223372036854775807].size);
    print(inherited.defines(0));
    print(inherited.getFromLast(1) else -1);
    print(inherited.getFromLast(0) else -1);
    print(0 <= 1 < 1);
    value project = saved.collect<String?>;
    value collected = project((Integer? n) {
        if (exists n) { print(n); return n.string; }
        print("linked collect input null");
        return null;
    });
    print("linked collect saved");
    for (item in collected) { print(item else "linked collect output null"); }
    value projectedSequence = inherited[0:2].collect<String?>;
    value projected = projectedSequence((Integer? n) {
        if (exists n) { print(n); return n.string; }
        return null;
    });
    print("linked sequence collect saved");
    for (item in projected) { print(item else "linked sequence collect null"); }
    value projectEmpty = empty.collect<String?>;
    print(projectEmpty((Integer? n)=>"bad").empty);
}
