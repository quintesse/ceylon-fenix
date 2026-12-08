shared class ViewCalls() {
    shared Iterable<Integer->Integer?,Null> indexedItems(Array<Integer?> input) => input.indexed;
    shared Iterable<[Integer?,Integer?],Null> pairs(Array<Integer?> input) => input.paired;
    shared Iterable<Integer|Character|Null,Null> interposed(Array<Integer?> input) => input.interpose('x');
    shared Iterable<Integer|Character|Null,Null> explicitInterposed(Array<Integer?> input, Integer stride)
        => input.interpose { step=stride; element='x'; };
    shared Iterable<Integer?,Null> stride(Array<Integer?> input, Integer step) => input.by(step);
    shared Iterable<Integer,Nothing> strideExact(Iterable<Integer,Nothing> input, Integer step) => input.by(step);
    shared Integer firstNonempty(Iterable<Integer,Nothing> input) => input.first;
    shared Integer lastNonempty(Iterable<Integer,Nothing> input) => input.last;
    shared Integer? optionalFirst(Iterable<Integer?,Null> input) => input.first;
    shared Integer? optionalLast(Iterable<Integer?,Null> input) => input.last;
    shared String asText(Array<Character> input, Integer amount) => String(input.skip(amount));
    shared String stridedText(Array<Character> input, Integer step) => String(input.by(step));
    shared String prefixText(Array<Character> input, Integer amount) => String(input.take(amount));
    shared Integer? indexedHead(Array<Integer?> input) {
        value indexed = input.indexed;
        value saved = indexed;
        for (entry in saved) { return entry.item; }
        return -2;
    }
    shared Integer? pairedHead(Array<Integer?> input) {
        value paired = input.paired;
        for (pair in paired) { return pair[0]; }
        return -2;
    }
    shared Integer? pairedEndpoint(Array<Integer?> input) {
        if (exists pair = input.paired.first) { return pair[1]; }
        return -2;
    }
    shared Integer interposedHead(Array<Integer?> input) {
        value interposed = input.interpose('x');
        for (item in interposed) {
            if (is Character character = item) { return character.integer; }
        }
        return -1;
    }
    shared Iterable<Integer?,Null> nullInterposed(Array<Integer?> input) => input.interpose(null);
    shared Iterable<Integer|Character,Null> nullableInterposed(Iterable<Integer,Null> source) => source.interpose('x');
    shared Iterable<Integer|Character,Nothing> requiredInterposed(Iterable<Integer,Nothing> source) => source.interpose('x');
}
