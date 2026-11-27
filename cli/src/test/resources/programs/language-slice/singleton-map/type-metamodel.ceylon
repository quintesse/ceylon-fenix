import ceylon.language.meta { literal=typeLiteral }

Integer ordinaryLookup(Map<String,Integer?> table, Object key) {
    Integer? found = table[key];
    return found else -1;
}

String ordinaryFirst(Collection<String> source) {
    for (participant in source) { return participant; }
    return "empty";
}

Integer ordinaryCharacterDefault(Map<String,Integer?> table, Object key, Character fallback) {
    value chosen = table.getOrDefault<Character>(key,fallback);
    if (is Integer chosen) { return chosen; }
    if (is Character chosen) { return chosen.integer; }
    return -1;
}

String ordinaryStringDefault(Map<String,Integer?> table, Object key, String fallback) {
    value chosen = table.getOrDefault<String>(key,fallback);
    if (is Integer chosen) { return chosen.string; }
    if (is String chosen) { return chosen; }
    return "present null";
}

String ordinaryCharacterOrString(Map<String,String?> table, Character fallback, Object key) {
    value chosen = table.getOrDefault<Character>(key,fallback);
    if (is Character chosen) { return chosen.string; }
    if (is String chosen) { return chosen; }
    return "present null";
}

shared void run() {
    value first = literal<Nothing>();
    value again = literal<Nothing>();
    print(first.string);
    print(first == again);
    print(first.typeOf(null));
    print(first.exactly(again));
    print(first.supertypeOf(again));
    print(first.subtypeOf(again));
    print(first.union<Nothing>(again) == again);
    print(first.intersection<Nothing>(again) == first);

    Entry<String,Integer?> number = Entry("n",17);
    Entry<Integer,Integer?> absent = 17->null;
    Integer? present = number.item;
    Integer? missing = absent.item;
    print(number.string);
    print(present else -1);
    if (exists item = present) { print(item); }
    print(absent.string);
    print(absent.key);
    print(missing else -1);
    if (exists item = missing) { print(item); } else { print("absent"); }
}
