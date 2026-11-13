# M14 proposal: ordered instance initialization and private state

## 14.1 Post-M13 investigation and unapproved proposal (2026-11-12)

The user authorized investigation, reproducible probes and planning documents
after M13, expressly excluding M14 implementation, milestone closure and commit.
Startup verified a clean worktree/index and HEAD
`e8bbe4495210af15dbc0b64449742e9f8d35f8e1`. M1–M13 remain closed; M13's P2
generic-stringification correction and independent verification stand.
Read AGENTS, PLAN, spec 013, M13 history (including §§13.4–13.7), the library reuse
report/remaining R2–R5 roadmap, sibling architectural map, relevant frontend/backend
code, original library sources and pinned execution/initialization rules.

The [investigation](../../specs/014-instance-state-investigation.md) compares
ordered instance state, captured callables, wider generic dispatch and early
library integration. Recommend the [spec 014 proposal](../../specs/014-instance-state.md),
with [implementor handoff](../../specs/014-instance-state-implementation-handoff.md),
three runnable checkpoints and exact synthetic acceptance oracles. All remain
**UNAPPROVED**. This advances private retained inputs, once-per-instance computation
and mutable iterator-state shapes without importing a partial library or claiming
that ChainedIterator/CycledIterator/Singleton execute unchanged.

### Reproducible commands

Run from `E:\ProjectsOther\ceylon\ceylon-fenix`:

```powershell
git status --short
git rev-parse HEAD
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
java -version
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/014-instance-state/inspect_sources.py --legacy ../ceylon-eclipse
python specs/experiments/014-instance-state/run.py --jdk $env:JAVA_HOME
git -c core.whitespace=cr-at-eol diff --check
git diff --cached --name-only
```

The tools used Temurin OpenJDK `25.0.4.1+1`. Offline prepareCompiler passed with
14 tasks **UP-TO-DATE**, no fresh compilation, regeneration or tests. The checked-in
experiment scripts reproduce all new probes; full clean/regression suites were
not run for this planning-only change. Their future commands are in the handoff,
not claimed as current validation.

### Pinned source investigation, not compiler execution

`inspect_sources.py` verified sibling HEAD
`060c4faecbcf0f334565832354683b4bb1d31e2c` and only untracked
`PROJECT_OVERVIEW.md`. It hashed 26 pinned blobs for state/callable/generic examples,
their protocol/native seams and initialization semantic rules; each working source
matches after newline normalization. It records byte-exact equality separately.
Read-only git/source commands and hashes are in:
`build/investigation-014-sources/20261112-221753-98bffa49/source-evidence.json`.

The same script newly traverses the **previously recorded** backend-neutral semantic
file graph; it does not regenerate frontend edges or emit library classes.
ChainedIterator/CycledIterator/Singleton/Entry/not/functions each reach 150 files
including themselves and belong to the 150-file SCC; compose reaches 151 and has
a singleton SCC. Direct targets number 6/7/15/9/3/3 respectively; compose has 4.
These counts include semantic/annotation edges, not a minimal executable JVM
closure. The original native/generated/metamodel cycle remains a separately
measured historical graph. Source inspection traces the concrete edges in the
investigation and does not turn historical graph evidence into a new runtime test.

### Frontend and current backend boundary probes

Initial run: `build/investigation-014/20261112-221628-4bb5bd54/`.
It passed 14 parse cases, 12 independent semantic positives and two expected
semantic negatives; 28 mixed API rejection batches; one CLI candidate rejection;
and the M13 class/JAR control. No failure occurred. Subsequently added explicit
checkpoint fixtures are included in the final expanded run recorded below.

Final expanded run: `build/investigation-014/20261112-222453-59e7e36f/`.
All 16 cases parsed, 14 independently typechecked, and the two intended semantic
negatives failed as expected. All 32 mixed API batches rejected before emission/
publication. The CLI candidate rejection and unchanged M13 class/JAR control
passed again. All ten subprocess exits matched their expected results (including
the intentional CLI exit 1). `commands.json`, `input-sha256.json`, `summary.json`
and per-command stdout/stderr are retained there. No compiler source changed
between these runs; the expansion only added the two explicit checkpoint fixtures.

