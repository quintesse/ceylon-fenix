import demo { ResourceProbe }

class Lease(shared String label, Integer mode) satisfies Destroyable {
    print("acquire " + label);
    if (mode == 3) { ResourceProbe.failPrimary(); }
    shared actual void destroy(Throwable? error) {
        if (exists failure = error) {
            print("destroy " + label + " failure");
            if (exists cause = failure.cause) { print("has cause"); }
        } else {
            print("destroy " + label + " normal");
        }
        if (mode == 1) { ResourceProbe.failCleanup(); }
        if (mode == 2) { ResourceProbe.failPrimary(); }
    }
}

String mark(String label) { print("argument " + label); return label; }
String failedArgument() { print("argument failed"); throw OverflowException("argument"); }
String returning() {
    try (lease = Lease("return", 0)) { return lease.label; }
}

void observeFailure(Integer mode, Boolean fails) {
    try (Lease("probe", mode)) {
        print("body");
        if (fails) { ResourceProbe.failPrimary(); }
    }
}

shared void run() {
    try (lease = Lease(mark("fallthrough"), 0)) { print(lease.label); }
    print(returning());
    for (index in 0..2) {
        try (Lease("loop " + index.string, 0)) {
            if (index == 0) { continue; }
            break;
        }
    }
    print("after loop");
    try (Destroyable lease = Lease("handler", 0)) {
        throw OverflowException("body");
    } catch (OverflowException failure) { print("user catch"); }
    finally { print("user finally"); }
    try (lease = Lease("constructor failure", 3)) { print("BAD"); }
    catch (OverflowException failure) { print("constructor caught"); }
    finally { print("constructor finally"); }
    try (lease = Lease(if (true) then failedArgument() else "BAD", 0)) { print("BAD"); }
    catch (OverflowException failure) { print("argument caught"); }
    finally { print("argument finally"); }
}
