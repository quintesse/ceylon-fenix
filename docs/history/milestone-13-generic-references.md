# M13 candidate: generic reference transport

## 13.1 Post-M12 investigation and unapproved proposal (2026-11-12)

The user requested investigation/planning only, with documentation updates and no
M13 implementation, scope expansion, closure or commit. Startup verified clean
worktree/index and HEAD `61902695fc2a8675bdd9b5d4a32cca0a99a896ba`
(`feat(jvm): support bounded lazy conditional expressions`). M1–M12 remain closed.
Read AGENTS, PLAN, README, the library-reuse report, relevant specs/source and M12
§§12.5–12.7; no broad historical reread or reopening of M12 was needed.

The [investigation](../../specs/013-generic-references-investigation.md) compares
generic reference transport, captured callables and instance initialization/state
against R2–R4 and actual original bodies. Recommend the
[bounded generic-reference proposal](../../specs/013-generic-references.md),
including reference properties, top-level generic functions, invariant containers,
covariant producer interfaces and result-only bridges. Private erased application
representation is proposed, not a permanent library ABI. Four runnable checkpoints,
exact acceptance oracle and validation matrix are specified. **All remain unapproved.**
No complete unchanged original implementation closure is promised or demonstrated.

Legacy HEAD was `060c4faecbcf0f334565832354683b4bb1d31e2c`, with only untracked
`PROJECT_OVERVIEW.md` reported by status. Read that map and maintained library
sources; neither checkout's production sources were changed. No copied library
code, API change, runtime dependency, native adaptation or seed was introduced.

### Reproducible executed checks

From the Fenix root, on Windows/Temurin `25.0.4.1+1`:

```powershell
git status --short
git log -1 --oneline
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/013-generic-references/run.py --jdk $env:JAVA_HOME
git -c core.whitespace=cr-at-eol diff --check
```

Staging exited 0; 14 tasks up-to-date, no clean rebuild or test execution.
The initial boundary-only run succeeded at
`build/investigation-013/20261112-161142-93507710/`.
After adding the representation and existing-feature controls, the complete runner
exited 0 at `build/investigation-013/20261112-161305-d9e11f48/`:

| Measurement | Observed result |
| --- | --- |
| Eight synthetic source batches | All parse; seven independently typecheck; intentionally invalid invariant assignment fails with semantic code 2100 |
| Canonical applied member models | Declared T resolves to Label/Box<Label> property types and Named()/Label() method-reference types in caller context |
| 16 API rejection runs | Both source orders for every batch; no emitter/publication invocation, empty artifact inventories and no output directories |
| Actual compiler phase | Generic/callable forms reject original syntax and do not call checker; reference-property/initialization cases reach checker then reject typed admission |
| Canonical CLI | Exit 1, empty stdout, located unsupported-syntax diagnostics, no output/staging |
| Handwritten Java prototype | javac/run exit 0; exact 12-line oracle and identity assertions; javap shows Object-returning ACC_BRIDGE method on Fixed |
| Unchanged Fenix squares control | Compile/run exit 0; exactly `sum of squares: 55`, `true`, `-2`, `-1` on separate lines |

The full runner recorded 10 process invocations, all expected exits; its summary,
commands, copied inputs, hashes and logs are in that evidence directory. The two
API orders are not evidence of traversal permutation (source validation sorts).
The prototype is not Fenix generic execution; independent semantic success is not
backend success; squares executes no new feature. No failing experiment was hidden
or repaired by changing production code.

Compiler experiments use only copied local compiler/launcher/synthetic inputs.
A source search for `ceylon-eclipse|ProjectsOther` across production Java and root
build/wrapper configuration found no matches (rg exit 1). Staging/experiment argv
contain no sibling path; reference inspection alone used the sibling. This is
source/argv isolation evidence, not an OS filesystem/network-denial experiment.
The M12 full-suite and acceptance results remain historical evidence in §12.5–12.6;
they were not rerun for this planning-only task.

PLAN now points to review/approval of this proposal and lists its pending scope/
representation decisions. The history index links this record.
`python build/audit-planning-013.py` passed: 84 local documentation links across
13 changed/new files, all 10 expected command exits, copied-input hashes and
candidate/probe source identity, unchanged HEAD, empty index and unchanged
production sources. Result: `build/audit-planning-013.json`. Whitespace checks,
including new untracked text files, passed. The audit is local handoff evidence;
the tracked experiment runner is the reproducible behavior probe.
No implementation, acceptance, independent review, closure or commit of M13 is claimed.

## 13.2 User acceptance and implementor handoff (2026-11-12)

