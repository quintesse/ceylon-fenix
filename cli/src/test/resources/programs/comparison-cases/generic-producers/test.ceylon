Iterable<Output, Null> relay<Input, Output>({Input*} seed, Output(Input) transform) {
    return object satisfies Iterable<Output, Null> {
        shared actual Iterator<Output> iterator() {
            print("open");
            value upstream = seed.iterator();
            return object satisfies Iterator<Output> {
                shared actual Output|Finished next() {
                    if (!is Finished item = upstream.next()) { return transform(item); }
                    return finished;
                }
            };
        }
    };
}
{String+} exported(Integer stamp) => {"", "Ω", "😀"};
Integer[] stored() => {1}.sequence();
void observe({Integer?*} items, Integer(Integer,Integer?) combine) {
    items.each((Integer? item) { print(item else -1); });
}
shared void run() {
    value texts = exported(0);
    value transformed = relay(texts, (String word) { print("text"); return "[" + word + "]"; });
    print("built");
    for (word in transformed) { print(word); }
    for (word in transformed) { print(word); }
    value copied = relay({4, null}, (Integer? item) { print("number"); return item; });
    observe(copied, (Integer sum, Integer? item) => sum);
    print(stored().size);
}
