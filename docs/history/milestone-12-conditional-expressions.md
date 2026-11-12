# M12: conditional-expression investigation and proposal

## 12.1 Investigation and proposal (2026-11-12)

Status: **PROPOSED; AWAITING USER APPROVAL**. M1–M11 remain closed.
The user authorized investigation, focused experiments and planning documents,
expressly excluding production M12 changes, milestone closure and commit.

Initial inspection found HEAD 379c76e (M11 closure), clean worktree and no later
commits. Read AGENTS, PLAN, reuse report R1–R5, spec 011, M11 review §11.4 and
closure §11.5; traced relevant lowering/emitter/IR, frontend AST/checker/model,
bootstrap and original library bodies. Read the sibling PROJECT_OVERVIEW.md;
its existing untracked status was preserved. Upstream HEAD is still
060c4faecbcf0f334565832354683b4bb1d31e2c.

Delivered the [candidate/dependency investigation](../../specs/012-conditional-expressions-investigation.md),
[concrete proposal](../../specs/012-conditional-expressions.md) and
[reproducible experiments](../../specs/experiments/012-conditional-expressions/README.md).
Compared scalar/text lazy expressions, reference-only generic transport, instance
initialization/state, and multiple-parent interface graphs. Recommend bounded
R3(a) expressions with private branch-local sequencing and existing carriers;
the roadmap does not require finishing every R2 feature first.

This is **prerequisite-only**, with zero new complete unchanged original library
implementation closures. The candidate is synthetic. No production source,
library source/API, build configuration, runtime dependency or public ABI changed.

### Commands and evidence

Executed from E:\ProjectsOther\ceylon\ceylon-fenix:

    git status --short
    git log -6 --oneline
    $env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
    .\gradlew.bat :cli:prepareCompiler --offline --console=plain
    python specs/experiments/012-conditional-expressions/run.py --jdk $env:JAVA_HOME
    python specs/experiments/012-conditional-expressions/run.py --jdk $env:JAVA_HOME --snapshot build/investigation-012/20261112-093830-b6eb2895/pinned
    git -c core.whitespace=cr-at-eol diff --check

Offline staging passed in 6 seconds; all 14 Gradle tasks were up-to-date.
It was not a clean regeneration or full regression rerun. Temurin reports
25.0.4.1+1-LTS. No network resolution or legacy build tool was requested.

Attempt history, retained under ignored build/investigation-012:

| Directory | Outcome |
| --- | --- |
| 20261112-093809-e319ad98 | Acquisition stopped because the harness requested nonexistent root NOTICE. Corrected to upstream dist/NOTICE. No compiler execution or production change from this attempt |
| 20261112-093830-b6eb2895 | First complete run: 15 logged commands, 14 baseline cases, all expected exits/oracles |
| 20261112-094650-d64f8493 | Same 14-case run replayed from hashed snapshots, without sibling acquisition; passed |
| 20261112-094754-45cfdd54 | Expanded final run/replay: added nonoptional-default warning and exists else-view controls; 15 logged commands, 16 baseline cases |

Final results:

- Sixteen synthetic cases parse; fourteen independently check successfully and
  two produce expected semantic errors. Fourteen fail original syntax before
  the compiler's checker. Initialization and diamond pass syntax/semantics and
  fail typed lowering. All sixteen reject before emitter/publication with located
  diagnostics, zero artifacts and no destination.
- Non-Boolean condition and optional then RHS yield semantic errors with code 0
  in independent checking. Inspection of checkOptional revealed that a nonoptional
  default LHS is a warning, not an error; the expanded probe confirmed this and
  the proposal explicitly retains that legal text case. ThenOp=Integer? inside
  DefaultOp=Integer and IfExpression=true|false are recorded model facts.
- The candidate checks independently but CLI compilation rejects original syntax
  in both operand orders, exit 1, empty stdout and no output/staging. Neither
  reversed operands nor the Java prototype prove production traversal independence.
- Seven unchanged pinned original .ceylon snapshots parse and fail original
  syntax. Original-file semantic/native-body checking was not rerun here.
  Nine snapshot hashes include language/LICENSE and dist/NOTICE. No production
  original is added/adapted; zero original implementation bodies are newly executed.
- Handwritten Java class-directory and executable-JAR controls match the 26-line
  oracle exactly; jdeps reports java.base. This is representation evidence only.
