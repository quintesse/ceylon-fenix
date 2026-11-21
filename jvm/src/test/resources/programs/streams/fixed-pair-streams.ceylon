String label(String word) {
    print("label " + word);
    return word;
}

Integer number(Integer valueToPrint) {
    print(valueToPrint * 100);
    return valueToPrint;
}

{[String,Integer]+} forward({[String,Integer]+} pairs) => pairs;

Iterator<[String,Integer]> open({[String,Integer]*} pairs) => pairs.iterator();

Iterable<Integer[2],Null> forwardInts(Iterable<Integer[2],Null> pairs) => pairs;

[Integer?,Integer] nullableHead(Integer? a, Integer b) => [a,b];
[Integer,Integer?] nullableTail(Integer a, Integer? b) => [a,b];

shared void run() {
    value retained = forward({[label("a"),number(1)],[label("b"),number(2)]});
    {[String,Integer]*} pairs = retained;
    print("constructed");
    for (pair in pairs) {
        let ([word,n] = pair);
        print(word);
        print(n);
        break;
    }
    print("replay");
    for (pair in pairs) {
        let ([word,n] = pair);
        print(word);
        print(n);
    }
    value cursor = open(pairs);
    print("opened");
    if (!is Finished item = cursor.next()) {
        let ([word,n] = item);
        print(word);
        print(n);
    }

    {Integer[2]*} ints = {[3,4]};
    for (pair in forwardInts(ints)) {
        let ([a,b] = pair);
        print(a+b);
    }
    for (pair in {nullableHead(null,8),nullableHead(9,10)}) {
        let ([a,b] = pair);
        print((a else -1)+b);
    }
    for (pair in {nullableTail(14,null),nullableTail(16,17)}) {
        let ([a,b] = pair);
        print(a+(b else -1));
    }
}
