import demo { Text }

String? readText(String path) => Text.read(path);

shared void run() {
    String? text = readText("build/nullable-text-example/input.txt");
    if (exists text) {
        Text.write("build/nullable-text-example/output.txt", "read: ``text``");
    } else {
        print("No text");
    }
    while (exists line = Text.nextLine()) {
        Text.writeLine(line);
    }
}
