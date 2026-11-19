# M51 independent review handoff

The candidate starts at the independently closed M50 commit
`813cabed82e788deeb92e9876463bf75dd1c0581`. The user's approval covers
this milestone in the [indexed-selection batch](jvm-indexed-selection-batch.md#m51--execute-the-original-eager-iterableselect).

## Round 1 candidate

The frozen candidate contains seven modified code and fixture paths.
There are 500 code, build and fixture inputs, recorded in
`build/m51/inputs-before.json` with SHA-256
`4be289a22d6cf66b6fc1f100945f321f11197a01178547f0f979840d50b5e78b`.
`build/m51/evidence.py` produces the inventory, test totals and coverage
delta. The Markdown records document the candidate.

## Review seams

| Area | Evidence |
| --- | --- |
| Checked source identity | `VerifiedStreamUnit` and `VerifiedSequences` select the pinned methods and verify the nested filter and sequence targets, the filter result's Null absence type and Empty's exact signature. `StreamProtocolTest` verifies applied nullable and Empty results. |
| Select-only demand | `StreamCompilerTest.originalSelectDemandsBothVirtualDelegates` runs the approved example with no direct filter or sequence use and checks both virtual slots, the forwarded nullability flag, and the original source maps. |
| Dispatch and callback effects | The shared streams oracle covers a filter override returning a stream with its own sequence override, a select override reached through Iterable, exact and widened empty receivers, repeated retained calls, and a same-named source method. |
| Eagerness and replay | The marked finite nonempty source opens one iterator per invocation, records each pull and callback, and completes before the caller sees the result. Replaying and indexing the same result add no source effects. The shared paths verify nullable payloads and object identity. |
| Identity and failures | `StreamCompilerTest` compares canonical empty references across inherited, refined, and all-rejected cases. Its subprocess probes require the original exception and cause at the precise predicate or producer effect. |
| Surrounding scope | Semantic rejection covers a general select result assigned to a nonempty sequence. Backend rejection covers native Array.select, inexact predicate input and direct filter on a nonempty producer. |

The JVM carrier for the exact Empty predicate represents the unary
`Nothing` input as bottom. The checker allows a compatible admitted
unary predicate there. The generated adapter preserves argument
evaluation while the pinned Empty body returns its receiver without
invoking it. Ordinary closed select callbacks use exact consumption.

## Round 1 completion

The frozen offline suite exited 0 in 560.8523097 seconds. All 403 tests
passed with zero skips, and `build/m51/inputs-after.json` matches the
before manifest. The staged CLI also ran the approved example and the
shared stream oracle from class directories and JARs against the
explicit boxed Integer slice. The four outputs matched their oracles.
[Full timing and test accounting](../docs/history/development-feedback.md#2026-11-19-m51-offline-completion)

## Round 2 candidate

Round 1 flagged explicit `Nothing` lambda predicates on direct and
retained Empty calls. Lambda parameter binding now uses the already
admitted signature's bottom carrier when the checked parameter is
Nothing. Existing scalar lowering handles other parameter kinds.
Both reviewer probes returned `true`. The shared stream oracle's
new predicate bodies have observable effects if called, and the
oracle requires those effects to be absent. The unsupported batch
retains explicit rejection of ordinary Nothing scalar parameters
and a Nothing-input lambda with an Integer result.

The new 500-input manifest is `build/m51/round-2/inputs-before.json`.
Its SHA-256 is
`847d324d1541d5f5014c056d6af7c24d8d9088cef7c5fcd4abb3293145565eda`.
The four changed inputs since round 1 are listed with their old and
new hashes in `build/m51/round-2/input-delta-from-round1.json`.

The offline suite ran freshly and exited 0 in 536.2408126 seconds.
All 403 tests passed with zero skips. The before and after manifests
match, and the approved example and updated shared oracle ran from
linked class directories and JARs with the explicit boxed Integer slice.
[Round 2 timing and coverage](../docs/history/development-feedback.md#2026-11-19-m51-round-2-offline-completion)

[Implementation evidence](../docs/history/milestone-51-eager-selection.md) ·
[Source provenance](../IMPORTS.md#m51-original-eager-selection)
