import ceylon.language { Problem=ParseException }

shared interface ParseResultSource {
    shared formal Float|ParseException result();
}

shared class ParseResultReader() {
    shared Float number(Float|ParseException input) {
        if (is Float actual = input) {
            return actual;
        }
        return 0.0;
    }
    shared String message(Float|Problem input) {
        if (is Problem actual = input) {
            return actual.message;
        }
        return "";
    }
    shared String exactMessage(Problem input) => input.message;
    shared Float numberFrom(Float input) => number(input);
    shared String messageFrom(Problem input) => message(input);
    shared Float|ParseException next(ParseResultSource source) {
        value observed = source.result();
        return observed;
    }
    shared Float|ParseException forward(Float|ParseException input) => input;
}
