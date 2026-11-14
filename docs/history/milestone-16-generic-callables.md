# M16: generic callable / required currying planning evidence

## 16.1 Investigation and proposed scope (2026-11-14)

The user requested investigation/planning after closed M1–M15, not implementation,
closure or a commit. Read AGENTS.md and PLAN.md first, then spec 015, M15 history
(especially §§15.3–15.5), the post-M14 investigation and the library-reuse report;
followed relevant source/specification/validation links. The String-predicate
proposal remains parked. No library/API/native source changes or runtime policy
are authorized or made.

Language baseline is `975ae32` (M15). Actual HEAD is
`83d07d3` after the two reviewed feedback-tooling commits `a3c3101` and `83d07d3`.
The initial worktree/index were clean. Inspected their diff: compiler changes
instrument phases; test harness changes select/shard M11 acceptance. Existing
M15 closure/independent-review evidence remains historical and unchanged.

The [investigation](../../specs/016-generic-callables-investigation.md) compares
generic callables/currying, callable/class variance, finite unions, genuine
Finished/iteration, first unchanged source/mixed native slices, and callable
storage. Its recommendation is the bounded compiler prerequisite in
[proposed spec 016](../../specs/016-generic-callables.md): reference-only generic
callbacks, immutable T capture and required curried top-level functions, using
private erased bodies with typed adapters and inferred closure stages. Scope and
all three checkpoints await user approval.

### Upstream and dependency evidence

Verified sibling upstream HEAD `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The [inspector](../../specs/experiments/016-generic-callables/inspect_sources.py)
compared 35 pinned full blobs, all byte-identical to checkout files; 26 corresponding
existing bootstrap resources are also byte-identical. The manifest records hashes,
sizes and comparison results separately. The only sibling status entry was its
existing untracked PROJECT_OVERVIEW.md. No compiler command consumes the sibling.

The first inspector attempt named nonexistent `typechecker/en/modules/functions.xml`
and exited with git status 128 before producing a report. Corrected the reference
to the actual `declarations.xml` containing multipleparameterlists; reran the
read-only inspector successfully. The failed attempt is not passing evidence.
No compiler source or fixture expectation changed in this correction.

Read actual not/and/or, compose/flatten, CycledIterator/ChainedIterator,
Finished/Iterator/Empty/Iterable, loop, functions, Comparison, parseBoolean,
plus/smallest/largest and relevant generic/collection/native sources. The
investigation records body, type/annotation, native and obsolete infrastructure
edges separately. No historical 150-file SCC is presented as a minimal emitted
closure, and no new native javac closure trial is claimed.

### Reproducible focused commands

Executed from `E:/ProjectsOther/ceylon/ceylon-fenix`, Windows, Temurin
25.0.4.1+1, on 2026-11-14 (Europe/Madrid):

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/016-generic-callables/inspect_sources.py --legacy ../ceylon-eclipse --output build/investigation-016-sources/source-evidence.json
python specs/experiments/016-generic-callables/run.py --jdk $env:JAVA_HOME
```

Staging exited 0 in 742 ms: 14 tasks up-to-date, no fresh regeneration/compilation
or tests. The planning runner completed 14 recorded child commands, totaling
60.88 seconds of measured child wall time. All met their expected exit codes;
candidate CLI's required exit is 1. Raw evidence:
`build/investigation-016/20261114-010913-a9bbeee8/`; source evidence:
`build/investigation-016-sources/source-evidence.json`. The pinned manifest is
retained at [source-manifest.json](../../specs/experiments/016-generic-callables/source-manifest.json).

| Fresh probe | Observed result / limitation |
| --- | --- |
| Parser and independent checker, 15 synthetic cases | All parse; 14 semantic successes. Wrong generic callback argument produces SEMANTIC code 2100 at run.ceylon:1:96. Candidate succeeds independently, not as a compiled application |
| Original syntax gates | 12 pass, three fail (reference union, Finished protocol, singleton). Candidate syntax passes; typed lowering is its blocker |
| Mixed API batches | 30 failures with empty artifacts and fail-fast emitter/publication never reached; 24 checker entries, six syntax rejections. Two argv orders only; no physical traversal-permutation claim |
| Candidate CLI | Exit 1, empty stdout, located UNSUPPORTED errors, no destination/staging. First at app/run.ceylon:12:22, closed-type requirement; combinators also reject multiple lists/open types |
| Real library not call | Independent frontend accepts genuine declaration identity; backend rejects at run.ceylon:1:37 (`Only local scalar reads are supported`). This does not execute its bootstrap implementation |
| Closed M15 Fenix control | Actual generated application runs as class directory and executable JAR, exact unchanged 31-line oracle, exit 0/empty stderr, jdeps java.base |
| Handwritten Java representation | Proposed 21-line oracle matches, reference identity checks pass, javap confirms final Object/target fields and Boolean/Object/Label descriptors; jdeps java.base. Not generated Fenix or original-library execution |

