# 007: bounded integer-literal range loops and break/continue

Status: **closed after independent review** on 2026-10-31; see PLAN §7.5.
Implementation was approved by the user on 2026-10-31. Baseline verified clean:
`0b441cdcab8acabc83a21dd1a8d7800c055e1c3f`. Milestones 1–6 are closed;
PLAN §6.3 supersedes historical M6 status statements.

## Executable contract

Add `break;` and `continue;` to Boolean while, positive-exists while and direct
`for (i in first..last)` loops, including nested combinations. Transfers target
the nearest enclosing source loop. Ranges are inclusive, ascending, descending
or singleton. One immutable value iterator is scoped to its body by declaration
identity. It must be inferred Integer or explicitly the real bootstrap Integer
(including imported aliases); Object and other broader carriers are unsupported.
Require genuine Range<Integer>, endpoint Integer and iterator Integer models.

Endpoints are integer literals, optionally grouped, with at most one unary + or
- each. The whole range may be grouped. References, calls, arithmetic and other
constant expressions are excluded. Preserve existing normalization, decimal
limits, hex/binary interpretation and immediate-negative-minimum validation;
grouping must not bypass literal validation. After that validation use BigInteger
to require `abs(last-first) <= Long.MAX_VALUE`. This bounds distance, not iteration
count or execution time. Never exhaust enormous spans in validation.

Normal completion and continue advance once, and the last endpoint terminates
without advancing beyond it. Break, return and throw bypass advancement. Boolean
while continue reevaluates its predicate once; exists while continue reevaluates
its initializer once, including the final null test on normal termination. Break
prevents another test/read. Preserve nullable snapshots, synthetic else bindings,
GuardedVariable post-guard identities, single evaluation, source order, short
circuiting and ordinary JVM abrupt completion. No catches, retries or null fences.

The bound deliberately avoids choosing new extreme-span exception semantics:
legacy revision `060c4faecbcf0f334565832354683b4bb1d31e2c` uses
Integer.offset(last, first) for optimized iteration and offset(current, last) in
Span.iterator; overflow directions differ. Do not broaden the bound.

## Boundaries and diagnostics

No dynamic bounds, executable stored/passed/returned ranges, general Iterable,
collections, tuples, Character spans, segments, .by(), destructuring, loop-else,
labels or closures. No broader nullable syntax, conditions, assertions, annotation
interpretation, runtime, Java/JDK access, dependency discovery, ABI or packaging
policy changes. Ordinary checking remains broader than executable admission.

Retain frontend semantic errors for invalid transfers, immutable assignment,
scope, unreachable code and missing returns. Unsupported forms, endpoint shapes,
distances and iterator carriers receive located UNSUPPORTED diagnostics (exit 1)
before javac/publication. Individual literal overflow remains CODEGEN. Missing
semantic data after successful checking remains internal failure.

Preserve syntax-before-semantics and whole-batch typed admission before emission,
source maps, canonical type registration, generated-name isolation, explicit
roots/fingerprints, javac isolation and nonreplacing publication. No public API,
CLI option, dependency kind, interop descriptor, imported analyzer, grammar,
bootstrap or Java-model change is expected. JDK 25 remains the minimum.

## Acceptance and completion

The exact application in `experiments/007-bounded-loops/candidate.ceylon` uses
demo.Records.read for IDs 1–6, skipping empty/null reads and breaking on STOP.
The ordinary unannotated final Java façade counts every read, returns alpha,
empty, beta, null, STOP for 1–5 and throws for 6. write appends UTF-8 plus LF to
report.txt and handles checked I/O. Exact stdout is `written: 2\nreads: 5\n`;
exact report bytes are `1:alpha\n3:beta\n`. Checking/compilation perform no effects.
Use copied distributions, directory/JAR dependencies, separate runtime roots and
application JAR packaging; bundle no compiler/dependency/runtime classes.

Validate signs/grouping/radices, MIN/MAX adjacency/final continue, exact MAX
distance with early exit, larger-distance rejection, all excluded neighboring
forms including unused declarations, nested targets, aliases, scope, returns,
nullable guards/snapshots, read counts, evaluation order and throwing calls.
Retain existing isolation/publication/source-map regressions. Replace only
explicitly superseded exclusions with positives and neighboring negatives.

Run focused tests, then clean offline check/prepareCompiler, interop acceptance,
006 nullable-text acceptance and scripts/verify-loops.ps1. Record actual commands,
counts, intermediate failures and limits in PLAN. Update README only after
verification. Completion leaves independent review and closure explicitly pending.

## Implementation evidence

The three scalar backend classes implement identity-targeted transfers and typed
literal spans. The original syntax gate restricts ranges to direct loop inputs;
typed admission checks actual models, literal shapes and BigInteger distance.
The emitter uses labeled loops, private cursors and final iteration bindings.
Nullable guards and frontend flow analysis remain unchanged. No grammar, imported
analyzer, bootstrap, model, public API, dependency or publication changes were
needed; no legacy sources were imported.

Clean offline regeneration/check/prepareCompiler passed 200 tests with zero
failures/errors/skips on Windows/Temurin JDK 25. The new production acceptance
passed 35 processes, including exact stdout/report, both dependency formats,
application JARs, missing runtime roots, source maps and rejection without
publication. PLAN §7 records commands, focused fixture/runner corrections,
additional existing acceptance results and evidence paths. These implementation
results do not constitute independent review or milestone closure.
