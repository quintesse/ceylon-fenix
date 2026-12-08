Integer evaluated() {
    print("item");
    return 42;
}

Empty tail() {
    print("tail");
    return [];
}

[Integer] privateTailOf([String,Integer] items) => items.rest;

shared void run() {
    value tuple = Tuple<Integer,Integer,Empty>(evaluated(), tail());
    Sequence<Integer> publicSequence = tuple;
    print(publicSequence.size);
    print(publicSequence.first);
    print(publicSequence[1] else -1);
    print(tuple.rest.size);
    Iterator<Integer> cursor = publicSequence.iterator();
    if (!is Finished item = cursor.next()) {
        print(item);
    }
    print(cursor.next() is Finished);
    value privateTuple = ["private", 17];
    print(privateTuple.first);
    print(privateTuple.rest.first);
    value privateTail = privateTuple.rest;
    print(privateTail.first);
    print(privateTailOf(privateTuple).first);
    value items = [1, 2];
    Sequence<Integer> privateSequence = [1, 2];
    print(privateSequence.size);
    Sequence<Integer> privateRest = items.rest;
    print(privateRest.first);
    Iterator<Integer> privateCursor = items.iterator();
    if (!is Finished first = privateCursor.next()) {
        print(first);
    }
    value singleton = [17];
    print(singleton.last);
    print(singleton[0..0].size);
    for (item in singleton) {
        print(item);
    }
    for (item in [42]) {
        print(item);
    }
}
