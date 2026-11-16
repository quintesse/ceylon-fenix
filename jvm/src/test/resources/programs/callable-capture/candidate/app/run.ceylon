import api { Step }
import impl { Counter }

Integer(Integer) make(Step step, Integer offset) {
    print("capture");
    return (Integer x) => step.next(x + offset);
}
Boolean(Integer) negate(Boolean(Integer) predicate)
        => (Integer n) => !predicate(n);
Boolean positive(Integer n) {
    print("predicate");
    return n > 0;
}
Step acquire(Step step) {
    print("receiver");
    return step;
}
Integer mark(String label, Integer n) {
    print(label);
    return n;
}
Integer(Integer) select(Integer(Integer) functionValue) {
    print("callee");
    return functionValue;
}
void show(Integer before, Integer result, Integer after) {
    print(before);
    print(result);
    print(after);
}
shared void run() {
    value a = Counter(10, "a");
    value b = Counter(100, "b");
    value f = make(a, 2);
    value g = acquire(a).next;
    print("ready");
    print(f(mark("arg", 3)));
    print(g(1));
    print(negate(positive)(0));
    value h = make(b, 0);
    print(select(f)(mark("first", 1)));
    print(false && h(99) > 0);
    print(b.current);
    print(h(2));
    variable Step selected = a;
    value bound = acquire(selected).next;
    selected = b;
    print(bound(1));
    show(a.current, if (true) then f(0) else 0, a.current);
    print(make(a, 1)(2));
}
