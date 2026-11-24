# M168 single Obtainable resource

A JVM application can use one source `Obtainable` in a `try` statement.
The expression has the exact checked original `Obtainable` type or an
admitted concrete nongeneric source class satisfying it. The expression
can read a saved object, call an admitted helper, or construct a source
object. An optional immutable binding is visible inside the protected
block.

~~~ceylon
void useTwice(Obtainable lock) {
    try (lock) { print("first"); }
    try (lock) { print("second"); }
}
~~~

Evaluate the resource expression once and save its reference. Call the
verified original `obtain()` slot on that reference before entering
the protected block. If evaluation or `obtain()` fails, skip both the
body and that resource's release.

After a successful obtain, call the verified original
`release(Throwable?)` slot once on the same reference. Pass null on
normal completion or control transfer and the original primary failure
on unwind. Release shares the [M167 cleanup rules](167-single-destroyable-resource.md),
including suppression, self-suppression prevention and user catch and
finally ordering. A saved Obtainable can participate in successive
lifetimes without reconstruction.

The established single Destroyable form still requires direct positional
source construction. Union and intersection resource types, mixed or
multiple resources and Java AutoCloseable resources remain outside this
boundary.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-168-single-obtainable-resource.md)
