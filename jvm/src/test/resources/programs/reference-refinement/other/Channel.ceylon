shared interface Named { shared formal String text; }
shared interface Port<I,O> {
    shared formal O send(I input);
    shared formal O item;
}
shared class Label(shared actual String text) satisfies Named {}
shared class Channel(shared actual Label item) satisfies Port<Label,Named> {
    shared actual Label send(Label input) => item;
}
