# M165 multiple exact catches

A JVM application can attach two explicit, distinct catch clauses to
one plain `try`. The admitted checked types are
`ceylon.language::OverflowException` and
`ceylon.language::AssertionError`, in either source order. Import aliases
of these existing declarations can name the types. The optional
`finally` block follows the protected block and both handlers.

~~~ceylon
void recover(Boolean overflow) {
    try {
        if (overflow) { throw OverflowException("too large"); }
        throw AssertionError("invalid");
    } catch (OverflowException error) {
        print("overflow");
    } catch (AssertionError error) {
        print("assertion");
    } finally {
        print("cleanup");
    }
}
~~~

Only the protected block's failure selects a handler. The handler
receives the original instance and can rethrow it. A throw from one
handler bypasses the other handler. A nonmatching failure also
propagates. Cleanup runs once as control leaves the protected block
or the selected handler.

An explicit throw within a `finally` may be handled by a nested
`try` inside that cleanup. Both exact catch types are available
when lowering that nested protected block. In each handler the
enclosing cleanup's prior catch coverage applies, so the handler
cannot explicitly throw out of the cleanup on the basis of its
sibling's type. Existing return, break and continue restrictions
within cleanup stay in force.

The checker diagnoses duplicate catches and retains its warning
about catching `AssertionError`. Broad throwable types, inferred
bindings, union catch types and resources still receive located
unsupported diagnostics before publication. The existing exact
carrier signatures and embedded or explicitly supplied runtime
owners serve both handlers.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-165-multiple-exact-catches.md)
