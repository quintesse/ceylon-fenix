import ceylon.language { Stream=Iterable, Pipe=Iterator, End=Finished }
shared class Navigation() {
    shared String? observed(Stream<String?,Null> source) => source.first;
    shared String required(Stream<String,Nothing> source) => source.first;
    shared String? terminal(Stream<String?,Null> source) => source.last;
    shared Boolean misses(Stream<String?,Null> source) => source.empty;
    shared Pipe<String?> acquire(Stream<String?,Null> source) => source.iterator();
    shared String? direct(Pipe<String?> cursor) {
        if (!is End result = cursor.next()) { return result; }
        return null;
    }
}
