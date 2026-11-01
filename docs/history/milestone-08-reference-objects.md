# Milestone 08 Reference Objects

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 8: investigations and bounded reference-object execution

### 8.1 Planning status and recommendation (2026-10-31)

**Proposed, not approved. Planning and investigation only; no production changes.**
HEAD and status were verified before work: clean
`eead4df16886933145a3a30ea751d3a5eaef7850`
(`feat(jvm): support bounded integer loops and loop transfers`). M1–7 closure and
earlier acceptance evidence remain intact. No commits, delegation, publication
or other-chat contact occurred. README remains implemented-use documentation.

Read AGENTS, PLAN, README, specs 003–007 and relevant frontend/backend/interop
sources, plus the sibling's architectural map and selected legacy code as
read-only reference at `060c4faecbcf0f334565832354683b4bb1d31e2c`.
Compared three coherent candidates: native text filtering, dynamic Integer
endpoints, and nullable String default expressions. Recommend the text filter:
exact String.empty, startsWith(String), endsWith(String), contains(String) uses
over the existing Java String carrier and genuine language declaration identities.
The frontend signatures remain broader (List<Anything>/Object); executable
actuals would be restricted to non-null String. The proposed application selects
nonretryable disk errors while existing M6/M7 code handles nullable reads/transfers.

The complete contract, costs/risks, exclusions, diagnostics, lowering sequence,
dependency boundary and proposed acceptance matrix are in
[spec 008](../../specs/008-text-predicates.md). The source trace, reproducible probes and
unresolved dynamic-span decisions are in the
[investigation record](../../specs/experiments/008-text-predicates/README.md).
No grammar/model/analyzer/runtime/dependency or public API change is expected;
there is no approval to expand those boundaries if implementation finds otherwise.

### 8.2 Observed investigation evidence

Commands executed from this directory on Windows/Temurin 25.0.4.1+1:

