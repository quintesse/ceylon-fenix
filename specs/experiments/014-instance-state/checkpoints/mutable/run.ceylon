class Counter() {
    variable Integer n = 0;
    shared Integer next() { n = n + 1; return n; }
}
shared void run() {
    value a = Counter();
    value b = Counter();
    print(a.next());
    print(a.next());
    print(b.next());
}