The runner copies/hashes five compiler JARs, CLI, fixtures/probe sources and
records commands/stdout/stderr under the evidence directory. It scrubs ambient
Java options/classpath and uses a fresh home. Compiler subprocess arguments and
standalone application classpaths contain no sibling checkout/artifacts. Source
inspection confirms LanguageBootstrap reads bundled classloader resources, and
the standalone build has no sibling build dependency. These checks are not
OS-enforced filesystem/network denial. No timeout, retry or alternate drive was
needed for this completed run.

### Preservation, review limits and next action

New/modified original library Ceylon files: **zero**. Native adaptations/imports:
**zero**. Existing bootstrap bytes verified unchanged: **26 sampled files**,
not a claim to have rehashed the entire library. Original library files newly
executed by Fenix: **zero**. Complete unchanged original-library execution
closures: **zero**. The three whole predicate files are a measured prospective
source slice, not an emitted/native class closure or full generic-domain result.

No full JUnit/acceptance suite or clean build was run for planning-only changes.
No independent M16 review/implementation/closure is claimed. Existing historical
M15 evidence is preserved. The proposed compiler changes would require the
checkpoint/final/independent-review tiers and current mapped M11 acceptance;
documentation/prototypes do not retire any previous gate.

Next action: user scope approval of spec 016 (including its private representation
and three runnable checkpoints), or selection of an alternative from the
investigation. Do not implement M16, enable trusted library emission, close the
milestone or commit these planning changes without further instruction.

Final planning checks: 134 local Markdown targets exist; 31 saved probe inputs
rehash correctly; copied compiler JARs and candidate/prototype/runner inputs still
match their executed snapshots; the oracle has 21 lines and its final newline.
New Python files parse, new text has no trailing whitespace, and the CRLF-aware
git diff check passes. Existing production/build/test/library files and the index
are unchanged; only PLAN and the history index are modified tracked files, with
new planning documents/experiments untracked. Check summary is retained in the
run directory's `planning-checks.json`. No commit was made.

## 16.2 User acceptance and implementor handoff (2026-11-14)

The user explicitly instructed: “Proposal accepted for implementation. Give me
instructions to pass to an implementor model.” This accepts spec 016's exact
scope, application-private erased adapter/stage representation and all three
runnable checkpoints. The [implementor handoff](../../specs/016-generic-callables-implementation-handoff.md)
directs completion of the entire accepted milestone without requesting that
scope approval again. Routine implementation choices remain autonomous.

The acceptance does not authorize library source/API/native changes, trusted
bootstrap-body emission, a runtime input/policy, widening the excluded language
surface, milestone closure or commits. String predicates remain parked. The
compiler prerequisite promises zero complete unchanged original-library closures.

Updated current status in PLAN/spec/history index and marked planning material
as historical. Added the implementation handoff; no compiler, build, test, library
source, canonical fixture, oracle or probe implementation changed. Earlier §16.1
evidence and its pending statements remain preserved. No implementation or test
suite was run for this documentation-only handoff, and no commit was made.

## 16.3 Production implementation and validation (2026-11-14)

All three accepted checkpoints are implemented and validated. The final completed
results below supersede intermediate in-progress statements, while retaining
failed attempts and incremental feedback separately.
Independent review, milestone closure and commits remain subsequent work.
The original planning documents, canonical sources/oracle and historical probes
are preserved. No library source/native adaptation, trusted bootstrap-body
emission or runtime policy is added; String predicates remain parked.

### Implementation and incremental feedback

`ScalarIr.Variable` records invocation-owned function-declaration/parameter-position
identity separately from its emitted Object carrier. Generic class storage retains
M13 erasure. Semantic applied references prove substitutions before exact callable
consumption and private typed adaptation. Nested callable inputs reverse the
conversion direction; nested results adapt only when invoked. Each adapter has
one private final target and an effect-free constructor. Generic declarations keep
one implementation body, independently of observed actuals.