The user explicitly stated: “M13 proposal accepted for implementation. Give me
instructions to pass to an implementor model.” This accepts spec 013's full bounded
scope, private erased representation with separate logical/applied types, result-only
bridges and all four runnable checkpoints. It supersedes the earlier pending-approval
status; it does not authorize excluded neighboring features, library changes,
new dependencies, milestone closure or a commit.

Prepared the [implementor handoff](../../specs/013-generic-references-implementation-handoff.md)
to carry implementation through validation and readiness for independent review.
Updated current spec/PLAN/history-index status. Historical investigation, rejection
and handwritten-prototype evidence remain unchanged. At handoff HEAD is still
`61902695fc2a8675bdd9b5d4a32cca0a99a896ba`; planning documents and synthetic probes
remain intentionally uncommitted. No production implementation was started.

Handoff validation is documentation-only: checked local links, whitespace, baseline
experiment-file preservation, unchanged HEAD and empty index. No compiler tests
were rerun; §13.1 remains the planning evidence, not M13 implementation validation.

## 13.3 Implementation and validation (2026-11-12)

Implemented all four accepted checkpoints without changing the canonical candidate,
library sources/APIs, dependencies or publication architecture. HEAD remained
`61902695fc2a8675bdd9b5d4a32cca0a99a896ba`; the pre-existing uncommitted M13
planning/specification/experiment files were preserved. M13 remains open and has
not been independently reviewed or committed.

The invocation-owned IR now distinguishes erased generic transport (`Object`) from
concrete generated reference carriers. Typed admission accepts bounded type parameters,
validates every concrete application recursively, admits invariant classes/functions
and invariant/out interfaces, and rejects defaults, constraints, contravariance,
covariant classes and generic members. Reference properties/state use existing
generated carriers when concrete and Object when parameterized. Calls and member
reads retain their raw virtual slot carrier, then apply a checked concrete-reference
cast at the caller boundary when the frontend applied type requires it.

Refinement comparison now uses frontend typed references after container substitution,
keeping root slot identity separate from implementation identity and applied result.
Exact substituted signatures are required. Parameter-carrier adaptations and further
covariant refinements reject. Concrete results may implement erased Object-result
slots; ordinary javac emission supplies the verified synthetic covariant result
bridge. Each source declaration still emits one type/body; no specialization,
descriptor, wrapper, scalar boxing, null fence or runtime input was added.

### Checkpoints and focused tests

`GenericReferenceCompilerTest` exercises immutable reference properties, explicit
and inferred generic transport calls, multiple parameters, nested invariant boxes,
distinct source actuals, covariant producer views, substituted dispatch, the full
canonical oracle, result bridge descriptors, declaration aliases, same-spelled
types in different packages and reversed source ordering. Its final focused run
passed five tests after the clean suite. Existing negative suites were
updated only where M13 intentionally changed the boundary. The following historical
runner negatives were replaced with adjacent exclusions:

- M8/M9 immutable reference state became positive; nullable reference state remains negative.
- M10/M11 direct reference getters became positive; reference-valued conditionals remain negative.
- M11 generic result dispatch became positive; parameter-carrier adaptation remains negative.
- M12 top-level generic transport became positive; generic member methods remain negative.
- Old blanket generic declaration negatives became String/scalar actual, variant-class,
  contravariant-interface or default-type-argument negatives.

One production run exposed an actual backend defect: an ignored generic invocation
was wrapped in a Java cast, which is not a legal Java statement expression and
caused internal exit 3. Lowering now omits result adaptation only in statement
position while retaining receiver/argument/body evaluation. The abrupt-completion
matrix and focused test retain this regression. Earlier runner attempts also found
obsolete negative fixtures and assertion spelling/coordinate errors; those were
corrected without changing the accepted candidate or relaxing the boundary.

### Executed validation

