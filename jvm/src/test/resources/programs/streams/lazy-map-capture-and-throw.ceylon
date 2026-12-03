Integer pull(Integer item) {
    print("pull ``item``");
    return item;
}
Integer project(Integer item) {
    if (item == 20) {
        throw OverflowException("second item");
    }
    return item + 1;
}
shared void run() {
    variable Integer visits = 0;
    {Integer*} source = { pull(10), pull(20), pull(30) };
    value mapped = source.map<Integer>((Integer item) {
        visits = visits + 1;
        return project(item);
    });
    print("mapped ``visits``");
    try {
        for (result in mapped) {
            print("yield ``result``");
        }
        print("completed");
    } catch (OverflowException failure) {
        print("caught ``visits``");
    }
    print("after ``visits``");
}
