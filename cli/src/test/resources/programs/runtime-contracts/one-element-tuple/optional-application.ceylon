Integer? evaluate(Integer? input) {
    print("evaluate");
    return input;
}

void runOptional() {
    Sequential<Integer> present = emptyOrSingleton<Integer?>(evaluate(42));
    Sequential<Integer> absent = emptyOrSingleton<Integer?>(evaluate(null));
    print(present.size);
    print(present[0] else -1);
    print(present.rest.size);
    print(absent.size);
    print(absent[0] else -1);
    value first = present.iterator();
    if (!is Finished item = first.next()) {
        print(item);
    }
    print(first.next() is Finished);
    print(absent.iterator().next() is Finished);
    print(absent is Empty);
    if (is Empty narrowed = absent) {
        Sequential<Integer> widened = narrowed;
        print(widened.size);
    }
    Sequential<Integer> private = [7, 8];
    print(private.size);
}

shared void runBoth() {
    run();
    runOptional();
}
