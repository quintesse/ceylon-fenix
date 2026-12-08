shared class Finite(Boolean hasValues) satisfies Iterable<Integer?,Null> {
    variable Integer requests = 0;
    variable Integer reads = 0;
    variable Integer callbacks = 0;
    variable Integer nullInputs = 0;

    shared Integer mapped() => callbacks;
    shared Integer nulls() => nullInputs;

    shared Integer?[] collectOffset(Integer offset) {
        return collect<Integer?>(function (Integer? item) {
            callbacks = callbacks + 1;
            if (exists number = item) {
                return number + offset;
            }
            nullInputs = nullInputs + 1;
            return null;
        });
    }

    shared Integer?[] collectUsing(Integer? collecting(Integer? item)) {
        return this.collect<Integer?>(collecting);
    }

    shared Integer? applyCallback(Integer? collecting(Integer? item), Integer? item)
            => collecting(item);

    shared Integer acquisitions() => requests;
    shared Integer pulls() => reads;
    shared void countRead() { reads = reads + 1; }

    shared actual Iterator<Integer?> iterator() {
        requests = requests + 1;
        return FiniteCursor(hasValues, this);
    }
}

shared class OwnCollect() {
    shared Integer collect(Integer item) => item + 100;
    shared Integer sameName() => collect(2);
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
