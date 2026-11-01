# Milestone 09 Interface Implementations

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 9: direct inherited interface methods — approved for implementation

### 9.1 Investigation results (2026-11-01)

**Historical investigation status before approval: specification PROPOSED / NOT
APPROVED.** No production implementation was authorized or performed during the
investigation. Approval is now recorded in §9.3. Deliverables:

- [Investigation and source traces](../../specs/009-interface-implementations-investigation.md).
- [Proposed implementation contract](../../specs/009-interface-implementations.md).
- [Reproducible probes and commands](../../specs/experiments/009-interface-implementations/README.md).

Verified Fenix HEAD `2ba35bed7372be320938e598fe2108b10b6e8bab` and initially
clean working tree. Legacy HEAD is `060c4faecbcf0f334565832354683b4bb1d31e2c`;
its untracked PROJECT_OVERVIEW.md was read and preserved. The sibling remained
read-only. No production compiler code, imported library source, dependency
policy, build configuration or runtime packaging changed. No commit, publication,
delegation or other-chat contact occurred.

Original Comparable comparison predicates, Enumerable methods/getters, Category
containsEvery/containsAny, Collection defaults and Resource getters establish
real demand. Their complete unchanged declarations still require generics,
runtime types, iteration, hierarchies, getters or other excluded operations.
**No original library body has a demonstrated complete executable closure in
the proposed boundary.** The small scalar-looking Collection.empty body does
not close the unchanged generic Collection/Iterable source graph.

Real frontend probes distinguish formal, default and non-overridable concrete
members; inherited uses retain original declaration identity. Actual refinements
have separate identities and root declarations. Interface chains, shared-root
diamonds, most-specific refinements and explicit diamond resolution were checked.
Unrelated same-spelled definitions are semantic errors even with a class actual
body, although javac accepts that Java counterpart. Covariant Ceylon refinements
are frontend-valid; the Java control emits a bridge. These facts rule out name
matching and treating Java inheritance legality as Ceylon semantics.

Recommendation: shared direct inherited interface methods (both concrete and
default), existing body/argument/result kinds, exact class actual overrides and
multiple direct interfaces with disjoint members. Retain M8 formal/property
behavior. Exclude interface-to-interface satisfaction, computed interface
properties, bridges, superclass/state initialization, generics and runtime
imports. Use ordinary Java defaults as a temporary private application layout;
helper/forwarder emission remains a documented alternative. This is a first part
of R2(a), not all of R2. Approval must settle scope, representation and acceptance
as a compiler prerequisite without a new unchanged-library execution claim.

### 9.2 Focused executed evidence and limits

Windows/Temurin 25.0.4.1+1; all commands ran from ceylon-fenix. Evidence directory
timestamps are UTC (October 31); the local date was November 1.

- `gradlew.bat :cli:prepareCompiler --offline --console=plain` exited 0 in
  829 ms, 14 tasks up-to-date. This was staging validation, not a clean build
  or regression-suite run.
- `python specs/experiments/009-interface-implementations/run.py` first passed
  30 logged commands at `build/investigation-009/20261031-230821-96191397/`.
  After adding focused neighboring/Java comparison probes, the expanded run
  passed 45 logged commands plus ten pinned-source Git blob comparisons at
  `build/investigation-009/20261031-230954-91e10f1e/`. Both runs remain available.
- The expanded run checked the four-file proposed application in both source
  orders and 17 model cases (11 valid, six expected semantic failures). Eleven
  unchanged-backend CLI compilations exited 1 with located errors, empty success
  stdout and no output directory, including five shapes with calls before/after
  declarations in unused functions and a valid entry.
- Handwritten ordinary-default and helper/forwarder representations each
  reproduced the exact 21-line candidate trace from separate class-directory
  and executable-JAR JVMs. The separate Java semantics control produced
  `left`, `class`, `true`; javap showed both covariant return descriptors.
  These are representation experiments, **not Fenix-generated execution**.