The canonical three-file proposal parses and independently typechecks. Current
Fenix original syntax admission also succeeds, but typed admission rejects the
private parameter at `impl/Cell.ceylon:8:22` with
`State requires shared immutable required constructor properties`. CLI exits 1,
stdout is empty, and no destination/staging is created. Separate valid probes
show eager body fields, member mutation and initializer statements rejected today;
the constructor's first diagnostic alone would not establish all those boundaries.

Closure source independently typechecks but rejects in original-syntax admission
(FunctionType/FunctionArgument), so the compiler checker is not entered for it.
Generic member, scalar generic actual, shared variable, late and top-level value
probes reject at typed admission. The unused generic print P2 control remains
rejected before emission. Forward field access fails semantic checking at
`run.ceylon:1:17`; self escape fails at `run.ceylon:1:33`, preserving the original
messages. Every API batch includes a valid unused source and is tested in both
input orders with fail-fast emitter/publication hooks, unsuccessful results,
empty artifacts and located diagnostics. Reversed argv is not claimed as actual
source traversal permutation because source validation sorts inputs.

### Actual Fenix execution and prototypes

The unchanged **M13** canonical program was compiled with a copied five-JAR
distribution and copied sources, then launched using generated classes only and
again as an executable JAR. Both exit 0, stderr empty, exact original 12-line
oracle; jdeps reports `java.base`. Copied compiler JARs match staged bytes after
execution. Commands and input hashes are retained in the evidence directories.
The probe Java class is test harness code invoking real Fenix, not a handwritten
representation implementation of Cell.

There was **no handwritten M14 prototype**, no M14 Fenix execution and no original
library compilation/execution. The proposed M14 26-line oracle is reasoned from
the checked source and language semantics, not observed executable output.
Historical M13 Java prototypes were not rerun or relabeled as Fenix behavior.

Compiler/build commands used Fenix inputs, with no sibling paths in compiler
argv; only the deliberately separate read-only source investigation accessed the
sibling. Empty user home, scrubbed Java environment, copied artifacts and recorded
hashes/argv support isolation; no OS-enforced filesystem/network denial is claimed.
No compiler sources, generated-source inputs, build configuration, library files,
runtime dependencies or public APIs changed. No seed, .car, repository lookup,
legacy infrastructure or new module policy was introduced. Original-library
implementation closures newly demonstrated: **zero**.

### Planning artifact validation

Updated PLAN's next action and open decision, and added proposal, comparison,
proposed handoff, history/index links and reproducible experiment inputs. A local
Python audit checked seven Markdown documents, 103 local link targets, balanced
fences, trailing whitespace, Python script syntax and exact equality of the
26-line oracle file with the spec's text block. It also verified unchanged HEAD
and an empty index. `git -c core.whitespace=cr-at-eol diff --check` passed.
This is document/probe validation, not compiler implementation validation or
independent milestone review. No production source or test was edited, no milestone
was closed, and nothing was committed.

## 14.2 User acceptance and implementor handoff (2026-11-12)

The user explicitly stated: **“Proposal accepted for implementation. Give me
instructions to pass to an implementor model.”** This accepts spec 014's exact
scope, private field/constructor representation with unchanged M13 erasure, and
all three runnable checkpoints as one milestone. Implementation and the specified
validation are authorized; no repeat approval is needed for these accepted choices.
M14 remains open. Library changes, broader scope, milestone closure and commit
remain unauthorized.

Updated PLAN, spec 014, the implementor handoff and history index to reflect
acceptance. Earlier unapproved language in §14.1, the investigation and baseline
experiment documentation describes their historical planning status; it does not
override this authorization. Preserve those baseline results, canonical fixtures
and oracle during implementation. Create separate M14 production evidence rather
than rewriting baseline rejection/prototype records.

This turn prepares handoff instructions only; no compiler implementation or test
changes were made and no compiler tests were rerun. Documentation whitespace and
local-link checks passed. HEAD remains `e8bbe4495210af15dbc0b64449742e9f8d35f8e1`,
with the existing uncommitted planning work preserved and an empty index.

## 14.3 Production implementation and validation (2026-11-13)

