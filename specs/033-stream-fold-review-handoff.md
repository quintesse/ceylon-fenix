# M33 independent review handoff

**Closed 2026-11-17** after independent round-1 APPROVED and explicit user “close and commit” authorization. See [closure](../docs/history/milestone-33-stream-fold.md#2026-11-17-milestone-closure).

User-approved scope: [spec 033](033-stream-fold.md), approved 2026-11-17 by
“Approve proposed M33”. Baseline `c1a2031dba1b73c5a9c31c5d570ca6761b50ddf0`.
Read [implementation handoff](033-stream-fold-implementation-handoff.md),
[history](../docs/history/milestone-33-stream-fold.md) and
[feedback policy](../docs/usage/development-feedback.md). Closure and commit are explicitly
authorized. Current phase: closed after independent round-1 approval and explicit user authorization.

## Candidate identity

Final frozen production/build/test/fixture/license inputs are
`build/m33-validation/inputs-before.json`: 482 paths, SHA-256
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`.
`inputs-after.json` must match it including added/deleted paths. The complete
candidate (including final evidence Markdown) is identified by
`build/m33-validation/candidate-files.json` and `review-state.json`; those
ignored files avoid self-referential tracked hashes. The coordinator receives
the complete manifest hash separately. `candidate.patch` includes untracked
M33 Markdown as well as tracked edits. Review the actual diff against baseline.

## What changed

`VerifiedStreamUnit` verifies fold's genuine method-owned Result identity,
initial value, binary callback Element/Result identities and original for body
under the existing whole-resource pin. It retains all unselected checked APIs.
`ScalarLowering` adds bounded structural generic-member admission, closed result
validation through the existing element domain, separate canonical method
variables, alpha-substitution for actual refinement, closed bound references,
and exact typed callable adapters over the existing erased virtual slot.
The original fold is demand-selected; M32-only programs retain six defaults.

Original fold's mutable accumulator/for/callback/return body remains untouched.
The combined stream fixture uses many E/R applications with one emitted original
fold implementation, adds exact maps and scalar/null/identity/retention witnesses,
and is reused by the real isolated CLI classes/JAR family. No Ceylon stream,
native implementation, build dependency, module or public library API changed.

Inline lambdas at bounded direct member calls are constructed with exact logical
input positions and expected result. This is required by the approved
String?-result oracle, whose lambda expression returns String. The existing
stored-callable signature agreement remains exact; an explicit stored mismatch
is rejected. Inspect this local contextual construction and nested callable
substitution closely; no general callable variance conversion is intended.

## Evidence and review focus

Focused final runs: StreamCompilerTest 13 tests (27 s), StreamProtocolTest 2
(5 s), isolatedSourceStreamsClassesJarAndTransactionalFailures 1 (15 s), all
exit 0. The earlier Stream/GenericReference run reached 50 tests with only the
new location assertion failing; subsequent focused fixes are recorded in history.
These are editing evidence, not full completion. Full command, timing, counts,
XML test IDs/retention and frozen-input comparison follow in the history and
`build/m33-validation/`.

Probe risks independently while reusing matching full completion evidence:
method Result vs owner Element identity; alpha-renamed default/actual dispatch;
retained receiver single evaluation and exact closed full callable identity;
nullable and primitive recovery without coercion; exact Boolean/singleton domain;
unsupported unused members/bounds/forwarding/open refs; original-body demand,
map coverage and single implementation across distinct E/R; and iterator/callback
failure without extra next. Original declaration map starts at documentation
line 496; actual loop/callback maps are 528/529, return 531.

The explicit effects test demonstrates receiver/initial/callback-expression
creation, iterator and next/callback order for empty/one/three elements; retained
callable parameter/return/local/capture reuse; the shared fixture demonstrates
Integer beyond 2^53/wrapping, Float -0/NaN, Byte255/Booleanfalse, E/R independence,
nullable accumulator transitions and empty identity. The failure family reuses
Java exception type/message/cause probes for fold and prior each behavior.
No prefetch/cap/new traversal implementation is introduced.

Source credit is one additional original body, zero complete or selected-file
additions: 45/27/five on successful validation, with Binary's default separately
counted. Iterator and Category add zero executable credit. All 200 streams and
115 native descriptors (110 unchanged/five adapted) retain their existing
provenance. Generic owners, reduce and other unselected defaults, wider results,
reification and reusable public ABI remain outside scope.


The first clean result passed 381 tests in 554.8566323 s, but is superseded after
a callback spelling correction; see history and `initial-candidate/`. Required
callbacks are admitted by full checked Callable type, including inline functional
and explicit Callable-valued parameter spellings. Mixed-spelling alpha-renamed
actuals are compared by full substituted parameter types. Unary/binary positives
and malformed tuple negatives extend the existing ordinary-member family.
The final frozen manifest at the top identifies the corrected candidate. Initial
evidence is historical; the new completion evidence is required for this input.


## Final completion evidence

Final **542.0012243 s**, exit 0, 381 fresh tests (40 CLI / 232 JVM / 109 checker),
zero failures/errors/skips; all 27 actionable tasks executed and all 377 baseline
IDs retained. UTC 2026-11-17T20:21:49.7209546Z–2026-11-17T20:30:51.7421731Z. Same Windows/JDK25/Gradle9.2.1
and worker/deadline configuration. All 482 input hashes/path inventories match
before/after, final manifest SHA-256 `dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`.

`build/m33-validation/` contains final completion/log/counts, copied XML and full
test IDs/delta, input manifests, source/native/packaged retention, exact spelling
probe, `original-body-inspection.json` and supplemental retained product replay.
The retained generated Program.java at Java line 706 has exactly one erased
`$b4` fold definition with original accumulator/iterator/next/callback/return;
source maps include declaration 496 and loop/callback 528/529. Classes and runnable
JAR produce the fixture's exact 44 lines under java.base, with jdeps java.base.
Copied compiler JAR hashes match final staging. All 200 streams equal upstream,
HEAD and staged JARs; all 115 descriptors retain 110 unchanged/five adapted bodies.

The complete candidate manifest and its hash in `review-state.json` identify the
final evidence documents plus unchanged frozen implementation inputs; the
coordinator receives the manifest hash separately. The first 554.8566323-second
result is historical under `initial-candidate/`; it is not reused for changed
inputs. No known outstanding implementation finding; independent verification
is pending. No closure/commit authorization.

## Independent review outcome — 2026-11-17

Round 1 of 3: **APPROVED, no actionable findings; awaiting user closure**.
See the dated independent review in
[history](../docs/history/milestone-33-stream-fold.md#2026-11-17-independent-review--round-1-of-3).
All 830 candidate hashes/path identities and 482 frozen inputs were verified
before review Markdown amendments. Matching 381-test completion evidence was
reused, with independent CLI domain/refinement/variance probes and packaged
source/generated-body inspection. Production/build/test/fixture inputs remain
identical. No closure or commit is authorized.
