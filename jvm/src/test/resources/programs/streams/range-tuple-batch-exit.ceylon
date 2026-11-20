Integer[] keep(Integer[] items) => items;

shared void run() {
    value saved = keep((3..1).reversed[0..1]);
    value tuple = ["range", *saved];
    for (item in tuple) {
        if (is String item) { print(item); }
        else { print(item); }
    }
}
