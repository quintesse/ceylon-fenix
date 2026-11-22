import ceylon.language { zipLists = zipPairs }

{[String,Integer]+} make() => zipLists({"a","b"}, {1,2,3});
{[String,Integer]+} keep({[String,Integer]+} pairs) => pairs;

Iterator<[String,Integer]> open({[String,Integer]*} pairs) => pairs.iterator();
[String,Integer]|Finished pull(Iterator<[String,Integer]> cursor) => cursor.next();

String traced(String label) {
    print("source " + label);
    return label;
}

shared void run() {
    {[String,Integer]*} saved = keep(zipLists({traced("a"),traced("b")}, {1,2,3}));
    print("zipped");
    for (pair in saved) {
        let ([label,n] = pair);
        print(label);
        print(n);
    }
    print("replay");
    for (pair in saved) {
        let ([label,n] = pair);
        print(label);
        print(n);
    }
    for (pair in zipPairs({1,2}, {10,20,30})) {
        let ([a,b] = pair);
        print(a+b);
    }
    for (n in mapPairs({1,2}, {10,20,30}, (Integer a, Integer b) => a*b)) {
        print(n);
    }
    for (pair in zipPairs<String,Integer,Null,Nothing>(empty, {1,2})) {
        let ([label,n] = pair);
        print(label);
    }
    print("empty left");
    for (pair in zipPairs<String,Integer,Nothing,Null>({"a"}, empty)) {
        let ([label,n] = pair);
        print(label);
    }
    print("empty right");
}