- Supplementary AdmissionProbe compilation and execution against the same copied
  distribution exited 0. All ten paired API negatives produced located
  UNSUPPORTED diagnostics with empty artifacts and no destination; fail-fast
  emission/publication hooks were never reached. Logs:
  `build/investigation-009/20261031-230954-91e10f1e/supplement-{javac-admission,api-admission}.log`.
  Exact reproduction commands are in the experiment README. The runner now
  incorporates that supplement; its expected combined count is 46 logged
  commands plus ten Git comparisons. That integrated arrangement was not rerun.
- `git -c core.whitespace=cr-at-eol diff --check` passed. Supplementary checks
  passed for probe Python syntax, documentation links, new-file whitespace,
  evidence counts and absence of staging artifacts. Final edit scope is PLAN.md
  plus 13 new spec/experiment files; the legacy working-tree status is unchanged.

No unrelated suite, clean regeneration, original-library execution or production
M9 acceptance was run. Existing M1–M8 evidence remains historical. The proposed
implementation sequence is identity/admission graph and explicit body IR,
direct-method lowering, exact virtual refinement, default-method emission/maps,
then focused and existing regression/packaging validation. Independent review
and milestone closure follow implementation, not this investigation.

### 9.3 User approval (2026-11-01)

The user approved M9 spec 009, including its direct-method boundary, exact class
actual refinements, disjoint multiple direct interfaces and ordinary Java default
methods in the private application representation. Acceptance remains a compiler
prerequisite without a newly demonstrated unchanged-library executable closure.

Interface hierarchies, computed interface properties, bridges, defaulted/sequenced
arguments, initialization, generics, runtime imports and the broader runtime ABI
remain excluded as specified. This approval supersedes the investigation's
approval-pending statements; historical evidence remains unchanged.

**Implementation has not started.** The approval-recording update changes only
documentation. Implement the approved sequence next; validation, independent
review and milestone closure remain pending. M1–M8 remain closed.

### 9.4 Approved implementation and focused validation (2026-11-01)

Implementation began with HEAD `2ba35bed7372be320938e598fe2108b10b6e8bab`.
`git rev-parse HEAD`, `git status --short`, `java -version`, the working-tree
AGENTS/PLAN/README, complete approved spec 009, investigation/fixtures, spec 008,
this record and M8's omitted-default correction/closure were inspected first.
Pre-existing documentation reorganization, AGENTS changes and untracked docs/M9
files were preserved. Windows Temurin JDK `25.0.4.1+1-LTS` was selected. All
commands run from `ceylon-fenix`; no commit, publication, delegation or other-chat
contact occurred.

Production changes are confined to the existing IR/lowering/emission path:

- Function IR explicitly distinguishes abstract, implemented and overridable
  bodies. Empty void bodies are implementations. Dispatch slot identity is
  separate from the source implementation identity, including property getters.
- Dispatch families follow the real frontend `getRefinedDeclaration()` identity,
  rather than merging inherited declarations selected by spelling. The existing
  invocation-owned source graph registers all identities before bodies/calls;
  interface-parent edges remain rejected. Exact physical signature checks remain.
- Shared direct interface methods lower in their lexical interface context with
  the actual `this`. Existing member calls stay virtual, including calls to a
  default overridden by a class. Annotation aliases resolve by language identity.
- Java emission uses ordinary interface default methods for both Ceylon default
  and non-overridable concrete implementations, and abstract methods for formals.
  Frontend legality remains authoritative. Existing generated names, maps, nested
  binary inventory, isolated javac and all-or-nothing publication are reused.

No library sources, imported compiler/model sources, runtime/dependency policy,
build configuration, CLI options or publication mechanisms changed. No new
binaries beyond the existing source object binaries are introduced. This is a
compiler prerequisite, not a permanent library ABI or unchanged-library reuse
result. Interface hierarchies/properties, bridges, initialization, generics,
defaulted/sequenced arguments and all other approved exclusions remain.

