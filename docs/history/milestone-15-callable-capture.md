# M15: callable values and immutable capture

## 15.1 Post-M14 investigation and proposal (2026-11-13)

**Planning only; awaiting user approval.** M1–M14 remain independently reviewed
and closed; HEAD is `7a42961`. No production implementation, library modification,
commit, milestone reopening or new dependency was authorized or performed.
Initial worktree/index were clean. No subagents were used.

Read AGENTS/PLAN first, spec 014, M14 history including independent review/closure
§§14.4–14.5, M14 investigation and the complete library reuse report. Followed
relevant M13/source/probe links; inspected actual lowering/IR/emitter/compiler,
semantic initialization/capture visitors and bootstrap boundaries. The sibling
checkout was reference material only at `060c4faecbcf0f334565832354683b4bb1d31e2c`;
its only working addition was untracked PROJECT_OVERVIEW.md, which was read.

The [comparison](../../specs/015-callable-capture-investigation.md) re-ranks
required callables/immutable capture, finite unions versus genuine Finished/iterator
support, broader generics and trusted library integration. The recommendation is
[spec 015](../../specs/015-callable-capture.md): closed required-arity callable
signatures, top-level/bound method references and immutable anonymous-function
capture, with explicit signature interfaces and named final-capture site classes.
Three runnable checkpoints are proposed. No scope/architecture approval is inferred
from roadmap order or from this investigation.

The original CycledIterator, ChainedIterator, not and compose bodies were traced
with their retained inputs/state, union/Finished/Empty/Iterable requirements,
generic variance/multiple-list requirements and native flatten dependency. The
comparison distinguishes real body/linkage requirements from semantic-only
annotation/type edges and obsolete infrastructure. No native library source was
adapted and no Ceylon library file/API changed. The String proposal remains parked.

### Executed commands and evidence

