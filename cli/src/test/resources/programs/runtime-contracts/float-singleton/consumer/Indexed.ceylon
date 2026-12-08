shared class Indexed() {
    shared Float? byList(List<Float> xs, Integer index) => xs.getFromFirst(index);
    shared Float? byIterable({Float*} xs, Integer index) => xs.getFromFirst(index);
    shared Float? byNonempty({Float+} xs, Integer index) => xs.getFromFirst(index);
    shared List<Float> tail(List<Float> xs) => xs.rest;
    shared {Float*} widen(List<Float> xs) => xs;
    shared Integer size(List<Float> xs) => xs.size;
}
