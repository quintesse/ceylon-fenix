import ceylon.language { Floating=Float }

class FloatMemberShadow() {
    shared Float plus(Float other) => other + 0.25;
}

shared void withFloatDirect() {
    withFloatAggregates();
    print(Floating(-0.0).strictlyNegative);
    print((Floating(3.0)<=>4.0)===smaller);
    print(FloatMemberShadow().plus(Floating(0.0).plus(Floating(3.75))).string);
    print(Floating(2.0^63).integer);
}
