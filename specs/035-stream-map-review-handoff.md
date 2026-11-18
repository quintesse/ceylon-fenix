# M35 review handoff

Review the uncommitted candidate against closed M34
`db4b0c62a6be31f2e3632c65b0e02a1f1055aa9f` and the expanded approved
[spec 035](035-stream-map.md). The [implementation record](../docs/history/milestone-35-stream-map.md)
records the user's expansion to both original length defaults and the measured
verification. Use the independent review workflow before closure.

## Implementation seams

- `VerifiedStreamUnit` preserves the whole original pin. Map checks the original
  `Iterable<Result,Absent>` result, owner Element input and callback/loop binding
  within one unguarded comprehension over `this`. The two length bounds are
  checked default block methods with one required Integer and Boolean result.
- `ScalarLowering.selectStreams` keeps fold, filter, map and both length defaults
  demand-selected through checked identities and actual refinement roots.
  The private protocol result carrier is common. Exact application checks and
  recursive callable logical signatures preserve source types before adaptation.
- The projection member contract requires one invariant implicit-bound variable,
  its exact Iterable result and one required unary callback with that result.
  Source user owners must be nongeneric with closed input E and Absent=Null.
  Original map alone uses its checked owner Element and Absent. The existing lazy
  producer retains the owner and callback until their evaluation stages.
- Numeric recovery in `boundary` registers the existing carrier before an
  erased-to-numeric or variable-to-numeric cast. The packaged empty Integer
  source regression exposes missing registration without another user of the box.
- Length defaults use the original prefix/postfix increment, structural loop and
  early-return lowering. They share no new runtime entry point with map.

## Acceptance evidence

| Concern | Evidence |
| --- | --- |
| Pinned trust and shape | `StreamProtocolTest` checks fresh checked identities, thirteen Iterable owners including the interface/formal, original source lines, and missing/changed/swapped pins. A detached result grants no trust. |
| Real bodies and independent demand | `StreamCompilerTest` checks eleven original defaults, one map method, distinct filter/map producers, opaque map output and source maps. Its M34-only control selects filter/fold while same-named source methods add no new trust. The isolated packaged CLI control selects map and longerThan while omitting shorterThan, filter and fold. |
| Projection timing and values | The shared `programs/streams` fixture checks factory order, laziness, fresh and shared cursors, repeated/past-exhaustion pulls, empty input, nullable String/source references, identity, duplicates and numeric/Boolean transport. It composes map/filter in both orders, chains element types and folds a mapped result. |
| Dispatch and callable signatures | The fixture checks inferred/explicit direct calls, retained mapper stored/passed/returned/captured, override dispatch through concrete and interface views, exact formal/value-parameter and alpha-renamed source projection, and a source default. JVM rejections exercise widened results/retained callable results, stored callback variance, open references and unsupported result shapes before emission. |
| Length semantics | The fixture traces negative/zero fast paths, equality, null, Finished and virtual direct/retained calls. The JVM failure family exercises receiver/bound/iterator/next exceptions for each length, factory/iterator/next/callback exceptions for map, and bounded pulls from infinite producers. |
| Publication and packaging | The isolated CLI case source-launches the real distributed compiler and verifies class/JAR output under `java.base`, module dependencies, source attribution, status 1 and no output for semantic/unsupported cases, status 2 with the exact existing file inventory/bytes, and status 3 for pin failures. |

Validate candidate identity from `build/m35-validation-round2/candidate-summary.json`,
`candidate-files.json` and `inputs-before.json`. The completion command/thaw
audit, copied module XML, full test IDs, original/native byte-retention evidence,
and focused results are in the same directory. The review may reuse matching
full-suite evidence and probe focused risks such as alpha-renamed actuals,
adapter recovery or exact logical result transport. Independent round 2
[approved the candidate](../docs/history/milestone-35-stream-map.md#2026-11-18-independent-review-round-2-approved).
The user authorized closure on 2026-11-18, and closure matched the reviewed
inputs. [Milestone closure](../docs/history/milestone-35-stream-map.md#2026-11-18-milestone-closure)

## Round 1 findings and round 2 checks

Round 1 returned CHANGES REQUIRED. Its manifest and timed validation remain
under `build/m35-validation/` and its probes under `build/m35-review-round-1/`.
Review the fixes in `ScalarLowering.let`, inline lambda signature lowering and
the indirect nullable projection call path. `let` checks the initializer's
checked stream application before erasure. A required inline mapper can use
the checked nullable result of a direct or retained projection while still
checking its own exact input signature. The shared fixture checks String?/Item?
null-only expression and block mappers in both invocation forms, non-null
retained results and exact `let` transport. JVM rejections guard stored
callbacks, widened inputs and standalone Null signatures. The packaged CLI
checks that a widened `let` rejects with located status 1 and no publication.
