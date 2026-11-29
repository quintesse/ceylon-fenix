# M236.24 source-backed public index ranges

[Contract](../../specs/r4-checked-public-index-ranges.md)

The baseline is the reviewed M236.23 commit
`0033a0e8c9bdfd3cfdcf6349f1125ef64f4739de`. Its registered archive has
647 authenticated payloads and 548 classes, with SHA-256
`a031fdbda58bfadc0105f8d2deee2a7f308aef5339bd9896d5d2431d5e4c88fb`.

## Implementation choices

Range, Span and Measure, their two checked factory holders and the
iterator owners enter the shared source allocation before isolated javac.
The pinned checked Span/Measure verifier also supplies the existing
primitive-only SearchableList measure traversal. The linked public
classes keep their generic Enumerable application and use the original
virtual offset, offsetSign, neighbour and successor/predecessor slots.
The JVM erases these Enumerable slots to Object. The public class
projection separately retains the bounded type parameter, concrete case
and element descriptor.

Iterable indexes reads virtual size and dispatches to the checked
measure factory. Sequence and its native Tuple forwarders retain their
covariant Range result and the original virtual lastIndex and keys
behavior. Empty returns its canonical receiver. The existing invariant
Iterable absence parameter prevents Sequence from inheriting the
Iterable interface in the selected JVM shape. The shared Sequence
projections therefore select the Sequence default explicitly on owners
that implement both. The existing native Array and boxed String
forwarders use the Iterable companion. String's own keys and its
static indexes keep the pinned code-point count and construct Span.
The native String Transient and Ignore annotations remain available.
The instance keys projection drops its Java Override annotation
because the existing selected String shape has no JVM List keys parent.
Array and List acquire no substituted keys method.

The source callers bind Range or Empty as the narrow checked union over
the common Sequential JVM carrier. Selecting that signature early
keeps it out of the general Iterable projection. The local/private span
and measure paths continue to serve runs that do not use the registered
public range product.
Applied Range tests check the actual invariant Element descriptor,
including when a Java caller passes a different applied Range through
the erased union.

The explicit remaining omission is Span.by and its distinct By cursor
providers. Their checked lexical state and recursive/nonrecursive
branches still need allocation. Wider Range traversal, native support,
general metamodel admission and serialization remain open.

## Round one focused validation

The offline focused run passed in 1m58s. Registered linkage took 83.871
seconds, selected linkage 26.844 and the JVM descriptor refusal 0.168.
The registered case exercises both relocated forms, the native String
case difference, checked Array and Tuple calls, distinct cursors,
canonical Empty, the independently implemented size and lastIndex
refinements, and the checked Range equality and Enumerable operations.
It also verifies recursive Byte and Character as genuine generic
arguments, the wrapping-successor versus checked-neighbour distinction,
overflow before bounds at the Span read and wrong applied Range
rejection through an erased Java caller.

The candidate freezes 1,234 inputs at
`0033a0e8c9bdfd3cfdcf6349f1125ef64f4739de` with SHA-256
`4b3d236f840da27b23b0cdbede18d3b1cb32fd0f75c09e8015fe48f7d786d15a`.
The focused XML and input freeze are in `build/m236-24/round-1`.
The representative source-built archive has SHA-256
`435a602440a9637a627a2125524f83d0147e482facdf1a9e5b4b1b3eeaa1d37d`
with 655 authenticated payloads and 555 classes. Its index has SHA-256
`9a3f92dcd902e1b7fca85d890755dd50419b5a510a4f571a3bf587bdb3441a3a`.

## Round one frozen completion

The clean offline wrapper passed the same 694 test IDs in 708.7522047
seconds under the batch timing override. All 28 tasks ran, and CLI
finished last. CLI passed 99 cases, JVM 421 and typechecker 174.
The 1,234 inputs match the freeze on both sides.

Relative to M236.23, the wrapper moved +2.4352369 seconds, registered
linkage +3.256, selected linkage +0.468 and the other 97 CLI cases
from 551.357 to 550.802 summed JUnit seconds. No immediate timing flag
opened. The accumulated wrapper difference from M229 is +139.5604228
seconds. Raw XML, timings, input hashes and task boundaries are in
`build/m236-24/round-1/completion`.

## Round two repair

Independent round one required changes at the above exact freeze. The
original Span.shorterThan first branch returns true below one. Both
relocated layouts returned false. The review also reproduced a
registered Range passed to an ordinary Range-or-Empty helper and a
saved String keys result whose indexed read reached the application's
private sequence method. The predecessor ran a saved descending
range's `span(2, 0)` and `[0..2]` as `7, 8, 9` and `9, 8, 7`
respectively. Round one refused both local receiver paths.

The Span projection now derives the first result from the checked
pinned shorterThan condition and Boolean declaration. The boundary
widens the actual Range and Empty classes to their public Sequential
interface. The compiler records saved native keys and slices through
the same declaration-identity worklist as existing checked sequence
results. This keeps saved aliases and traversals on their original
runtime values. Method and bracket range slicing both use the public
Span/Measure overrides, with the checked integer bounds and cases.
The retained private assertion text is used for direct invalid Measure
construction and the checked Span slice endpoint assertions.

