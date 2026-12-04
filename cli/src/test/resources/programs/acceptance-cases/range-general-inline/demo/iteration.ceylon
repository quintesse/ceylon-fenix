class StepsIterator() satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        index++;
        if (index == 1) { return 7; }
        if (index == 2) { return 11; }
        return finished;
    }
}

class Steps() satisfies {Integer*} {
    variable Integer opens = 0;
    shared actual Iterator<Integer> iterator() {
        print(++opens);
        return StepsIterator();
    }
}

{Integer*} page({Integer*} numbers, Integer offset, Integer limit)
    => numbers.skip(offset).take(limit);

void displayPage({Integer*} numbers) {
    for (number in numbers) {
        print(number + 10);
    }
}

void runPages() {
    value steps = Steps();
    value saved = page(steps, 1, 1);
    print("ready");
    displayPage(saved);
    displayPage(saved);
    displayPage(page(steps, 1, 0));
    print("done");
}

class Above(Integer limit) {
    shared Boolean test(Integer n) {
        print(n);
        return n > limit;
    }
}

Integer matches({Integer*} numbers, Boolean(Integer) accept) => numbers.count(accept);

void runMatches() {
    value above = Above(3);
    value predicate = above.test;
    print(matches((2..6).skip(1).take(3), predicate));
    print(matches((2..6).take(0), predicate));
}

class CountingSteps(Boolean applyPredicate) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print(-1);
        return StepsIterator();
    }

    shared actual Integer count(Boolean selecting(Integer element)) {
        print(30);
        if (applyPredicate && !selecting(9)) {
            return 0;
        }
        return 42;
    }
}

void runCountOverrides() {
    value predicate = Above(3).test;
    print(CountingSteps(false).count(predicate));
    print(matches(CountingSteps(false), predicate));
    print(matches(CountingSteps(true), predicate));
}

{Integer*} selected({Integer*} items, Boolean(Integer) predicate)
    => items.filter(predicate);

void runFilters() {
    value saved = selected(2..6, Above(3).test);
    print("ready");
    displayPage(saved.take(0));
    displayPage(saved.take(1));
    displayPage(saved.take(1));
    print("done");
}

class FilteringSteps() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print(-1);
        return StepsIterator();
    }

    shared actual {Integer*} filter(Boolean selecting(Integer element)) {
        print("override");
        if (selecting(9)) { return 40..41; }
        return [];
    }
}

void runFilterOverrides() {
    value source = FilteringSteps();
    value predicate = Above(3).test;
    show(source.filter(predicate));
    show(selected(source, predicate));
}

{Character*} mapped({Integer*} numbers, Character(Integer) convert)
    => numbers.map<Character>(convert);

class Marker(Integer limit) {
    shared Character mark(Integer n) {
        print(n);
        if (n > limit) { return 'B'; }
        return 'A';
    }

    shared Character pick(Character partial, Integer n) {
        print(n);
        if (n == limit) { return '🙂'; }
        return partial;
    }
}

void displayMarks({Character*} marks) {
    for (mark in marks) {
        print(mark);
    }
}

void runMaps() {
    value convert = Marker(1).mark;
    value saved = mapped(1..3, convert);
    print("ready");
    displayMarks(saved.take(0));
    displayMarks(saved.take(1));
    print("again");
    displayMarks(saved);
    print("done");
}

class MappingSteps() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print(-1);
        return StepsIterator();
    }

    shared default actual {Result*} map<Result>(Result collecting(Integer element)) {
        print("override");
        collecting(90);
        return [];
    }
}

class CustomMappingSteps() extends MappingSteps() {
    shared actual {Result*} map<Result>(Result collecting(Integer element)) {
        print("child");
        collecting(91);
        return [];
    }
}

class InheritedMappingSteps() extends MappingSteps() {}

