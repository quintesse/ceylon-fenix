void printByte(Byte? item) { print(item); }
void printMixed(Byte|String item) { print(item); }
void printOptionals(Float? number, Boolean? flag, Character? letter, Integer? integer, String? text) {
    print(number);
    print(flag);
    print(letter);
    print(integer);
    print(text);
}
void printScalars() {
    print(255.byte);
    print(-0.0);
    print(true);
    print(42);
    print('é');
    print("text");
    print(null);
    printByte(255.byte);
    printByte(null);
    printMixed(255.byte);
    printMixed("mixed");
    printOptionals(1.5, false, 'x', 7, "optional");
    printOptionals(null, null, null, null, null);
}
shared void runAll() {
    runGeneral();
    printScalars();
    preserveSequenceOperations();
    runIndexed();
    runInclusiveSlices();
    runPages();
    runMatches();
    runCountOverrides();
    runFilters();
    runFilterOverrides();
    runMaps();
    runMapOverrides();
    runFolds();
    runSameTypeMapAndFold();
    runNonemptyMapAndFold();
    runGenericFirstChoices();
}
Empty acquireEmpty() {
    print(31);
    return [];
}
class Words() satisfies Iterator<Object> {
    variable Boolean done = false;
    shared actual Object next() {
        if (done) { return finished; }
        done = true;
        return "word";
    }
}
class WordStream() satisfies {Object*} {
    shared actual Iterator<Object> iterator() => Words();
}
void preserveSequenceOperations() {
    print(empty.size);
    print([].size);
    Integer[] values = [];
    print(values.size);
    print(empty[0] else 9);
    show(acquireEmpty());
    value saved = acquireEmpty();
    show(saved);
    {Object*} emptyIterable = saved;
    show(emptyIterable);
    value named = empty;
    show(named);
    Iterator<Object> words = Words();
    print(words.next());
    show(WordStream());
}