- Actual Fenix compilation/execution of the unchanged copied M11 canonical program
  matches its 25-line oracle. No M12 Fenix execution occurred. M11's full review
  remains historical evidence, not rerun by this planning task.

Each complete run records commands.json, per-command stdout/stderr, summary.json,
input and compiler JAR hashes, and pinned-source hashes. Snapshot replay reads only
the prior Fenix build snapshot; compiler/runtime argv never refer to the sibling
checkout. Production/build source scan and final document audit are recorded in
build/investigation-012/planning-audit.json. These checks establish source/input
independence, not OS-enforced filesystem or network denial.

Final audit passed: 74 local documentation links, whitespace checks including
new untracked files, 102 production/build files scanned with zero sibling-path
matches, expected exits for all 15 final-run commands, 16 rejection cases and
input/snapshot hashes. The audit also confirmed HEAD remained 379c76e, no staged
files, and all changes confined to PLAN/history/specs/experiments. Local audit
command: python build/investigation-012/audit.py; its generated script and JSON
remain ignored evidence. No full production test suite was run for these documents.

### Approval boundary

M12 remains proposed. Before implementation, select/approve the scalar/text slice
and exclusions, private typed expression regions using existing carriers, and
prerequisite-only success. No library API change is requested. Generic/bridge,
reference/optional-numeric, broader conditions/graphs, initialization and library
layout/native binding decisions remain open. Nothing was staged or committed;
no milestone was closed.

## 12.2 User acceptance and implementor handoff (2026-11-12)

The user explicitly requested: “M12 proposal accepted for implementation.
Give me instructions to pass to an implementor model.”
This authorizes implementation and validation of spec 012's complete bounded
scope: scalar/text conditional expressions, private typed expression regions with
existing carriers, and prerequisite-only success without a promised original
library implementation closure. It supersedes pending-approval wording in §12.1
and the investigation. It does not authorize closure, commit or broader scope.

Prepared the [implementor handoff](../../specs/012-conditional-expressions-implementation-handoff.md)
with startup inspection, exact semantic/carrier boundaries, runnable checkpoints,
production acceptance, regression gates and independent-review deliverables.
Updated PLAN and specification/status links to accepted for implementation.
The implementor should proceed without asking again about accepted decisions;
material expansion still requires a concrete revised proposal.

At handoff HEAD remains 379c76e. Earlier planning changes are modified/untracked
and intentionally preserved. No production source or build configuration changed;
implementation has not started. Original baseline experiment/prototype evidence
and the candidate/oracle are retained. Documentation links and whitespace were
checked; production tests were not rerun for this documentation-only handoff.
No staging, commit, milestone closure or independent implementation review occurred.

## 12.3 Implementation and validation (2026-11-12)

Implementation and validation of accepted spec 012 are complete within its bounded scope.
Independent review remains pending; milestone closure and commit remain unauthorized/unperformed.
Startup inspection found HEAD `379c76e342c86701edd877235d889c85f3854c9a` and exactly
its existing M12 planning/history/experiment modifications and untracked files.
Read AGENTS, PLAN, accepted specification/handoff and relevant investigation,
frontend/model, backend, preservation roadmap and M6/M7/M11 contracts. Preserved
all existing planning/prototype evidence; no unrelated changes were removed.

### Implementation

`ScalarIr.Region` and the new invocation-owned `ExpressionRegions` pass represent
ordered evaluation statements plus a typed value. Ordinary operands complete in
source order, with earlier values captured before a later region. Selects assign
local results in nested branches; lazy Boolean right operands remain branch-local.
The emitter executes while-condition regions inside each test, retaining source
loop labels and continue/break behavior. No frontend models reach emission.

`ScalarLowering` now admits Boolean/text-exists if expressions, text defaulting,
standalone text then and grouped paired primitive/text then/default expressions.
It recognizes the pair before requiring an unsupported intermediate optional
numeric carrier. Boolean singleton/union and String/null union recognition uses
canonical declaration identities. Physical nullability is derived from branch
carriers, independently of semantic String types, including inferred locals.
Exists snapshots have fresh invocation-owned names; expression views are restored
lexically, including on rejection. Both arms and all supplied bodies remain
subject to admission. No compiler input, dependency, javac or publication API was
changed; no generator, imported frontend/model/library code or build dependency
was changed. The private scalar/text/reference carrier set is unchanged.

