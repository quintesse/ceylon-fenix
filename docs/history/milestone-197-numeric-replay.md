# M197 expanded numeric replay

## 2026-11-25 Implementation and focused validation

The existing Byte Singleton CLI case now uses its freshly built
`--byte-singleton` JAR for both the unchanged 41-line scalar fixture
and the combined fixture. The combined entry retains the 55-line
M196 oracle and adds ten outputs for Binary set, clear and xor,
Invertible minus, Ordinal successor and predecessor, and Float
transport and equality. The scalar classes and packaged combined
application run through ordinary and registered launch against that
same file under JVM verification with only `java.base`.

The class-file test starts at the generated entry and follows the
seven Byte protocol calls through their application adapter methods.
The adapter reaches `Binary.set(long, boolean)` twice (the checked
Byte default is true), `Binary.clear`, `Binary.xor`, `Invertible.minus`
and both Ordinal getters with interface dispatch to the library.
It also checks the runtime Byte and Float boxing and unboxing calls
and both numeric equality owners in the entry. The independent Java
observer retains the Byte transport checks and adds Float payload
identity, canonical exhaustion and equality and hash across Float
and Integer, with Byte and Float origin checks in both loader modes.
The boxed native Byte case and standalone Float Singleton transport
stay in their existing cases.

The compiler refused a missing Byte owner, a separate explicit Byte
owner in the reserved package, changed Byte class bytes, changed
Byte Singleton binding bytes, and a forged index matching the changed
binding. The compiler pinned the binding against the trusted product
and registered launch rejected the forged index fingerprint. The
refusals published no output and preserved the accepted combined
JAR's complete digest, its staged classes and the scalar classes.
The three affected CLI cases passed in 39.486 wrapper seconds.
The expanded case took 14.041 JUnit seconds in that run.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksOriginalByteOwnerAndPreservesPrivateScalarCarriers' --offline --console=plain --max-workers=4
~~~