Focused commands/results and development corrections:

- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:prepareCompiler --offline --console=plain`
  passed the existing **16 object tests** and staged the compiler in **1m 37s**.
  Log: `build/m9-step1.log`. Only the superseded negative asserting that an empty
  implemented interface method is unsupported was removed; M9 tests now execute
  and inspect that shape. Other M8 assertions remain.
- An overlapping second Gradle test invocation failed on Windows' locked test
  report `output.bin`, before running tests (`build/m9-focused.log`). Subsequent
  Gradle test/build invocations are sequential. No test was disabled.
- `gradlew.bat :jvm:test --tests '*InterfaceImplementationCompilerTest' --offline --console=plain`
  passed the initial **five** M9 tests in **21s** (`build/m9-focused-rerun.log`).
  Expanded seven-test validation initially rejected the test's non-final Java
  utility, correctly preserving the explicit Java boundary (`build/m9-focused-2.log`).
  Corrected that fixture to public final; the expanded run/staging passed all
  **seven** tests in **58s** (`build/m9-focused-3.log`).
- The eight-test expansion initially expected a diagnostic on a second call after
  the first call had already rejected its enclosing function (`build/m9-focused-4.log`).
  Isolated each call in its own unused function/test case, so both concrete and
  interface invocations are independently checked at exact source coordinates.
- `gradlew.bat :jvm:test --tests '*InterfaceImplementationCompilerTest' :cli:test --tests '*CompileCommandTest' --offline --console=plain --continue`
  passed **eight M9 API + ten CLI tests**, zero failures/errors/skips, in
  **1m 55s** (`build/m9-focused-5.log`). Additional empty-body source-map and
  hostile `demo` prefix assertions were subsequently added for the clean run.

The separately named `production.py`/`ProductionAdmission.java` use real Fenix
output and fail-fast admission hooks; historical `run.py`, `AdmissionProbe.java`
and handwritten representation probes remain unchanged. Early production runner
attempts corrected harness expectations (seven application binaries, final caller
line 14); compiler execution had already matched the exact tracked oracle.
Logs: `build/m9-production.log`, `build/m9-production-2.log`. Runs 3 and 4 were
interrupted to replace serial CLI checks with three independent subprocess workers
and to separate concrete defaulted targets; their partial evidence is retained.
`production.py --case sequence --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
passed **23 processes** at
`build/acceptance-interface-implementations/20261101-014758-31eb262f/`
(`build/m9-sequence.log`). This is a focused subset, not complete acceptance.

Sequenced types and certain other neighbors retain the existing original-syntax
UNSUPPORTED gate, before semantic analysis. No invocation semantic diagnostics
are claimed after that gate. Defaulted arguments admitted by the syntax gate are
rejected by typed declaration and invocation guards, before exact-arity checks.
The full production matrix checks these boundaries separately and does not
substitute semantic/parser failures for semantically valid execution exclusions.

Full clean and copied-distribution acceptance results follow below. Independent
review and milestone closure remain pending.

Further acceptance-harness corrections (no production changes):

- `build/m9-production-5.log` records the full-matrix API assertion finding that
  `java.lang.StringBuilder` without explicit dependency inputs retains the existing
  located missing-package SEMANTIC error. The runtime-boundary contract explicitly
  preserves established source/dependency categories. The verifier now requires
  that category for this family; other valid execution exclusions still require
  UNSUPPORTED, and malformed fixtures are rejected.
- `build/m9-metadata-acceptance.log` records an import-only permutation mistakenly
  placing an import after a function. Imports are now kept first and repeated in
  each source unit that uses them. Run 6 was interrupted to apply the same fix to
  runtime/Java import families. The final full run includes the additional Ceylon
  metadata-import family, both runtime packaging modes with explicit fresh
  `-Duser.home`, and java.base inspection of both directories and JARs.