From the project root, with Temurin `25.0.4.1+1`:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/014-instance-state/inspect_sources.py --legacy ../ceylon-eclipse
python specs/experiments/015-callable-capture/run.py --jdk $env:JAVA_HOME
```

Staging passed: **14 up-to-date tasks**, no fresh compilation/regeneration/tests.
This does not repeat M14's 267-test independent clean run or acceptance gates.

Source evidence:
`build/investigation-014-sources/20261113-082536-c0696c10/source-evidence.json`.
26 pinned files passed checkout/newline checks. Historical graph reachability was
recomputed (graph itself not regenerated): CycledIterator/ChainedIterator/not each
150 reachable files in a 150-file SCC; compose 151 reachable, own SCC size 1.
These are semantic file edges, not minimal emitted/native class closure counts.
Additional inspected native flatten and backend source anchors are in the comparison.

Execution/probe evidence:
`build/investigation-015/20261113-082750-943eaf15/`, with `commands.json`,
`input-sha256.json`, per-command stdout/stderr and `summary.json`.

| Evidence category | Observed result |
| --- | --- |
| Parser | All 21 synthetic cases parse successfully |
| Independent frontend | 19 succeed, including the complete three-file canonical candidate, generic/mutable captures, curried-not shape, reference union and Finished protocol. Two intentional failures: missing callable argument at 1:49 and forward capture at 1:31 |
| Production original-syntax rejection | 14 cases / 28 mixed batches stop before production semantic checking, including candidate FunctionType/FunctionArgument. Independent semantic results do not change that fact |
| Production typed rejection | Seven cases / 14 mixed batches reach checking then reject: top-level/bound references, covariant class, generic member, scalar generic, default callable and unused opaque-generic print. P2 guard remains active |
| Whole-batch barriers | All **42** mixed API batches return failure/zero artifacts with fail-fast emitter/publication hooks uncalled, both argv orders. True file/declaration/package permutations not executed here |
| Candidate CLI | Exit 1, empty stdout, located stderr starting app/run.ceylon:4:1 FunctionType, no output directory or leftover staging. No proposed M15 Fenix execution |
| Handwritten prototype | Standard javac --release 25 succeeds with empty dependency/source/module paths and no processors. Execution matches all **31** oracle lines, exit 0, empty stderr; javap confirms final Step/long captures and `(J)J` calls; jdeps java.base only |
| Actual Fenix execution | Unchanged closed M14 candidate compiles; class-directory and executable-JAR runs match its **26** original lines, exit 0, empty stderr; jdeps java.base only |
| Input/isolation checks | Five copied compiler JARs match staged inputs byte-for-byte; CLI/probe/fixtures are copied and hashed; fresh user home and scrubbed Java environment; compiler subprocess argv has no sibling path. No OS-enforced access denial claimed |
| Original-library execution closures | **0 newly demonstrated**; M14 also demonstrated zero. No original files imported/adapted; no public API change |

The handwritten prototype validates a concrete private representation and the
proposed canonical trace, not frontend-to-IR capture analysis or backend safety.
It does not validate mutable cells, generic/variant callable adapters, native
Callable compatibility, map/collision handling or a full future regression matrix.
The new Ceylon fixture is synthetic, not a transformed original library body.

Static build/backend inspection found no sibling/runtime ecosystem dependency;
LanguageBootstrap reads bundled resources through its classloader. Copied
distribution execution is additional evidence, not proof of denied network or
filesystem access. Source-only JAR execution still needs future native-source
closure/ABI decisions before it can be called a language runtime.

### Documentation and approval boundary

Updated PLAN with a pending proposal and explicit next approval action; added
the comparison/spec/fixture/probe and this record. Corrected README's stale
M13-awaiting-review sentence to match already-closed M1–M14; no new execution
capability is advertised. Existing specs, library sources, compiler/tests/build
and historical M14 evidence remain unchanged.

The spec requires positive, semantic/admission negative, ordering/abrupt-completion,
whole-batch permutation, isolation/publication, source-map/layout and M1–M14
regression gates. M12 traversal/sequencing, M13 opaque-generic guards and M14
initialization/state semantics are explicit preservation requirements.
Approval requested for exact callable scope, the private named signature/closure
representation and three checkpoints. Implementation/closure/commits remain pending.

Final planning checks passed: 118 local Markdown link targets exist; all 37 saved
probe inputs rehash correctly; the expected file has exactly 31 lines/final newline;
new text has no trailing whitespace and the Python runner parses. Tracked compiler,
tests, build/configuration and index remain unchanged; `git diff --check` passes.
Saved check summary: the execution evidence directory's `planning-checks.json`.

## 15.2 User acceptance and implementor handoff (2026-11-13)

The user explicitly instructed: “Proposal accepted for implementation. Give me
instructions to pass to an implementor model.” This accepts spec 015's exact
scope, private named signature/closure representation and all three checkpoints.
**Implementation is authorized; M15 is not yet implemented or closed.** Earlier
pending-approval statements in §15.1 remain historical evidence.

Follow the [implementor handoff](../../specs/015-callable-capture-implementation-handoff.md).
Implement all accepted checkpoints and validation without requesting the same
approval again. Resolve routine implementation details autonomously. Material
expansion beyond the accepted boundary requires a concrete separate proposal.
Library imports/changes, new runtime inputs, wider callable/generic scope,
milestone closure and commits are not authorized by this acceptance.

This handoff turn updates documentation only: approval status in PLAN/spec/index,
historical probe banners, this appended record and the new handoff. Production
code/tests/build, canonical fixtures and oracle remain unchanged. The earlier
probe results are not represented as rerun; no M15 execution is claimed. Local
link and whitespace checks accompany the handoff; no commit is made.


## 15.3 Production implementation and validation (2026-11-13)

Implementation of all three accepted checkpoints is complete within spec 015.
M15 remains open; independent review, closure and a commit are subsequent steps.
No files were staged or committed. Existing uncommitted planning documents and
canonical fixtures were preserved; historical probes/prototypes retain their old
expectations. The String-predicate proposal remains parked.

### Implementation

The invocation-owned IR now has recursively closed logical signature descriptors,
private signature-interface identities, named site classes, capture bindings and
indirect calls. Logical source applications remain distinct despite identical
erased JVM carriers. Genuine frontend Callable identity and finite required-tuple
metadata are decoded at this dedicated boundary; M13 generic admission is unchanged.
Top-level/bound references delegate to existing typed static/virtual slots, including
default dispatch and substituted result recovery. No default-body copying or
new parameter bridges are introduced.

Capture analysis uses semantic declaration identity, an identity map and a separate
ordered list (the retained Declaration overrides equals). Nested frames retain
transitive immutable captures. Owner capture keeps the instance, with live M14
reads/writes at invocation. Generic owner/bound receiver applications containing T
are rejected, even when the resulting callable signature happens to be scalar.
Lambda result/loop/initializer contexts are saved/restored; each body passes through
ExpressionRegions once. Callee precedes arguments; M12 snapshots, laziness and
linear logical traversal remain. All signature/site binaries are collision-checked
before emission; staging/publication and external-type isolation remain centralized.

The representation is one private interface per exact logical signature and one
private static final class per syntactic producer, with private final captures and
primitive/reference carriers. There is no boxing, Object-array dispatch, mutable
cell, native Callable ABI, new library/runtime dependency or sibling build/runtime
input. JVM parameter-slot limits receive located admission errors. Source maps
retain real 1-based anchors; multiple operands may share a generated Java line,
without a precise runtime stack/column mapping promise.

### Executed clean and M15 production gates

The authoritative workspace is E:/ProjectsOther/ceylon/ceylon-fenix. Its native
filesystem writes stalled during clean resource copying: a worker stack was in
FileOutputStream.open0, and an independent tiny E: write exceeded 30 seconds while
a C: temporary write completed. These interrupted attempts are not passing clean
builds. Validation therefore uses the exact copied source tree at
C:/Users/tako/.codex/tmp/m15-20261113/ceylon-fenix.

source-copy-sha256.json records 629 original working-tree inputs, plus the new
source-launch allowance helper (630 current inputs). Six explicitly recorded
validation-harness paths were synchronized byte-for-byte with E:. The separate
build/m15-source-audit.json confirms frozen backend/test/fixture hashes and the
31-line oracle with final newline. No sibling checkout exists adjacent to this
isolated project, and no sibling path is a compiler argument. This is a source/
argv/hash audit, not OS-enforced filesystem or network denial.

Concurrent and then sequential default-deadline attempts exposed existing 30/45-
second Java source-launch I/O timeouts. Defaults remain unchanged. An optional
Gradle test setting, -PfenixSourceLauncherTimeoutSeconds=180, changes only the three
CLI test launch waits. The Python source_launch_allowance.py wrapper and the
optional verify-java-interop.ps1 source-launch allowance apply the same bounded
180-second minimum to source launches. Application/API/javac/JAR/jdeps deadlines
and M12 deterministic/runtime performance assertions remain unchanged. No
compiler/application runtime flag or behavioral assertion was removed. Failed/
interrupted development attempts remain separate from the accepted runs below.

From the copied ceylon-fenix root with Temurin 25.0.4.1+1, the pinned wrapper was
launched directly through its unchanged wrapper JAR (equivalent to gradlew.bat):

~~~powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -Xmx64m -Xms64m -Dorg.gradle.appname=gradlew -jar gradle/wrapper/gradle-wrapper.jar clean check :cli:prepareCompiler --offline --console=plain -PfenixSourceLauncherTimeoutSeconds=180
python specs/experiments/015-callable-capture/source_launch_allowance.py specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
~~~

Clean build: exit 0, 42m12s, all 24 tasks freshly executed. All 280 tests passed
(144 JVM, 35 CLI, 101 typechecker), with zero failures/errors/skips. Model has no
tests. Logs/counts: m15-clean-180.log and build/m15-clean-test-counts.json.
The 13 new callable tests cover execution, logical erasure distinctions, capture/
owner/initializer scopes, generic guards, arity limits, maps, all new binary
collisions, external references/dependency mutation, publication races and retained
internal-failure evidence. Existing M12/M13/M14 tests all remain active.

M15 production: exit 0, 339 commands, 79 negative families and 474 fail-fast API
batches. Evidence: build/acceptance-callable-capture/20261113-125117-ace51934/; log:
build/m15-production-final-180.log. The three unchanged canonical sources execute
through the copied Fenix compiler; both argv orders produce exact class-directory
and executable-JAR matches for all 31 oracle lines, final newline, exit 0 and
empty stderr. This is actual Fenix execution, not a frontend-only check or the
handwritten RepresentationProbe.

The ten actual binaries are Program, two source types, two signature interfaces
and five producer-site classes. javap verifies primitive descriptors/final fields;
class-directory and JAR jdeps each report java.base only. Additional programs
exercise carriers/arity, nested applied references/callable returns, owner and
transitive/loop lifetime, imports/packages, callable methods, default/actual/result-
bridge references, ordering/laziness and failure prefixes. An explicit separately
inventoried Java throw helper and reflection harness verify failed-RHS state
retention, already-created closure usability and reference identity.

All unsupported families fail mixed batches with empty artifacts and fail-fast
emitter/publication hooks. The probe writes real filename/declaration/package
permutations and the CLI rejects those physical layouts too, with located stderr,
exit 1, empty success stdout and no destination/staging. Syntax-admitted semantic
errors preserve the original frontend diagnostic records. Every canonical binary
collides in both class-directory and JAR dependency attacks. Existing-output
nonreplacement, copied hashes and fresh-home/no-repository checks pass.

### Diagnostic and map samples

The final commands.json records located admission errors, for example
negatives/mutable-callable/bad.ceylon:1:54: `Mutable lexical capture is unsupported`,
and negatives/variance/bad.ceylon:1:90: `Unsupported value carrier for scalar consumption`.
The admitted semantic-arity case preserves the frontend message at
bad.ceylon:1:39: `missing argument to required parameter of type 'Integer' in indirect invocation`.
Each CLI command exits 1 with no destination. These are production Fenix records;
the admission API independently compares syntax-admitted semantic diagnostics.

canonical-0/source-map.tsv maps generated line 6 to candidate/app/run.ceylon:6:12
(lambda site); generated line 14 also records the body anchor at 6:27. The same
file includes indirect invocation anchors, including the canonical run.ceylon:42
path asserted by the runner. CallableCompilerTest additionally checks receiver/
argument and owner/initializer paths. Multiple source anchors can share a generated
line; precise runtime stack remapping remains outside the contract.

The post-run audit confirms all 339 expected exit conditions, including seven
intentional nonzero throw executions, and exactly four exit-0/empty-stderr canonical
oracle matches (classes/JAR across both argv orders).

### Prior milestone regression gates

The required M1–M14 production/infrastructure gates are being run sequentially
against this same distribution. Their completed results are appended below; no
unfinished or interrupted gate is counted as passing.

### Preservation and review boundary

All new programs are synthetic. Library files imported/changed, native adaptations
and newly demonstrated complete unchanged original-library execution closures:
zero each. Synthetic negate is not original not; no new complete library closure
is promised. The final goal remains full Ceylon/library source compatibility.
Use the independent review handoff at specs/015-callable-capture-review-handoff.md.
The implementor does not claim independent review or milestone closure.

### Validation harness correction (2026-11-13)

Before either infrastructure gate ran, diff inspection found that the optional
verify-java-interop.ps1 timeout edit had duplicated a suffix of the script through
replacement-string interpretation. It was reconstructed from HEAD with only the
new bounded parameter and main-selector detection, then passed PowerShell parsing.
The final source-copy manifest records the corrected script hash. No passing
compiler test or M15 production input changed; the infrastructure result below
uses the corrected script. No malformed-script attempt is counted as acceptance.

### Final sequential regression outcome (2026-11-13)

All required gates completed with process exit 0 against the same frozen compiler
distribution. Fresh regeneration/tests are the 280-test clean run above; the
infrastructure script reused those results with -SkipBuild. No skipped or cached
test execution is counted as fresh.

| Gate | Observed result | Evidence under copied root |
| --- | --- | --- |
| m06 | PASS, exit 0; 26 commands | build/experiments/006-nullable-text/20261113-130355-2b780b84/ |
| m07 | PASS, exit 0; 35 commands | build/acceptance-loops/20261113-130441-12b7e7be/ |
| m08 | PASS, exit 0; 42 commands | build/acceptance-reference-objects/20261113-130525-8fe166ab/ |
| m09 | PASS, exit 0; 335 commands | build/acceptance-interface-implementations/20261113-130628-0d7e6f57/ |
| m10 | PASS, exit 0; 164 commands | build/acceptance-interface-properties/20261113-131611-9840649b/ |
| m11 | PASS, exit 0; 345 commands; 280 API rejection batches | build/acceptance-interface-chains/20261113-132326-2bd8ff7d/ |
| m12 | PASS, exit 0; 310 commands; 238 API rejection batches; 6 map checks | build/acceptance-conditional-expressions/20261113-133549-01572084/ |
| m13 | PASS, exit 0; 86 commands; 40 API rejection batches | build/acceptance-generic-references/20261113-134652-61d70375/ |
| m14 | PASS, exit 0; 119 commands; 300 API batches | build/acceptance-instance-state/20261113-134958-fe0b3c75/ |
| m14-untaken | PASS, exit 0; 4 commands; 6 API batches | build/acceptance-instance-state-untaken/20261113-135515-e320eeca/ |
| jvm | PASS, exit 0; 280 XML tests verified; JVM/infrastructure acceptance passed | build/acceptance-jvm/20261113-125534-f8d84fc9/ |
| java-interop | PASS, exit 0; 190 processes; copied five-JAR distribution | build/acceptance-java-interop/20261113-125544-69f0fe32/ |

Full commands/exits/timings: build/m15-final-regressions.json and
build/m15-final-infrastructure.json; per-gate logs: build/m15-final-<gate>.log.
M14 untaken is a rejection-only probe, not application execution.

Reproduce from the validated standalone source root (after the clean gate):

~~~powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$gates = @(
  '006-nullable-text/run.py', '007-bounded-loops/run.py',
  '008-reference-objects/run.py', '009-interface-implementations/production.py',
  '010-interface-properties/production.py', '011-interface-chains/production.py',
  '012-conditional-expressions/production.py', '013-generic-references/production.py',
  '014-instance-state/production.py', '014-instance-state/untaken.py'
)
foreach ($gate in $gates) {
  python specs/experiments/015-callable-capture/source_launch_allowance.py "specs/experiments/$gate" --jdk $env:JAVA_HOME
  if ($LASTEXITCODE -ne 0) { throw "Failed: $gate" }
}
./scripts/verify-jvm.ps1 -SkipBuild -JdkHome $env:JAVA_HOME
./scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME -SourceLaunchTimeoutSeconds 180
~~~

The final source audit compared 549 non-documentation inputs to the authoritative
E: working tree and source-copy manifest: zero differences. All six explicit
harness overlays match their recorded final hashes. The manifest inventories 630
inputs; backend, production runner, canonical sources/oracle and historical probes
remain unchanged since their executed gates. Local documentation targets were
checked, and git diff --check passed; HEAD remains 7a42961 with an empty index.
Source/build/argv checks found no sibling dependency; these checks do not establish
OS-enforced filesystem/network denial. Library/native changes and newly complete
unchanged library implementation closures remain zero.

M15 is implemented and validated, awaiting independent review. It remains open
and uncommitted; no closure or commit authorization is inferred.

## 15.4 Independent implementation review (2026-11-13)

Reviewed the M15 working tree against closed M1–M14 baseline `7a42961`, using
spec 015 and both handoffs. No actionable implementation defects were found.
Reviewed genuine Callable recognition and exact logical signature interning,
immutable/transitive capture by declaration identity, owner and loop context,
bound virtual dispatch/result recovery, expression ordering, helper inventory,
isolation/publication, and the test harness and former-negative replacements.
No production code was changed by this review.

Executed from E:/ProjectsOther/ceylon/ceylon-fenix with the provisioned JDK 25:

```powershell
./gradlew.bat check :cli:prepareCompiler --offline --console=plain -PfenixSourceLauncherTimeoutSeconds=180
python specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
git -c core.whitespace=cr-at-eol diff --check
```

Gradle exited 0 (13m 39s): 6 tasks executed, 14 up-to-date. All three test tasks
executed freshly: 35 CLI, 144 JVM and 101 typechecker tests, 280 total, with zero
failures, errors or skips. Generation/production compilation and staging were
up-to-date, not freshly regenerated. This review did not rerun `clean` or the
standalone M1–M14 production/infrastructure runners; their implementation-time
results remain separately recorded in §15.3. The optional source-launch wait
allowance was 180 seconds; application/algorithmic bounds were unchanged.

The unmodified M15 production runner exited 0 with 339 commands, 79 negative
families and 474 fail-fast API rejection batches. Its unchanged 31-line canonical
oracle matched both class-directory and JAR execution in both argv orders.
Ordering, abrupt completion, owner state, generic result bridges, binary
collisions, existing-output preservation and physical traversal permutations
passed. Evidence, copied distribution hashes, command outputs and summary:
`build/acceptance-callable-capture/20261113-140718-b6010c24/`.

An additional source-launch API harness at
`C:/Users/tako/.codex/tmp/m15-review-20261113/ReviewProbe.java` compiled and ran
seven synthetic programs successfully: narrowed-text capture (including a
redundant nested exists check and a renamed exists binding), capture of a local
callable, an unqualified bound method reference, an interface-owned constant
closure, and an interface-owned closure reading an actual virtual getter.
Observed outputs were respectively `yes`, `yes`, `3`, `3`, `1`, `7`, `yes`, each
with exit 0. An eighth program with a deferred immutable local was rejected with
a located UNSUPPORTED diagnostic, as required. Reproduce with:

```powershell
$review = 'C:/Users/tako/.codex/tmp/m15-review-20261113'
# Use a fresh output parent because successful artifacts are never replaced.
java -cp 'cli/build/parser/lib/*' "$review/ReviewProbe.java" "$review/rerun-1"
```

The CRLF-aware diff check passed. Source inspection found no new sibling checkout,
repository lookup or runtime dependency in the backend changes. These audits are
not OS-enforced network/filesystem denial. All new execution evidence is synthetic;
no library files/native implementations were changed and newly demonstrated
complete unchanged original-library closures remain zero.

Independent review is complete within the accepted bounded scope. M15 remains
open pending user-authorized closure; no commit was created.


## 15.5 Milestone closure (2026-11-13)

Following independent review §15.4, the user explicitly instructed: “Mark M15 as
closed, commit the relevant changes and give the instructions for planning the
next phase to copy into a fresh chat”. M15 is closed within the accepted bounded
scope of spec 015, across all three checkpoints. The authorized commit includes
implementation, focused tests, production/planning probes, the explicit test-only
source-launch timeout allowance, usage/specification updates and historical evidence.

Closure relies on the separately recorded implementation and independent-review
validation: the reviewer freshly executed 280 tests and the 339-command production
runner, including 79 negative families and 474 API rejection batches, with no
actionable findings. Closure updates documentation and removes one trailing blank line from the
production runner; no compiler/test behavior changed or test suites were rerun
for these closure edits. The staged CRLF-aware diff check passed.

Required closed callable signatures, top-level/bound references, immutable and
nested/owner capture, indirect invocation and existing dispatch/sequencing are
closed milestone capabilities. Mutable cells, callable variance/generic expansion,
callable storage, multiple lists/defaults/variadics, union/Finished protocols and
library/native integration remain unapproved follow-on scope. The generated
calling convention remains application-private, not a permanent library ABI.
No library source/API/native adaptation or runtime input was added, and newly
demonstrated complete unchanged original-library execution closures remain zero.

The next action is planning M16 from the actual closed baseline and unchanged
original-library bodies, with concrete alternatives and executable evidence.
No next-phase implementation, library adaptation or runtime policy is authorized
by this closure. The String-predicate proposal remains parked. Historical
handoffs/prototypes and their earlier pending statements remain preserved.
