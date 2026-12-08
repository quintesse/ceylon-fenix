String receiver() {
    print("receiver");
    return "x";
}
Integer size() {
    print("size");
    return 3;
}
Character fill() {
    print("fill");
    return '😀';
}
Character throwingFill() {
    print("throwing fill");
    throw OverflowException("pad argument");
}

shared void run() {
    value text = String("A😀");
    value singleton = Singleton<Character>('😀');
    print(String(singleton));
    print(String([]).size);
    print(text.size);
    if (exists character = text[1]) {
        print(character.integer);
    }
    if (exists character = text.getFromFirst(2)) {
        print(character.integer);
    } else {
        print("missing");
    }
    try {
        text.getFromFirst(2147483648);
    } catch (OverflowException failure) {
        print("overflow");
    }
    value cursor = text.iterator();
    if (!is Finished character = cursor.next()) {
        print(character.integer);
    }
    if (!is Finished character = cursor.next()) {
        print(character.integer);
    }
    if (is Finished done = cursor.next()) {
        print("finished");
    }
    value left = singleton.iterator();
    value right = singleton.iterator();
    if (!is Finished character = left.next()) {
        print(character.integer);
    }
    if (!is Finished character = right.next()) {
        print(character.integer);
    }
    if (is Finished done = left.next()) {
        print(String(singleton.rest).size);
    }
    print(receiver().pad(size()));
    print(receiver().pad(size(), fill()));
    try {
        print(receiver().pad(size(), throwingFill()));
    } catch (OverflowException failure) {
        print("argument rejected");
    }
    print("scalar " + text);
}
