import ceylon.language { Floating=Float { low=smallest, high=largest, display=format } }

class CheckedToken() {}

Float checkedFloatArgument(String label, Float item) {
    print(label);
    return item;
}

Object checkedObjectArgument(String label, Object item) {
    print(label);
    return item;
}

class CheckedAliasShadow() {
    shared Float low(Float x, Float y) => x-y;
    shared Float check(Float x, Float y) => low(x,y);
}

shared void withCheckedFloatCalls() {
    withNativeExtrema();
    print(Floating { float=-0.0; }.strictlyNegative);
    print(low { y=checkedFloatArgument("pair y first", 3.0); x=checkedFloatArgument("pair x second", 2.0); });
    print(high(2.0,3.0));
    print(checkedFloatArgument("instance receiver first", 8.0).minus { other=checkedFloatArgument("instance rhs second", 3.0); });
    print(checkedFloatArgument("equals receiver first", 1.0).equals { that=checkedObjectArgument("equals Object second", CheckedToken()); });
    print(1.0.equals(checkedObjectArgument("boxed Integer",1)));
    print(1.0.equals("1.0"));
    print(1.0.equals('1'));
    print(1.0.equals(true));
    print(9007199254740991.0.equals(checkedObjectArgument("inside mixed boundary",9007199254740991)));
    print(9007199254740991 == 9007199254740991.0);
    print(9007199254740992.0.equals(checkedObjectArgument("at mixed boundary",9007199254740992)));
    print(9007199254740992 == 9007199254740992.0);
    print(CheckedAliasShadow().check(9.0,2.0));
    print(display { float=12.5; });
}