Eight focused JVM tests cover contexts, laziness/snapshots, exclusions, physical
null joins/inferred storage, every canonical binary collision in directory/JAR
inputs, hostile names/dependency mutation and racing nonreplacement. Two obsolete
M6 nullable-text rejection assertions (text default and text-exists expression)
were replaced by a dedicated execution control; adjacent exclusions remain.
No tests were disabled. The separate production runner/probe extend this with
exact canonical execution, carrier/context matrices, effects, null/throw/loop
controls, source permutations, exact maps, binary inspection and batch rejection.

### Runnable checkpoints and corrections

Executed from the project root with Temurin JDK 25.0.4.1+1:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*NullableTextCompilerTest' --tests '*LoopCompilerTest' --tests '*InterfaceChainCompilerTest' --tests '*JavaInteropCompilerTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' :cli:prepareCompiler --offline --console=plain
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
```

- Sequencing behind unchanged syntax passed the first command in 3m 53s:
  `build/m12-checkpoint-1.log`.
- The first Boolean checkpoint exposed frontend `true|false`, which is not exactly
  Boolean in this bootstrap model. Added canonical identity-based Boolean union
  normalization; both focused tests then passed (`m12-checkpoint-2-corrected.log`).
- Text tests initially attempted illegal explicit nested redeclarations and used a
  newly specified exists name in its else arm. The frontend rejected those tests.
  Corrected fixtures to legal nested names and shorthand else views, retaining
  original scope semantics. Five focused tests passed in 18s
  (`m12-checkpoint-3-final.log`).
- Canonical production compilation exposed the distinct frontend `null|String`
  union. Added bounded canonical String/null recognition, without admitting general
  unions. All eight focused tests passed in 31s (`m12-focused-complete.log`);
  reports are preserved in `build/m12-focused-results/`.
- Production runner development corrected a Python bracket, an exact map expectation
  (`if` starts at column 16), an alias-annotated entry fixture and positive fixtures
  that consumed unchecked nullable fallback results without narrowing. These were
  harness errors; the compiler's physical-null rejection was retained. Failed runs
  and traces remain in `m12-production-development*.log` and their timestamped
  `acceptance-conditional-expressions/` directories.
- The negative probe observed that the frontend accepts a void-call arm as
  Anything; Fenix rejects it at typed admission. Moved this fixture from semantic
  errors to valid exclusions. The corrected focused boundary audit passed 64 API
  batches (one variant for each of 25 exclusions and seven semantic cases), with
  fail-fast emitter/publication hooks (`m12-boundary-correction-2.log`). This is
  separate from the full production matrix. A preliminary invocation had a wrong
  cases-directory argument; it is retained in `m12-boundary-correction.log`.
- Expanded positive development acceptance passed 66 commands:
  `build/acceptance-conditional-expressions/20261112-123645-ba18e491/` and
  `m12-positive-development.log`. Canonical class/JAR execution used the unchanged
  two candidate files and exact 26-line oracle. This is actual Fenix execution,
  distinct from the retained baseline parsing/checking and handwritten prototype.

The clean offline gate passed in **12m 46s**, all 24 tasks executed, with **117 JVM,
35 CLI and 101 typechecker tests (253 total), zero failures/errors/skips**.
`build/m12-clean-check.log`, `m12-clean-counts.json` and preserved XML under
`build/m12-clean-results/{jvm,cli,typechecker}/` record the result. JDK output is
`build/m12-jdk.log`. Final ordered production regressions also passed; observed outcomes follow below.

### Preservation and isolation

`build/m12-preservation-audit.json` compares both canonical sources, the oracle,
AdmissionProbe.java, ConditionalPrototype.java and run.py against the saved baseline
input SHA-256 manifest: all six files remain byte-identical. Baseline investigation
and prototype assertions remain intact and are not an M12 production gate. New
production evidence stays under separate ignored acceptance directories.

The current audit scans 161 production/build/script files with zero literal sibling
checkout references, verifies HEAD and an empty index, and checks local documentation
links. Its reproducible script is `python build/m12-audit.py`. Early audit attempts
needed Windows-path normalization and filtering directory glob matches; these were
audit corrections, not evidence of a production sibling dependency.
Copied compiler/source hashes, explicit argv, fresh home/runtime directories and
java.base inspection establish input isolation, **not OS-enforced filesystem or
network denial**. No original library source/API/native implementation was added,
adapted or newly executed. Newly demonstrated complete unchanged original library
implementation closures: **zero**. Existing imports/provenance remain unchanged;
this milestone chooses no permanent library ABI.

### Ordered production regression commands

The ordered sequence below follows the clean gate. A local ignored orchestrator,
`python build/m12-regressions.py`, runs these commands from the root, records each
exit in `build/m12-final-<gate>.json` and stops on failure. Command output is kept
in the matching `.log` files. Every command completed successfully; individual results and the final audit
are recorded below.

```powershell
$m12Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $m12Jdk
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $m12Jdk
python specs/experiments/006-nullable-text/run.py --jdk $m12Jdk
python specs/experiments/007-bounded-loops/run.py --jdk $m12Jdk
python specs/experiments/008-reference-objects/run.py --jdk $m12Jdk
python specs/experiments/009-interface-implementations/production.py --jdk $m12Jdk
python specs/experiments/010-interface-properties/production.py --jdk $m12Jdk
python specs/experiments/011-interface-chains/production.py --jdk $m12Jdk
python specs/experiments/012-conditional-expressions/production.py --jdk $m12Jdk
git -c core.whitespace=cr-at-eol diff --check
```

Observed completed gates, all exit 0:

| Gate | Result | Evidence directory under build/ |
| --- | --- | --- |
| Scalar/JVM | 253 clean-suite results; class/JAR oracle, java.base and unreadable-input controls pass | `acceptance-jvm/20261112-114114-30465607/` |
| Explicit Java interop | 190 processes pass | `acceptance-java-interop/20261112-114215-7b3ff569/` |
| M6 nullable text | 26 processes pass | `experiments/006-nullable-text/20261112-124647-73354ea0/` |
| M7 bounded loops | 35 processes pass | `acceptance-loops/20261112-124736-f8aaa78a/` |
| M8 source objects | 40 processes pass | `acceptance-reference-objects/20261112-124820-a9244159/` |
| M9 inherited methods | 331 processes and 312 API rejection batches pass | `acceptance-interface-implementations/20261112-124920-6bc0d1e6/` |
| M10 computed getters | 164 commands and 120 API rejection batches pass | `acceptance-interface-properties/20261112-125842-ddc0e96a/` |

Additional development controls completed before the final M12 gate:
`m12-positive-final-development.log` records **68 passing commands** under
`acceptance-conditional-expressions/20261112-125742-bb8442b5/`, including the added
getter/carrier/context cross products. `m12-use-semantics-corrected.log` confirms
26 use-before-declaration fixtures independently typecheck. Its first run exposed
an invalid `switch(true)` fixture with a false case; changed the switched input to
a Boolean comparison, preserving the switch exclusion. The new reference-exists
family independently checks successfully with a frontend nonoptional warning and
fails typed admission in both orders (`m12-reference-exists-boundary.log`).
Four Java physical-null exclusions pass eight API fail-fast batches
(`m12-raw-boundary.log`). These focused controls are separate from the final full
production matrix. The rejection probe now distinguishes semantic warnings from
errors rather than rejecting a legal warning alongside an unsupported diagnostic.
No compiler/JVM-test source changed after the clean successful gate.

### Complete final M12 production acceptance and review delivery

All ordered gates completed with exit 0. M11 passed 341 production commands and
280 API rejection batches under
`build/acceptance-interface-chains/20261112-130619-f125b115/`.
The new **M12 production runner passed 308 commands and 238 API rejection batches**,
with 27 valid excluded families, 7 semantic-error families and four
explicit-Java physical-null exclusion families. Final evidence:
`build/acceptance-conditional-expressions/20261112-131829-8dbaca62/`;
runner log: `build/m12-final-m12.log`. No final regression failure required a
compiler change; the production compiler and JVM tests remain those of the
successful clean 253-test gate.

Both canonical operand orders compiled the exact two byte-identical candidate
files through the real copied Fenix compiler. All four actual class-directory/JAR
executions matched the unchanged 26-line oracle, including the final newline,
with only platform-newline normalization. Compilation stdout was checked exactly,
so application effects could not pass as compiler output. javap inspected every
canonical binary; class/JAR inventories contain exactly Program and two nested
source types, no extra helpers/closures/bridges/synthetic binaries. Class and JAR
jdeps each report java.base only. Runtime argv contain no compiler JARs.

Both outcomes of all four carriers pass across existing storage, assignment,
function/member arguments, block returns, specifiers and returns, plus positive
text exists and paired operators. Applicable primitive/text constructors, class
and inherited getters, nullable inherited methods, overrides, templates,
equality/arithmetic and Boolean if/while conditions pass. Receiver/argument and
operand order, nested fallbacks, scoped snapshots/else views, short-circuit paths,
while reevaluation after continue, nested transfers/break and all eight exact
throwing traces pass. Raw Java null propagation, nullable fallbacks, explicit
narrowing and legal redundant-default warnings are preserved.

The main rejection report classifies 115 distinct folders:
36 original-syntax, 7 semantic and
72 typed-admission exclusions, each compiled through the API in both
orders. Four additional raw-Java folders produce eight typed rejection batches.
Syntax-rejected batches do not reach the compiler checker; separate frontend
measurements are identified as such. Every API rejection avoids emitter and
publication hooks and returns an empty artifact inventory. Matching CLI failures
exit 1 with located stderr, empty stdout and no destination/staging. Parser/lexer
and missing-input checks retain their distinct behavior; missing input exits 2.
All six exact selected map predicates pass across declaration, return, branch,
condition and caller coordinates; every recorded map coordinate is positive.
Actual member/declaration/file traversal permutations pass, beyond reversed argv.
The clean focused infrastructure controls additionally cover every canonical
binary collision in directory/JAR inputs, hostile names, dependency mutation
recheck and racing nonreplacement. Existing isolation/processor/publication gates
all pass. No old production negatives needed replacement; only the two noted M6
JUnit assertions became execution controls.

`python build/m12-final-audit.py` verifies every final gate exit, 253 preserved
test results with zero failures/errors/skips, every logged M9–M12 command exit,
all copied hashes, all four canonical oracle executions, no M12 staging residue,
current source/probe snapshots, unchanged baseline files, local links, unchanged
HEAD and an empty index. Its result is `build/m12-final-audit.json`; the production
runner also keeps `commands.json`, `input-sha256.json`, admission boundary reports,
its own source/probe copies and `summary.json`. The source audit still establishes
source/argv/hash independence rather than OS-enforced sibling/network denial.
Windows/JDK 25 is the executed platform; broader platform support is not claimed.

README, implemented usage and PLAN now describe verified behavior and point to
[the independent-review handoff](../../specs/012-conditional-expressions-review-handoff.md).
**M12 is implemented and validated, open and awaiting independent review.**
The implementor has not claimed independent review, closed a milestone, staged
files or committed. M1–M11 remain closed. No library API/source change, native
adaptation, new runtime dependency, remote discovery or permanent ABI decision is
introduced. Newly demonstrated complete unchanged original library closures:
**zero**. Reference/optional-numeric conditional results, broader conditions,
generics/bridges, new initialization/state/property forms and wider graphs remain
outside the accepted scope.

The first final-audit invocation incorrectly counted every run with canonical
stdout as one of the four canonical-order class/JAR executions. Two successful
source-permutation executions also print that oracle. Corrected the audit to
require four canonical-order executions and six total oracle-matching executions.
The failed audit log remains `build/m12-final-audit.log`; corrected and post-doc
passes are `m12-final-audit-corrected.log` and `m12-final-audit-after-docs.log`.
This was an audit predicate correction, with no production/test-source change or
replacement of a failing compiler result.

## 12.4 Independent review (2026-11-12)

Reviewed the uncommitted M12 implementation against spec 012, the implementation
and review handoffs, and baseline `379c76e`. Inspected typed admission, physical
nullability, scoped captures, expression sequencing, loop emission, source maps,
and the unchanged compiler/dependency/publication boundary. No production source
or test changes were made by this review; the implementation remains open.

**Finding [P2]: reuse lowered operands for ordinary logical expressions.** In
`ExpressionRegions.region`, lines 45–54, `&&`/`||` first lower both operands to
inspect the right region. When that region has no statements, control falls
through and lowers both operands again. A left-associated chain therefore
satisfies `T(n) = 2*T(n-1) + O(1)`: exponential compiler work for already-supported
M11 syntax, even with no conditional expression. Reuse the computed left/right
regions on that path and add a long-chain regression check, including both logical
operators and a chain containing conditional work.

Executed an isolated typed-IR probe with JDK 25 and `-Xmx256m`: 16, 20 and 24
Boolean operands took 0.039, 0.162 and 2.073 seconds respectively. A separate real
CLI probe compiled `shared void run(){print(true && ... && true);}` with 16, 24
and 28 operands in 3.638, 7.370 and 46.870 seconds, all exit 0. These wall times
were measured while other validation was running; the duplicate-recursion defect
is established directly by source inspection and the isolated IR probe, not by
an assumed timing threshold. Evidence and probe sources are under ignored
`build/review-m12/` (`RegionProbe.java`, `region-probe.txt`, `chain-probe.py`,
`chain-results.json`). Reproduce the CLI symptom from the project root with a
fresh output path:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$m12Review = Join-Path 'build' ('m12-chain-review-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $m12Review | Out-Null
('shared void run(){print(' + ((1..28 | ForEach-Object { 'true' }) -join ' && ') + ');}') |
    Set-Content (Join-Path $m12Review 'run.ceylon')
Measure-Command {
    & "$env:JAVA_HOME/bin/java.exe" -Xmx256m -cp 'cli/build/parser/lib/*' cli/compile.java `
        --out (Join-Path $m12Review 'output') --entry run (Join-Path $m12Review 'run.ceylon')
}
```

Review validation results follow below. M12 needs the performance fix and a
follow-up review before closure. No library implementation closure, API change,
new runtime dependency, or permanent ABI decision is claimed.

Fresh validation completed successfully:

- `$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'; .\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain`
  exited 0 in 13m 28s, with all 24 tasks executed. Fresh XML reports contain
  117 JVM, 35 CLI and 101 typechecker tests (253 total), zero failures/errors/skips.
  Review copies and aggregate counts are in `build/review-m12/test-results/` and
  `build/review-m12/test-counts.json`.
