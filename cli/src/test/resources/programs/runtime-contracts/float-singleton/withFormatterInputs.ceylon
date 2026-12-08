String formattingText() {
    print("repeat receiver");
    return "a😀";
}

Integer formattingCount() {
    print("repeat count");
    return 2;
}

Character formattingEndpoint(String label, Character point) {
    print(label);
    return point;
}

shared void withFormatterInputs() {
    withStringBuilder();
    print(formattingText().repeat(formattingCount()).reversed);
    value builder = StringBuilder();
    print(builder.append("0.0").containsAny('1'..'9'));
    print(builder.append("9").containsAny('1'..'9'));
    for (point in formattingEndpoint("span start", '3')..formattingEndpoint("span end", '1')) {
        print(point.integer);
    }
    variable value count = 0;
    while (count++ < 2) {
        print(count);
    }
    variable value n = 0;
    print(3.divides(n++) && n != 1);
}
