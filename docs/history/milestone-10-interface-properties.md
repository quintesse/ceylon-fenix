# M10: inherited computed interface properties

## 10.1 Investigation and proposed contract (2026-11-01)

The user authorized investigation, executable probes and a proposed specification,
explicitly excluding production implementation, dependencies, library/runtime
imports and commits. M1–M9 remain closed; M9 HEAD is
`c411873564fb30c3af12a486ee7935a7983daa4d`. Initial Fenix working tree was clean.
The legacy reference remains at `060c4faecbcf0f334565832354683b4bb1d31e2c`, with
its pre-existing untracked PROJECT_OVERVIEW.md preserved.

Read AGENTS/PLAN, spec 009 and its investigation, M9 history including §9.6–9.7,
the R2 roadmap, ScalarIr/ScalarLowering/JavaEmitter/compiler pipeline and relevant
object/interface tests. Traced original declaration/refinement/annotation and
control-flow rules, plus representative pinned Collection/Iterable/Enumerable/
Ordinal/Resource implementations. The [investigation report](../../specs/010-interface-properties-investigation.md)
separates source inspection, executable evidence and pending decisions.

Deliverables:

- [Proposed spec 010](../../specs/010-interface-properties.md): exact direct
  expression-getter boundary, identity/dispatch/evaluation invariants, executable
  candidate/oracle, negative matrix, implementation sequence and approval decisions.
- [Reproducible experiments](../../specs/experiments/010-interface-properties/README.md):
  real frontend and unchanged-backend probes, copied distribution, explicit local
  throwing utility, and a clearly labeled handwritten Java-default control.
- PLAN marks M10 **proposed, awaiting approval**. No M10 production behavior,
  approval, library closure, permanent ABI or milestone closure is claimed.

### Executed commands and evidence

All commands ran from `E:/ProjectsOther/ceylon/ceylon-fenix`, Windows, Temurin
25.0.4.1+1-LTS. The runner records exact subprocess arguments, working directories,
exit codes and stdout/stderr in its fresh evidence directory.

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/010-interface-properties/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

1. Compiler staging passed in 807 ms, all 14 tasks up-to-date. This was neither
   a clean regeneration nor a test-suite run; production sources stayed unchanged.
2. Initial runner evidence is retained at
   `build/investigation-010/20261101-084726-2fc20db5/`. Candidate identities,
   25 individual frontend cases, the 20-case use/order matrix and throwing API
   admission passed. The throwing CLI command then failed the harness assertion:
   the runner mistakenly supplied `--java-classpath`, yielding input exit 2.
   The actual option is `--java-dependency`; only the runner was corrected.
   This is recorded as a failed/partial run, not a compiler defect or passing
   source rejection. Prototype execution had not yet occurred in this run.
3. The corrected full runner also adds an aliased illegal refinement and three
   throwing-source variants. Fresh evidence is under
   `build/investigation-010/20261101-085301-7d57993b/`. It **passed 95 logged
   commands plus seven pinned Git-blob comparisons** (runner exit 0).

Final full-run results:

- **52 API/frontend probe JVMs** passed: candidate in two operand orders,
  26 individual frontend cases (14 successes, 12 expected semantic failures),
  20 declaration/use/mixed batches and four throwing variants. All 52 backend
  calls required located expected diagnostics, empty artifacts, no destination
  and fail-fast emission/publication hooks never reached. Candidate checks
  assert actual versus root identity and unrelated same-spelled slots. Aliased
  illegal non-default refinement retains semantic error 500.
- **26 compiler CLI JVMs** returned exit 1 with empty stdout, located errors,
  no output/staging and no internal failure: candidate twice, the twenty-case
  placement/order matrix and four explicit-utility throwing variants.
- **Two handwritten Java execution JVMs**, class-directory and executable-JAR,
  matched candidate.expected.txt exactly (29 lines, normalized newlines).
  A Java reference comparison also verified that self returns the original
  object. These are representation controls, not Fenix-generated output.
