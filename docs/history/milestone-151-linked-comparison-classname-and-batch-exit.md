# M151 linked Comparison className and batch exit

## 2026-11-24 implementation

[Spec 151](../../specs/151-linked-comparison-classname-and-batch-exit.md)
extends the original positional `className` binding to exact checked
Comparison base and case declarations when the verified boxed Comparison
product supplies them. Lowering checks the argument against its existing
linked reference carrier and passes it through to the unchanged Java
`className(Object)` binding. The scoped checked type, representation,
owner and conversion table is in the spec.

The portable Comparison program keeps its earlier 21 lines and adds
marked numeric selection, a selected arm failure and evaluation cutoff.
A separate linked entry adds `className` on the original Comparison
base and cases, including a marked operand, and retains the existing
Finished, Integer and Null results alongside them. Its three runtime
launches cover classes, a plain JAR with explicit runtime classpath,
and an executable JAR with a manifest classpath. The original program
continues to run with embedded Comparison and with the earlier runtimes.

The compiler tests check application source mappings, runtime ownership,
located rejection in earlier modes and rejection of nullable and
unrelated references before publication.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linkedComparisonBatchExitRunsInClassesAndJars' --tests '*CompileCommandTest.linksBoxedComparisonAcrossProcessesAndApplicationLoaders' --tests '*CompileCommandTest.isolatedComparisonUnitAndRejectedPublication' --tests '*CompileCommandTest.rejectsBoxedSliceChangesCollisionsAndUnsupportedArguments' --offline --no-build-cache --console=plain --max-workers=4
~~~

The final focused run passed all four tests in 41.0338749 seconds
with exit 0 and zero failures, errors or skips. The three linked
launches matched the 36-line oracle with empty stderr and exit 0.
The portable 28-line oracle ran in the earlier modes. The new class
name probes returned located errors and left their output paths absent.

The documented two-source compile and class-directory launch also
matched the 36-line oracle. The staged builder reproduced all three
runtime JARs byte-for-byte against M150. The boxed Comparison JAR SHA-256
remains `5a95b2112bc53e84d0be218ec6f1bdb93d9de074efa7dade1be7a84705b6dd41`.
The focused logs and XML, JAR checksums and documented run output
are in `build/m151/`.

## 2026-11-24 completion validation

The frozen candidate passed 626 fresh tests (69 CLI, 392 JVM and 165
checker) in 479.4634082 seconds with exit 0 and zero failures, errors
or skips. The run retains all 625 M150 test identifiers. The before
and after 615-input manifests match SHA-256
`25d1832f7126e5d1177035336f4aeac6b21a20bc1d96c1f33d370ff617f678fb`.
Run `python build/m151/verify-closure.py` to verify those inputs and
the frozen documentation. The command, environment and report
locations are in the
[development feedback history](development-feedback.md#2026-11-24-m151-linked-comparison-classname-and-batch-exit).

The candidate is ready for independent review against `6644e3c`.

## 2026-11-24 independent review and batch closure

Independent review round 1 **approved** M151 against `6644e3c`.
The reviewer matched the 615 frozen inputs and reused the 626-test
completion result. Closure matched the working and staged inputs
to the reviewed candidate.

The independent program used aliases for the original base, cases
and `className`. It passed an effectful argument through the exact
base, used a narrowed switch arm and reversed the equal case. It
printed the following six lines with exit 0 and empty stderr under
`--limit-modules java.base`.

~~~text
operand
ceylon.language.smaller_
operand
ceylon.language.larger_
operand
ceylon.language.equal_
~~~

The generated call and source map matched the checked program. A
homonymous source declaration received a diagnostic at line 5,
column 11, and published no application. The reviewer confirmed
that all three staged runtime hashes match M150. Probe sources,
generated output and logs are in `build/m151/review-round-1/`.

## 2026-11-24 batch reassessment

M147 and M148 established exhaustive singleton switch statements
and scalar-result expressions. M149 built the original Comparison
owners as a standalone JVM runtime product. M150 linked those
owners into independently compiled applications, and M151 exercised
them through the unchanged native `className` binding. The final
36-line linked witness combines identity, aliasing, reversal,
numeric selection, branch laziness and failure cutoff in all three
approved launch forms. The portable 28-line witness preserves
execution with embedded Comparison and both older runtimes.

The approved M147–M151 batch is complete within these boundaries.
Richer switches, wider result and reference conversions, broader
control forms and the full original library closure remain open
in the R3 and R4 roadmap.
