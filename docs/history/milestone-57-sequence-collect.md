# M57 — original eager projection on immutable sequences

## 2026-11-19 implementation

M57 starts at closed M56 `41c496fe5709b4d380e5635ccb892bc4ef3198aa`
under the [approved batch](../../specs/jvm-eager-collect-batch.md#m57--original-arraysequencecollect-and-emptycollect).

Direct and retained collect calls dispatch through the checked List,
Sequence and Empty identities. The gate admits materialized Sequential,
Sequence, Empty and explicit Sequence/Empty union receivers. A List
result of a slice uses the existing private sequence-carrier proof.
Call-site types retain their checked nonempty, maybe-empty or exact
Empty result.

The nonempty dispatch executes the original ArraySequence.collect. It
forwards the same applied Result nullability to its backing Array and
binds the value from the original List.collect. A single nonempty
assertion checks that binding before return. A sequence of nulls still
satisfies the assertion. Empty.collect evaluates to its receiver.
The argument expression is evaluated even when the receiver is Empty.

The retained exact Empty slot has a private callable signature for
the checked Nothing input. Its adapter takes a checked unary
callback with an admitted closed result. Ordinary callable signatures
retain their existing validation.

The milestone newly executes two original callable bodies,
ArraySequence.collect and Empty.collect. M56 supplies the two native
Array adaptations used by the nonempty delegate. The verified
Sequence default has no runtime dispatch in this scope.
[Source locations and provenance](../../IMPORTS.md#m57-original-eager-projection-on-immutable-sequences)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 and reported 1 minute 14 seconds.
It ran 24 JVM and two CLI tests and reused 16 passing checker results
on identical checker inputs from the preceding focused run. Logs
and focused XML reports are under `build/m57/`.

The checker probes exact nonempty and Empty result types, the
maybe-empty Sequential and explicit union result, the inferred
List window and the retained Nothing-input signature. JVM evidence
includes the ArraySequence and Empty implementations of the same
slot, the once-evaluated List delegate and nonempty assertion, and
source-map entries for both original implementations and List.collect.
The original Sequence default has no entry in the demand probe.
An Array-only probe still selects the M56 bodies.

The shared oracle exercises direct and retained effects, replay,
the measured List view, all-null nonempty results and canonical Empty
identity. A private-owner test confirms fresh storage and a nullable
result flag on a virtual projection whose actual values are present.
The existing failure harness covers a thrown callback through the
nonempty override and a thrown callback factory on retained Empty.
The rejection cases cover incompatible callbacks, premature nonempty
assignment, arbitrary List and Iterable receivers, projected Array
receivers, and an unrelated Nothing-input callable. A plain source
member named collect dispatches to its own implementation.

The staged CLI compiled and ran the approved window program.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m57/out-basic --entry run build/m57/basic.ceylon
java --limit-modules java.base -cp build/m57/out-basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

It printed `4, 7, saved, true, null, null, 7, null, 7` on separate
lines. An additional staged probe used an explicitly typed local
`[](String?(Nothing))` retained callable. It printed `factory` and
`true` with no callback effect. Both probe sources are under
`build/m57/`. The linked CLI fixture also exercises retained
sequence and Empty projections with the explicit boxed Integer runtime.

The separately built boxed Integer runtime linked to the approved
example and the 1,348-line shared stream fixture. The four linked
class-directory and JAR launches ran under `java --limit-modules java.base`,
exited 0 and matched their stdout oracles with empty stderr. The script,
log and per-launch streams are under `build/m57/linked*`.

The eight compared in-tree Ceylon blobs match upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The comparison is recorded in
`build/m57/upstream-blobs.txt`. The sibling checkout supplied those
comparison hashes. The compiler and validation commands use bundled
sources and staged dependencies.

## 2026-11-19 frozen candidate and completion

The fresh offline suite exited 0 in **474.9384505 seconds** with
**416 tests** and zero failures, errors or skips. All 501 frozen inputs
matched before and after. Manifest SHA-256
`3e5a28b2ed88dd035c6f9c4941430c64c3b5378a3f0d8218c5c7be8aa4ffb4d8`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m57-offline-completion)

## 2026-11-19 independent review, round 1

**CHANGES REQUIRED**, P2. The reviewer independently matched all 501
inputs to the recorded manifest, verified the 416 fresh passing tests,
rechecked the eight pinned Ceylon blobs and reran all four explicitly
linked output oracles. Independent probes passed nullable Boolean,
reference and Null projections and the effects of exact Empty calls.

Parenthesizing a retained callable as `(retain)(project)` or an explicitly
closed member reference as `(seq.collect<String>)(project)` passed the
checker and crashed JVM lowering with `IndexOutOfBoundsException`.
Parenthesized Array collect references reproduced the same failure.
The wrapper expression had an unknown type while its inner term
carried the checked callable application. The indirect call path
read the wrapper metadata and indexed an empty argument type list.

The original manifests, test reports, logs, linked outputs, reviewed
inputs and independent probes are archived under `build/m57/round-1/`.

## 2026-11-19 grouped invocation correction

Indirect lowering reads the callable type from the ungrouped term
and validates the number of checked argument slots before consulting
its metadata. The nullable callback check also verifies the nested
binary signature before reading its parameters. The shared oracle
now invokes grouped retained Array and sequence members, a grouped
sequence member reference with an inline null-only callback, and a
grouped exact Empty value.

The focused command above exited 0 and reported 1 minute 33 seconds.
It ran 16 checker, 24 JVM and two CLI tests. The staged CLI compiled
and launched the reviewer's grouped retained, sequence, Array and Empty
programs. The first three each printed `2`. Grouped Empty printed
`factory`, `true`, `factory`, `true` in order. All four launch processes
exited 0 with empty stderr. The probe sources and per-launch streams
are in `build/m57-review/` and `build/m57/regression-r2/`.

The revised candidate also passed four fresh explicitly linked
launches of the approved measured window and the 1,348-line shared
oracle. Both class-directory and JAR launches matched each expected
stdout and produced empty stderr. The linked runtime, staging script,
log, applications and process streams are under `build/m57/` with
round 2 paths prefixed `linked-r2`.

## 2026-11-19 revised frozen candidate and completion

The revised offline suite exited 0 in **477.1485078 seconds** with
**416 tests** and zero failures, errors or skips. All 501 frozen inputs
matched before and after. Manifest SHA-256
`b56ed950bc5b636e87db48c799fca5469d2a331bc8f09214c140402aec9ee3cd`.
The manifest change covers ScalarLowering and the shared stream
fixture. [Command, environment and coverage](development-feedback.md#2026-11-19-m57-revised-offline-completion)

## 2026-11-19 independent review, round 2

**APPROVED** against M56 `41c496fe5709b4d380e5635ccb892bc4ef3198aa`.
The reviewer independently rehashed all 501 live inputs and matched
manifest SHA-256
`b56ed950bc5b636e87db48c799fca5469d2a331bc8f09214c140402aec9ee3cd`.
The three test tasks ran freshly. The archived XML reports contain
45 CLI, 245 JVM and 126 checker passes, with zero failures, errors
or skips. The wrapper exited 0 in 477.1485078 seconds.

The reviewer independently reran all four grouped-call variants and
the nullable-result and callback-effects probe. The four explicitly
linked class-directory and JAR launches matched their full stdout
oracles with empty stderr.

An independent probe checked grouped nested binary reduce callbacks,
unary and zero-argument callable values, retained Empty.select, and
explicit and defaulted Byte.set arguments. It compiled and launched
successfully with the six expected output lines. Sources, applications
and per-launch evidence are under `build/m57-review/`.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m57-review/indirect-r2 --entry run build/m57-review/indirect-r2.ceylon
java --limit-modules java.base -cp build/m57-review/indirect-r2/classes org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-19 milestone and batch closure

The approved batch authorizes one local commit per independently
verified milestone. Before committing M57, the closure check verified
all 501 live inputs and staged Git blobs against the revised reviewed
manifest. The exact paths and verification record are under
`build/m57/closure/`.

| Milestone | Fresh tests | Test additions | Elapsed seconds |
| --- | ---: | ---: | ---: |
| M55 baseline | 411 | — | 471.0904777 |
| M56 exact Array collect | 414 | 3 | 476.5774336 |
| M57 materialized sequence collect | 416 | 2 | 477.1485078 |

The full suites for both closed milestones ran offline with zero
failures, errors or skips. M56 newly executes five original List
projection and traversal bodies and adapts two native Array paths.
M57 newly executes the ArraySequence and Empty refinements through
that implementation. The batch exit program projects a measured
window, reads a stored null and traverses the saved sequence twice.
[Offline completion records](development-feedback.md#2026-11-19-m56-offline-completion)

The next investigation can compare three directions. The original
Iterable.collect composes virtual map and sequence operations. The
earlier composition probe ran on a staged maybe-empty producer.
Investigate the checked Iterable result and absence, and whether
a materialized sequence widened to Iterable still dispatches to
its concrete ArraySequence or Empty refinement. Public lastIndex
has a smaller shared dispatch boundary across Sequence, Sequential
and Empty. Immutable rest and exceptLast require Subsequence.
Reversed requires a Reverse retaining its outer receiver. Compare
their original-source coverage and implementation dependencies
before choosing the next scope.
[Planning probes and alternatives](../../specs/jvm-eager-collect-batch.md#planning-probes-and-validation)

## 2026-11-19 post-M57 planning

The proposed eight-milestone batch uses the existing materialized owners
for boundary reads, matching indexes and trim results. The view alternative
introduces separate Subsequence and Reverse owners with different iteration
and slice behavior. Focused CLI and checked-model probes established the
current rejection boundaries and the checked List super calls used by trim.
See the [proposal and probe evidence](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#planning-evidence).

The user requested a combined boundary milestone and a substantial
replacement. The revised eight-item proposal adds stable immutable
sequence sorting. The staged sort probe passed the checker and reached
the current JVM member rejection. The pinned Array implementation
provided the clone and stable sort path for the proposed adaptation.
