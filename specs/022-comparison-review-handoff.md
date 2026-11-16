# M22 independent review handoff

Review against [accepted spec 022](022-comparison.md). The user approved its
complete scope and requested implementation then independent review/fixes,
stopping before closure or commit. Baseline is
`e0122ba310ddde796bbc2e74b37d835a4c3cb23e`; candidate is the shared uncommitted
working tree. Current phase: closed after independent review round 2 and explicit user closure authorization.

Implementation and focused evidence are in the [M22 record](../docs/history/milestone-22-comparison.md).
The pre-fix candidate 2 has 624 non-Markdown inputs. Its exact before/after manifest is
`build/m22-validation/inputs-before.json` / `inputs-after.json`, SHA-256
`3bcdd84e1d71e99f644294eb816ad95ddff43dc1f899751d0a3111db71c68aeb`.
The manifest includes additions/deletions relative to baseline: one capability
source and two CLI fixtures added, no deletions. A final all-file (including docs)
inventory is in `build/m22-validation/candidate-files.json`.

Final clean offline completion passed **322 fresh tests in 565.35895 s**, exit 0,
zero failures/errors/skips, 34.64105 s below 600; CLI 38/JVM 177/typechecker 107.
Command: `.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
JDK Temurin 25.0.4.1+1-LTS, Windows/ESPERANZA, wrapper 9.2.1, default deadlines
and two configured JVM workers. All participating tasks executed freshly and
26 actionable tasks executed. Reuse this completion evidence for identical inputs.

The first candidate passed all 322 tests but took **607.5361818 s** and did not
meet the timing requirement. It is preserved in `attempt-1/`. Candidate 2 changes
only the new M22 test driver's ten valid unsupported shapes: they now share one
checked batch in distinct packages, with a separate exact source/line/positive
column/specific-message assertion for every input. Thus accepting or masking any
shape fails its own assertion. All declaration strings, existing negative
families, frontend-invalid cases, print guard and no-publication checks remain.
That case fell from 22.962 to 6.843 full-run testcase seconds. Other timings also
varied; no repeatability or exclusive-causation claim is made for the complete
42.1772318-second improvement. Review the independent per-source assertions.

Evidence: `attempt-1/`, `attempt-2/`, root wrapper logs/JSON/counts/manifests,
XML reports, first-run cost comparison, `preservation.json` and `oracle/` under
ignored `build/m22-validation/`. The exact original class/JAR oracle and java.base
checks ran within the timed suite and were additionally archived with staged-CLI
commands/streams, generated Java, source map, mapped original lines and javap.
All six executable original resources equal upstream and staged-JAR bytes;
source/native adaptations are zero. Those statements describe candidate 2 before round 1. The test-only fix and current
validation below supersede its test-input identity. Production/build/fixtures remain
byte-identical to that clean completion.

## Review seams

- Semantic VerifiedComparisonUnit: byte pin before parse, exact original
  declarations/cases/anonymous classes, inherited String parameter, formal and
  actual property/refinement identity, original return targets and metadata
  declaration identities; ordinary/prepared checking and public detachment.
- ScalarLowering: whole-unit selection by genuine type/value/named-import use,
  aliases and no-use, metadata owner locality and escaped colliding user paths.
  Reusable enum admission has independent optional String state and exact-base
  formal; parameters/literals/formal implementations are checked before emission,
  including unused declarations. Existing M21 empty-base/string behavior remains.
- ScalarIr.ObjectType/ExpressionRegions/JavaEmitter: typed literal and location,
  final base field/concrete getter, virtual exact-base slot, private super call,
  unchanged private holders. No case getter executes during initialization;
  reciprocal getter reads initialize siblings only when invoked.
- Tests: ReferenceObjectCompilerTest (original IR/source-map/javap/concurrency,
  Direction evaluation, shape boundaries, selection/trust), GenericReferenceCompilerTest
  (original generic transport), OriginalAndOrTest (checker identities/pins), and
  CompileCommandTest (real relocated CLI, exact class/JAR output, java.base,
  transactional outputs). Existing M21 isolation tests cover applications/loaders.

Review specific uncovered risks rather than repeating identical full-suite
inputs. Check literal decoding, direct/inferred/base/generic receiver agreement,
getter execution versus initialization, preserved partial-string-base rejection,
new source additions/deletions in the manifest, and owner-specific metadata.
The candidate makes no library source/API/native adaptation and establishes no
public binary ABI or broader library linker.

## Round 1 verdict · 2026-11-16

**CHANGES REQUIRED**, P2. Bound the new concurrent opposite-case test through both initial
reads, reciprocal getter calls and failure cleanup. Its current try-with-resources fixed pool
blocks indefinitely during cleanup if either case deadlocks during initialization. A timed
child reproducer confirmed this on the development JDK. Preserve the successful assertions,
verify a deliberately deadlocking fixture fails within a deadline, and return the changed
candidate with affected validation and updated input identity for round 2.
The [full review](../docs/history/milestone-22-comparison.md#2026-11-16-independent-review-round-1)
records verified source pins, evidence identity and three independent CLI compile probes.
The milestone is open and awaits the implementor fix.

## Round 2 candidate · P2 fix validated 2026-11-16

Map the sole round-1 P2 to ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit
and new test-only BoundedConcurrency. The whole fresh-loader/read/getter/assertion/
loader-close exercise is inside a ten-second daemon coordinator. Participant pools
are daemon; cancellation and shutdownNow never await task termination. All success
assertions are preserved. The deliberate two-class initialization cycle runs only
in a child using the same helper, which exited naturally 1 with TimeoutException
in 1.0643599 seconds under a four-second external watchdog, without System.exit.
A permanent regression bounds both that watchdog and failure cleanup.

Fresh unfiltered completion:
`.\gradlew.bat test --rerun --offline --no-build-cache --console=plain`
passed **323 tests in 557.8027053 seconds**, exit 0, no failures/errors/skips;
CLI 38/JVM 178/typechecker 107, 42.1972947-second budget margin. This is the
appropriate default completion command for the substantive test-only change.
All three test tasks executed freshly. All 322 previous testcase identifiers
remain, plus one bounded-cycle test. Focused success/failure checks and task
discovery also passed. The production clean 565.35895-second evidence remains
applicable to unchanged production/build/fixtures; current tests have fresh full
evidence. No source/test inputs changed afterward.

Current **625-input** manifest is `build/m22-validation/review-fix-1/inputs-before.json`
and identical inputs-after.json, SHA-256
`ee0f934c69698c4217b4c29e066d14d3f622414e3db7cbd7c1889f5daa2a3ec1`.
The reviewed production candidate delta is only ReferenceObjectCompilerTest.java
modified and BoundedConcurrency.java added; no deletions. Baseline inventory adds
four inputs (the capability, two CLI fixtures and concurrency helper), no deletions.
The new full inventory including docs is review-fix-1/candidate-files.json.
See that folder's delta-from-reviewed.json, test-identifier-delta.json, focused.xml,
discovery.log, cycle-probe.json, full completion/counts and archived XML. Reuse
matching evidence and probe the fix's failure/cleanup boundary for round 2.
The milestone stays open; no closure or commit.

## Round 2 verdict · 2026-11-16

**APPROVED.** The reviewer verified the full timeout and cleanup boundary and
independently observed the deliberate-cycle JVM exit naturally in 1.078 s with the
expected failure. The 625 frozen inputs match the validated candidate. The fresh
323-test suite passed in 557.8027053 s. All round 1 findings are resolved.
[Round 2 review evidence](../docs/history/milestone-22-comparison.md#2026-11-16-independent-review-round-2).

**Awaiting user closure.** The milestone remains open in the uncommitted working tree.

## Closure · 2026-11-16

The user explicitly requested "close and commit" after round 2 approval. The
747-file post-verdict reviewed inventory and all 625 validated input hashes,
including additions/deletions, matched exactly before closure documentation.
The milestone is closed within spec 022. The matching 323-test/557.8027053-second
full validation and unchanged-production clean evidence are reused; no code,
build, test or fixture changed for closure. See the
[closure record](../docs/history/milestone-22-comparison.md#2026-11-16-milestone-closure)
for authorization, exact input identity and verification evidence. Earlier open
phase statements in this handoff are historical.
