import ceylon.language { Bag=Category }
shared class Matching(String target) satisfies Bag<String> {
    shared actual Boolean contains(String item) => item==target;
}
shared class Checking() {
    shared Boolean lookup(Bag<String> category, String label) => category.contains(label);
    shared Boolean some(Bag<String> category, Iterable<String,Null> labels) => category.containsAny(labels);
    shared Boolean all(Bag<String> category, Iterable<String,Null> labels) => category.containsEvery(labels);
}