`functionStage` constructs n−1 inferred closures from checked parameter-list models.
Only the final stage lowers the original body. Existing declaration-identity capture
analysis retains required earlier immutable parameters transitively; unused arguments
still evaluate. Bodies pass through ExpressionRegions once, preserving M12 ordering
and laziness. The existing closure/signature inventory automatically covers every
stage/adapter binary before emission; dependency/publication barriers are unchanged.
Maps also anchor explicit casts to real source locations. Method, signature, stage
and capture slot checks reject oversized shapes before emission.

Initial focused execution passed closed currying, single-list generic transport/
capture and the exact canonical Fenix class/JAR oracle. The first broad incremental
JVM run finished with 150 tests, eight failures: one obsolete admitted-form negative
and seven nullable-text cases exposed an overly narrow new adaptation fallback.
The fallback now delegates ordinary scalar/text compatibility to existing consumption;
the old negative is replaced by mutable generic capture. That failed run is not an
accepted gate; reports are retained under `build/m16-incremental/`.

The subsequent focused command passed all 59 tests (10 new M16, 13 M15 callable,
six M13, ten M12, thirteen loop and seven nullable-text), zero failures/errors/skips,
in 3m29s. Log and XML: `build/m16-focused.log`, `build/m16-focused-results/`.
The command selected those six classes with `:jvm:test --tests ...` and staged with
`:cli:prepareCompiler --offline --console=plain`; no clean was used while editing.
Afterward only diagnostic wording/source comments changed in production code.

Separate production execution smoke passed 87 commands, including the unchanged
21-line canonical oracle as class directory/JAR in both argv orders, recursive
adapters, generic lifetimes, ordering, abrupt-completion prefixes, final-field
reference identity and stage reuse after failure. Evidence:
`build/acceptance-generic-callables/20261114-024402-2d2436a0/`,
`build/m16-smoke.log`. Its result is explicitly SMOKE_ONLY, not complete acceptance.
A separately executed four-list generic control/context fixture prints `last`,
`again` and exits 0; it is included in final production acceptance.

The negative preflight confirmed all new rejection forms; two later-list default/
variadic fixtures correctly produce frontend semantic errors. Their family names
were corrected to retain that origin, and first-list admission negatives were
added. The preflight's classification-mismatch exit 1 is not a passing acceptance
run (`build/m16-preflight.log`). No backend correction was needed from it.

### Frozen final candidate

Validation runs directly from E:/ProjectsOther/ceylon/ceylon-fenix, with Temurin
25.0.4.1+1 at C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang. No copied
source tree, timeout extension or overlay is used. `build/m16-final/source-inputs.json`
freezes 574 non-documentation inputs before the fresh clean gate. Preservation
evidence rehashes all 31 saved planning inputs, matches the six corresponding
current canonical/prototype/runner inputs and rechecks 26 unchanged bootstrap
resources against the pinned manifest. The initial audit incorrectly looked for
generated planning cases in the source directory; it was corrected to distinguish
saved generated inputs from current source inputs. The frozen source manifest
was already written before that audit error and remains unchanged.

Final gate commands/results, counts and review handoff will be appended after
completion. No unfinished or interrupted process is counted as passing.

