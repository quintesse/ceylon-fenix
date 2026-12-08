shared class Consumer() {
    shared Float first(Singleton<Float> source) => source.first;
    shared Iterator<Float> cursor(Singleton<Float> source) => source.iterator();
    shared Float|Finished pull(Iterator<Float> cursor) => cursor.next();
    shared Integer sign(Number<Float> item) => item.sign;
    shared Float fraction(Number<Float> item) => item.fractionalPart;
    shared Number<Float> fractionAsNumber(Number<Float> item) => item.fractionalPart;
    shared Float powerOf(Exponentiable<Float,Float> item, Float factor) => item.power(factor);
    shared Exponentiable<Float,Float> powerAsProtocol(Exponentiable<Float,Float> item, Float factor) => item.power(factor);

    shared Iterator<Float> start(Iterable<Float,Null> items) => items.iterator();
    shared Float read(Iterator<Float> cursor) {
        if (!is Finished item = cursor.next()) { return item; }
        return -1.0;
    }

    shared Float secondFrom(Iterable<Float,Null> items) {
        value cursor = items.iterator();
        read(cursor);
        return read(cursor);
    }

    shared Float sum(Iterable<Float,Null> input) => Float.sum(input);
    shared Float product(Iterable<Float,Null> input) => Float.product(input);
    shared Float sumEmpty() => Float.sum(empty);
    shared Float productEmpty() => Float.product([]);
    shared Float sumOne(Singleton<Float> item) => Float.sum(item);
    shared Float productOne(Singleton<Float> item) => Float.product(item);

    shared Float recover(Iterator<Float> cursor) {
        if (!is Finished item = cursor.next()) {
            return item + 0.5;
        }
        return -1.0;
    }
}
