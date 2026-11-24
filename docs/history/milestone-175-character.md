# M175 Character across the mixed runtime and iterator boundary

## 2026-11-24 ABI checkpoint and implementation

The [approved scope](../../specs/r4-character-proposal.md) extends M174 at
`07a9ce0`. The mixed builder's `--character` product includes the entire
byte-identical native Character and adds projections of the checked
Comparable, Ordinal and Enumerable declarations. Comparable uses the
existing typed JVM lowering for its defaults. Enumerable projects the
checked calls to `neighbour` and `offset` and the Integer sign operation.
The two companions execute those bodies and provide the native mixin
accessor signatures. Java's Object-first self bounds retain the M174 erased
Comparable slots. Standard javac supplies Character's erased bridges from
its typed refinement signatures. FinalAnnotation uses the original pinned
Ceylon annotation constraint. The two native Util methods retain their
original bodies in a bounded extraction.
[Source paths and adaptations](../../IMPORTS.md#m175-character-and-generic-ordering-and-enumeration)

The first generated product passed an independent javac trial with only that
JAR on the classpath, then the observer ran under `java.base` and printed
`codepoint=128512 offset=-1 supplementary=true`. Disassembly confirmed
`Comparable.compare(Object)`, `Enumerable.neighbour(long)` and
`Enumerable.offset(Object)` use erased signatures alongside Character's
typed implementations. The scratch JAR and disassembly are under
`build/m175/`. The product has 57 classes and 13 resources. Its SHA-256 is
`c6aef00975de3c2c1a6e112f6b13444df34bdba9507e2e16775c578bf2d3192e`.
The product replaces M174's Comparable projection, preserves 49 M174
class byte sequences and adds seven classes and one binding record.
The 51 source rows include six checked byte-identical files for this batch
and separate records for the upstream and extracted Util. The entry record
reconciles the size and SHA-256 of all 69 payload entries. `jdeps --list-deps`
reports only `java.base`.

The Ceylon producer and consumer are separately compiled JARs. The producer
exports `scalar()I` and boxes its supplementary literal through
`Character.instance(I)` when returning `Iterator.next`'s Object. The consumer
invokes `Iterator.next` once in `classify`, distinguishes the real Finished
singleton from null, then unboxes the present Character through
`Character.intValue()I`. A Ceylon application independently calls the shared
Comparable, Ordinal and Enumerable methods through views and executes
Comparable defaults on a Ceylon source refinement. Its artifact has only the
main class and the source refinement.

The independent Java observer sees the supplementary string as one code
point and two UTF-16 units, verifies equality and hash across distinct boxes
and checks the box's defining class in the descriptor. It calls comparison
and enumeration through generic Java views, executes the Enumerable
defaults on a Java refinement and observes the original overflow messages
at both Unicode bounds. It also observes the Ceylon consumer using Ceylon
and Java producers. The Java observer prints `128512 null finished finished`.
[Reproduction commands](../usage/jvm-language-library.md#link-character-through-an-iterator)

## 2026-11-24 focused validation

The first focused invocation exposed two separate regressions. Applying the
Character source pin during the ordinary bootstrap displaced an existing
malformed-source diagnostic. The pin now applies during trusted Character
product selection. The CLI rejection test was requesting an existing output,
which rejected before runtime validation. Separate fresh-output and
existing-output probes now establish the precise linkage diagnostic and
preservation of the prior bytes.

The corrected focused invocation passed in 72 seconds. It included bundled
bootstrap, pinned Character input rejection, linked JVM leaves and environment
objects, independent Integer iteration, Boolean and raw helper linkage, and
the Character cycle. The final focused invocation passed in 24 seconds
after the scalar storage and result-conversion follow-up.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsAbsentCharacterHelperAndChangedEnumerableBeforePublication' :cli:test --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' --offline --console=plain --parallel --max-workers=4
~~~

The builder rejects a missing Util extraction or a changed Enumerable source
before creating a destination. The CLI rejects incompatible and narrowed
`next` declarations, a missing Enumerable companion and a damaged Character
class. No fresh rejected output was published, and the accepted producer JAR
was preserved byte-for-byte.

The isolated product is bounded. String and full collections, arbitrary
descriptors and metamodel conversion, and broader source and runtime linkage
remain open under the [R4 gate audit](r4-gate-audit.md).

## 2026-11-24 initial clean validation and lookup fix

The first clean run exited 0 with 671 fresh passes in 642.3381666 seconds.
It retained all 669 preceding cases and exceeded the budget. The wrapper,
XML and original candidate manifest are in `build/m175/initial/`.
[Timing and comparison](development-feedback.md#m175-character-across-the-mixed-runtime-and-iterator-boundary)

An isolated probe of `emptyOrSingleton(42).size` exposed a new internal
exception when Character protocol selection looked up a union declaration
by Java equality. Protocol selection now uses declaration identity.
Iterator transport also compares the selected application by identity.
The maintained Character case exercises the same expression and requires
the ordinary unsupported diagnostic with no publication.

The revised Character test passed in 20 seconds. The following canonical
clean wrapper passed all 671 cases in 582.5201366 seconds. The evidence
for that intermediate candidate is in `build/m175/lookup-fix-only/`.

## 2026-11-24 independent round 1 and hash-width fix

The reviewer found that the native `Character.hashCode(int)` result stayed
an `int` through an accepted Ceylon Integer multiplication. Multiplying the
two supplementary-character hashes produced `-664535040`. The compiler now
widens the preserved native call before Integer operations consume its value.
The new assertion in the dispatch witness requires `16515334144`, two
calls to the native hash, two `i2l` conversions and an `lmul` instruction.
The other native Character bindings that produce Ceylon Integer already
have `long` JVM results. Integer-valued code points use the original
`getInteger` method. Character-valued conversions and steps consistently
retain the `int` Character carrier.

The final focused Character and builder checks passed in 24 seconds.
The canonical clean offline check passed 671 fresh tests in
**586.1903982 seconds**, retaining all 669 M174 cases. The frozen
669-input candidate manifest SHA-256 is
`20f35670ef5a419443c3c238d0e233afc7a9e22c80151ea962ec4593f078d58c`.
The timing, matching input manifests and archived reports are under
`build/m175/coordinator/`.
[Full validation](development-feedback.md#2026-11-24-m175-hash-width-validation)

## 2026-11-24 isolated source replay and predecessor comparison

The coordinator copied all 669 SHA-256-verified frozen inputs into a
fresh source tree with no sibling checkout, seed runtime or distribution.
Offline `:cli:prepareCompiler --no-build-cache --console=plain --max-workers=4`
executed all 15 staging tasks in 14 seconds. From a separate working
directory, the isolated and working compiler distributions independently
built byte-identical `--character` JARs with SHA-256
`c6aef00975de3c2c1a6e112f6b13444df34bdba9507e2e16775c578bf2d3192e`.
The replay checked every indexed payload length and SHA-256. Of the 50
M174 classes, 49 are unchanged and Comparable was regenerated. The seven
new classes are Character, the Comparable and Enumerable companions,
Ordinal, Enumerable, the final annotation and Util. The new binding record
and updated sources, omissions and entry index account for the resource
changes. The result contains 57 classes and 13 resources. jdeps reported
only java.base.

The isolated compiler separately built the producer, consumer and dispatch
application. The independently compiled Java observer printed
`128512 null finished finished`. The dispatch application printed
`128512 16515334144 true -1 true true true` across seven lines. The
existing asserted-ranking application also ran against the new Comparable.
All three runs used full JVM verification and a java.base module limit.
The command script is `build/m175/coordinator/reproduce.py`; invoke it from
the project root with `build/m175/coordinator/inputs-before.json -- --character`
and a fresh output directory. The logs, disassembly, entry deltas and JARs
are in `build/m175/coordinator/20f35670ef5a41/products/`.

## 2026-11-24 independent round 2 and closure

Round 2 approved the frozen 669-input manifest
`20f35670ef5a419443c3c238d0e233afc7a9e22c80151ea962ec4593f078d58c`.
The reviewer reconciled all artifact hashes and entry sizes, checked source
provenance and verified the clean result of 671 passes in 586.1903982
seconds, retaining all 669 M174 cases. Independent probes exercised
Character? forwarding and narrowing, 64-bit hash arithmetic, generic
inheritance and the Unicode bounds. The five predecessor witnesses ran
against the Character product and produced `invalid` and `null`, `nominal`,
`linked`, `42 null finished finished` and `true true`. Probe inputs and
outputs are under `build/m175/independent-c9e2f235/`.

M175 is closed within the approved Character scope. The approved inputs
were verified against the working tree and the staged Git blobs before
the authorized local commit. The next [empty sequence and native Callable
proposal](../../specs/r4-empty-sequence-proposal.md) awaits approval.