The fresh clean gate completed successfully in 12m22s, exit 0, with all 25
actionable tasks executed (no cached test task). All **293 tests** passed: 157 JVM,
35 CLI and 101 typechecker; model has no tests. Failures/errors/skips: zero.
Reproduction, from the project root:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
```

Log, copied fresh XML and per-module counts/timestamps are retained at
`build/m16-final/clean.log`, `build/m16-final/clean-test-results/` and
`build/m16-final/clean-counts.json`. Complete acceptance and predecessor gates
are running sequentially; their unfinished state is not a passing result.

### Production-fixture correction and refreshed freeze

The first complete M16 attempt reached the API matrix after passing execution
controls and all 114 CLI rejection families. Its first API fragment correctly
detected that the replacement mutable-T fixture had been written as
`return ()=>{...};`, which the frontend treats as an enumeration expression,
instead of the intended block lambda `return (){...};`. Its semantic failures
must not count as mutable-capture admission evidence. The still-pending fragments
were stopped after this known failure; the interrupted whole run is not passing
acceptance. Saved evidence:
`build/acceptance-generic-callables/20261114-030133-d543e6a4/`,
`build/m16-final/initial-m16.log`, `build/m16-final/initial-gates.json`.

Corrected that single fixture string in both M15 and M16 production runners;
no assertion was removed and no compiler, generator, build, JUnit test or canonical
input changed. A focused API preflight passed: frontend success, located
UNSUPPORTED at 1:63 (`Mutable lexical capture is unsupported`), empty artifacts
and fail-fast emission/publication hooks never reached. The initial and corrected
freeze manifests plus the exact two-file hash delta are retained in
`build/m16-final/source-inputs-initial.json`, `source-inputs.json` and
`fixture-correction.json`. The five clean distribution hashes are separately saved.

To ensure final full-suite evidence follows the corrected fixture freeze, the
ordinary full JUnit command is rerunning without clean, leaving generation and
compiler compilation incremental. The successful clean regeneration above remains
applicable to unchanged production/build inputs. Commands:

```powershell
./gradlew.bat :model:test --rerun :typechecker:test --rerun :jvm:test --rerun :cli:test --rerun --offline --console=plain
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME
```

The refreshed full run and all complete acceptance/regression gates must finish
before delivery. `refreshed-junit.log`, `final-test-results/`, `final-counts.json`
and the sequential `gates.json` under `build/m16-final/` distinguish final results
from the preserved first clean gate and failed acceptance attempt.

### Final completed validation and review candidate

All final gates completed with exit 0 against the corrected frozen candidate.
The refreshed ordinary JUnit run took 11m51s: three test tasks freshly executed,
18 dependency tasks up-to-date, **293 tests** with zero failures/errors/skips
(157 JVM, 35 CLI, 101 typechecker; model has no tests). These repeat the same
test inventory after the fixture correction; they are not 293 additional distinct
tests. Clean regeneration remains the separately completed 12m22s gate above.

Full M16 production acceptance passed in 33m25s: **613 commands, 114 negative
families and 684 fail-fast API rejection batches**. Final evidence:
`build/acceptance-generic-callables/20261114-032413-7d5976ab/`.
Its commands.json records every argv, cwd, expected/observed exit, stdout/stderr
and elapsed time; input/source hash manifests, binary inventories and physical
inspection files accompany it. This is actual Fenix execution. No handwritten
Java implementation substitutes for the compiled application.

The unchanged canonical fixture matches all 21 oracle lines in class-directory
and executable-JAR launches in both argv orders: four exact matches, each exit 0,
empty stderr and final newline. Canonical stdout:

```text
select
ready
label
false
reject
false
label
label
true
label
7
echo
label
label
false
first
between
second
later
third
third
```

The oracle SHA-256 remains
`c05078b193f061d5ff9f82cc37bc2163b59de201e8e393df132e1483a59bdc0f`.
The 44 canonical binaries are Program, two source types, twelve exact signature
interfaces and 29 stage/capture/adapter classes. Every canonical binary is attacked
through both class-directory and JAR dependency inputs. javap confirms final
captured fields/targets and primitive/reference/Object descriptors, with no boxed
Long/Boolean, Object-array dispatcher, native Callable or TypeDescriptor. Both
application formats report java.base alone through jdeps. Reflection checks retained
source-object identity and reuse of an already-created stage after a later failed
invocation. The explicit throwing Java helper is inventoried separately.

Each unsupported family is checked alone and in mixed batches, with reversed
inputs and real filename/package/declaration permutations. Emission/publication
hooks fail fast if reached; rejection returns empty artifacts. CLI diagnostics are
located, success stdout is empty, and destination/staging publication is absent.
Sample final diagnostics (all at bad.ceylon): generic variance at 1:129,
`Unsupported value carrier for scalar consumption`; opaque-T print in a curried
body at 1:42, `Object and opaque generic stringification and identity operations
are unsupported`; mutable-T capture at 1:63, `Mutable lexical capture is unsupported`.
The second-list arity case preserves the original frontend diagnostic at 1:56,
`missing argument to required parameter of type 'Integer' in indirect invocation`.

The canonical source-map.tsv anchors generated line 24 to app/run.ceylon:12:22
(adapter call site) and generated line 222 to flow/combinators.ceylon:2:1
(inferred stage); body, indirect invocation and cast anchors also remain real
source locations. Multiple anchors may share a generated Java line; precise runtime
stack/column mapping is not promised. New JUnit coverage additionally checks
variable identities, recursive logical application distinctions, one implementation,
JVM method/stage/capture slot boundaries, dependency mutation, racing publication
and retained internal-failure source/maps.

All required predecessor/infrastructure gates ran sequentially after M16, using
the unchanged guide inventory. M11 uses its current aggregate/coverage ledger;
the obsolete full matrix was not redundantly run.

| Gate | Observed final outcome | Evidence under build/ |
| --- | --- | --- |
| M16 | 613 commands; 684 API batches; 33m25s | acceptance-generic-callables/20261114-032413-7d5976ab/ |
| M6 | 26 processes; 47s | experiments/006-nullable-text/20261114-035738-a433f982/ |
| M7 | 35 processes; 44s | acceptance-loops/20261114-035825-63b105b9/ |
| M8 | 42 processes; 64s | acceptance-reference-objects/20261114-035909-23bca97f/ |
| M9 | 335 processes; 9m17s | acceptance-interface-implementations/20261114-040013-55e169b1/ |
| M10 | 164 commands; 7m8s | acceptance-interface-properties/20261114-040930-12713700/ |
| M11 | 280 distinct fresh unskipped named matrix cases plus retained external contracts; 11m1s | feedback-m11/20261114-041638-b4a0b514/ |
| M12 | 310 commands; 238 API rejections; six map checks; 10m38s | acceptance-conditional-expressions/20261114-042739-036a5174/ |
| M13 | 86 commands; 40 API batches; 3m1s | acceptance-generic-references/20261114-043817-6d98e49a/ |
| M14 | 119 commands; 300 API batches; 4m42s | acceptance-instance-state/20261114-044118-75d949bf/ |
| M14 untaken | Four commands; six API batches; 16s; rejection-only | m16-final/m14-untaken.log |
| M15 | 339 commands; 79 families; 474 API batches; 8m27s | acceptance-callable-capture/20261114-044616-2c334c1d/ |
| JVM infrastructure | PASS; 293 XML tests verified; 8s | acceptance-jvm/20261114-035443-c2d666bf/ |
| Java interop infrastructure | 190 processes; copied five-JAR distribution; 4m | acceptance-java-interop/20261114-035452-e84aac06/ |

Full commands, exits and measured times are in `build/m16-final/gates.json`;
per-gate logs share that directory, and `complete.json` records all 14 passing
gates. Reproduce after the fresh JUnit/staging commands above with the
[development-feedback inventory](../usage/development-feedback.md), preceded by
the M16 production runner. Default deadlines and one-suite-at-a-time execution
were used throughout, with no timeout extension or source-tree copy.

Final audit confirms all 574 non-documentation inputs and all five clean compiler
JARs remain byte-identical to the corrected freeze. Canonical sources/oracle,
historical run.py/prototype and all 31 saved planning inputs retain their hashes;
the 26 sampled bundled upstream files still match the pinned manifest. Bootstrap
preservation is separate from execution evidence. Source/build/argv audits show
no sibling checkout, user Ceylon repository, legacy distribution or compiler-time
remote module input. These audits are not OS-enforced filesystem/network denial.

New library source/native imports or changes: **zero**. Newly demonstrated
complete unchanged original-library execution closures: **zero**. Synthetic
flip/both are not original not/and/or. No trusted library emission, runtime input/
policy, boxing or public ABI is added. String predicates remain parked.

Usage, PLAN and the [independent-review handoff](../../specs/016-generic-callables-review-handoff.md)
are updated to implemented and validated, ready for review. No independent review
is claimed, M16 remains open, HEAD remains `83d07d3`, the index is empty and no
commit was created. Closure and commits require further user instruction.

The final audit is saved at `build/m16-final/final-audit.json`: all 613 expected
exit conditions, four exact canonical launches, 574 frozen inputs, five compiler
JARs, all 14 gate exits, preserved source hashes and an empty index pass. It also
checks 194 local documentation targets. The CRLF-aware git diff check passes.
Only documentation changed after the final executed gates; production/JUnit/
fixture/build hashes remain unchanged, so no further test rerun is needed.

## 16.4 Independent review (2026-11-14)

Reviewed the working-tree candidate against spec 016 on HEAD `83d07d3`.
Recomputed the 574 source-input and five staged JAR digests against the final
manifests. All matched. With the JDK 25 recorded in §16.3, the focused command
`./gradlew.bat :jvm:test --tests '*GenericCallableCompilerTest' --rerun --offline --console=plain`
passed in 37 seconds with 10 fresh tests, including the canonical class and JAR
launches. The full JUnit and 14-gate counts above are earlier candidate evidence.

1. **P2 — a use-site projection bypasses exact callable agreement.** The
   following independent input compiled and printed `true`. Spec 016 requires a
   located rejection before emission because the actual callback accepts
   `Box<out Label>` and the substituted parameter requires `Box<Label>`.
   The logical signature records the argument declaration but drops its use-site
   variance. The reverse-direction control failed in the frontend as expected.

   ```ceylon
   class Label() {}
   class Box<T>(shared T x) {}
   Boolean wide(Box<out Label> x) => true;
   Boolean use<T>(Boolean(Box<T>) f, Box<T> x) => f(x);
   shared void run() { print(use<Label>(wide, Box(Label()))); }
   ```

   Reproduce with this source at `build/m16-review-probes/projection/run.ceylon`
   and a fresh output path:

   ```powershell
   $src = 'build/m16-review-probes/projection'
   $out = Join-Path 'build' ('m16-review-' + [guid]::NewGuid())
   java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $src --entry run --out $out "$src/run.ceylon"
   java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
   ```

2. **P2 — mixed negative batches select the wrong entry package.** In
   ProductionAdmission, reversing the sorted units places good.ceylon first,
   but the probe keeps selecting the first unit's package for the entry.
   Orders 1–5 put the real run in the second unit. The CLI repeats this for
   orders 4 and 5. Of 228 physical-permutation CLI records in the §16.3
   commands.json, 156 report an additional “Entry function not found”.
   In a fresh control with a valid function in alpha and an empty shared run in
   zeta, selecting alpha::run exited 1 and selecting zeta::run exited 0.
   Use the package of the actual entry declaration and verify the corresponding
   valid permutation reaches emission so failure hooks exercise the intended barrier.

Both findings remain open. The review changed documentation only.


## 16.5 P2 fixes and validation (2026-11-14)

Implemented both §16.4 findings; M16 remains open for independent re-review.
The five changed code/fixture inputs relative to the reviewed freeze are listed
in `build/m16-fixes/review-fix-delta.json`. No library source/native import or
adaptation, JVM carrier change or new dependency is involved.

`ScalarLowering.closed()` now retains each source application’s use-site
projection in an immutable, invocation-owned `ScalarIr.Logical` record. Signature
interning therefore distinguishes invariant, `in` and `out` applications at every
recursive parameter/result leaf. Existing exact consumption checks reject the
mismatch after substitution, including forwarding between distinct generic
function environments. Ordinary source-reference consumption still uses the
existing upcast path; erased bodies and checked adapter carriers are unchanged.

`projectedCallableSubstitutionStopsBeforeEmission` independently requires
frontend success for all five inputs: the exact review reproducer, a nested
projected application, a projected result, generic-to-generic forwarding, and a
nested callable parameter. Each returns a located UNSUPPORTED diagnostic on the
mismatched use, empty artifacts and no destination, with fail-fast emission and
publication hooks. `exactProjectedControlAndOrdinaryUpcastsExecute` executes the
requested invariant callback at T=Label, generic forwarding, an ordinary source
upcast and a matching projected signature. The production runner adds invariant/
projected positive execution and projection/nested-projection negative families
with untaken variants.

ProductionAdmission derives the entry package from the fixture unit declaring
`shared void run`, **after** assigning packages. Orders 0/1 use the default
package; orders 2–5 persist the derived entry beside the physically permuted
sources. CLI checks read that mapping instead of duplicating a package formula.
All six API variants and both CLI negative permutations remain. Every API
permutation must retain a located diagnostic message from the family’s isolated
baseline; physical CLI negatives must contain a located message recorded by the
corresponding API run. Both paths explicitly reject `Entry function not found`.
Six valid two-file API layouts compile and launch (entry in the second unit for
orders 1–5), and all four distinct physical CLI layouts compile and launch with
the same saved entry mapping. Declaration movement is shared with the negatives.

Incremental evidence, without clean:

```powershell
./gradlew.bat :jvm:test --tests '*GenericCallableCompilerTest' :cli:prepareCompiler --offline --console=plain
python build/m16-fixes/focused.py
./gradlew.bat :jvm:test --tests '*GenericCallableCompilerTest' --offline --console=plain
```

The final focused JUnit command passed all 12 tests in 51s (two executed tasks,
ten up-to-date); both canonical formats matched all 21 lines. The focused
permutation runner passed 12 API negative batches, six API valid layouts and
launches, four physical CLI valid layouts and launches, and four physical CLI
negatives. Logs/argv/stdout/stderr are under
`build/m16-fixes/focused-permutations-final/` and its sibling `.log`.
The final positive-signature addition was checked by the last JUnit run;
a subsequent harness-only change makes the log identify the actual entry unit
and index and is included in the final-candidate freeze.

The first incremental JUnit attempt exposed an inadequate new
nested fixture: its invariant outer Box caused a frontend rejection. It is not
backend evidence. Correcting the outer use-site projection made that case pass
frontend checking and reach the exact backend barrier. The failed attempt is
preserved in `build/m16-fix-focused.log`; the corrected run passed in
`build/m16-fix-focused2.log`. No test was disabled.

Final-candidate inputs are frozen in `build/m16-fixes/source-inputs.json`
(1,444 non-documentation files, including bootstrap resources). The original
574-input freeze has exactly the five code/fixture deltas listed above; the
expanded manifest also covers previously unlisted resources. The sequential
runner `build/m16-fixes/final-gates.py` rehashes inputs before and after every
gate. Final results will be appended after completion; unfinished gates are not
passing evidence.


### Fresh final-candidate results

From `E:/ProjectsOther/ceylon/ceylon-fenix`, using the same Temurin
25.0.4.1+1 JDK as §16.3, without a copied source tree or timeout override:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME
```

