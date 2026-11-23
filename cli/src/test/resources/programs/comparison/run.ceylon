import ceylon.language { low=smaller }

Comparison reverse(Comparison c) => c.reversed;
Comparison read(Comparison c) { print("read"); return c; }
void classify(Comparison c) {
    switch (read(c))
    case (low) { print("down"); }
    case (equal) { print("same"); }
    case (larger) { print("up"); }
}
String mark(String text) { print("arm " + text); return text; }
String direction(Comparison c) =>
    switch (read(c))
    case (low) mark("below")
    case (equal) mark("equal")
    case (larger) mark("above");
shared void run() {
    print(reverse(smaller).string);
    print(reverse(larger).string);
    print(reverse(equal).string);
    print(identical(reverse(equal), equal));
    print(reverse(reverse(smaller)) === smaller);
    print(reverse(larger) === larger);
    classify(low);
    classify(equal);
    classify(larger);
    print(direction(low));
    print(direction(equal));
    print(direction(larger));
}
