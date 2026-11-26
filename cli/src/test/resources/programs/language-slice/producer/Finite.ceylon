shared class Finite(Boolean hasValues) satisfies Iterable<Integer?,Null> {
    variable Integer requests = 0;
    variable Integer reads = 0;

    shared Integer acquisitions() => requests;
    shared Integer pulls() => reads;
    shared void countRead() { reads = reads + 1; }

    shared actual Iterator<Integer?> iterator() {
        requests = requests + 1;
        return FiniteCursor(hasValues, this);
    }
}

class FiniteCursor(Boolean hasValues, Finite producer) satisfies Iterator<Integer?> {
    variable Integer index = 0;

    shared actual Integer?|Finished next() {
        producer.countRead();
        index = index + 1;
        if (hasValues) {
            if (index == 1) { return 1; }
            if (index == 2) { return null; }
            if (index == 3) { return 3; }
        }
        return finished;
    }
}