The fresh clean gate passed in **13m14s**, exit 0, all 25 actionable tasks
executed. **295 ordinary JUnit tests** passed: 159 JVM, 35 CLI, 101 typechecker;
model has no tests. Failures/errors/skips: zero. XML is copied to
`build/m16-fixes/clean-test-results/`; counts and staged five-JAR hashes are in
`clean-counts.json` and `distribution-sha256.json`. A progress thread snapshot
showed active semantic checking in NullableTextCompilerTest, not a native I/O
stall; the gate completed without interruption, retry or deadline change.

Complete M16 production acceptance passed in **35m13s**: **635 commands,
118 negative families and 708 fail-fast API rejection batches**. Evidence:
`build/acceptance-generic-callables/20261114-112723-9a380b00/`.
`commands.json` records exact argv/cwd/expected and observed exits/stdout/stderr/
elapsed time; input/source manifests, maps, physical inventories and summary are
saved beside it. `build/m16-fixes/production-audit.json` separately rechecks
all exit expectations and input/distribution hashes.

Both canonical argv orders matched the exact unchanged **21-line oracle** in
class-directory and executable-JAR launches: four exit-0 runs, empty stderr and
final newline. Oracle SHA-256 remains
`c05078b193f061d5ff9f82cc37bc2163b59de201e8e393df132e1483a59bdc0f`.
The projection and nested-projection families pass frontend checking and reject
at backend admission; sample diagnostics are `bad.ceylon:1:142` and `:1:147`,
respectively, `Unsupported value carrier for scalar consumption`.

