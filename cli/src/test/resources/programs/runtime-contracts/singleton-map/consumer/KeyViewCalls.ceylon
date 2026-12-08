shared class KeyViewCalls(String replacement) {
    shared Set<String> live(Map<String,Integer?> map) => map.keys;
    shared Category<Object> base(Correspondence<Object,Integer?> map) => map.keys;
    shared Category<Object> category(Set<String> keys) => keys;
    shared Correspondence<Object,Integer?> correspondence(Map<String,Integer?> values) => values;
    shared Boolean member(Category<Object> keys, String key) => key in keys;
    shared Boolean every(Category<Object> keys, Iterable<String,Null> input) => keys.containsEvery(input);
    shared Set<String> snapshot(Set<String> keys) => keys.clone();
    shared Collection<String> collectionSnapshot(Collection<String> keys) => keys.clone();
    shared Set<String> first(Iterable<String,Null> input) => set<String>(input);
    shared Set<String> chosen(Iterable<String,Null> input)
        => set<String>(input, (String earlier, String later) => if (later==replacement) then later else earlier);
    shared Boolean subset(Set<String> left, Set<String> right) => left.subset(right);
    shared Boolean superset(Set<String> left, Set<String> right) => left.superset(right);
    shared Boolean same(Set<String> left, Set<String> right) => left==right;
    shared Boolean differs(Set<String> left, Set<String> right) => left != right;
    shared Set<String> setIdentity(Set<String> input) => identity<Set<String>>(input);
    shared Integer setHash(Set<String> source) => source.hash;
    shared Integer size(Set<String> source) => source.size;
    shared Boolean empty(Set<String> source) => source.empty;
    shared String? nullable(String? input) => identity<String?>(input);
    shared String firstKey(Set<String> keys) {
        for (key in keys) { return key; }
        return "empty";
    }
}
