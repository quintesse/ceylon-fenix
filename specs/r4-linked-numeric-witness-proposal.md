# Proposed R4 numeric witness batch after M192

Proposed on 2026-11-25 against `d647ab0`. M192 established a verified
runtime Float owner and original Singleton transport. Its 41-line scalar and
50-line combined oracles pass with the 110-entry runtime. This batch would
move the scalar witness's remaining application-local Byte behavior into the
explicit runtime, close the original Byte implementation, and exercise Byte
through shared collection dispatch.
The user approved M193–M197 on 2026-11-25 for implementation,
independent review and local closure commits.
[M192 closure](../docs/history/milestone-192-float-singleton.md#2026-11-25-independent-round-2-and-closure)

## M193. Publish Summable and Invertible

Generate the linked Summable and Invertible protocols from their original
units. An independently compiled source implementation supplies addition and
negation and inherits the original minus body. Call that default from
Ceylon and verify its interface dispatch and evaluation order with a Java
observer. Reject invalid self-type substitutions and incompatible linked
descriptors. Preserve existing source Numeric behavior and both M192 oracles.

## M194. Publish Binary and its default argument

Generate the original Binary declaration, inherited clear body and set
default provider. Use a source implementation that inherits clear. Verify
that clear passes false, that omitted set passes true, and that an effectful
index is evaluated once for omitted and explicit arguments. Observe the
runtime interface calls from a Java consumer. Reject incompatible linked
slot and default-provider descriptors. Broader Integer and Float protocol
linkage is outside this milestone.

## M195. Close the original native Byte implementation

Compile the complete pinned Byte implementation against M193–M194 and the
existing Enumerable contract. Try the unchanged Java input first and
justify any bridge and metadata adaptations against the pin. Check the
result against the original Byte declaration and inventory,
including Enumerable refinements and the JVM helper methods. Exercise
congruence, signed and unsigned values, shifts and bit indices at boundaries,
boxed equality and hash, wraparound enumeration and omitted versus explicit
set arguments through real runtime slots. Link the unchanged scalar fixture
to the runtime Byte and inspect the calls and application inventory. A Java
observer checks all 256 carriers and constructor wrapping at long boundaries.
Preserve the private ByteValue behavior for standalone scalar compilation
and the Float/Integer equality regressions. A javac or ABI failure must
preserve previously published outputs. This closes Byte as an implementation
group within the slice.

## M196. Transport Byte through the original Singleton

Reuse the M192 path with separately compiled producer and consumer
libraries. The consumer must recover a Byte through both `first` and the
original cursor, dispatch a Byte operation, and see canonical Finished
on repeated exhaustion. Check the same boxed payload and nominal descriptor
in an independent Java observer. Use equal independently boxed values
and negative or wrapped payloads to expose carrier or conversion mistakes.
Check rejection of incompatible generic arguments and preserve private
scalar behavior and the M192 Float transport. Broader Byte collections
and wider generic linking are separate work.

## M197. Replay the two witnesses with the expanded numeric runtime

Use the same independently rebuilt runtime for the unchanged scalar and
combined oracles, and extend the existing combined fixture with the admitted
shared numeric calls. Inspect emitted calls and the defining artifact of the
Byte and Float owners. Replay ordinary and registered launch in a relocated
JVM with explicit inputs and no compiler on the runtime classpath. Compare
the expected and actual class and resource manifests in both directions,
including all newly attributed native, generated and metadata entries.
Exercise missing, conflicting and tampered local inputs. Report surviving
target omissions and the measured dependencies of the next native group.

## Dependencies and validation

M193–M197 run in order. Use the existing
`LanguageLibraryBuilder`, `NativeNumbers`, `LanguageRuntime`, compiler linking
and CLI witness fixtures. Preserve previous verified artifacts and source
provenance. Keep Java adaptation minimal and preserve the original
Ceylon-facing API. The [planning probe](../docs/history/r4-gate-audit.md#2026-11-25-post-m192-numeric-planning-probe)
establishes the initial dependency difference between Byte and Float.
Before proposing the next Float group, measure `Float.sum`'s Array and
List fast paths and iterator fallback. Float parsing and formatting add
separate holder dependencies and remain outside this batch.

Run focused tests during changes, then the development guide's timed clean
offline check on each frozen candidate. Reuse fixture preparation and both
existing witness families. Record fresh tests, wrapper time and runtime
growth against the prior milestone. M192 passed 684 tests in 486.007 s.
The 630-second bound and runtime growth review apply to each milestone.
Close each with independent review and a local commit under approved scope.
[Development feedback](../docs/usage/development-feedback.md)

R4 exit still requires complete trusted JVM source selection, the full mixed
implementation closure, zero temporary class/resource omissions, and both
witnesses running against the independently reproduced complete artifact.
[R4 gate audit](../docs/history/r4-gate-audit.md)
