shared class ArrayProducer() {
    shared Array<Float> copyArray({Float*} input) => Array<Float>(input);
    shared Array<Float> sized(Integer length, Float initial)
            => Array<Float>.ofSize { element=initial; size=length; };
    shared Array<Float> fromTuple(Float first, Float second) => Array<Float>([first, second]);
    shared Array<Float> listed(Float first) {
        value input = {first, -0.0};
        return Array<Float>(input);
    }
}
