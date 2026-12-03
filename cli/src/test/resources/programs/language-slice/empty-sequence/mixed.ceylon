[] privateTail([Integer] item) {
    print("tail");
    return item.rest;
}

Integer[] widenedEmpty() => [];
Integer listSize(List<Nothing> items) => items.size;
List<Nothing> listRest(Empty items) => items.rest;

List<Nothing> observeList(Sequential<Nothing> values) {
    print("guard");
    return values;
}

shared void run() {
    [Integer] singleton = [11];
    print(singleton.rest.size);
    value tail = singleton.rest;
    print(tail.size);
    print(privateTail(singleton).size);

    Integer[] widened = [];
    print(widened.size);
    print(widenedEmpty().size);
    print(empty.empty);
    print(empty.size);

    Sequential<Nothing> sharedTail = privateTail(singleton);
    List<Nothing> view = sharedTail;
    print(view.size);
    print(sharedTail.empty);
    Integer[] privateView = sharedTail;
    print(privateView.size);

    if (is Empty exact = sharedTail) {
        List<Nothing> guardedRest = exact.rest;
        print(guardedRest.size);
        print(listSize(exact.rest.rest));
        print(listRest(exact).size);
    }
    if (is Empty exact = observeList(sharedTail)) {
        value size = () => exact.size;
        print(size());
        print(exact.empty);
    }
    if (!is Empty view) { print(-1); }
    else { print(view.size); }
    print(if (is Empty exact = observeList(sharedTail)) then exact.size else -1);
    if (!is Empty view) { return; }
    print(view.size);
}
