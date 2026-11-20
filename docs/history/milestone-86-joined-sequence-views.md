# M86 views over saved sequence joins

## 2026-11-20 implementation and focused validation

Implemented the [approved M86 scope](../../specs/jvm-joined-sequence-slicing-proposal.md#m86--traverse-and-materialize-views-of-a-saved-join)
from M85 commit `ae154d007e5ac83e7cf3dff6dc473d683f4bb990`.

- The checker verifies that JoinedSequence inherits the original
  two-ended sublist and reversal implementations and binds the separate
  checked Empty refinements. The source models retain the nonempty and
  possible-Empty return types.
- The JVM supports these views through immutable locals, nonempty guards
  and direct typed helpers. The probe verifies clipping, exact owner and
  Empty identity, reverse of a Reverse, a nullable element at the seam,
  indexed reads, repeat traversal and fresh cursors. It runs a nested
  join and verifies that construction defers element reads.
- Receiver and bounds execute once in order. A failed first bound
  propagates and suppresses the second. Inverted bounds return Empty
  without consulting the operand size.
- The private view carrier selects the native List copy at a proven
  Array constructor site. The probe records size before cursor opening,
  exact pulls at positive and zero lengths, and overflow before opening
  a cursor for lengths outside signed int range. A mixed typed helper
  also receives an ordinary ArraySequence. The probe verifies that the
  ordinary Iterable path takes no size and reads the terminal sentinel.
- The rejection family checks separate located diagnostics for retaining
  a sublist method, mutable view storage, a joined span through reversal
  and Array copies outside the admitted view domain. The compiler's
  emission and publication callbacks remain unvisited for these cases.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.joinedSequenceViews*' :jvm:test --tests '*StreamCompilerTest.joinedSequence*' --tests '*StreamCompilerTest.unsupportedReverseUses*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
python build/m86/provenance.py
~~~

The final focused wrapper exited 0 in 22 seconds as reported by Gradle.
The existing composition fixture adds the outputs `3`, `2` and `0` on
separate lines. Its embedded and explicitly linked class-directory and
JAR launches matched the oracle with empty stderr and exit 0 under
`--limit-modules java.base`. The source map identifies the inherited
sublist branch, reversal identity, the two cursor entry points and the
Array copy adapter.

Ten original Ceylon sources matched the pinned Git blobs, bootstrap
resources and staged checker JAR. The native Array comparison pinned the
checked conversion, iterator and loop anchors. The provenance comparison
was the only command that read the sibling checkout.
[Original bodies and native adaptation](../../IMPORTS.md#m86-views-over-saved-sequence-joins)


## 2026-11-20 frozen candidate and completion

The timed offline wrapper exited 0 in **554.4371859 seconds**. All
**477 tests** passed across the three freshly executed test tasks, with
zero failures, errors or skips. Both 524-input manifests match SHA-256
`8e524905a24e525fc1fadfa5e4377da2cbf9f5476b60845af0461136a3f84aa6`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m86-offline-completion)


The separate public CLI reproduction matched the 39-line stdout oracle
byte for byte in all four launch forms, including the final line ending.
Stderr was empty. A retained sublist, a span through reversal and a
String bound each exited 1 with a located diagnostic and produced no
application. The raw streams, source maps, disassembly and package and
rejection results are in `build/m86/`.

~~~powershell
pwsh -NoProfile -File build/m86/package.ps1 *> build/m86/package.log
python build/m86/package-results.py
pwsh -NoProfile -File build/m86/rejection.ps1
~~~


## 2026-11-20 independent review, round 1

**CHANGES REQUIRED.** Double reversal restored the physical joined owner
but the use proof still admitted its result into Array construction.
The reviewer reproduced the escape both as `Array(xs.reversed.reversed)`
and through a saved Reverse and typed helpers. The first-round public
reproductions are in `build/m86-review1/`.

## 2026-11-20 review correction

The use proof tracks a Reverse over a joined result through immutable
locals and typed helpers. Another reversal restores the original joined
provenance. A sublist and both orientations of that sublist remain
eligible for the bounded List copy. The corrected focused suite passed
in 25 seconds. It exercises the rejected direct and helper forms, valid
double-reversal traversal, double-reversed sublist copies, and the
ordinary and view callers of the shared Array helper.


## 2026-11-20 review-corrected frozen candidate and completion

The timed offline wrapper exited 0 in **547.0903954 seconds**. All
**477 tests** passed across the three freshly executed test tasks, with
zero failures, errors or skips. Both 524-input manifests match SHA-256
`1556290070851a6434130ed265dd0627eac69e2f9e312608fbdf230d8a86cd78`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m86-review-corrected-offline-completion)


The public CLI replay rejected both first-round escapes at the use site
with exit 1 and no application. The positive controls ran under
`--limit-modules java.base` with empty stderr and exit 0. Double reversal
traversed `1`, `2`, `3`, `4`. Array construction from a double-reversed
sublist printed `2`, `3`. Array construction from a sublist of a reversed
join printed `3`, `2`. The streams and result summary are in
`build/m86/round2/`.

~~~powershell
pwsh -NoProfile -File build/m86/round2/reviewer-probes.ps1
~~~


## 2026-11-20 independent review, round 2

**APPROVED.** The reviewer matched all 524 live inputs against the frozen
manifest and confirmed the 477 fresh results and 547.0903954-second
wrapper time. Independent CLI probes rejected the direct, typed-helper
and mixed-helper copies of a restored join with located diagnostics.
The positive probes checked restored traversal, double-reversed
sublist copying, reversing a restored join again, and an ordinary
ArraySequence caller of the shared copy helper. The review sources and
raw streams are in `build/m86-review2-6ca7ed71/`.

## 2026-11-20 milestone closure

Closed M86 under the user's M86–M88 batch authorization after independent
round-two approval. The working tree, staged index and committed tree
match the inventory and bytes of all 524 reviewed code, build, test and
fixture inputs. Verification records are in `build/m86/round2/closure/`.
[Timed completion](development-feedback.md#2026-11-20-m86-review-corrected-offline-completion)
