import api { Step }

shared class Counter(Integer initial, String tag) satisfies Step {
    variable Integer count = initial;
    print(tag + " init");
    shared actual Integer next(Integer delta) {
        print(tag + " next");
        count = count + delta;
        return count;
    }
    shared Integer current => count;
}