```powershell
git status --short
git rev-parse HEAD
java -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/008-text-predicates/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

Offline staging passed with 14 actionable tasks up to date. The preserved runner
passed four processes; evidence is at
`build/experiments/008-planning/5a5731d9/` with commands and logs. Fourteen actual
frontend/backend cases passed their investigation assertions: 13 successful
checks, one semantic optional-receiver rejection, one successful M7 literal-loop
compilation and 13 expected compilation rejections without publication. The new
candidate checks but does not compile under M7. The generated literal control
printed 3, 2, 1. The preliminary direct model probe passed the same 14 cases;
its log remains at `build/experiments/008-planning/models.log`.

Standalone Java controls passed 144 endpoint-pair arithmetic comparisons against
BigInteger, 62 complete spans of at most seven elements, three endpoint-order/
exception traces, 121 String-pair comparisons and five additional String checks.
The hand-written filter printed selected=1 and reads=7 and wrote exact UTF-8
`ERROR disk full\n`. Checking/compilation created no report. These standalone
results do not establish generated Ceylon execution for any proposed feature.
No enormous span was executed. No failed executable probe occurred.

Source inspection and probes confirm genuine String member/Range<Integer>
identities, broad predicate formals, DefaultOp's optional/unchecked left handling,
nonempty-range flow, and present/else/post-guard nullable models. Outside M7's
bound, legacy optimized loops check offset(last,first), while generic iteration
checks offset(current,last) before yielding. MIN..0 and 0..MIN have opposite
initial overflow outcomes in those paths. Source-derived behavior was checked
with standalone arithmetic, not by building/executing the legacy runtime.

No full clean regression or copied-distribution/JAR acceptance was rerun during
planning; M7's historical results remain §7.4–7.5. No OS-enforced filesystem/network
isolation or other-platform claim is made. Build/probe inputs do not use the
sibling checkout; only deliberate source investigation read it. No legacy code
was imported; production sources, dependencies and IMPORTS remain unchanged.

### 8.3 Approval and handoff

- [x] Compare useful candidates and trace models, AST, flow and backend dependencies.
- [x] Investigate dynamic endpoint evaluation, side effects, exceptions, snapshots,
  direction, extreme values and overflow without changing M7's distance bound.
- [x] Preserve reproducible planning probes and write proposed spec 008.
- [ ] User approves or revises the four-predicate, String-only execution scope,
  including the pinned native-JVM text matching behavior and filter acceptance.
- [ ] After approval, implement focused admission/lowering/emission and production
  acceptance; preserve whole-batch rejection, null snapshots, names/maps and safe
  publication. Run existing regression/acceptance suites and record actual results.
- [ ] Independent review and closure, separate from implementation validation.

Dynamic bounds remain excluded: no new runtime failure, proof analysis or
extreme-span semantics was chosen. Nullable fallback, broader text operations,
collections and general member/Java access remain separate scope decisions.

### 8.4 New investigation direction: complete language-library reuse

After discussing the existing native String implementations, the user requested
instructions for a comprehensive investigation into reusing the legacy language
library wholesale, accepting prerequisite language-feature work first. Prepared
[language-library-reuse-investigation.md](../../specs/language-library-reuse-investigation.md)
as a reusable task brief. **At preparation time the broad investigation had not
yet been executed; the subsequent investigation is recorded in §8.5.**

The brief requires a complete source/dependency and bootstrap inventory, actual
compiler/runtime ABI tracing, JDK 25 experiments using real implementations,
frontend/model integration analysis, an architecture comparison, and staged
milestones leading to full JVM language-library coverage. It explicitly separates
calling existing runtime code from compiling the library's own Ceylon sources.
Any necessary runtime, ABI, bootstrap or executable-scope changes remain proposals
requiring approval; this direction does not authorize production changes.

The four-predicate proposal and §8.1–8.3 evidence are preserved as the earlier
candidate investigation, but its implementation handoff is parked pending this
broader inquiry. No final M8 feature has been approved. HEAD remains eead4df;
the existing uncommitted planning files were preserved. Only documentation was
changed while preparing these instructions; no experiments or production tests
were run in this preparation step.

### 8.5 Complete JVM language-library investigation (2026-10-31)

**Investigation and planning completed; production scope and architecture remain
proposed, not approved.** Followed
[the investigation brief](../../specs/language-library-reuse-investigation.md).
Verified Fenix HEAD `eead4df16886933145a3a30ea751d3a5eaef7850` and legacy revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Preserved the pre-existing PLAN changes,
spec 008, its six probe files and the brief. No production sources/builds/dependency
policy, README implemented support, IMPORTS, commits or earlier milestone evidence
were changed. No delegation, publication or other-chat contact occurred.

Deliverables:

- [Recommendation, boundary, bootstrap/ABI/frontend analysis and complete staged
  roadmap](../../specs/language-library-reuse-report.md), including six concrete approval
  decisions and preservation requirements for M1–7.
- [Proposed replacement M8 specification](../../specs/008-reference-objects.md): required
  source construction, formal-interface dispatch and immutable properties; no
  runtime import or binary-compatibility claim. Original String proposal remains
  parked and unchanged.
- [Experiment sources, reproduction, failure history and evidence](../../specs/experiments/language-library-reuse/README.md).
  Machine-readable source/provenance inventory, real semantic graph/SCCs, anchored
  mixed-build group graph and per-source AST feature counts are linked there.

Observed on Windows/Temurin 25.0.4.1+1, with Gradle 9.2.1:

- 726 pinned source/resource/reference entries inventoried. Complete language
  boundary: 223 non-descriptor Ceylon sources, seven descriptors, 163 runtime Java
  sources (one IDE launcher outside target); eight wrappers regenerate from one
  template, matching checked-in text after newline normalization.
- 78 unchanged metadata/getter/capture helper sources compile under ordinary javac
  and an independent disposable Gradle build. Actual capture/reference/annotation
  controls pass; jdeps reports java.base. This is a foundation, not a language runtime.
- 312 model/common/old-classfile-reader sources compile with javac; jdeps reports
  java.base,java.logging. Actual JDKUtils execution misidentifies host 25 as JDK7.
  The old reader is diagnostic evidence, proposed for replacement, not imported.
- Full String.java fails with 749 javac errors / 50 distinct missing-symbol labels.
  The 475-source Java closure fails with 5,932 / 168; replacing the template's
  obsolete Generated import removes 16 errors, leaving 5,916 / 167. Missing
  generated Ceylon classes dominate; cascading counts are not independent defects.
  No stub bodies/types or historical binary seed were added.
- Two explicitly extracted unchanged String leaf method bodies pass Unicode,
  empty/control/surrogate/null checks. Full boxed String/Character/List dispatch,
  generic runtime iteration, Callable, Exception and metamodel execution remain
  blocked by the missing generated closure, not reported as passed.
- Actual frontend checks all 223 library sources with zero backend-neutral errors;
  JVM backend selection produces 157 errors across 13 files requiring real JDK
  signatures. Eight representative user cases check but are correctly rejected
  by the unchanged executable backend without publication.
- Actual semantic graph: 223 nodes, 5,281 source/target/symbol edges, 1,600 file
  edges, 67 SCCs (largest 150). The separately curated mixed-build graph has
  18 groups, 29 anchored edges and a nine-group main SCC. These are explicitly
  not a minimal class-level executable closure or complete native-body graph.
- Existing scalar squares compile through copied five-JAR production distribution
  and run alongside the foundation JAR: exact lines `sum of squares: 55`, `true`,
  `-2`, `-1`; application jdeps remains java.base. Full-runtime coexistence is unproved.

Reproduction uses `inventory.py --legacy <explicit-checkout> --snapshot <new-dir>
--inventory <json>` once to read pinned git objects, then `run.py --snapshot
<copied-snapshot> --jdk <JDK-home>` without sibling inputs. Detailed commands,
process exits/stdout bytes, javac argfiles, artifact hashes, diagnostic logs and
development corrections are in the experiment record and fresh directories under
`build/experiments/language-library-reuse/`. No root clean or full production
regression suite was rerun; historical M7 results are preserved, not relabeled.
There is no OS-enforced filesystem/network isolation or cross-platform claim.

Recommendation: retain the complete target including serialization, process,
resources/services and metamodel; reuse legacy boundary conventions where they
reduce implementation-source changes, without a binary-compatibility requirement, and retain the current
unboxed scalar path; prefer source-driven mixed generation with no seed/fork.
Approve bounded M8 object lowering separately. Runtime packaging/input policy,
ABI agreement, trusted JVM-native JDK symbols and explicit local metamodel/resource/
service registration are material later decisions. No language-semantic change
or expansion of M7 extreme-range behavior is approved or proposed implicitly.


### 8.6 Approved reference-object implementation (2026-10-31)

User authorized specs/008-reference-objects.md, superseding its proposal status.
Baseline HEAD is eead4df16886933145a3a30ea751d3a5eaef7850. Pre-existing
AGENTS/PLAN edits and untracked proposals/investigations are preserved. No commits,
delegation, publication or other-chat contact are authorized. Independent review
and milestone closure remain pending. The parked String predicates and later
library/runtime roadmap remain excluded.

Production implementation extends the existing admission/lowering/Java emission
path. The fresh source graph owns exact reference identities, scalar constructor
state, formal members and resolved refinement groups. Reference carriers join the
existing scalar set through a sealed type representation; no Object erasure or
counterfeit language types are used. Classes/interfaces are private static nested
types inside Program, with private final fields and generated getter/method names.
Required constructor arguments and receiver/argument calls retain ordinary Java
left-to-right evaluation and abrupt completion. Computed getters are invoked per
source read. All supplied members/bodies undergo admission before any emission.

Physical refinement signatures must match; covariance needing bridges is rejected.
The frontend remains the semantic authority, including unrelated duplicate formal
members, missing implementations, visibility and immutable assignments. Nullable
objects, reference constructor state, runtime members, object stringification and
equality, generic/default/inherited bodies and all other spec exclusions stay
unsupported. Existing nullable String carriers, captures and loop lowering remain.

Every nested binary is checked against the complete prepared dependency index
before emission, alongside the existing early Program collision. Generated source
reference roots are registered with the existing file-manager isolation; internal
$t/$b names cannot capture admitted package prefixes. All classfiles use the same
source-map/staging/JAR packaging and all-or-nothing publication path. Dependency
fingerprints, empty javac source/module/processor paths, annotation processing
policy and nonreplacing retry behavior are unchanged. No new imported sources,
semantic/bootstrap/model/dependency artifacts, compiler CLI flags or runtime were
added; IMPORTS is unchanged. No production sibling-checkout dependency was found
by source inspection; the copied-distribution executions use only local inputs.
No OS-enforced filesystem/network audit or cross-platform validation is claimed.

Focused development commands/results:

- `gradlew.bat :jvm:compileJava --offline --console=plain` initially failed because
  the common AST MemberOrTypeExpression base has no type-argument accessor. Using
  the actual StaticMemberOrTypeExpression base corrected this compile-time error.
  Log: `build/m8-compile.log`.
- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' --offline --console=plain`
  first passed 3 execution tests (concrete state, exact acceptance, methods/getters).
  The expanded run passed 10/11: the proposed two unrelated interfaces declaring
  identical formals are rejected by the real frontend as ambiguous. Replaced the
  invalid positive with compatible disjoint formals, retained the ambiguous case
  as a semantic negative, and did not change the analyzers or language semantics.
  Logs: `build/m8-focused-1.log`, `build/m8-focused-2.log`.
- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:prepareCompiler --offline --console=plain`
  passed all 12 then-current object tests in 1m 27s. Added a thirteenth test for
  void interface dispatch, exact class parameters and canonical annotation aliases,
  plus additional multi-argument constructor ordering/failure assertions before
  the clean regression. Log: `build/m8-focused-3.log`. Focused logs/results were
  also preserved outside Gradle clean targets under
  `specs/experiments/008-reference-objects/build/development-evidence/` (ignored).

Only superseded class/interface negatives became generic class/interface negatives;
original-syntax/bootstrap-separation fixtures use still-excluded object declarations.
No tests or unrelated exclusion assertions were disabled. The scalar acceptance
runner has an optional `-SkipBuild` switch to reuse a just-completed clean offline
check/prepareCompiler; its default still runs that clean build.

Executed copied-distribution acceptance:

- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **32 processes**. Exact Label/Named output was `ready` plus newline in
  separate class-directory and executable-JAR JVMs; jdeps reported java.base only.
  Verified nested binary inventory/maps, cross-file/package aliases and two
  implementations, computed getter effects, receiver/argument order, nullable
  state snapshots, directory/JAR Java inputs and whole-batch no-publication
  rejections. Evidence: `build/acceptance-reference-objects/20261031-232318-38177eb9/`;
  log: `build/m8-objects-acceptance.log`.
- The four new README object compile/run/package/run commands were also executed
  directly against `build/label-app` and `build/label-app.jar`; both application
  launches printed `ready` and exited 0.
- `python specs/experiments/006-nullable-text/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **26 processes**. Evidence:
  `build/experiments/006-nullable-text/20261031-232657-0dfc1663/`;
  log: `build/m8-nullable-acceptance.log`.
