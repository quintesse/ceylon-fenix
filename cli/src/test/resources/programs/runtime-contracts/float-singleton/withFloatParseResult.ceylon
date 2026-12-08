Float|ParseException floatResult(Float input) => input;
Float|ParseException floatProblem(String message) => ParseException(message);

shared void withFloatParseResult() {
    withFloatExtrema();
    if (is Float number = floatResult(-0.0)) {
        print(number.string);
    }
    if (is ParseException problem = floatProblem("invalid Ω 😀")) {
        print(problem.message);
    }
}
