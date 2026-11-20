# M65 — stable sort on materialized immutable sequences

## 2026-11-20 implementation

M65 starts at closed M64 `2f24cf4b1ac970d556cbe4ad74b551bfc4ad3526`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m65--stable-sort-on-materialized-immutable-sequences).

Checked Sequence, Sequential and Empty calls use one private
binary Comparison callback slot on the existing physical owners.
The verifier binds the exact native Array declaration, both
concrete refinements, the ArraySequence backing field, the
assertion and the saved result return. The original ArraySequence
body calls its private native bridge and asserts that the result
is nonempty. The Empty body returns its receiver. Exact Empty
direct and retained calls pass through the checked binary Nothing
callback signature, which also crosses typed returns and arguments.

The native bridge returns canonical Empty for zero length. On
nonempty input it clones the backing reference array, stably
sorts the clone using the original Comparison singleton identities,
and wraps the successful copy with its existing nullability.
Comparator failure propagates before the result is wrapped. Public
Array sorting and mutation, the separate Sequence default and
general Iterable sorting remain outside the supported domain.
M65 adds two executed original Ceylon bodies and one native
adaptation. [Provenance](../../IMPORTS.md#m65-original-immutable-sequence-sort)

## 2026-11-20 batch reassessment

M58–M65 preserve the projection, eager materialization and immutable
navigation path on the planned carriers. The eight milestones add
23 original Ceylon bodies and one native adaptation. M58 extends
two already executed bodies to nonempty streams. M59 verifies the
same collect slot on inherited Iterable, ArraySequence and Empty.
M61 needed a second independent round to repair typed transport of
an exact Empty retained index query. The repaired callable path
also carries M62–M65's exact Empty methods. The maintained suite
retains the predecessor cases and adds the combined exit program.

The sequence owners are still materialized ArraySequence and Empty.
The pinned Sequence rest and exceptLast select canonical Empty or a
Subsequence. That nested owner introduces captured bounds and
iteration through the original take and skip calls. Reverse adds
its own owner, descending iterator, virtual span and double-reverse
identity. Those owners would need evidence for the existing
projection, slicing, trimming and sort slots. General Range and
Tuple execution also remains open. A future view investigation can
start with Subsequence and prove take, skip and virtual dispatch on
a single added owner. Reverse can then be assessed against the same
slots and its separate identity rules.

## 2026-11-20 focused and batch exit validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.streamProjectionNavigationAndSortRunInClassesAndJars' --offline --console=plain --parallel --max-workers=2
~~~

The focused wrapper exited 0 in 1 minute 45 seconds with 24 checker,
24 JVM and two real CLI tests passing. The checker verifies the
applied binary Comparison signatures, separate precise nonempty and
maybe-empty results, exact Empty and the checked native Array root.
The JVM checks the shared private slot and original source maps.
Runtime tests cover receiver and factory staging, nullable values
observed by the comparator, stable distinguishable ties, preserved
reference identities, compatible wider comparator inputs and
direct and transported Empty methods. Reflection checks canonical
Empty and fresh backing storage on success, and finds unchanged
source references in original order after a comparator throws.
Independent negative cases cover wrong comparator types and
unowned List, Iterable and public Array sorting and mutation.

The exact approved [batch exit program](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#batch-exit-program)
ran in class-directory and executable-JAR launches, and with
explicit local boxed runtime linkage for both class-directory and
JAR applications. Each launch exited 0 with empty stderr and matched
the 17-line oracle, including the sorted and unchanged source
traversals. The linked shared stream fixture matched all 1,711 lines
in both forms.

~~~powershell
pwsh -NoProfile -File build/m65/linked.ps1
~~~

The script, launch streams, applications, JARs and focused test
reports are under `build/m65/`. The nine relevant Ceylon inputs
match the upstream bytes. The pinned native Array reference and
source comparison hashes are there too. Validation and launches
used bundled sources and explicit local dependencies.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **472.2278888 seconds** with
**425 tests** and zero failures, errors or skips. The 503 frozen inputs
matched before and after. Manifest SHA-256
`de52500f9940a0b9721447907f9bff41c648a93e4455f12e77ca7e347f4e3b75`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m65-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched
all 503 frozen inputs and reconciled the 425 fresh passing tests.
The reviewer reran all four batch exit artifacts and verified 17
expected stdout lines and empty stderr for each. The review also
matched both archived 1,711-line shared launch streams, nine pinned
Ceylon source hashes, and the original native Array clone and
comparator path.

A separate class-directory and JAR probe matched 16 expected output
lines with empty stderr. It covered wider heterogeneous and nullable
comparators, stable reference order with a singleton equal return,
null-only elements and typed Empty transport. A retained public Array
sort gave a located backend rejection before publication. The probe
sources, script and launch streams are under `build/m65-review/`.

## 2026-11-20 milestone and batch closure

The user approved one local commit per independently verified
milestone. M65 and the eight-milestone batch are closed within the
approved scope. The closure check matched all 503 live and staged
code, build, test and fixture inputs to the reviewed manifest,
including the input inventory. The staged paths and verification
are under `build/m65/closure/`.

| Milestone | Fresh tests | Wrapper seconds |
| --- | ---: | ---: |
| M57 baseline | 416 | 477.1485078 |
| M58 | 417 | 499.4839868 |
| M59 | 418 | 490.2515023 |
| M60 | 419 | 492.6127724 |
| M61 | 420 | 485.3738583 |
| M62 | 421 | 477.2456680 |
| M63 | 422 | 438.2594552 |
| M64 | 423 | 454.9340809 |
| M65 | 425 | 472.2278888 |

Each approved candidate completed within the offline budget.
The exit program runs one projection, saves it, trims and locates
the remaining elements, and traverses both the stable sorted
copy and the unchanged trimmed source. The accepted batch adds
23 original Ceylon bodies and one native adaptation. Further
view owners and general Range and Tuple execution remain open.

[Independent review](#2026-11-20-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-20-m65-offline-completion) ·
[Batch reassessment](#2026-11-20-batch-reassessment)
