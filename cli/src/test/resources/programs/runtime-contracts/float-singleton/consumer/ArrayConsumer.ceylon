shared class ArrayConsumer() {
    shared Float? read(Array<Float> array, Integer index) => array[index];
    shared Float? indexed(Array<Float> array, Integer index) => array.getFromFirst(index);
    shared void write(Array<Float> array, Integer index, Float element) => array.set(index, element);
    shared Float assigned(Array<Float> array, Integer index, Float element) {
        value result = (array[index] = element);
        return result;
    }
    shared {Float*} asIterable(Array<Float> array) => array;
    shared List<Float> asList(Array<Float> array) => array;
}
