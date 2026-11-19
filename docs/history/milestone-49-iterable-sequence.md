# M49 — inherited Iterable sequence

## 2026-11-19 implementation

M49 starts at closed M48 `dd16d471503f002755e42dd91e4e22e37334b5c5`
within the [approved sequence batch](../../specs/jvm-sequence-next-batch.md#m49--run-the-unchanged-iterablesequence-body).
The verifier selects the unchanged checked `Iterable.sequence()`
method and validates its constructor, branch, assertion and return sites.
The original method materializes `Array(this)` once and branches on the
stored length. The assertion checks the receiver's actual absence mode
and binds the canonical object from `[]`. The nonempty branch builds
ArraySequence over that freshly materialized Array.

The root method, original Sequence and Empty refinements, native Array
override and admitted exact source refinements share a virtual slot.
Closed direct and retained calls carry whether their receiver's applied
Element type admits the null value. That fact is preserved in the
backing Array for later first, last and reduce assertions and is separate
from the producer's run-time absence mode. The same-element transport
accepts equivalent checked singleton-null element shapes. The checked
Sequential member view also resolves intermediate refinements to the
existing slots, including `Collection.empty` on a possibly-empty
sequence. No Collection body was added.

The shared oracle checks one iterator acquisition and three pulls for
two elements, plus two replays with the complete source trace preceding
them. It checks both result shapes through forwarding, getter and
callable transport, exact nonempty consumption, a nullable singleton,
an inferred null element, receiver capture and a source refinement.
The JVM identity probe checks that genuine empty materialization returns
the same owner as `[]` and that resequencing either result through a
widened alias returns the same object. Embedded and linked processes
execute the original assertion on malformed nonempty input. The failure
fixture verifies propagation after a payload, and rejection cases cover
the distinct top-level function and the nonempty result requirement.
[Source and native provenance](../../IMPORTS.md#m49-original-iterablesequence)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused run exited 0 in 1 minute 9 seconds. It reused the eight
passing checker results from the preceding run and executed 15 JVM and two
CLI tests. Two predecessor cases now exercise incompatible direct and
retained result transport, since exact `sequence` calls succeed. The first
assertion probe remains on a separate source so the new sequence and
size supports do not alter its compiler dependency check.

The relocated CLI also compiled and ran the approved freeze/replay example
and a source-refinement/bound-call probe in `build/m49/`. The widened
malformed producer printed one iterator acquisition and one pull before the
original Ceylon assertion. A Git blob comparison matched the unchanged
bundled `Iterable.ceylon` to upstream `c7384fb54533d990e18bf797639e3d51556f03b2`.
The build and runtime continue to use checked-in resources and explicit
local inputs.

## 2026-11-19 frozen candidate and completion

The offline wrapper exited 0 in 430.2030595 seconds. All three test
tasks ran freshly and passed 399 tests with zero failures, errors or
skips. The 500 frozen code, build and fixture inputs matched before
and after. Manifest SHA-256
`341c343bb402ce73a85e5316de25748f21d5f5fb315fd7f158ba1387732ad617`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-19-m49-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 500 frozen inputs, the 399 fresh
passes and the original upstream Iterable blob
`c7384fb54533d990e18bf797639e3d51556f03b2`. Additional CLI probes
verified one receiver capture and a fresh eager drain per retained
invocation, exact nullable and possibly-empty overrides, optional
reference and null-only payloads, implicit calls and original source
mapping. Retained reverse search dispatched correctly on an inherited
snapshot and an older producer through fields and forwarders. The
original malformed-nonempty assertion survived widened lazy map and
retained capture. The native-only M48 route preserved demand-driven
selection. Review artifacts are under `build/m49/review-*/`.

## 2026-11-19 milestone and batch closure

The approved M47–M49 batch authorizes each local commit after independent
approval. Closure matched all 500 working-tree files and staged blobs to
the reviewed manifest. The verification record is
`build/m49/closure/verification.json`.

The batch established eager stream-to-Array materialization, canonical
empty ownership, a shallow native Array snapshot and the unchanged
inherited Iterable sequence method. It added 39 original member bodies
and the ArraySequence initializer. The native adaptations are recorded
separately. Fresh suite counts rose from 396 at M46 to 399 at M49. The
successful milestone runs took 552.7051654, 441.2529978 and 430.2030595
seconds respectively. [Original source and native provenance](../../IMPORTS.md#m47-native-array-materialization)

Bounded sequence indexing is a candidate for the next collection scope.
It can reuse the existing checked `getFromFirst`, native bounds and
canonical empty behavior. Slicing and wider eager algorithms would add
separate original bodies and dependencies. The next API remains open.
