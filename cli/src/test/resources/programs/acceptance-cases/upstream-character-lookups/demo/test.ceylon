Integer fallback(String site) {
    print(site);
    return 0;
}

shared void run() {
    value counts = "A🙂🙂".frequencies();
    print(counts.get('🙂') else fallback("get hit"));
    print(counts['A'] else fallback("index hit"));
    print(counts.get('B') else fallback("get miss"));
    print(counts['B'] else fallback("index miss"));
}