The complete run verifies **236 physical CLI negative permutations** and
**472 physical API diagnostic records** (four physical layouts for each of 118
families), in addition to isolated/reversed API variants. Its four API fragments
pass 180, 180, 174 and 174 rejected batches. Located diagnostics retain their
family’s intended message and origin; hooks reach neither emission nor
publication. All completed command logs contain **zero `Entry function not found`
diagnostics**, checked explicitly across both stdout and stderr, not inferred
from failure exits or absent output.

All six two-file valid API controls compile and launch; unit index 0 holds the
entry only for order 0, and index 1 holds it for orders 1–5. Default-package
orders 0/1 select `run`; orders 2/4 select `zeta::run`; orders 3/5 select
`alpha::run`. All four physical CLI layouts compile and launch with the exact
persisted mapping and print `true`. The execution positive also prints `true`
for invariant substitution, forwarding and matching projected substitution.

The six unchanged current planning inputs and 26 sampled bootstrap files were
rehash-checked against the prior preservation record. Newly imported/modified
library Ceylon/native files: **zero**. Newly executed complete unchanged
original-library closures: **zero**. All new execution remains synthetic.
The build/production-source audit has no sibling-checkout or legacy repository
path input; copied compiler argv are checked by acceptance. These are input and
source audits, not OS-enforced filesystem/network denial.