The exact reviewer cases returned `true, true, false, true, false, true`
for the threshold controls, `2, 1` for saved String keys, `7, 8, 9`
and `9, 8, 7` for the restored slices, and `654, 456, 0, 6` for
the ordinary helper and factory controls. The separate fixture uses both
slice routes and saved keys. The discovery pass recognizes those checked
operations before it selects private Sequence bodies.

The representative round-two archive has SHA-256
`5290d7e99f80d824b9aa90e867e160fe68f7f02b5951e14e94fae4d54ad4df59`.
Only the generated Range, Span and Measure classfiles and the entry
index changed from round one. The index SHA-256 is
`097fa3b2933829c0bd93d5fa532ee6cb407c7a6681a6694e6251ed1acc4c4472`.
The unchanged authenticated payload count is 655, including 555 classes.
The exact byte comparison and repro logs are in `build/m236-24/round-2`.

The focused offline wrapper passed in 1m56s. Registered CLI linkage
took 85.625 seconds, selected linkage 27.543 and the JVM descriptor
refusal 0.166. The fresh 1,234-input freeze at
`0033a0e8c9bdfd3cfdcf6349f1125ef64f4739de` has SHA-256
`7414d094cd7fe6eadacfc3830f284bca3b6206b266156052c5bcda768e9ec2a2`.

## Round two frozen completion

All 694 unchanged test IDs passed in 705.337823 seconds under the batch
timing override. All 28 tasks ran freshly, with CLI last. The counts
were 99 CLI, 421 JVM and 174 typechecker cases, and the before/after
inputs matched the freeze.

The wrapper moved -0.9791448 seconds from M236.23 and -3.4143817
from round one. Against M236.23 registered CLI linkage moved +2.427
seconds, selected linkage +0.401, and the other 97 cases fell from
551.357 to 548.051 summed JUnit seconds. Neither immediate comparison
triggered a growth screen. Compared with M229, the wrapper is
+136.1460411 seconds, registered linkage +72.898, and selected
linkage +15.447. The full timing comparison, XML, commands and frozen
inputs are in `build/m236-24/round-2/completion`.

## Round two source reproduction and strict replay

Two separate exports of 283 pinned source inputs built the same
registered archive and allocation inventory. Both archives have 655
authenticated payloads, including 555 classes, and exactly match the
representative archive. The expanded directory reproduces every
archived entry. Seven classes add Range, Measure, Span, both factory
holders and both cursors. Of the 548 predecessor classes, 498 retain
exact bytes and the other 50 retain every previous public and protected
JVM slot and its staticness. The selected String archive and its
selection report reproduce byte-for-byte.

The inventory SHA-256 is
`a2b67ecacf84b1e64e370822df8e60008c07bffd5ad7e56e5599e7820a72afa0`.
The two prior indexes obligations match their checked occurrence
identities as a receipted body and verified virtual size dispatch.
The operator dispatch is separately verified against the measure
factory. The first-missing report SHA-256 is
`067df8037c2f9fc7083c4d218e7cf295bbf8b2e47abe0c2e8b90da5ea4fbeaba`.
It retains three distinct original Span.by obligations. The checked
body and its By declaration read and call still need the distinct
view and cursor providers, which are absent in both builds.

The 27-command reproduction records fresh ordinary, separate Ceylon
and typed Java clients. The 51-line registered and 46-line combined
outputs match their controls in both relocated layouts. The older
application still runs in its approved JAR and expanded directory,
and rejects the new fingerprint. The current launcher refuses a
modified range ledger and a plain classpath without registration.
Independent replay also matched the exact round-one reproducers and
prior spanFrom, prefix bracket, measure and empty slice outputs.
Proof inputs, ABI output, allocation rows, commands and bytecode
are in `build/m236-24/round-2/repro`.

## Round two matched timing

Three interleaved pairs compare the exact M236.23 and M236.24 inputs
across 23 matched phases. The summed phase medians moved from
57.6557405 to 58.0005120 seconds, a difference of +0.3447715.
The explicit source build moved +0.2112480 seconds, the combined
expanded-directory launch +0.1056515, ordinary Ceylon compilation
+0.0956859 and separate Ceylon compilation +0.0811089. Selected
source generation, typed application runs and refusal controls stay
among the matched phases. There are no additional benchmark phases.
Raw samples and phase comparisons are in
`build/m236-24/round-2/matched phases`.

## 2026-11-29 closure

Independent round two approved the 1,234 inputs at
`0033a0e8c9bdfd3cfdcf6349f1125ef64f4739de` with SHA-256
`7414d094cd7fe6eadacfc3830f284bca3b6206b266156052c5bcda768e9ec2a2`.
The working and staged inputs were reverified against this freeze.
The reviewer independently replayed the four exact repairs through
both layouts. Additional predecessor spanFrom, prefix bracket, measure
and empty cases matched in both layouts. The genuine Array, String,
range guards and earlier private filter remained operational.

All 694 tests passed in 705.337823 seconds under the batch timing
override. Both source builds reproduced 655 authenticated payloads
and 555 classes. The 27-command replay preserved 498 predecessor
classfiles exactly and every prior public and protected JVM slot on
the other 50. The prior indexes obligations are served, and the
confirmed missing next allocation is Span.by and its checked By
providers. Three matched pairs measured +0.3447715 seconds.
M236.25 takes up checked fixed-arity callable argument sequences.
M239, M240 and R4.2 remain open.
