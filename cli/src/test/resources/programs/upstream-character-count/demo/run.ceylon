Boolean nonblank(Character letter) => !letter.whitespace;
Integer visibleCount({Character*} letters) => letters.count(nonblank);

shared void run() {
    for (label in process.arguments) {
        print(visibleCount(label));
    }
}
