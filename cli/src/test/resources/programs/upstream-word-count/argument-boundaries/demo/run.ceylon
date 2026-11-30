String[] forward(String[] arguments) => arguments;

void show(String[] arguments) {
    for (argument in arguments) {
        print("[" + argument + "]");
    }
}

void showFirst(String[] items) {
    if (exists item = items[0]) {
        print(item);
    }
}

shared void run() {
    String[] items = [];
    print(items.size);
    show(["up", "down"]);
    showFirst(["up", "down"]);
    value arguments = process.arguments;
    show(forward(arguments));
}
