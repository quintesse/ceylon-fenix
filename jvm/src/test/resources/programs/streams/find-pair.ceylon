import ceylon.language { search = findPair }

class LeftCursor(Integer length) satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        print("left pull");
        if (index >= length) { return finished; }
        index++;
        return index;
    }
}

class RightCursor(Integer length) satisfies Iterator<Integer?> {
    variable Integer index = 0;
    shared actual Integer?|Finished next() {
        print("right pull");
        if (index >= length) { return finished; }
        index++;
        if (index == 2) { return null; }
        return index * 10;
    }
}

class LeftInput(Integer length) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print("left open");
        return LeftCursor(length);
    }
}

class RightInput(Integer length) satisfies {Integer?*} {
    shared actual Iterator<Integer?> iterator() {
        print("right open");
        return RightCursor(length);
    }
}

{Integer*} left(Integer length) {
    print("left argument");
    return LeftInput(length);
}

{Integer?*} right(Integer length) {
    print("right argument");
    return RightInput(length);
}

Boolean miss(Integer first, Integer? second) {
    print("miss predicate");
    return first < 0;
}

void show([Integer,Integer?]? row) {
    if (exists row) {
        let ([index, reading] = row);
        Integer checkedIndex = index;
        Integer? checkedReading = reading;
        print(checkedIndex);
        if (exists checkedReading) { print(checkedReading); }
        else { print("missing reading"); }
    } else { print("no pair"); }
}

shared void run() {
    print("nullable listed");
    show(findPair({1,2,3}, {10,null,30}, (Integer first, Integer? second) => first == 2));
    print("heterogeneous");
    value picked = search({"first","chosen","last"}, {1,2,3}, (String label, Integer reading) => label == "chosen");
    if (exists picked) {
        let ([label, index] = picked);
        String checkedLabel = label;
        Integer checkedIndex = index;
        print(checkedLabel);
        print(checkedIndex);
    }
    print("early match");
    show(search(left(3), right(3), (Integer first, Integer? second) {
        print("match predicate");
        return first == 2;
    }));
    print("left shorter");
    show(findPair(LeftInput(1), RightInput(2), miss));
    print("right shorter");
    show(findPair(LeftInput(2), RightInput(1), miss));
    print("left empty");
    show(findPair(LeftInput(0), RightInput(2), miss));
    print("right empty");
    show(findPair(LeftInput(2), RightInput(0), miss));
    print("listed miss");
    show(findPair({1,2}, {10,null}, miss));
    print("canonical empty");
    show(findPair<Integer,Integer?>(empty, {10,null}, miss));
}
