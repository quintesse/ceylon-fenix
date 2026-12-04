import ceylon.language { Failure=AssertionError }
String message() { print("message"); return "saved text"; }
void throwSaved(Failure saved) { throw saved; }
shared void run() {
    value saved = Failure(message());
    try {
        throwSaved(saved);
        print("unexpected tail");
    } catch (Failure caught) { print(caught === saved); }
    print("done");
}
shared void escapes() { throw Failure(message()); }
