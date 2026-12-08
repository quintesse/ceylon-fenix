shared class NativeExtrema() {
    shared Float? leastArray(Array<Float> input) => Float.min(input);
    shared Float? greatestArray(Array<Float> input) => Float.max(input);
    shared Float? leastList(List<Float> input) => Float.min(input);
    shared Float? greatestList(List<Float> input) => Float.max(input);
}
