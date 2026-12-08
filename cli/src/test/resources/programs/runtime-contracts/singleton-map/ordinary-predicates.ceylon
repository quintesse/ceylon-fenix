Iterable<Character,Null> ordinaryTextPredicates(String input, Integer operation) {
    value predicate = (Character item) => item!='x';
    value saved = predicate;
    if (operation==0) { return input.filter(saved); }
    if (operation==1) { return input.skipWhile(saved); }
    return input.takeWhile(saved);
}
Character[] ordinaryTextSelect(String input)
    => input.select { selecting=(Character item) => item!='x'; };

Iterable<Integer,Null> ordinaryTuplePredicates([Integer] input, Integer operation) {
    if (operation==0) { return input.filter((Integer item) => item>0); }
    if (operation==1) { return input.skipWhile((Integer item) => item>0); }
    return input.takeWhile((Integer item) => item>0);
}
Integer[] ordinaryTupleSelect([Integer] input)
    => input.select { selecting=(Integer item) => item>0; };

Iterable<Integer?,Null> ordinaryArrayPredicates(Array<Integer?> input, Integer operation) {
    if (operation==0) { return input.filter((Integer? item) => if (exists present=item) then present>0 else true); }
    if (operation==1) { return input.skipWhile((Integer? item) => if (exists present=item) then present>0 else true); }
    return input.takeWhile((Integer? item) => if (exists present=item) then present>0 else true);
}
Integer?[] ordinaryArraySelect(Array<Integer?> input) {
    assert (ordinaryPrivatePredicate()==555555555);
    assert (ordinaryPrivateFinitePredicate()==55);
    assert (ordinaryPublicFinitePredicate()==8);
    return input.select { selecting=(Integer? item) => if (exists present=item) then present>0 else true; };
}

class PredicatePrivateCursor() satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        if (index==3) { return finished; }
        index++;
        return index;
    }
}
class PredicatePrivateSource() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() => PredicatePrivateCursor();
}
Iterable<Integer,Null> privatePredicateSource() => PredicatePrivateSource();
Iterable<Integer,Null> privatePredicateFormal(Iterable<Integer,Null> source)
    => source.filter((Integer n) => n>1);
Integer ordinaryPrivatePredicate() {
    variable Integer total = 0;
    Iterable<Integer,Null> saved = PredicatePrivateSource();
    for (item in saved.filter((Integer n) => n>1)) { total += item; }
    for (item in privatePredicateSource().filter((Integer n) => n>1)) { total += 10*item; }
    value first = PredicatePrivateSource().filter((Integer n) => n>0);
    for (item in first.filter((Integer n) => n>1)) { total += 100*item; }
    value view = { for (item in PredicatePrivateSource()) item };
    for (item in view.filter((Integer n) => n>1)) { total += 1000*item; }
    for (item in privatePredicateFormal(saved)) { total += 10000*item; }
    value mapped = PredicatePrivateSource().map((Integer n) => n);
    for (item in mapped.filter((Integer n) => n>1)) { total += 100000*item; }
    value coalesced = PredicatePrivateSource().coalesced;
    for (item in coalesced.filter((Integer n) => n>1)) { total += 1000000*item; }
    value replaced = PredicatePrivateSource().defaultNullElements(0);
    for (item in replaced.filter((Integer n) => n>1)) { total += 10000000*item; }
    variable Iterable<Integer,Null> updated = PredicatePrivateSource();
    updated = PredicatePrivateSource();
    updated = updated.filter((Integer n) => n>0);
    for (item in updated.filter((Integer n) => n>1)) { total += 100000000*item; }
    return total;
}

Integer ordinaryPrivateFinitePredicate() {
    Iterable<Integer,Null> source = {1,2,3};
    value filtered = source.filter((Integer item) => item>1);
    variable Integer total = filtered.fold(0, (Integer sum, Integer item) => sum+item);
    value copied = { for (item in source) item };
    for (item in copied.filter((Integer n) => n>1)) { total += 10*item; }
    return total;
}

Integer ordinaryPublicFinitePredicate() {
    Iterable<Integer,Null> source = {1,2,3};
    return source.size + source.filter((Integer n) => n>1).size
            + source.skipWhile((Integer n) => n<3).size + source.takeWhile((Integer n) => n<3).size;
}
