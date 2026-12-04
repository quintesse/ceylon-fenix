Boolean truth(Boolean input) => input;

shared void run() {
    String[] labels = process.arguments;
    print(labels.size);
    for (label in labels) { print(label); }

    Integer?[] numbers = {4, null, 9}.sequence();
    print(numbers.defines(1));
    value number = numbers.getFromLast;
    print(number(0) else -1);
    print(number(1) else -2);
    print(numbers.getFromLast(9) else -3);

    String?[] words = {"a", null, "b"}.sequence();
    value word = words.getFromLast;
    print(word(0) else "missing");
    print(words.getFromLast(1) else "null");

    Boolean?[] flags = {true, null, false}.sequence();
    if (exists flag = flags.getFromLast(0)) { print(flag); }
    if (exists flag = flags.getFromLast(1)) { print(flag); }

    value mixed = {"a", null, truth(false)}.sequence();
    value item = mixed.getFromLast;
    if (is Boolean flag = item(0)) { print(flag); }
    if (is String text = item(2)) { print(text); }
    if (exists missing = item(1)) { print("present union"); }
    else { print("null union"); }
}
