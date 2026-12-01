{Character*} excerpt({Character*} letters, Integer offset, Integer limit)
    => letters.skip(offset).take(limit);

void display({Character*} letters) {
    for (letter in letters) {
        print(letter);
    }
}

shared void run() {
    for (label in process.arguments) {
        value saved = excerpt(label, 1, 2);
        display(saved);
    }
}
