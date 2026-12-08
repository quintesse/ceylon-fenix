shared class Values(Integer count, Boolean fail) satisfies Iterable<Float,Null> {
    shared actual Iterator<Float> iterator() => Cursor(count, fail);
}
class Cursor(Integer count, Boolean fail) satisfies Iterator<Float> {
    variable Integer offset = 0;
    shared actual Float|Finished next() {
        if (offset == count) { return finished; }
        if (offset == 0) { offset = 1; return -0.0; }
        if (offset == 1) {
            if (fail) { offset = 1 / (offset - 1); }
            offset = 2;
            return 2.75;
        }
        return finished;
    }
}
