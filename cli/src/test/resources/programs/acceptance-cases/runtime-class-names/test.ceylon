void probe(Integer? number) { print(className(number)); }
shared void run() {
    print(className(1.5));
    print(className(Byte(1)));
    print(className(true));
    print(className("text"));
    probe(null);
    probe(42);
}
