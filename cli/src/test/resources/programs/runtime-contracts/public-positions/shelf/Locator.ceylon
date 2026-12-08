import ceylon.language { Indexed=List, Nonempty=Sequence }
shared interface Source {
    shared formal Indexed<String?> acquire();
    shared formal Integer select();
}
shared class Locator() {
    shared String? ordered(Source request) => request.acquire().get { index=request.select(); };
    shared String? named(Indexed<String?> source, Integer offset) => source.get { index=offset; };
    shared String? bracket(Source request) => request.acquire()[request.select()];
    shared String? fromEnd(Indexed<String?> source, Integer offset) => source.getFromLast(offset);
    shared Boolean available(Indexed<String?> source, Integer offset) => source.defines(offset);
    shared String? latest(Indexed<String?> source) => source.last;
    shared Integer count(Indexed<String?> source) => source.size;
    shared Integer endIndex(Nonempty<String?> source) => source.lastIndex;
}
