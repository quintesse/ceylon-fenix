import ceylon.language { read=parseInteger }

shared void run() {
    if (is Integer result = Integer.parse("7f", 16)) {
        print(result + 1);
    }
    if (is ParseException problem = Integer.parse("1😀")) {
        print(problem.message);
    }
    if (exists result = read("10")) {
        print(result * 2);
    }
    if (exists result = parseInteger("AB", 16)) {
        print(result);
    }
    print(parseInteger(null, 1) else -1);
}