[Approved scope](../../specs/r4-linked-numeric-witness-proposal.md#m197-replay-the-two-witnesses-with-the-expanded-numeric-runtime)

## 2026-11-25 Float dependency measurement

The reference revision is `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The pinned native `Float.java` and `Array.java` were copied
byte-for-byte into scratch. Their SHA-256 fingerprints are
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`
and `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`.
The exact original `sum` method was placed in a same-package
probe to use the existing Float box and package-private value
slot. All probes use Temurin 25.0.4.1+1, an empty source and module
path, and only the latest slice JAR on the compilation classpath.

| Input | Exit | Diagnostics | Classes emitted |
| --- | ---: | ---: | ---: |
| Exact original `Float.sum` in the probe | 1 | 2 unresolved references to `Array` | 0 |
| Scratch control containing the original List and iterator paths | 0 | 0 | 1 |
| Scratch control containing only the original iterator path | 0 | 0 | 1 |
| Exact original `Array.java` | 1 | 317, including cascades | 0 |
| Exact original `Float.java` | 1 | 47, including cascades | 0 |
| Exact `sum` probe with exact original `Array.java` | 1 | 319, including cascades | 0 |

The unchanged Ceylon declaration has a loop body. This measurement
covers the native Java body's dependency closure. The List path uses
`getSize` and `getFromFirst`. The fallback uses
`Iterable.iterator`, `Iterator.next`, the canonical `Finished` and
the runtime Float's value slot. A scratch Java runner returned
`-4.25` from the List path on a runtime Singleton and `4.25` from
two Float values and canonical Finished in three iterator pulls.
The original Array branch requires `Array.toArray` and accumulates
`float[]` at float precision and `double[]` at double precision.
Those paths remain unexecuted.

The Array diagnostics include `AbstractArrayIterable`, `BaseIterable`,
`SearchableList`, `IndexedCorrespondenceMutator`, `Entry`, `Map`
and collection companions. The native closure also needs descriptor
operations `intersection`, `getArrayElementClass` and `containsNull`,
`Util.setter`, metamodel declarations and lookup, and serialization
owners such as `MemberImpl`, `Serializable`, and `ReachableReference`.
Metadata prerequisites include `Annotation`, `Annotations`,
`ConstructorName`, `FunctionalParameter`, `NeedsVoidBridge` and the
generated `SerializableAnnotation$annotation$`. No direct resource
lookup appears in either native source. The metamodel and serialization
dependencies still require tracing through their generated metadata
and used resources. The slice already carries the generated language
descriptors and registration index. The pinned language tree has no
separate resource tree. The full Float input also reaches Number/Exponentiable, Iterable
indexed access in its extrema methods, and `parseFloatInternal_` and
`formatFloat_` holders. Parsing and formatting remain outside this batch.

~~~powershell
python build/m197/float-probe.py
~~~

Diagnostic logs and exact scratch inputs are in `build/m197/float-probe/`.
The scoped controls diagnose the dependency boundary. The runtime
product includes the existing Float projection, and this milestone
ships the witness and evidence.
[Target inventory](r4-inventory.md#java-support-and-resources) ·
[Earlier numeric probe](r4-gate-audit.md#2026-11-25-post-m192-numeric-planning-probe)


## 2026-11-25 Clean validation

The clean offline wrapper passed all 688 tests in 524.359 seconds.
The 778 inputs matched before and after at SHA-256
`f8ba76396d6bedc490774197fd4435f5167d8793bdcc72f9c5cc961650bd4943`. The CLI ran 96 tests, JVM ran 421
and typechecker ran 171. The test inventory is identical to M196.
The Byte Singleton case's coverage grew within the same test identity.
[Command, reports and timing](development-feedback.md#2026-11-25-m197-expanded-numeric-replay-clean-validation)

## 2026-11-25 Isolated replay and artifact reconciliation

The exact 778 frozen inputs staged offline in an isolated
checkout without a legacy sibling. The working and isolated builders
made two byte-identical copies of the M196 runtime at SHA-256
`00c1be1c397711f388d1158a627a5458063396a4b077970f1b15f67e12390259`.
The M196 and M197 manifests have zero discrepancies across 92 classes
and 30 resources. The joint class/resource index has 121 rows and
matches every payload entry with its byte length and SHA-256. The
JAR hash covers the index itself. The M192 comparison found this
complete delta in both directions.

| Relative to M192 | Entries |
| --- | --- |
| Added native and upstream Java metadata | `Byte.class`, `Defaulted.class` |
| Added generated declarations | `Summable.class`, `Invertible.class`, `Invertible$impl.class`, `Binary.class`, `Binary$impl.class`, `AliasesAnnotation$annotation$.class` |
| Added binding resources | `additive-protocol-bindings.tsv`, `binary-protocol-bindings.tsv`, `boxed-byte-bindings.tsv`, `byte-singleton-bindings.tsv` |
| Changed classes | `Singleton.class`, `Singleton$Cursor.class` |
| Changed resources | `library-sources.tsv`, `library-entries.tsv`, `library-omissions.tsv` |
| Removed entries | Zero |

The provenance ledger adds the original Byte Java and Ceylon sources,
the original Summable, Invertible and Binary declarations, and the
original Defaulted metadata source. Other runtime class and resource
payloads, including the Float owner and language descriptor resource,
match M192. The prior boxed-Byte runtime also reproduced and correctly
refused Byte Singleton transport. M197 reuses the existing product flag.

The separately compiled Byte producer, consumer and Java observer
reproduced byte-for-byte. Both application class inventories matched
by name and the combined application's class bytes matched exactly.
The scalar had four private helper hash differences in the first
worktree/isolated pair and six in the second. Disassembly showed
synthetic method numbering differences. All 57 final isolated scalar
class hashes match the archived M196 isolated scalar. Both 41-line and
65-line oracles matched from class directories and JARs through both
launch modes, with a runtime path containing a space and percent sign.
The retained 48-line Byte edge fixture and independent Byte and Float Java observers passed. Runtime
classpath inputs were limited to the application, required explicit
fixture artifacts and the relocated runtime. Jdeps reported
`java.base`. The isolated CLI and registered JVM refused nine missing,
conflicting and modified inputs, preserving the accepted scalar and
combined JARs and runtime bytes. The Float probe reproduced against
the new isolated runtime, down to the diagnostic counts and runner
output.

~~~powershell
python build/m197/reproduce.py build/m197/completion/inputs-before.json --output build/m197/replay-final
python build/m197/replay-refusals.py
python build/m197/float-probe.py 'build/m197/replay-final/products/relocated runtime %/language.jar' build/m197/float-probe-replay
~~~

Entry manifests, bytecode disassembly, subprocess logs and receipts
are under `build/m197/replay-final/products/`. The runtime still records
70 projection omission rows. These include partial Float and
collection support, generic descriptors, metamodel and serialization.
R4 remains open for the complete trusted JVM selection, mixed
implementation closure and used metadata/resources, followed by
both witnesses on the independently reproduced full artifact.
[Provenance](../../IMPORTS.md#m195-complete-native-jvm-byte) ·
[Target audit](r4-gate-audit.md#2026-11-25-reassessment-after-the-numeric-replay)


## 2026-11-25 Runtime growth investigation and review handoff

The clean wrapper took 1.333 seconds longer than M196 and 38.352
seconds longer than M192. The four batch CLI cases measured 43.333
JUnit seconds. The 92 carried-forward CLI cases took 466.407 seconds,
down from 471.269 in M192. The expanded case took 14.933 seconds,
up from 12.864 in M196. The 630-second completion bound was met.
The cumulative baseline comparison crossed the timing review threshold.

The isolated replay measured 3.997–5.033 seconds for the runtime
build, 2.797–2.802 seconds for the separate producer compile, and
3.221–3.305 seconds for the extra source-launched scalar compile.
The maintained case uses the in-process compiler for the scalar
and reuses its runtime build, observer compilation and combined
packaging. The added launches and refusals exercise the same-file
and publication guarantees.

Four matched carried-forward cases ran against M192, M196 and M197.
Their summed JUnit times were 41.649, 41.588 and 41.417 seconds.
The expanded case went from 12.330 to 13.868 seconds in the paired
focused runs. The frozen candidate is ready for independent review.
[Runtime growth evidence](development-feedback.md#2026-11-25-m197-cumulative-runtime-growth-investigation)

## 2026-11-25 Independent round 1 and batch closure

Independent round 1 approved the 778 frozen inputs at SHA-256
`f8ba76396d6bedc490774197fd4435f5167d8793bdcc72f9c5cc961650bd4943`
and the clean run of 688 fresh tests in 524.359 seconds.
Review confirmed the 122 payload entries with 121 index rows and
70 projection omissions. The M192 delta adds 12 entries and changes
five. The rebuilt artifact matches M196 byte-for-byte.

The reviewer independently ran both oracles from class directories
and JARs in ordinary and registered modes, along with the 48-line
Byte edge witness, owner observers, refusal checks and Float probes.
The exact M196 compiler independently reproduced variation in private
scalar helper method numbering. Deterministic emission of those
application helpers remains an open reproducibility issue. Review
accepted the matched timing controls as resolving the cumulative
growth finding. The working and staged inputs match the reviewed
manifest.

M197 and the approved M193–M197 batch are closed. R4 remains open
for the full JVM implementation and artifact. Further milestone scope
awaits a separate request and approval.
[R4 reassessment](r4-gate-audit.md#2026-11-25-reassessment-after-the-numeric-replay)