- **Four handwritten failure JVMs** (read, pair, inherited method and receiver)
  each exited 1, printed exactly `FAIL` once and reported
  `IllegalStateException: getter-failed`. No later marker/effect occurred.
  `javap` records default getter implementations/virtual calls; `jdeps` reports
  java.base only for the handwritten JAR.
- Remaining logged commands: five revision/status/version reads, three javac
  invocations for probes/utility/prototype, one jar, one javap and one jdeps.
  Seven additional read-only Git-blob comparisons verify the inspected legacy
  sources against the pin; checkout and blob hashes retain actual byte values,
  with CRLF normalization used only for comparison. Five copied compiler JAR
  SHA-256 values and all generated fixtures/command logs are retained.

Evidence summaries: `summary.json`, `commands.json`, `jar-sha256.json`,
`legacy-source-hashes.json`, per-command stdout/stderr, prototype classes/JAR,
copied compiler and candidate, and generated case directories within that run.

Final documentation/input audit command (disposable local audit script):

```powershell
python build/investigation-010/verify.py build/investigation-010/20261101-085301-7d57993b
git -c core.whitespace=cr-at-eol diff --check
```

The audit passed: 16 changed/new files checked, 65 local Markdown links resolved,
Python syntax and new-file whitespace valid, all 95 recorded exits matched,
every CLI error had positive line/column coordinates, copied JARs and candidate
matched current inputs, and no rejected output/staging remained. `rg` found no
sibling-checkout reference in production model/typechecker/jvm/cli sources or
Gradle build files. The whitespace diff check passed. Results are retained in
`final-verification.json` and `production-source-reference-audit.txt`.

Only PLAN, the history index and new M10 spec/investigation/history/experiment
files changed. No production/compiler test/build file, dependency declaration or
original library source changed. HEAD remains c411873; nothing was staged or
committed, and the sibling's existing untracked overview remains unchanged.

### Recommendation and limits

Recommend shared expression-bodied non-null Integer/Boolean/String interface
properties, including default/non-default bodies, exact class actuals and virtual
getter dispatch, with direct class satisfaction only. Reuse M9 Function/BodyKind,
memberCall and ordinary Java defaults. No scope-expanding prerequisite was found.
The material decisions awaiting user approval are that bounded scope, continued
private Java-default representation, and compiler-prerequisite acceptance without
a newly demonstrated complete unchanged library source closure.

Interface parents/diamonds, generics/bridges, initialization/superclasses, stored
interface state, mutable/setter, block/reference/nullable properties remain later
decisions. Inspection of a useful library body is not execution of its complete
source/dependency closure. No library source was extracted or rewritten.

The investigation does not rerun the full compiler regression suites or old
production acceptances. It makes no new clean-build, OS portability, OS-enforced
network/filesystem isolation, production source-map or production getter-emission
claim. Source searches and recorded copied-distribution inputs check configured
sibling independence; explicit provenance Git reads intentionally access the
reference checkout. Earlier M9 validation remains in its own history.

## 10.2 User approval (2026-11-01)

The user explicitly requested: “Ok, mark this proposal as accepted and give me
the instructions to copy and paste into a fresh chat with an implementor model”.
**Spec 010 is approved for implementation.** This accepts its bounded direct
scalar computed-getter scope, ordinary Java defaults in the private application
representation, and compiler-prerequisite acceptance without a newly demonstrated
complete unchanged library implementation closure.

Production implementation and validation within spec 010 are now authorized;
routine implementation details do not require renewed approval. Interface-parent
edges, diamonds, generics/bridges, initialization, stored interface state,
mutable/setter, block/reference/nullable properties and all other explicit
exclusions remain outside that approval. Material scope expansion requires a
separate decision with concrete alternatives and tradeoffs.

Implementation has not started. M1–M9 remain closed; implementation acceptance,
independent review and M10 closure are separate pending steps. No commit is
authorized by this approval. Earlier pending-approval statements in §10.1 and
the investigation remain historical evidence, superseded by this entry.

Only status documentation changed to record approval and prepare the implementation
handoff. Existing working-tree changes were preserved; production code, tests,
probe fixtures and dependencies were not changed. No executable tests were rerun
for this documentation-only update.

## 10.3 Implementation and validation (2026-11-01)

