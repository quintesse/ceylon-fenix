# Milestone 07 Bounded Loops

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 7: bounded integer-literal loops and transfers

### 7.1 Approval and baseline

The user explicitly approved implementation of literal endpoints first on
2026-10-31. Spec 007 and its implementation brief record the approved contract.
HEAD verified as `0b441cdcab8acabc83a21dd1a8d7800c055e1c3f`; working tree was
clean. No spec/brief existed during planning. Milestones 1–6 remain closed.

### 7.2 Investigation observations (not production implementation)

Inspected the disposable 16d3248d Probe/DetailProbe sources and logs: 17 baseline
cases, 11 additional frontend cases, 980 standalone Java/oracle comparisons.
Genuine Range<Integer>/Integer identities, aliases, grouping, frontend transfer
errors and post-guard identities were observed. Baseline rejects ForStatement;
the hand-written control produced the intended acceptance output. These are
investigation results, not a working generated Ceylon range implementation.
Full production suites were not rerun during planning.

### 7.3 Implementation progress

Approval recorded before production changes. A and B are implemented in the
three scalar backend classes. Explicit invocation-owned Loop identities target
transfers; finally-protected stacks unwind after nested/rejected loops and each
function. Original syntax admits only direct range inputs and excludes loop-else.
Typed admission verifies genuine models and literal shapes, reuses original
literal lowering, then computes the exact endpoint distance with BigInteger.
The IR carries long endpoints and an identity-bound Integer iterator, without a
Range value kind. Emission uses deterministic labels, a private cursor/more flag,
a final per-iteration binding and a Java for-update path for advancement.
Existing nullable capture/view lowering, barriers, maps and canonical type
registration remain. Checker, pipeline, imported flow/guard construction,
compiler, javac file manager and publication were traced and remain unchanged.
No grammar/bootstrap/model/API/dependency changes or legacy imports were needed.

Focused A validation passed 3 tests (`build/m7-a-focused.log`). Initial B validation
passed 37 of 38 selected tests; its one failure was a new fixture referring to
an exists-initializer name in its else branch, where the frontend correctly
reports it out of scope. The fixture now forwards the nullable source instead;
no frontend rule or assertion was weakened. Log: `build/m7-b-focused.log`.
The corrected B suite passed 12 tests, including 196 generated small-span
comparisons against a BigInteger oracle (`build/m7-b-focused-2.log`). An added
mixed range/exists nesting case passed separately (`build/m7-b-focused-3.log`).
Only superseded literal-range and while-transfer exclusions were replaced with
loop-else, stepping and broader-iterator neighbors. Clean validation and new
copied-distribution loop acceptance have passed; README now describes verified
behavior and reproduction commands.

### 7.4 Executed implementation validation (2026-10-31)

