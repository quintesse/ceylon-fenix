Integer words(String line) {
    variable Integer count = 0;
    variable Boolean inWord = false;
    for (letter in line) {
        if (letter.whitespace) {
            inWord = false;
        } else if (!inWord) {
            count++;
            inWord = true;
        }
    }
    return count;
}
shared void run() {
    variable Integer total = 0;
    for (line in process.arguments) {
        total += words(line);
    }
    print(total);
}
