import ceylon.language { Float { least=min } }
class FalseNonempty() satisfies Iterable<Float,Nothing> {
    shared actual Iterator<Float> iterator() {
        print("false nonempty cursor");
        return FalseNonemptyCursor();
    }
}
class FalseNonemptyCursor() satisfies Iterator<Float> {
    shared actual Float|Finished next() {
        print("false nonempty finished");
        return finished;
    }
}
Float|A minimumForAbsent<A>(Iterable<Float,A> input) given A satisfies Null => least<A>(input);
Float|A forwardedMinimum<A>(Iterable<Float,A> input) given A satisfies Null => minimumForAbsent(input);
Float|A keepAbsentFloat<A>(Float|A input) given A satisfies Null => input;
Float|A keepForwardedMinimum<A>(Iterable<Float,A> input) given A satisfies Null => keepAbsentFloat<A>(forwardedMinimum(input));
Float|A discardMinimumForAbsent<A>(Iterable<Float,A> input) given A satisfies Null {
    least(input);
    print("after discarded minimum");
    return -0.0;
}
shared void withReifiedFloatAbsence() {
    withFormatterCallables();
    value producer=FalseNonempty();
    try { discardMinimumForAbsent<Nothing>(producer); print("unreachable result"); }
    catch (AssertionError failure) { print("false nonempty asserted"); }
    print(forwardedMinimum<Null>(producer));
    print(discardMinimumForAbsent<Null>(producer));
    value f=least;
    print(f<Null>(empty));
    print(f(Singleton(-0.0)).strictlyNegative);
    print(f<Nothing>(Singleton(3.0)));
    print(keepAbsentFloat<Null>(null));
    print(keepForwardedMinimum(Singleton(4.25)));
    print(forwardedMinimum(empty));
    value highest = Float.max;
    print(highest(Singleton(2.25)));
    print(highest<Null>(empty));
    try { print(keepForwardedMinimum(StandaloneNonemptyFloats(-infinity,true))); }
    catch (e) { print("open minimum reached throwing tail"); }
    value array=Array({2.0, 1.0});
    List<Float> list=array;
    print(keepForwardedMinimum(list));
    array.set(1,-0.0);
    print(keepForwardedMinimum(list));
}
