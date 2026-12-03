shared void run() {
    value entries = {"one"->1, "two"->2};
    {String+} keys = entries.map(Entry<String,Integer>.key);
    for (key in keys) {
        print(key);
    }
}
