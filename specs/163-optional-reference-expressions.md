# M163 optional reference expressions

The JVM application compiler accepts an `if` expression whose checked
result is optional and whose present type is one concrete nongeneric
source class. Each arm carries null, that exact source class or that
same optional source class. It uses the existing condition admission
and executes only the chosen arm. The optional result uses the same JVM
reference type as the present value.

`optional else fallback` accepts the same optional source-class carrier
on the left and returns its exact present type. The fallback has that
exact checked type and carrier or is a direct, already admitted
`Nothing` operation in that concrete source-class value position.
Lowering saves the left operand once. A presence check permits the
present arm to return that saved reference. The absent arm evaluates the
fallback once, and an abrupt fallback propagates its failure. Both
normal paths preserve object identity.

For example, `find(Boolean flag, Label item)` can return
`if (flag) then item else null` as `Label?`. A typed helper can return
`find(flag, item) else makeFallback()` as `Label` and use it as a
receiver or argument. Reversing the null and reference arms and nesting
optional expressions preserve the same rules.

The added admission covers exact optional joins and exact default
results. Other reference joins, optional fallback results, wider
default results, and `then` on source references retain their existing
admission rules and located diagnostics. No new runtime owner or
reference representation is required.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-163-optional-reference-expressions.md)
