Character parserOperand(String label, Character ch) {
    print(label);
    return ch;
}

String parserText(String label, String text) {
    print(label);
    return text;
}

String parserCatch(Integer denominator) {
    try { return (1 / denominator).string; }
    catch (failure) { return failure.message; }
}

shared void withFloatParserInputs() {
    withFloatParseResult();
    print(parserOperand("middle success", '9') in parserText("membership receiver", "09"));
    print(parserOperand("lower", '0') <= parserOperand("middle range", '9') <= parserOperand("upper", '9'));
    print(parserOperand("lower rejects", '0') <= parserOperand("middle rejects", '/') <= parserOperand("upper skipped", '9'));
    value input = "a😀b";
    for (ch in input) {
        print(ch.integer);
    }
    print(input[0:2]);
    print(input[1:1]);
    print(input[2:99]);
    print(parserCatch(0));
    try {
        try { "parser Error" assert (false); }
        catch (failure) { print(failure.message); }
    }
    catch (AssertionError failure) { print("Error escaped"); }
}
