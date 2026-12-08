shared class Producer() satisfies Iterator<Character?> {
    variable Integer position = 0;
    variable Integer pulls = 0;
    shared Integer count() => pulls;
    shared Character scalar() => '😀';

    shared actual Character?|Finished next() {
        pulls = pulls + 1;
        if (position == 0) {
            position = 1;
            return scalar();
        }
        if (position == 1) {
            position = 2;
            return null;
        }
        return finished;
    }
}
