shared class Producer(Integer delta) {
    variable Integer calls = 0;
    variable Integer nulls = 0;

    shared Integer count() => calls;
    shared Integer nullCount() => nulls;

    shared Singleton<Integer> one(Integer item) => Singleton<Integer>(item);
    shared Singleton<Integer?> optionalOne(Integer? item) => Singleton<Integer?>(item);

    shared Integer(Integer) fixed() => (Integer item) {
        calls = calls + 1;
        return item + delta;
    };

    shared Integer(Integer?) optional() => (Integer? item) {
        calls = calls + 1;
        if (exists present = item) {
            return present + delta;
        }
        nulls = nulls + 1;
        return 41 + delta;
    };
}

shared class LazyInput() satisfies Iterable<Integer?,Null> {
    variable Integer requests = 0;
    variable Integer projections = 0;
    variable Integer nulls = 0;

    shared Integer acquisitions() => requests;
    shared Integer calls() => projections;
    shared Integer nullCount() => nulls;

    shared actual Iterator<Integer?> iterator() {
        requests = requests + 1;
        return NullableCursor();
    }

    shared Iterable<Integer,Null> transformed(Integer(Integer?) collecting) => map<Integer>(collecting);

    shared Integer(Integer?) projection() => (Integer? item) {
        projections = projections + 1;
        if (exists present = item) {
            return present + 1;
        }
        nulls = nulls + 1;
        return 99;
    };
}

class NullableCursor() satisfies Iterator<Integer?> {
    variable Integer offset = 0;

    shared actual Integer?|Finished next() {
        if (offset == 0) {
            offset = 1;
            return 41;
        }
        if (offset == 1) {
            offset = 2;
            return null;
        }
        return finished;
    }
}
