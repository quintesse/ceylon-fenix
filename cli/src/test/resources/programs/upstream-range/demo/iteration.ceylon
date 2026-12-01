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
