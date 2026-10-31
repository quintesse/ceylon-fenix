import demo { T=TextOps }
void send(String text) => T.write(text);
shared void run() {
    T.store("report.txt", "total: ``T.count("A😀")``");
    T.write("total: " + "42");
    print(T.matches("ceylon"));
    print(T.count("A😀"));
    T.record("order", T.next(), T.next());
    T.count("discarded");
    send("done");
}
