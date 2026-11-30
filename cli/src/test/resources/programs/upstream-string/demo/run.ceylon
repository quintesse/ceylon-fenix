void printLabel(String label) {
    for (letter in label) {
        print(letter);
    }
}

void printCharacters({Character*} characters) {
    for (letter in characters) {
        print(letter);
    }
}

void printBoth(String label) {
    print("direct");
    printLabel(label);
    print("iterable");
    printCharacters(label);
}

shared void run() {
    printBoth("Fenix");
    printBoth("");
    printBoth("A😀B");
}
