# M238.7 registered type parameter declarations and argument maps

2026-11-27. Implementation starts at M238.6 commit
`5c03b4b9e12978037ee66e6ec27c1da8f97a032d`.
[Approved scope](../../specs/r4-registered-type-parameter-maps.md) · [Native inputs](../../IMPORTS.md#m2387-registered-type-parameter-declarations-and-maps)

## Implementation

The source-backed runtime verifies the two existing checked nominal
bindings and publishes a companion initializer record for their
actual checked class shapes. It verifies the primary initializer
parameters in the source models and derives the implicit Anything
extension separately from Singleton Element's explicit bounds.
The registered model installs that implicit semantic relationship
without widening physical class admission. The older nominal record
and the exact key-view ledger retain their previous hashes.

The ordinary compiler and separately compiled library lower
`class Character` and `class Singleton` by checked target identity
through the physical class overloaded Metamodel operation. The graph
resolves both physical classes and semantic declarations to one
loader-local initializer wrapper. The original package and lexical
scope walks preserve the earlier package and module instances. The
original reflection selector reads the actual physical class and
initializer, honoring Ignore and Name, and combines their annotations.
The other constructor and public applied class branches remain
deferred.

Eight checked declaration interfaces and the five native declaration
projections use the normal mixed source build. The checked graph records
selected slots and their omitted siblings. Type parameter values keep
their original native names, default state, variance, bounds,
containment, equality, hash and rendering. Lazy initialization uses
the installed graph monitor and the original parameter sequence
materializer. It validates the exact Element recipe before the
original null, empty sequence and container assignments. Nonempty
open-type conversions remain unsupported.

The two original Java map bodies retain their LinkedHashMap, cursor,
Finished and InternalMap calls. The admission guard confirms the
matching registered declaration and the Character or Singleton<Nothing>
recipe before those bodies execute. The semantic resolver creates
the actual Nothing type for the registered language Unit, and the
existing applied bottom path supplies the canonical nothingType value.
The original site-variance helper obtains invariance for an empty
override map, while the declaration's variance is covariant.
The declared item descriptor uses the real Type<Anything>,
Variance and fixed ordered two-position Tuple. The actual Tuple
continues deriving its reification from its two instance values.

## 2026-11-27 clean validation and growth

The existing registration integration and selected linkage cases passed
freshly. The graph observer still verifies the complete snapshot after
the artifact is replaced on disk. It counts the additional authenticated
Anything source Unit by inspecting the loaded model.

The clean command ran on Windows 11 with Temurin 25.0.4.1+1 and
Gradle 9.2.1. It exited 0 in 671.4690447 seconds, with CLI last.
All 694 predecessor IDs ran freshly. The 99 CLI, 421 JVM and 174
typechecker cases passed with zero failures, errors or skips.
The overnight cap exception covers 41.4690447 seconds.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 1,127 frozen build and test inputs match SHA-256
`e48bb4bece42385eee90998ee5a2455d489c8369e4cb0c19a03a78cb19977e5e`.
The wrapper, XML, test IDs and comparisons are under
`build/m238-7/completion/`.

| Clean measurement | M229 | M238.6 | M238.7 |
| --- | ---: | ---: | ---: |
| Wrapper seconds | 569.192 | 723.773 | 671.469 |
| Registered integration case seconds | 33.093 | 87.314 | 79.237 |
| Selected linkage case seconds | 13.821 | 30.478 | 26.415 |

Against M238.6, the wrapper took 52.3042676 fewer seconds,
registration 8.077 fewer and selected linkage 4.063 fewer. The
other CLI command cases accounted for 44.482 fewer summed seconds.
The unchanged CLI, JVM and typechecker case groups also ran faster,
by 42.840, 251.712 and 31.399 summed seconds. The tasks overlap.
No immediate runtime-growth screen fired.

Against M229, the wrapper remains 102.2772628 seconds slower. The
two expanded command cases account for 58.738 summed case seconds.
The unrelated Comparable case also retains a cumulative 5.120-second
flag, while falling 0.686 seconds from M238.6. The cumulative reports
retain all unchanged controls and earlier findings. The matched
build and launch comparisons below measure this milestone's new work
with its predecessor on the same host.

## Reproducible product and strict execution

Two independent exports of 267 verified files produced the same
source-built JAR at SHA-256
`75856a086f803e99c4ed9e62991596bf7e95c9a9a9ae42d1c4ebbeae7bbaf161`.
The 63,306-byte index has SHA-256
`165f5a8ca5a84c41e5f0d2cf6c354cbd7c4b257e017951e45100bd4f9253e876`
and authenticates 521 payloads, including 443 classfiles. All 430
prior owners remain present. The four changed shared classfiles
retain the earlier public and protected descriptors and staticness.
The previous nominal and key-view ledgers retain exact bytes.
The 138-row declaration-container ledger refreshes three shared
class hashes. Its owners and binding rows remain exact.

The 247-row type-parameter map ledger records eight checked owners,
23 checked formal slots, 66 audited original native spans, 25 bytecode
invocations and 30 omitted source branches. The two initializer rows
authenticate the checked Character and Singleton header shapes.
The existing combined graph compiles the five wrapper projections,
with the same Metamodel owner and no classfile overlay. Pinned native
copies compare byte-for-byte to their upstream Git blobs. The Git
whitespace notices are limited to those original inputs.

The same-loader typed Java witness passed both relocated JAR and
exact directory registrations with only the application on the launch
classpath. It exercised class and semantic declaration selection,
the actual physical constructors and annotations, Character's empty
maps, Singleton Element's real native identity, and recreated equal
native keys. The separate Ceylon library consumed both actual maps
through lookup and iteration, preserving the returned Nothing,
Variance, Tuple, and native key identities. The declared tuple
descriptor and the value-derived descriptor were checked separately.

The integrated graph and snapshot observers and all preceding
registered typed witnesses passed. Strict archived M238.6 replays
passed with their original applications, and the current compiler
also built the archived source profile successfully. An uncovered
class literal was refused in both profiles. The artifact verifier
refused substituted class bytes and changed declaration and
initializer records. The producer refused a changed raw
TypeParameterImpl source. The existing preregistration and exchanged
artifact guards passed. See `build/m238-7/repro/commands.json`,
`build/m238-7/abi-audit.log` and the saved disassembly.

### Matched runtime phases

Three alternating matched pairs rebuilt the exact candidate and
predecessor archives and the byte-identical selected control.
The sum of phase medians grew 0.646057 seconds. The combined
source build added 0.331772 seconds, the separate Ceylon caller
added 0.143242 and the ordinary typed app compile added 0.105660.
The Java observer compile and two-loader launch added 0.019821 and
0.024731 seconds. The selected source build took 0.138031 fewer
seconds. The new checks reuse the existing compiler, javac and
strict registration processes. The measured increase is localized
to the additional verified wrapper sources and exercised callers,
while the wider clean-run changes track the earlier unaffected
control groups. See `build/m238-7/matched phases/comparisons.json`.

## 2026-11-27 round 2 Correspondence repair

Independent round 1 found that the admitted TypeParameter
Correspondence signatures used a covariant Java key wildcard.
Both checked get and defines use a contravariant key. The
covariant wildcard gave javac an incompatible capture and also
prevented the admitted Map-to-Correspondence widening.

The separate Ceylon boundary now uses the existing Correspondence
convention of a lower-bounded Java key and a covariant value. Map
keeps its existing key and value signatures. The maintained
caller verifies the exact classfile signatures and invokes
get, indexed lookup and defines through both Correspondence
branches. The typed strict observer passes the real native type
and variance maps through the widened references, checks that
the references are unchanged, and checks both present and absent
lookups.

Focused offline registration and the selected linkage control
passed in 1m49s. The fresh, refrozen clean wrapper exited 0 in
733.348132 seconds, with CLI last and all 694 previous IDs.
The 99 CLI, 421 JVM and 174 typechecker cases reported no
failures, errors or skips. The batch override covers 103.348132
seconds. The 1,127 build and fixture inputs match SHA-256
`791edc05da3aaf2296c75ead2b0f4615e1382754def0dabf33f15456f461a8d3`.
Four inputs changed from round one. They are the signature emitter,
the integrated assertion, the separate Ceylon consumer and its
typed Java witness.

Against M238.6, the wrapper grew 9.5748197 seconds. The registered
case grew 2.849 seconds and selected linkage grew 0.837. No immediate
screen fired. Against round one, the wrapper grew 61.8790873 seconds,
registration grew 10.926 and the bit-identical selected control
grew 4.900. The other CLI command cases accounted for 45.680 more
summed seconds. The unchanged case groups grew 44.664, 255.727 and
29.925 summed seconds for CLI, JVM and typechecker. The round-one
wrapper comparison and a previously unchanged variadic refusal
case tripped timing screens. The unchanged control groups account
for the broader change, with the matched comparison below isolating
the repair. The cumulative wrapper delta from M229 is +164.1563501
seconds, including 74.564 summed seconds from the two expanded CLI
families and the wider peer changes recorded in the timing report.

Both independent source builds produced the exact round-one
JAR SHA-256
`75856a086f803e99c4ed9e62991596bf7e95c9a9a9ae42d1c4ebbeae7bbaf161`.
All 521 authenticated payloads include 443 classes. The index
SHA-256 is
`165f5a8ca5a84c41e5f0d2cf6c354cbd7c4b257e017951e45100bd4f9253e876`.
The current ordinary and separate Ceylon callers and typed
Java observer passed strict replay against both forms. The
round-one applications and both prior M238.6 forms replayed.
A fresh caller also compiled and ran against M238.6. The exact
native modules_ and ModelError sources reproduced the archived
classfiles, and changed entry, class, ledger, initializer and
raw-source checks and pre-registration refusal passed again.
See `build/m238-7/round-2/repro/commands.json`.

Three alternating matched pairs rebuilt and verified both exact
runtime archives and the unchanged selected artifact. The sum of
phase medians fell from 47.827518 to 47.170070 seconds, a change
of -0.657449 seconds. The separate Ceylon caller compile changed
-0.005838 and the typed Java compile changed -0.003586 seconds.
Strict typed JAR and directory timings changed +0.003808 and
+0.002291 seconds. The explicit source build and selected control
changed -0.167029 and -0.147866 seconds. The larger clean-run swing
did not reproduce in the matched pipeline. The repair adds its
verification to the existing compile and launch processes.
See `build/m238-7/round-2/matched phases/comparisons.json`.

The reconstructed round-one compiler exited 3 on the same
separate Ceylon regression fixture without publishing a JAR.
Javac reported eight incompatible-types diagnostics covering
widening and key capture for both branches. The repaired compiler
published the caller class, whose javap record contains all eight
lower-bounded signatures and the expected interface invocations.
See `build/m238-7/round-2/round-one-capture-refused.log`.

## 2026-11-27 independent review round 2

**APPROVED.** The reviewer reverified the 1,127 frozen inputs
and both source-built artifacts, with all 521 authenticated
payloads and 443 classes identical to round one. The separate
Ceylon caller publishes all eight signatures with a lower-bounded
TypeParameter key and covariant result. The reviewer checked
both native argument-map branches through direct Map calls and
widened Correspondence get, indexed lookup and defines in strict
JAR and expanded-directory launches. Fourteen replay cases passed.
The reviewer accepted 694 fresh passing tests in 733.348132 seconds
under the batch override and the -0.657449-second matched change.
The broad increase over round one did not reproduce in the paired
source build and launch pipeline.

## 2026-11-27 closure

The working tree and index matched the approved 1,127-input build and fixture manifest SHA-256
`791edc05da3aaf2296c75ead2b0f4615e1382754def0dabf33f15456f461a8d3`
at base `5c03b4b9e12978037ee66e6ec27c1da8f97a032d`.
M238.7 closes the registered Character and Singleton class
declaration and selected type parameter window, including both
original native argument maps and their checked separate callers.
M236.11 is next for checked Map.items and native generic list
helpers. The M236, M237 and M238 envelopes and full R4.2 remain open.
