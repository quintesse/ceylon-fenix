# Milestone 06 Nullable Text

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 6: bounded nullable text through explicit Java utilities

Status: **closed after independent review**; see section 6.3. Approved contract:
[spec 006](../../specs/006-nullable-text-results.md), [implementation brief](../../specs/006-implementation-brief.md)
and [experiment notes](../../specs/experiments/006-nullable-text/README.md).
Baseline HEAD verified as `cea40bb93cd433097e1a5db9081890f9e6c1a232`, clean working tree.
The planning conversation produced no durable 006 artifacts; these are recorded
before implementation. Milestones 1–5 and all earlier evidence remain closed.

- [x] Record approved nullable text contract, sequence, exclusions and API impact.
- [x] Record reproducible frontend model/identity probes.
- [x] Recognize unannotated exact platform String results and preserve real models.
- [x] Implement nullable source transport, possible-null admission and exists snapshots.
- [x] Enable Java String results and integration/CLI acceptance.
- [x] Record clean offline validation and implemented README usage.

Deferred: annotation semantics, broader nullable scalars, reusable binary ABI and
module packaging. No new architectural or language-semantic choice is needed.

### 6.1 Implementation and model evidence (2026-10-31)

The approved contract, brief and experiment notes were written first. The real
005 probes guided the mapping, without copying the obsolete loader/runtime or
the deliberately unsafe returned-String overlay. JavaResultKind now includes
STRING with descriptor validation; JavaSymbolReader extends exact java.base
String recognition and the raw annotation gate to results, including result-only
owners. JavaInterop creates fresh genuine String types with underlying Java
carrier and method unchecked-null state. Model recognition was built and probed
while backend result execution still produced an explicit rejection.

Nullable source lowering records runtime null state separately from nominal
frontend types. Local initialization/assignment, source parameters/results,
Java arguments, print, templates and operators all check their consumption
contract. Captured exists conditions connect present/else/post-guard declaration
identities to one snapshot; null views may be Null or Nothing+unchecked only
through that admitted origin. The emitter uses ordinary String temporaries and
null tests. A while condition executes once per test, including its final null
test. Broader explicitly typed exists views are rejected using the real model,
instead of being reinterpreted from their initializer's String carrier.

No high-level API/options/CLI/lifecycle/publication changes, runtime artifact,
dependency changes, legacy source imports, sibling-checkout dependencies, commits,
publishing or delegation. Java enum clients must handle the new STRING result.
The tested usage and example are in README and `examples/nullable-text/`.
Deferred exclusions remain as specified in 006.

The real ModelProbe completed without executing its throwing dependency body;
`build/m6-model-probe.log` records unchecked raw/copy declarations, cleared
present views, distinct Null/Nothing else views and GuardedVariable identity.
Reproduction and invocation-local IDs are in the 006 experiment README.
Focused JVM/model/policy validation passed after correcting fixture errors;
the first full clean attempt found another fixture using reserved `outer` as a
local name. It was corrected to `outside`, not disabled. The failed logs remain
`build/m6-focused.log`, `build/m6-focused-2.log` and
`build/m6-clean-acceptance.log`; the successful focused log is
`build/m6-focused-3.log`.

### 6.2 Executed implementation validation (2026-10-31)

Windows, Temurin 25.0.4.1+1, pinned Gradle 9.2.1. Commands from this directory:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The final clean offline build passed **187 tests** (101 frontend, 56 JVM, 30 CLI),
zero failures/errors/skips; all **24 tasks executed**, in **4m 38s**.
Log: `build/m6-final-clean.log`. This includes all earlier isolation,
metadata, generated-name, dependency-recheck and publication regressions.
The new tests cover source-only grouped/aliased String?, nullable source
transport, Java present/absent results, unchecked copies, all non-null consuming
boundaries, synthetic null and reversed post-guard bindings, mutable snapshots,
empty/control/supplementary text, runtime exceptions/initialization/linkage,
whole-batch rejection before emission and excluded neighboring syntax/types.

Final M6 acceptance passed **26 copied-distribution processes** with both
directory/JAR dependency roots and separate runtime launches. Exact UTF-8 file
output, absent results, empty lines, one if-initializer transformation and three
while tests (including null), String descriptors, missing runtime roots and
source-located fence rejection all passed. Log: `build/m6-final-cli.log`;
evidence: `build/experiments/006-nullable-text/20261031-173412-4d2c57c2/`.
The earlier 26-process run and its limits remain in the experiment notes.

The updated production interop runner passed **190 processes** using a copied
five-JAR distribution, both dependency formats and separate runtime roots.
Log: `build/m6-interop-acceptance.log`; evidence:
`build/acceptance-java-interop/20261031-163419-1a786410/` (directory timestamp UTC).
Only superseded String-result and null/optional Java-argument exclusions were
replaced with neighboring CharSequence/general-null-print exclusions; positive
result/nullable-argument tests cover their newly admitted behavior. Existing
primitive, annotation, helper-name, input, metadata and runtime isolation checks
remain passing. Historical M5 counts and its 11 supplementary review processes
are unchanged; an exact text comparison also verified PLAN 5.4 was preserved.

README's actual commands checked, compiled and ran the example: exact file
`read: hello`, stdout `first` plus an empty line; a separate absent-input launch
printed `No text` before those lines. Model/source inspection and clean local
generation found no sibling build/runtime references. No OS-enforced network or
filesystem audit or other-platform validation is claimed. Milestones 1–5 remain
closed with all historical evidence intact. M6 remains **in progress**, with
independent review and closure pending; these are implementation results.

### 6.3 Independent acceptance review (2026-10-31)

Milestone 6 is closed within spec 006's bounded nullable-text contract. Review
found no actionable defect and required no production changes. Inspected the
uncommitted implementation against baseline `cea40bb`, including model identity,
annotation policy, null consumption boundaries, captured exists bindings and
retained exclusions.

Independent validation on Windows/Temurin JDK 25:

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed 187 tests, zero failures/errors/skips; all 24 tasks executed in 5m 6s.
  Log: `build/review-m6-clean.log`.
- `python specs/experiments/006-nullable-text/run.py --jdk <JDK-home>` passed
  26 copied-distribution processes. Log: `build/review-m6-cli.log`.
- Supplementary local probes verified parentheses, repeated narrowing, else-if
  branches and synthetic-null transport; invalid new-binding post-guard scope
  and void return expressions were rejected by the frontend as expected.
  Log: `build/review-m6-extra.log`.
- `git -c core.whitespace=cr-at-eol diff --check` passed.

The separate 190-process interop acceptance script was not rerun during review;
its implementation evidence remains in section 6.2. No other-platform or
OS-enforced isolation validation is claimed. This review supersedes M6's
historical in-progress and review-pending statements above. Future scope remains
a separate decision; Milestones 1–5 retain their historical closure.


## Historical README validation notes

Relocated from README.md on 2026-11-01; counts and review-pending statements
are historical. The numbered records above contain subsequent reviews.

M6 validation passed **187 tests**, **190 interop acceptance processes** and **26 nullable-text acceptance processes** on Windows/JDK 25. Nullable-text acceptance is reproducible with `python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME` after staging. It uses a copied five-JAR distribution, local inputs and separate application JVMs. Independent M6 review passed 187 tests and 26 nullable-text processes; M6 is closed under PLAN 6.3. The 190-process interop result is implementation evidence; M5 counts above remain historical.
