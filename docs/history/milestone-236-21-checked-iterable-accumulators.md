# M236.21 checked Iterable fold, scan and max

[Contract](../../specs/r4-checked-iterable-accumulators.md)

The baseline is the reviewed M236.20 commit `0be2fa44f88ed6b6bbb99c1b0eaa346f20762f52`
and its 627-entry, 531-class registered archive. The approved increment
retains eight original native instance forwards and three original static
String entries around the complete checked fold, scan and max bodies.

## Native Tuple tail boundary

`javac --release 25` against the approved archive fails on the exact original
`rest.getEmpty()` and `rest.max(f)` spellings. The published Sequential
interface supplies size and rest through List. Its List.iterator is available,
but the two needed inherited slots are absent. The public Tuple constructor
accepts an independent Sequential tail which need not be a runtime Iterable.
The strict baseline probe reaches the tail's size and then fails reification
in `Tuple.computeType()` with `Expected Tuple or Empty descriptor` when it
opens the tuple cursor. The exact Java sources and diagnostic are under
`build/m236-21/probe`.

Native Tuple.max needs a Sequential absence and virtual max bridge and
actual separate-tail descriptor support. Both defaults would also need to
coexist with the current owners that implement Iterable and Sequential.
The scoped product leaves the native body open and reports a located
unsupported call on a checked Tuple, including a refusal when virtual
dispatch through Iterable encounters a Tuple at runtime. Tuple fold and
scan retain their original independently verified native forwarding spans.

## Implementation

Fold and max use the checked stream statement lowerer, exact callback operand
types and the original source control flow. Max tests the genuine larger
case, preserves object identity on a tie, and checks exact absence only after
an initial Finished. The pinned String and Array methods dispatch through
their original Iterable companion accessors.

Scan uses the shared checked captured producer lowerer for its view, cursor,
initial and partial state, and authored getters and string. Its generated Java
carrier shares the existing BaseIterable projection and carries the checked
`Nothing` absence in its runtime descriptor. Ordinary and separate Ceylon
callbacks retain registered nullable scalar boxes through the public Callable
slot. A demonstrably application-private fold uses the predecessor carrier.

## 2026-11-29 round one validation

The 1,215 frozen inputs at `0be2fa44f88ed6b6bbb99c1b0eaa346f20762f52`
have manifest SHA-256
`68d180f561b5adc12f8594e10976f0d857de9abbc38e96c98416e45cf6893e17`.
The four focused CLI cases passed, including both registered layouts for the
ordinary and separate callers. The clean wrapper exited zero in 699.0742896
seconds under the batch timing override. All 28 tasks ran and CLI finished
last. The 694 test IDs match the predecessor with 99 CLI, 421 JVM and 174
typechecker passes.

The clean wrapper moved +1.1849670 seconds against M236.20. Registered
linkage moved from 101.937 to 102.643 seconds and selected linkage from
28.819 to 29.241 seconds. The other 97 CLI cases moved from 545.611 to
545.695 summed JUnit seconds. There are no immediate growth flags. The
M229 comparison reports +129.8825077 seconds, with the inherited registered
and selected linkage, inventory and collision flags. Exact inputs, XML and
timing comparisons are under `build/m236-21/completion`.

## Independent round one findings and repairs

Round one requested three changes on the frozen candidate. A widened
`Iterable<Integer,Null>` view of a reified `Iterable<Integer,Nothing>`
lost its actual absence inside max. Inline comparators returning the
`equal` singleton failed to cross the admitted Comparison callback slot.
Ordinary helpers with checked functional parameters also passed an actual
lambda through the private scalar representation.

Max now checks the actual receiver's reified or provided absence when the
first pull returns Finished. The checked argument is the fallback for a
receiver with no such evidence. Inline Comparison case descriptors bind to
the canonical Comparison carrier. The callable demand follows checked
parameter-to-argument edges and immutable aliases, and forwarding can keep
the actual Callable when its checked subtype and public return box agree.
The scoped native Tuple.max refusal and prior private fold behavior remain.

## 2026-11-29 round two validation

The 1,215 frozen inputs at `0be2fa44f88ed6b6bbb99c1b0eaa346f20762f52`
have manifest SHA-256
`0c55ced6c5ea9ca703d0b2a238698213149b5bca06d25d507d1f5c2449556251`.
All four focused CLI cases passed. Replays of the exact round-one fixtures
exercise both strict layouts, both caller modes, actual reified Nothing,
inline Comparison constants, and the forwarded fold and nullable scan.
The maintained observer also checks an explicit receiver absence override,
the qualified ordinary helper path and the existing private fold.

