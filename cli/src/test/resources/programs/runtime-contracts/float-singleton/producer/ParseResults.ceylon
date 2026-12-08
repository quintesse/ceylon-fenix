import ceylon.language { Problem=ParseException }

shared class ParseResults() {
    shared Float|ParseException success(Float input) => input;
    shared Float|ParseException failure(String message) => Problem(message);
    shared ParseException exactFailure(String message) => Problem(message);
    shared Float|ParseException forward(Float|ParseException result) => result;
}
