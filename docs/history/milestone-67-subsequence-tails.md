# M67: original Subsequence tails

M67 starts at closed M66 `1790f2270c4d0ca53527ea6bf03def895605a76d`
under the [approved batch and owner checkpoint](../../specs/jvm-sequence-views-range-tuple-proposal.md).

The JVM compiler selects the checked original Sequence and Empty tail
refinements and the seven original Subsequence overrides. A private
Subsequence stores the outer owner, the inclusive bounds and the outer
element nullability. It runs the checked constructor condition in source
order. Nested tails keep the same original outer owner. Iterator creation
runs the original virtual `outer.take(to+1).skip(from).iterator()` expression.
The inherited Sequence default returns the same view from `sequence()`.

The private nonempty carrier covers ArraySequence and Subsequence for
`nonempty` and same-element sequence type tests. Existing storage-specific
assertions still recognize ArraySequence. A separate private interface
holds the abstract slice and sort slots implemented by ArraySequence
and Empty. The compiler proves the uses of each tail before publication.
The proof follows immutable sequence aliases and type guards, and
correlates a direct top-level helper's argument with the return from that
call. Getter reads, indexing, direct iterator calls, loop traversal and
further tails are admitted. The proof rejects unresolved transfers through
mutable bindings, fields, callbacks, retained calls, widened producer
types and unadmitted operations. For example, the same typed relay can
pass a materialized sequence to sort and a Subsequence to traversal in
one program.

Provenance records eleven newly executed original member bodies and the
constructor assertion. There are zero Ceylon-source or native code
adaptations. [Source provenance](../../IMPORTS.md#m67-original-subsequence-tails)

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedSubsequenceUsesPublishNoApplication' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The focused wrapper exited 0 in 80.9338698 seconds with 26 checker,
two JVM and one CLI passes. The first focused attempt exposed a checker
test cast that used a method declaration for the original iterator
shortcut. The corrected test checks the shortcut and confirms the
original virtual take, skip and iterator declaration identities.

The shared fixture's class-directory and executable JAR launches match
the 1,797-line oracle. The nullable view traverses null and 3, replays
after `sequence()`, and leaves the original sequence intact. The same
program sorts the materialized input through the same typed relay.
Additional observations cover size, first and last including null,
indexed boundaries including the signed Integer maximum, logical
nonempty and exact sequence guards, nested views, exhaustion and
independent cursors. Reflection confirms original-owner capture,
`sequence()` identity, both forms of singleton-to-Empty identity,
and the original element assertions on corrupted non-nullable backing
storage. The source map retains original allocations, reads and
iterator sites. The rejection test checks 12 well-typed unsupported
uses, including sort through the same relay, with located JVM
diagnostics and zero publication.

`python build/m67/provenance.py` checked seven pinned upstream Git
blobs against bundled bootstrap resources and staged typechecker JAR
entries. All were byte-identical. The build and launches used only
bundled resources and JDK 25. The comparison, source hashes, focused
XML and wrapper log are under `build/m67/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **447.8563189 seconds** with
**428 tests** and zero failures, errors or skips. The
505 frozen inputs matched before and after.
Manifest SHA-256 `296de79bcbf1ea2048332b12a040931dbceba4009d303338a792990a04bf9f98`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m67-offline-completion)

## 2026-11-20 independent review, round 1

**Changes required.** The reviewer matched all 505 frozen inputs and
428 passing tests and verified the pinned declarations, reference and
Empty identities, and combined view and materialized sort behavior.
A well-typed implicit sequence guard with an else branch was rejected
at the checker's synthetic complement binding, even when that binding
was unused. This affected statements and scalar conditional expressions.
The review probes are under `build/m67-review/`.

The fix recognizes the exact variable owned by the checker's ElseClause
and follows its reads through the same proof used for other immutable
bindings. The shared oracle now exercises an implicit nonempty guard in
a statement and a conditional expression, and reads a Subsequence in
the else branch of a negative exact-type guard. A complementary
regression tests that a sort in that branch receives a located diagnostic
and publishes no artifact.

## 2026-11-20 verification of the round 1 fix

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedSubsequenceUsesPublishNoApplication' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The focused wrapper exited 0 in 62.065461 seconds with two JVM and one
CLI passes. Both CLI launch forms matched the 1,800-line oracle. The
rejection test covers thirteen uses, including sort through the
complementary implicit type binding. Three staged guard-read probes
from the first review printed `1` with empty stderr. Two staged sort
probes exited 1 before publication, with the view-use diagnostic at
7:25 in `else_nonempty.ceylon` and 3:71 in
`conditional_sort.ceylon`. The latter also reported the existing
conditional reference-result restriction.
Logs, outputs and focused XML are under `build/m67/round-2/`.

The corrected frozen wrapper exited 0 in **454.6533843 seconds**, with
**428 passing tests** and zero failures, errors or skips.
The 505 frozen inputs matched before and after, with
manifest SHA-256 `8c3bb82b62c104c1548bfd715e045c33f5f880e62065de7b93f9ee12f05d2c53`.
The revised candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m67-offline-completion-after-round-1-review)

## 2026-11-20 independent review, round 2

**APPROVED.** The independent reviewer matched both 505-input manifests
and reconciled all 428 passing test records. Five implicit guard probes
each compiled and printed `1`. Complementary view sort probes failed
at 7:25, 3:71 and 5:19, with no published application.

A mixed program used the same helper and complementary bindings for both
physical owners. It sorted the materialized sequence as 1, 2, 3 and
traversed the view as 2, 1 after its identity-preserving `sequence()`.
The reviewer also verified retained materialized sort and reference
identity. Independent probes are under `build/m67-review/round-2/`.

## 2026-11-20 milestone closure

M67 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 505 reviewed code, build, test
and fixture inputs. Verification is under `build/m67/round-2/closure/`.
