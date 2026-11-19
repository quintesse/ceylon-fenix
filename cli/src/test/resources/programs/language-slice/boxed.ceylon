Integer computed(Integer input) {
    print("integer evaluated");
    return input ^ 3 + 1;
}

shared void run() {
    print(className(0));
    print(className(computed(3)));
    print(4 + 5);
    print(3 + 0.5);
    print(3 == 3.0 && 3.0 == 3 && 3.hash == 3.0.hash);
    print(Byte(255).string);

    {Integer?*} values = {null, 8};
    for (value element in values) {
        if (exists element) {
            print(element + 1);
        } else {
            print("null data");
        }
    }
    value cursor = values.iterator();
    cursor.next();
    cursor.next();
    if (is Finished end=cursor.next()) {
        if (is Finished repeated=cursor.next()) {
            print(end===finished && end===repeated);
            print(className(end));
        }
    }
    print(className(null));
}