The clean offline wrapper exited zero in 703.6969816 seconds under the
batch timing override. All 28 tasks ran and CLI finished last. The same
694 test IDs passed, with 99 CLI, 421 JVM and 174 typechecker cases.
The wrapper moved +5.8076590 seconds against M236.20 and +4.6226920
seconds against round one. The registered case moved from 101.937 to
102.691 seconds against M236.20, and from 102.643 in round one. Selected
linkage moved from 28.819 to 29.086. The other 97 CLI cases moved from
545.611 to 550.785 summed JUnit seconds and the unchanged JVM group moved
from 1,025.993 to 1,019.430. The immediate screen opened no new growth
finding. The cumulative M229 wrapper delta is +134.5051997 seconds, with
the inherited registered and selected linkage, inventory and collision
screens. Raw inputs, XML and timings are in `build/m236-21/round-2/completion`.

The independent probes passed the repaired ordinary and separate routes,
qualified and multi-hop forwarding, static String behavior, nullable String
result transitions and descriptors, and the retained private fold. The
review also replayed the concrete Tuple limitation. A bound immutable callback
used by both a private finite `source.fold(0, step)` and a registered native
`array.fold(0, step)` remains a scoped restriction. The combined program
exits 1 at `SharedCallback.ceylon:5:11` with `Unsupported value carrier for
scalar consumption`. Its registered use selects the public Callable, and the
private fold requires the application's own callable signature. Isolated
private and registered controls pass. The independent fixture and command
results are in `m236-21-r2-review-i8bhufeq` under the reviewer's temporary
directory.


Both isolated builds used 283 exact source files. They produced identical
registered archives with 630 authenticated payloads and 533 classes.
The archive SHA-256 is
`6168f6fabd2137aa58977616187cdaf4f5108a2caf93d0bc5d07d6de8a337815`.
The 76,651-byte index hash is
`6f19121e3b36aad5e71f96bb24cef7edc7c19b1274d7c6ea84968dbc44945d4a`.
Both builds produced identical allocation inventories. Their first-missing
reports also retained the exact predecessor bytes. The new accumulator ledger records 73 facts.
The verified Iterable companion routes increased from 21 to 24. The two
new scan classes account for the increase from 531 to 533 classes, and
497 predecessor classes stayed byte-identical. The 34 changed classes
preserved their predecessor public and protected member slots.

The assembled replay ran 184 commands, including 94 strict JVM launches.
New and earlier ordinary, separate and typed Java witnesses passed in
relocated authenticated JAR and expanded-directory registrations. Tampered
class, ledger and raw input cases continued to fail at their expected
boundaries. The replay initially stopped on the earlier expected refusal
of `MixedFinitePredicate.ceylon`. The corrected harness checks that
refusal against the predecessor and requires the exact current output
`3` followed by `5` in both layouts. Existing verified subprocesses and
dual archives were reused. The record preserves the initial stopped replay
and the complete corrected commands under `build/m236-21/round-2`.


Three interleaved pairs across 23 matched phases moved from 55.7498401 to
56.1448111 seconds in summed medians, a +0.3949710-second difference.
Registered and selected source production moved +0.1221629 and +0.0526833.
The ordinary checked caller and separate Ceylon caller compilation moved
+0.1851380 and +0.3480572, where the accumulator paths and regressions add
work. Typed Java compilation moved +0.0107189. Strict typed JAR and directory
launches moved -0.0059965 and -0.0015542, and the two-loader witness moved
-0.0005964. The matched increases concentrate in source production and
caller compilation. The clean wrapper also shows +5.174 summed JUnit
seconds across the 97 other CLI cases. All raw phase samples and the
comparison are under `build/m236-21/round-2/matched phases`.


## 2026-11-29 closure

Independent round two approved all 1,215 inputs at
`0be2fa44f88ed6b6bbb99c1b0eaa346f20762f52` with manifest SHA-256
`0c55ced6c5ea9ca703d0b2a238698213149b5bca06d25d507d1f5c2449556251`.
Review confirmed actual absence precedence in widened max, inline Comparison
constants, ordinary multi-hop callback forwarding, nullable scan transitions,
and prior private fold. The working tree and index matched the approved inputs
before closure.

The clean suite passed all 694 tests in 703.6969816 seconds under the batch
timing override. Both source builds reproduced 630 authenticated payloads and
533 classes. The 184-command record includes 94 strict launches. The matched
phase sum moved +0.3949710 seconds. Native Tuple.max remains open pending the
separate-tail hierarchy and descriptor work. Sharing one immutable callback
between an ordinary private fold and a registered native fold retains the
located carrier diagnostic documented above. M236.22 takes up distinct, group
and tabulate. M239, M240 and R4.2 remain open.