- `python specs/experiments/012-conditional-expressions/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  exited 0: 308 commands, 238 API rejection batches, 27 excluded families, seven
  semantic families, four raw-Java negative families and six exact map checks.
  The canonical class-directory/JAR executions match the unchanged 26-line oracle;
  the three-binary inventory, java.base-only dependencies, copied-input hashes,
  fresh-home execution and rejection/publication barriers pass. Evidence:
  `build/acceptance-conditional-expressions/20261112-133915-531626a7/`.
- `git -c core.whitespace=cr-at-eol diff --check` passed. Source inspection found
  no sibling-checkout reference in production Java/build inputs. This and the
  copied-distribution run are not OS-enforced filesystem or network denial.

The older M1–M11 standalone production runners were not rerun in this review;
existing behavior was exercised by the clean full test suite. Their implementation
validation in §12.3 remains separate historical evidence. The long-chain probe
exposes a gap in the otherwise passing existing suite. One actionable finding
remains; no compiler/test implementation was changed, staged or committed.
PLAN and the spec status now record the required performance fix before closure.

## 12.5 P2 logical-chain traversal fix (2026-11-12)

**Fix implemented; awaiting follow-up review. M12 remains open.** The user requested
fixing §12.4 without expanding M12 or committing. Startup inspection found unchanged
HEAD `379c76e342c86701edd877235d889c85f3854c9a` and the existing uncommitted M12
implementation/review changes. Read AGENTS, PLAN, §12.4, specification status,
relevant IR/normalizer/tests and the review probes. Preserved unrelated worktree
changes, existing tests, fixtures, oracle and historical review/prototype evidence.

### Localized fix and regression proof

`ExpressionRegions.region` computes its ordered operand-region list once, after
the select/region cases, and reuses it in both logical handling and ordinary
composition. The existing lazy RHS selection and left-to-right composition are
unchanged. No cache, production test hook, carrier, location, API, dependency or
admission change is introduced. The before-source snapshot and localized diff
are `build/m12-p2-fix-20261112-160342-973d26cd/before-ExpressionRegions.java` and `production-fix.diff`.

Two tests were added to `ConditionalExpressionCompilerTest`, retaining its prior
8 tests. `longLogicalChainsLowerEachOperandOnce` tests AND/OR chains at 8 and 256
operands with a conditional prefix, checking Boolean kinds and every retained
operand/operator location. Only the prefix should allocate a temporary: the old
pass consumes 128 identities for eight operands and leaves `$e127`; the fixed pass
leaves `$e0`. The short assertion runs before long chains, so duplicate traversal
fails deterministically without relying on a timing threshold.

`longLogicalChainsKeepConditionalEffectsOrderedAndLazy` applies that guard before
executing long literal and conditional-region AND/OR chains through Fenix. Chains
include 64-literal stretches, conditional work in prefixes and RHS positions,
selected/skipped RHS paths and exact effect order; no BAD marker may execute.
A standalone equivalent probe fails against preserved old code for both operators
(exit 1, `$e127`) and passes against the fix (exit 0, `$e0`). Probe source, classes
and logs are retained in `build/m12-p2-fix-20261112-160342-973d26cd/` (`TraversalProbe.java`,
`before-traversal.log`, `after-traversal.log`).

### Before/after reproduction

Repeated the review’s literal-Boolean source-launch CLI reproduction with JDK 25
and `-Xmx256m`, copied compiler/launcher inputs and fresh source/output paths.
All compilations exit 0; every generated app executes with exact true/false output.
Only the JVM compiler JAR differs between the five-JAR before/after snapshots.
Observed single full-CLI wall-clock samples in seconds:

| AND operands | Fresh pre-fix | Fixed |
| --- | --- | --- |
| 16 | 3.283 | 3.046 |
| 24 | 6.290 | 3.085 |
| 28 | 42.354 | 3.145 |

The 28-operand OR control took 3.181 seconds after the fix; no fresh pre-fix OR
sample was taken. The review’s earlier 28-operand AND sample of 46.870 seconds
remains preserved in §12.4; the fresh pre-fix sample here was 42.354. These are
observations, not timing assertions or isolated lowerer timings. Some sampling
coincided with other validation; source inspection and the deterministic identity
check establish removal of duplicate traversal independently of wall times.

The exact argv, exits, elapsed times, stdout/stderr and compiler hashes are in
`before-measurements.json`, `after-measurements.json`, companion logs and hash
manifests under `build/m12-p2-fix-20261112-160342-973d26cd/`. The copied driver is `measure.py`.
The before phase used the preserved pre-fix compiler; the after phase used the
fixed staged compiler once focused tests passed.
Use fresh output paths to repeat the review’s §12.4 command; saved output paths
are intentionally nonreplacing.

### Fresh validation and follow-up handoff

Executed from the project root:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' :cli:prepareCompiler --offline --console=plain
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
python specs/experiments/012-conditional-expressions/production.py --jdk $env:JAVA_HOME
git -c core.whitespace=cr-at-eol diff --check
```