Implemented the complete accepted scope against HEAD
`e8bbe4495210af15dbc0b64449742e9f8d35f8e1`, preserving the pre-existing uncommitted
planning documents, experiments and canonical fixtures. M1–M13 remain closed;
M14 remains **open for independent review**, with no closure or commit.
Authorization is §14.2; no additional approval was requested.

### Implementation and runnable checkpoints

The change separates constructor parameters, typed storage declarations, optional
shared getter slots and ordered initializer statements in `ScalarIr.ObjectType`.
Storage records retain type, mutability and source location. `ScalarLowering`
binds parameters/direct eager attributes using frontend declaration identity;
private stored reads and writes have explicit owning-instance IR operations.
Shared immutable reads retain virtual getter dispatch. The emitter binds parameters
first, then executes lexical field initializers/statements in the constructor.
Immutable fields are private final; private variables are ordinary mutable fields.
No Java declaration-site initialization, state-holder class, setter, new carrier,
per-application specialization or runtime dependency was introduced.

Checkpoint 1's unchanged fixture executes `init / 3 / 3`; checkpoint 2 executes
`1 / 2 / 1`. The complete unchanged three-file canonical source executes its exact
26-line oracle. `ExpressionRegions` now also traverses constructor operations,
using the same lazy regions, snapshots and loop targets as existing bodies.
Private-field scalar/receiver snapshot programs also executed successfully in
`build/m14-extra-positives-8fd494e0/`, alongside inferred carriers and eager refinement.
RHS regions finish before field writes; earlier operands/receivers are captured
before later regions can mutate state. The M12 logical-operand single-traversal
fix and M13 P2 scalar-stringification guards are preserved.

The semantic frontend, syntax whitelist, compiler phase barrier and
isolation/publication implementation are unchanged. A production negative exposed
that the retained frontend accepts bare initializer `return;` in some forms.
Spec 014 excludes it, so typed admission now explicitly rejects return throughout
initializer statement regions, including nested control blocks. This is a located
UNSUPPORTED diagnostic, not a fabricated frontend semantic diagnostic. Forward,
indefinite, self-escape and other frontend-invalid cases retain semantic diagnostics.

### New evidence versus historical probes

`specs/experiments/014-instance-state/production.py` and
`ProductionAdmission.java` are new production acceptance tools. Historical
`run.py`, `BaselineProbe.java`, source investigation and their rejection results
remain unchanged. The new [production instructions](../../specs/experiments/014-instance-state/PRODUCTION.md)
explain the evidence categories. `InstanceStateCompilerTest` has six focused tests;
a fresh focused run passed all six (zero failures/errors/skips), with staging in
32 seconds. The final clean/full results are recorded below separately.

Canonical sources and both checkpoint source files match the SHA-256 values in
the pre-implementation investigation (`20261112-222453-59e7e36f`): **five unchanged
source files**. The exact spec/oracle equality, 26 lines and final newline were
checked again (`build/m14-fixture-audit.json`). A separate source audit found no
sibling reference in 23 build/JVM/CLI files (`build/m14-source-audit.json`). These
are hash/source inspections, not OS-enforced access-denial tests.

All executions described here use actual Fenix-generated code. The generated
`Retention.java` harness catches the explicit local throwing helper's exception
from an actual generated method and rereads state; `Identity.java` inspects actual
generated fields/references. They are handwritten **test harnesses**, not handwritten
representations or original-library implementation execution. New complete unchanged
original-library closures: **zero**. Library imports/edits/adaptations: **zero**.

### Development failures retained separately

The first broader production attempt (`20261113-001141-eb1c732f`) stopped on a
fixture using reserved word `alias`; the fixture was corrected to `same`.
The next (`20261113-001220-6abc3526`) exposed initializer return admission and
stopped as expected at that assertion; the explicit backend guard was then added.
Neither partial run is production acceptance. An early full JVM run was interrupted
and superseded after test changes; a concurrent focused invocation hit a Windows
Gradle result-file lock. The later focused run passed. An early `verify-jvm
-SkipBuild` invocation ran before the clean build had written JVM reports and
failed on the missing report directory; it is not counted as a passed gate.
A further development run (`20261113-002233-748f1fa9`) reached the API matrix
and exposed a fixture-origin expectation: unconstrained T interpolation is rejected
by the frontend. An independent frontend preflight then corrected generic-operator,
setter and indefinite-assignment fixture expectations; the corrected 50-family
classification passed (`build/m14-preflight-0b17d456/result.txt`).
Source review also reproduced an internal error for a late field read followed by
a write: a getter name binding had been mistaken for an admitted local. Assignment
now requires typed local metadata and excludes member slots unless they have
admitted field storage. The focused negative and final full check cover that fix.
The initial final M11 production run stopped on its obsolete initialization negative;
its positive replacement and adjacent initializer-assert negative are rerun below.
No source test was disabled or skipped to obtain success.

