String prefixReceiver(String text) {
    print("padding receiver");
    return text;
}

Integer prefixWidth(Integer size) {
    print("padding default");
    return size;
}

String padded(String text, Integer size = prefixWidth(3)) {
    print("padding body");
    return text.pad(size);
}

shared void combined() {
    run();
    value text = String("😀A");
    value colour = Singleton<Character>('😀');
    print(text.startsWith("😀"));
    print(text.startsWith("😀B"));
    print(text.startsWith(colour));
    print("A😀".startsWith(colour));
    print(text.startsWith([]));
    print("".startsWith(colour));
    print(text.contains("😀A"));
    print(text.contains('😀'));
    print(text.contains(1));
    print(text.equals("😀A"));
    print(text.equals("😀B"));
    print(text.equals(false));
    print("[" + padded(prefixReceiver("x")) + "]");
    print("[" + padded("x", 3) + "]");
    print("x".pad(3, '😀'));
}
