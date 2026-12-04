String marked(String stage, String text) { print(stage); return text; }
Integer index(Integer position) { print("index"); return position; }
String[] receiver(String[] text, String stage) { print(stage); return text; }
String[] blank() => [];
String[] arguments() => process.arguments;
String[] relay(String[] text) => text;
String[] build(String text) => [marked("first", ""), marked("second", text)];
String[] block(String text) { return [text]; }
void show(String[] text, Integer position) {
    print("[" + (receiver(text, "receiver")[index(position)] else "missing") + "]");
}
shared void run() {
    String[] listed = [marked("local", "plain")];
    show(listed, 0);
    String[] returned = build("😀");
    show(returned, 0);
    show(returned, 1);
    show { position = index(-1); text = [marked("named", "unused")]; };
    show(block("return"), 0);
    show(relay(arguments()), 1);
    value privateTuple = ["private", "other"];
    print(privateTuple[0]);
}
