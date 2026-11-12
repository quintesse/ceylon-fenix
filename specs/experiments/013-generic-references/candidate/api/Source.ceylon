shared interface Named {
    shared formal String name;
}

shared interface Source<out T> {
    shared formal T item;
    shared default T read() => item;
}

shared interface Forward<out T> satisfies Source<T> {}
