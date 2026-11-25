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
}
