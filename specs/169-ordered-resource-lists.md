# M169 ordered resource lists

A JVM application can list multiple resources in one `try`.
The list contains direct positional constructions of admitted
source Destroyables, followed by at most one Obtainable in the
final position. The final expression follows the
[M168 Obtainable rules](168-single-obtainable-resource.md).
Existing single-resource forms remain available.

~~~ceylon
String use(Obtainable lock) {
    try (first = Lease("first"), second = Lease(first.name), lock) {
        return second.name;
    }
}
~~~

Each expression evaluates once, from left to right. An immutable
resource binding is available to later initializers and to the
protected block. Each successful Destroyable construction protects
the rest of the list. The final Obtainable protects only the body
and does so after its `obtain()` returns successfully.

Cleanup runs from right to left for exactly the successfully acquired
resources. A failed later construction or obtain skips the body and
that resource's cleanup and still cleans up the earlier resources.
Return and loop transfer follow the same reverse cleanup order.
User catch and finally enclose all acquisition and cleanup.

The original primary failure propagates. Distinct cleanup failures
attach to it in cleanup order and a rethrow of the same primary
skips self-suppression. If cleanup is the first failure, it becomes
the primary for the remaining earlier resources.

The final-position rule keeps the pinned execution specification's
expression-before-obtain ordering aligned with the pinned JVM
compiler's ordered acquisition for these lists. A nonfinal or second
Obtainable is diagnosed, including through an import alias of the
original interface. Wider lists, Java AutoCloseable resources and
union resource carriers remain outside this boundary.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-169-ordered-resource-lists.md)
