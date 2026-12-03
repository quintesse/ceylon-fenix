void show({Object*} values) {
    for (item in values) {
        print(item);
    }
}
shared void run() {
    show(1..3);
    show('a'..'c');
}
