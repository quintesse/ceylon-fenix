# M161 Nothing results in JVM applications

## 2026-11-24 implementation

[Spec 161](../../specs/161-nothing-results.md) admits checked
top-level `Nothing` calls in typed returns, complete ordinary
positional calls and Boolean conditionals with a completing arm.
The lowerer registers eligible declarations by identity and requires
an explicit terminal throw in their checked block. Their private JVM
signature gives the caller a syntactically valid Java throw operand.
The selected function executes the source throw directly and needs
no synthetic epilogue.

Expression regions represent abrupt completion without a result.
In an operand list, the region preserves earlier evaluations and
cuts off the later operands and the call. A lazy conditional assigns
its result only on a completing path. When an enclosing local
initializer exits abruptly, its binding and the rest of that
source statement list are unreachable. A superclass, producer,
or capture region that requires a completing carrier gets a
located diagnostic before publication.

The application fixture starts with `ok`, `left`, `fail`,
`cleanup` and `true`. Further cases exercise a direct middle
argument with an effectful argument of its own, Integer, Boolean
and String returns, an abruptly exiting local initializer and
concrete reference identity. No original language units were added.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' --tests '*JvmCompilerTest' :cli:test --tests '*CompileCommandTest.nothingResults*' --tests '*CompileCommandTest.catchlessFinally*' --offline --no-build-cache --console=plain --max-workers=4
~~~

43 JVM and two CLI tests passed. The rejection test checks that
returning a value from a `Nothing` declaration fails source checking.
Well-typed uses involving a nullable return carrier, two bottom
arms, a named call, bottom storage and a callable value each get a
located backend error. The test guards both emission and publication.

During focused validation, a direct String return hit the pre-existing
stream transport check because String has an Iterable supertype and
Nothing does not have a value to transport. The checked direct return
now uses the non-returning route before the ordinary stream transport
check. The final fixture runs from a class directory and an executable
JAR under `java.base`, with exit 0, empty program stderr and the same 20
lines. Both the throwing source statement and the direct middle
argument have application source map entries.

## 2026-11-24 completion validation

The fresh offline suite passed 645 tests in 559.5254649 seconds with
exit 0 and zero failures, errors or skips. The 618-input before and
after manifests matched SHA-256
`4a49a95859637997f97042af71e2d8a791acd97178b68b70db36f1978143a9bc`.
All 643 M160 test identifiers remain.
[Command, environment and coverage](development-feedback.md#2026-11-24-m161-nothing-results)

## 2026-11-24 independent review round 1

Verdict: **CHANGES REQUIRED**. The reviewer matched all 618 frozen
inputs to the 645-test completion run. Independent staged probes passed
argument sequencing for primitive and concrete reference positions, nested
return cleanup, and located rejection of an abrupt superclass operand.

The compiler published a conditional with two abrupt arms when one arm
wrapped the `Nothing` call as an ordinary argument. The review fixture
`build/m161/review-round-1/both-arms.ceylon` passed source checking and
published Java containing a terminal throw in each branch. The approved
scope requires one normally completing arm. Check both arms after expression
region lowering and report the conditional's source location before
publication.

## 2026-11-24 round 1 correction

The expression region pass now checks both arms after sequencing the
operands. It reports a located backend error at the conditional when
neither arm can supply the joined value. The existing type and syntax
checks still handle two direct `Nothing` arms before region lowering.

The existing JVM regression now covers a direct call paired with a
wrapped call, two wrapped calls, and an executable control with one
wrapped arm. Both rejected programs require the diagnostic at line 3,
column 30 and forbid emission and publication. In the control, the
unused wrapped arm remains lazy, and taking it preserves the source
failure and skips the enclosing call body.

~~~powershell
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' :cli:test --tests '*CompileCommandTest.nothingResults*' --offline --no-build-cache --console=plain --max-workers=4
~~~

The revised focused run passed 13 JVM cases and one packaged CLI case.

The revised fresh offline suite passed 645 tests in 557.1535537
seconds with exit 0 and zero failures, errors or skips. The 618-input
before and after manifests matched SHA-256
`fc68d15da3cbd9821ccfb50f66c3b5f51ca645aa7f35e7f5d2b02ea2e226fbdd`.
All first-candidate test identifiers remain.
[Command, environment and coverage](development-feedback.md#2026-11-24-m161-round-1-correction)

## 2026-11-24 independent review round 2 and closure

Independent review round 2 **approved** the revised M161 candidate.
The reviewer matched all 618 frozen inputs, reused the 645-test
completion result and confirmed that all 643 M160 test identifiers
remain.

Independent staged probes passed source checking. The compiler
rejected the conditional with one direct and one wrapped abrupt arm
at line 4, column 5, and the conditional with two wrapped abrupt arms
at line 4, column 30. Neither compilation published output. The
control with one normally completing Integer arm printed `42`,
`stopped`, `cleanup` and `true` in order under `java.base`, with
exit 0 and empty program stderr. The probe sources and captured
results are under `build/m161/review-round-2/`.

Closure matched the staged inputs and specification to the approved
candidate. M162 starts from the closed M161 baseline.