- Focused suite: **10 tests**, zero failures/errors/skips, Gradle exit 0 in 35s.
  Preserved XML/counts: `build/m12-p2-fix-20261112-160342-973d26cd/focused-test-results/`, `focused-counts.json`.
- Clean offline regeneration/check/staging: exit 0 in **13m 3s**, all 24 tasks
  executed; **255 tests** (119 JVM, 35 CLI, 101 typechecker), zero failures/errors/skips.
  Command/exit, log, XML and counts are under `build/m12-p2-fix-20261112-160342-973d26cd/` in
  `clean-check-result.json`, `clean-check.log`, `clean-test-results/` and
  `clean-test-counts.json`.
- Unchanged M12 production runner: **308 commands and 238 API rejection batches**,
  all expected exits. Exact canonical class/JAR oracle, three-binary inventory,
  java.base dependencies, six exact map checks and admission/publication controls
  pass. Fresh evidence: `build/acceptance-conditional-expressions/20261112-162018-c8403b46/`;
  invocation/output: `build/m12-p2-fix-20261112-160342-973d26cd/production-result.json`, `production.log`.
- Whitespace checks pass. `build/m12-p2-fix-20261112-160342-973d26cd/audit.py` verifies all requested gate exits,
  focused/full counts, measurement exits, old/fixed probe outcomes, all production
  command exits and hashes, four canonical class/JAR plus two permutation oracle
  executions, no staging residue, preserved baseline hashes, unchanged HEAD and
  an empty index. Its result is `build/m12-p2-fix-20261112-160342-973d26cd/audit.json`.

