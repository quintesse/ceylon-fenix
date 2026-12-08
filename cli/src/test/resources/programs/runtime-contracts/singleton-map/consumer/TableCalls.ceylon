import ceylon.language.meta.model { Type }

shared class TableCalls() {
    shared Iterable<Integer?,Null> distinct(Array<Integer?> source) => source.distinct;
    shared Iterable<Integer|Character,Nothing> distinctPair([Integer,Character] source) {
        value pair = source;
        return pair.distinct;
    }
    shared Map<Integer,Integer?> table(Array<Integer?> source)
            => source.tabulate<Integer?>((Integer? key) => if (exists key) then key else null);
    shared Map<String,Sequence<Character>> groups(String source)
            => source.group<String>((Character c) => if (c == 'a') then "a" else null);
    shared Integer characters(Map<String,Sequence<Character>> source)
            => if (exists found = source["a"]) then found.size else -1;
    shared Integer nullableScore(Array<Integer?> source) {
        value groups = source.group<Integer>((Integer? item) => 1);
        if (exists found = groups[1]) {
            variable Integer score = found.size + (found.first else -100) + (found[1] else 10);
            for (item in found) {
                score += item else 20;
            }
            return score;
        }
        return -1;
    }
    shared Integer storedScore(Array<Integer?> source) {
        value groups = source.group<Integer>((Integer? item) => 1);
        if (exists found = groups[1]) {
            value first = found.first;
            Integer? middle = found[1];
            value saved = middle;
            return (first else -100) + (saved else 10);
        }
        return -1;
    }
    shared Integer traverse(Sequence<Character> source) {
        variable Integer points = 0;
        for (character in source) {
            points = points + character.integer;
        }
        return points;
    }
    shared Map<Integer,String?> mapped(Map<Integer,Integer?> source)
            => source.mapItems<String?>((Integer key, Integer? item) => if (exists item) then "present" else null);
    shared Integer typeScore(Map<Type<Anything>,Integer> source, Type<Nothing> key) {
        if (exists item = source.get(key)) {
            return item;
        }
        return -1;
    }
}
