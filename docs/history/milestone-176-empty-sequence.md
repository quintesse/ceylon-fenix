# M176 shared Empty and native Callable

## 2026-11-24 implementation checkpoint

The user approved the [bounded M176 scope](../../specs/r4-empty-sequence-proposal.md)
at `526f8e5`. The `--empty-sequence` product extends the Character product with
the checked List and Sequential slots, the checked Empty refinements, the
canonical `empty` and `emptyIterator`, and the original native Callable source
with its original annotation dependencies. The source checker continues to
read the complete original Ceylon declarations. The builder selects the
checked List `get` delegation, Empty `size`, `getFromFirst`, `rest` and
`iterator` bodies, and `emptyIterator.next`. A Java sealed interface reflects
the checked Empty case list. `Sequential<Nothing>` and `Iterator<Nothing>`
retain generic signatures through the `Void` Java type argument. The
runtime keeps the existing Object result of `Iterator.next`.
[Source paths and provenance](../../IMPORTS.md#m176-shared-empty-and-native-callable)

The Ceylon producer exports `empty` through `Sequential<Nothing>` and also
returns the `[]` literal. The separately compiled Ceylon consumer reads size,
index zero and rest through the shared sequence interface. It tests the
unique Empty case and pulls twice from one iterator. The Java observer
independently verifies the actual size, null and identities, both through
the consumer and through JVM interface calls. It checks the defining JAR
of each linked owner and calls all native Callable overloads through a
separately compiled Java implementation. The builder reflects on all 15
Callable methods and requires their erased return types and arguments,
generic return and parameter types, varargs flags and absence of bridges.
The native annotation retains both checked Ceylon type parameter declarations.
[Reproduction commands](../usage/jvm-language-library.md#link-the-shared-empty-sequence-and-native-callable)

The resolved call witness is bounded to those sequence slots. The runtime
omission record covers the other members and parents, List's unselected
defaults, more collection refinements and Callable descriptor application.
The `emptyOrSingleton` branches, Tuple, AbstractCallable, captured Ceylon
functions and String/List interaction remain open.

## 2026-11-24 focused validation

The relocated product ran the independently compiled observer and printed
`0 null same finished finished callable`. A separate application using
`Sequential<Nothing>` printed `0`, `0`, `true` and `true`. The focused checks
also exposed this milestone's temporary insertion of Callable into the general
provenance map. The pin now participates only in the new product, so the
predecessor records retain their existing content.

The maintained CLI test removes Sequential from one runtime JAR and changes the
canonical `empty_` owner in another. Each invalid input gives the corresponding
diagnostic on a fresh output request, leaves that output absent, and preserves
the bytes of the accepted producer JAR when its existing path is supplied.
Callable can load with Sequential missing, then fails when its methods are
resolved. The builder also rejects a missing native source and a modified
Sequential source before creating the destination.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest' :cli:test --tests '*CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' --offline --console=plain --parallel --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --offline --console=plain --max-workers=4
~~~

The combined run passed in 33 seconds. The final Empty case passed in
12 seconds after adding the observer's native annotation checks. A separate
comparison against the pinned upstream Git blobs confirmed all six listed
Ceylon resources and all four imported Java sources byte-for-byte.

## 2026-11-24 initial clean validation and iterator transport fix

The first canonical clean check passed all 673 cases in 576.1589724
seconds. Its frozen manifest SHA-256 was
`2bf78941a8f4b84adc058f8d71de5c2eedb3fbf14ec5753f584d7a69fc539dfa`.
The initial isolated compiler staged successfully and its Java observer
passed. Two supplemental application probes then exposed transport gaps.
The original empty iterator object's anonymous type selected private sequence
owners. Calling the shared `next()` on an inferred cursor result required an
explicit reference to the Finished type or sentinel for the compiler to select
its checked owner.

The compiler now recognizes the canonical cursor's checked refinement,
selects Finished from direct shared `next` calls, and keeps lowering of
selected private sequence bodies within their original carriers. A cursor
pull in statement position emits the invocation and discards its JVM result.
The maintained application fixture uses a List view, both cursor entry points,
inferred Finished results and discarded pulls without explicitly naming the
Finished declaration. It uses the shared owners and publishes only its main
class. The independent Ceylon JARs also export the cursor through
`Iterator<Nothing>`, and the Java observer checks its identity through both
published signatures.

The corrected focused builder, Character and Empty checks passed in 38
seconds. A standalone library probe compiled `Iterator<Nothing>` forwarding,
canonical cursor access and a discarded pull. Its bytecode invokes the
public `Iterator.next` and discards the result with `pop`. A separate
application printed `ceylon.language.finished_` twice after storing the
implicit types of the results. Both excluded `emptyOrSingleton` branches
produced located diagnostics and published no application. Initial test
reports and timing are archived under `build/m176/coordinator/initial-completion/`.

## 2026-11-24 final clean validation

The canonical clean offline check ran all 27 tasks and passed 673 fresh
tests in **576.5488392 seconds**, retaining all 671 preceding test cases.
The frozen 679-input manifest SHA-256 is
`325b624e3b4014f7564cb852c0e0184ea4be1183962c7fd8d94361bbc9b13662`.
The matching pre-run and post-run manifests, command timing, wrapper log and
XML reports are under `build/m176/coordinator/round-1-completion/`.
[Full validation](development-feedback.md#2026-11-24-m176-final-completion-validation)

## 2026-11-24 isolated source replay and predecessor comparison

The replay copied all 679 verified inputs to a new source tree without a
sibling checkout, seed runtime or staged compiler. Its offline
`:cli:prepareCompiler --no-build-cache --console=plain --max-workers=4`
executed all 15 staging tasks in 15 seconds. From a separate working
directory, the isolated and working compiler distributions built identical
`--empty-sequence` JARs with SHA-256
`97f552fab7e34777740e7210ba9c5fd10bf902e686278f8d47333163069e003b`.
The isolated compiler rebuilt the byte-identical M175 Character product as
well. All 57 M175 classes remain unchanged. Nine classes and one binding
record are added, and the source, entry and omission records are updated.
The new product contains 66 classes and 14 resources. The replay verified
the 79 indexed entries' lengths and hashes. `jdeps` reported only `java.base`.

The replay moved the isolated JAR into a fresh directory and independently
compiled the Ceylon producer, consumer and standalone application. It
compiled the observer with plain javac. The Java observer printed
`0 null same finished finished callable`. The standalone Ceylon application
printed `0`, `true` and two `ceylon.language.finished_` lines. Both ran with
full JVM verification and the `java.base` module limit. The Callable
disassembly check verified the descriptors, signatures, varargs flags and
original `Ignore` annotation of all 15 methods. `delta.json` contains the
class and resource comparison and `pinned-source-comparison.json` records
the independent 10-source byte comparison.

Run the replay from the project root with a fresh output path.

~~~powershell
python build/m176/coordinator/reproduce.py build/m176/coordinator/inputs-before.json --output build/m176/replay
~~~

The final replay's logs, disassembly, inventory and JARs are under
`build/m176/coordinator/325b624e3b4014/products/`.

## 2026-11-24 independent round 1 and private sequence fix

Independent review required changes on the 679-input candidate. Static Empty
types from private Tuple tails had selected linked JVM members, and `[]`
initializers could select the shared type when their destination needed private
sequence transport. The detailed verdict and reproductions are under
`build/m176/review-1/`. The candidate's archived completion evidence is under
`build/m176/coordinator/round-1-completion/`.

Private sequence operations now select their existing application carriers.
Calls to the linked slots verify a public receiver before emission. Exact
Empty literals use the private carrier for private storage and through private
helpers. A direct `empty.size` in the same application reads from the runtime
owner. A checked `Sequential<Nothing>` or `List<Nothing>` view keeps the public
carrier. At a checked crossing, the compiler evaluates the producing
expression once and uses the corresponding canonical empty value for the
destination. No nonempty sequence crosses to the public projection.

The maintained mixed application covers a direct tail read, an inferred tail
local, a returned tail, widened literal storage and return, `empty.empty`,
private operations on the exact public sequential view and the public List
size read. Its stdout also checks that an effectful producer executes once
per use. Its class file contains the private Tuple tail call and public Empty
and List size calls. Separate replay of the reviewer inputs confirmed their
private and public results with the M176 runtime.

The expanded focused CLI case passed in 18 seconds. The canonical clean
offline check passed all 673 fresh cases in **577.3562772 seconds**, retaining
all 671 M175 test identifiers. The matching frozen 680-input manifest hash is
`20478c1e7def94bf41e6531fd90b070d59d3c85a879dd001501aa9648c6878db`.
[Full validation](development-feedback.md#2026-11-24-m176-private-sequence-fix-validation)

The corrected isolated checkout staged all 15 tasks offline in 16 seconds.
It reproduced the same 80-entry runtime JAR at SHA-256
`97f552fab7e34777740e7210ba9c5fd10bf902e686278f8d47333163069e003b`, retained
all 57 predecessor classes, and passed the relocated observer, standalone
application and mixed application with full JVM verification and only
`java.base` available. The replay reconfirmed all 15 Callable signatures
and the artifact inventory. The mixed bytecode and output are under
`build/m176/coordinator/20478c1e7def94/products/`.

## 2026-11-24 independent round 2 and Empty guard fix

Independent review reproduced a `ClassCastException` after a successful
`is Empty` statement guard on a public Sequential or List. When an application
also selected private sequence support, it computed the narrowed binding's
carrier from the static Empty type and cast the public snapshot to a private
interface. The detailed verdict is under `build/m176/review-2/`, and that
candidate's completion evidence is archived under
`build/m176/coordinator/round-2-completion/`.

The guard now preserves the saved reference's representation. A successful
public Empty test binds the runtime Empty type. Its complementary branch
keeps the saved public carrier. Statement, conditional and post-guard binding
use the same choice. Calls on the matched binding use public slots and retain
the existing private operation path when a member is outside the projection.
Projected `rest` retains its public return type in mixed applications.

The extended mixed fixture exercises Sequential and List guards, closure
capture of the exact Empty, its `rest`, a private member on the narrowed
binding, negation with else, a conditional expression and a read after an
early-return guard. Each effectful operand prints once. Separate probes ran
the minimal public Sequential reproduction, mixed Sequential/List and
conditional narrowing, and a while guard. An `assert (is Empty ...)` probe
produced the existing Integer-or-String assertion diagnostic with both the
Character and Empty runtimes.

The expanded CLI case and `LoopCompilerTest` passed in 56 seconds. The
canonical clean offline check passed 673 fresh tests in **575.964425
seconds** and retained all 671 M175 identifiers. The matching frozen
680-input manifests have SHA-256
`278bde13a60a30ba68ff746e18eac39703f344a51528dbe752b102ff39c9ccff`.
[Full validation](development-feedback.md#2026-11-24-m176-empty-guard-fix-validation)

The isolated source replay staged all 15 tasks in 14 seconds and rebuilt the
byte-identical 80-entry runtime JAR at SHA-256
`97f552fab7e34777740e7210ba9c5fd10bf902e686278f8d47333163069e003b`.
It passed the relocated Java observer and the standalone and mixed Ceylon
applications with full JVM verification. The repeated minimal Sequential
guard printed `0`. Its bytecode checks and casts the snapshot to the public
`ceylon.language.Empty` owner. The replay also verified all 15 Callable
signatures, predecessor class hashes and entry inventory. The logs and
disassembly are under `build/m176/coordinator/278bde13a60a30/products/`.

## 2026-11-24 independent round 3 and public List transport fix

Independent review reproduced a private view diagnostic when a checked
`Empty.rest` entered `List<Nothing>` through storage or a direct helper.
The verdict and reproductions are under `build/m176/review-3/`. That
candidate's completion evidence is archived under
`build/m176/coordinator/round-3-completion/`.

The selected Empty refinement returns its receiver. For the verified linked
runtime, the private sequence proof now excludes the exact checked Empty
receiver and result from its view producers. Linked receivers retain the
public Empty carrier through chained `rest` calls. Privately lowered exact
Empty results continue to cross to checked public destinations through the
canonical conversion. General private List transport retains its original
proof and limitations.

The maintained application stores `empty.rest` as `List<Nothing>` and its
bytecode calls public Empty `getRest` and List `getSize`. The mixed test
exercises a guarded local, a chained rest as a helper argument, and an exact
rest returned by a List helper. A separate CLI rejection checks that a
private `Integer[]` tail still cannot escape through a general List local.
The independently compiled producer now returns `empty.rest` as `List<Nothing>`
and the Java observer checks that it is the same empty object. A separate
source-library probe disassembled literal, chained and guarded public
returns with their `List<Void>` signatures and public `Empty.getRest` calls.
All reviewer reproduction paths ran successfully under full verification.
The expanded CLI case and the existing private subsequence rejection case
passed together in 23 seconds.

The canonical clean offline check executed all 27 tasks and passed 673
fresh tests in **580.7835131 seconds**, retaining all 671 M175 identifiers.
The matching 680-input manifests have SHA-256
`b30bda18883c28bc52f1427c620f260b89ca1b13de13cea329bf564e34ba91c7`.
[Full validation](development-feedback.md#2026-11-24-m176-public-list-transport-fix-validation)

The isolated checkout staged all 15 tasks offline in 14 seconds and rebuilt
the identical 80-entry runtime JAR with SHA-256
`97f552fab7e34777740e7210ba9c5fd10bf902e686278f8d47333163069e003b`. The
relocated Java observer and standalone, mixed and guard applications
passed with full JVM verification and only `java.base` available. The
standalone app printed two zeros and the disassembly verified public
`Empty.getRest` and `List.getSize`. The replay reconfirmed all 15 Callable
method signatures, the predecessor class hashes and the entry inventory.
Its logs and disassembly are under
`build/m176/coordinator/b30bda18883c28/products/`.

## 2026-11-24 independent round 4 and closure

Independent round 4 approved the frozen 680-input candidate
`b30bda18883c28bc52f1427c620f260b89ca1b13de13cea329bf564e34ba91c7`.
It verified the 673 passing cases from the 580.7835131-second clean offline
check and the byte-identical 80-entry runtime from the source-only replay.
The reviewer reproduced the private tail, public guard and public List
transport fixes. Independent effect probes verified that a private producer
runs once per public List crossing and that a public indexed read evaluates
the receiver and index once in order. Missing cursor and changed Callable
owners were rejected before publication and the existing output was preserved.
The full verdict and probe artifacts are under `build/m176/review-4/`.
[Clean validation](development-feedback.md#2026-11-24-m176-public-list-transport-fix-validation)

M176 is closed within the approved shared Empty and native Callable scope.
The working inputs and staged Git blobs were checked against the approved
manifest before the authorized local commit. Nonempty Tuple, both branches of
`emptyOrSingleton`, the broader collection hierarchy and the native Callable
capture path remain open in R4.