The earlier standalone M1–M11 production runners were not rerun for this localized
fix; §12.3 remains historical evidence distinct from the fresh full suite and M12
production gate above. No further compiler/test correction was needed after the
successful focused run. Canonical sources/oracle, baseline AdmissionProbe.java,
ConditionalPrototype.java and run.py retain their prior hashes. Earlier history,
including §12.4, is unchanged; this section is appended.

Follow-up review should confirm regions are computed once, RHS work stays guarded,
and the deterministic regression fails on old code and passes on this fix. See
[the review handoff](../../specs/012-conditional-expressions-review-handoff.md).
The implementor does not claim follow-up review, closure or commit. Nothing was
staged or committed. Scope, library APIs, runtime dependencies and provenance are
unchanged; no new complete original-library implementation closure is claimed.

## 12.6 Independent P2 follow-up review (2026-11-12)

The P2 finding in §12.4 is resolved. Reviewed the localized production diff and
both added tests: operand regions are now computed once and reused; logical RHS
regions remain inside the selected branch. No new actionable finding was found.
The change preserves operand order, lazy effects, carriers and source locations.
M12 remains open pending user authorization for closure/commit.

Fresh independent validation from the project root:

- Set `JAVA_HOME` to `C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang`, then
  ran `.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' :cli:prepareCompiler --offline --console=plain`.
  Exit 0 in 30s; all 10 focused tests executed, zero failures/errors/skips. This
  includes 256-operand structural checks and long runtime chains exercising
  ordered conditional effects and both taken/skipped RHS paths.
