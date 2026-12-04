Integer mark(String label, Integer number) { print(label); return number; }
interface Combine {
    shared formal Integer combine(Integer first,
        Integer second = mark("default second", first + 1),
        Integer third = mark("default third", second + 1));
}
class Actual() satisfies Combine {
    shared actual Integer combine(Integer left, Integer middle, Integer right) {
        print("override");
        return left * 100 + middle * 10 + right;
    }
}
Combine receiver() { print("receiver"); return Actual(); }
shared void run() {
    print(receiver().combine {
        third = mark("supplied third", 9);
        first = mark("supplied first", 3);
    });
    value retained = receiver().combine;
    print(retained(mark("one argument", 1)));
    print(retained(2, 5));
    print(retained(3, 5, 8));
    print(Actual().combine(4));
    value bit = 0.byte.set;
    print(bit(7).unsigned);
    print(bit(7, false).unsigned);
}