Worktree input was HEAD `c411873` with the existing modified PLAN/history index
and untracked M10 specification, investigation, history and experiment files.
All were preserved. No dependency, imported source, runtime source or library
source was added or changed. The only production change is in
`ScalarLowering.objectType()`: interface attribute annotations now admit
`default`; a formal getter stays ABSTRACT without a body; a shared lazy scalar
getter lowers as OVERRIDABLE when default and IMPLEMENTED otherwise. Existing
`stateScalar()`, refinement identity, `memberCall`, `Function` and Java default
emission are reused. No emitter or IR change proved necessary.

Added `InterfacePropertyCompilerTest` for body kinds, distinct implementation
identity with a shared slot, Java default emission, virtual dispatch, repeated
changing reads, snapshots, receiver order, short circuiting, throwing getter
ordering, whole-batch exclusions and frontend semantic ownership. The old M8
computed-interface negative was removed and covered positively. The M9
production runner's computed-property negative was removed; its remaining block
property negative stays. Historical M10 `run.py` and its baseline expectations
remain unchanged. Added a dedicated M10 `production.py` with copied compiler
JARs and sources, and a CLI regression.

Observed commands from the project root, JDK 25.0.4.1+1:

- `gradlew.bat :jvm:test --tests '*InterfacePropertyCompilerTest' --offline --console=plain`:
  initial red run rejected implemented interface bodies, then passed after the
  admission change (2 tests). A later six-test expansion passed in 30 seconds.
- `gradlew.bat :jvm:test --tests '*InterfacePropertyCompilerTest' --tests '*ReferenceObjectCompilerTest' --tests '*InterfaceImplementationCompilerTest' --offline --console=plain`:
  passed in 2m 43s, before the later negative-test additions.
- `gradlew.bat :cli:prepareCompiler --offline --console=plain` passed; the exact
  four-file candidate compiled and its class directory printed the tracked
  29-line oracle.
- `python specs/experiments/010-interface-properties/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  29 commands passed after the clean build staged its binaries. Evidence:
  `build/acceptance-interface-properties/20261101-104057-acdc8096/`.
  Two source operand orders and a member-order permutation matched the oracle;
  class-directory/JAR runs, java.base dependencies, seven-binary inventory,
  Java defaults, mapped source coordinates, four throwing-read paths and three
  located CLI exclusions passed. An earlier runner attempt reached codegen and
  failed only because its assertion counted eight Java defaults instead of the
  nine present across both interfaces; the corrected run passed.
- `python specs/experiments/006-nullable-text/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  26 processes passed. Evidence:
  `build/experiments/006-nullable-text/20261101-104526-6ded61ea/`.
- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`:
  all 24 tasks executed and passed in 9m 40s. Log `build/m10-clean.log`.
  JVM XML reports 99 tests and typechecker XML 101 tests, with zero failures.
  CLI tests also passed during the clean run; its XML was subsequently replaced
  by a focused rerun, so a separate clean CLI count is not asserted here.
- A second clean offline invocation after the final focused test additions
  passed all 24 executed tasks in 8m 50s. XML counts: 101 JVM, 35 CLI and
  101 typechecker tests, 237 total with zero failures/errors. Log
  `build/m10-final-clean.log`.
- `gradlew.bat :cli:test --tests '*CompileCommandTest.inheritedComputedGetterCompilesAndExcludedBlockIsLocated' --offline --console=plain`:
  the newly added CLI regression passed after the clean run, in 6 seconds.
- `python specs/experiments/007-bounded-loops/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  35 processes passed. Evidence `build/acceptance-loops/20261101-104721-d78e4a25/`.
- `pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  passed scalar class-directory/JAR execution and java.base checks. Evidence
  `build/acceptance-jvm/20261101-094932-38e104fb/`.
- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  first failed at its superseded computed-interface negative (old index 5),
  because M10 now compiles it. Removed that one negative without changing
  neighboring exclusions; rerun passed 39 processes. Evidence
  `build/acceptance-reference-objects/20261101-105040-30abf8c1/`.
- `python specs/experiments/009-interface-implementations/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  after removing its superseded computed-property negative, 337 processes
  passed. Evidence
  `build/acceptance-interface-implementations/20261101-104209-1de418d9/`.
