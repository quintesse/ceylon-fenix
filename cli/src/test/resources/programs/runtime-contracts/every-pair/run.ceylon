shared void run() {
    print(everyPair("A😀", "A😀", (Character left, Character right) => left == right));
    print(everyPair([], "😀", (Character left, Character right) => false));
    print(everyPair([], [], (Character left, Character? right) => false));
}
