interface Source<out T> {
    shared formal T get();
}
class Text() satisfies Source<String> {
    shared actual String get() => "dispatch";
}
class Box<T>(shared T item) {}
T carry<T>(T item) => item;

shared void run() {
    Source<String> producer = Text();
    value box = Box(carry<String>("stored"));
    print(box.item);
    print(producer.get());
    String() get = producer.get;
    print(get());
}
