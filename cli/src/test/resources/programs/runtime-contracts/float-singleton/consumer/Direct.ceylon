import ceylon.language { Floating=Float }

shared interface DirectOperands {
    shared formal Float left();
    shared formal Float right();
}

shared class Direct() {
    shared Float make(Float x) => Floating(x);
    shared Number<Float> boxed(Float x) => Floating(x);
    shared Boolean isUndefined(Float x) => x.undefined;
    shared Boolean isInfinite(Float x) => x.infinite;
    shared Boolean isFinite(Float x) => x.finite;
    shared Integer sign(Float x) => x.sign;
    shared Boolean positive(Float x) => x.positive;
    shared Boolean negative(Float x) => x.negative;
    shared Boolean strictPositive(Float x) => x.strictlyPositive;
    shared Boolean strictNegative(Float x) => x.strictlyNegative;
    shared Boolean equalsFloat(Float x, Float y) => x.equals(y);
    shared Boolean equalsInteger(Float x, Integer y) => x.equals(y);
    shared Integer floatHash(Float x) => x.hash;
    shared Comparison compare(Float x, Float y) => x.compare(y);
    shared Comparison scalarCompare(Float x, Float y) => x<=>y;
    shared Float negated(Float x) => x.negated;
    shared Float plus(Float x, Float y) => x.plus(y);
    shared Float minus(Float x, Float y) => x.minus(y);
    shared Float times(Float x, Float y) => x.times(y);
    shared Float divided(Float x, Float y) => x.divided(y);
    shared Float power(Float x, Float y) => x.power(y);
    shared Float whole(Float x) => x.wholePart;
    shared Float fraction(Float x) => x.fractionalPart;
    shared Float magnitude(Float x) => x.magnitude;
    shared Integer integral(Float x) => x.integer;
    shared Float timesInteger(Float x, Integer y) => x.timesInteger(y);
    shared Float plusInteger(Float x, Integer y) => x.plusInteger(y);
    shared Float powerOfInteger(Float x, Integer y) => x.powerOfInteger(y);
    shared String text(Float x) => x.string;
    shared Boolean larger(Float x, Float y) => x.largerThan(y);
    shared Boolean smaller(Float x, Float y) => x.smallerThan(y);
    shared Boolean notSmaller(Float x, Float y) => x.notSmallerThan(y);
    shared Boolean notLarger(Float x, Float y) => x.notLargerThan(y);
    shared Float effectful(DirectOperands operands) => Floating(operands.left()).minus(operands.right());
}
