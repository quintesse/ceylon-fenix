# M177 public one-element Tuple

## 2026-11-24 native dependency checkpoint

The user approved the [M177 scope](../../specs/r4-one-element-tuple-proposal.md)
from the closed M176 product. The full native Tuple depends on collection mixins,
shape operations, Java object serialization and Ceylon graph serialization.
Its private cursor constructor reads an element descriptor from the enclosing
Tuple. The upstream computation uses `Metamodel.getTypeDescriptor`, a metamodel
query for the iterated type of the tail and descriptor union. For this shape,
the canonical Empty contributes bottom, and the only remaining element and
first descriptor is that of the sole payload.

Against the 80-entry M176 product, javac 25.0.4.1 compiled a provisional Sequence
interface and the selected native Tuple with `--release 25 -proc:none
-implicit:none` and empty source and module paths. A parameterized `Sequential<?>`
Rest bound failed javac because the inherited rest signatures use
`Sequential<Element>` and `List<Element>`. The extracted native getter uses a
Java raw Sequential bound, while Ceylon checking verifies the full Rest bound
and the native constructor requires the canonical Empty. This retains the
ordered Java parameter declarations and the generic native `getRest` result
without editing earlier classes.

A separate javac invocation built the initial Java observer against that
projection and the M176 JAR. It ran with `-Xverify:all --limit-modules java.base`
and checked payload and tail identity, null bounds, two independent cursors,
stable Finished, ordered Tuple descriptors and BaseIterator's element argument.
The payload controls used a boxed Integer and U+1F642 Character. The probe
sources and outputs are under `build/m177/native-probe/`.
[Source selection and provenance](../../IMPORTS.md#m177-public-one-element-tuple)

| Native selection | Projection |
| --- | --- |
| Initializer and backing fields | Retain the native descriptor and value argument order and the one-item `makeArray` expression. The constructor validates the canonical tail and actual descriptors. The original forwarding constructors, copy and flatten branches, and stored `$reifiedElement` field are outside the projection. |
| `getFirst`, `getSize`, `getFromFirst`, `iterator` | Retain the original method bodies. |
| `getRest` | Retain the original `getSize()==1` branch body, with the constructor establishing its condition. The branches for longer arrays and tails are omitted. |
| `$getType$`, `computeType`, `$getElementType`, `$getReifiedElement$` | Retain the original synchronized soft-reference cache. Specialize reverse descriptor accumulation to one item, replace metamodel lookup with the two native payload controls, and retrieve the first ordered descriptor argument for the cursor. |
| `TupleIterator` | Retain its constructor, index field, `next` and `toString` bodies. Adapt the tail cursor's generic type for the canonical Empty representation. |
| Remaining methods and metadata | Omit the collection mixins and shape operations, Java object serialization interface and UID, and the Ceylon serialization annotation, constructor, member handling and graph hooks. |

## 2026-11-24 implementation checkpoint

The `--one-element-tuple` product uses the byte-pinned Ceylon declarations and
the extracted native Java resource. It validates the selected ABI and executes
both descriptor controls before publication. The compiler emits three ordered
nominal constructor descriptors. It selects public slots for the checked
one-item Tuple and `Sequence<Integer>`, including `Iterator<Integer>.next`.
The mixed application carries public Integer reads into its private scalar and
cursor representations at the expression boundary. A private tuple's one-item
tail still uses the private carrier when read directly or stored in an inferred
local.

The independent Ceylon libraries compile against the explicit runtime product.
The Java observer checks reference identity and the JVM owners through both
libraries and through the native Integer and Character controls. The mixed
application checks constructor operand order, public and private member calls,
and native cursor narrowing. The maintained CLI case also rejects unsupported
element and tail applications, a missing native cursor and a substituted
Sequence entry while preserving previously published output.
[Reproduction commands](../usage/jvm-language-library.md#link-the-public-one-element-tuple)

## 2026-11-24 focused validation

The linked Tuple, Empty and Character CLI cases passed alongside the existing
private `TupleCompilerTest` and `LanguageLibraryBuilderTest` in 66 seconds.
The original `Sequence.ceylon` and `Tuple.ceylon` each match their pinned
upstream blob byte for byte. The native Tuple extraction is 6,230 bytes from a
55,261-byte upstream file. The comparison and both hashes are recorded in
`build/m177/coordinator/pinned-source-comparison.json`.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries' --tests '*CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' :jvm:test --tests '*TupleCompilerTest' --tests '*LanguageLibraryBuilderTest' --offline --console=plain --parallel --max-workers=4
~~~

## 2026-11-24 clean validation

The canonical clean offline check ran all 27 tasks and passed 674 fresh
tests in **613.8715272 seconds**. All 673 M176 test identifiers remain.
The 687-input manifests match SHA-256
`c5c7e53f01b93597c456ab513ac11bab4bb7312fbf9b2d650ad612b4e3a05624`.
The timing, command log and test report archives are in
`build/m177/coordinator/round-1-completion/`.
[Full validation](development-feedback.md#2026-11-24-m177-completion-validation)

## 2026-11-24 isolated source replay

The source-only replay staged all 15 compiler tasks offline in 16 seconds.
The isolated source tree contained the 687 frozen inputs and had no sibling
checkout, prebuilt compiler, or seed runtime. The working and isolated
distributions built byte-identical 84-entry products with SHA-256
`163a2ca6b05b1d70c663a8c98eb9c30ad620a4ab7d799f728b8c4a1f4bf8d48d`.
The isolated distribution rebuilt the byte-identical 80-entry M176 product as
well. All 66 predecessor classes match. The one-element product adds Sequence,
Tuple, its cursor and the binding record. The source, entry and omission
records change. The replay verified all 83 indexed entry hashes and lengths.
`jdeps` reported only `java.base`.

From a separate directory, the isolated compiler linked independent Ceylon
producer and consumer JARs against the relocated product. Their only classes
are their published owners. `javap` verified the public constructor's three
descriptor slots, the producer's ordered generic result, the consumer's
interface and instance calls, and the native cursor's `BaseIterator`
constructor and `Util.toInt` calls. The Java observer and mixed Ceylon
application ran with `-Xverify:all --limit-modules java.base`. The observer
printed `one same null empty finished Integer Character`.

The logs, bytecode and inventory are under
`build/m177/coordinator/c5c7e53f01b935/products/`.

Two additional application probes constructed `Tuple(42,[])` and
`Tuple(42,empty)` with inferred type arguments. Each printed `1`. A third
probe declared `Sequence<Integer> items = [1,2]`. With the staged compiler
and the rebuilt M176 JAR, it printed `2`. With the M177 JAR, lowering
diagnosed the assignment as an unsupported public Tuple transport. The
explicit private sequence declaration is a representation-selection gap
for review. The frozen inputs and clean-run evidence are unchanged.

## 2026-11-24 independent round 1 and representation fix

Independent review required changes on the 687-input candidate. The compiler
used the checked sequence and cursor types to choose their JVM carriers. That
selection rejected some existing private values and let private operations on
the public Tuple reach Java emission. The review also reproduced regressions
in one-item literal reads, slicing and traversal. The verdict and its source
cases are in `build/m177/review-1/`.

Applications now use the private path for ordinary tuple literals and for
private sequence and cursor transport. A checked explicit native constructor
produces a public Tuple. A binding initialized by a public Tuple, Sequence or
cursor keeps the corresponding public carrier. Public cursor opening also
retains its public result in a program that uses private cursors. Separately
compiled source libraries keep their selected public signatures and one-item
literal construction. Member reads, indexed spans and traversal outside the
public projection now fail at the originating source with a lowering diagnostic.

The maintained mixed program covers explicitly typed private Sequence and
Iterator locals, widened tails, a private helper returning a one-item tuple,
one-item last, one-item slicing and paired traversal controls. It also checks
the public constructor and public next call. A separate rejection input checks
the public last, slice and traversal diagnostics. Independent repeats of the
review cases and their output are in `build/m177/round-1-fixes-final/`.

The affected public Tuple, Empty and Character CLI cases, private Tuple and
Sequence tests, and builder tests passed together in 71 seconds.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries' --tests '*CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' :jvm:test --tests '*TupleCompilerTest' --tests '*SequenceCompilerTest' --tests '*LanguageLibraryBuilderTest' --offline --console=plain --parallel --max-workers=4
~~~

The corrected clean offline check passed all 674 fresh tests in
**619.0117047 seconds** with matching 687-input manifest SHA-256
`c39d45191429e88d4c4006ea5b7a6becf433c83a5bec32b197fc6791ed0d0b64`.
[Corrected validation](development-feedback.md#2026-11-24-m177-private-representation-fix-validation)

The corrected source-only replay staged all 15 tasks in 17 seconds. It
reproduced the same 84-entry product at SHA-256
`163a2ca6b05b1d70c663a8c98eb9c30ad620a4ab7d799f728b8c4a1f4bf8d48d`.
The 66 predecessor classes remained byte-identical. The relocated observer and
expanded mixed application passed with full verification and only `java.base`
available. Disassembly confirmed the public Tuple and cursor calls and the
private Tuple tail call. The logs, bytecode and inventory are under
`build/m177/coordinator/c39d45191429e8/products/`.

~~~powershell
python build/m177/coordinator/reproduce.py build/m177/coordinator/inputs-before.json --output build/m177/replay
~~~

## 2026-11-24 independent round 2 and closure

Independent round 2 approved all 687 frozen inputs at SHA-256
`c39d45191429e88d4c4006ea5b7a6becf433c83a5bec32b197fc6791ed0d0b64`.
It reran the seven private representation controls and confirmed the public
and private member references in the mixed application. Additional probes
checked chained public calls, saved cursor results, construction with a
canonical Empty obtained from a private tail, and located rejection of
unsupported public operations. The reviewer verified the 674-test clean
check and reran both relocated witnesses against the byte-identical 84-entry
runtime. The verdict and probe artifacts are under `build/m177/review-2/`.

M177 is closed within the approved one-element Tuple scope. The working
inputs and staged Git blobs matched the approved manifest before the
authorized local commit. M178 is next in the approved batch.
[Clean validation](development-feedback.md#2026-11-24-m177-private-representation-fix-validation)