- Expanded M10 `production.py` to cover changing results, snapshots and two
  more abrupt-completion cases in default and class-override bodies. Its final
  intermediate rerun passed 36 commands. Evidence
  `build/acceptance-interface-properties/20261101-105501-19838b7e/`.
- Added eight property-specific negative families in declaration-only and
  unused-read forms, both CLI source operand orders and both API orders, with
  fail-fast emitter/publication hooks. This intermediate runner passed 70 commands
  plus 32 API rejected batches. Evidence
  `build/acceptance-interface-properties/20261101-105818-a4eb7710/`.
- Added twelve frontend semantic-error families, including aliased non-default
  override, unrelated same-spelled defaults with and without explicit class
  actual, missing/wrong refinements, immutable assignment and illegal bodies.
  Both CLI and API source orders retained located semantic diagnostics and no
  emission/publication. The expanded runner passed 94 commands plus 56 API
  rejected batches. Evidence
  `build/acceptance-interface-properties/20261101-110132-29539305/`.
- Canonical generated artifacts then passed explicit `javap` zero-argument
  long/boolean/String descriptor checks and a reflection control proving that
  inherited `self()` returns the original class instance. The 97-command run
  passed with the same 56 API rejected batches. Evidence
  `build/acceptance-interface-properties/20261101-110612-0211f3ba/`.
- Added five more excluded families covering diamonds, private getters,
  covariant reference refinement, an always-overridden unsupported body, and a
  defaulted method called from a getter. The 117-command run passed with 76
  API rejected batches. Evidence
  `build/acceptance-interface-properties/20261101-111046-dd371d05/`.
- A later final-run attempt added a throwing receiver and class declaration
  permutation while the second clean build ran concurrently. Its single
  API-hook subprocess exceeded the runner's 90-second harness timeout; this
  was not a source or compiler diagnostic. The partial evidence is
  `build/acceptance-interface-properties/20261101-112032-6070943d/`.
  Increased only that aggregate probe's timeout to 600 seconds and reran it
  without a concurrent build. The rerun passed 119 commands with 76 API
  rejected batches, including the throwing receiver and both interface/class
  order permutations. Evidence
  `build/acceptance-interface-properties/20261101-112624-b6533e11/`.
  A further expansion for same-file preceding/following uses is recorded below.
- The first expanded order-matrix attempt passed its CLI cases and all 128 API
  rejection checks, then failed a harness-only completeness assertion still
  expecting 76 batches. Evidence
  `build/acceptance-interface-properties/20261101-113235-f8d89b44/`.
  Corrected the expected count to 128; the complete rerun passed **171
  commands and 128 API rejected batches**. This covers declaration-only,
  separate unused-read, same-file preceding/following use and both source
  operand orders for thirteen property-adjacent excluded families, plus twelve
  semantic-error families. Evidence
  `build/acceptance-interface-properties/20261101-114121-94228cab/`;
  log `build/m10-production-complete.log`.
- A post-run SHA-256 audit matched the five copied compiler JARs and four copied
  candidate files to the staged/input files. Five generated source-map checks
  matched explicit 1-based file/line/column coordinates for an interface
  default declaration and return, a class override declaration and return,
  and a calling statement. Its first manual assertion used app line 10, which
  is a local declaration; the corrected line 11 assertion passed. Evidence
  `build/m10-final-audit.json`.
- The CLI regression was rerun after a test-only resource-scope cleanup and
  passed in 8 seconds. No production source changed after either clean build.
- A later focused `InterfacePropertyCompilerTest` rerun passed eight tests in
  36 seconds after adding always-overridden/no-implementor body rejection and
  generated property binary collision checks for directory/JAR dependencies.
- `pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`:
  passed 190 processes, including explicit dependency and publication isolation.
  Evidence `build/acceptance-java-interop/20261101-095207-1af78409/`.
- `git -c core.whitespace=cr-at-eol diff --check` passed. A source search found
  no sibling-checkout reference in Gradle and production Java sources.

