# M22 — original Comparison cases

## 2026-11-16 Approval and implementation phase

The user approved the complete [proposal/spec 022](../../specs/022-comparison.md)
and requested implementation followed by independent review/fix cycles, stopping
before closure or commit. Implementation baseline is clean
`e0122ba310ddde796bbc2e74b37d835a4c3cb23e`, after closed M21 and the accepted
sealed-expression IR maintenance. The proposal's investigation evidence is
retained in spec 022 and is not counted as implementation validation.

Current phase: **closed after independent review round 2 and explicit user authorization**.
Earlier open-phase and authorization statements below are historical; the closure
record at the end governs the final status.

## 2026-11-16 Implementation

The ordinary source enumeration path now independently supports one required
immutable actual String string parameter and one immutable shared formal
exact-base-valued property. Case arguments must be plain String literals;
checked shortcut and explicit formal refinements share one virtual slot.
The private base owns a final field and concrete string getter. A typed
StringLiteral super argument survives expression sequencing and emission with
its original location. Existing private lazy case holders remain the only
allocation owner; getter bodies are ordinary methods and never initialize cases.

VerifiedComparisonUnit binds all four original top-level declarations, the
three anonymous classes, case membership, Object.string refinement, formal
and actual getter relationships, literal labels, original return targets and
owner-specific metadata (Comparable see, by/tagged/since). LanguageBootstrap
checks the actual parser bytes before parsing. Ordinary and prepared checking
attach a fresh invocation-owned capability. Public result constructors leave it
absent. Selection uses checked type/value/named-import identities, including
aliases, and brings in the complete unit once. Comparable is not executable.

ReferenceObjectCompilerTest covers the exact original six-line oracle,
all three typed original expressions at lines 25/31/37, field read, virtual
slot, source map and javap evidence, concurrent opposite-case first reads and
reciprocal getters, the exact Direction oracle, effectful receivers/getters,
short-circuit silence, state-only/formal-only source shapes and declaration
order. Selection covers any genuine declaration, aliases, type-only use,
no-use, homonyms and a matching supplied source label. Located rejection cases
remain independently checked even in unused declarations. GenericReferenceCompilerTest
extends the existing original-singleton generic storage/function family.
OriginalAndOrTest extends both checker routes, fresh identities, detached
public results and all six parser-byte pins. Relocated CompileCommandTest
adds the exact class/JAR oracle, empty runtime stderr, java.base-only jdeps,
new-output rejection and preservation of existing published bytes.

Focused validation passed: the complete ReferenceObjectCompilerTest family
plus the relocated Comparison CLI case (2m11s reported by Gradle); the affected
OriginalAndOrTest/generic/original-Comparison cases (14s); final Direction
evaluation case (6s). Earlier focused failures were test expectations: a
self-singleton super read was a frontend semantic error (replaced with valid
finished.string to reach the unsupported argument gate), and an existing output
correctly returns CLI input status 2 before semantic processing. Both are fixed
and re-executed. No production behavior was weakened for these expectations.

No original library file, API, native implementation, production dependency,
build/generator configuration, grammar or generated input was changed. The
existing five executable originals and their pins remain intact. New gain is
three real Comparison getters and one whole unchanged file, totaling eight
bodies/six complete files in admitted domains. Stored state and empty
initializers are counted separately. General initializer expressions/effects,
arbitrary superclass state/inheritance, unrelated reference getters,
Comparable/operators, Iterator and individual-body selection stay outside scope.

Completion evidence and both frozen candidate identities are recorded below. [Review handoff](../../specs/022-comparison-review-handoff.md).

## 2026-11-16 First clean run and measured feedback correction

The frozen first candidate passed all 322 tests (CLI 38, JVM 177,
typechecker 107), zero failures/errors/skips, exit 0, in **607.5361818 seconds**.
This exceeds the strict 600-second completion budget and is **not accepted
completion evidence**. Its 624 non-Markdown input hashes matched before/after;
manifest SHA-256 `24e5995a24329dd9020904cdb748b0b5a5ea2150d5fecc6484987b7cab834fd8`.
The complete log, counts, reports, manifests and environment are retained in
ignored `build/m22-validation/attempt-1/`.

Compared with the recorded refactor run, the five added JVM tests took 38.533
summed seconds; existing JVM tests drifted by +64.688 seconds across older
families. The largest existing delta was +6.914 seconds in
projectedCallableSubstitutionStopsBeforeEmission. CLI totaled 108.288 testcase
seconds; JVM 698.291 across two workers; typechecker 79.566. These sums are
not wall time. The late JVM worker was RUNNABLE in ordinary bootstrap semantic
analysis, not stalled on host I/O; its thread dump and per-test cost comparison
are preserved. No claim of a general causal slowdown is made.

