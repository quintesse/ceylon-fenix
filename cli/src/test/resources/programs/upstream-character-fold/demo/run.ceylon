Integer appendCode(Integer partial, Character letter)
    => partial * 31 + letter.integer;

Integer checksum({Character*} letters) => letters.fold(1, appendCode);

shared void run() {
    for (label in process.arguments) {
        print(checksum(label));
    }
}
