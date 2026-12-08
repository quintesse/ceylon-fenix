import ceylon.language.meta.model { Type }

shared Integer checkedIterableTables(String text, Array<Integer?> source, Integer key) {
    variable Integer score = 0;
    for (character in text.distinct) {
        score += character.integer;
    }
    value saved = "abba".distinct;
    score += saved.size;
    value table = source.tabulate<Integer?>((Integer? key) => if (exists key) then key else null);
    score += table[key] else -1;
    value groups = "aab".group<String>((Character c) => if (c == 'a') then "a" else null);
    if (exists result = groups["a"]) {
        score += result.first.integer + result.size;
    }
    value mapped = table.mapItems<String?>((Integer key, Integer? item) => if (exists item) then "present" else null);
    if (exists item = mapped.get(key), item == "present") {
        score++;
    }
    return score;
}

shared Integer checkedHeterogeneousDistinct(Integer first, Character second, Integer seed) {
    value pair = [first, second];
    variable Integer count = seed;
    for (item in pair.distinct) {
        if (is Integer item) { count += item; }
        if (is Character item) { count += item.integer; }
    }
    return count;
}
shared Integer checkedTypeTable(Map<Type<Anything>,Integer> source, Type<Nothing> key) {
    return source.get(key) else -1;
}
