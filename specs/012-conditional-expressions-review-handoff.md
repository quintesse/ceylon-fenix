# M12 independent review handoff

**P2 fix independently verified; no outstanding review findings.** See
[history §12.6](../docs/history/milestone-12-conditional-expressions.md#126-independent-p2-follow-up-review-2026-11-12).
M12 is closed after user authorization; see
[history §12.7](../docs/history/milestone-12-conditional-expressions.md#127-milestone-closure-2026-11-12).
The instructions below are retained as historical handoff guidance; their earlier
closure/commit restrictions are superseded by that authorization.

Review the implementation against accepted [spec 012](012-conditional-expressions.md)
and its [implementation handoff](012-conditional-expressions-implementation-handoff.md).
M1–M11 remain closed at baseline `379c76e`. This document requests independent
review; the implementor does not claim to have performed it. Closure and commit
are not authorized. Inspect current HEAD/status/diffs before reviewing, and
preserve the existing planning/investigation files and unrelated edits.

Initial implementation evidence (before the P2 fix): the clean
offline gate passed 253 tests (117 JVM, 35 CLI, 101 typechecker), with zero
failures/errors/skips. Every ordered M1–M11 regression gate passed. New M12
production acceptance passed 308 commands and 238 API rejection batches,
including the exact canonical oracle in both class-directory/JAR forms.
Final evidence: `build/acceptance-conditional-expressions/20261112-131829-8dbaca62/`;
full audit: `build/m12-final-audit.json`. See history §12.3 for exact gates,
corrections and limits. These are implementor results, not independent review.

## Implementation seams

- `ScalarIr.Region` holds ordered typed statements and a value. `ExpressionRegions`
  sequences operands, snapshots earlier values before later regions, assigns a
  branch result locally and keeps lazy Boolean right operands inside branches.
  It retains primitive/text/reference carriers and passes no frontend models to
  emission. Reference operands can surround scalar regions; reference conditional
  results remain excluded.
- `ScalarLowering` admits the three existing syntax nodes and validates both arms.
  Paired then/default recognition precedes optional intermediate carrier admission.
  Canonical Boolean singleton unions and bounded String/null unions use declaration
  identity. Semantic type and physical text nullability remain separate.
- `conditional`, `capture` and `view` maintain snapshot identity and restore
  expression-local declaration mappings on normal and rejected paths. Review
  shorthand else null views, nested bindings, repeated expressions and independent
  invocations. Explicit-name scope restrictions remain those of the frontend.
- `JavaEmitter` emits region lines with source locations. Boolean while regions
  execute inside every test, including after continue. Exists loops retain their
  per-test snapshot. Review source order, abrupt completion, definite assignment
  and nearest-loop labels, including M7 span/overflow behavior.
- `CeylonJvmCompiler`, dependency preparation, javac isolation and publication are
  unchanged. Verify that typed admission still precedes emission and every binary
  collision/publication check covers the whole application.

## Coverage entry points

| Spec 012 §5 group | Production / focused controls |
| --- | --- |
| Carriers | `production.py`: canonical, carriers, four `context-*` fixtures, primitive-state; Boolean union normalization and both text/null arm orders |
| Contexts/dispatch | contexts, canonical Caption, four context matrices, primitive-state, java-arguments; inherited virtual calls, getters, aliases and two packages |
| Ordering | canonical, contexts, primitive-state, scopes, nulls; receiver/two arguments/body, simple earlier operand, arithmetic, concatenation/templates and nested fallbacks |
| Laziness/loops | contexts, nulls, loops; skipped/taken logical RHS, untaken throw, repeated condition work after continue, nested range/while and break |
| Abrupt completion | eight `throw-*` fixtures, exact preceding stdout/nonzero exit and exception identity; no later argument/body/AFTER |
| Java null | nulls, java-arguments, four raw negatives plus raw API hooks; focused uncheckedTextJoins test also covers inferred storage |
| Valid exclusions | 27 excluded families, declaration-only and use-before/use-after/separate mixed batches, both operand orders; includes unused, no-implementor, overridden and untaken bodies |
| Semantic diagnostics | seven semantic-error families; separate frontend measurement, located compiler diagnostics and stable unresolved-name code 100 |
| Rejection barriers | `ProductionAdmission.java`: parser/original-syntax/independent-checker distinction, checker seam, fail-fast emitter/publication, empty inventory; matching CLI failures |
| Maps/input | six exact canonical source/line/column predicates including branch/condition/return/caller; positive coordinates, malformed/missing input; existing scalar/CLI unreadable-input controls |
| Infrastructure | copied distribution and source hashes, fresh home/runtime directory, class/JAR oracle, javap/jdeps, exact three-binary inventory, real declaration/member/file permutations; focused all-binary directory/JAR collisions, hostile names, mutation recheck and racing publication |
| Regression | clean offline check plus all commands from the implementation handoff; only two now-supported nullable-text negatives replaced by focused execution controls |

The frontend accepts the void-arm fixture as `Anything`; it is a typed exclusion,
not an observed semantic error. Explicit nested redeclarations of the same name
are frontend errors; the positive nesting controls use legal scopes and shorthand
views. A specified exists name is not visible in its else arm. Do not change the
frontend to make an invalid fixture pass.

## Reproduction and evidence

Run from the project root with JDK 25. The complete ordered regression commands
are in the [implementation handoff](012-conditional-expressions-implementation-handoff.md#final-regression-gates).
Focused development commands:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' :cli:prepareCompiler --offline --console=plain
python specs/experiments/012-conditional-expressions/production.py --jdk $env:JAVA_HOME
```

The production runner creates a fresh ignored `build/acceptance-conditional-expressions/`
directory and records argv/cwd/exits/stdout/stderr in `commands.json`, copied input
hashes, admission boundary reports and `summary.json`. The [M12 history](../docs/history/milestone-12-conditional-expressions.md)
records exact observed runs, corrections, regression counts and remaining limits.
Inspect final evidence there before treating a gate as passed; failed development
runs are retained separately.

Preserve `run.py`, `AdmissionProbe.java`, `ConditionalPrototype.java`, both canonical
candidate files and the expected-output bytes. The baseline runner intentionally
asserts M11 rejection and is not an M12 production gate. Parsing/checking and the
handwritten Java prototype are not actual Fenix acceptance. Production acceptance
compiles the exact canonical files through the real copied compiler and compares
class-directory and JAR execution against the exact 26-line oracle.

## Limits to retain

This is the accepted scalar/text prerequisite slice. Reference conditional results,
optional numeric storage/defaulting, general unions/conditions, switch/let/safe
navigation, generics/bridges, initialization/state/property expansion, wider graphs
and native/runtime imports remain excluded. No library source/API was changed or
imported, no new complete unchanged original library implementation closure is
demonstrated and no permanent ABI is selected. Source/argv/hash/fresh-home isolation
is distinct from OS-enforced filesystem/network denial. Windows/JDK 25 is the
executed platform; runtime expression-level stack remapping is not promised.

## Follow-up review of the P2 traversal fix

History §12.4 found repeated logical-operand lowering. Review the localized fix:
`ExpressionRegions.region` lowers operand regions once and reuses the list in both
logical handling and ordinary composition. Lazy RHS selection, left-to-right
composition, physical kinds and source locations are unchanged.

Two added tests check deterministic allocation identities at 8/256 operands and
execute long AND/OR chains with conditional work, exact effect order and skipped
RHS effects. The old-code probe leaves `$e127`; the fixed probe leaves `$e0` for
both operators. Fresh 28-operand CLI compilation fell from 42.354s to 3.145s;
the prior review's separate sample was 46.870s. Timings are observations, not gates.

Fresh validation: 10 focused tests; clean offline check/staging with 255 tests,
zero failures/errors/skips; unchanged M12 production acceptance with 308 commands
and 238 API rejection batches. History §12.5 links exact commands, source diff,
measurements, reports, hashes and limits. Earlier implementation/review evidence
is preserved. This follow-up requests review, not milestone closure. PLAN/spec
status is **fix implemented; awaiting follow-up review**; no follow-up review,
closure or commit is claimed by the implementor. Accepted scope, fixtures/oracle,
library APIs and dependencies remain unchanged.
