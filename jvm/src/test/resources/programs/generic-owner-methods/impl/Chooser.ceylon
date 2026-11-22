import api { Named, Forward }

shared class Chooser<U>(String tag) satisfies Forward<U> {
    shared actual X use<X>(U item, X next) {
        value ownerInput = item;
        X methodInput = next;
        print(tag);
        return methodInput;
    }
}

shared class Fixed(String tag) satisfies Forward<Named> {
    shared actual X use<X>(Named item, X next) {
        print(tag + ": " + item.text);
        return next;
    }
}