- Direct supplementary probes at `build/m9-metadata-probe/` and
  `build/m9-local-probe/` confirmed located unsupported metadata imports and local
  interface statements respectively. They are diagnostic probes, not replacements
  for the complete matrix.
- The exact documented four-file compile/run/package/run commands were executed
  against `build/m9-greeter-app` and `build/m9-greeter-app.jar`. Both runtimes match
  `candidate.expected.txt` exactly after newline normalization. Evidence:
  `build/m9-documented-{compile.log,directory.txt,jar.txt}`.

### 9.5 Clean regression and production acceptance (2026-11-01)

All commands below ran from the project root on Windows/Temurin 25.0.4.1+1.
The explicit JDK path for acceptance runners was
`C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang`.

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **228 tests**, zero failures/errors/skips, in **9m 17s**. All **24 tasks**
  executed, including lexer/parser/tree regeneration, compilation, all project
  checks and compiler staging. Counts: 93 JVM, 34 CLI and 101 typechecker tests.
  Log: `build/m9-clean.log`; verified XML-derived suite counts:
  `build/m9-final-evidence/test-counts.json`.
- After the clean run, strengthened the existing nullable/effect regression to
  execute a nullable snapshot/while body inside an inherited method, including a
  real null Java result, and to assert that a throwing formal implementation
  prevents a later computed getter read. No production code changed.
  `gradlew.bat :jvm:test --tests '*InterfaceImplementationCompilerTest.inheritedNullableSnapshotsAndAbruptCompletion' --offline --console=plain`
  passed in **19s** (`build/m9-inherited-effects-final.log`). This extra focused
  assertion set was run after, not counted as part of, the clean result above.
- `python specs/experiments/006-nullable-text/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **26 processes**. Evidence:
  `build/experiments/006-nullable-text/20261101-015846-8ce17a66/`;
  log: `build/m9-nullable-acceptance.log`.
- `python specs/experiments/007-bounded-loops/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **35 processes**. Evidence:
  `build/acceptance-loops/20261101-015846-0a0ea8fd/`;
  log: `build/m9-loops-acceptance.log`.
- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **40 processes**. Evidence:
  `build/acceptance-reference-objects/20261101-015846-7ed81309/`;
  log: `build/m9-objects-acceptance.log`.
  These three independent runners copied the clean build's freshly staged
  compiler while the clean JVM suite was finishing; they did not rebuild or
  modify production inputs.
- `pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed scalar class-directory/JAR execution, exact squares/hello output,
  java.base and Windows sharing-denied input checks, reusing the clean build.
  Evidence: `build/acceptance-jvm/20261101-010027-5707b1c7/` (UTC directory date);
  log: `build/m9-scalar-acceptance.log`.
- `python specs/experiments/009-interface-implementations/production.py --case sequence-concrete --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **25 processes** at
  `build/acceptance-interface-implementations/20261101-020251-f630bf71/`
  (`build/m9-sequence-concrete-final.log`). The concrete sequenced fixture now
  spells all zero/one/multiple calls on C directly, removing a stale interface
  variable in the previous syntax-gated fixture. Its original-syntax exclusion
  remains unchanged; no semantic analysis after that gate is claimed.

The final complete M9 and Java-interop runner results are recorded below.

Final production results:

