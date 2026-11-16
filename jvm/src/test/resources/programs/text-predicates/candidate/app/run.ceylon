import ceylon.language { either=or }

Boolean hasText(String text) {
    print("nonempty [" + text + "]");
    return text != "";
}
Boolean permitted(String text) {
    print("permitted [" + text + "]");
    return text == "allow" || text == "audit";
}
Boolean emergency(String text) {
    print("emergency [" + text + "]");
    return text == "emergency";
}
Boolean(String) select(String label, Boolean(String) predicate) {
    print("select " + label);
    return predicate;
}
T carry<T>(T item) => item;
T() remember<T>(T item) => () => item;
Boolean(T) forward<T>(Boolean(T) predicate) => predicate;
class Box<T>(shared T item) {}

class Ticket(String label) {}
class Stamp() {}
Ticket mark(String label, Ticket ticket) {
    print(label);
    return ticket;
}

Finished end() => finished;
Finished other() => finished;

shared void run() {
    value policy = and<String>(select("nonempty", hasText),
                               select("permitted", permitted));
    value denied = not<String>(policy);
    value fallback = either(policy, select("emergency", emergency));
    print("ready");
    value held = remember<String>("allow");
    value box = Box<String>(carry<String>(held()));
    print(forward<String>(policy)(box.item));
    print(denied("blocked"));
    print(fallback("emergency"));
    print(policy(""));
    print(fallback("audit"));
    print(held());
    value first = Ticket("A");
    print(identical(mark("left", first), mark("right", first)));
    print(identical(first, Ticket("A")));
    print(identical(first, Stamp()));
    print(end().string);
    print(end() === other());
    print(identical(end(), other()));
}
