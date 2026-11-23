String? pull(Integer key, String? item) {
    print("pull ``key``");
    return item;
}
shared void run() {
    variable Integer visits = 0;
    {String?*} items = {pull(0,null), pull(1,"present")};
    value records = items.indexed;
    value mapped = records.map<String?>((Entry<Integer,String?> record) {
        visits = visits + 1;
        print("key ``record.key``");
        return record.item;
    });
    print("mapped ``visits``");
    for (item in mapped) { print(item else "null"); }
    print("after ``visits``");
}
