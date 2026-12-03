Element beginning<Element>({Element+} items) => items.first;

Value relay<Value>({Value+} items) => beginning(items);

Character inspect(Character c) {
    print(c);
    return c;
}

shared void run() {
    Integer n = relay(4_000_000_001..4_000_000_003);
    print(n + 1);
    Character initial = beginning<Character>(('\{#01F642}'..'\{#01F643}').map(inspect));
    print(initial.integer);
}
