String? pull(Integer key, String? item) {
    print("pull ``key``");
    return item;
}
shared void run() {
    variable Integer visits = 0;
    {String?*} items = {pull(0,null), pull(1,"present"), pull(2,"fails"), pull(3,"late")};
    value records = items.indexed;
    value mapped = records.map<String?>((Entry<Integer,String?> record) {
        visits = visits + 1;
        print("key ``record.key``");
        if (record.key == 2) { throw OverflowException("third"); }
        return record.item;
    });
    print("mapped ``visits``");
    try {
        for (item in mapped) { print(item else "null"); }
        print("completed");
    } catch (OverflowException caught) {
        print("caught ``visits``");
    } finally {
        print("finally ``visits``");
    }
    print("after ``visits``");
}
