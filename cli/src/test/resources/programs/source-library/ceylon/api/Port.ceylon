shared interface Port<in I,out O> {
    shared formal O send(I input);
    shared formal O item;
    shared default O forward(I input) => send(input);
}
