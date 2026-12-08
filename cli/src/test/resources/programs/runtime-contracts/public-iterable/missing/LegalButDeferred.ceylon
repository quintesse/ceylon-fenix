import ceylon.language { Stream=Iterable, idle=emptyIterator }
shared class LegalButDeferred() satisfies Stream<String,Null> {
    shared actual Iterator<String> iterator() => idle;
}
