# Milestone 05 Java Text Effects

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 5: Java text arguments and effects

### 5.1 Investigation completed; production scope not yet authorized (2026-10-31)

Milestones 1–4 remain closed, including all Milestone 4 corrections under section 4.7 and the separately reviewed publication fix under 3.13. The investigation started from clean Fenix HEAD `c406172f2633b87bdf45f38402817e551c06889a`; legacy HEAD was read-only verified as `060c4faecbcf0f334565832354683b4bb1d31e2c` (its existing untracked PROJECT_OVERVIEW.md was reference material).

- [x] Trace current semantic/bootstrap, input indexing/symbol/model/admission, scalar IR/emission, generated-javac isolation, publication, CLI and regression paths.
- [x] Compare bounded Java extensions, richer Ceylon execution and separately compiled Ceylon libraries; inspect actual legacy String/null/void, range-loop and metadata/runtime dependencies.
- [x] Run isolated baseline/overlay experiments, separate directory/JAR application launches, a null-result counterexample, range feasibility and application-as-library boundary probes.
- [x] Write [spec 005](../../specs/005-java-text-effects.md), [comparison and reproducible evidence](../../specs/experiments/005-java-text-effects/README.md), and a [self-contained implementation brief](../../specs/005-implementation-brief.md).
- [x] Scope approved by the subsequent explicit user implementation request: spec 005, including unannotated-only String surfaces and the checker/compiler null boundary. The earlier investigation itself provided no authorization.

**Recommendation:** extend the existing explicit Java utility surface with exact Java String parameters and void results; retain long/boolean results, whole-owner admission and all existing input/isolation policies. This enables text predicates/counting and report output/storage through caller-supplied unannotated Java façades. Use real String? parameter semantics while retaining non-null scalar actual arguments in executable code. Map void to Anything plus declaredVoid, admitting execution only in statement/declared-void expression-body contexts. Spec 005 explicitly proposes an unannotated-only boundary for new String-bearing surfaces; its raw annotation gate is production work, not demonstrated support.

Do not add returned Strings, nullable execution, constructors, instance methods, user-visible JDK APIs, overloads, a boxed runtime, module downloading or Ceylon binary libraries in this scope. String-result null policy is materially more than a descriptor change. Direct Integer range loops are a viable independent language increment but add less external capability beyond existing while loops. Separately compiled scalar libraries require stable public physical names, authoritative versioned export metadata, fresh Ceylon import models and an independently verified runtime contract; ordinary application JARs provide none of these promises.

### 5.2 Executed evidence and limits

From the Fenix root, Windows, Temurin `25.0.4.1+1-LTS`, Python 3.14.6:

```powershell
python specs/experiments/005-java-text-effects/run.py `
  --jdk 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final runner **exit 0; 26 process expectations passed**, including expected nonzero runtime failures. Evidence: `build/experiments/005-java-text-effects/20261031-134802-0b1e0b61/`. The earlier narrower run passed 20 expectations at `20261031-134555-9ed3387b/`. Staging used incremental `:cli:prepareCompiler --offline --console=plain`, not clean regeneration.

The unchanged production compiler rejects String/void fixtures. Five generated, experiment-only source overlays then exercise the real frontend/model/backend/publication paths without changing production or staged JARs. Directory and JAR launches print `total: 42`, `true`, `2`, `order:12`, `done` and write exact UTF-8 `total: 2` to report.txt. Javap confirms the String/void descriptor; only Program.class is published. Null arguments typecheck as String? but fail scalar compilation; wrong types, void values, returned Strings, constructors, callable references, JDK imports and lookalike String retain expected rejection boundaries. Missing runtime roots and a throwing void body fail in separate JVMs. Default-package demo and generated java/demo/String helpers coexist successfully in both formats.