- `python specs/experiments/007-bounded-loops/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **35 processes**. Evidence:
  `build/acceptance-loops/20261031-232657-1f785030/`;
  log: `build/m8-loops-acceptance.log`.

The first clean offline run executed all 24 tasks in 7m 9s: 212/213 tests passed.
The new thirteenth fixture renamed the shared annotation to expose but still used
shared on its entry; the checker correctly left that entry unshared. Corrected
only the fixture to use expose, then
`gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.voidDispatchReferenceParametersAndAnnotationAliases' --offline --console=plain`
passed in 6s. Logs: `build/m8-clean.log`, `build/m8-void-alias-focused.log`;
first-clean reports/log are also preserved in the development-evidence directory.
The final clean offline regression passed with that correction (details below).

`pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
passed **190 processes**, retaining copied-distribution, directory/JAR, hostile
names, annotation/processor/source isolation, input/fingerprint, failure and
publication checks. Evidence:
`build/acceptance-java-interop/20261031-222706-55529719/` (UTC timestamp);
log: `build/m8-interop-acceptance.log`. The interop/nullable/loop runners used
separate evidence roots and staged production artifacts; they overlap in time
with regression tests. Only the test fixture changed after that production build.

No specification boundary changes have been needed. Independent review and milestone closure remain
pending; this does not establish a runnable language library or a stable binary ABI.

Final implementation validation on Windows/Temurin 25.0.4.1+1:

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **213 tests**, zero failures/errors/skips, in **7m 49s**; all **24 tasks**
  executed. The 13 new object tests pass alongside all existing regressions.
  Log: `build/m8-clean-final.log`; machine-readable counts/suite names:
  `build/m8-final-test-counts.json`. No production changes followed that build.
- `pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed scalar class-directory and executable-JAR execution, java.base inspection,
  hello, Windows sharing-denied input and runtime dependency inspection, reusing
  the clean result above. Evidence:
  `build/acceptance-jvm/20261031-223926-4a624f4e/` (UTC timestamp);
  log: `build/m8-scalar-acceptance.log`.
