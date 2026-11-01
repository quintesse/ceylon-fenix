# M11: interface-chain investigation and proposed scope

## 11.1 Investigation and proposal (2026-11-01)

Status: **PROPOSED; AWAITING USER APPROVAL**. M1–M10 remain completed and closed.
The user requested investigation/planning only, following AGENTS and the reuse
roadmap, with no production compiler changes, milestone closure or commit.
Read PLAN, reuse report R1–R5, spec 010, M10 investigation/review/closure evidence,
relevant frontend/model/backend sources and pinned original library sources.
Fenix baseline: `8b7315b`; initial `git status --short` was empty. No existing
worktree changes were discarded. The sibling checkout was read-only reference.

Delivered [option comparison and dependency report](../../specs/011-interface-chains-investigation.md),
[proposed spec 011](../../specs/011-interface-chains.md),
[exact candidate/oracle and reproducible experiments](../../specs/experiments/011-interface-chains/README.md).
Recommendation: non-generic single-parent interface chains with exact implemented
interface actuals and transitive reference transport, disjoint class ancestry,
existing private Java-default representation. This is **compiler prerequisites
only**, with zero newly demonstrated complete unchanged library implementation
closures. Broad DAGs/diamonds, re-abstraction, generics/bridges, new properties/state,
initialization, library ABI/imports and dependency-policy changes remain excluded.

Executed from `E:\ProjectsOther\ceylon\ceylon-fenix`:

