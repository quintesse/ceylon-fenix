Integer fail(OverflowException failure) {
    throw failure;
}
shared void run() {
    value saved = OverflowException("saved");
    try {
        print("before");
        print(fail(saved));
        print("after");
    } catch (OverflowException caught) {
        print(caught === saved);
    }
    print("done");
}
