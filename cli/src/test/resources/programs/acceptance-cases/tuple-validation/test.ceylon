Integer[] relay(Integer[] input) => input;
shared void run() {
    value tail = relay((3..1).reversed[0..1]);
    value small = ["label",*tail];
    for (item in small) {
        if (is String item) { print(item); }
        else { print(item); }
    }
    value indexed = [0,*tail];
    print(indexed[1] else -1);
    Integer dynamicIndex = 2;
    print(indexed[dynamicIndex] else -1);
    value wide = -9223372036854775808..9223372036854775807;
    value nativeTail = relay(wide.reversed);
    print("before tuple");
    try {
        value tuple = ["unchecked",*nativeTail];
        print("constructed");
        for (item in tuple) {
            if (is String item) { print(item); }
            else { print(item); }
        }
    } catch (OverflowException failure) {
        print("checked before traversal");
    }
}
