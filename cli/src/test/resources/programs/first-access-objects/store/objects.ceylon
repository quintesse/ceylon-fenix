shared class Label(shared String text) {}
shared object store {
    print("store");
    Label saved = Label("data");
    shared Label label = saved;
    shared Label read() => saved;
}
shared object unused { print("untouched"); }
shared object recursive {
    print("object-attempt");
    shared Integer number = readCycle();
    print("unreached-object");
}
Integer readCycle() => cyclic;
Integer enterCycle() { print("value-attempt"); return recursive.number; }
shared Integer cyclic = enterCycle();
Integer divide() { value zero = 0; return 1 / zero; }
shared object broken {
    print("broken-attempt");
    shared Integer result = divide();
    print("unreached-broken");
}
shared Integer failed = broken.result;
