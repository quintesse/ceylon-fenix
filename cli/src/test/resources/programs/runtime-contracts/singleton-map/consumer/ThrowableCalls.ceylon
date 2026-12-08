shared class ThrowableCalls() {
    shared Exception make(Throwable cause) => Exception { cause=cause; };
    shared AssertionError assertion(String text, Throwable? cause) => AssertionError(text, cause);
    shared Throwable recover(Throwable input) {
        try { throw input; }
        catch (Throwable result) { return result; }
    }
    shared Exception recoverExact(Exception input) {
        try { throw input; }
        catch (Exception result) { return result; }
    }
    shared void writeTrace(Throwable error, void write(String text)) {
        value saved = write;
        printStackTrace { write=saved; exception=error; };
    }
    shared void defaultTrace(Throwable error) => printStackTrace(error);
    shared Throwable[] suppressed(Throwable input) => input.suppressed;
    shared Throwable[] addAndRead(Throwable primary, Throwable side) {
        primary.addSuppressed(side);
        return primary.suppressed;
    }
    shared Throwable? cause(Throwable input) => input.cause;
    shared String message(Throwable input) => input.message;
}
