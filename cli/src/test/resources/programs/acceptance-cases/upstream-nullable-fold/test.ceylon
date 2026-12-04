class Cursor() satisfies Iterator<Integer?> {
    variable Integer position = 0;
    shared actual Integer?|Finished next() {
        print("pull");
        position++;
        if (position == 1) { return null; }
        if (position == 2) { return 8; }
        return finished;
    }
}
class NullableValues() satisfies {Integer?*} {
    shared actual Iterator<Integer?> iterator() { print("open"); return Cursor(); }
    shared actual Integer size => 71;
    shared actual Integer? first { print("first override"); return 91; }
    shared actual Integer? last { print("last override"); return 81; }
}
class Refined() extends NullableValues() {
    shared actual Result fold<Result>(Result initial, Result accumulating(Result partial, Integer? item)) {
        print("fold override");
        return initial;
    }
}
Integer accumulate(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine)
        => values.fold<Integer>(0, combine);
Integer relay(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine)
        => accumulate(values, combine);
Iterable<Integer?,Null> throughPublic(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine)
        => values;
class Keep(shared {Integer?*} items) {}
interface Reader {
    shared default Integer read(Iterable<Integer?,Null> incoming, Integer offset = 0)
            => incoming.size + offset;
}
class ActualReader() satisfies Reader {}
void inspect(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine) {
    values.each((Integer? item) { print(item else -1); });
    value projected = { for (item in values) if (exists item) "seen" };
    for (item in projected) { print(item); }
    for (item in Keep(values).items) { print(item else -1); }
    value size = (Iterable<Integer?,Null> incoming) => incoming.size;
    print(size(values));
    value keep = () => values;
    for (item in keep()) { print(item else -1); }
    print(ActualReader().read(values));
}
Integer readLast({Integer?*} values) => values.last else -2;
Iterator<Integer?> examine(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine) {
    print(relay(values, combine));
    print(values.size);
    print(values.first else -1);
    print(readLast(values));
    return values.iterator();
}
shared void run() {
    value cursor = examine(NullableValues(), (Integer sum, Integer? item) {
        print(item else -1);
        return sum + (item else 0);
    });
    print("returned");
    if (!is Finished first = cursor.next()) { print(first else -1); }
    if (!is Finished second = cursor.next()) { print(second else -1); }
    if (is Finished end = cursor.next()) { print(end === finished); }
    value retainedRelay = relay;
    print(retainedRelay(Refined(), (Integer sum, Integer? item) => sum + (item else 0)));
    value returned = throughPublic(Refined(), (Integer sum, Integer? item) => sum);
    print(returned.fold<Integer>(71, (Integer sum, Integer? item) => sum));
    inspect({null, 7}, (Integer sum, Integer? item) => sum);
}
