import ceylon.language { impossible=nothing }
String pick(Boolean ok) => if (ok) then "ok" else impossible;
shared void run() {
    print(pick(true));
    try {
        try { print(pick(false)); }
        finally { print("cleanup"); }
    } catch (AssertionError first) {
        try { print(pick(false)); }
        catch (AssertionError second) { print(first === second); }
    }
}
