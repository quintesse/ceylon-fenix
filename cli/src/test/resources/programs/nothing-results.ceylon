Nothing fail(String label, AssertionError problem) {
    print(label);
    throw problem;
}
String choose(Boolean ok, AssertionError problem) =>
    if (ok) then "ok" else fail("fail", problem);
String mark(String text) { print(text); return text; }
String argumentLabel() { print("own argument"); return "fail"; }
void accept(String a, String b, String c) { print("BAD callee"); }
Integer integerResult(AssertionError problem) { return fail("fail", problem); }
Boolean booleanResult(AssertionError problem) => fail("fail", problem);
String stringResult(AssertionError problem) => fail("fail", problem);
class Payload() {}
Payload choosePayload(Boolean ok, Payload payload, AssertionError problem) =>
    if (ok) then payload else fail("fail", problem);
shared void run() {
    value problem = AssertionError("bad");
    print(choose(true, problem));
    try {
        try {
            accept(mark("left"), choose(false, problem), mark("BAD right"));
        } finally { print("cleanup"); }
    } catch (AssertionError e) { print(e === problem); }
    try {
        accept(mark("direct left"), fail(argumentLabel(), problem), mark("BAD right"));
    } catch (AssertionError e) { print(e === problem); }
    try { print(integerResult(problem)); }
    catch (AssertionError e) { print(e === problem); }
    try { print(booleanResult(problem)); }
    catch (AssertionError e) { print(e === problem); }
    try { print(stringResult(problem)); }
    catch (AssertionError e) { print(e === problem); }
    try {
        value absent = mark(fail("local argument", problem));
        print(absent);
    } catch (AssertionError e) { print(e === problem); }
    value payload = Payload();
    print(choosePayload(true, payload, problem) === payload);
    try { print(choosePayload(false, payload, problem) === payload); }
    catch (AssertionError e) { print(e === problem); }
}
