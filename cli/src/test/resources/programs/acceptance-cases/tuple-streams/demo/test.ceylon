shared void run() {
    String[] arguments = process.arguments;
    value words = arguments.paired;
    value cursor = words.iterator();
    value pulled = cursor.next();
    if (!is Finished pulled) { print(pulled[1]); }
    for (word in words) {
        let ([first,second] = word);
        print("[" + first + "][" + second + "]");
    } else { print("arguments exhausted"); }
    {Integer?*} numbers = {1,null,3};
    for ([head,tip] in numbers.paired) {
        print(head else -1);
        print(tip else -2);
    }
}
