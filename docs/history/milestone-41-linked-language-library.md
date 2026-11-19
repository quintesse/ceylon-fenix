# M41 explicit consumption of the JVM language slice

## 2026-11-19 scope and implementation

The approved M40–M41 batch authorizes linking the standalone slice from
closed M40 at `272c46bbe6f200d21285364bccd1205cc0439509`. The compiler accepts
one explicit `--language-runtime <slice.jar>`, separately from ordinary Java
dependencies. The supported archive uses the ten reviewed class files,
upstream source provenance and two licenses. Each entry has a SHA-256 pin.
The compiler compares entry contents independent of ZIP order, timestamps
and compression. It rejects manifest and multi-release entries, unexpected
or missing files, and binary collisions with ordinary Java dependencies.
Javac receives a temporary snapshot constructed from the verified bytes.
That snapshot is removed before publication.
[Approved batch](../../specs/jvm-language-library-first-batch.md#m41--consume-the-library-through-the-public-compiler)

The checked pinned native header supplies the identity for `className`.
The compiler lowers positional calls on Null and the original Finished
types directly to `ceylon.language.className_.className(Object)`, with
one argument evaluation and a String result. With the runtime linked,
the original checked Finished class and anonymous class use the external
JVM owners. Source singleton reads and all four stream sentinel comparison
or emission paths share `ceylon.language.finished_.get_()`. String dispatch
on those owners uses `getString()`. Unlinked applications continue to use
their embedded sentinel. Ordinary naming and admission rules still apply
to user declarations and Java input roots.

The Ceylon example exercises the original native function through an
import alias while using its own unrelated function named `className`.
It observes one evaluation of an effectful argument, distinguishes null
data from the end sentinel, and checks identity across repeated exhaustion.
The class-directory and packaged application use the same separately built
JAR under `java.base`. The stream program still stages numeric support
because one selected original Iterable method uses Integer succession.
A second linked program using only the sentinel and native name call
stages no numeric sources. Tests inspect both artifacts to check ownership.
[Usage and runnable example](../usage/jvm-language-library.md#link-the-slice-to-a-ceylon-application)

## 2026-11-19 focused validation

This command passed 20 fresh tests in about 65 seconds. The focused XML is
under `build/m41/focused/`.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders' --tests '*CompileCommandTest.buildsPinnedLanguageSliceAndRunsSeparateJavaConsumer' :jvm:test --tests '*ReferenceObjectCompilerTest.pinnedFinishedHasOneLazyOwnerPerApplicationAndLoader' --tests '*StreamCompilerTest' :typechecker:test --tests '*BootstrapTest' --offline --console=plain
~~~

The relocated compile test builds M40 independently from staged compiler
JARs. It compiles and then runs the Ceylon example separately from class
directory and application JAR with only the external slice on the runtime
classpath. Two independently compiled applications load their own
`Program` classes in separate child loaders and return the same sentinel
owned by the common parent loader. The second app compiled successfully
against a repack of the runtime whose ZIP order and timestamps differ.
The same test verifies that ordinary unlinked compilation still embeds
the sentinel.

The source diagnostics reject an absent runtime flag for native `className`
and a numeric argument with the flag present. Dependency checks reject a
missing or incomplete JAR, tampered provenance, a same-length change to
the native implementation's null-name constant, manifest Class-Path,
multi-release and unexpected entries, and an ordinary Java root with a
duplicate binary owner. Each rejected attempt leaves its output unpublished.
Supplying the slice through `--java-dependency` still fails reserved package
validation.

## 2026-11-19 frozen candidate and completion

The incremental offline suite applies because M41 changes compiler behavior
and the existing CLI test suite while retaining the build and grammar
generation wiring. The PowerShell stopwatch measured **496.6562928 seconds**
through exit 0. All 388 tests ran freshly with zero failures, errors or skips.
The 496 build, code and fixture paths match before and after. Manifest SHA-256
`f129f3bd5438f054f2738ad6323a87ca8d7b2d78030c0cc4ba79578057f35597`.
This candidate awaits independent review.
[Canonical command and reports](development-feedback.md#2026-11-19-m41-offline-completion)

The after-run `python build/m41/relocated.py` replay copied the staged
compiler JARs, launcher and acceptance source to a temporary directory with
its own home. M40 built the slice from those copies. M41 compiled the
example, and two separate Java processes using explicit classpaths under
`java.base` produced the same 14 lines with empty stderr. The runtime JAR
entry fingerprints match M40, and no runtime-owned classes appear in the
application JAR. `javap` confirms the three external method descriptors
`className(Object): String`, `get_(): Finished` and `getString(): String`.
The relocated CLI also rejected `className(0)` with a located diagnostic
and no output. The commands, streams, archive inventories and bytecode
are in `build/m41/relocated/`. No original source input was changed.

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 496 paths to the candidate manifest
and independently counted the 388 fresh test passes in the 496.6562928-second
run. Review verified the class and JAR executions, external dispatch and
loader identity, rejection cases and embedded fallback.

The reviewer independently reproduced the 13 pinned archive entries with
Temurin 25.0.3. The linked application combined the slice with an ordinary
Java dependency and exercised aliased calls, a side-effecting argument
evaluated once, a typed Null local and the Finished getter.

## 2026-11-19 milestone closure

**M41 is closed** under the user's batch authorization. Closure matched the
working tree and Git index to all 496 reviewed inputs, manifest SHA-256
`f129f3bd5438f054f2738ad6323a87ca8d7b2d78030c0cc4ba79578057f35597`.
The reviewed run supplies the completion result for these inputs. The
closure verification is in `build/m41/closure/verification.json`.

[Independent approval](#2026-11-19-independent-review-round-1) ·
[Canonical validation](#2026-11-19-frozen-candidate-and-completion) ·
[Completed batch checkpoint](../../specs/jvm-language-library-first-batch.md#closure-and-reflection-checkpoint)
