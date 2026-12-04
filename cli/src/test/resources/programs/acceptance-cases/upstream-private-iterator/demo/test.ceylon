{Integer*} build(Integer seed) {
    object source satisfies {Integer*} {
        shared actual Iterator<Integer> iterator() => object satisfies Iterator<Integer> {
            variable Integer item = seed;
            shared actual Integer|Finished next() {
                if (item > seed + 1) { return finished; }
                value result = item;
                item = item + 1;
                return result;
            }
        };
    }
    return source;
}
shared void run() {
    value values = build(20);
    value first = values.iterator();
    value second = values.iterator();
    if (!is Finished a = first.next()) { print(a); }
    if (!is Finished b = first.next()) { print(b); }
    if (!is Finished c = second.next()) { print(c); }
    print(first.next() is Finished);
}
