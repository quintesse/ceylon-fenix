import ceylon.language { Real=Float, optionalParse=parseFloat }

shared class FloatParser() {
    shared Float|ParseException checked(String input) => Real.parse(input);
    shared Float? optional(String? input) => optionalParse(input);

    shared String? message(String input) {
        if (is ParseException error = Real.parse(input)) {
            return error.message;
        }
        return null;
    }
}
