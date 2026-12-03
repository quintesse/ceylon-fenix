Integer codePoint(Character letter) => letter.integer;

{Integer*} codes({Character*} letters) => letters.map(codePoint);

void display({Integer*} values) {
    for (n in values) {
        print(n);
    }
}

shared void run() {
    for (label in process.arguments) {
        value saved = codes(label);
        display(saved);
    }
}
