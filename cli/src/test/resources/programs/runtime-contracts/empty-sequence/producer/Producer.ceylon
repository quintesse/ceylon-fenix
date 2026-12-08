shared class Producer() {
    shared Sequential<Nothing> create() => empty;
    shared Empty literal() => [];
    shared List<Nothing> rest() => empty.rest;
    shared Iterator<Nothing> cursor() => emptyIterator;
}
