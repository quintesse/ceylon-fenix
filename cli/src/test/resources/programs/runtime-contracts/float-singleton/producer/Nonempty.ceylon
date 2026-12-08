shared class Nonempty(Boolean fail) satisfies Iterable<Float,Nothing> {
    shared actual Iterator<Float> iterator() => Cursor(2, fail);
}
