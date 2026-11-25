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