Older production gates replace only negatives intentionally admitted by M14:
M8 eager storage; M9 eager storage/initializer effects; M11 eager state through
inherited interface dispatch; M12 private state/initializer
effects; M13 eager reference storage. Each has a positive replacement and adjacent
late/shared-variable/initializer-assert negatives. Historical planning runners
remain historical; previous history entries have not been rewritten.

### Reproducible final regression commands

Run from `E:\ProjectsOther\ceylon\ceylon-fenix`, using Temurin OpenJDK
`25.0.4.1+1` and provisioned build dependencies:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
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
python specs/experiments/014-instance-state/production.py --jdk $env:JAVA_HOME
python specs/experiments/014-instance-state/untaken.py --jdk $env:JAVA_HOME
git -c core.whitespace=cr-at-eol diff --check
git diff --cached --name-only
```

### Acceptance coverage

| Spec 014 §5 group | Production/test evidence |
| --- | --- |
| Positive state | Unchanged checkpoint/canonical fixtures; carriers with explicit/inferred scalar and reference fields; nested Box state; exact eager actual refinement; aliases and independent instances |
| Initialization order | Canonical argument/body/store markers; immutable snapshot versus computed reads; earlier-field and prior-member calls; discarded construction; parameter/member shadowing |
| Lazy/order interactions | Canonical argument snapshot around mutation; regions/exists-and-lazy/lazy-throw programs; marked RHS once; nested range-loop break/continue and exists/while locals |
| Abrupt completion | First/later arguments, eager field, initializer statement and state-write throws with exact trace and absent AFTER; lazy throwing paths; reflection catch and reread of the unchanged generated field |
| Semantic negatives | Original frontend locations/origins for forward/indefinite/self-escape/inherited-default access, immutable/type/invariant/refinement/private errors; initializer return has the explicit backend guard described above |
| Exclusions and whole-batch barrier | 50 families, each mixed with valid source; six arrangements per family including actual filenames/packages/entry declaration movement; fail-fast emitter/publication hooks; CLI exit/stdout/diagnostics/output checks; supplemental six arrangements and two CLI orders for false initializer/member P2 branches |
| Diagnostics/maps | Focused exact canonical parameter/body/eager-field/member-write map points; exact selected read/write diagnostics; M12 branch-local temporary maps and existing syntax/lexer/missing/unreadable-input regressions |
| Representation | Four canonical binaries; private final/mutable fields and getter reference identity before/after mutation; Object T and concrete eager-reference descriptors/result bridge; no generated Long/runtime boxes |
| Regression/isolation/publication | Clean regeneration/check plus final corrected-source check; all handoff runners; copied distributions/sources, empty home, byte/argv audits, java.base classes/JARs, all four binary collisions; existing processor/source/module isolation, dependency mutation, nonreplacement/races and internal-failure retention tests |

### Final results

All required commands passed, with failed/superseded attempts retained separately.
`build/m14-final-validation.json` aggregates the accepted results without overwriting
the original command records. The first batch orchestrator's final exit is 1 because
it retains the superseded M11-negative failure; its other gates passed. The corrected
full M11 rerun below supplies that gate's acceptance. The later M14 run extends the
already passing 117-process result with direct constructor expression-region coverage.

- Clean offline `clean check :cli:prepareCompiler`: **PASS**, 17m38s, all 24 tasks
  executed. Fresh reports: 131 JVM + 35 CLI + 101 typechecker = **267 tests**,
  zero failures/errors/skips. This run preceded the final late-field guard correction.
  Log: `build/m14-clean-check.log`; counts: `build/m14-first-clean-test-counts.json`.
- Corrected-source staging: **PASS**, 6s, three executed/eleven up-to-date tasks.
  Final `check :cli:prepareCompiler`: **PASS**, 15m48s, three executed/seventeen
  up-to-date tasks. JVM's 131 and CLI's 35 tests executed freshly (**166**); the
  unchanged typechecker's 101 passing results were **UP-TO-DATE** from the clean
  run, not fresh execution. No failures/errors/skips. Model has no tests.
  Log: `build/m14-final-check.log`; timestamped counts: `build/m14-final-test-counts.json`.
- Final `verify-jvm.ps1 -SkipBuild`: **PASS**, 267 passing report entries plus actual
  class/JAR and Windows sharing-denied input acceptance using the staged compiler.
  Log: `build/m14-final-jvm.log`; evidence:
  `build/acceptance-jvm/20261112-235504-bac848bd/`.

Every production runner below executed against the corrected staged compiler.
Counts are each runner's subprocess commands, not language-library implementation
counts. All exits matched their expected results, including intentional source,
collision and uncaught-helper failure exits.

| Gate | Result/count | Evidence directory under `build/` |
| --- | --- | --- |
| Explicit Java interop/text/effects | PASS, 190 processes | `acceptance-java-interop/20261112-233756-a68d78c8` |
| M6 nullable text | PASS, 26 processes | `experiments/006-nullable-text/20261113-003748-b2a5f338` |
| M7 bounded loops | PASS, 35 processes | `acceptance-loops/20261113-003850-7894cb3d` |
| M8 source objects | PASS, 42 processes | `acceptance-reference-objects/20261113-003948-723a6433` |
| M9 inherited interface methods | PASS, 333 processes | `acceptance-interface-implementations/20261113-004107-d87b0299` |
| M10 interface properties | PASS, 164 commands | `acceptance-interface-properties/20261113-004249-b908e878` |
| M11 interface chains, corrected full rerun | PASS, 343 commands; 280 API rejections | `acceptance-interface-chains/20261113-005800-08955c77` |
| M12 lazy expressions/performance | PASS, 310 commands; 238 API rejections; six map checks | `acceptance-conditional-expressions/20261113-005356-2f901047` |
| M13 generic references/P2 | PASS, 84 commands; 40 API rejections; 22 CLI rejections | `acceptance-generic-references/20261113-005527-f4b3b1f5` |
| M14 complete production matrix | PASS, 119 commands; 50 negative families; 300 API arrangements | `acceptance-instance-state/20261113-010641-c530a270` |
| M14 supplemental untaken P2 | PASS, four commands; six API arrangements; two CLI orders | `acceptance-instance-state-untaken/20261113-011040-c8e8c99b` |

M14's main `summary.json`, `commands.json`, initial `input-sha256.json`, generated
sources/maps, physical inspection files and harness sources are retained in that
production directory. Both canonical class-directory and executable-JAR orders
exit 0, stderr empty, exact unchanged 26-line oracle/final newline; jdeps reports
`java.base` for classes and JARs. Inventory is exactly four binaries. Reflection
verifies three final/two mutable Cell fields and original/current getter reference
identity after mutation; javap also verifies concrete eager-reference descriptors
and the existing result bridge. The explicit throwing utility is separately
inventoried and absent from the canonical runtime.

The extension directly executes final eager field assignment from an if expression,
constructor if/while expression regions, reevaluated loop conditions, and lazy
then/default field initialization. Additional programs verify private-field operand
and receiver snapshots around later mutation. Failure traces cover first/later
arguments, field initialization, initializer statement and write RHS; later/AFTER
markers are absent. The reflection catch/reread retains the previous field value.
The supplemental `untaken.py` runs compiler admission only, **not application
execution**: both false initializer/member P2 branches produce their exact located
stringification diagnostics and never emit/publish, in all six API arrangements.

A post-validation SHA-256 inventory covers **229** copied/generated source, map,
class, JAR and physical-inspection artifacts (`artifact-sha256.json`). Copied five-JAR
compiler, CLI and canonical source bytes match their originals after execution.
A separate byte audit verifies eleven copied five-JAR distributions against the
corrected staged bytes (`build/m14-distribution-audit.json`); verify-jvm itself uses
the staged compiler directly. This inventory records inputs and outputs separately
from the initial-input hash checks; it does not turn generated artifacts into original-library reuse evidence.
Documentation/local-link/Python/whitespace and empty-index checks are recorded with
the final review preparation. Original library imports/edits/adaptations and newly
complete unchanged implementation closures remain **zero**.

Final review-preparation audit passed: **11 Markdown documents, 151 local link
targets, balanced fences and nine Python files parsed**; whitespace passed with
`git -c core.whitespace=cr-at-eol diff --check`. All five canonical/checkpoint source
hashes still match the investigation and the exact 26-line spec/oracle remains
unchanged. HEAD is still `e8bbe4495210af15dbc0b64449742e9f8d35f8e1`; the index
is empty. Results: `build/m14-final-document-audit.json`. Existing planning files
and historical probes/results remain present. No pending implementation/validation
gate remains; independent review, closure and commit are separate subsequent steps.

### Review boundary

[Independent-review handoff](../../specs/014-instance-state-review-handoff.md)
covers all three checkpoints, spec 014 §5, generic identity, lazy/abrupt ordering,
whole-batch permutations, diagnostics/maps, representation and existing isolation/
publication regressions. Windows/JDK 25 is the exercised environment. No OS-enforced
network/filesystem denial, complete language/runtime closure or reusable public ABI
is claimed. Shared setters, late/global/object initialization, captured callables,
broader generics, library linking and the parked String proposal remain excluded.
No milestone was closed, no commit created, and the index remains untouched.

## 14.4 Independent implementation review (2026-11-13)

Reviewed the complete tracked/untracked M14 worktree against closed M13 baseline
`e8bbe4495210af15dbc0b64449742e9f8d35f8e1`, following spec 014 and both handoffs.
Independent review found **no actionable defects within the accepted scope**.
All required regression and production gates completed successfully, as recorded
below. M14 remains open; no closure or commit is implied.

The review traced declaration-identity binding, private owning-instance storage,
shared virtual getters/result bridges, parameter binding and lexical initialization,
write/RHS ordering, nested loop targets and expression regions. It also checked
initializer-return rejection, opaque-generic admission, whole-batch barriers and
the intentional replacement of old negatives by M14 positives plus adjacent
exclusions. Frontend, compiler orchestration, dependency and publication code are
unchanged. No compiler implementation or test source was changed during review.

### Fresh validation

From the project root with Temurin `25.0.4.1+1`, reproduced the commands in §14.3.
`./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain` passed
in 15m29s: **24 tasks executed**, **267 fresh tests** (131 JVM, 35 CLI,
101 typechecker), zero failures/errors/skips. Model has no tests. Evidence:
`build/review-m14-clean-check.log` and `build/review-m14-test-counts.json`.
`verify-jvm.ps1 -SkipBuild` also passed actual class/JAR and Windows unreadable-input
checks; its reported test entries reuse that clean run, not another test execution.
Log: `build/review-m14-jvm.log`; evidence:
`build/acceptance-jvm/20261113-003919-04d6c860/`.

| Gate | Independent result | Evidence directory under `build/` |
| --- | --- | --- |
| Java interop/text/effects | PASS, 190 processes | `acceptance-java-interop/20261113-002522-53f02f62` |
| M6 nullable text | PASS, 26 processes | `experiments/006-nullable-text/20261113-013031-7ec5a1b4` |
| M7 bounded loops | PASS, 35 processes | `acceptance-loops/20261113-013122-2824c250` |
| M8 source objects | PASS, 42 processes | `acceptance-reference-objects/20261113-013208-ed737345` |
| M9 interface methods | PASS, 333 processes | `acceptance-interface-implementations/20261113-013316-aa024710` |
| M10 interface properties | PASS, 164 commands | `acceptance-interface-properties/20261113-014347-4cffa51e` |
| M11 interface chains | PASS, 343 commands, 280 API rejections | `acceptance-interface-chains/20261113-014347-1dcdbff9` |
| M12 lazy expressions | PASS, 310 commands, 238 API rejections, six map checks | `acceptance-conditional-expressions/20261113-014347-da6966ed` |
| M13 generic references/P2 | PASS, 84 commands, 40 API rejections | `acceptance-generic-references/20261113-014347-709b6b86` |
| M14 production matrix | PASS, 119 commands, 50 families, 300 API arrangements | `acceptance-instance-state/20261113-012423-f8150605` |
| M14 untaken P2 | PASS, four commands, six API arrangements, two CLI orders | `acceptance-instance-state-untaken/20261113-014846-417b5a6a` |

Coordinator records: `build/review-m14-regressions.json` and
`build/review-m14-parallel.json`; logs: `build/review-m14-regression-*.log` and
`build/review-m*-parallel.log`. The sequential coordinator was deliberately stopped
after its five completed gates through M9, as remaining runners were launched in
parallel. Its termination/interrupted M10 startup is not a compiler failure or an
accepted gate; the separate completed M10 run above supplies that result.

### Additional probes and evidence audit

Four extra executable probes verified an initializer call mutating earlier state,
a field RHS snapshot before later region mutation, eager refinement snapshots
through inherited virtual getters, and legal nested initializer locals/loop transfers.
Outputs were respectively `5`, `3`, `4 / 9`, and `0 / 0 / 2 / 0 / 10 / 6`, with exit 0
and empty stderr. Four further probes rejected other-receiver private reads,
forward access through a method, initializer-loop return, and opaque generic printing
after a field write: exit 1, located diagnostics, empty stdout, no output directory.

Sources/initial results are retained in `build/review-m14-probes/` and the driver
`build/review-m14-probes.py`. The initial loop-local probe incorrectly assumed
initializer-block shadowing of a member was legal; the unchanged frontend rejected
the duplicate declaration. That probe-authoring error remains recorded, not treated
as a compiler finding. Corrected `legal-loop-locals.ceylon` compiled with:

```powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/review-m14-probes/legal-loop-locals-out --entry run build/review-m14-probes/legal-loop-locals.ceylon
java -cp build/review-m14-probes/legal-loop-locals-out/classes org.eclipse.ceylon.fenix.generated.Program
```

The fresh M14 run matched the unchanged 26-line oracle in class-directory/JAR forms
and verified four binaries, java.base-only runtime, final/mutable layout, reference
identity, result bridges, checked reference recovery and failure ordering/retention.
Copied five compiler JARs, CLI and three canonical sources match current inputs
byte-for-byte. A 229-file inventory is saved as `review-artifact-sha256.json` inside
the fresh M14 evidence directory. The previous implementation's 229-file inventory
was also rehashed with zero mismatches. Build/backend source and command audits found
no sibling-checkout dependency. Copied distributions and fresh homes support isolation,
without claiming OS-enforced network/filesystem denial. Original library imports,
edits, adaptations and newly demonstrated complete unchanged closures remain **zero**.

## 14.5 Milestone closure (2026-11-13)

After the independent review in §14.4, the user explicitly requested: “Mark M14
as closed, commit the relevant changes and give the instructions for planning the
next phase to copy into a fresh chat.” **M14 is closed within the accepted spec 014
scope**, covering all three checkpoints. Closure and the milestone commit are now
authorized; the prior open/unauthorized statements remain historical evidence.

The commit includes the implementation, focused tests, intentional regression-fixture
updates, canonical/checkpoint sources, reproducible investigation/production runners,
specification, handoffs and documentation. Generated outputs, local acceptance logs,
caches and disposable review probes remain outside source control.

Closure updates only status/handoff documentation after the passing review; compiler
code and tests are unchanged from the reviewed state. The 267 fresh tests and complete
regression/production evidence in §14.4 remain the validation basis; they are not
claimed as rerun for this documentation-only closure. Whitespace and staged-file
checks accompany the commit.

The next phase is investigation and proposal, not preapproved implementation.
Reassess callable/capture support against union/Finished/iterator prerequisites,
broader generics and library integration using actual unchanged source dependency
closures. Require a bounded spec, concrete representation tradeoffs, runnable oracle,
negative matrix and preservation measures before accepting implementation scope.
No library changes, new runtime input/ABI, automatic module discovery, parked String
work or particular M15 scope is authorized by this closure.