The deliberately unsafe returned-String overlay sets the real unchecked-null model flag, but its unchanged emitter lets null through a non-null String assignment and prints `null`: evidence against treating representation alone as correct interop. The real frontend also accepts forwarding/narrowing contexts with different null needs. Baseline range and optional sources typecheck but fail executable admission; the separate hand-written range probe passes five bounded endpoint cases, without claiming emitted Ceylon support. The baseline library probe shows lib::twice is private `$b1`, becomes `$b2` after an unrelated declaration is added, and cannot be imported from application classes.

The full historical 168-test/115-process M4 acceptance was not rerun. No annotation-policy implementation, full returned-String semantics, Ceylon-library round trip, other-platform/concurrency or OS-enforced isolation is claimed. No production/build changes, README claims, legacy imports, commits, publication or delegation occurred. Durable experiment sources are under specs/experiments/005-java-text-effects; generated artifacts are ignored under build.

### 5.3 Approved production implementation (2026-10-31)

The user authorized the exact spec 005 implementation through its brief. Initial Git verification: `main`, HEAD `c406172f2633b87bdf45f38402817e551c06889a`; existing changes were PLAN plus untracked spec 005, its brief and experiment directory. Those handoff inputs were preserved. No commits, delegation, publication, new legacy imports or milestone expansion occurred.

Implemented exact parameter/result enums and descriptor invariants, platform String identity, raw classfile annotation facts and whole-owner annotation admission. String parameters use fresh genuine String? unions with the underlying Java carrier, while void uses genuine Anything and declared-void. Lowering checks actual scalar carriers and rejects void value contexts before javac. High-level APIs/CLI options are unchanged; local clients of JavaStaticTarget must rebuild. Parser, embedded bootstrap, imported analyzers, generated-name isolation, dependency input policy and OutputPublication are unchanged.

Regression additions cover model freshness/identity, nullable checker/compiler separation, mixed signatures, zero-argument void, declared-void expression bodies, discarded results, text fidelity, wrong types/arity, raw visible/invisible owner/package/method/parameter/type-use annotations with absent annotation classes, primitive/private annotation controls, lookalike/missing String, evaluation/exception order, runtime absence, reversed roots/batches and hostile generated names. Only the superseded void-return exclusion was removed; String-return exclusions remain, with additional Object/CharSequence/array neighbors. Every historical regression remains enabled. The copied-distribution runner retains its original cases and adds real report output, descriptors, null/void/type/use failures, runtime effects and annotation/result exclusions in both formats.

Reproducible production commands from the project root:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The first runner executes `clean check :cli:prepareCompiler --offline --console=plain`, then class-directory/JAR execution, java.base inspection and locked-input checks. The second stages incrementally, copies five JARs/scripts and exercises only production launchers, with fresh homes, removed ambient Java options and hostile processors. README's new `examples/java-text` commands were separately executed successfully: no report after compilation; application execution writes exact bytes `746F74616C3A203432` (`total: 42`).

Focused validation initially passed the existing interop suite and new frontend tests. New backend fixtures then needed Java escaping, six-digit Ceylon Unicode escapes and an explicit source package for a default-package dependency helper; these were corrected without weakening the collision/semantic rules. The corrected focused policy/text tests passed.

Executed final production validation on Windows, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1:

- **178 tests passed** (99 frontend, 49 JVM, 30 CLI), zero failures/errors/skips. Clean offline regeneration/build executed all **24 actionable tasks** in **6m 31s**. The full `verify-jvm.ps1` runner then passed scalar class-directory execution, executable JAR packaging/run, java.base inspection, hello and sharing-denied input checks. Log: `build/m5-clean-acceptance.log`; evidence: `build/acceptance-jvm/20261031-131523-642fb503/`.
- **190 copied-distribution production interop processes passed**: the original 115 cases plus 75 text/effect/annotation probes. Both directory/JAR text applications wrote exact UTF-8 reports; null/void/annotation/result exclusions stayed at source exit 1 with no application/staging output. Runtime absence and exceptions produced the expected separate-JVM failures. Log: `build/m5-interop-acceptance.log`; evidence: `build/acceptance-java-interop/20261031-131020-b0c59156/`.
- README's separately executed report example passed as recorded above. Focused-run logs: `build/m5-focused.log`, `build/m5-new-focused.log` (fixture compilation failure), `build/m5-backend-focused.log` (two fixture failures), `build/m5-corrected-focused.log` (passed).
- Final whitespace validation: `git -c core.whitespace=cr-at-eol diff --check` passed. Build/production source inspection found no new legacy sibling references. HEAD remains the initial `c406172`; all changes are uncommitted.

