shared class Projections(shared Integer(Integer) step, shared Integer(Integer) read) {
    shared Integer advance(Integer item) => step(item);
}

shared class Producer() {
    variable Integer allocations = 0;
    shared Integer count() => allocations;

    shared Integer(Integer) offset(Integer delta) => (Integer item) => item + delta;

    shared Projections counters(Integer initial) {
        allocations = allocations + 1;
        variable Integer state = initial;
        Integer(Integer) step = (Integer item) {
            state = state + item;
            return state;
        };
        Integer(Integer) read = (Integer item) => state + item;
        return Projections(step, read);
    }

    shared Integer applyStep(Integer initial, Integer item) => counters(initial).step(item);

    shared Integer applyRead(Integer initial, Integer item) {
        value saved = counters(initial).read;
        return saved(item);
    }
}
