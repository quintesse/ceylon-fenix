StringBuilder observedBuilder(StringBuilder input) {
    print("builder receiver");
    return input;
}

String observedText() {
    print("builder text");
    return "a";
}

Character observedCharacter() {
    print("builder character");
    return '😀';
}

shared void withStringBuilder() {
    withFloatParser();
    value builder = StringBuilder();
    value returned = observedBuilder(builder).append(observedText()).appendCharacter(observedCharacter());
    print(returned === builder);
    value snapshot = builder.string;
    builder.append("9");
    print(snapshot);
    print(builder.string);
    print(builder.contains('😀'));
    print(builder.contains("😀"));
    print(builder.containsAny("z😀"));
    print(builder.containsAny("10"));
    for (ch in returned) {
        print(ch.integer);
    }
}