All commands ran from the Fenix root with Temurin `25.0.4.1+1` and exited 0 in
their final form:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
python specs/experiments/007-bounded-loops/run.py --jdk $env:JAVA_HOME
python specs/experiments/008-reference-objects/run.py --jdk $env:JAVA_HOME
python specs/experiments/009-interface-implementations/production.py --jdk $env:JAVA_HOME
python specs/experiments/010-interface-properties/production.py --jdk $env:JAVA_HOME
python specs/experiments/011-interface-chains/production.py --jdk $env:JAVA_HOME
python specs/experiments/012-conditional-expressions/production.py --jdk $env:JAVA_HOME
python specs/experiments/013-generic-references/production.py --jdk $env:JAVA_HOME
```

Observed results:

| Gate | Result / evidence |
| --- | --- |
| Clean offline regeneration/check/staging | 24 tasks executed in 13m22s; 259 tests, 0 failures/errors/skips |
| Base JVM acceptance | Exact squares output; [evidence](../../build/acceptance-jvm/20261112-171254-685f66c1/) |
| Java interop | 190 processes, copied five-JAR distribution, 42 directory/JAR outputs; [evidence](../../build/acceptance-java-interop/20261112-171308-840f5d79/) |
| M6 / M7 / M8 | 26 / 35 / 40 processes; evidence under `build/experiments/006-nullable-text/20261112-181724-e77eb71e`, `build/acceptance-loops/20261112-181817-b42bee43`, `build/acceptance-reference-objects/20261112-181951-9987c03e` |
| M9 / M10 | 331 / 164 commands; evidence under `build/acceptance-interface-implementations/20261112-182530-8c1031ae` and `build/acceptance-interface-properties/20261112-183749-47b396aa` |
| M11 | 341 commands, 280 API rejections, exact 25-line oracle; `build/acceptance-interface-chains/20261112-184758-5ca494ca` |
| M12 | 308 commands, 238 API rejections, exact 26-line oracle and deterministic long-chain regression; `build/acceptance-conditional-expressions/20261112-190304-c76a7f1a` |
| M13 | 78 commands, 18 CLI negative families, 36 API rejection batches, exact 12-line oracle; `build/acceptance-generic-references/20261112-193507-796c450a` |

The M13 runner uses a copied five-JAR compiler distribution, copied sources,
recorded hashes/argv, an empty home and application runtime classpaths containing
only generated classes (plus an explicit local throw helper where required). Both
class-directory and executable-JAR canonical launches exit 0 with empty stderr and
the exact oracle. `jdeps` reports `java.base`. Inventory is exactly Program plus
Named, Source, Forward, Label, Box and Fixed; two Box applications share one
physical Box class. `javap` reports one `ACC_BRIDGE` Object-result method on Fixed,
with both typed and Object descriptors and no boxed Long. Reflection verifies
transport identity. Source-map checks cover generic declarations, reference
properties and call sites. This is copied-input/argv/hash isolation, not OS-enforced
filesystem or network denial.

The production matrix additionally covers multiple type parameters, explicit and
inferred calls, nested storage, unused legal bodies, deep/fixed parent substitution,
out upcasts, receiver/argument/body order, repeated reads and snapshots, lazy skipped
paths, throws in receivers/arguments/getters, located semantic/typed/syntax failures,
whole-batch fail-fast hooks, empty artifacts, and collision checks for all seven
generated binaries. M12's deterministic expression-region regression remains in
the clean suite and production gate.

No sibling checkout or generated legacy artifact is used by build/compiler commands.
No original `ceylon.language` file is compiled or changed, and zero complete unchanged
original-library implementation closures are demonstrated. The historical
`run.py`, `BoundaryProbe.java` and `ErasedPrototype.java` remain baseline rejection,
frontend and handwritten-representation evidence; only `production.py` records
actual M13 Fenix execution. See the [independent-review handoff](../../specs/013-generic-references-review-handoff.md).


## 13.4 Independent review (2026-11-12)

Reviewed the uncommitted M13 implementation against spec 013 at HEAD
`61902695fc2a8675bdd9b5d4a32cca0a99a896ba`. M13 remains open: one P2
admission defect requires correction and follow-up review. No implementation
changes, closure or commit were performed during review.

### P2: opaque type parameters bypass the stringification boundary

`scalar` now gives type parameters `Kind.ERASED`, but `scalarValue` rejects
only `Reference`. Consequently the intrinsic `print` accepts an opaque T.
The following program compiles successfully and prints a Java object identity
string (`org.eclipse.ceylon.fenix.generated.Program$$t0@...`):

```ceylon
class Label() {}
void show<T>(T x) { print(x); }
shared void run() { show(Label()); }
```

Removing the call also leaves the unsupported generic body admitted. Spec 013
section 2 explicitly excludes stringification of T and requires unused bodies
to pass the same admission barrier. Reject erased values at scalar-only
operations, and cover both invoked and unused generic print bodies with
pre-emission rejection tests. Do not implement object stringification as a fix.

Reproduction (from repository root, Temurin JDK 25; use a fresh output path):

```powershell
$reviewJava = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang/bin/java.exe'
& $reviewJava -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m13-review-print --entry run build/m13-review-probes/print.ceylon
& $reviewJava -cp build/m13-review-print/classes org.eclipse.ceylon.fenix.generated.Program
```

The source shown above is retained in ignored `build/m13-review-probes/print.ceylon`;
copy it there when reproducing from a fresh checkout. The unused control is
`print-unused.ceylon`. Additional executed probes passed nested parent substitution
(`A<Box<U>>`), concrete result bridges and inherited same-carrier generic method
forwarding. Equality and interpolation of unconstrained T were correctly rejected
by frontend optional-type diagnostics; the confirmed bypass is `print`.

### Independent validation

The M13 production runner passed freshly: 78 commands, 18 CLI negatives,
36 API rejection batches, and the exact 12-line class/JAR canonical oracle.
Evidence: `build/acceptance-generic-references/20261112-194702-71c11ea1/`.
Command: `python specs/experiments/013-generic-references/production.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang`.
These existing tests do not cover the reproduced generic-print defect.
The review additionally inspected the M8–M12 negative-fixture replacements;
standalone older production runners were not repeated in this review.

`./gradlew.bat check :cli:prepareCompiler --offline --console=plain` with the
JDK above passed in 8m11s: the JVM test task executed freshly (124 tests,
zero failures/errors/skips); the other 19 tasks were up-to-date. This was not
a clean regeneration run, and CLI/typechecker test results were cached.
`git -c core.whitespace=cr-at-eol diff --check` also passed.


## 13.5 P2 generic-stringification admission fix (2026-11-12)

The user authorized correction of the §13.4 P2 admission defect, focused regressions,
offline checking and M13 production acceptance. M13 remains open; independent
follow-up review is requested. Closure and commit remain unauthorized. The existing
uncommitted M13 implementation and unrelated work were preserved.

`ScalarLowering.scalarValue` now rejects `Kind.ERASED` alongside source references.
Both invoked and unused `void show<T>(T x) { print(x); }` bodies therefore fail
with a located `UNSUPPORTED` diagnostic before emission or publication, rather than
exposing Java object identity strings. The adjacent equality guard had the same
reference-only exclusion and now also excludes erased values. Source inspection
confirmed that unary/arithmetic/logical operations, scalar conditional branches,
text defaulting and Java parameter consumption already require specific admitted
carriers. `nonNull` remains a nullability check; generic argument/return/state
transport continues to admit erased carriers intentionally. No frontend bounds,
stringification implementation, runtime inputs or scope were changed.

The focused regression covers invoked and unused bodies alone and in mixed valid
batches in both orders (six API compilations). It requires unsuccessful results,
empty artifacts, absent output, one `UNSUPPORTED` diagnostic at `bad.ceylon:2:21`,
and fail-fast emitter/publication hooks. The positive checkpoint test now explicitly
prints Integer, Boolean and String values while retaining generic calls, nested
containers and reference transport. Production acceptance adds both print negatives,
mixed valid source in both CLI/API orders, exact API file/line/column/message checks,
CLI exit 1 with empty stdout/no output or staging, and the same fail-fast hooks.
The production transport positive also prints all three scalar types.

Validation commands run from `ceylon-fenix` with Temurin OpenJDK 25.0.4.1+1:
`JAVA_HOME=C:/Users/tako/.jbang/currentjdk`, resolving to
`C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang`.

```powershell
java -version
./gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --offline --console=plain
./gradlew.bat check :cli:prepareCompiler --offline --console=plain
python specs/experiments/013-generic-references/production.py --jdk $env:JAVA_HOME
git -c core.whitespace=cr-at-eol diff --check
```

The first focused attempts caught test-authoring mistakes (the diagnostic accessor
is `sourceName()`, and the print column is 21, not 20). After correcting those
assertions the focused run passed freshly: six tests, zero failures/errors/skips,
36s, two tasks executed and ten up-to-date. The inspected XML timestamp is
`2026-11-12T21:31:27.166Z`; log: `build/m13-p2-focused.log`.

The offline Gradle check/staging gate passed in 12m21s: 20 actionable tasks,
five executed and fifteen up-to-date. Fresh XML reports contain 125 JVM tests
and 35 CLI tests, all with zero failures/errors/skips. JVM report timestamps span
`2026-11-12T21:34:37.846Z`–`21:43:15.037Z`; CLI timestamps span
`21:32:15.331Z`–`21:34:36.765Z`. The six-test generic suite passed again in the
full run (timestamp `21:35:12.779Z`). Typechecker tests were **UP-TO-DATE**:
101 passing tests in existing reports dated `17:11:23.974Z`–`17:12:26.920Z`,
not fresh execution. Model has no tests. Thus 160 tests executed freshly in the
full check, with 101 cached results; the earlier focused six are repeated within
the JVM total. This was not clean regeneration; generator/compile tasks were
up-to-date except test compilation. Log: `build/m13-p2-check.log`; reports:
`jvm/build/test-results/test/` and `cli/build/test-results/test/`.
`git -c core.whitespace=cr-at-eol diff --check` passed. The earlier standalone
M1–M12 production runners were not repeated for this fix; the full Gradle suite
and M13 runner are the executed regression gates.

The M13 production runner passed freshly with 82 commands, 20 negative families,
22 CLI rejection invocations and 40 API rejection batches. Both generic-print
families report `boundary=typed`; all four CLI invocations exit 1 with empty stdout,
at `bad.ceylon:1:35` (invoked) or `bad.ceylon:1:19` (unused). The API probe reports
`PASS 40 rejected API batches; no emission/publication`, including exact located
`UNSUPPORTED` diagnostics for both new families in both orders. There are no
negative output or staging directories. Canonical class/JAR launches in both
orders retain the exact 12-line oracle, identity, seven-binary inventory, one
result bridge and `java.base` dependency checks. All 82 recorded exits match
their expected results. Copied compiler JARs were byte-compared against the
staged distribution after execution and match; recorded argv contains no sibling
checkout path. Evidence:
`build/acceptance-generic-references/20261112-223627-4da81d01/summary.json`,
`commands.json`, `input-sha256.json`; log: `build/m13-p2-production.log`.
The runner used the already staged compiler distribution while the full JVM
suite finished; no compiler sources or staged JARs changed during those runs.

No original library sources/APIs, dependency policy or generated runtime support
changed. No complete unchanged original-library implementation closure is claimed.
The sibling checkout was not used by the fix or validation commands; existing
source/argv inspection and copied-distribution execution are not OS-enforced
filesystem/network denial. Broader generic operations and original-library closure
remain outside M13. The equality change is a defensive admission correction;
frontend optional-type diagnostics still reject unconstrained generic equality
before lowering, as observed in §13.4. Independent follow-up review must assess
this fix before any milestone closure or commit.


## 13.6 Independent P2 follow-up review (2026-11-12)

The §13.4 P2 finding is resolved. Inspected the erased-value rejection in
`scalarValue`, the adjacent equality guard, the invoked/unused mixed-batch
regressions and the production CLI/API additions. No remaining actionable
findings were identified in this follow-up review. Generic transport is unchanged;
no library/runtime scope expansion was introduced. M13 is not closed or committed.

Fresh independent validation used Temurin JDK 25.0.4.1+1 from the repository root:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' :cli:prepareCompiler --offline --console=plain
git -c core.whitespace=cr-at-eol diff --check
```

