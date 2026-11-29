# M236.19 checked Iterable indexed, paired, interpose and by

[Approved contract](../../specs/r4-checked-iterable-indexed-paired-interpose-by.md) · [M236.18 baseline](milestone-236-18-checked-iterable-predicate-streams.md#2026-11-29-closure)

## 2026-11-29 implementation

The registered runtime emits six complete checked `Iterable.ceylon` bodies
through the existing capture, cursor and typed expression lowering. Four
companion functions bind the actual receiver-explicit body entries. The
native writers for Array, String and Tuple provide the selected forwards,
including each original form of omitted and supplied interpose step. Array
also provides the original nested `ArrayIterable` and its native `skip`,
`take` and `by`. The restored String constructor distinguishes the String
copy, int-array fast path and Character iterator from the original Java
source. Staged verification checks the added bodies, class owners, native
forward operands, Array storage and JDK calls, and actual fast-path type
test. The unchanged raw export has 283 inputs.

The callable Iterable SAM is unchanged. Registered callers supply checked
descriptor evidence in a receiver-keyed lexical binding and invoke the
actual virtual member. Native receivers retain their companion descriptors.
Cursor constructors capture the required descriptors before leaving the
boundary. `getFirst` reaches the absence check only after Finished.
`getLast` invokes virtual first and then uses a fresh iterator. Indexed
and paired expose genuine Entry and Tuple values, including present nulls.
The declared pair element descriptor describes both checked positions and
each returned Tuple carries its own value-dependent descriptor.

The physical Java layout keeps the existing erased runtime signatures and
wildcards. `SequenceSpans` identifies its own first slot to resolve Java's
abstract/default inheritance conflict. The registered `BaseIterable.by`
signature now reaches the checked body, while native Array-family overrides
keep their original paths. This removes the inaccessible projected BaseIterable
stride class and shifts the anonymous names of its existing coalesced and
unary helpers. The String constructor needs a Java wildcard to admit the
existing projected Empty carrier. Tuple retains the native virtual tail path
for published sequences. Its low-level Sequential compatibility branch uses
that face's existing size and index operations.

## 2026-11-29 first review and repair

The first frozen run passed all 694 test IDs in 703.2076404 seconds. Its
1,203-input manifest was `04126b695f40cd5fb3511e591b6947e7c2add5cbe67b55fc8534774d80ecc9e2`.
Independent review reproduced lost public carriers for immutable saved indexed,
paired and interpose values and rejection of an explicit null separator. A typed
JVM observer using a separately compiled Ceylon consumer additionally reproduced
the late first failure on a plain empty SAM in both artifact layouts. First and
last both called the outer receiver after the original binding ended. The view
had retained its own descriptor.

The repair uses checked producer and declaration identity for immutable stored
views in both caller modes. The runtime union deduplicates a null separator's
descriptor and continues to carry an actual null value distinct from Finished.
Interpose endpoint refinements bind the captured evidence on the original outer
receiver before their virtual calls. Exact classfile proofs check each checked
boundary's captured receiver and operands and the two endpoint field routes.
The focused cases cover an empty nullable SAM, a lying nonempty SAM and genuine
outer endpoint overrides. A direct optional paired endpoint narrows to the native
Tuple, then reads its nullable position. Prior private finite stream folding
and mapped/filter traversal keep their established representation.

## 2026-11-29 round two validation

The frozen manifest at baseline `57304e767f9e40b3f79bd892220ed11f7c85bb23`
covers 1,203 inputs and has SHA-256
`3c304af4633a89a56022b6b556f37676f4c6084ea666405eb4d1d1a77e34ae6f`.
The clean offline command ran all 694 unchanged IDs, including 99 CLI,
421 JVM and 174 typechecker tests, without failures, errors or skips.
The wrapper exited zero after 704.4896053 seconds under the approved batch
timing override. CLI finished last.

The 928,108-byte archive has SHA-256
`06d61e5cc90e953f756b06255b7d0e5a1956281bdd2a6851dcc1b9ed94476c99`.
Its 75,062-byte index has SHA-256
`22aea0acb696ff99d01f02481d57afb147d80bc14df3c83662eda57fa869413d`.
The 616 indexed payloads include 521 classfiles. The 95-row view ledger
identifies six checked bodies, seven virtual boundaries, one checked supplier,
eight cursor/view owners, 41 proved invokes and 32 native source spans or
slots. Fourteen forwards and their three suppliers are included in the native
total. The shared companion has 17 authenticated provider and dispatch rows.
Compared with the rejected first export, the repaired archive changes two
classfiles and four authenticated records and retains every entry name.

Two independent exact 283-input source exports reproduced the archive and
allocation reports byte-for-byte. The relocated replay verified every indexed
payload and 162 process outcomes, including 84 strict JVM launches with 44
successful runs and 40 expected refusals. The prior ABI audit checked every
class. Of those, 487 stayed exact and 21 changed classes retained all public
and protected slots. The remaining three class names previously belonged to
the inaccessible BaseIterable anonymous helpers described above. The current
and predecessor artifacts each passed their own strict registered launches.

The ordinary and separate Ceylon witnesses transport saved indexed, paired,
interpose and stride views. Direct nullable Tuple and Entry endpoints keep
absent views distinct from present nullable positions. Java observes actual
entries and value-dependent tuples, scoped and overridden endpoints, and live
Array views after mutation. An unbounded receiver demonstrates finite ordered
prefix consumption. The String constructor retains the original invalid
code-point failures through the direct int-array and Character cursor branches.

Three matched pairs across 23 phases moved +0.3448911 seconds. The
registration test decreased 0.186 seconds in the clean run against M236.18.
The exact same selected profile and all previous test IDs remain in the
workflow. The clean run retains the cumulative linkage and inventory signals
against M229.
[Development feedback](development-feedback.md#2026-11-29-m23619-checked-iterable-views)

## 2026-11-29 closure

Independent round two approved the exact 1,203-input candidate at
`3c304af4633a89a56022b6b556f37676f4c6084ea666405eb4d1d1a77e34ae6f`.
The reviewer reproduced the saved views and explicit null separator in
both layouts. The separate probes covered guarded optional Tuple and Entry
endpoints, paired prefetch on an unbounded receiver, and empty Null, lying
Nothing and overridden outer endpoints after the original scope had closed.
The raw receiver itself retained its previous absence behavior after the
scoped call. The prior and current private fold and map/filter controls
agreed. The reviewed clean run passed 694 tests in 704.4896053 seconds under
the batch timing override. Two source builds, 84 strict launches among 162
asserted processes, the prior ABI comparison and the +0.3448911-second
matched result complete the evidence for this scope.
