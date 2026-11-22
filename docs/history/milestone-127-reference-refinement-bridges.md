# M127 ordinary reference refinement bridges

## 2026-11-22 implementation

The [approved contract](../../specs/127-reference-refinement-bridges.md) follows
the first milestone of the [R2 roadmap](../../specs/r2-closure-roadmap.md).
The M126 probe showed separate refusals for an ordinary erased owner input
and a legally narrower reference result. The [investigation](r2-closure-investigation.md)
also showed that javac already supplies erased return bridges for an exact
applied result.

Lowering compares each ordinary actual with the inherited member applied to
its owner. The JVM family keeps the root's erased input and recovers an
ordinary source reference in the one actual body. Calls and retained adapters
transport arguments through the root slot. The actual declaration owns its
narrow result carrier, so direct calls can immediately use concrete members.
Javac emits a result bridge to the same actual implementation for the wider
interface view. Existing verified protocol paths retain their specialized
carriers. No original language-library source was imported or changed.

The fixture runs across four packages. The successful output begins
`receiver, argument, send, label input, receiver, held`, then exercises the
applied alias, default, retained calls, fixed reference override and distinct
same-named owners. The failing continuation prints `receiver, argument, send`
and raises `ArithmeticException`. A classfile check verifies the root's
`(Object)Object` and `()Object` slots, the actual's `(Object)Label` and
`()Label` methods and the two synthetic forwarding targets. The actual method
contains exactly one `CHECKCAST` to the owning package's Label. The test invokes
the erased entries to verify object identity and checks source-map rows for
the actual parameter and body, getter and inherited default. Unused wrong
actual input and unused String conversion are rejected without artifacts.

## 2026-11-22 focused and staged validation

The related JVM families ran 83 cases. One existing rejection vector exercised
the newly supported concrete source input through `Sink<Text>`. Its nullable
replacement, `Sink<Text?>`, exercises a carrier still outside admission in the
same multi-source rejection case. The other 82 cases passed. This focused replay
then passed the updated rejection case and both new cases and staged the CLI.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.reference*' --tests '*GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission' :cli:prepareCompiler --offline --console=plain --max-workers=2
$sourceRoot = 'jvm/src/test/resources/programs/reference-refinement'
$inputs = Get-ChildItem -LiteralPath $sourceRoot -File -Recurse -Filter '*.ceylon' | Sort-Object FullName | ForEach-Object FullName
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $sourceRoot --out build/m127/cli-probe --entry 'app::run' $inputs
java --limit-modules java.base -cp build/m127/cli-probe/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The staged CLI compilation and separate class-directory execution both exited
0. The 26 stdout lines matched the integrated oracle. The staged compiler
used the explicit local classpath and repository files. The application
process used only the emitted class directory and `java.base`.

## 2026-11-22 initial frozen suite and corrected result selection

The first frozen candidate exposed an existing projection path missed by the
related-family run. Selecting the ordinary source result before the specialized
carrier tried to lower the projected Iterable's open element in the caller's
scope. Both the integrated JVM algorithm test and the CLI source-stream launch
failed. Independent review identified this precedence error.

The corrected candidate handles specialized sequence, projection and replacement
result carriers before choosing the actual declaration for an ordinary source
result. Both existing cases exercise the affected direct and retained projection
paths. The M127 fixture continues to check the concrete direct result.

The first wrapper exited 1 in 537.8123856 seconds. It ran 57 CLI and 353 JVM
tests and reported one failure in each module. The checker task was not scheduled
after the failures. The timing, XML and matching input manifests are in
`build/m127/`. The matching 565-input SHA-256 is
`55fa42e34a885e2643daf89e075d2deb3f5dcfdb1be83f29f96f2b2c7e43914b`.

The corrected focused replay passed four JVM cases and the CLI case in
63 seconds of Gradle-reported time.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.reference*' --tests '*GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

## 2026-11-22 corrected frozen candidate

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, the [fresh offline completion command](development-feedback.md#2026-11-22-m127-ordinary-reference-refinement-bridges)
exited 0. The wrapper took 586.3579665 seconds, and all 575 tests passed.
The two new JVM cases extend the integrated reference family. The original
stream JVM and CLI cases passed with the corrected result selection.

The 565 frozen inputs match SHA-256
`4dc5ac3140536635a4a2a0f4ad02c29b59837db13ecf14b16545edb0a5b67034` before and
after the run. Timing, task output, copied XML and input and test deltas are
in `build/m127/revised/`. Round 2 independent review is pending.

## 2026-11-22 independent review round 2 and closure

Independent round 2 **approved** the corrected candidate with no findings.
The reviewer reconciled all 565 inputs against their frozen SHA-256, checked
the 575 fresh test results and verified that the staged JVM JAR matched.
A separate cross-package probe specialized a generic slot in an intermediate
interface and exercised its inherited default, getter, retained method and
replacing class actual. Its 14-line oracle passed with only the emitted class
directory and `java.base`. Bytecode confirmed the shared erased input slot,
cast and result forwarding. Probe sources, output and disassembly are in
`build/m127/revised/round2-review/`.

The user authorized one local commit when each milestone in the first R2
batch met acceptance. M127 is closed within the application-layout scope of
spec 127. M128 reference variance is next. R2 remains open.
