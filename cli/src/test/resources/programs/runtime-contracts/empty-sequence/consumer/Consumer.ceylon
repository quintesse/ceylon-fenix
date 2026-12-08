shared class Consumer() {
    shared Integer size(Sequential<Nothing> seq) => seq.size;
    shared String? atZero(Sequential<Nothing> seq) => seq[0];
    shared Sequential<Nothing> rest(Sequential<Nothing> seq) => seq.rest;
    shared Boolean emptyRest(Sequential<Nothing> seq) => seq.rest is Empty;
    shared Iterator<Nothing> cursor(Sequential<Nothing> seq) => seq.iterator();
    shared Boolean exhausted(Sequential<Nothing> seq) => repeated(cursor(seq));

    Boolean repeated(Iterator<Nothing> cursor)
            => cursor.next() === finished && cursor.next() === finished;
}
