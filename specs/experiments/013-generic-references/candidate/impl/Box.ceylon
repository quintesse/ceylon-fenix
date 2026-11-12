import api { Named, Source, Forward }

shared class Label(shared actual String name) satisfies Named {}

shared class Box<T>(shared actual T item) satisfies Forward<T> {}

shared class Fixed(shared actual Label item) satisfies Source<Label> {}