- `python specs/experiments/009-interface-implementations/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **345 processes**. Evidence:
  `build/acceptance-interface-implementations/20261101-015529-059a8b15/`;
  log: `build/m9-production-7.log`.
  Its single API verifier passed **328 complete rejected batches** without reaching
  emission/publication, and **328 separate compiler CLI JVMs** returned exit 1
  with located diagnostics, empty success stdout and no output/staging. Forty-one
  families cover declaration/use placement, unused functions and mixed files in
  both operand orders; imports remain first/file-local. Java imports without
  supplied dependencies retain the established missing-package semantic category.
- The same run compiled the exact four-file tracked candidate from a copied
  five-JAR distribution in both forward/reverse source order, with explicit
  source root and `app::run`. Four separate application JVMs (directory/JAR for
  each order) exactly matched the tracked 21-line `candidate.expected.txt` oracle.
  Both packaging forms report **java.base only**. All seven generated binaries
  are inventoried/packaged, and interface-body/caller maps retain source paths
  and coordinates. Runtime has a fresh working directory and explicit fresh
  JVM `user.home`. No compiler/runtime Ceylon installation or sibling input is
  supplied. The handwritten Java prototypes are not used by this runner.
- Focused JUnit validation covers direct/non-overridable and default bodies,
  exact class overrides, inherited-to-virtual dispatch (`override:1coverride:2c`
  through concrete and interface references), real receiver identity, multiple
  disjoint/mixed/empty interfaces, scalar/reference transport, aliases, empty and
  effectful void bodies, recursion/loops, nullable snapshots/null results, abrupt
  completion/getter reads, short circuiting, fresh identities, name isolation,
  every nested collision in directories/JARs, unused overridden implementations,
  exact defaulted-call coordinates and frontend-owned semantic errors. The full
  canonical oracle includes receiver-before-argument order and per-read getter
  effects. Original M8 omitted-default guards remain before exact-arity assertions.
- `pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **190 processes**, preserving dependency-input categories, directory/JAR
  inputs, hostile prefixes, source/processor/module/classpath isolation,
  fingerprints/rechecks, failure cleanup and nonreplacing publication.
  Evidence: `build/acceptance-java-interop/20261101-010028-de6e4d58/` (UTC directory
  date); log: `build/m9-interop-acceptance.log`. Its staging call was entirely
  up-to-date and did not alter the clean compiler.
- SHA-256 equality verifies all five copied M9 compiler JARs against final clean
  staging, and all four copied candidate files against the tracked inputs:
  `build/m9-final-evidence/distribution-and-candidate.json`. All five JARs in each
  Java-interop/nullable/loop/object copied distribution also match final clean
  staging: `build/m9-final-evidence/regression-distributions.json`.
- Build/owned-source inspection found no literal sibling-checkout references;
  evidence: `build/m9-final-evidence/source-independence.json`. Copied-distribution
  inputs and application dependencies corroborate standalone execution. This is
  source inspection and executed local-input evidence, **not** an OS-enforced
  filesystem/network audit. Windows/Temurin 25 is the verified platform.

Implementation and validation are complete within approved spec 009, with **no
material scope, semantics, architecture or dependency-policy departures and no
remaining implementation blockers**. Development/harness failures and corrections
are retained above, not relabeled as successful runs. Original library execution,
a permanent library ABI, interface hierarchies/properties, bridges and all other
approved exclusions remain unproved/excluded. **Independent review has not been
performed; milestone closure remains pending.**

Independent review entry points (include untracked working-tree files):
`specs/009-interface-implementations.md`, the preserved investigation,
`jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/{ScalarIr,ScalarLowering,JavaEmitter}.java`,
the unchanged integration/inventory/publication path in `CeylonJvmCompiler.java`,
`jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/InterfaceImplementationCompilerTest.java`,
the one superseded negative in `ReferenceObjectCompilerTest.java`, the new
`CompileCommandTest` regression, and
`specs/experiments/009-interface-implementations/{production.py,ProductionAdmission.java,candidate/,candidate.expected.txt}`.
README, `docs/usage/jvm-execution.md` and concise PLAN reflect verified support;
the approved executable boundary was not rewritten. Historical probes and all
pre-existing documentation changes remain. No commit, external publication,
delegation or other-chat contact occurred.

