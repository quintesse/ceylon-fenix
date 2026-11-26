shared interface Operands {
    shared formal Float left();
    shared formal Float right();
}
shared class PairExtrema() {
    shared Float minimum(Float x, Float y) => Float.smallest(x, y);
    shared Float maximum(Float x, Float y) => Float.largest(x, y);
    shared Float pullMinimum(Operands input) => Float.smallest(input.left(), input.right());
    shared Float pullMaximum(Operands input) => Float.largest(input.left(), input.right());
}
