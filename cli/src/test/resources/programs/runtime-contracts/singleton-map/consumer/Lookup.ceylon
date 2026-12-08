shared class Lookup() {
    shared Integer? at(Map<String,Integer?> table, Object key) => table[key];
    shared Integer? direct(Correspondence<Object,Integer?> table, Object key) => table.get(key);
    shared Boolean defined(Correspondence<Object,Integer?> table, Object key) => table.defines(key);
    shared Integer? fallback(Map<String,Integer?> table, Object key, Integer other)
            => table.getOrDefault<Integer>(key,other);
    shared Integer? retainedFallback(Map<String,Integer?> table, Object key, Integer? other)
            => table.getOrDefault<Integer?>(key,other);
    shared Integer? strictFallback(Map<String,Integer> table, Object key, Integer other)
            => table.getOrDefault<Integer>(key,other);
    shared Boolean includes(Map<String,Integer?> table, Object entry) => entry in table;
    shared Boolean every(Correspondence<Object,Integer?> table, Iterable<Object,Null> keys)
            => table.definesEvery(keys);
    shared Boolean any(Correspondence<Object,Integer?> table, Iterable<Object,Null> keys)
            => table.definesAny(keys);
    shared Iterable<Integer?,Null> lookups(Correspondence<Object,Integer?> table, Iterable<Object,Null> keys)
            => table.getAll<Null>(keys);
    shared Iterable<Integer?,Nothing> nonemptyLookups(Correspondence<Object,Integer?> table, Iterable<Object,Nothing> keys)
            => table.getAll<Nothing>(keys);
    shared Integer size(Map<String,Integer?> table) => table.size;
    shared Boolean empty(Collection<Integer?> values) => values.empty;
    shared Boolean has(Collection<Integer?> values, Object element) => values.contains(element);
    shared String firstString(Collection<String> values) {
        for (element in values) { return element; }
        return "empty";
    }
    shared Integer mixedDefault(Map<String,Integer?> table, Object key, Character fallback) {
        value chosen = table.getOrDefault<Character>(key,fallback);
        if (is Integer number = chosen) { return number; }
        if (is Character character = chosen) { return character.integer; }
        return -1;
    }
    shared Map<String,Integer?> copied(Map<String,Integer?> table) => table.clone();
    shared Collection<String->Integer?> copiedEntries(Collection<String->Integer?> table) => table.clone();
    shared String first(Map<String,Integer?> table) {
        for (entry in table) {
            return entry.key;
        }
        return "empty";
    }
    shared <String->Integer?>? firstEntry(Map<String,Integer?> table) {
        for (entry in table) {
            return entry;
        }
        return null;
    }
}
