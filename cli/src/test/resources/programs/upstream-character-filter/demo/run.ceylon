Boolean nonblank(Character letter) => !letter.whitespace;
{Character*} visible({Character*} letters) => letters.filter(nonblank);

void display({Character*} letters) {
    for (letter in letters) {
        print(letter);
    }
}

shared void run() {
    for (label in process.arguments) {
        value saved = visible(label);
        display(saved);
    }
}
