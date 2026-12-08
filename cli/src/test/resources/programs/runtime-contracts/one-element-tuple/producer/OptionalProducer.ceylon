shared class OptionalProducer() {
    variable Integer evaluations = 0;

    shared Integer count() => evaluations;

    Integer? observe(Integer? element) {
        evaluations = evaluations + 1;
        return element;
    }

    shared []|[Integer] make(Integer? element) => emptyOrSingleton<Integer?>(observe(element));
}
