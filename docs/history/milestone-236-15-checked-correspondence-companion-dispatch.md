# M236.15 checked Correspondence companion dispatch

## Implementation

The reviewed M236.14 round-four baseline is
c30b2810c3e1c8852458cc6289e06848dcebe299.
[Contract](../../specs/r4-checked-correspondence-companion-dispatch.md)

The checked allocation owns the finalized Correspondence source,
its generated companion and the package-private receiver for
boxed get and defines. The three original defaults share one
receiver-explicit body each. The lookup cursor keeps one pin-backed
checked source path and forwards to the virtual receiver at each pull.
The verifier ties the original checked calls, six native forwards,
two native accessors, four native boxed methods and four erased
javac bridges to their staged owners. It inspects the receiver and
stored constructor parameters and rejects a same-operation cycle.
The original List primitive index path and public Correspondence
and Map keys contract remain available.

Both Ceylon modes call the native Array and String operations with
checked Integer keys. The existing Array size constructor now
accepts the bounded Integer? descriptor in this registered profile.
An empty literal argument at the three checked Correspondence sites
uses the canonical empty object. The typed witness records live
mutation, null versus index presence, key short-circuiting,
supplementary characters, repeated keys, canonical exhaustion and
Null/Nothing descriptors.

## Round 1 validation and review

The exact 1,181-input manifest SHA-256 was
6f9bc35fb3af775b7b31fdd822a46b0f9051207a31bf9e35f6364a1caff46b97.
The clean offline suite passed all 694 fresh test IDs in
695.5500075 seconds with CLI last. The batch override covers
65.5500075 seconds. Against M236.14, the wrapper fell 10.4886678
seconds, registered fell 0.877, selected fell 0.225 and the other
compile-command cases fell 7.296 summed seconds.

Independent ordinary and separate calls passed all six native
operations and deferred supplementary String lookup with effects.
Review identified an ordinary typed Array actual-to-formal mismatch
and rejected immutable aliases in both Ceylon modes. The reviewer
requested changes. Round one deferred dual and matched replay.

## Round 2 repair

The existing checked carrier analysis now follows native Array
demand through declaration-identity aliases and exact actual/formal
bindings. The compiler uses the same public Array carrier at the
checked formal and its applied type, retaining private arrays for
independent earlier uses. Source-library locals can retain admitted
immutable native Array aliases. Its preflight also accepts the
existing checked short-circuit conjunction around native predicates.

The ordinary and separate witnesses now pass real nullable Array
objects through typed helpers and immutable alias chains. The
separate witness traverses a saved optional Character result with
an exists binding and preserves missing positions. The original
runtime sources, recorded native spans and archive bytes are
unchanged by the round-two compiler carrier repair.

Round two passed all 694 clean test IDs in 698.2610327 seconds
with CLI last. Its exact 1,181-input manifest SHA-256 was
dce13e17ab79222f02640a7920ff1ddf5679ec2c1c468898d2e9b2ce5f02e39e.
The batch override covers 68.2610327 seconds. The independent
ordinary and separate alias probes and prior private Array passed.
The reviewer found an ordinary helper retagging a genuine
Array.ofSize return with the private carrier and required changes.

## Round 3 repair

The demand worklist now follows exact Array returns and uses the
actual native carrier at the chosen return slot. It propagates
through all checked return arms and actual/formal boundaries.
A verified Array.ofSize return already has a native producer
regardless of whether the source uses an expression or block
body. The existing private Array producer remains available.

Maintained witnesses verify an ordinary native factory both
directly and through two Array helpers, the separate mixed return
arms, and one execution per factory expression. A disjoint
ordinary private constructor and traversal runs in the same
compiled program.

## Round 3 validation

The final affected CLI case passed in 1m23s. The targeted JVM
case passed with the same compiler inputs before the fixture-only
count adjustment. The fresh offline command ran all 28 tasks and
passed the exact 694 earlier test IDs (99 CLI, 421 JVM and
174 typechecker) with no failures, skips or errors. CLI finished
last at 694.1336004 wrapper seconds. The authorized batch override
covers 64.1336004 seconds. The 1,181 working and staged inputs
rehash to a88e99273ec416e0f6a70f74683bb919f47cd09991fe6c13c5d360ae036c491f.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Two 283-input relocated source-only builds reproduced an
882,340-byte JAR, SHA-256
c29ae95b573015d28794cd89f15f67b0af9b0d5c4e310df738338cb2f785e833.
It contains 586 authenticated payloads and 496 classes under
the 71,599-byte authenticated index
5c1c106012efd2f21a3b96a13566b78f233fe3d2176baf8fceeec4828c1dda76.
The independently rendered allocation inventories match byte
for byte. First-missing retains the M236.14 digest.
The quiet-window probe independently confirms all earlier
direct, aliased and returned factories with strict current JAR
and directory, and the earlier private Array helper with both
predecessor and current runtime.

The strict reproduction also ran the ordinary named receiver and
keys effects before deferred supplementary, missing and final
Character positions. Its independently bound Ceylon companion
callers and typed Java witnesses run under both exact registrations.
The command log records 62 successes and 48 expected refusals,
including a changed companion ledger and a changed classfile.
All 15 checked/native ledger rows match their allocation receipts.
The predecessor ABI audit found 489 exact classfiles and retained
all public and protected slots across the five changed classes.
The only added entries are the companion, internal receiver and
authenticated companion ledger.

Against M236.14 on Windows 11 with Temurin 25.0.4.1+1 and
Gradle 9.2.1, the wrapper fell 11.9050749 seconds, the expanded
registered case fell 2.040, the unchanged selected case fell
0.941 and the other compile-command cases fell 7.536 summed
seconds. Cumulative M229 differences were +124.9418185 wrapper,
+63.541 registered and +14.785 selected.

Three interleaved pairs of 23 comparable phases preserved
the respective exact runtime artifacts and selected outputs.
The sum of phase medians fell from 52.9771990 to 52.8985614
seconds (-0.0786376). Registered source build and inspection
fell 0.0676838, selected source build fell 0.032091 and
separate Ceylon compile and strict launches varied by less
than 0.05 seconds individually. All predecessor checks remain
enabled.

## 2026-11-28 closure

Independent round three approved 1,181 checked inputs at
c30b2810c3e1c8852458cc6289e06848dcebe299 and manifest SHA-256
a88e99273ec416e0f6a70f74683bb919f47cd09991fe6c13c5d360ae036c491f.
The reviewer verified the three shared checked bodies and 12
native spans, including two original accessors, and the prior
ABI. The two source-only builds reproduced the same 586 indexed
entries and 496 classes. Independent strict ordinary and separate
callers verified real native Array factory dispatch and mixed
return arms, nullable Character traversal, and the prior private
Array producer and traversal. The 60 successful replay and
support commands after the two source exports preserve earlier
registered and standalone behavior.

The reviewer accepted 694 of 694 fresh tests in 694.1336004 seconds
under the batch override and the -0.0786376-second paired result.
The executable inputs were reverified against the approved
manifest before the local commit.

M236.16 is next for fixed-index SearchableList.includesAt. M239,
M240 and wider R4.2 remain open.
