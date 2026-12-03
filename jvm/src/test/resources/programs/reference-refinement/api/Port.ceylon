shared interface Named { shared formal String text; }

shared interface Port<I,O> {
    shared formal O send(I input);
    shared formal O item;
}

shared interface Forward<I,O> satisfies Port<I,O> {
    shared default O forward(I input) => send(input);
}

shared interface Fixed {
    shared formal Named get();
    shared formal Named held;
}
