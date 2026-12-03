shared interface Named {
    shared formal String text;
}

shared interface Sink<in T> {
    shared formal void put(T item);
}

shared interface Forward<in T> satisfies Sink<T> {
    shared default void accept(T item) => put(item);
}

shared interface Parcel<out T> {
    shared formal T item;
    shared default T take() => item;
}
