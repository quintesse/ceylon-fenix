# M167 single Destroyable resource

A JVM application can use one resource in a `try` statement. The
resource is a direct positional construction of an admitted concrete
nongeneric source class satisfying the original `Destroyable`
interface. The statement may use the construction directly or bind
it to an immutable local visible in the protected block.

~~~ceylon
class Lease(shared String name) satisfies Destroyable {
    shared actual void destroy(Throwable? error) {
        if (exists error) { print("failed " + name); }
        else { print("closed " + name); }
    }
}

String use() {
    try (lease = Lease("example")) {
        return lease.name;
    }
}
~~~

Evaluate constructor arguments and initialize the resource once.
If either step fails, skip the protected block and the resource's
cleanup. Otherwise, call the checked `destroy(Throwable?)` slot
once when the block completes, returns, transfers control to an
enclosing loop, or throws. Pass null for normal completion and
control transfers. Pass the original primary failure on unwind.

If cleanup alone fails, propagate its failure. If the body and
cleanup fail, propagate the primary and attach a distinct cleanup
failure as suppressed. A cleanup rethrow of the primary instance
leaves its suppression list unchanged. The compiler uses private
JVM Throwable locals and rethrows the caught object directly.

User catch and finally clauses enclose acquisition, the body and
resource cleanup. A user catch observes the resulting failure after
resource cleanup, and its finally runs afterward. Existing explicit
control restrictions within a user finally still apply.

Multiple resources, Obtainable lifetimes, Java AutoCloseable
resources, factory calls and saved resource values remain outside
this boundary.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-167-single-destroyable-resource.md)
