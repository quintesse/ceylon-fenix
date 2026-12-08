import ceylon.language { Floating=Float { least=min, low=smallest, total=sum } }

class Real(Float item) => Float(item);

class CallableBase(shared Float item) {
    shared default Float apply(Float supplied) => item + supplied;
}

class CallableOverride(Float initial) extends CallableBase(initial) {
    shared actual Float apply(Float supplied) => initial - supplied;
}

shared void withFloatCallables() {
    withStandaloneFloatStreams();
    Float(Float) make = Floating;
    Float(Float) makeAlias = Real;
    print(make(checkedFloatArgument("constructor value input", -0.0)).strictlyNegative);
    print(makeAlias(-0.0).strictlyNegative);
    print(Real { item=-0.0; }.strictlyNegative);
    value aliasAdder = Real.plus;
    value aliasNegative = Real.strictlyNegative;
    print(aliasAdder(checkedFloatArgument("alias unbound receiver", 1.0))(2.0));
    print(aliasNegative(checkedFloatArgument("alias unbound property", -0.0)));
    value pairCallable = low;
    value largestCallable = Float.largest;
    print(pairCallable(checkedFloatArgument("pair callable first", 2.0), checkedFloatArgument("pair callable second", 3.0)));
    print(largestCallable(2.0, 3.0));
    value boundCallable = checkedFloatArgument("bind Float once", 3.0).plus;
    print(boundCallable(checkedFloatArgument("bound argument", 2.0)));
    print(boundCallable(3.0));
    value unboundCallable = Floating.minus;
    value appliedCallable = unboundCallable(checkedFloatArgument("unbound receiver once", 8.0));
    print(appliedCallable(3.0));
    print(appliedCallable(2.0));
    value negativeProperty = Float.strictlyNegative;
    print(negativeProperty(checkedFloatArgument("unbound property input", -0.0)));
    value integerProperty = Float.integer;
    try { print(integerProperty(infinity)); }
    catch (OverflowException e) { print("unbound property overflow"); }
    value equalityCallable = Float.equals;
    value atOne = equalityCallable(1.0);
    print(atOne(checkedObjectArgument("equality Object once", CheckedToken())));
    print(atOne(1));
    print(1.0.equals("1.0"));
    value reader = Float.parse;
    print(reader("2.75"));
    if (is ParseException failure = reader("1😀9")) { print(failure.message); }
    if (is Float parsed = reader("-0e9")) { print(parsed.strictlyNegative); }
    value sumCallable = total;
    value sumAgain = sumCallable;
    print(sumAgain(Array([1.0,2.0])));
    List<Float> indexed = Array([3.0,4.0]);
    print(sumCallable(indexed));
    value productCallable = Float.product;
    value listed = {checkedFloatArgument("callable list first", -0.0), checkedFloatArgument("callable list second", 2.0)};
    print("callable list constructed");
    print(productCallable(listed).strictlyNegative);
    value minimum = least<Nothing>;
    value maximum = Float.max<Null>;
    print(minimum(Singleton(-0.0)).strictlyNegative);
    print(maximum(empty));
    try { print(minimum(StandaloneNonemptyFloats(-infinity,true))); }
    catch (e) { print("callable native tail escaped"); }
    value receiverConstructor = CallableOverride;
    value virtualApply = CallableBase.apply;
    value virtualRead = CallableBase.item;
    CallableBase receiver = receiverConstructor(7.0);
    print(virtualApply(receiver)(2.0));
    print(virtualRead(receiver));
}
