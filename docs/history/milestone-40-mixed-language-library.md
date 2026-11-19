# M40 standalone mixed-source language-library slice

## 2026-11-19 approval and boundary

The user approved the M40–M41 batch and authorized local commits following
independent review and verified closure of each milestone. The baseline is
closed M39 at `f271fa69cf9afeb52ab2f6d7f5eb47fe94900ef5`. M40 builds the
slice and exercises it from separately compiled Java. M41 will add explicit
library binding to Ceylon applications.
[Approved batch](../../specs/jvm-language-library-first-batch.md)

## 2026-11-19 implementation and focused validation

The library entry point checks the packaged bootstrap through the existing
semantic pipeline. It verifies the source digests of `Finished.ceylon`,
`className.ceylon`, and `annotations.ceylon` and checks the selected declarations
against that invocation's language model. The verified literal from the
original `finished.string` refinement uses the scalar backend's String lowering
and Java expression emitter. Java emission gives the sealed abstract
`ceylon.language.Finished` its `String getString()` contract and the only
permitted subtype, `ceylon.language.finished_`, a private constructor and one
static instance accessible via `Finished get_()`.

The original checked `className` header is shared, native and parameterized
by one `Anything obj` argument with result `String`. Isolated javac compiles
the full original Java source and checks its public static
`className(Object): String` JVM binding before publication. The two Java
annotation interfaces come from the checked original optional annotations.
Both inherit the legacy projection's `RUNTIME` retention, `@Ignore` marker
and Java targets `TYPE`, `FIELD`, `METHOD`, `PARAMETER`, and `CONSTRUCTOR`.
`SharedAnnotation$annotation$` has no members.
`NativeAnnotation$annotation$.backends()` projects the checked `String*` parameter
as `String[]` with an empty default. Annotation-class implementations and
constructors, other projected annotations, broader Ceylon model metadata and
metamodel loading are outside this artifact.

Application source admission still reserves `ceylon.language` and rejects
user native declarations. The existing application backend keeps its embedded
sentinel. A separate library entry point takes only a fresh output path and
uses packaged compiler resources. JDK 25 javac runs with empty class, source,
module and annotation-processor paths, processing disabled, and the explicit
source files staged for this invocation. The builder packages classes,
license notices and upstream SHA-256 provenance before a non-replacing
publication step. [Build and consumer instructions](../usage/jvm-language-library.md)

The three Ceylon inputs were compared byte-for-byte with their existing
upstream blobs. The six Java source files and two license files were copied
directly from revision `060c4faecbcf0f334565832354683b4bb1d31e2c` and each
copy's Git blob hash matched that revision. The original
`language/runtime/ceylon/language/className_.java` has SHA-256
`01ecff360f33224864e52d170a169defe3f4e4d45083f6f3646da7d07830c25f`.
Provenance inspection used the sibling checkout to read Git objects. The
compiler build and Java consumer used the checked-in sources or staged
JARs. [Source and license inventory](../../IMPORTS.md#m40-mixed-source-language-library-slice)

The focused command passed with six fresh tests. XML is under
`build/m40/focused/`.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.buildsPinnedLanguageSliceAndRunsSeparateJavaConsumer' :jvm:test --tests '*LanguageLibraryBuilderTest' --tests '*ReferenceObjectCompilerTest.pinnedFinishedHasOneLazyOwnerPerApplicationAndLoader' :typechecker:test --tests '*BootstrapTest' --offline --console=plain
~~~

The relocated Java process used the new JAR and consumer classes alone and
printed `finished`, `ceylon.language.finished_`, and
`ceylon.language.null_`. Two Java consumers obtained the same sentinel
from the defining loader. Reflection checked the two projection interfaces
and the metadata on the native class and method parameter. The test also
verified the complete artifact inventory and preserved the first output
on a repeated build attempt. Focused rejection cases covered a missing Java
metadata source, modified native Java source, modified Ceylon native header
and missing Ceylon annotation declarations. The existing in-application
sentinel and per-loader behavior also passed.

## 2026-11-19 frozen candidate and first clean run

The 494 code, resource, build and fixture paths matched before and after the
clean run. Input manifest SHA-256
`349d12ea463479838586387ef0f314b4a21ae0b3fbc60d9fcf6f24f5e1a54c3f`.
The baseline is closed M39. Manifests, wrapper output, command timing, copies
of all XML, test inventory and added coverage are under `build/m40/`.

The initial clean offline invocation regenerated the parser and AST, staged
the compiler and passed all 387 fresh tests. The wrapper exited 0 in
600.8929938 seconds, above the 600-second limit. The case timings for the
three added tests total 3.977 seconds. The first run cannot establish
in-budget completion. [Full command, counts and timing](development-feedback.md#2026-11-19-m40-first-clean-offline-run)

## 2026-11-19 relocated product replay

From the project root, `python build/m40/relocated.py` copied the staged JARs
to a temporary directory with its own home and empty Java source and module
paths. The script invoked the trusted builder from those copies. It compiled
the Java consumers in separate javac invocations and ran them in a fresh
process with the library JAR and their classes on the classpath. The
consumers shared one instance and printed the three expected lines. Both
runtime module limiting and `jdeps --print-module-deps` confirmed `java.base`.
The emitted JAR's SHA-256 was
`25339f258b93479f1781ee52bc4e8c6ff3ea10b75770ae44be26f4f0aca4ed55`.

In the relocated copies, changing the JVM native parameter from
`java.lang.Object` to `java.lang.String`, deleting the required
`TypeInfo.java` metadata source, and changing the native header's
`Anything obj` to `String obj` each produced exit 1 and no JAR. The ordinary
compiler rejected a user native header with exit 1 and source in the reserved
`ceylon.language` package with exit 2, with no application output in either
case. The exact subprocess commands, stdout, stderr, javap output, archive
inventory and built JAR are in `build/m40/relocated/`.
`build/m40/upstream-and-staged-provenance.json` records the 11 original
input comparisons and staged resource retention.

## 2026-11-19 in-budget clean retry

The same frozen inputs passed the same clean offline command in
**599.411425 seconds** through exit 0. The run was 0.588575 seconds below the
600-second limit. All 27 actionable tasks executed and all 387 tests ran
freshly, with zero failures, errors or skips. All four input manifests from
both runs match. The relocated replay was completed between the runs.
This candidate is awaiting independent review.
[Canonical timing and reports](development-feedback.md#2026-11-19-m40-clean-offline-retry)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 494 inputs to manifest SHA-256
`349d12ea463479838586387ef0f314b4a21ae0b3fbc60d9fcf6f24f5e1a54c3f` and
independently counted 387 fresh passes in the 599.411425-second clean retry.
The review verified all 11 upstream blobs, the JAR inventory and license
files, and the relocated build and Java consumer evidence. An independent
probe confirmed rejection of a compiled native class with the wrong binding.
The review found no actionable issues.

## 2026-11-19 milestone closure

**M40 is closed** under the user's batch authorization. Closure matched the
working tree and Git index to the reviewed 494-input inventory and SHA-256
manifest. The clean retry supplies the completion result for those inputs.
M41 follows with explicit Ceylon application binding to the slice.

[Independent approval](#2026-11-19-independent-review-round-1) ·
[Canonical validation](#2026-11-19-in-budget-clean-retry) ·
[Approved batch](../../specs/jvm-language-library-first-batch.md)
