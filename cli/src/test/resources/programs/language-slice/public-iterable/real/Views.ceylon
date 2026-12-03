import ceylon.language { Stream=Iterable, Pipe=Iterator, End=Finished, idle=emptyIterator, stop=finished }
shared class Tape(String? lastItem) satisfies Pipe<String?> {
    variable Boolean begun = false;
    variable Boolean supplied = false;
    shared actual String?|End next() {
        if (!begun) { begun=true; return null; }
        if (!supplied) { supplied=true; return lastItem; }
        return stop;
    }
}
shared class OptionalView(String? lastItem) satisfies Stream<String?,Null> {
    shared actual Pipe<String?> iterator() => Tape(lastItem);
    shared actual Boolean contains(Object item) => false;
}
shared class Always(String text) satisfies Pipe<String> {
    variable Boolean spent=false;
    shared actual String|End next() {
        if (!spent) { spent=true; return text; }
        return stop;
    }
}
shared class RequiredView(String text) satisfies Stream<String,Nothing> {
    shared actual Pipe<String> iterator() => Always(text);
    shared actual Boolean contains(Object item) => false;
}
shared class FalseNonempty() satisfies Stream<String,Nothing> {
    shared actual Pipe<String> iterator() => idle;
    shared actual Boolean contains(Object item) => false;
}


shared class OverrideView(String text) satisfies Stream<String?,Null> {
    shared actual String first => text;
    shared actual Pipe<String?> iterator() => idle;
    shared actual Boolean contains(Object item) => false;
}