Final documentation checks passed: 74 local Markdown file links, new production
runner Python syntax, new/updated file whitespace, and
`git -c core.whitespace=cr-at-eol diff --check`. Evidence:
`build/m9-final-evidence/document-checks.json`. HEAD remains
`2ba35bed7372be320938e598fe2108b10b6e8bab`. All pre-existing working-tree changes
are preserved; nothing was staged or committed. Independent review/closure are
the next action in PLAN.

## 9.6 Independent implementation review (2026-11-01)

Reviewed the working-tree M9 implementation against approved spec 009, including
untracked tests and production acceptance inputs. **No actionable correctness or
regression findings.** M9 is ready for closure within its approved scope; this
review does not itself close the milestone or approve the next increment.

Inspection covered the complete declaration graph and changed refinement-family
mapping, separate implementation/body identities, Java default emission, actual
receiver and virtual dispatch, exact signature gates, whole-batch rejection,
source maps, binary inventory and the unchanged dependency/publication path.
Frontend rejection of unrelated same-spelled members remains authoritative. No
compiler, runtime, dependency or library API changes were made during review.

Executed from the project root with Temurin 25.0.4.1:

- With `JAVA_HOME=C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang`,
  `./gradlew.bat :jvm:test :cli:test :cli:prepareCompiler --offline --console=plain`
  passed in 9m 5s. The JVM suite executed **93 tests**, zero failures/errors;
  compilation, staging and the CLI suite were up-to-date. XML evidence is under
  `jvm/build/test-results/test/`. This was not a clean regeneration run.
- `./gradlew.bat :cli:test --tests '*CompileCommandTest.omittedDefaultInheritedImplementationIsExitOne' --offline --console=plain`
  then explicitly executed the new CLI regression: **one test passed**. The
  earlier cached CLI suite is not counted as newly executed review evidence.
- `python specs/experiments/009-interface-implementations/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **345 processes**. Evidence and per-process commands/logs:
  `build/acceptance-interface-implementations/20261101-092507-f3c8cdf7/`.
  Both canonical source orders matched the exact oracle in class-directory/JAR
  JVMs; java.base-only dependencies, source maps and binary inventory passed.
  All **328 API rejected batches** passed fail-fast emission/publication hooks;
  all **328 CLI rejected batches** passed exit/diagnostic/output checks.
- Additional independently written probes in
  `build/m9-independent-review/probe.py` compiled and ran in both declaration
  orders (four successful Java processes). They exercise dispatch through a
  different interface receiver, expression-bodied void defaults and construction
  from inherited bodies. Both runs printed exactly `10`, `7`, `5`, `15`, `8`,
  each on its own line. Sources and generated applications remain beside the
  probe; rerunning requires fresh output paths because publication is nonreplacing.
- Source search of build scripts and Java sources in model/typechecker/jvm/cli
  found no sibling-checkout references. `git -c core.whitespace=cr-at-eol diff --check`
  passed after the review documentation update.

Limits: Windows/JDK 25 execution only; no new clean build, full parser/typechecker
suite rerun, separate M3–M8 acceptance-runner rerun, or OS-enforced filesystem/
network audit. Prior clean and acceptance evidence remains in §9.5. No original
library implementation execution or permanent library ABI is claimed. Existing
working-tree changes were preserved; review changes only record results and
align current review status. Nothing was staged or committed.

## 9.7 Milestone closure (2026-11-01)

The user explicitly requested: “mark M9 as completed and amend the commit we
just made with that completion”. **M9 is completed and closed within spec 009.**
Implementation and validation evidence is preserved in §9.4–9.5; independent
review in §9.6 found no actionable defects. Earlier pending statements remain
as historical evidence and are superseded by this closure.

Closure adds no language capability, library execution claim, permanent ABI or
dependency-policy change. All exclusions in spec 009 remain in effect. Inherited
computed interface properties are the recommended next investigation, not an
approved M10 implementation contract.

Only status documentation changed for closure. The staged whitespace check
passed; executable tests were not repeated because implementation was unchanged.
This closure is included by amending the M9 implementation commit at the user's
request.