void runMapOverrides() {
    value source = MappingSteps();
    value convert = Marker(1).mark;
    displayMarks(source.map(convert));
    displayMarks(mapped(source, convert));
    displayMarks(CustomMappingSteps().map(convert));
    displayMarks(InheritedMappingSteps().map(convert));
    displayMarks(mapped(CustomMappingSteps(), convert));
}

Character folded({Integer*} numbers, Character seed, Character(Character,Integer) callback)
    => numbers.fold<Character>(seed, callback);

class FoldingSteps() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print(-1);
        return StepsIterator();
    }

    shared actual Result fold<Result>(Result initial, Result accumulating(Result partial, Integer element)) {
        print("override");
        return accumulating(initial, 9);
    }
}

class InheritedFoldingSteps() extends FoldingSteps() {}

{Integer*} foldSource() {
    print("receiver");
    return 2..2;
}

Character(Character,Integer) foldCallback() {
    print("accumulating");
    return Marker(2).pick;
}

Character foldSeed() {
    print("initial");
    return 'A';
}

void runFolds() {
    value pick = Marker(2).pick;
    print(folded(1..3, 'A', pick));
    print(folded((1..3).take(0), 'Z', pick));
    value source = InheritedFoldingSteps();
    value overridePick = Marker(9).pick;
    print(source.fold('A', overridePick));
    print(folded(source, 'Z', overridePick));
    print(foldSource().fold {
        accumulating = foldCallback();
        initial = foldSeed();
    });
}

Character markWhitespace(Character letter) {
    if (letter.whitespace) { return '_'; }
    return letter;
}

Character largerCodePoint(Character partial, Character letter) {
    if (letter.integer > partial.integer) { return letter; }
    return partial;
}

Character largestCodePoint({Character*} letters) => letters.fold('!', largerCodePoint);

Character largestMarkedCodePoint({Character*} letters) {
    value marked = letters.map(markWhitespace);
    return largestCodePoint(marked);
}

Integer appendDigit(Integer partial, Integer digit) => partial * 10 + digit;

Integer orderedDigits({Integer*} digits) => digits.fold(0, appendDigit);

void runSameTypeMapAndFold() {
    print(largestMarkedCodePoint(""));
    print(largestMarkedCodePoint("A B"));
    print(largestMarkedCodePoint("🙂é"));
    print(orderedDigits(1..3));
    print(orderedDigits(3..1));
}

Integer codePoint(Character letter) => letter.integer;

Integer sum(Integer total, Integer item) => total + item;

{Integer+} codePoints({Character+} letters) => letters.map(codePoint);

Integer totalCodePoints({Integer+} numbers) => numbers.fold(0, sum);

Integer rangeCodePoints({Character+} letters) {
    {Integer+} mapped = codePoints(letters);
    return totalCodePoints(mapped);
}

void runNonemptyMapAndFold() {
    print(rangeCodePoints('c'..'a'));
    print(rangeCodePoints('Z'..'Z'));
    print((1..3).fold(0, sum));
}

{Item+} chooseNonempty<Item>(Boolean left, {Item+} first, {Item+} second)
        => if (left) then first else second;

Item firstOf<Item>({Item+} items) => items.first;

Item firstOfChoice<Item>(Boolean left, {Item+} first, {Item+} second) {
    {Item+} selected = chooseNonempty(left, first, second);
    Item item = firstOf(selected);
    return item;
}

Item preserveItem<Item>({Item+} items, Item saved) => saved;

void runGenericFirstChoices() {
    print(firstOfChoice(true, 4_000_000_009..4_000_000_010, 1..2) + 1);
    print(firstOfChoice(false, 'a'..'b', '\{#01F642}'..'\{#01F643}').integer);
    print(preserveItem(1..2, 4_000_000_011) + 1);
    print(preserveItem('a'..'b', '\{#01F642}').integer);
}

shared void runGeneral() {
    run();
    print(100);
    show(empty);
    show([]);
    print(101);
    value steps = Steps();
    show(steps);
    {Object*} widened = steps;
    show(widened);
}
