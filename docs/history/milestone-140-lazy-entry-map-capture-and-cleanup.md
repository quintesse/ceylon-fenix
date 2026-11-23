# M140 lazy Entry mapping with shared capture and cleanup

## 2026-11-23 investigation and implementation

The [approved capstone](../../specs/140-lazy-entry-map-capture-and-cleanup.md)
ran on the staged M139 compiler at `12924cd95e36b5d6e03be8391396c4bae22be14a`.
The witness previously ran in the disposable overlay under
`build/m138-140-investigation-42f30bf/overlay-capstone/`.

~~~powershell
$fixture = 'build/m138-140-investigation-42f30bf/capstone.ceylon'
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java $fixture
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m140/baseline-out $fixture
java --limit-modules java.base --class-path build/m140/baseline-out/classes org.eclipse.ceylon.fenix.generated.Program
~~~

All three commands exited 0 with empty stderr. The exact 12-line stdout
matched the specification. The source map included the map invocation at
`Iterable.ceylon:409:37`, original indexed production at `1263:27`, and the
`Entry.ceylon` constructor and getters at `20:31`, `25:16` and `28:17`.
The captures and generated application are in `build/m140/`.

The specification source and oracle join the shared stream fixtures. The
new test uses the existing packaged CLI helper and checks all five original
source positions in both published source maps. Compiler and library inputs
are unchanged by the capstone.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.lazyEntryMap*' --tests '*CompileCommandTest.lazyMapRetainsCallbackEffects*' --tests '*CompileCommandTest.originalEntryProducers*' --offline --no-build-cache --console=plain --max-workers=4
~~~

All four focused CLI cases passed in 44.3512629 seconds with exit 0.
The capstone matched the exact stdout, empty stderr and exit 0 in five
launches under `--limit-modules java.base`: embedded classes and executable
JAR, boxed-linked classes and plain JAR with an explicit runtime classpath,
and a boxed-linked executable JAR with a manifest runtime classpath. The
test builds the application through a relocated compiler and isolated home.
The CLI focus also exercised the earlier scalar and Entry map traces and
original Entry producer paths. Focused timing, logs and XML are under
`build/m140/`.

The original resource hashes match their pins.

| Resource | SHA-256 |
| --- | --- |
| `Iterable.ceylon` | `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd` |
| `Entry.ceylon` | `77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144` |

## 2026-11-23 completion validation

The frozen candidate passed 601 fresh tests (65 CLI, 371 JVM, 165 checker)
in 434.2957049 seconds with exit 0 and zero failures, errors or skips. The
new packaged capstone supplements all 600 preceding test identifiers. The
611-input before and after manifests match SHA-256
`5ebf8342f10ca29b61cc9696c06f9f717c4fc47e4498871c3c05efa69ee5196c`.
The command, hardware environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-23-m140-lazy-entry-mapping-with-shared-capture-and-cleanup).

The candidate is ready for independent review.

## 2026-11-23 R3 reassessment

The [R3 roadmap](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
asks for a useful program that maps labeled records through captured code
with observable effects, null elements and an early exception. This witness
demonstrates that behavior with one lazy original indexed stream and map.
The trace covers two successful results, all three increments visible after
the typed failure, cleanup once, and continuation without
requesting the fourth item. The generated application executes the original
source-linked `Iterable` and `Entry` bodies. In its linked form the existing
boxed runtime supplies the native exception classes.

The broader R3 exit remains open. This witness uses a required inline
callback and an eagerly initialized local Integer capture, one original
Entry element shape, and one concrete catch with bounded cleanup. Broader
capture, defaulted and variadic calls, general union and exception handling,
resource lifetime, and the remaining reference conversion audit need their
own acceptance evidence. The full original library closure and its ABI
remain separate work.

## 2026-11-23 independent review and batch closure

Independent review round 1 **approved** M140 against `12924cd`. The reviewer
matched all 611 inputs and reused the frozen run of 601 fresh tests in
434.2957049 seconds.

The independent probe relocated the compiler and used an isolated empty home.
All five Java launches with `--limit-modules java.base` matched the 12-line
oracle with exit 0 and empty stderr, including the absence of a fourth pull
and of `completed`. The reviewer confirmed both source maps, the original
resource hashes and the two exception class owners in the embedded output
and verified boxed runtime. Review inputs and products are in
`build/m140-review-round1/`.

Closure matched the working and staged compiler, build, test and fixture
inputs against the approved manifest. The user authorized one local closure
commit per milestone. M138–M140 close with the packaged witness and the
bounded R3 reassessment above.