The new shape-rejection case alone cost 22.962 seconds because ten independent,
frontend-valid declarations each bootstrapped the language again. It now supplies
those unchanged declaration strings in distinct checked packages in one batch.
Each source has its own assertion for the expected unsupported cause, exact
source name, line 1 and a positive column; accepting or masking any case fails
its own assertion. Missing-formal, abstract-construction and scalar-print checks
remain separate. The batch still rejects before emission/publication and leaves
the destination absent. No coverage, deadline, test task or production behavior
changed. Focused feedback freshly passed this case in 7.431 testcase seconds
(Gradle 9 seconds), saving approximately 15.5 testcase seconds relative to the
first full run. Only this test input file changes between candidate 1 and the
refrozen candidate 2; a new clean timed completion run follows.

## 2026-11-16 Final frozen validation and review handoff

Candidate 2 passed the same clean offline completion command in
**565.35895 seconds**, exit 0, with **322 fresh tests** (CLI 38, JVM 177,
typechecker 107), zero failures/errors/skips. This is 34.64105 seconds under
the strict budget. All 26 actionable tasks executed. The final shape-batch case
cost 6.843 seconds. Full measured context, the over-budget first run and coverage
changes are in the [development-feedback record](development-feedback.md#2026-11-16-m22-comparison-clean-completion).

The 624 non-Markdown input hashes and file inventory match exactly before and
after completion. Manifest SHA-256:
`3bcdd84e1d71e99f644294eb816ad95ddff43dc1f899751d0a3111db71c68aeb`.
It includes three additions (VerifiedComparisonUnit.java and two CLI fixtures)
and no deletions. Baseline remains `e0122ba`; nothing is committed or staged.
See ignored `build/m22-validation/inputs-before.json`, `inputs-after.json`,
`attempt-1/`, `attempt-2/`, completion logs/JSON, counts and archived XML reports.
No code, build, test or fixture changes followed this completion run.

The supplemental archived staged-CLI caller independently reproduces exact stdout
`larger\nsmaller\nequal\ntrue\ntrue\nfalse\n` from class directories and an
executable JAR, exit 0 and empty stderr. jdeps reports only java.base. The
integrated suite already executed this contract. In archived generated code the
base is `$t0`, the final String field is `$field$b8`, string getter `$b5` and
formal/actual reversed slot `$b4`. Original line 25 returns this; line 31 invokes
`$t3.$instance()`; line 37 invokes `$t2.$instance()`. Their map rows remain at the
original source path/line/column. javap shows base-slot invokevirtual, stored-field
getfield and lazy case accessors; no inverse table or Java enum substitutes for
the original bodies. Artifacts and commands are in `build/m22-validation/oracle/`.

Explicit byte comparisons establish six unchanged executable originals in the
Fenix resources and staged typechecker JAR, including Comparison's 1,287-byte
accepted pin. Source/native adaptations are zero. Only that explicit provenance
comparison reads the reference Git checkout; build/compiler execution uses Fenix
sources/staged JARs. No OS access-denial/trace claim is made.

The [review handoff](../../specs/022-comparison-review-handoff.md) names the exact
candidate and review seams. Independent review has not been claimed by the
implementor. Review round 1 is pending. The milestone remains open, with no
closure or commit authorization. The successful timing is one observed normal-host
measurement; its 34.64105-second margin is recorded without a repeatability claim.

## 2026-11-16 Independent review round 1

**CHANGES REQUIRED.** One P2 finding concerns the failure path of the new concurrency test.
In `ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit` (lines 103–115),
a timeout from either future unwinds into `ExecutorService.close()`, which waits for both
non-daemon workers to terminate. A reciprocal class-initialization deadlock never releases
them. Reciprocal getter invocations also run on the test thread outside the timed futures.
A regression could therefore hang the suite indefinitely. Current generated code completed
successfully.

Reproduced independently on Temurin 25 with two intentionally mutually initializing
test classes, a barrier and the same fixed-pool/try-with-resources pattern. A one-second
future timeout fired, cleanup never returned, and the four-second child-process deadline
killed the JVM. Reproducer: `javac build/m22-validation/review-1/CloseProbe.java`,
then `python build/m22-validation/review-1/timeout.py`. Sol should bound the entire
first-read and reciprocal-getter exercise, including cleanup, and preserve the fresh loader,
alias/identity assertions and initialized labels. A child with an enforced process deadline
or bounded daemon workers with nonblocking shutdown can provide that bound. Verify that a
deliberate cycle reports failure and the enclosing runner exits within its deadline, then
run the affected case and follow the project validation policy for the changed candidate.

Review independently rehashed the 746-file inventory and 624 frozen non-Markdown inputs,
including three additions and zero deletions. Both manifests matched the handoff.
All six upstream Git blobs matched the resources and staged JAR. The attempt-2 XML had
38 CLI, 177 JVM and 107 typechecker tests with zero failures/errors/skips. The wrapper
log recorded 26 executed tasks, exit 0 in 565.35895 s. The ten batched negatives each
assert their own source, line, positive column, diagnostic origin and cause-specific message.
Ordinary and prepared semantic paths attach fresh capabilities. Public result reconstruction
detaches them. Checked identities govern selection, metadata ownership and lowering.
The archived bytecode and mapped original lines 25, 31 and 37 show the direct this return
and the two opposite-case accessors, plus base-slot dispatch and the concrete field getter.
Class-directory and executable-JAR outputs matched the oracle, and jdeps reported java.base.

Three additional staged CLI compilations exercised uncovered combinations. One compiled and
ran with escaped tab, quote, backslash and Unicode labels and direct/inferred/base/generic
dispatch, including an M21 all-case string slot combined with the M22 formal. The other two
failed before output with empty stdout: partial case string provision at 5:27 and user
`tagged("Comparisons")` metadata beside genuine original selection at 2:1. Probe sources and
matching scripts live under ignored `build/m22-validation/review-1/`. The reviewer reused
the matching completion run. No source/build/test/fixture changed during review.
Phase: awaiting implementor fix and independent round 2. No closure or commit.

## 2026-11-16 Round-1 P2 concurrency harness fix

The round-1 finding is addressed in the test harness; independent verification
is pending in round 2. No production, build or Ceylon fixture changed relative
to the reviewed candidate 2. The delta is exactly ReferenceObjectCompilerTest.java
modified and test-only BoundedConcurrency.java added, with no deletions.

BoundedConcurrency.within places the entire fresh-loader first-read, reciprocal
getter, label/identity assertions and loader-close exercise on a daemon coordinator.
Its caller waits at most ten seconds. The two participant workers are also daemon.
Cleanup cancels the coordinator and calls shutdownNow without close or any await
termination. Thus a VM class-initialization wait that ignores interruption cannot
hold the JUnit caller or keep its process alive. All prior success assertions remain
inside the bounded exercise; AssertionError/Exception causes are propagated.

A permanent regression launches a standalone Java child using this same helper.
Two class initializers synchronize at a barrier while holding their own initialization
locks and then initialize each other. The one-second exercise deadline reports
TimeoutException; the main thread throws it uncaught, with no System.exit. The child
exited naturally with status 1 in **1.0643599 seconds**, empty stdout and the marker
`Both initializers started; bounded exercise timed out` plus TimeoutException on
stderr, under an external four-second watchdog. The permanent test enforces that
watchdog and bounds forced-termination cleanup to two more seconds if a future
regression prevents exit. Deliberately deadlocked classes never run in a Gradle
worker. In the full suite this regression took 1.066 seconds and the preserved
original Comparison case took 1.478 seconds.

Focused command passed both affected tests (4.462 summed testcase seconds,
Gradle reported 6 seconds):

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit' --tests '*ReferenceObjectCompilerTest.reciprocalInitializationFailureCannotHangTheRunner' --offline --console=plain
~~~

Task discovery with the same selectors and --test-dry-run succeeded. Discovery is
not execution evidence. The standalone reproducer command was
`java -cp jvm/build/classes/java/test org.eclipse.ceylon.fenix.jvm.BoundedConcurrency`;
its expected failure and external deadline are captured in cycle-probe.json.

This is a substantive test-only correction. The default non-production completion
command from the development guide was therefore run after freezing the inputs:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

It passed **323 fresh tests in 557.8027053 seconds**, exit 0, zero failures/errors/
skips: CLI 38, JVM 178, typechecker 107. All three participating test tasks freshly
executed; other tasks could remain incremental (3 executed, 19 up-to-date).
The budget margin is **42.1972947 seconds**. Environment remains Windows/ESPERANZA,
Temurin 25.0.4.1+1-LTS, wrapper 9.2.1, normal worker configuration and default
launcher deadlines. All 322 prior testcase identifiers are retained, with exactly
one new bounded-cycle case. No coverage, filter, exclusion or timeout was weakened.

The **625-input** non-Markdown before/after manifests and inventories match
exactly, SHA-256
`ee0f934c69698c4217b4c29e066d14d3f622414e3db7cbd7c1889f5daa2a3ec1`.
Relative to baseline e0122ba the additions are the Comparison capability, two CLI
fixtures and the test-only concurrency helper; no input was deleted. Relative to
the reviewed 565.35895-second candidate, only the two test sources above differ.
Production/generator/distribution evidence from that prior clean run remains
applicable to its unchanged inputs; the new unfiltered run validates the current
test inputs. The old 607.5361818-second over-budget attempt remains historical,
not accepted completion. No code/build/test/fixture changes followed this run.

Evidence: ignored `build/m22-validation/review-fix-1/` contains focused.xml,
discovery.log, cycle-probe.json, completion.log/JSON, counts.json, archived XML,
before/after manifests, delta-from-reviewed.json and test-identifier-delta.json.
The current all-file manifest including documentation is candidate-files.json in
that directory. Round 2 is pending. No milestone closure or commit is authorized.

## 2026-11-16 Independent review round 2

**APPROVED.** The round 1 P2 is resolved. The ten-second deadline covers fresh loader
creation, concurrent first reads, reciprocal getters, identity and label assertions,
participant shutdown and loader closure. The deadline runs on the test thread. Both
the coordinator and its participants are daemon threads, and neither cleanup path
waits for stuck workers. The deliberate-cycle child has its own four-second watchdog
and a bounded wait after forcible termination if it hangs.

On Temurin 25 the reviewer independently ran
`java -cp jvm/build/classes/java/test org.eclipse.ceylon.fenix.jvm.BoundedConcurrency`
under a four-second Python subprocess timeout. Both initializers entered. The JVM
exited naturally in **1.078 s**, status 1, empty stdout, with the expected
TimeoutException on stderr. The genuine Comparison success assertions remain in the
fresh suite. The review verification script and output are in
`build/m22-validation/review-2/verify.py` and `verify.log`.

The reviewer rehashed all **747** tracked/nonignored candidate files before recording
the verdict. Both **625**-input manifests matched the working tree and each other
(`ee0f934c69698c4217b4c29e066d14d3f622414e3db7cbd7c1889f5daa2a3ec1`).
The round 1 delta contains one modified test class and one added test helper,
with zero deletions. Production, build and fixtures match the clean 565.35895 s
candidate reviewed in round 1. The revised unfiltered suite passed **323 tests in
557.8027053 s**, exit 0. Its XML includes every prior test identifier and the one
new deliberate-cycle test, with zero failures, errors or skips. The reviewer
reused these matching completion runs. No actionable findings remain.

**Phase: awaiting user closure.** M22 remains open. No staging or commit occurred.

## 2026-11-16 Milestone closure

The user explicitly requested **"close and commit"** after independent Astra Medium
review round 2 returned APPROVED with no actionable findings. M22 is closed within
accepted spec 022: the whole unchanged original Comparison unit, one optional
literal-initialized immutable actual String property and one optional exact-base
formal getter on same-batch non-generic enumerated bases, with checked singleton
refinements and existing per-application/per-loader lazy ownership. The three
original reversed getters add one complete unchanged file, totaling eight original
bodies in six files within admitted domains. Stored properties and empty
initializers are counted separately.

Before recording closure, verified HEAD e0122ba and every one of the **747** files
in the approved post-verdict inventory, its exact seven additions and zero
deletions. The reviewed inventory SHA-256 is
`0f362311638eaf27939d64e7369ea20253a1e0a65fa4032c924fa7555bbbedab`.
All **625** validated non-Markdown inputs match the before/after manifest
`ee0f934c69698c4217b4c29e066d14d3f622414e3db7cbd7c1889f5daa2a3ec1`.
No unrelated changes or preexisting staged files were present. Verification is
retained in ignored `build/m22-validation/closure/verification.json`.

Closure reuses the independently verified fresh **323-test** unfiltered run in
**557.8027053 seconds**, exit 0, zero failures/errors/skips (CLI 38, JVM 178,
typechecker 107). Production/build/fixtures remain identical to the clean
**565.35895-second** generator/distribution run. The reviewer independently
observed the deliberate-cycle child exit naturally with TimeoutException in
1.078 seconds. [Review round 2](#2026-11-16-independent-review-round-2) and
[validation](development-feedback.md#2026-11-16-m22-p2-concurrency-harness-validation)
record the evidence. Closure changes documentation only; no full suite rerun is
needed for the matching validated implementation. The staged implementation is
checked against those reviewed inputs before committing.

All six executable original resources, public APIs, headers and metadata remain
unchanged; source/native adaptations are zero. General initializer expressions/
effects, arbitrary superclass state, unrelated reference getters, shared-library
ownership, individual-body selection, Comparable/operators and Iterator execution
remain separate decisions. Closure authorizes no next implementation milestone.
