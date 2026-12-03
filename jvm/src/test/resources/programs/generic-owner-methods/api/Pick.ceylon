shared interface Named { shared formal String text; }

shared class Label(shared actual String text) satisfies Named {}

shared interface Pick<T> {
    shared formal U use<U>(T item, U next);
    shared default Label choose(T item, Label label) => use<Label>(item, label);
}

shared interface Forward<T> satisfies Pick<T> {}
