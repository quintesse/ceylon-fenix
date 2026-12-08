import ceylon.language { readDecimal=parseFloat }

String parserInput() {
    print("parser input once");
    return "-1.5k";
}

shared void withFloatParser() {
    withFloatParserInputs();
    if (is Float parsed = Float.parse("-0e9")) {
        print(parsed.string);
    }
    if (is Float parsed = Float.parse("+1.e-2")) {
        print(parsed.string);
    }
    if (is ParseException error = Float.parse("1😀9")) {
        print(error.message);
    }
    if (is ParseException error = Float.parse("1e+")) {
        print(error.message);
    }
    if (exists parsed = readDecimal(parserInput())) {
        print(parsed.string);
    }
    if (exists parsed = parseFloat("1k!")) {
        print(parsed.string);
    }
    else {
        print("invalid is null");
    }
    if (exists parsed = parseFloat(null)) {
        print(parsed.string);
    }
    else {
        print("null stays null");
    }
}
