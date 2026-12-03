shared void run() {
    value numbers = {1,2,3};
    value offsets = {10,20};
    print(anyPair(numbers, offsets, (Integer n, Integer offset) => n+offset==22));
    print(foldPairs(numbers, offsets, 0,
        (Integer total, Integer n, Integer offset) => total+n+offset));
    for (n in mapPairs(numbers, offsets, (Integer n, Integer offset) => n+offset)) {
        print(n);
    }
    for (pair in zipPairs({"a","b"}, numbers)) {
        let ([label,n] = pair);
        print(label);
        print(n);
    }
    for ([a,b] in numbers.paired) {
        print(b-a);
    }
}
