Integer? evaluated(Integer? item) {
    print("evaluate");
    return item;
}

shared void run() {
    value nil = Singleton<Integer?>(evaluated(null));
    Sequence<Integer?> nullable = nil;
    value present = Singleton<Integer?>(42);
    Sequential<Integer?> view = present;
    print(nullable.size);
    print(view.size);
    value first = nullable.iterator();
    value second = view.iterator();
    if (!is Finished item = first.next()) { print(item else -1); }
    if (!is Finished item = second.next()) { print(item else -1); }
    print(first.next() is Finished);
    print(second.next() is Finished);
    print(first.next() is Finished);

    Sequential<Integer?> empty = emptyOrSingleton<Integer?>(null);
    print(empty.size);
    print(empty.iterator().next() is Finished);

    Singleton<Integer?> widened = Singleton<Integer>(19);
    print(widened.first else -1);
    {Integer?*} localItems = {23, null};
    Iterator<Integer?> localCursor = localItems.iterator();
    if (!is Finished item = localCursor.next()) { print(item else -1); }
    if (!is Finished item = localCursor.next()) { print(item else -1); }
    print(localCursor.next() is Finished);

    for (index->item in Singleton<Integer>(17).indexed) { print(index); print(item); }
    value local = [24, 25];
    print(local.rest.first);
}
