# M159 linked Comparable runtime

## 2026-11-24 investigation and implementation

[Spec 159](../../specs/159-linked-comparable-runtime.md) admits the
complete M158 ordering artifact with the existing verified runtime
input. The pins include the exact Comparable and extrema owners and
the three ordering records. The earlier payloads retain their pins.

The checked original Comparable identity selects the external
interface and stable member slots. Generated source witnesses keep
the established erased Object parameters and recover their concrete
checked argument types. The original defaults execute in the runtime
JAR. Local homonymous interfaces keep their source ownership. The
checked smallest and largest bodies remain in the application and
call the appropriate virtual interface slots.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.*Runtime*' --tests '*GenericReferenceCompilerTest.*Order*' :cli:test --tests '*CompileCommandTest.linksBoxedComparison*' --tests '*CompileCommandTest.linksCheckedComparable*' --tests '*CompileCommandTest.invokesOriginalExtremaWithSeparateJavaConsumer' --offline --no-build-cache --console=plain --max-workers=4
~~~

Eight JVM and three CLI cases passed. They check aliased original
Comparable, a homonymous source interface, direct and interface
calls, inherited defaults and a source override, a bound reference,
a generic self-bound function, comparison operators, the existing
Integer interface view and application-lowered extrema. Class
directories and JARs run under `java.base` and have no shadow
runtime classes. Two independent applications share the runtime
interface and case identities under the same defining loader. An
isolated runtime has its own interface and cases. Passing an argument
from the other application's self type to the erased method fails the
existing concrete input cast.

The ordering-specific pre-emission probes covered altered owners,
source, entry and omission records, missing and extra owners,
duplicate ZIP entries and both nonreserved dependency collisions
and reserved runtime-owner inputs. They produced no output.

The staged application probe used the existing capstone as a
compatibility witness with its application-lowered extrema.
Embedded, minimal, boxed Integer, boxed Comparison and boxed
ordering executions printed the same 15 lines under `java.base`
with exit 0 and empty runtime stderr. Only ordering mode omitted
the Comparable source mappings. All five mapped the two local
extrema bodies. The aliased non-self application was rejected at
line 5, column 1 and published no output.

A staged rebuild of the ordering artifact retained the M158 SHA-256
`65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b`.
Recursive jdeps reported `java.base` for the linked application
with the runtime on its classpath. The staged probes and logs are
under `build/m159/`.

## 2026-11-24 completion validation

The fresh offline suite passed 642 tests in 546.2168162 seconds with
exit 0 and zero failures, errors or skips. The matching 615-input
manifests have SHA-256
`4a5e20fd6f4c71b831d63886a8f60ebd11d994d07e4e9859667d342afca6f365`.
All 640 M158 test identifiers remain. The CLI and JVM each add a
case to the existing runtime linkage families.
[Command, environment and coverage](development-feedback.md#2026-11-24-m159-linked-comparable-runtime)

## 2026-11-24 independent review round 1 and documentation fix

Round 1 requested a documentation correction after the original
M151 linked witness produced all 36 expected lines under
`java.base` with the ordering JAR. The usage guide now names both
accepted runtime products for that witness.

The independent named-package probe combined alias-based linkage,
a source subclass, a homonymous interface, a generic bound and an
erased bridge. Existing application-lowered smallest also ran. The
class directory and JAR produced the expected 12 lines under
`java.base` without shadow runtime classes. The sources and outputs
are in `build/m159/review-round-1/`.

The guide correction preserves all 615 frozen inputs, so the 642-test
completion result matches the round 2 candidate. The revised guide
fingerprint is recorded in `build/m159/review-round-2-docs.json`.
## 2026-11-24 independent review round 2 and closure

Independent review round 2 **approved** M159 against `bd39b49`.
The reviewer verified the 615 frozen inputs and reused the 642-test
completion result. The revised JVM language-library guide matched
SHA-256 `ac2d2431c8eb77a723090b26fa3a99384d349e9fa29e1b1fd6a0ba59cb2b8408`.
Closure matched the staged inputs and guide to the approved candidate.
