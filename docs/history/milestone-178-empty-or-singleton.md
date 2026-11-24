# M178 original emptyOrSingleton

## 2026-11-24 implementation checkpoint

The approved M178 scope starts from closed M177 at `e2d9aaa`. The builder
pins the unchanged Ceylon declaration, verifies the generic `Element`
parameter, the `Element&Object` binding of the existence guard and both
tuple expressions. A single runtime method emits that checked conditional.
It returns the canonical Empty for null. The present branch forwards the
same object to the native Tuple constructor with the canonical Empty tail.
[Approved scope](../../specs/r4-one-element-tuple-proposal.md#m178--execute-the-original-emptyorsingleton-function-across-artifacts)

The staged JVM signature is `<Element>(TypeDescriptor, Element) -> Sequential<?>`.
The explicit descriptor is for the closed present intersection in the
`Integer?` application. `@TypeInfo` and the runtime binding record retain
the logical `[]|[Element&Object]` result. The common wildcard view accepts
both `Sequential<Void>` and the Tuple's `Sequential<Integer>` specialization.
The compiler retains a separate carrier identity for the checked positive
element view. Its application bindings and member dispatch preserve public
results and the existing private `Sequential<Integer>` operations.
[Source provenance](../../IMPORTS.md#m178-original-emptyorsingleton)

The Ceylon producer counts evaluations of its optional input. A separate
Ceylon consumer reads both branches through the same Sequential signature
and also calls the emitted original function. The Java observer checks
actual box identity, canonical tail and Empty, bounds, stable cursor
exhaustion and defining owners. A mixed Ceylon application exercises both
branches with effectful inputs alongside the M177 public and private tuple
cases. Tests share their runtime build and launch processes. Bytecode checks
locate the runtime calls and its selected constructor or Empty access.
The focused case also checks wrong element input and a missing function
owner while preserving existing outputs.
[Reproduction commands](../usage/jvm-language-library.md#link-the-original-emptyorsingleton)

## 2026-11-24 focused validation

The combined Tuple and emptyOrSingleton CLI case, the Empty/Callable and
Character CLI cases, and the existing private Tuple, Sequence and builder
tests passed in 69 seconds. A separate application printed `1`, `0` and
`42` using an inferred `Integer?` application, a direct chained rest read,
and a public `is Empty` guard with a narrowed complement. A `nonempty`
control produced a located lowering diagnostic for the bounded public view.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries' --tests '*CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' :jvm:test --tests '*TupleCompilerTest' --tests '*SequenceCompilerTest' --tests '*LanguageLibraryBuilderTest' --offline --console=plain --parallel --max-workers=4
~~~

The unchanged 1,279-byte Ceylon resource matched upstream blob
`2f2c942939f538edc666937f9da2c1850a528ca5`. The comparison and two artifact
witnesses are under `build/m178/coordinator/pinned-source-comparison.json`
and `build/m178/probe/`.

## 2026-11-24 clean validation

The canonical clean offline check executed all 27 tasks and passed 674
fresh tests in **619.2856475 seconds**. The 694-input before and after
manifests match SHA-256
`b5330693531003b91702d71a5d8f20737e141ff58fc58e220d084dab0ab0dc2b`.
[Full validation](development-feedback.md#2026-11-24-m178-completion-validation)

## 2026-11-24 isolated source replay

The isolated tree contained only the 694 frozen inputs and no sibling
checkout or seed artifacts. All 15 staging tasks ran offline in 15 seconds.
The working and isolated compiler distributions produced byte-identical
86-entry runtime JARs at SHA-256
`b8710b5b1c2fc8ee53ffd737310030dd66dbccb90695d8c458ec313e7f2d73c4`.
The isolated compiler also rebuilt the unchanged M177 runtime. All 69
predecessor classes match. The function owner and binding record are new
and the source, entry and omission records change. The replay checked all
85 indexed lengths and hashes. `jdeps` listed only `java.base`.

The independently compiled producer and consumer each publish their two
source owners. Disassembly confirms each optional library's call to the
original runtime method, its generic signature and TypeInfo, and the shared
Sequential calls. The application makes two calls to that method and
retains the previous private Tuple tail call. The relocated observer and
combined Ceylon application passed with full JVM verification and only
`java.base` available. The observer reported the same Integer box, canonical
Empty and Finished, and two total evaluations across the two branches.

The logs, bytecode, inventory and relocated artifacts are under
`build/m178/coordinator/b5330693531003/products/`.

## 2026-11-24 independent round 1 and public Empty widening fix

Independent review found that an `is Empty` guard retained the public
Empty carrier but could not pass it to the common `Sequential<Integer>`
consumer. Transport repeated private stream element checks before reaching
the existing public JVM widening. The source-only reproducer and verdict
are under `build/m178/review-1/`.

The transport check now accepts a proven public Empty or bottom-element
Sequential reference when the checked source type is a subtype of the
selected Integer view. It uses the existing public carrier widening.
The maintained Ceylon consumer passes a narrowed Empty to the common
reader, forwards an exact Empty parameter, and passes `[]` directly. The
Java observer checks the null arm, the present complement, and canonical
identity. The mixed application additionally widens a narrowed Empty into
a public local and continues to use private sequences in the same program.

The expanded CLI case passed in 27 seconds. The original reviewer source
compiled successfully. A direct widening from the native Tuple tail printed
`0` alongside a private two-item sequence that printed `2`. Supplemental
controls kept a private multi-item assignment to an already public binding
and the broader `Sequential<Object>` export outside the selected projection.
Logs and sources are under `build/m178/round-1-fix/`.

The corrected source-only checkout staged all 15 tasks in 17 seconds. It
reproduced the same 86-entry runtime at SHA-256
`b8710b5b1c2fc8ee53ffd737310030dd66dbccb90695d8c458ec313e7f2d73c4` with all
69 predecessor classes unchanged. The relocated observer and combined
application passed with full JVM verification and only `java.base`. The
bytecode, inventory and runtime are under
`build/m178/coordinator/833a32d9721f91/products/`.

~~~powershell
python build/m178/coordinator/reproduce.py build/m178/coordinator/inputs-before.json --output build/m178/replay
~~~

The first corrected clean run passed 674 fresh tests in 643.7432608 seconds.
Its timing exceeded the 630-second limit. The comparison found increases
spread across unchanged CLI and JVM tests. After collecting that evidence
and completing the isolated replay, the same frozen command was retried.
[Over-budget run and timing comparison](development-feedback.md#2026-11-24-m178-corrected-candidate-over-budget-run)

The retry passed all 674 fresh tests in **625.5973674 seconds** against the
same matching 694-input manifest. The isolated replay refers to these same
inputs. The corrected candidate is ready for independent round 2.
[Corrected validation](development-feedback.md#2026-11-24-m178-public-empty-widening-validation)

## 2026-11-24 independent round 2 and closure

Independent round 2 approved all 694 frozen inputs at SHA-256
`833a32d9721f919baaba38c8a630cc6f6a83ef7952d654f332de60ddb55a2a73`.
The reviewer verified the checked public widening in disassembly and ran
an independent Ceylon library with a Java observer. The probes confirmed the
canonical Empty identity through `Sequential<Nothing>` and native Tuple
rest, and the result of passing the narrowed value to the common reader.
The reviewer also reproduced both relocated witnesses under full JVM
verification and matched the 86-entry runtime and all 69 predecessor
classes. The verdict and probes are under `build/m178/review-2/`.

M178 is closed within the approved `Integer?` application of the original
generic function. The working inputs and staged Git blobs matched the
reviewed manifest before the authorized commit. This closes the approved
M177–M178 batch. The next decision is the scope for the separate source-defined
`Singleton`, including a nullable element and its original iterator.
[Clean validation](development-feedback.md#2026-11-24-m178-public-empty-widening-validation)