The M10 production runner, focused tests and prior M8/M9/Java-interop runners
cover the principal execution contract, adjacent property exclusions,
frontend semantic errors, output isolation and inherited regression behavior.
Not every example in spec 010's broad neighboring-exclusion catalog has a
separate M10-specific fixture: generic/metamodel, initializer/singleton/super,
setters and callable/named/spread forms rely on the existing M8/M9 runners or
focused JVM tests. Property-specific hostile dependency-name permutations and
dependency rechecks rely on the unchanged M9/Java-interop pipelines plus the
new generated property-binary collision test. Independent review should audit
whether that combined evidence fully satisfies each spec 010 row and request
targeted additions for any gap. No original library implementation was run,
no library/runtime source was imported or modified, and no ABI decision was made.
Nothing was staged or committed. M10 is not closed.

## 10.4 Independent implementation review (2026-11-01)

Reviewed the working-tree M10 implementation against HEAD `c411873` and spec
010. **No actionable correctness or regression findings.** Inspected the
attribute admission change, surrounding registration/refinement/type checks,
virtual property lowering, Java default emission, dedicated property/CLI tests,
production runner, and retained M8/M9 exclusion coverage. The removed negatives
are now covered by positive computed-getter execution. The change preserves
frontend ownership of refinement legality and whole-batch backend rejection.

Executed from the project root with JDK 25:

```powershell
.\gradlew.bat :jvm:test :cli:test :cli:prepareCompiler --offline --console=plain
python specs/experiments/010-interface-properties/production.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
git -c core.whitespace=cr-at-eol diff --check
```

- Gradle passed in 10m 14s: 102 JVM tests and 35 CLI tests, zero failures,
  errors or skips. This was an incremental build, not a new clean regeneration
  or typechecker-suite run. Both test tasks executed.
- Production acceptance passed 171 commands and 128 API rejection batches with
  fail-fast emission/publication hooks. Evidence:
  `build/acceptance-interface-properties/20261101-123136-a23caf90/`.
  Exact candidate class/JAR execution, source/member ordering, effects,
  failures, descriptors, receiver identity and negative batches passed.
- An additional disposable source probe overrode all three default getter kinds
  with required immutable constructor properties, mixed a second disjoint
  interface's getter/method, and included an unused implemented interface.
  Compilation and execution passed with `actual:7:false` twice and `other`.
  Source and compile command/result are retained in
  `build/m10-review-d3ca1b47/review.ceylon` and `result.json` in that directory.
- Inspected the newly generated Java and checked five exact source-map entries:
  interface getter declaration/return at `api/Sized.ceylon:5:5`, class override
  declaration/return at `impl/Items.ceylon:15:5`, and a caller statement at
  `app/run.ceylon:11:5`. Five copied compiler JARs and four candidate files
  matched the current staged/input files byte-for-byte.
- Whitespace validation passed. Searches of production Java and Gradle build
  files found no sibling-checkout reference. This is source/input evidence,
  not OS-enforced filesystem or network isolation.

Broader M8/M9 exclusion fixtures were inspected and their JVM regressions ran;
their standalone acceptance runners and the earlier clean build were not rerun
in this review. No new library execution, source compatibility closure, or
permanent ABI claim is made. Production code and tests were not changed by the
review. Current status documentation now records review success; milestone
closure remains the user's next decision. Nothing was staged or committed.

## 10.5 Milestone closure (2026-11-01)

The user explicitly authorized: “Ok, mark M10 as closed and commit changes”.
**M10 is completed and closed within spec 010's approved direct scalar-getter
scope.** Implementation and independent review evidence remain in §10.3–10.4;
no actionable review findings remain. Earlier pending-closure statements are
historical and superseded by this entry.

Closure does not expand the executable subset, authorize M11, establish a
permanent library ABI, or claim new unchanged library implementation closures.
The next action is to select and specify a bounded increment against the roadmap
and open decisions. Current plan, README, specification status and history index
now reflect closure. Only documentation changed after the successful review;
compiler tests were not repeated for closure. Whitespace and staged-file checks
were performed before committing the reviewed M10 implementation, tests,
experiments and documentation.
