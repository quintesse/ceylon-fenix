Integer fail() {
    throw Exception("boom");
}
shared void top() {
    fail();
}
class Worker() {
    shared void explode() {
        fail();
    }
}
shared void member() {
    Worker().explode();
}
shared void callable() {
    value action = () => fail();
    action();
}
Integer combine(Integer first, Integer second) => first + second;
shared void helper() {
    print(1 + combine {
        second = fail();
        first = 0;
    });
}
