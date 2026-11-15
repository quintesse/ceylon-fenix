# M19 production coverage ledger

This ledger maps accepted spec 019 to production code and repeatable assertions.
The planning fixtures, exact output and `investigate.py` remain unchanged. The
prototype overlay supplies no production credit. M19 broadens three existing
original bodies; it adds zero complete original files or bodies.

## Implementation and checkpoint assertions

| Contract | Production seam | Executed assertion owner |
| --- | --- | --- |
| Current language String identity, aliases, recursive applications, homonymous source class | `ScalarLowering.validateGenericArgument`, `scalar`, `closed` | `GenericReferenceCompilerTest`; M19 `string-identity-types`, `nested-text`, negative projection matrix |
| Constructors, stored values, getters, direct/bound producer methods and result-only bridge | `consumeArguments`, `property`, `adapt`, `reference` | M19 unchanged transport fixture; `transport-bytecode.txt`; JUnit String box migrations |
| Same String reference in Object slots and concrete recovery | `consume`, `boundary`; existing emitter cast operation | M19 `StringIdentity.java` probe (empty/equal-but-distinct/supplementary values), canonical and transport bytecode |
| Generic forwarding, nested callable input/result conversion, independent final captures | Existing exact logical callable signatures and recursive `boundary` | `GenericCallableCompilerTest`; M19 `nested-text`, canonical saved text and `text-and-reference` |
| Physical non-null before direct/constructor/member/callback/capture crossings | `consume` non-null check before erased consumption; `boundary` non-null check before erased cast; existing nullable capture guard | `NullableTextCompilerTest`; M19 `TextProof.java` directory/JAR cases and `null-cli-*` cases |
| Null/present/empty snapshots, effects once, retained snapshots after source mutation | Existing M6 provenance, exists views and M12 regions | M19 `snapshot-*`; nullable JUnit and full M6 gate |
| Exact substituted agreement including projections in both predicate slots | Existing `closed`/signature identity, semantic refinement checks | M19 both-slot String projection matrix; full M16/M18 guards; unaffected generic-member/function-value and opaque-body exclusions |
| Original declaration identity, parser pins, intact annotations and original callback bindings | Unchanged bootstrap/verified-origin selection | M19 `ProductionProof.java`, `resources.json`, canonical inventories and all corrupt/forged/mixed-origin cases |
| Original factory → stage → captured callback; one body per original across String/reference actuals | Existing ordinary call/capture/lazy Boolean lowering | M19 canonical and `mixed-text-reference` source maps/bytecode, String throwing frames at not 17 and and/or 19, factory/argument/left/right abrupt-completion traces |
| Exact canonical API/CLI output in classes and executable JARs, prepared dependency route | Public `compile`, `checkPrepared`, source-launch `compile.java` | M19 CLI canonical, two instrumented API invocations, public API, explicit directory/JAR prepared API and CLI launches; complete 20-line oracle, final newline, empty stderr, exit 0 and java.base |
| Whole-batch admission, source/declaration/package permutations and no publication on failure | Existing compiler admission and output publication boundaries | M19 six-layout API negative matrix, CLI negative matrix, four valid physical layouts, existing-output byte hashes |
| All actual emitted binary names collide with explicit dependency dirs/JARs | Existing generated-name admission | M19 canonical binary inventory drives collision matrix including helper interfaces |
| Dependency/processor/distribution isolation | Unchanged explicit dependency inputs, copied compiler/launchers and empty homes | M19 resources/corruption checks; predecessor matrices; verify-jvm and verify-java-interop |

## Historical old-to-new mapping

Historical default contracts remain available. Only explicit `--m19-contract`
migrates the following IDs. Each success compiles the same former negative,
keeps its dormant placement, and launches the intended valid entry. These
successes do not claim the dormant expression executed. Checkpoint 1 and the
canonical caller separately execute the newly admitted transport and bodies.

| Gate / old IDs | Success API / CLI per ID | Adjacent replacement IDs and intended rejection |
| --- | --- | --- |
| M8 `negative-0` | 0 / 1; unchanged valid entry prints `ready` | `negative-0-replacement`: both sites become `Box<String?>`; original mixed-batch rejection path retained |
| M9 `generic-interface` (production-discovered addendum) | 8 / 8; four original layouts × two orders, empty entry output | `generic-interface-optional-*`: both I actual sites become String?; eight frontend-valid API and eight CLI rejections; fail-fast hooks/location/type checks retained. Generic member calls unchanged |
| M13 `string-actual` | 2 / 1; empty output | `string-actual-replacement`: required field retained, optional Box actual and null text; frontend-valid generic-domain rejection |
| M16 `string-actual`, `string-actual-untaken` | 6 / 3; ordinary plus physical layouts 4/5, empty output | Each ID + `-replacement`: `f<String?>(null)` in same dormant position; generic function reference exclusion stays unchanged |
| M17 `string`, `string-untaken` (also `--m18-contract`) | 6 / 1; existing genuine not entry prints `false` | Each ID + `-replacement`: exact `Boolean(String)` callback, unchecked prepared Java text in second list; physical-null rejection. Four existing M18 success migrations and four Integer replacements retained |
| M18 `and-domain-String`, `or-domain-String`, both `-untaken` | 6 / 1; genuine not entry prints `false`, selected pair maps to line 19 | Each ID + `-replacement`: exact callbacks on `Box<Integer>` in same dormant position; recursive generic-domain rejection |
| Ordinary JUnit String-only Box negatives in three classes | Separate success in each class plus existing negative batch | Optional Box replaces the one rejected String-only element; batch hooks and remaining cases retained |
| Ordinary JUnit executing `not<String>` | Separate success prints `false` | Existing optional signature, Integer and Boolean neighbors remain; batch hooks retained |

