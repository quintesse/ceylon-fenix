shared class OptionalIntegerId() {
    shared Integer? keep(Integer? item) => identity<Integer?>(item);
    shared Integer after(Integer? item) => identity<Integer?>(item) else -1;
    shared Integer exact(Integer item) => identity<Integer>(item);
}
