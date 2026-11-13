import api { Source }

T stored<T>(T item) {
    print("store");
    return item;
}

shared class Cell<T>(T initial, String tag) satisfies Source<T> {
    print(tag + " begin");
    T saved = stored(initial);
    variable T current = saved;
    variable Integer changes = 0;
    if (tag == "a") {
        changes = changes + 1;
        print("warm");
    }
    if (false) { print("BAD initializer"); }
    print(tag + " ready");

    shared actual T item => current;
    shared T original => saved;
    shared Integer count => changes;
    shared void replace(T replacement) {
        current = replacement;
        changes = changes + 1;
    }
}
