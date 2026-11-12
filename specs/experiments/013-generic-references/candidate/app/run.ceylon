import api { Named, Source }
import impl { Label, Box, Fixed }

T carry<T>(T item) => item;
T first<T>(T left, T right) => left;

Label mark(String tag) {
    print(tag);
    return Label(tag);
}

Source<Label> receiver(Source<Label> source) {
    print("receiver");
    return source;
}

shared void run() {
    value box = Box<Label>(mark("create"));
    Source<Label> exact = box;
    Source<Named> wide = exact;
    print(wide.read().name);
    print(receiver(exact).item.name);
    print(carry<Label>(mark("carry")).name);
    print(first(mark("left"), mark("right")).name);
    value nested = Box<Box<Label>>(box);
    print(nested.item.item.name);
    Source<Label> fixed = Fixed(Label("fixed"));
    print(fixed.read().name);
    print(false && receiver(exact).read().name == "BAD");
    if (false) { print(receiver(exact).item.name); }
}
