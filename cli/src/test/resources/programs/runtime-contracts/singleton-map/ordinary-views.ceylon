String ordinaryViewResult(Array<Integer?> source, Array<Character> characters) {
    variable Integer total = 0;
    value indexed = source.indexed;
    value indexedAlias = indexed;
    for (entry in indexedAlias) {
        total += entry.key + (entry.item else 0);
    }
    value pairs = source.paired;
    for (pair in pairs) {
        total += (pair[0] else 0) + (pair[1] else 0);
    }
    value interposed = source.interpose('x');
    for (item in interposed) {
        if (is Integer item) { total += item; }
        else if (is Character item) { total += item.integer; }
    }
    value spaced = source.by(2);
    for (item in spaced) {
        total += item else 0;
    }
    total += (source.first else -1) + (source.last else -1);
    value withNull = source.interpose(null);
    if (withNull.size != 7) { return "unexpected nullable separator size"; }
    return "``total``|``String(characters.skip(1))``|``String(characters.by(2))``";
}