All required final-candidate gates completed with exit 0, sequentially after
freeze. The unchanged development-feedback guide inventory supplies the exact
predecessor/infrastructure commands; `build/m16-fixes/gates.json` preserves every
argv/cwd/exit/time/log, and `final-gates.py` is the reproducing coordinator.
The M11 mapped aggregate ran once; its obsolete full matrix was not repeated.

| Gate | Result | Elapsed | Log under build/m16-fixes/ |
| --- | --- | --- | --- |
| clean | 295 fresh ordinary JUnit tests; clean regeneration/staging | 13m14s | clean.log |
| m16 | 635 commands; 118 families; 708 API batches | 35m13s | m16.log |
| m06 | 26 processes | 47s | m06.log |
| m07 | 35 processes | 44s | m07.log |
| m08 | 42 processes | 1m05s | m08.log |
| m09 | 335 processes | 9m20s | m09.log |
| m10 | 164 commands | 7m12s | m10.log |
| m11 | 280 distinct fresh unskipped named cases plus retained external contracts | 11m15s | m11.log |
| m12 | 310 commands; 238 API rejections; six map checks | 10m42s | m12.log |
| m13 | 86 commands; 40 API batches | 3m03s | m13.log |
| m14 | 119 commands; 300 API batches | 4m44s | m14.log |
| m14-untaken | Four commands; six API batches; rejection only | 16s | m14-untaken.log |
| m15 | 339 commands; 79 families; 474 API batches | 8m47s | m15.log |
| jvm | 295 fresh XML test results verified | 9s | jvm.log |
| java-interop | 190 processes; copied five-JAR distribution | 4m06s | java-interop.log |

