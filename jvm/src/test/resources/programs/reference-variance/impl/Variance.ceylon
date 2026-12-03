import api { Named, Forward, Parcel }

shared class Label(shared actual String text) satisfies Named {}

shared class Writer(String tag) satisfies Forward<Named> {
    shared actual void put(Named item) {
        print(tag + ": " + item.text);
    }
}

shared class Receiver<in T>(String tag) satisfies Forward<T> {
    shared actual void put(T item) {
        print(tag);
    }
}

shared class Box<out T>(shared actual T item) satisfies Parcel<T> {}

shared class ParcelWriter() satisfies Forward<Parcel<Named>> {
    shared actual void put(Parcel<Named> item) {
        print("nested sink: " + item.item.text);
    }
}
