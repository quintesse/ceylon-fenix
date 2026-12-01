Integer codePoint(Character letter) => letter.integer;

Integer utf8Width(Integer code) {
    if (code < 128) { return 1; }
    if (code < 2048) { return 2; }
    if (code < 65536) { return 3; }
    return 4;
}

Integer add(Integer total, Integer size) => total + size;

{Integer*} widths({Integer*} codes) => codes.map(utf8Width);

Integer sum({Integer*} sizes) => sizes.fold(0, add);

Integer byteLength({Character*} text) {
    value codes = text.map(codePoint);
    return sum(widths(codes));
}

shared void run() {
    for (label in process.arguments) {
        print(byteLength(label));
    }
}