`build/m16-fixes/complete.json` records all 15 passing gates (clean plus the 14
acceptance/predecessor/infrastructure gates). The final audit (`build/m16-fixes/final-audit.json`) rechecks frozen
inputs, five staged JARs, all canonical outputs/expected exits, zero missing-entry
diagnostics, valid entry mappings, preservation samples and 206 local documentation
targets. CRLF-aware
`git -c core.whitespace=cr-at-eol diff --check` passes; the index remains empty.
Only documentation changed after the executed gates; compiler/fixtures/build
hashes still match the freeze, so another suite run is not warranted.

**Fixes ready for independent re-review.** No known implementation or validation
gap remains from this handoff. Independent re-review is pending and is not claimed
by the implementor. M16 and both review findings remain open for that review;
closure and commit require separate authorization. No commit was created.

## 16.6 Independent re-review of both fixes (2026-11-14)

Both §16.4 findings are resolved. The reviewed compiler retains use-site variance
per argument of each applied source type in recursive callable signature identity.
The permutation harness derives the entry package after laying out the units,
and the CLI uses the same saved entry. M16 remains open pending closure authorization.

- On Temurin 25.0.4.1+1, `./gradlew.bat :jvm:test --tests '*GenericCallableCompilerTest' --rerun --offline --console=plain`
  passed in 45 seconds. All 12 tests ran, including the original reproducer with
  fail-fast hooks, nested and forwarded signatures, and canonical class/JAR execution.
- Additional CLI probes passed an argument of type `Boolean(Box<in Label>)`
  to a generic consumer instantiated at Label. An invariant Box parameter
  produced a located admission error at 1:150. A matching `in` parameter compiled
  and printed `true`. A redundant use-site `out` on a declaration-site covariant
  interface produced the expected frontend error.
- Reran `build/m16-fixes/focused.py` with only its evidence destination changed to
  `build/m16-independent-rereview/permutations/`. All 12 negative API batches,
  six valid API launches, four valid physical CLI launches and four negative CLI
  permutations passed. Orders 1–5 selected the entry in the second unit. The
  negatives retained the projection diagnostic and produced no missing-entry errors.
- Independently rehashed all 1,444 frozen inputs and five staged JARs. All matched.
  In the §16.5 production evidence, all 472 saved physical entry mappings matched
  the package of the file containing the entry. All 236 physical CLI negative
  permutations exited 1, and none of the 635 command records contained a missing-entry
  diagnostic. The 295-test clean run and 15 successful gate exits are inspected
  final-candidate evidence from §16.5.

## 16.7 Milestone closure (2026-11-14)

The user authorized closure and commit after independent re-review resolved both
P2 findings. M16 is closed within spec 016 for reference-only generic callbacks,
immutable generic capture and required currying of top-level functions.
Sections 16.5 and 16.6 record the final-candidate and independent checks.
Closure changes documentation only. The next planning investigation starts with
the pinned original `not.ceylon` body. Original-library execution remains unproven.