Windows, Temurin 25.0.4.1+1, pinned Gradle 9.2.1. From this directory:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3
pwsh -NoProfile -File scripts/verify-loops.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
```

The clean build passed **200 tests** (101 frontend, 69 JVM, 30 CLI), with zero
failures/errors/skips; all 24 tasks executed in 5m 39s. Existing dependency,
annotation, generated-name, source-discovery, source-map, internal-failure and
publication regressions remain passing. Log: `build/m7-clean-check.log`.

The new production loop runner passed **35 processes** with copied five-JAR
compiler distributions, directory/JAR dependency inputs and separate runtime
launches. Both class-directory and application-JAR runs print exact stdout
`written: 2\nreads: 5\n` and write exact UTF-8 bytes `1:alpha\n3:beta\n`.
Checking/compilation perform no facade effects. Only Program.class is packaged;
missing runtime dependencies retain ordinary JVM linkage failure. Located
unsupported/overflow cases in unused code never publish applications. Source
maps include the range and all three transfers. Log:
`build/m7-loops-acceptance-2.log`; evidence:
`build/acceptance-loops/20261031-200427-3337dc3d/`.
The initial runner failed its own line-number assertion (expected closing-brace
line 14 instead of continue line 13); the generated map was correct. Corrected
only that assertion and reran the complete runner. Initial log/evidence:
`build/m7-loops-acceptance.log`, `build/acceptance-loops/20261031-200405-dfa23c83/`.
No production changes followed the successful clean regression.

M6 nullable acceptance passed **26 processes** again with production staged JARs.
Log: `build/m7-nullable-acceptance.log`; evidence:
`build/experiments/006-nullable-text/20261031-200520-2adb4bf6/`.
Production interop acceptance passed **190 processes** again, using its copied
five-JAR distribution, directory/JAR inputs, separate runtime roots and existing
isolation/publication/input policies. Log: `build/m7-interop-acceptance.log`;
evidence: `build/acceptance-java-interop/20261031-190521-e14b0515/` (UTC timestamp).
The nullable and interop runners used separate evidence directories and ran
concurrently after clean validation and compiler staging.

Useful planning probes were preserved under `specs/experiments/007-bounded-loops`
with reproduction notes; acceptance does not require disposable build artifacts
or the sibling checkout. Inspection found no sibling paths in production build,
backend or semantic orchestration; copied distributions execute from isolated
working directories. No OS-enforced filesystem/network audit or other-platform
validation is claimed. Dynamic ranges and extreme-span exception semantics
remain future design questions outside this approved distance bound.

### 7.5 Independent review

Milestone 7 is **closed after independent review** on 2026-10-31 within spec
007's bounded literal-loop contract. Review of the uncommitted implementation
against `0b441cd` found no actionable defects and required no production changes.
Inspected syntax/typed admission, literal normalization and distance limits,
loop/iterator identities, transfer emission, nullable guard interactions,
frontend flow checks and the unchanged compiler/publication boundary.

Independent Windows/Temurin JDK 25 validation from the project root:

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **200 tests**, zero failures/errors/skips; all 24 tasks executed in
  **5m 41s**. Log: `build/review-m7-clean.log`.
- `python specs/experiments/007-bounded-loops/run.py --jdk <JDK-home>` passed
  **35 copied-distribution processes**, including directory/JAR dependencies,
  exact output/report bytes, source maps and no-publication rejection.
  Log: `build/review-m7-loops.log`.
- `python specs/experiments/006-nullable-text/run.py --jdk <JDK-home>` passed
  **26 copied-distribution processes**. Log: `build/review-m7-nullable.log`.
- Supplementary probes passed **5 processes**, covering grouped signed radix
  endpoints, minimum-value negation, singleton zero, exact maximum distance,
  repeated-sign rejection and radix-based excessive-distance rejection.
  Log/script: `build/review-m7-extra.log`, `build/review-m7-extra.py`.
  The initial probe incorrectly expected the CLI to print the diagnostic origin;
  corrected that probe assertion to check the actual message/location and reran.
- `git -c core.whitespace=cr-at-eol diff --check` passed.

The separate 190-process interop runner was not rerun during review; its
implementation evidence remains in §7.4. No other-platform or OS-enforced
filesystem/network isolation validation is claimed. Only review status/evidence
documentation changed; no commits, publication or delegation occurred. This
section supersedes historical M7 review-pending statements in the handoff and
experiment notes. Milestones 1–6 and their closure evidence remain intact.


## Historical README validation notes

Relocated from README.md on 2026-11-01; counts and review-pending statements
are historical. The numbered records above contain subsequent reviews.

M7 clean offline validation passed **200 tests** with zero failures/errors/skips,
and loop acceptance passed **35 processes** on Windows/JDK 25. Existing interop
acceptance passed **190 processes** and nullable-text acceptance passed **26**.
Commands and evidence are in PLAN 7 and the
[acceptance notes](../../specs/experiments/007-bounded-loops/README.md).
Independent M7 review passed 200 tests, 35 loop acceptance processes, 26 nullable-text
acceptance processes and 5 supplementary processes. M7 is closed under PLAN 7.5.
