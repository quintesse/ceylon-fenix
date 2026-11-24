shared class Exhausted() satisfies Iterator<Integer?> {
    shared actual Integer?|Finished next() => finished;
}