M13/M16/M17/M18 use `MigrationProof.java` and `migration.py`; each run records
per-ID/polarity/layout results in `m19-migrations/ledger.json` and its API summary.
M8 records its inline mapping in `m19-ledger.json`. M9 uses `M9MigrationProof.java`,
retains the original admission probe hooks and records its four-variant/two-order
mapping in `m19-ledger.json` plus per-layout stdout/logs. Frontend validity,
located UNSUPPORTED diagnostics, intended boundary, absent artifacts, no
emitter/publication calls and absent output are required for replacements. M8
retains its original CLI classification/location checks. All remaining predecessor
assertions stay active; no earlier semantic error substitutes for an intended
frontend-valid backend rejection.

## Harness correction evidence

[History §19.6](../docs/history/milestone-19-string-transport.md#196-acceptance-harness-corrections-and-re-review-candidate-2026-11-15)
records the corrected 607-input candidate and fresh complete mapped M13/M16/M17/M18
gates. Actual compiler hooks verify 88 ordinary / 12 prepared migrated API compiles;
all 26 migrated CLI command arrays verify historical operands and dependencies.
Disposable inventory controls verify added, removed and modified source/JAR paths.
The production JARs and all other selected inputs match the earlier record below;
broader evidence is explicitly reused by hash. M19 awaits independent re-review.

## Earlier frozen candidate evidence

All three checkpoints and all **18 accepted gates passed**. The final evidence
is [resume-20261115-102633-ba574aa3](../build/final-m19/resume-20261115-102633-ba574aa3/summary.json),
with [exact commands, exits and timings](../build/final-m19/resume-20261115-102633-ba574aa3/gates.json),
[606 input hashes](../build/final-m19/resume-20261115-102633-ba574aa3/inputs.json),
[staged JAR hashes](../build/final-m19/resume-20261115-102633-ba574aa3/staged.json),
[fresh JUnit counts/XML](../build/final-m19/resume-20261115-102633-ba574aa3/junit-summary.json),
and the [per-ID migration rollup](../build/final-m19/resume-20261115-102633-ba574aa3/migration-rollup.json).
The input-manifest SHA-256 is
`881d2d1a13c74818f26b47539d404ab7533a88cf668f0ed77d9db7752430b11c`.

Evidence reuse is explicit. Gates 1–8 ran freshly under the parent 605-input
freeze. The complete M9 gate discovered the omitted String-only interface case.
Its correction changed three harness/dispatch files and added one helper; every
other input and all five staged JARs had to remain identical. See the
[exact delta](../build/final-m19/resume-20261115-102633-ba574aa3/frozen-input-delta.json).
The unchanged-input passing logs and XML for gates 1–8 are retained with origin
metadata; corrected gates 9–18 ran freshly/sequentially. This is not described as
an unchanged all-harness-file freeze. Accepted planning documents and exact
fixtures remain preserved; no production/library/build input changed after the
original freeze. The complete current `final_candidate.py` reruns all 18 gates
from scratch with the M9 addendum included.

The clean gate executed all 25 tasks and **311 ordinary JUnit tests** with zero
failures/errors/skips. Complete M11 added **280 fresh matrix cases** and 66
retained external commands. Complete M19 passed **404 commands**, **444 logical
API rejection batches**, **40 physical-null API rejections** and **24 null CLI
rejections**. Five primary API variants and three primary CLI variants each
matched the unchanged 20-line oracle from classes and executable JARs. Normal
and prepared dependency routes, original-body attribution, String cast/bridge
bytecode, value identity, snapshots, source-reference controls, collisions and
nonpublication all passed. The M19 production evidence is
[20261115-034012-83afe2a0](../build/acceptance-string-transport/20261115-034012-83afe2a0/summary.json).

M19-only historical mappings total **58 API/22 CLI successes** and the same
counts of distinct adjacent rejections. M17's earlier M18 migrations remain
additional and unchanged. M9's data-transport addendum does not admit generic
members. Detailed commands, counts, timings, failures and preservation/verification
limits are in [history §19.4](../docs/history/milestone-19-string-transport.md#194-frozen-production-validation-and-independent-review-candidate-2026-11-15).
The [reviewer handoff](019-string-transport-review-handoff.md) identifies the
changed seams and independent probes. The candidate is uncommitted and M19
remains open for review; closure and commit require a separate decision.
