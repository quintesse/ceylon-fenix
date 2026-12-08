shared class Consumer() {
    shared Integer apply(Integer projection(Integer item), Integer item) {
        value saved = projection;
        return saved(item);
    }

    shared Integer invoke(Integer(Integer) callback, Integer item) => callback(item);

    shared Integer(Integer) wrap(Integer(Integer) callback) => (Integer input) => callback(input);
}
