import demo { OrderedResourceProbe }

String reason(Throwable? failure) {
    if (exists failure) { return "failure"; }
    return "normal";
}

class Lease(shared String label, Boolean failsAcquisition, Boolean failsCleanup) satisfies Destroyable {
    print("acquire " + label);
    if (failsAcquisition) { throw OverflowException("constructor"); }
    shared actual void destroy(Throwable? error) {
        print("destroy " + label + " " + reason(error));
        if (failsCleanup) { OrderedResourceProbe.failDestroy(); }
    }
}

class Lock(Boolean failsObtain, Boolean failsRelease) satisfies Obtainable {
    shared actual void obtain() {
        print("obtain");
        if (failsObtain) { throw AssertionError("obtain"); }
    }
    shared actual void release(Throwable? error) {
        print("release " + reason(error));
        if (failsRelease) { OrderedResourceProbe.failRelease(); }
    }
}

Lock lockFor(String tag, Boolean fail) { print("read " + tag); return Lock(fail, false); }
String failedName() { print("argument failed"); throw OverflowException("argument"); }

String result() {
    try (first = Lease("first", false, false),
         second = Lease(first.label + " second", false, false),
         lockFor(second.label, false)) {
        print("return body");
        return second.label;
    }
}

void observeSuppression(Boolean fail) {
    Obtainable lock = Lock(false, true);
    try (Lease("old", false, true), Lease("new", false, false), lock) {
        print("suppression body");
        if (fail) { OrderedResourceProbe.failPrimary(); }
    }
}

shared void run() {
    print(result());
    try (Lease("outer", false, false), Lease("failed constructor", true, false)) { print("BAD"); }
    catch (OverflowException error) { print("constructor caught"); }
    finally { print("constructor finally"); }
    try (Lease("argument outer", false, false),
         Lease(if (true) then failedName() else "BAD", false, false)) { print("BAD"); }
    catch (OverflowException error) { print("argument caught"); }
    try (Lease("left", false, false), Lease("right", false, false), lockFor("right", true)) { print("BAD"); }
    catch (AssertionError error) { print("obtain caught"); }
    finally { print("obtain finally"); }
}
