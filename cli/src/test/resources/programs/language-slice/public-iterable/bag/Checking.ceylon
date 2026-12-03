import ceylon.language { Bag=Category }
shared class Matching(String target) satisfies Bag<String> {
    shared actual Boolean contains(String item) => item==target;
}
shared class Checking() {
    shared Boolean lookup(Bag<String> category, String label) => category.contains(label);
}