```powershell
git status --short
git log -1 --oneline
java -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/011-interface-chains/run.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

- JDK: Temurin 25.0.4.1+1, minimum release 25 used for probe/prototype javac.
- Gradle preparation passed in 2 seconds; 14 tasks up-to-date. This was **not**
  a clean regeneration/build or a test-suite execution.
- Full investigation runner passed **48 logged commands**, exit 0, first full
  invocation. Evidence: `build/investigation-011/20261101-132818-2d2cc2e7/`.
  `commands.json` contains actual argv/cwd/expected and observed exit statuses;
  `summary.json` contains per-case boundary results; stdout/stderr are separate
  files per command. Compiler input hashes are in `compiler-sha256.json`.
- **29 API probe batches:** all parse; 26 pass the original JVM syntax gate;
  direct semantic checks succeed for 22 and fail for seven. Every baseline
  compile rejects with located diagnostics, empty artifacts and fail-fast
  emission/publication hooks unreached. The semantic checker was deliberately
  also called separately for syntax-gated fixtures, not reached by their compile.
- **Six compiler CLI rejection processes:** candidate forward/reverse, same-file
  use before/after, mixed declaration/unused use/valid entry forward/reverse.
  Exit 1, empty stdout, located stderr, absent destination and no staging residue
  or internal error. Reversing operands tests API stability, but the frontend
  sorts source names; actual traversal permutations remain future acceptance.
- **Two handwritten Java prototype executions:** directory and executable JAR
  each match the tracked 25-line oracle. Java self reference equality passed;
  javap recorded ordinary extends/default methods and virtual calls; jdeps
  reported java.base only. These are **not Fenix-generated chain executions**.
- **One genuine production execution control:** copied unchanged M10 candidate
  compiled with the copied M10 distribution and printed its existing 29-line
  oracle. No other production regression suite was rerun.
- Other logged commands: four revision/status/version reads; two javac calls;
  jar, javap, jdeps and the M10 compile, giving 48 commands total.
- Thirteen read-only pinned Git-blob acquisitions additionally snapshot eleven
  `.ceylon` files, original String.java and language LICENSE from
  `060c4faecbcf0f334565832354683b4bb1d31e2c`. Snapshot byte hashes are in
  `pinned-sha256.json`. They are source-inspection evidence; no original library
  source was compiled or executed by this runner. No adaptation was made.

Selected actual diagnostics and identities:

```text
api\Root.ceylon:12:1 UNSUPPORTED Only class satisfaction of direct admitted interfaces is executable
api\Root.ceylon:18:1 UNSUPPORTED Only class satisfaction of direct admitted interfaces is executable
app\run.ceylon:24:5 UNSUPPORTED Unsupported value carrier for scalar consumption
case.ceylon:1:168 SEMANTIC 350 type 'C' inherits but does not refine multiple definitions of 'n'
case.ceylon:1:83 SEMANTIC 9000 type of member must be assignable to type of refined member 'n' in 'A'
case.ceylon:1:23 SEMANTIC inheritance is circular: definition of 'A' is recursive, involving 'A', 'B'
```

Case names disambiguate the last three one-file sources: competing-refinements,
wrong-type and cycle. Logs retain complete messages and both independently run
frontend/compiler diagnostics; repeated messages are not extra cases. Candidate
assertions verify Child/Leaf/Special actuals refine the Root slot, Leaf inherits
Child.weight as its nearer implementation, and other::Root.caption is distinct.

Inspection additionally found the interface-actual annotation gate and emitter
`implements` clause that must change, plus direct-only `consume()` reference
conversion. Removing the parent-edge rejection alone would be incomplete.
Legal re-abstraction, resolved/passive diamonds, multiple disjoint parents and
covariant/nullable-result refinement pass the frontend but remain outside the
proposed milestone. Block getter/generic/tuple fixtures fail original syntax
admission; their separately successful semantic checks are not backend admission.

A source search for `ceylon-eclipse|\.\./ceylon` in root/subproject Gradle files,
JVM/CLI production sources and semantic bootstrap sources returned no matches.
All compiler argv use copied JARs/local sources; only acquisition commands point
at the sibling. This is source/input evidence, **not OS-enforced filesystem or
network isolation**. Full native-JVM library semantic analysis, complete runtime
closure, production M11 execution, new source maps and future regression/negative
matrices were not executed. M10's closed evidence remains unchanged.

Pending user decisions are the exact bounded chain scope (versus broader DAG or
generics), extension of the private Java-default representation, and acceptance
of a prerequisite-only milestone. Nothing was staged or committed; no production
compiler, runtime, dependency, build configuration or existing test was changed.

### Final planning artifact audit (2026-11-01)

```powershell
python build/investigation-011/audit.py
git -c core.whitespace=cr-at-eol diff --check
```

The disposable audit independently asserted the 48 command exit results and
29 expected parser/syntax/semantic/backend classifications; the exact 25-line
spec/oracle/prototype agreement; five copied JARs and four copied candidate files;
thirteen pinned snapshot hashes and normalized checkout comparisons; and 66 local
Markdown link targets. CRLF normalization was used only to compare checkout
bytes to pinned blobs, not to rewrite sources. All checks passed. Audit output
is `final-audit.json` in the full-run evidence directory; the disposable script
remains at the command path above. Whitespace validation passed. Git checks
confirmed no production-source or staged changes. These are artifact/evidence
checks, not an additional compiler-suite or chain-execution result.

## 11.2 User acceptance and implementor handoff (2026-11-01)

The user explicitly instructed: “Mark this proposal as accepted and create
instruction s to pass to an implementor model”. **Spec 011 is accepted for
implementation within its existing bounded contract.** This accepts all three
decisions: single-parent non-generic interface chains with exact implemented
refinements and transitive upcasts/disjoint class ancestry; extension of the
private Java-default representation; and a compiler-prerequisite-only outcome
with zero newly demonstrated complete unchanged library implementation closures.

Earlier pending-approval statements in §11.1 and the investigation report are
historical and superseded by this entry. M1–M10 remain completed and closed.
M11 implementation has not started; it is neither completed nor closed.
No broader graph, library ABI, dependency-policy or source-adaptation decision
was approved. Implementation within spec 011 is authorized without reconfirming
these decisions; a material scope expansion needs a concrete proposal first.

Created the [implementor handoff](../../specs/011-interface-chains-implementation-handoff.md)
with required reading, approved boundaries, implementation checkpoints,
production-validation commands, evidence requirements and the independent-review
handoff. Updated current status in PLAN, spec, report and history index; preserved
the investigation fixtures, oracle and earlier evidence. This task records
acceptance and prepares instructions only; no compiler implementation was made.
Milestone closure and commit remain unauthorized.

Documentation/link, unchanged-oracle/fixture and whitespace checks were performed
for this update. Compiler tests were not rerun for this documentation-only change.
Nothing was staged or committed.

## 11.3 Implementation and validation (2026-11-01)

The user requested implementation and validation of accepted spec 011, preserving
the existing worktree and handing off for independent review, without closure or
commit. Started at `8b7315b`; the initial worktree already contained modified
PLAN/history-index files and untracked M11 spec/investigation/handoff/history/
experiment files. Those changes were preserved. Read the required plan, accepted
spec/handoff, investigation, reuse roadmap/preservation rules, M10 boundary and
history, exact candidate/oracle and relevant frontend/model/backend/tests.

Production implementation is confined to ScalarLowering and JavaEmitter:

- Register invocation-owned source ancestry before lowering uses. Traverse source
  declaration identities iteratively for transitive reference conversions and
  pairwise ancestor overlap checks. Interfaces admit at most one non-generic
  source-interface parent; class branches must have disjoint explicit ancestors,
  including empty ones. Implicit runtime supertypes are not traversed.
- Admit implemented interface actual methods and scalar expression getters through
  resolved language annotation identities. Explicitly reject actual-formal
  re-abstraction. Retain root dispatch slots, separate implementation identities,
  lexical receivers, body kinds and existing exact-signature/scalar checks.
- Emit interface `extends` using the existing IR parent list and Java defaults;
  classes retain `implements`. No inherited body copies, helper binaries, bridges
  or receiver wrappers are introduced.
- Remove the old immutable-reference-local gate because spec 011 explicitly
  includes reference local assignment. Existing local binding, carrier consumption
  and assignment operations provide transitive transport without new state or
  conversions. Mutable object properties and nullable reference carriers stay
  excluded. No compiler pipeline, dependency, build, runtime or library change.

Added InterfaceChainCompilerTest and a separate `production.py` plus
ProductionAdmission.java. Preserved the original investigation runner/probe,
Java prototype, four candidate files and exact oracle. The new runner copies
compiler/source inputs, executes real Fenix output, checks class/JAR oracles,
inventory/descriptors/defaults/no bridges, self identity, exact maps, source/member
permutations, deep chains, exact signatures, effects and failures. Rejection
matrices record parser/syntax/direct-semantic/backend boundaries separately and
install fail-fast emission/publication hooks; syntax failures also guard the
semantic-checker seam. CLI failures require exit 1, empty stdout, located errors
and absent output/staging. Infrastructure tests cover every new nested collision
(directory/JAR), hostile names, dependency mutation and publication races.

Superseded negative assertions have explicit execution replacements: M8 empty
chains and mutable reference locals; M9 inherited methods through a simple chain;
M10 inherited computed getters through a chain, including an unused admitted
interface. Neighboring diamonds, generic/signature/property/body exclusions and
semantic errors remain. Runner counts below are actual new counts, not the old
M9/M10 totals. Historical investigation assertions still expect M10 rejection.

Development commands and corrections (not final acceptance):

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*InterfacePropertyCompilerTest' :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :jvm:test --tests '*InterfaceChainCompilerTest' :cli:prepareCompiler --offline --console=plain
python specs/experiments/011-interface-chains/production.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

- The M10 property checkpoint passed in 37 seconds (`build/m11-checkpoint.log`).
- Initial focused chain run: 5 tests, one failure at the old immutable-reference
  local gate. Removed that gate within spec 011. The second run exposed an invalid
  test attempting to print nullable String without narrowing; corrected the test
  to use existing `exists`, preserving nullable semantics. Third focused run passed
  all five tests in 41 seconds (`build/m11-chain-tests-3.log`). Additional
  infrastructure tests were subsequently included in final regression coverage.
- Production development evidence `20261101-205311-e22f4177` verified canonical
  class/JAR output and physical/map/identity/order checks, then correctly rejected
  the mutable reference local while the copied distribution still had the old gate.
  Restaged after the fix. `20261101-205509-45311e35` reached a harness directory-name
  collision between the effects fixture and its dependency directory; renamed the
  fixture directory. `20261101-205658-468ffd03` correctly rejected the newly written
  Effects utility because the test omitted required `final`; fixed the utility,
  without changing interop admission. Logs are `build/m11-production-development.log`,
  `build/m11-production-2.log` and `build/m11-production-3.log`.
- The first clean regression run detected the same missing-`final` mistake in the
  separate hostile-name test's Numbers fixture. Corrected that fixture and retained
  the failed run log at `build/m11-clean-check.log`; it is not a successful gate.

Final command/results and review handoff are recorded below after completion.
No original library implementation was imported, adapted or executed. This is
compiler-prerequisite progress, with **zero newly demonstrated complete unchanged
original library implementation closures** and no permanent library ABI decision.
M11 remains open; nothing was staged or committed.

### Full regression gates and harness completion

Commands executed from the project root (JDK variable expands to the verified
Temurin 25.0.4.1+1 installation):

```powershell
$m11Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$env:JAVA_HOME = $m11Jdk
.\gradlew.bat --version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $m11Jdk
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $m11Jdk
python specs/experiments/006-nullable-text/run.py --jdk $m11Jdk
python specs/experiments/007-bounded-loops/run.py --jdk $m11Jdk
python specs/experiments/008-reference-objects/run.py --jdk $m11Jdk
python specs/experiments/009-interface-implementations/production.py --jdk $m11Jdk
python specs/experiments/010-interface-properties/production.py --jdk $m11Jdk
python specs/experiments/011-interface-chains/production.py --jdk $m11Jdk
git -c core.whitespace=cr-at-eol diff --check
```

Observed successful regression gates:

| Gate | Result | Evidence under ignored build output |
| --- | --- | --- |
| Gradle/JDK | Gradle 9.2.1 launcher and daemon use JDK 25.0.4.1 | `m11-gradle-version.log` |
| Clean offline regeneration/check/staging | Passed in 15m 15s, all 24 tasks executed; 109 JVM + 35 CLI + 101 typechecker tests = 245, zero failures/errors/skips | `m11-clean-check-final.log`, `m11-final-test-counts.json`, module XML reports |
| Scalar/JVM production control | Passed, includes class/JAR executions and java.base inspection; reads all 245 clean-suite results | `m11-regression-jvm.log`, `acceptance-jvm/20261101-215724-c7cc9d4c/` |
| Explicit Java interop | Passed 190 processes | `m11-regression-java-interop.log`, `acceptance-java-interop/20261101-200133-55eccdd6/` |
| M6 nullable text | Passed 26 processes | `m11-regression-m6.log`, `experiments/006-nullable-text/20261101-205810-d0f6688e/` |
| M7 bounded loops | Passed 35 processes | `m11-regression-m7.log`, `acceptance-loops/20261101-205916-f0c0ef89/` |
| M8 reference objects | Passed 40 processes, including the new empty-chain/mutable-reference execution replacement | `m11-regression-m8.log`, `acceptance-reference-objects/20261101-210005-e22378e7/` |
| M9 inherited methods | Passed 331 processes; 39 excluded families × 4 variants × 2 orders = 312 API rejection batches, plus matching CLI failures | `m11-regression-m9.log`, `acceptance-interface-implementations/20261101-205810-7de141e0/` |
| M10 computed getters | Passed 164 commands; 120 API rejection batches (12 excluded families × 8 + 12 semantic families × 2) | `m11-regression-m10.log`, `acceptance-interface-properties/20261101-211129-70fecc9c/` |

The first clean run completed 109 JVM tests with exactly one failure: the invalid
non-final test utility noted above. Its 13m 25s failure and XML reports are preserved
in `m11-clean-check.log` and `m11-first-clean-jvm-results/`; the corrected full clean
run is the successful gate above. No production source changed after that run.

Two production development runs exposed one additional harness defect: the
permutation code called its Root-interface text `root`, shadowing the project
Path. In the older run `acceptance-interface-chains/20261101-205737-7c6cea54/`,
that shadow caused a later harness path construction to fail; the traceback source
line reflects the script's subsequent expansion while the process ran. In
`acceptance-interface-chains/20261101-211243-79a7362c/`, all **341 subprocess checks
and 280 API rejection batches passed**, then the final distribution-hash audit hit
the shadowed Path. Logs are `m11-production-4.log` and `m11-production-final.log`.
Renamed the source-text variable to `root_text`; no compiler change was required.
A standalone audit completed the previous run's pending checks: all five compiler
JARs and four source files matched, every logged command had its expected exit,
280 API rejection batches passed and no staging residue existed. Results are
`completed-audit.json` in the latter evidence directory. This separately completed
audit is not represented as an uninterrupted successful runner invocation.
A fresh complete corrected invocation is recorded below.

An additional disposable same-spelled-formal probe with disjoint Left/Right chains
and a class constructor actual was rejected by the original frontend at
`run.ceylon:5:1`, exit 1: unrelated supertypes A/B both define n. Evidence:
`m11-extra-boundary/run.ceylon` and `result.txt`. It did not reach javac or broaden
member-identity merging.

Searches of Gradle and production JVM/CLI/semantic bootstrap sources found no
sibling-checkout reference. Compiler argv use copied five-JAR inputs and local
source/dependency files; application argv contain their own classes/JAR and, only
for explicit utility fixtures, the local utility classes. Canonical jdeps reports
java.base only. Hashes, source inspection, fresh homes and explicit argv establish
input isolation; they are **not OS-enforced filesystem/network denial**. No original
library body was imported, adapted or newly executed. The new unchanged complete
library-implementation-closure count remains zero.

After the full clean gate, expanded the collision fixture from four positions to
all nine nested positions matching the canonical inventory, using a nine-type
chain and both directory/JAR dependency inputs (18 rejection checks). Ran:

```powershell
.\gradlew.bat :jvm:test --tests '*InterfaceChainCompilerTest.everyNewNestedBinaryIsCollisionChecked' --offline --console=plain
```

Passed in 27 seconds; one focused JUnit test, zero failures/errors/skips. Evidence:
`build/m11-nine-binary-collisions.log` and the current focused JVM XML report.
The full clean reports were preserved before that targeted task replaced its
module reports: `build/m11-clean-final-results/{jvm,cli,typechecker}/`.
`build/m11-preserved-suite-audit.json` verifies the preserved 245-test totals and
successful focused collision result. This was a test-only coverage expansion;
compiler production code and staged distribution bytes remain unchanged.

### Corrected complete M11 production acceptance and review handoff

The fresh corrected invocation passed end to end, exit 0: **341 logged commands,
280 API rejection batches, 32 excluded families and twelve semantic-error
families**. Evidence:
`build/acceptance-interface-chains/20261101-225708-2a7c2682/`; complete log:
`build/m11-production-complete.log`. Every command's argv/cwd/expected/actual exit
and stdout/stderr is recorded in `commands.json`; `summary.json` records totals.
The 140 distinct rejection folders classify once each as 44 original-syntax
rejections, 84 typed-backend exclusions and 12 semantic failures; each compiler
API batch is then checked in both operand orders. Separately invoked frontend
results after a syntax rejection are recorded without claiming that the compiler
ran semantic analysis on that path. Stable frontend codes 350/500/600/9000,
located diagnostics, fail-fast emission/publication and syntax/checker barriers
passed. CLI negative batches exited 1, with empty stdout and no output/staging.

Canonical class-directory and executable-JAR runs both matched the unchanged
25-line oracle, including the final newline after platform-newline normalization.
Both operand orders, actual declaration/member reordering, renamed same-package
source traversal permutations and a 24-edge chain passed. Exact interface actuals,
all getter kinds, nullable String/reference/void method transport, transitive
local assignment/arguments/returns/lexical this, constructor-property actuals,
disjoint branches, repeated/snapshot reads, receiver/two-argument/body ordering,
arithmetic/concatenation order, short circuiting and all six throwing paths passed.
All nine nested types were inspected with javap: correct ordinary inheritance and
default representation, no bridges/synthetic flags or helper inventory. Reflection
verified original self identity for all three applicable canonical classes. Class
and JAR inventories contain exactly ten binaries; canonical jdeps reports only
java.base. Six selected graph/getter/method/return/caller map predicates matched
exact 1-based source coordinates in the canonical files.

`build/m11-final-audit.json` checks all 341 exits, 280 API batches, the boundary
counts, absence of staging residue, four candidate files byte-identical to both
current fixtures and the first development snapshot, and all five compiler JARs
byte-identical to staging. `input-sha256.json` retains copied-input hashes.
`build/m11-documentation-source-audit.json` records 90 checked local link targets
and no sibling-checkout matches in the scanned Gradle/production source paths;
links and whitespace were rechecked after status updates. Source/argv/hash checks
remain distinct from OS-enforced filesystem/network denial.

**Implementation and validation are complete within accepted spec 011; M11 is
open and awaiting independent review.** The implementor has not performed or
claimed independent review. Current status is reflected in PLAN/spec/README/usage;
[review instructions](../../specs/011-interface-chains-review-handoff.md) identify
review seams, coverage entry points, evidence and reproducible commands. Historical
M10 rejection/prototype evidence remains unchanged and separate from this new
Fenix execution. Zero newly demonstrated complete unchanged original library
implementation closures; no library source/API, runtime input, dependency policy
or permanent ABI change. Existing worktree planning/experiment changes were
preserved. Nothing was staged or committed; closure remains unauthorized.

## 11.4 Independent implementation review (2026-11-02)

Reviewed the uncommitted M11 changes against spec 011, its review/implementation
handoffs and baseline `8b7315b`. **No actionable defects found.** Inspected graph
registration and identity-based traversal, disjoint ancestor rejection, root slot
versus implementation ownership, inherited signature checks, mutable reference
consumption, Java interface emission and the unchanged whole-batch publication
barrier. Audited replacement of newly admitted M8–M10 negatives with execution
controls and retention of adjacent exclusions. No compiler or test source changed
in this review.

Independently executed from the project root:

```powershell
$m11Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$env:JAVA_HOME = $m11Jdk
.\gradlew.bat :jvm:test :cli:test :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :cli:cleanTest :cli:test --offline --console=plain
python specs/experiments/011-interface-chains/production.py --jdk $m11Jdk
git -c core.whitespace=cr-at-eol diff --check
```

The first Gradle command passed in 9m 59s and executed the complete **109-test JVM
suite**; compilation/staging and CLI tests were up-to-date. The second command
therefore forced fresh execution of the **35-test CLI suite**, passing in 2m 48s.
Both suites had zero failures, errors or skips. Preserved XML reports and totals:
`build/m11-independent-review/{jvm-results,cli-results,test-counts.json}`.
This review did not repeat clean regeneration or all historical acceptance runners;
those remain implementor evidence in §11.3, not independently rerun claims.

The production runner passed end to end: **341 commands, 280 API rejection batches,
32 excluded families and 12 semantic-error families**. Evidence:
`build/acceptance-interface-chains/20261101-234405-2ef235f1/`, including
`summary.json`, `commands.json`, `admission-boundaries.txt` and copied-input hashes.
This independently checks the exact 25-line class/JAR oracle, source-order
permutations, deeper chains, effects and abrupt completion, identity, exact maps,
binary inventory/no bridges, java.base dependencies and pre-emission rejection.

An additional independent execution probe changes a mutable Root reference from
First to Second through a three-interface chain, retains a snapshot of First,
then changes a mutable Middle reference and transports it through an inherited
reference-returning method. Its exact stdout was `3\n7\n3\n7\n` (platform newline
normalization). Reproduce with the retained source:

```powershell
& "$m11Jdk/bin/java.exe" -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m11-independent-review/fresh-output --entry run build/m11-independent-review/run.ceylon
& "$m11Jdk/bin/java.exe" -cp build/m11-independent-review/fresh-output/classes org.eclipse.ceylon.fenix.generated.Program
```

Source search of root Gradle files and production JVM/CLI/semantic sources found
no sibling-checkout reference. The runner's source/JAR byte checks and explicit
argv establish input isolation, not OS-enforced filesystem/network denial.
No original library implementation was newly imported or executed; complete
unchanged library closure count remains zero.

Review complete; **M11 remains open pending explicit closure/commit authorization**.
Only review evidence and current status documentation were updated. Nothing was
staged or committed.

## 11.5 Milestone closure (2026-11-02)

After the independent review in §11.4, the user explicitly requested:
“Mark M11 as closed and commit the relevant changes”. M11 is therefore closed
within the accepted spec 011 boundary: single-parent non-generic interface chains,
exact implemented interface refinements, transitive reference transport and
disjoint class satisfaction. This authorization supersedes the earlier pending
closure/commit statements in the milestone records and handoffs.

The milestone commit includes the implementation, focused tests, updated M8–M10
acceptance controls, M11 specification/investigation/acceptance fixtures and
usage, implementation, review and closure documentation. No compiler or test
behavior changed after independent review. Closure updates are documentation
only; the 109 JVM tests, 35 CLI tests, 341 acceptance commands and 280 API
rejection batches in §11.4 remain the applicable executed validation. Whitespace
and staged scope were checked before committing; tests were not repeated for
these status-only edits.

Broader graph forms, generics, bridges, library ABI/import decisions and the next
milestone remain separate decisions. No original library implementation closure
or library API change is claimed. Generated output and local validation evidence
remain ignored build artifacts.
