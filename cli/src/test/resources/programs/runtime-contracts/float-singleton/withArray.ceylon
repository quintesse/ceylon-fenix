import ceylon.language { Buffer=Array }

Float arrayElement(String label, Float element) {
    print(label);
    return element;
}

Integer arrayIndex(String label, Integer index) {
    print(label);
    return index;
}

Array<Float> arrayReceiver(Array<Float> array) {
    print("receiver");
    return array;
}

shared void withArray() {
    withFormatter();
    value input = {arrayElement("first listed", -0.0), arrayElement("second listed", 4.0)};
    print("before construction");
    value original = Buffer<Float> { elements=input; };
    value copy = Buffer<Float>(original);
    print(original[0] else 99.0);
    print(Buffer<Float>(input)[1] else 99.0);
    value sized = Buffer<Float>.ofSize { element=arrayElement("fill", -0.0); size=arrayIndex("size", 2); };
    print(sized[0] else 99.0);
    print(arrayReceiver(original)[arrayIndex("index", 1)] = arrayElement("element", -0.0));
    print(copy[1] else 99.0);
    original.set { element=arrayElement("named element", 3.5); index=arrayIndex("named index", 0); };
    List<Float> list = original;
    {Float*} stream = original;
    print(list.size);
    print(stream.getFromFirst(0) else 99.0);
    for (element in original) {
        print(element);
    }
    print(original[-1] else 99.0);
    print(Buffer<Float>(empty).empty);
    print(Buffer<Float>([arrayElement("first eager", 1.0), arrayElement("second eager", 2.5)]).size);
    print(Array({10, 20}).size);
    value privateTuple = [10, 20];
    print(privateTuple[1]);
}
