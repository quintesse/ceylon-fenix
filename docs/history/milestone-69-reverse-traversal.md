# M69: original Reverse traversal

M69 starts at closed M68 `39fc51b9bf0c57a9aa2e37b941878e0702862fd8`
under the [approved batch and owner checkpoint](../../specs/jvm-sequence-views-range-tuple-proposal.md).

ArraySequence and Subsequence use the original default `Sequence.reversed`.
Each evaluation creates a Reverse over the same owner, including singleton
input. The original Empty refinement returns the canonical Empty. Reverse's
original getters read the owner virtually, and a second reversal returns that
exact owner. Its original indexed read applies `size-1-index` before calling
the owner's checked slot.

Each iterator captures the owner once and has its own descending index.
The checked cursor evaluates the negative-index branch before decrement or
read. On the other branch it calls the private original `Sequence.getElement`
with the original postfix decrement. The helper calls `getFromFirst` virtually.
If the read returns null, its original Ceylon assertion consults the physical
owner's element nullability independently of the stream's absence argument.

The shared read carrier supports both physical views. Slicing, trims and
navigation dispatch through a private capability shared by the earlier
owners, and materialized sorting keeps its own capability. The use proof
records Subsequence and possible Reverse separately through immutable
bindings, guards and direct typed helper calls. It conservatively limits a
double reversal to the same read operations as a possible Reverse. This
preserves the M68 assumption that the owner of a Subsequence span in the
admitted program is materialized.

The original Ceylon and native sources were preserved.
[Source provenance](../../IMPORTS.md#m69-original-reverse-traversal)

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :typechecker:test --rerun --tests '*StreamProtocolTest' :jvm:test --rerun --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedReverseUsesPublishNoApplication' --tests '*StreamCompilerTest.unsupportedSubsequenceUsesPublishNoApplication' :cli:test --rerun --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in 80.768661 seconds. It passed all 28 checker checks,
three JVM checks and one CLI check. Class-directory and executable JAR launches
matched the 1,977-line oracle, including the unchanged 1,919 M68 lines.

The new fixture covers signed Integer extremes, asymmetric nullable and
non-null nested Subsequence reversal, checked first and last, retained
owner identity, replay, and interleaved iterators. Reflection verifies
fresh view allocation even on singleton input, exact double-reversal
and Empty identities, the original checked assertion on malformed
non-nullable owners, and canonical Finished from all exhausted cursors.
The separate failure batch verifies eleven Reverse uses fail with located
diagnostics and no application publication. It covers alias and typed helper
transport, a complementary guard binding, slicing and retained navigation,
and the later sort and collect operations. The original Subsequence failure
batch and the successful Subsequence navigation corpus also passed.

The first focused run used the external Finished class name in a reflection
check on an embedded application. The passing run matches the terminal
object directly against the Empty iterator's canonical Finished.

`python build/m69/provenance.py` compared eleven original Ceylon sources from
pinned upstream Git blobs, bundled bootstrap resources and staged typechecker
JAR entries. All were byte-identical. The upstream checkout served only as
reference data for this comparison. The build and launches used the bundled
resources. The comparison, focused wrapper log and copied XML are under
`build/m69/`.

A separate staged CLI program required reversal and materialized navigation
in the same application without constructing a Subsequence. Retained
`getFromFirst` and `iterator` calls on Reverse, a retained `initial` and direct
`defines` and sort calls on the original owner matched a nine-line oracle under
`--limit-modules java.base`, with empty stderr and exit 0. The program and
launch outputs are in `build/m69/retained-core-and-navigation*`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **452.871249 seconds**.
All **431 tests** passed with zero failures, errors or skips. The
505 frozen inputs matched before and after, with manifest SHA-256
`50a8396c227a194cd17a2286df5df9299fd8aa2b5db0e2949f8c2373eb55d6ef`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m69-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** The independent reviewer matched all 505 frozen inputs and
reconciled 431 passing test records with the timed offline run. Review
confirmed the immutable captured owner, original private checked read,
owner element nullability and descending cursor with canonical Finished.
The capability checks keep Reverse core reads and the earlier sequence
navigation and sort paths available in the same application.

A 23-line oracle covered a nullable nested Subsequence reversed through
typed helpers and a sequence guard. It verified retained indexing, signed
extremes, Empty and existing Subsequence navigation. A 24-line oracle
combined Reverse traversal with earlier materialized slices, trim,
position queries, sort and collect. A typed helper shared by Subsequence
and Reverse failed at the unsupported Reverse `lastIndex` use with a
located diagnostic and no published application. Review probes are under
`build/m69-review/`.

## 2026-11-20 milestone closure

M69 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 505 reviewed code, build, test
and fixture inputs. Verification is under `build/m69/closure/`.
