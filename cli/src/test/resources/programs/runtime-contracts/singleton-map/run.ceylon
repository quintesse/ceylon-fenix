Iterable<Integer,Null> project(Iterable<Integer?,Null> source, Integer(Integer?) operation) {
    return source.map<Integer>((Integer? item) => operation(item));
}

class Input(Integer? item) satisfies Iterable<Integer?,Null> {
    shared actual Iterator<Integer?> iterator() => Singleton<Integer?>(item).iterator();

    shared Integer?|Finished directNext() {
        value cursor = iterator();
        return cursor.next();
    }
}

shared void run() {
    variable Integer calls = 0;
    value offset = 1;
    value fixed = (Integer item) {
        calls = calls + 1;
        return item + offset;
    };
    value one = Singleton<Integer>(41).map<Integer>(fixed);
    print(calls);
    print(one.first);
    print(calls);

    value result = Singleton<Integer?>(null).map<Integer>((Integer? item) {
        calls = calls + 1;
        if (exists present = item) {
            return present;
        }
        return 41 + offset;
    });
    print(calls);
    print(result.first);
    print(result.size);
    if (!is Finished item = result.iterator().next()) {
        print(item);
    }
    print(calls);

    variable Integer sharedCalls = 0;
    Integer(Integer?) collecting = (Integer? item) {
        sharedCalls = sharedCalls + 1;
        if (exists present = item) {
            return present + 1;
        }
        return 99;
    };
    value eager = project(Singleton<Integer>(41), collecting);
    print(sharedCalls);
    value eagerCursor = eager.iterator();
    print(sharedCalls);
    if (!is Finished mapped = eagerCursor.next()) {
        print(mapped);
    }
    print(sharedCalls);
    if (is Finished done = eagerCursor.next()) {
        print(done === finished);
    }

    value input = Input(41);
    value directCursor = input.iterator();
    if (!is Finished directItem = directCursor.next()) {
        if (exists present = directItem) {
            print(present);
        }
    }
    if (!is Finished implicitItem = input.directNext()) {
        if (exists present = implicitItem) {
            print(present);
        }
    }
    value lazy = project(input, collecting);
    print(sharedCalls);
    value lazyCursor = lazy.iterator();
    print(sharedCalls);
    if (!is Finished mapped = lazyCursor.next()) {
        print(mapped);
    }
    print(sharedCalls);
    if (is Finished done = lazyCursor.next()) {
        print(done === finished);
    }

    print(emptyOrSingleton<Integer?>(null).size);
    print(emptyOrSingleton<Integer?>(41).size);
    value oneNull = Singleton<Integer?>(null);
    print(oneNull.size);
    value oneNullCursor = oneNull.iterator();
    if (!is Finished item = oneNullCursor.next()) {
        if (exists present = item) {
            print(present);
        } else {
            print("null element");
        }
    }
    if (is Finished done = oneNullCursor.next()) {
        print(done === finished);
    }
    print(infinity > 1.0);
    value privateStream = { 40 }.map<Integer>((Integer item) => item + 2);
    for (item in privateStream) {
        print(item);
    }
}