The focused suite executed freshly: six tests, zero failures/errors/skips.
Gradle passed in 38s with one task executed and fifteen up-to-date. The suite
checks both invoked and unused generic print bodies alone and in mixed batches
in both orders, exact located UNSUPPORTED diagnostics, empty artifacts and
fail-fast emitter/publication hooks. Its positive executions retain scalar
printing, generic transport, canonical output and result bridge checks.

Three additional fresh CLI probes cover invoked and unused top-level generic
print bodies and an unused class method printing its owner's type parameter.
All exit 1 with empty stdout, located stringification errors and no destination.
Sources, exact commands and results are retained in ignored
`build/m13-p2-followup-d807164f/results.json` and adjacent `.ceylon` files.
The whitespace check passed. No compiler/test code was changed during review.

The implementor's expanded production summary (82 commands, 22 CLI rejections,
40 API rejection batches) was inspected, not re-executed in this follow-up.
The full Gradle suite and clean regeneration were likewise not repeated; their
previous evidence remains separately recorded in §13.5. Closure and commit
remain subject to subsequent user authorization.


## 13.7 Milestone closure (2026-11-12)

The user explicitly confirmed “Close and commit M13” after the independent
follow-up review in §13.6. M13 is closed within the accepted scope of spec 013.
The P2 generic-stringification admission defect is fixed and independently
verified; no remaining actionable review findings were identified. Earlier
statements withholding closure/commit authorization remain historical evidence.

The closure includes the M13 implementation, its regression and production
fixtures, provenance/investigation material, usage documentation and milestone
records. It introduces no further compiler changes. Validation is the executed
evidence recorded in §13.3–13.6; no new full build is claimed for this documentation
closure. Commit preparation also checks whitespace and staged scope.

The next action is investigation and a concrete proposal for M14, using the
remaining library-reuse roadmap as guidance rather than blanket approval.
No next-phase implementation, library API/source change, runtime dependency or
scope expansion is authorized by this closure. No new complete unchanged original
library implementation closure is claimed.
