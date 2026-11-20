# M73 saved integer Span

M73 starts at closed M72 `a83d04dd2bc04992c4d6fc400ae151389f9a4511`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)
and the [Range checkpoint](milestone-72-sequence-view-sort.md#2026-11-20-range-checkpoint).

An executable saved span requires a genuine checked `Range<Integer>` from
the span operator and two checked `Integer` operands. The bounded use proof
follows immutable locals and direct typed top-level arguments and returns.
Available uses are `first`, `last`, `iterator()` and `for` traversal. The
physical Range carrier exposes those slots and uses the existing Iterator
and Finished protocol. The `for` loop with a direct span operator source
remains on the M7 literal path with its symmetric `Long.MAX_VALUE`
distance gate. General widening and later Range operations receive located
diagnostics before publication.

The checked original factory evaluates the two staged endpoints once in
source order. Span initializes direction with native `offsetSign`, then
tests for recursion with wrapping `successor` and `predecessor`. A fresh
cursor holds its own first-pull flag and current element. On a pull, it
chooses the current value or a step and calls native `offset(last)` before
changing the stored element or returning the result. It stores the existing
Finished singleton when the offset is zero. Construction of the full
`min..max` span and opening its cursor succeed, then the first pull throws
the native offset exception. The reverse endpoint ordering also throws on
the first pull. At either limit a singleton reaches Finished without a
step. The native `neighbour` contract remains distinct from wrapping
successor and predecessor.

[Original source and native provenance](../../IMPORTS.md#m73-original-integer-span-construction-and-traversal)

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest' --tests '*StreamCompilerTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest.saved*' --tests '*LoopCompilerTest.integerSpansRejectWideningAndUnsupportedUses' --offline --console=plain
~~~

The family run passed in 1 minute 44 seconds as reported by Gradle. The
three focused M73 cases passed in 9 seconds after adding the exact native
offset source-map site and testing `neighbour` from the emitted runtime.
The success case verifies endpoint order and single evaluation, immutable
typed transport, early break, independent iterators, ascending and
descending order, singleton and adjacent values at both limits, and mixed
literal-span and sequence traversal. The failure case observes wrapping
successor and predecessor, a representable offset of `Long.MIN_VALUE`, and
the first-pull native overflow on the full ascending span. The rejection
batch verifies the located diagnostics for widened or mutable bindings,
retained methods, and unsupported range properties before publication.

~~~powershell
python build/m73/provenance.py
~~~

Seven original Ceylon inputs matched the pinned upstream Git blobs, bundled
resources and typechecker JAR byte for byte. The existing runtime methods
`getSuccessor`, `getPredecessor`, `offsetSign`, `offset` and `neighbour`
matched the respective pinned upstream Integer.java method bodies. The
comparison used the sibling checkout for upstream blobs. Compilation
used bundled sources and the existing local runtime inputs.

## 2026-11-20 packaged smoke and reverse offset

~~~powershell
pwsh -NoProfile -File build/m73/smoke.ps1
pwsh -NoProfile -File build/m73/reverse-overflow.ps1
~~~

The smoke calls typed helpers with effectful endpoints and prints `30`,
`10`, `3`, `1`, `3`, `2`, `1`, `3`, `2`, `1` on separate lines. All four
launches under `--limit-modules java.base` exited 0 with empty stderr. They
used an embedded runtime from classes and an executable JAR, and an
explicit local boxed-runtime JAR with application classes and an
application JAR. The reverse overflow probe printed the endpoints and
`cursor created`, then exited 1 at pinned `Integer.offset` with the exact
maximum-to-minimum message before returning a payload. The scripts,
sources, generated Java, maps and separate stdout and stderr files are in
`build/m73/`.

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **464.0085217 seconds** with **440 fresh
tests** and zero failures, errors or skips. All 509 frozen inputs matched
before and after. The manifest SHA-256 is
`56eb5c631797d990bc3f8d0d648b4116a2d985fedcab6534ea9a5c5d2d093401`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m73-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol High reviewer matched
all 509 frozen inputs and reconciled 440 fresh passes with the 464.0085217
second wrapper result.

The reviewer built and ran a separate program in all four embedded and
explicitly linked class-directory and JAR modes. Each matched the 17-line
oracle with empty stderr. A cursor probe examined retry after the first
pull of `MIN..1` raised the native offset exception. Subsequent pulls
returned `MIN+1` and `MIN+2`. A singleton at Integer maximum returned the
canonical Finished value on repeated pulls. The review checked pinned
runtime linkage and the direct literal-loop path.

Focused rejection probes covered indirect helper references, comprehension
sources, stream payloads, dynamic direct-loop endpoints and out-of-budget
literal spans. These paths produced diagnostics before application
publication. Review evidence is in `build/m73-review/`.

## 2026-11-20 milestone closure

M73 is closed within the approved scope. The user approved one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 509 reviewed code, build, test and
fixture inputs. Verification is in `build/m73/closure/`.
