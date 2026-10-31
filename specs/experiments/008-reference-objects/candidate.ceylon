shared interface Named {
    shared formal String name;
}
shared class Label(shared actual String name) satisfies Named {}
String read(Named item) => item.name;
shared void run() {
    print(read(Label("ready")));
}
