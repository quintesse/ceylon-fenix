# M166 Throwable transport and resource protocols

JVM applications can pass the two existing exact failure types through
checked `Throwable` and `Throwable?` boundaries. Ordinary typed
parameters, results and locals use the private JVM reference carrier
`java.lang.Throwable`. Passing the value preserves its identity.
A positive `exists` guard narrows a nullable value to its present
type. A direct read of the original `Throwable.cause` returns
`Throwable?` using the JVM cause of the same instance.

The exact checked types of the two existing catch bindings and
explicit throw operands retain their own JVM carriers. The
broader transport does not admit a catch or explicit throw of
general `Throwable`.

Applications can satisfy the original `Destroyable` and `Obtainable`
interfaces in admitted source classes. Demand for one original
resource protocol selects all three unchanged source interfaces,
including their common enumerated supertype `Usable`. The emitted
interfaces belong to the application and preserve its checked slots.
Calls through those interfaces dispatch to the source implementations.
The cleanup slots take a nullable Throwable carrier, and `obtain`
takes no parameters.

~~~ceylon
class Lease() satisfies Destroyable {
    shared actual void destroy(Throwable? error) {
        if (exists failure = error) {
            if (exists cause = failure.cause) { print("caused"); }
        } else { print("normal"); }
    }
}

void closeLease(Destroyable lease, Throwable? error) {
    lease.destroy(error);
}
~~~

Bootstrap verifies the four original source resources and the checked
declarations, case membership, protocol ancestry and formal slot
signatures. Embedded applications use their existing native failure
owners. Applications using the verified ordering runtime use that
runtime's owners. Both keep the resource interfaces private to the
application and use the platform `java.lang.Throwable`, with no
new Throwable class or public artifact ABI.

Resource syntax, arbitrary exception types, broad catch and throw,
general Throwable construction, Throwable-typed stored object state,
Java exception interop, and Throwable members other than `cause`
remain outside this boundary.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-166-throwable-transport-and-resource-protocols.md)
