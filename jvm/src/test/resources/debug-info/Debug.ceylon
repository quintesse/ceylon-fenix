shared Integer calculate(Integer input) {
    value offset = input + 1;
    value result = offset * 2;
    return result;
}
shared class Worker() {
    shared Integer apply(Integer factor) {
        value scaled = factor + 3;
        return scaled;
    }
}
Integer combine(Integer first, Integer second) => first + second;
shared void run() {
    print(calculate(5));
    print(Worker().apply(7));
    print(1 + combine {
        second = 3;
        first = 2;
    });
}
