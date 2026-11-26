# M226 — Link both checked Category membership defaults on native String

M226 extends the approved R4.2 collection batch from closed M225 at `c79bfb5ba6f7bb8e9aa703ca9f2ce2d0b37571a0`. An ordinary Ceylon caller compiled against the selected runtime can ask whether any character of one String occurs in another. Both Category defaults share the same native String, generated Category interface and generated companion. [Batch scope](../PLAN.md) · [M225 contract](r4-selected-string-contains-every.md)

## Source and linkage

The explicit source export at `060c4faecbcf0f334565832354683b4bb1d31e2c` supplies the checked `Category.ceylon` and `String.ceylon` declarations and the pinned JVM `String.java` bytes. Category lines 103–112 iterate the supplied elements, call the formal `contains(element)`, return true at the first match and return false on exhaustion. The existing default at lines 88–97 negates the same formal call, returns false at the first miss and returns true on exhaustion. Bind each loop input, variable, predicate target, polarity and both Boolean returns from its checked definition.

On an exact String receiver the checker resolves both inherited declarations through `Category<Object>`. Admit one exact String operand using M225's boxed character iterable convention and preserve receiver-before-argument, once-only evaluation. The application calls native static `String.containsAny(java.lang.String, ceylon.language.Iterable)`. Its original scalar bridge at native lines 1261–1266 boxes the receiver. Its original instance method at 3345–3348 uses the same adapted companion accessor as `containsEvery`. The companion opens one iterator, recognizes the runtime's canonical Finished sentinel and invokes `Category.contains(Object)` virtually on each visited element. All three source inputs retain their pinned bytes. [Checked Category source](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Category.ceylon) · [Native String source](../jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/ceylon/language/String.java)

## Acceptance

Extend the M225 relocated Ceylon witness with these observations, in order. The results are `true`, `false`, `false`.

~~~ceylon
print("A🚀BC".containsAny("Z🚀"));
print("A🚀BC".containsAny("ZY"));
print("A🚀BC".containsAny(""));
~~~

Extend the separately compiled Java observer with one guarded iterable containing a miss followed by a matching boxed substring. Its next read throws. Observe true, one open and exactly two reads. Retain M225's guarded early failure, exhaustion cases, defining-origin checks and disjoint application/runtime class ownership. Inspect the application bridge, native delegation and the companion's virtual callback for each method on its own bytecode path.

Build the runtime and deterministic selection report together. Retain the 20 earlier emitted declarations and attribute the newly emitted default to its checked source and JVM descriptor. Record its inherited slot, checked callback site and native bridge ranges in the existing records. Verify the class and record fingerprints, and preserve the current failure behavior for invalid pins, tampered payloads and unsupported application operands. On a fresh output path the latter produces a located diagnostic and leaves the application unpublished.

This increment covers the two Category membership defaults on the selected String runtime and the existing exact String operand convention. Array storage and sequence materialization follow at the M227 checkpoint. Whole-library linkage, inventory reconciliation and complete-artifact replay remain open. [Implementation handoff](r4-selected-string-contains-any-handoff.md)
