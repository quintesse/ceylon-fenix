import ceylon.language { readBoolean = parseBoolean }

shared void run() {
    if (is Boolean yes = Boolean.parse("true")) {
        assert (yes);
    } else {
        assert (false);
    }
    if (is Boolean no = Boolean.parse("false")) {
        assert (!no);
    } else {
        assert (false);
    }
    if (is ParseException problem = Boolean.parse("TRUE")) {
        assert (problem.message == "illegal format for Boolean");
    } else {
        assert (false);
    }
    if (exists parsedTrue = readBoolean("true")) {
        assert (parsedTrue);
    } else {
        assert (false);
    }
    if (exists parsedFalse = readBoolean("false")) {
        assert (!parsedFalse);
    } else {
        assert (false);
    }
    if (exists unexpected = readBoolean("TRUE")) {
        print(unexpected);
    } else {
        print("invalid");
    }
    if (exists unexpected = readBoolean(null)) {
        print(unexpected);
    } else {
        print("null");
    }
}