- Expanded the object runner to cover named/value constructors, explicit setters,
  safe navigation, type tests, super access, serialization and dynamic interfaces.
  Inspection of the first expanded run found that `dynamic interface Box {}` was
  malformed syntax; corrected it to the grammar's `dynamic Box {}` and added an
  assertion forbidding parser failures in these supported-looking neighbors.
  The corrected runner passed **40 processes**, with located execution-admission
  diagnostics for all 22 neighboring mixed batches, no publication and no internal
  javac failures. Command is the same object runner/JDK command recorded above.
  Final evidence: `build/acceptance-reference-objects/20261031-233559-2238e779/`;
  log: `build/m8-objects-final-corrected.log`. Earlier expanded evidence/log remain
  at `build/acceptance-reference-objects/20261031-233406-44616c56/` and
  `build/m8-objects-final.log`; they are not relabeled as final admission evidence.
- Every entry in the five staged compiler JARs matches the copied distribution's
  bytes. SHA-256 and entry-equality report:
  `build/m8-distribution-fingerprints.json`. The copied acceptances therefore test
  the final production implementation despite the test-fixture-only correction.
- `git -c core.whitespace=cr-at-eol diff --check` passed. HEAD remains
  `eead4df16886933145a3a30ea751d3a5eaef7850`. No commits, external publication,
  delegation, agents or other-chat contact occurred. Pre-existing planning and
  investigation files and M1–7 evidence remain.

Implementation and validation are complete within spec 008, with **no scope
or specification departures**. The source graph admits exact physical refinement
signatures; covariant/reference bridge execution remains excluded, and unrelated
ambiguous duplicate formals remain frontend errors. The original language library,
generic/reified ABI, inheritance, runtime and broader Java access remain future
work. **Independent review and milestone closure are pending.**

Independent review entry points: `specs/008-reference-objects.md`,
`jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/{ScalarIr,ScalarLowering,JavaEmitter,CeylonJvmCompiler}.java`,
`jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/ReferenceObjectCompilerTest.java`,
`specs/experiments/008-reference-objects/{README.md,run.py,candidate.ceylon}`,
README and the optional scalar runner switch. The new test/runner/spec files are
untracked and must be included when reviewing the working tree; no git staging
or commit was performed.

#### M8 review correction: omitted default arguments (2026-10-31)

Review found that valid source calls omitting defaulted constructor, instance
method or formal-interface method arguments reached `consumeArguments()`'s exact
arity assertion, even after the unsupported declaration had been diagnosed.
This produced an internal failure / CLI exit 3 instead of execution-admission
diagnostics. The shared constructor/member argument consumer now checks the
resolved target parameters for defaulted/sequenced shapes before asserting exact
arity. Those shapes produce source-located UNSUPPORTED diagnostics at the call;
the internal arity failure remains for inconsistent required-parameter models.
There is no new exception catch, default evaluation or expansion of spec 008.

Added three focused API regressions and three copied-distribution CLI regressions,
each checking calls both before and after their declarations. API tests assert
UNSUPPORTED at the exact invocation source/line/column, empty artifacts, no output
directory, and fail-fast emission/publication hooks. CLI tests assert located
diagnostics, exit 1, empty stdout, no output directory and no staging artifacts.
Existing declaration-only defaulted/sequenced negatives and internal-failure
exit-3 tests remain. Existing working-tree implementation/planning changes were
preserved; this correction changes only ScalarLowering, the two test files and PLAN.

