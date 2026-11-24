# M171 trusted JVM leaves

## 2026-11-24 implementation and focused validation

Baseline `c39a473be843d998e00d465a6668869b2ad251e5`.
The [approved batch](../../specs/r4-closure-program.md#m171-trusted-jvm-leaves-in-a-linked-runtime)
and [spec 171](../../specs/171-trusted-jvm-leaves.md) define the supported
boundary. The [import record](../../IMPORTS.md#m171-original-jvm-identity-hash-and-infinity)
contains the exact two upstream paths, blobs and byte pins. Neither original
source was edited. The existing ordering inputs and Java adaptations are reused.

The builder checks the selected JVM bodies in the bootstrap model, links their
block-local Java imports through symbols from `java.base` and generates the
runtime call owners. The neutral application checker can resolve an imported
alias to a native overload. The backend normalizes that declaration to its
checked header before choosing the verified JVM binding. The focused oracle
uses aliases for both declarations.

| Original path | New owner | Application JVM descriptor | Target as resolved by the checker | Runtime source location |
| --- | --- | --- | --- | --- |
| `language/src/ceylon/language/identityHash.ceylon` | `ceylon.language.identityHash_` | `identityHash(Ljava/lang/Object;)J` | `java.lang.System.identityHashCode(Ljava/lang/Object;)I` | 22:19 |
| `language/src/ceylon/language/infinity.ceylon` | `ceylon.language.infinity_` | `get_()D` | `java.lang.Double.POSITIVE_INFINITY:D` | 29:19 |

The JVM-leaves JAR has 27 classes and seven resources, SHA-256
`56e08bfd1866d826403549f9d3c74486c3f65ba84bbe273b898fcca460bcd378`.
Relative to [the ordering product inventory](r4-inventory/product.tsv), both
class entries above and `jvm-leaf-bindings.tsv` and `jvm-leaf-source-map.tsv`
are new. `library-sources.tsv`, `library-entries.tsv` and
`library-omissions.tsv` include the additions. All 25 baseline classes and
both baseline license entries retain their digests. Apply this delta to
the [full R4 path inventory](r4-inventory/sources.tsv) for the current omissions.
Both new rows have checked JVM body coverage, with JS branches, documentation
metadata and `Identifiable` runtime type generation recorded as omitted. The
other paths retain their baseline coverage and omission status. R4 stays open.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :jvm:test --tests '*LanguageLibraryBuilderTest' :cli:test --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --offline --console=plain --parallel --max-workers=4
~~~

The wrapper reported success in 30 seconds. Its reports recorded five checker,
twelve builder/JVM and one CLI pass, with zero failures, errors or skips.
The checker covers same-named JS branches, a missing JVM body, an incompatible
JVM body and absent or mismatched real JDK members. The builder rejects missing
or changed input bytes before creating the output parent. The CLI checks a
located error for missing runtime, rejects a wrong-descriptor runtime class
with recomputed entry metadata, checks the application's generated source and
map against both `invokestatic` linkage targets and checks the runtime class
for `System.identityHashCode` followed by `i2l`. The Java observer is compiled
separately against just the runtime JAR and executed with the application and
the relocated runtime in a fresh JVM restricted to `java.base`. It verifies
the hash against the JDK on the same Ceylon object, the raw infinity bits and
where both runtime classes loaded from. The Ceylon application prints two
`true` lines. Focused logs and XML are under `build/m171/`.

~~~powershell
javap -p -s -c -classpath build/m171/probe/leaves.jar ceylon.language.identityHash_ ceylon.language.infinity_
~~~

The descriptor dump in `build/m171/probe/runtime-javap.txt` shows `i2l` at
the hash boundary. `infinity_.get_` contains a `double Infinity` constant
load after javac constant inlining. The binding record and source map give
the checked field identity separately from the constant value.

## 2026-11-24 initial clean validation and review

The clean offline wrapper exited 0 in 991.570407 seconds, with all 663
tests passing. CLI, JVM and checker first ran at +15.996425, +534.879425
and +885.472425 seconds. Gradle ran the independent test projects serially.
Round 1 requested changes to address the timing limit. The reviewer verified
the byte-identical Ceylon sources, original ordering payload and new shared
bindings. The [development feedback record](development-feedback.md#m171-trusted-jvm-leaves)
records the measurements. The first 630-input freeze and reports are under
`build/m171/serial/`.

The second candidate enables project-level scheduling through root
`gradle.properties`, with the existing four-worker budget and per-task fork
limits. The exact clean command and full test selection stay the same. Its
631-input freeze includes `gradle.properties`. The runtime/compiler sources,
test implementation and fixtures match the initial candidate.

## 2026-11-24 revised clean validation

The exact clean offline command exited 0 in 567.4480257 seconds with
663 fresh passes and all previous test identifiers. It ran all 27
actionable tasks, including clean generation, compilation and CLI
staging. The projects started their test work within 1.525 seconds
of one another. The 631-input freezes match before and after.
[Command, measured offsets, counts and manifests](development-feedback.md#m171-trusted-jvm-leaves)

## 2026-11-24 source-only replay

Copied the 631 hash-verified build inputs to a fresh `ceylon-fenix`
directory under `build/m171/source-only/`. This location had no sibling
reference checkout or seed distribution. The following staging command
executed all 15 actionable tasks and exited 0.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The staged builder reproduced the 34-entry runtime JAR and its exact
SHA-256 from an unrelated working directory. The source-launch CLI linked
the Ceylon fixture through that runtime. Standard javac compiled the Java
observer independently against only the newly built runtime, an empty
source path and an empty module path. A fresh JVM restricted to
`java.base` ran the observer with the linked application and runtime. It
printed `true` twice and exited 0. `jdeps --list-deps` reported `java.base`.
Two additional public CLI probes exited 1 with no published output. A user
native declaration received a located admission error, and a call passing
`Integer` to `identityHash` received a located semantic argument error.
The unchanged usage commands, detailed invocation script, replayed streams,
metadata, `javap` and output JAR are documented or archived in
[usage](../usage/jvm-language-library.md#build-and-link-the-jvm-leaves) and
`build/m171/replay.ps1` and `build/m171/replay/`.

## 2026-11-24 independent review and closure

Round 2 **approved** the revised candidate with 631 frozen inputs,
manifest SHA-256
`c82c9c3d7eb3f669c39328dc60f144a2a68ca4f66f63a2534c4f3979788a3a86`.
Project-level scheduling resolved the timing finding from round 1, with
663 fresh passes in 567.4480257 seconds and the same coverage. The isolated
source-only replay reproduced the runtime and the shared call-site evidence.
The milestone closes within [spec 171](../../specs/171-trusted-jvm-leaves.md).
The current R4 program continues with M172.
