import ceylon.language { Resource = Usable, LeaseProtocol = Destroyable, LockProtocol = Obtainable, Failure = Throwable }
Failure widen(Failure failure) => failure;
Failure? optional(Failure? failure) => failure;
void report(String action, Failure? error) {
    print(action);
    if (exists primary = error) {
        print(widen(primary) === primary);
        if (exists cause = primary.cause) { print("cause"); }
        else { print("no cause"); }
    } else { print("normal"); }
}
class Lease() satisfies LeaseProtocol {
    shared actual void destroy(Failure? error) { report("destroy", error); }
}
class Lock() satisfies LockProtocol {
    shared actual void obtain() { print("obtain"); }
    shared actual void release(Failure? error) { report("release", error); }
}
void roundTrip(Failure? error, Failure expected) {
    if (exists received = optional(error)) { print(received === expected); }
}
void accept(Resource resource) {}
void dispatch(LeaseProtocol lease, LockProtocol lock, Failure? overflow, Failure? assertion) {
    accept(lease);
    accept(lock);
    lease.destroy(null);
    lease.destroy(overflow);
    lock.obtain();
    lock.release(null);
    lock.release(assertion);
}
shared Boolean hasCause(Failure error, Failure expected) {
    if (exists cause = error.cause) { return cause === expected; }
    return false;
}
shared void run() {
    value overflow = OverflowException("overflow");
    value assertion = AssertionError("assertion");
    print(widen(overflow) === overflow);
    print(widen(assertion) === assertion);
    roundTrip(overflow, overflow);
    roundTrip(assertion, assertion);
    dispatch(Lease(), Lock(), optional(overflow), optional(assertion));
}
