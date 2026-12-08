shared class Producer() satisfies Iterator<Integer?> {
    variable Integer pulls = 0;
    variable Integer position = 0;
    shared Integer count() => pulls;

    shared actual Integer?|Finished next() {
        pulls = pulls + 1;
        if (position == 0) {
            position = 1;
            return 42;
        }
        if (position == 1) {
            position = 2;
            return null;
        }
        return finished;
    }
}