- Independently compiled the preserved old and current `ExpressionRegions` sources
  with `TraversalProbe.java` in separate ignored output directories. Both operators
  expose `$e127` and exit 1 with the old code; both expose `$e0` and exit 0 with
  the fix. The first audit attempt lacked the interop classpath and failed at
  javac; corrected it to use the staged compiler libraries, then both probes ran.
  No production source was changed for the probe.
- Fresh source-launch CLI compilations with `-Xmx256m`: AND at 28/128 operands took
  3.172/3.092 seconds; OR at 28/128 took 2.962/3.017 seconds. All exited 0 and their
  generated programs produced exactly the expected Boolean output. The prior
  review's 28-operand AND sample was 46.870 seconds. Timings are observations,
  not regression-test thresholds.

Probe sources, argv/results and audit are in `build/m12-p2-followup/`:
`measure.py`, `measurements.json`, `audit.py`, `audit.json`, `before/` and `fixed/`.
Re-running the measurement driver requires fresh output paths because publication
is intentionally nonreplacing. The audit verifies preserved clean-test XML counts
(255 tests, zero failures/errors/skips), all 308 acceptance command exits, copied
input hashes and identity of the tested compiler JARs with the current staged
compiler. The recorded production summary includes 238 API rejection batches.
These full-suite/production runs are the implementor's §12.5 evidence, independently
audited here, not newly rerun full gates. Fresh execution in this follow-up is the
focused suite and the probes above. The localized fix did not warrant repeating
all broad gates after those checks passed.

