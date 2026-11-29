# M236.26 checked variadic argument sequences

The starting point is the independently reviewed M236.25 round five at
`2429ccc2b51891846ddf79901a992fe620f03428`. The exact registered archive
has SHA-256 `330b87bba7185414906148bae4d6273e9e2cbf9d26f17168063db520c8483c85`.
The previous checked source, registration and private controls remain
part of acceptance. [Contract](../../specs/r4-checked-variadic-argument-sequences.md)

The checked indirect caller, apply holder and whole native unflatten
use the same original Util.apply implementation. The target's
variadic index drives its ordinary or variadic overload, with indexed
reads through arity three and the original large-arity iterator
paths. The original safeSpanFrom preserves a trusted offset-zero
sequence and branches to virtual boxed spanFrom for positive offsets.
Its descriptor-bearing branch takes the same suffix before starting
the original sequentialCopy. The historical fixed-only profile
keeps its own authenticated artifact.

The checked callable emitter carries the trailing sequence independently
of the fixed prefix and emits the original JVM variadic index and
physical ordinary/packed overloads. Required nonempty tails retain
the checked Sequence proof. Narrow local compatibility uses the
checked Callable subtype and keeps the actual value and descriptors,
including when passing a variadic implementation through a
fixed-looking formal. First-class and separately compiled examples
exercise required prefixes, captured values, empty and nonempty tails,
all relevant arities and the original exception path.

The public boxed Sequential slice dispatch preserves the established
primitive descriptors. Sequence and the existing SequenceSpans adapter
share a checked span body. The ordinary view captures the real
Sequence without requiring the auxiliary JVM Iterable parent. The
native boxed Tuple methods keep the original array-only, retained-tail
and descending straddle branches, call the existing companion for
reverse, and preserve the actual reified Element. Tuple's descriptor
fold reads the real retained Sequence descriptor, including a Range.
The Array reference snapshot on this route stores boxed cells and
preserves their descriptor, including a nested nullable cell. Existing
selected descriptors keep their physical array component, including
the registered Module and Import types. A heterogeneous descriptor
uses Object reference storage in this snapshot path. The general
Array constructor retains its established classification.

The initial focused builds exposed the native Java default ambiguity
between Sequence, Collection and Iterable, and the wildcard
ArraySequence suffix signature. Exact owner refinements resolve both
within the combined profile. The first integrated caller probe found
Tuple's actual named parameter `end`. The next probe caught routing
an unselected separate Finite result through the newly selected
Sequential carrier. The compiler now selects that carrier from
actual supported argument/slice demand. The incremental failures
and their raw reports remain under `build/m236-26`.

Flatten still requires its original TypeDescriptor and semantic
iterated-type paths. Earlier bounded unsupported source-library
method-reference and default shapes retain their existing diagnostics.

## Round one review

The first freeze matched all 1,247 inputs at SHA-256
`2415c72ecdb73f3f263b5926bd53df2e8ef46615f841ffab9db8d9aa2c35774d`.
The clean suite passed 694 cases in 686.8528748 seconds under the
batch timing override. Independent review reproduced a generated Java
type failure only when one named variadic function was used through
both its first-class registered Callable and a direct call. The
direct packer still emitted the private Sequential for a formally
selected public slot. The problem occurred for listed or omitted
tails and when a formerly private direct helper supplied the spread.

Round two selects the tail packer from the actual checked formal.
A selected spread reaches the existing declaration worklist, which
follows its immutable initializer, local helper return and exact
parameter back to the real producing body. Both direct and first-class
calls can therefore consume the same genuine public tail, and private-only functions continue to use their existing packer.
The independent original source shapes pass in both strict layouts,
including a checked spread from a list literal and an existing
private producer. Direct-only and reference-only controls preserve
their individual behavior. The runtime archive is unchanged between
the candidates. Original logs and test identifiers are available
in `build/m236-26/completion-round-1`.

## Round two frozen validation

The corrected 1,247 inputs had SHA-256
`5b8e42c9e2b4dbbaa7c1f7393d26ec7c912b3977689d26bb6ca3a4c118546432`.
Before freezing, the aggregate ordinary caller and the typed observer
passed in both strict layouts. Joined listed and spread calls also
preserved their original evaluation order. The checked legacy private
tuple use proof runs only for private packing. This keeps unrelated
entry, materialization and map consumers on their established paths
when the same application includes a public variadic call.

