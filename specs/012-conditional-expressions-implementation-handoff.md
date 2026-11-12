# M12 implementation handoff

Implement Ceylon Fenix Milestone 12 according to the accepted
[spec 012](012-conditional-expressions.md). The user accepted its bounded scope
on 2026-11-12; [history §12.2](../docs/history/milestone-12-conditional-expressions.md#122-user-acceptance-and-implementor-handoff-2026-11-12)
records authorization. Proceed with implementation and validation without asking
again about accepted decisions. **Do not close the milestone or commit.**
Deliver a tested implementation ready for independent review.

## Start here

Work from E:\ProjectsOther\ceylon\ceylon-fenix. Inspect current HEAD, status and
diffs first: later work may have occurred. At this handoff HEAD is 379c76e;
M1–M11 are closed, and M12 planning files are intentionally modified/untracked.
Preserve them and unrelated edits. Follow AGENTS.md and read:

1. PLAN.md and spec 012 in full; its exact scope and coverage are authoritative.
2. The M12 investigation, history and experiment README; both candidate files,
   exact expected-output file, baseline probe and handwritten Java prototype.
3. specs/language-library-reuse-report.md, especially R1–R5 and preservation rules.
4. Spec 011 and M11 history §11.4–11.5 for the closed baseline. Read the M6
   nullable-text and M7 loop contracts as needed for affected guarantees.
5. Relevant frontend/model, ScalarLowering, ScalarIr, JavaEmitter,
   CeylonJvmCompiler, and existing JVM/CLI tests and acceptance runners.

Set PLAN to implementation in progress when work begins. Keep generated output
and evidence under ignored build directories; append dated results to M12 history.
Do not reinterpret old rejection/prototype evidence as new Fenix execution.

## Accepted boundary and essential semantics

Admit scalar/text if/then/else with one Boolean or positive text exists condition;
paired then/else with non-null Integer/Boolean/String then values; standalone
text then; and text defaulting. Results and joins are limited exactly as spec
012 §2 states. Apply these in every previously admitted expression position for
the corresponding carriers, including loop conditions and inherited getters.

Implement typed expression regions: ordered statements plus a value, with nested
branch regions and local snapshots/results. Retain primitive long/boolean and
java.lang.String carriers. Use invocation-owned identities/names and no frontend
AST/models in emission. Routine IR record design is yours to resolve.

Pay particular attention to:

- ThenOp=Integer? inside DefaultOp=Integer: validate the paired expression
  before asking for an unsupported intermediate optional numeric carrier.
  Standalone optional Integer/Boolean remains excluded, even unused.
- Boolean singleton/union normalization by semantic identity/equivalence,
  not type spelling or arbitrary union acceptance.
- Nonoptional text default LHS is legal with a frontend warning. Preserve that
  warning rather than inventing a semantic error.
- Raw Java String results remain physically nullable. Propagate physical null
  through if/default joins; reject raw unchecked then RHS and nonnull consumption
  unless explicitly narrowed. No null fences or null-to-empty conversion.
- Exists input is evaluated once. Preserve branch-local declaration mappings,
  nested/shadowed bindings and the frontend's else null view of the same snapshot.
- Earlier operand values must survive later expression-region evaluation:
  receiver, arguments left to right, then call; likewise arithmetic/templates.
  Do not hoist untaken branches or lazy &&/|| right operands.
- While-condition regions run on every test, including after continue. Preserve
  nearest-loop transfers, abrupt completion, M7 bounds/overflow and constructor
  argument order.
- Validate all supplied/unused/overridden bodies and constant untaken arms.
  Preserve syntax/checker/typed-admission barriers, located errors and whole-batch
  nonreplacing publication.

Keep reference-valued conditionals, optional numeric storage/defaulting, general
unions/condition lists, negated/type/nonempty conditions, switch/let/safe navigation,
generics/bridges, new state/property forms/initialization, wider interface graphs
and native/runtime imports excluded. No Suppliers/lambdas, shared scratch fields,
fake wrappers/descriptors or broad library imports. No permanent library ABI is
selected. Preserve JDK 25, standalone Gradle, ordinary classes/JARs, explicit
local dependencies and no sibling/CMR/JBoss/fork/remote-discovery requirement.

Do not adapt original library APIs or bodies to fit the subset. This milestone
demonstrates compiler prerequisites, with no promised complete original closure.
Resolve routine details and test failures autonomously. If a necessary change
would materially expand semantics, architecture beyond accepted sequencing,
dependency policy or scope, present concrete options before that expansion and
continue independent in-scope work where possible.

## Runnable implementation checkpoints

Follow spec 012 §6 and satisfy its entire §5 matrix:

1. Add ordered expression regions behind current syntax. Keep M11 runnable and
   pass existing effects/null/loop/interface controls before widening admission.
2. Add Boolean if expressions and scalar/text joins in all existing contexts.
   Establish positive execution and negative carrier coverage.
3. Add scoped text exists/defaulting/then and paired primitive then/else. Pass
   the exact canonical oracle and null/throwing/loop tests.
4. Finish batch rejection, maps, inventory, copied-distribution and regression
   gates, then prepare the independent review handoff.

Inspect originalSyntax, expr/scalar/consume/capture/view, Statement/Expr/Capture,
and expression/statement emission before changing them. Preserve unrelated
object graph/signature admission and CeylonJvmCompiler's input/publication
boundaries. Do not finish with disabled tests or semantic placeholders.

## Production acceptance

Create specs/experiments/012-conditional-expressions/production.py as a distinct
production runner. Preserve run.py, AdmissionProbe.java and ConditionalPrototype.java:
they intentionally measure M11 rejection and handwritten representation. After
implementation the baseline harness is not a passing production gate; use preserved
M11 inputs if replay is necessary. Never rewrite its historical rejection assertions
to claim M12 support.

Compile the exact two candidate files with the real compiler. Class-directory
and executable-JAR runs must match candidate.expected.txt: 26 lines, final newline,
only documented platform-newline normalization. Do not change the candidate/oracle
to accommodate faulty lowering. The Java prototype is not Fenix acceptance.

Implement all spec 012 §5 groups, including:

- All carrier/branch/context combinations, defaults returning null, warning
  preservation, snapshot/else-view/shadowing and inherited virtual dispatch.
- Explicit Java effect/null/throw controls, exact preceding traces and absence
  of later effects, short circuits, nested loops and continue reevaluation.
- Declaration-only/unused/always-overridden/untaken-arm/mixed-batch exclusions;
  same-file use before/after declaration; API fail-fast emitter/publication hooks;
  CLI exit 1, located stderr, empty stdout and no output/staging.
- Distinct parser, original-syntax, semantic and typed-admission evidence;
  exact source-map coordinates, not just filenames.
- Actual file/declaration/member permutations, beyond reversed operands:
  source validation sorts by source name.
- javap/jdeps, exact binary inventory (Program plus two candidate source types,
  no new helper/bridge/closure binaries), every binary collision, hostile names,
  explicit-dependency mutation/isolation, nonreplacement and publication races.

Use copied compiler/source inputs and fresh output paths. The canonical app uses
only java.base and requires no compiler JARs at runtime. Verify no build/runtime
sibling dependency; distinguish source/argv/hash checks from OS-enforced denial.
When old production regressions reject newly admitted forms, replace only those
assertions with execution controls and record replacements. Retain adjacent
exclusions and report fresh actual counts rather than historical totals.

## Final regression gates

Use focused tests during development, then run clean final gates from the root.
Confirm local JDK path and runner flags first. Commands below are instructions,
not already executed M12 validation; production.py applies after you create it.
Check each exit and stop to fix failures before continuing.

    $m12Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
    $env:JAVA_HOME = $m12Jdk
    & "$m12Jdk/bin/java.exe" -version
    .\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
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

M1/M2 checks and JVM/CLI behavior suites are part of clean check; inspect fresh
test reports for failures/skips. The old M5 investigation overlay is not a
production regression gate. Retain its implemented behavior through existing
JVM/CLI and interop tests. Preserve evidence needed across clean operations.

## Finish for independent review

Append dated M12 implementation evidence: exact commands, observed exits/oracles,
test and rejection counts, failure/correction history, maps/inventory, isolation,
evidence paths and limitations. Update README/docs/usage only for verified behavior.
Keep M1–M11 closed and mark M12 implemented/awaiting independent review only when
all acceptance obligations pass; otherwise state remaining work accurately.

Prepare specs/012-conditional-expressions-review-handoff.md with review seams,
coverage mapping, reproductions and evidence. Summarize implementation changes,
verification and risks; distinguish actual Fenix execution from baseline parsing,
semantic checks, source inspection and handwritten prototypes. Report no new
complete unchanged library closure unless one was actually demonstrated, which
this scope does not promise. Preserve earlier history and source provenance.

Do not claim independent review of your own implementation, close M12, stage
for commit or commit. Deliver the worktree and review instructions to the user.
