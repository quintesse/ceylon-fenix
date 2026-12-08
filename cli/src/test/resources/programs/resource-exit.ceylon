class Label(shared String text) {}

Label? find(Boolean available) {
    print("find");
    return if (available) then Label("selected") else null;
}

Label fallback() {
    print("fallback");
    return Label("replacement");
}

Integer|Label selectCase(Label item, Boolean text) {
    print("select " + item.text);
    if (text) { return item; }
    return 7;
}

String describe(Integer|Label item) =>
    switch (item)
    case (is Label) item.text
    case (is Integer) item.string;

String status(Throwable? error) {
    if (exists error) { return "failed"; }
    return "normal";
}

class Lease(shared String tag) satisfies Destroyable {
    print("acquire " + tag);
    shared actual void destroy(Throwable? error) { print("destroy " + tag + " " + status(error)); }
}

class Lock(Boolean fail) satisfies Obtainable {
    shared actual void obtain() {
        print("obtain");
        if (fail) { throw AssertionError("obtain"); }
    }
    shared actual void release(Throwable? error) { print("release " + status(error)); }
}

void workflow(Boolean available, Boolean failObtain) {
    Label selected = find(available) else fallback();
    print(describe(selectCase(selected, available)));
    Obtainable lock = Lock(failObtain);
    value primary = OverflowException("body");
    try (first = Lease(selected.text), second = Lease(first.tag + " second"), lock) {
        print("protected");
        throw primary;
    } catch (OverflowException recovered) {
        print("caught overflow");
        print(recovered === primary);
    } catch (AssertionError recovered) {
        print("caught obtain");
    } finally { print("user finally"); }
}

shared void run() {
    workflow(true, false);
    workflow(false, true);
}
