Iterable<Integer,Null> project(Iterable<Integer?,Null> source, Integer(Integer?) operation) {
    return source.map<Integer>((Integer? item) => operation(item));
}

class SourceCursor(Integer? item) satisfies Iterator<Integer?> {
    variable Boolean pending = true;
    shared actual Integer?|Finished next() {
        if (pending) {
            pending = false;
            return item;
        }
        return finished;
    }
}

class Input() satisfies Iterable<Integer?,Null> {
    shared actual Iterator<Integer?> iterator() => SourceCursor(null);
}

shared void run() {
    variable Integer calls = 0;
    Integer(Integer?) collecting = (Integer? item) {
        calls = calls + 1;
        if (exists present = item) {
            return present;
        }
        print("null element");
        return 99;
    };
    value mapped = project(Input(), collecting);
    print(calls);
    value cursor = mapped.iterator();
    print(calls);
    if (!is Finished item = cursor.next()) {
        print(item);
    }
    print(calls);
    if (is Finished done = cursor.next()) {
        print(done === finished);
    }
    print(calls);

    value direct = SourceCursor(8);
    if (!is Finished item = direct.next()) {
        print(item else -1);
    }
}
