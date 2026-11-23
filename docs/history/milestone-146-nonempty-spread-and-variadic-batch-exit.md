# M146 nonempty spreads and variadic batch exit

## 2026-11-23 investigation and implementation

The staged checker accepted both a checked `[Integer+]` spread and an
`Integer[]` spread after a listed tail element for a trailing `Integer+`
parameter in `build/m144-m146-investigation/spreads.ceylon`. It rejected
a possibly empty spread as the only tail argument. The earlier JVM
milestones supported listed nonempty tails and spread calls to
`Integer*`.

[Spec 146](../../specs/146-nonempty-spread-and-variadic-batch-exit.md)
distinguishes the accepted spread types using the resolved sequenced
formal and listed tail count. Lowering uses the spread carrier directly
with no listed prefix and uses the existing tuple terminal for a mixed
tail. The fixed-tuple use proof follows an admitted nonempty spread
through the target's final formal and its checked body, including when
a saved Tuple widens to `[Integer+]`. It retains the existing restrictions
on unproven transports. For mixed packing, the original Tuple terminal
and its transport restrictions persist. Exact shape checks use the
receiving formal's checked Sequence type and therefore do not assume
the shape of the original Tuple.

The combined CLI fixture keeps the M143 output and extends its five
packaged verification paths to the new call forms. The existing JVM
callable family tests the checker diagnostic for a possibly empty tail
and retains the boundary for the exact `Integer[]` spread form of
`Integer*`.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --tests '*TupleCompilerTest' :cli:test --tests '*CompileCommandTest.directCallArgumentsBatchExitRunsInClassesAndExecutableJars' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest.nonemptyVariadicSpreadPreservesTupleUseChecks' --offline --no-build-cache --console=plain --max-workers=4
~~~

The first run passed 70 tests in 93.6909166 seconds. The separate
Tuple use regression passed in 5.1517446 seconds. Both runs exited 0
with zero failures, errors or skips. The packaged program matched
its exact 93-line stdout with empty stderr and exit 0 in five launches
under `--limit-modules java.base`. All 32 earlier oracle lines remain
at the beginning of the trace. Launch forms cover embedded classes
and an executable JAR, boxed-linked classes and a plain JAR with an
explicit runtime classpath, and a boxed-linked executable JAR with a
manifest classpath.

The staged CLI probes in `build/m146/` checked first, size, last,
index and traversal for spread-only and mixed calls using a saved
Tuple widened to `[Integer+]`. The run confirmed the mixed result had
the new listed first element and shifted positions. A Tuple-backed
mixed spread into a helper with an unsupported `values.exceptLast`
read failed at the member, while the same call with a materialized
ArraySequence ran and printed `1` and `2`. Probe sources, output,
timing and focused XML are in `build/m146/`.

## 2026-11-23 completion validation

The frozen candidate passed 616 fresh tests (66 CLI, 385 JVM and 165
checker) in 537.5309298 seconds with exit 0 and zero failures, errors or
skips. All 614 M145 test identifiers remain, with two additional cases.
The before and after 613-input manifests match SHA-256
`f1dc072bd0b999b647c8be529dd9bdd4d644b575b035573604c9a47ea754096d`.
Run `python build/m146/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation against that run.
The command, environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-23-m146-nonempty-spreads-and-variadic-batch-exit).

## 2026-11-23 independent review and batch closure

Independent review round 1 **approved** M146 against `de89a695`.
The reviewer matched all 613 frozen inputs before and after the probes
and reused the 616-test result. Closure matched the working and staged
compiler, build, test and fixture inputs against the reviewed candidate.
The approved batch authorizes one local closure commit per milestone.

The independent probe used two imported aliases, nested helpers and a
saved Tuple forwarded through a helper result to a mixed `Integer+` call.
Its exact 25-line trace under `--limit-modules java.base` showed
written-order evaluation once, typed first access, shifted indexing,
repeated traversal and failure cutoff. The launch exited 0 with empty
stderr. A nested Tuple-backed call to an unsupported `exceptLast` read
reported a located diagnostic at line 2, column 43, exited 1 and
published no application. The ArraySequence control ran and printed
`1`, `4` and `2`. Sources, classes and logs are in
`build/m146-review-round1/`.

## 2026-11-23 batch reassessment

The [R3 roadmap](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
calls for defaulted and variadic invocation as part of its expression and
control prerequisites. M144–M146 complete the bounded Integer variadic
extension for ordinary non-generic top-level application functions and
combine it with positional defaults and named specified calls. The
93-line capstone keeps the earlier 32-line trace and verifies listed
nonempty tails, mixed tails, typed first access, replay and spread
failure cutoff in all five packaged forms.

Additional element domains, general Iterable spread, named variadic
arguments, member and constructor defaults and variadics, generics,
retained callable invocation and a library calling convention remain
open. The wider R3 control, capture and reference conversion requirements
retain their own evidence. The original language-library inputs remain
at their existing pins.