Commands executed from the project root on Windows/Temurin 25.0.4.1+1:

- Before the production fix,
  `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.omittedDefault*' :cli:test --tests '*CompileCommandTest.omittedDefault*' --continue --offline --console=plain`
  reproduced all three API internal arity failures and all three CLI exit-3
  failures (six failing tests; build failed as expected in 18s).
  Log: `build/m8-review-before.log`; XML snapshots:
  `build/m8-review-evidence/{jvm,cli}-before.xml`.
- After the fix,
  `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:test --tests '*CompileCommandTest' :cli:prepareCompiler --offline --console=plain`
  passed **16 API + 9 CLI tests**, zero failures/errors/skips, in **2m 17s**.
  Compiler JARs were rebuilt/staged. Log: `build/m8-review-focused.log`;
  XML snapshots: `build/m8-review-evidence/{jvm,cli}-focused.xml`.
- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **40 processes** using a copy of the rebuilt/staged compiler, including
  separate JVM execution, nested binaries, java.base, executable JAR and
  whole-batch rejection. Evidence:
  `build/acceptance-reference-objects/20261031-234744-dd9492a0/`;
  log: `build/m8-review-acceptance.log`.
  After clean rebuilding/staging, all entries in all five compiler JARs match
  that copied distribution. Report:
  `build/m8-review-evidence/distribution-entries.json`.
- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **219 tests**, zero failures/errors/skips, in **6m 48s**, with all
  **24 tasks executed**, including clean regeneration and compiler staging.
  Log: `build/m8-review-clean.log`; suite counts:
  `build/m8-review-evidence/full-test-counts.json`.
- `git -c core.whitespace=cr-at-eol diff --check` passed. No commits or unrelated
  source changes were made for this correction.

Independent review of this correction and milestone closure remain **pending**.
Defaulted/sequenced execution, the original library runtime and the broader
language/runtime roadmap remain excluded; no specification changes were made.

### 8.7 Independent M8 review and closure (recorded 2026-11-01)

**Milestone 8 is closed after independent review within spec 008.** Review found
one P2 admission defect: omitted defaulted constructor, instance-method and
formal-interface arguments caused an internal arity exception / exit 3. The
correction in §8.6 was independently reviewed and verified; no outstanding or
additional M8 findings remain. Historical M8 review-pending statements above are
superseded by this closure.

Independent follow-up validation ran on Windows/Temurin 25.0.4.1+1 from the
project root on 2026-10-31:

- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:test --tests '*CompileCommandTest' :cli:prepareCompiler --offline --console=plain`
  passed **16 object API tests + 9 CLI tests**, zero failures/errors/skips, in
  **2m 28s**. The regression cases cover calls before and after declarations,
  located UNSUPPORTED diagnostics, exit 1 and no emission/publication.
- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **40 copied-distribution processes**. Evidence:
  `build/acceptance-reference-objects/20261031-235747-6a702ce4/`.
- Six supplementary source probes compiled in separate CLI processes. Inherited
  defaults through concrete and unqualified calls, and explicitly supplied
  defaulted constructor/method arguments, all produced located unsupported
  diagnostics and exit 1. Mutual instance-method recursion and nullable-text
  interface dispatch compiled and executed in two separate JVMs with exact
  outputs `8` and `ok`/`empty`, respectively. Evidence:
  `build/m8-review-followup/56e4a5b1/`.
- `git -c core.whitespace=cr-at-eol diff --check` passed.

The implementor's **219-test clean offline build** and distribution-entry
comparison in §8.6 were inspected as implementation evidence; the independent
review did **not** rerun the full clean suite. The earlier 190-process Java
interop, 26-process nullable-text, 35-process loop and scalar acceptances remain
implementation evidence, not newly executed independent results. No production
source was changed during review.

Closure establishes the bounded source-object/interface prerequisite only.
Defaulted/sequenced execution, generics, broader inheritance, the original
language runtime, a stable library ABI, other platforms and OS-enforced
filesystem/network isolation remain outside this acceptance. The documentation
update records the completed review; it does not authorize M9 or later runtime
architecture decisions.
