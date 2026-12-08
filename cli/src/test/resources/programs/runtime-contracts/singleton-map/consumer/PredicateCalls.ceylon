shared class PredicateCalls() {
    shared Iterable<Integer,Null> checkedPredicates(Iterable<Integer,Nothing> input, Boolean test(Integer item), Integer operation) {
        if (operation==0) { return input.filter(test); }
        if (operation==1) { return input.skipWhile(test); }
        return input.takeWhile(test);
    }
    shared Integer[] checkedSelect(Iterable<Integer,Nothing> input, Boolean test(Integer item))
        => input.select(test);

    shared Iterable<Character,Null> textPredicates(String input, Integer operation) {
        value predicate = (Character item) => item!='x';
        value saved = predicate;
        if (operation==0) { return input.filter(saved); }
        if (operation==1) { return input.skipWhile(saved); }
        return input.takeWhile(saved);
    }
    shared Character[] textSelect(String input)
        => input.select { selecting=(Character item) => item!='x'; };

    shared Iterable<Integer,Null> tuplePredicates([Integer] input, Integer operation) {
        if (operation==0) { return input.filter((Integer item) => item>0); }
        if (operation==1) { return input.skipWhile((Integer item) => item>0); }
        return input.takeWhile((Integer item) => item>0);
    }
    shared Integer[] tupleSelect([Integer] input)
        => input.select { selecting=(Integer item) => item>0; };

    shared Iterable<Integer?,Null> arrayPredicates(Array<Integer?> input, Integer operation) {
        if (operation==0) { return input.filter((Integer? item) => if (exists present=item) then present>0 else true); }
        if (operation==1) { return input.skipWhile((Integer? item) => if (exists present=item) then present>0 else true); }
        return input.takeWhile((Integer? item) => if (exists present=item) then present>0 else true);
    }
    shared Integer?[] arraySelect(Array<Integer?> input)
        => input.select { selecting=(Integer? item) => if (exists present=item) then present>0 else true; };
}