`git -c core.whitespace=cr-at-eol diff --check` passed. Updated current status in
PLAN/spec/review handoff and the history index; earlier evidence is preserved.
No compiler/test implementation was edited, staged or committed by this review.
No milestone scope, library API, runtime dependency or closure claim changed.


## 12.7 Milestone closure (2026-11-12)

After the independent follow-up review in §12.6, the user explicitly requested:
“Mark M12 as closed and commit the relevant changes”. M12 is therefore closed
within the accepted spec 012 boundary: bounded lazy scalar/text conditional
expressions, text defaulting, expression-local text narrowing and private ordered
expression regions. This authorization supersedes earlier pending closure/commit
statements in the milestone records and handoffs.

The milestone commit includes implementation, the logical-chain performance fix,
focused regressions, specification/investigation/handoff documents, synthetic
baseline and production acceptance fixtures, usage updates and review/closure
evidence. No compiler or test behavior changed after the successful follow-up
review. Closure edits are documentation only, so tests were not repeated: the
255-test clean gate and 308-command/238-API-batch production acceptance in §12.5,
and fresh 10-test suite and independent old/fixed/long-chain probes in §12.6,
remain the applicable validation. Whitespace and staged scope were checked before
committing. Generated outputs and local validation artifacts remain ignored.

The next milestone is not selected by this closure. Reference/optional-numeric
conditional results, broader conditions, generics, initialization, library ABI
and runtime imports remain separate decisions. No original library implementation
closure or library API change is claimed.