The clean offline wrapper executed 28 tasks and passed all 694 cases
in 715.7649995 seconds. The test identifiers matched the exact M236.25
run. All 99 CLI, 421 JVM and 174 typechecker cases passed, with zero
failures, errors or skips. CLI finished last. The authorized batch
timing override applied above 630 seconds. The wrapper command was
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4`.
The frozen input, raw wrapper and JUnit evidence is in
`build/m236-26/completion`.

## Source reproduction and strict replay

Two clean local exports of 283 exact sources reproduced a single
runtime archive SHA-256
`7e42f5f4e1dd5a0a3d3392f9ae25e28a72734a9518a15a39aeefa4481229e378`.
The 662 authenticated entries include 560 classes. Both complete
indexes have SHA-256
`ea1916586e2024e9631947114a5b155aa8de40ceddfca0e75b4fe56ca9e70719`.
Each indexed digest and size matched the actual archive bytes. The
complete allocation report is identical between builds. Its
first-missing report retained the predecessor SHA-256
`067df8037c2f9fc7083c4d218e7cf295bbf8b2e47abe0c2e8b90da5ea4fbeaba`
and three independent Span.by obligations. The JVM descriptor audit
preserved exact bytes of 492 predecessor classes. The other 66
retained all previously visible public/protected slots. The native
Class initializer's authenticated ledger changed only to record
the current Singleton.class digest.

The 72-command replay recorded 66 successes and six deliberate
refusals. Both strict relocated runtimes ran the same 124-line
application and all typed native and separately compiled Ceylon
observers. Both retained the previous 46-line combined application.
The replay also ran the exact prior registered typed app, separately
built fixed-unary runtime, existing private argument calls and a
source-level insufficient nonempty tail refusal. The current applied
Class constructors, original fixed and variadic overloads, named
evaluation, exact exception identity, retained Range tail, virtual
public slice and descriptor-bearing null/nested copy are included.
It uses an isolated home, explicit class paths and `java.base` only
for the relocated launches. Reproduce with
`python build/m236-26/repro.py`. Commands, outputs, path and ABI
evidence are under `build/m236-26/repro`.

## Matched runtime growth

Three alternating pairs measured all 23 existing phases against
M236.25. Summed per-phase medians moved from 58.8680405 to
59.4617245 seconds (+0.5936840). The typed Ceylon compile,
independently built producer and typed javac added 0.2059722,
0.1360111 and 0.0671633 seconds. The separate Ceylon consumer
added 0.0353343 and the exact source build added 0.0636114.
The typed JAR increased by 0.0560579 and the directory launch
decreased by 0.0196759. The existing selected source builder
added 0.0135781. The observed added work is small relative to
the wrapper shift and the unchanged groups in the full runs.
All selected combined and predecessor checks remain in the
suite. Run `python build/m236-26/phase-timing.py`. The six raw
samples and matched report are under `build/m236-26/matched phases`.

## 2026-11-29 closure

Independent round two approved all 1,247 inputs at base
`2429ccc2b51891846ddf79901a992fe620f03428` with SHA-256
`5b8e42c9e2b4dbbaa7c1f7393d26ec7c912b3977689d26bb6ca3a4c118546432`.
Working and staged inputs were reverified. The reviewer reproduced
all exact round-one repairs, the named nonempty tail, listed and
spread evaluation order, shared tail transport, the predecessor
private direct case, separately compiled compatible Callable and
native typed suffix copy. Both strict registration layouts passed.

All 694 tests passed in 715.7649995 seconds under the batch timing
override. Two local source builds reproduced 662 authenticated
payloads and 560 classes. The strict replay matched all 72 expected
outcomes. Three matched pairs over 23 phases measured +0.5936840
seconds. Mixed public and private direct packing continues to select
its carrier through the checked declaration. General flatten and
dependent spread/combinator work still require the original
TypeDescriptor sequence-element projection and semantic iterated-type
conversion. The complete allocation, full mixed source integration
and R4.2 exit evidence remain open.

The user stopped the current batch at this reviewed checkpoint.
M239, M240 and R4.2 remain open. Any later tranche requires new
authorization.
