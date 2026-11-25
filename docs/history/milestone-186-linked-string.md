# M186 linked native String construction, code-point reads and pad

## 2026-11-25 Approval and implementation

The user approved M186–M188 with an independent review and closure after each
milestone. M186 starts from reviewed M185 commit `ce29aed`.
[Approved M186 scope](../../specs/r4-text-list-witness-proposal.md#m186--linked-string-construction-code-point-reads-and-padding)

The explicit `--string` builder product extends M185 with the native String
owner and its original cursor. It compiles the native String fast path and
generic constructor loop, boxing, code-point size and indexed reads, iteration,
rest, and both pad overloads. The builder checks the pinned Ceylon constructor
and members, its List and Iterable applications, and the JVM signatures and
bridges. The canonical Empty now implements the shared Iterable formal and
keeps its original `map => this` refinement. Singleton takes a closed Character
descriptor paired with the native Character box. The original Singleton
cursor still owns its state and returns the canonical Empty rest. Character
and nullable Integer remain distinct checked carriers.

The application compiler uses the boxed String only at the selected native
call sites and keeps its ordinary java.lang.String values. A separately
linked Ceylon caller constructs from String, Empty and Singleton<Character>.
The supplementary code point is one indexed element. Out-of-range reads return
null, and indexes outside the host 32-bit range throw the original linked
OverflowException. The fixture traces receiver, size and supplied fill in
evaluation order. A throwing fill stops the native call and reaches the
typed catch. The caller targets the native one-argument and full-arity pad
slots. The one-argument body invokes the native default character method.

A Java observer compiled only against the new runtime reads through the
statically typed `List<Character>` interface and uses the `Iterable.iterator`
slot. It verifies the indexed and covariant rest bridges, value and cursor
owners, nominal descriptors, canonical Finished and Empty, independent
Singleton cursors, and refusal of a mismatched descriptor and payload.
Located diagnostics reject an unsupported Character iterable and String
prefix member. The compiler refuses an absent owner or changed String
class entry before publishing output. M185 map admission remains scoped
to its checked receiver shapes.
[Source import and omissions](../../IMPORTS.md#m186-bounded-native-string) ·
[Build and run](../usage/jvm-language-library.md#execute-linked-native-string-construction-and-padding)

The native extraction keeps upstream lines 1–10, 67–69, 80–81,
89–94, 102–108, 110–111, 113–132, 259–261, 263–273,
348–366, 1028–1038, 1151–1192, 2199–2204, 2804–2808,
2886–2890 and 2892–2927. The generated class shell supplies the
projected parents and imports. Inside the retained constructor, the
Iterable and Iterator element bounds are widened in Java and the
generic cursor loop moves into the alternate arm of the original
String test. All other native source lines remain outside this product.

## 2026-11-25 Initial clean validation and isolated replay

The focused String and M185 map cases passed together. The String case
then passed the additional substituted-owner check in a focused
16.1335467-second wrapper run. The canonical offline check passed all
682 fresh tests and retained every M185 test identifier. Its 631.7768574
seconds exceeded the 630-second limit. The added String case took
13.326 seconds, and the existing CLI cases together took 15.330 seconds
more than in M185 round 3. The task timeline shows a broad slowdown
across the CLI, JVM and typechecker cases. The follow-up keeps the
application and observer subprocesses and combines the two located
source refusals in one checked input with separate functions and
diagnostics. It builds the String artifact in the existing CLI test
worker. The isolated replay still exercises the real `--string`
builder entry point.
[Timed validation record](development-feedback.md#2026-11-25-m186-initial-linked-string-clean-validation)

The first isolated replay staged the compiler offline in 17 seconds from
726 frozen inputs, without any sibling legacy checkout or seeded artifacts.
It reproduced both the 101-entry String runtime and the 98-entry M185
runtime byte-for-byte. The String runtime SHA-256 is
`63b59a9f9ddc1e081bdbc3732ccd5009bb890bfb7e04a0b0a8f1e8f846dd9906`.
All 100 indexed entries reconcile with the archive. The six application
classes and the independent Java observer match the working build. The
relocated packaged application prints the same 24 lines in both runs.
`jdeps` reports only `java.base` and all runs use full verification.
The previous M185 common-map application and its libraries also compile
with the successor runtime and reproduce the 27-line oracle.

Disassembly shows four String constructor calls using the Iterable slot,
an omitted pad call and two full-arity call sites. The native omitted
overload calls `pad$character`. The Java observer contains actual
`List.get` and `Iterable.iterator` interface invocations. The isolated
compiler rejected the unsupported carrier and member at source locations.
It also rejected absent, predecessor and substituted runtime inputs.
All refusal destinations remained unpublished. The replay command was
`python build/m186/reproduce.py build/m186/completion/inputs-before.json --output build/m186/replay`.
The inventory, logs and disassembly are in `build/m186/replay/products/`.

## 2026-11-25 Revised String test timing and replay

The revised String test passed its focused wrapper in 12.5627777 seconds.
It ran in 10.083 seconds in the second clean suite, 3.243 seconds faster
than the first run. The same 682 fresh tests passed with all 27 tasks
executed. The 641.3483724-second wrapper remained over budget. The 93
previous CLI cases collectively took another 14.406 seconds compared
with the first M186 run. Neither the JVM nor the typechecker task
became the critical path.
[Second clean timing](development-feedback.md#2026-11-25-m186-revised-linked-string-clean-validation)

The isolated replay of the second 726-input manifest reproduced the
first runtime, application and observer class bytes and both application
output oracles. The predecessor, the unsupported and absent inputs, and
the substituted owner produced the same diagnoses and publication
results. The replay command was
`python build/m186/reproduce.py build/m186/round-2/inputs-before.json --output build/m186/replay-round2`.
The reports and replay products are in `build/m186/round-2/` and
`build/m186/replay-round2/products/`.

## 2026-11-25 CLI fixture compilation recovery

Eight cases already compile producer and consumer artifacts separately.
The producer continues through the source launcher. The consumer uses
the same command API in the test worker with its own compiler invocation
and unchanged inputs and destination. The source-library declaration case
keeps its real library launch and uses the direct command for its separate
application fixture. The application and observer JVMs, artifact and
bytecode assertions, rejection probes and JDK tooling remain in the suite.
The M186 fixture still runs its real Ceylon source launcher and independent
javac and verified JVMs.

The nine affected cases passed before and after the test-only edits.
The focused wrapper moved from 157.1675045 to 128.4427857 seconds.
Their summed JUnit time moved from 154.972 to 125.933 seconds.
The paired runs use `:cli:test --rerun --offline --no-build-cache
--console=plain --max-workers=4` with the same nine `--tests` selectors.
Reports and exact selectors are in `build/m186/fixture-baseline/` and
`build/m186/fixture-recovery/`.
[Prior CLI fixture timing method](milestone-179-suite-runtime.md#2026-11-25-implementation-and-focused-validation)

## 2026-11-25 Third clean timing and checkpoint

The final candidate passed all 682 fresh tests in 647.800387 seconds,
17.800387 seconds over budget. The CLI task ended at 647.774 seconds.
The JVM and typechecker checks finished at 578.405 and 432.804
seconds. Compared with round 2, the nine changed CLI cases saved
7.658 summed JUnit seconds during the clean run. The other CLI cases
took 12.641 seconds longer, including 10.763 seconds for the M186
case. The JVM and typechecker test sums also grew by 27.745 and
15.539 seconds on identical production inputs. The clean workload
did not reproduce the focused timing margin.
[Third clean timing](development-feedback.md#2026-11-25-m186-cli-fixture-recovery-clean-validation)

M186 remains open on the suite budget. Retain the measured coverage.
For a resumed performance investigation, use the report-only Windows
process-accounting collector with the clean workload and measure the
cold source launches and direct command calls for the largest CLI cases.
Distinguish repeated compiler initialization from process and host
overlap before selecting a further fixture change.

The replay of the third frozen manifest matched the previous String
runtime, the M185 predecessor, the six packaged application classes,
the observer bytes and both execution oracles. The offline isolated
stage used only the 726 listed files. All refusal checks passed.
Replay with
`python build/m186/reproduce.py build/m186/round-3/inputs-before.json --output build/m186/replay-round3`.
The inventory and disassembly are in `build/m186/replay-round3/products/`.

The fixture editing script also normalized the mixed line endings in
`CompileCommandTest.java`. The round-3 test bytes remain frozen to
preserve their validation identity. Restore the preexisting endings in
the next candidate before its timed validation.

## 2026-11-25 Clean timing recovery and isolated replay

The clean offline wrapper completed in 520.5473445 seconds, down from
647.800387 seconds. All 27 tasks executed and all 677 tests passed.
Eight packaging cases became three with the original fixture bodies, exact
outputs and execution forms retained. The JVM exception matrix and CLI
stream refusals now share setup and assert each diagnostic location.
Member lookup and per-unit loop flow analysis account for the two compiler
changes. The timing requirement is met. Independent review remains pending.
[Measurements and coverage mapping](development-feedback.md#2026-11-25-m186-suite-timing-investigation)

The before and after manifests match across 726 inputs. The isolated
offline replay rebuilt the compiler without the sibling checkout. It
reproduced the previous runtime and application class digests, 24 lines
of String output and 27 lines of map output. All refusal and publication
checks passed. The replay summaries differ only in the frozen input hash.

~~~powershell
python build/m186/reproduce.py build/m186/timing-recovery/inputs-before.json --output build/m186/replay-timing-recovery
~~~


## 2026-11-25 Independent round 2 and closure

Round 1 identified a missing backslash in the PowerShell command in
the JVM language library guide. Round 2 approved the corrected command
and the frozen compiler, test and fixture inputs. PowerShell resolves
`.\gradlew.bat` from the project root. The guide's corrected SHA-256 is
`090e6f405aadb66abfa9ece62ae31b0560ef8e9b67e45c8ee5e3b3cde7088e6b`.
The documentation fix left the 726-input manifest unchanged at
`36333baa57a1327e7a3276d93a5e5c06fdd99daee1db34bd615062a7d7eed529`.

The approved clean check passed 677 fresh tests in 520.5473445 seconds,
with zero failures, errors or skips. The eight CLI packaging cases now
run in three groups that preserve their fixture bodies, expected outputs,
class directory launches and JAR launches. The checker performance
changes and consolidated diagnostic probes are included in the closure
approval. The isolated rebuild reproduced the 101-entry String runtime,
its six packaged application classes, the independent Java observer and
both execution oracles. The verified runtime SHA-256 is
`63b59a9f9ddc1e081bdbc3732ccd5009bb890bfb7e04a0b0a8f1e8f846dd9906`.
[Coverage and timing](development-feedback.md#2026-11-25-m186-suite-timing-investigation)

M186 is closed within the approved native String witness scope.
M187 is next in the approved batch.
[M187 scope](../../specs/r4-text-list-witness-proposal.md#m187--fixed-binary-callable-through-original-everypair)
