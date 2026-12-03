class Token(shared String label) {
    shared Token marked(String effect) {
        print(effect);
        return this;
    }
}
interface Reader<T> {
    shared formal T via(T candidate);
}
abstract class Parent<T>(shared T stored) satisfies Reader<T> {
    print("parent-init");
    shared formal T choose(T candidate);
    shared formal T current;
    shared actual T via(T candidate) => choose(candidate);
}
class Child(Token seed, shared Token other) extends Parent<Token>(seed.marked("super-arg")) {
    print("child-init");
    shared actual Token choose(Token candidate) {
        if (candidate === other) {
            return candidate.marked("choose-candidate");
        }
        return other.marked("choose-other");
    }
    shared actual Token current => other;
}
shared void run() {
    value first = Token("first");
    value second = Token("second");
    value child = Child(first, second);
    Parent<Token> parent = child;
    Reader<Token> reader = parent;
    print(parent.stored === first);
    print(parent.current === second);
    print(parent.choose(second) === second);
    print(reader.via(first) === second);
    print(child.current === second);
    print(child.choose(first) === second);
}
