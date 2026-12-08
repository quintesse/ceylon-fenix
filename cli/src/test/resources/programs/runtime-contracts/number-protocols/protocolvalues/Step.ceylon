shared class Count(shared Integer n) satisfies Numeric<Count> {
    shared actual Count plus(Count other) => Count(n + other.n);
    shared actual Count negated => Count(-n);
    shared actual Count times(Count other) => Count(n * other.n);
    shared actual Count divided(Count other) => Count(n / other.n);
}

shared class Step(shared Integer n) satisfies Number<Step> & Exponentiable<Step,Count> {
    shared actual Step plus(Step other) => Step(n + other.n);
    shared actual Step negated => Step(-n);
    shared actual Step times(Step other) => Step(n * other.n);
    shared actual Step divided(Step other) => Step(n / other.n);
    shared actual Boolean positive => n > 0;
    shared actual Boolean negative => n < 0;
    shared actual Step fractionalPart => Step(0);
    shared actual Step wholePart => this;
    shared actual Step timesInteger(Integer integer) => Step(n * integer);
    shared actual Step plusInteger(Integer integer) => Step(n + integer);
    shared actual Step powerOfInteger(Integer integer) => Step(n ^ integer);
    shared actual Step power(Count exponent) => Step(n ^ exponent.n);

    shared Integer signOf(Number<Step> number) => number.sign;
    shared Step magnitudeOf(Number<Step> number) => number.magnitude;
    shared Comparison compareThroughNumber(Number<Step> number, Step other) => number.compare(other);
    shared Boolean ordered(Number<Step> number, Step other) => number.smallerThan(other);
    shared Step scaled(Number<Step> number, Integer factor) => number.timesInteger(factor);
    shared Step raised(Exponentiable<Step,Count> number, Count exponent) => number.power(exponent);
}
