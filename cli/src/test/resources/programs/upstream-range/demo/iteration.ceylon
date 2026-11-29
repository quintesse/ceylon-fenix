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