Implementation validation does not close Milestone 5: separate independent review remains pending. Windows/JDK 25 is the tested platform; OS-enforced network isolation, other platforms, nullable execution, String results, broader Java APIs, permanent backend and reusable binary ABI remain unestablished. No new source/build/runtime dependency on the sibling checkout was introduced (source/build inspection and copied-distribution execution; no OS-level filesystem audit).

### 5.4 Independent acceptance review (2026-10-31)

Milestone 5 is **closed** within the approved spec 005 boundary. Review found no correctness blocker and required no production or test changes. Reviewed the uncommitted implementation against HEAD `c406172f2633b87bdf45f38402817e551c06889a`, preserving all existing work. Inspected physical signature validation, platform identity, raw annotation association, fresh optional String/declared-void models, scalar lowering, retained exclusions and acceptance assertions.

Executed from the project root on Windows with Temurin `25.0.4.1+1-LTS`:

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1
pwsh -NoProfile -File scripts/verify-java-interop.ps1
python build/review-m5-extra.py
git -c core.whitespace=cr-at-eol diff --check
```

- Clean offline regeneration/build passed **178 tests** (99 frontend, 49 JVM, 30 CLI), zero failures/errors/skips; all **24 tasks executed**, in **6m 20s**. The remaining JVM acceptance checks passed, including class-directory/JAR execution, java.base inspection and sharing-denied input. Log: `build/review-m5-clean.log`; evidence: `build/acceptance-jvm/20261031-133631-aadb4c17/`.
- Production interop acceptance passed **190 processes** using a copied five-JAR distribution, both dependency formats and separate runtime launches. Log: `build/review-m5-interop.log`; evidence: `build/acceptance-java-interop/20261031-133644-79cd553c/`.
- An independent temporary probe passed **11 processes**: package annotations in a separate dependency root reject in either root order; a return type-use annotation on a String-bearing method rejects with the annotation class absent; String/void checking and compilation do not execute a static initializer, while the separate application prints exactly `INITIALIZED` then `done`. Rejected compiles publish no application or staging output. Probe and logs are local build artifacts: `build/review-m5-extra.py`, `build/review-m5-extra-1793453481/`.
- Source/build inspection found no added sibling-checkout dependency. No runtime artifacts, imported sources, commits or delegation were added. Only review status/evidence documentation changed during review.

These results establish the bounded Windows/JDK 25 contract, not OS-enforced network/filesystem isolation, other-platform support, String results, nullable execution, general Java interop or a reusable binary ABI. Earlier implementation and investigation evidence remains historical; this section supersedes their review-pending status.


## Historical README validation notes

Relocated from README.md on 2026-11-01; counts and review-pending statements
are historical. The numbered records above contain subsequent reviews.

Production validation passed **178 tests** with zero failures/errors/skips and **190 copied-distribution acceptance processes** on Windows/JDK 25. Independent review passed with the same counts plus 11 supplementary review processes; Milestone 5 is closed (PLAN section 5.4). Reproduce with `scripts/verify-jvm.ps1` followed by `scripts/verify-java-interop.ps1`, using `-JdkHome $env:JAVA_HOME`. The latter uses a copied five-JAR distribution and both dependency formats. No additional legacy sources were copied; IMPORTS is unchanged. Windows/JDK 25 is the exercised platform; broader Java interop, reusable ABI and OS-enforced network isolation remain outside the verified scope.
