shared class Cycle() {
    shared Iterable<String?,Null> through(Iterable<String?,Null> source, String?(String?) step)
            => source.map(step);
    shared String? first(Iterable<String?,Null> source, String?(String?) step) => through(source, step).first;
    shared Boolean matches(Iterable<String?,Null> source, Boolean(String?) test) => source.any(test);
    shared Boolean testOnce(Boolean(String?) test, String? input) => test(input);
    shared String?(String?) capture(String? valueToKeep) => (String? input) => valueToKeep;
    shared String(String) stamp(String prefix) => (String input) => prefix + input;
}
