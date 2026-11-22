# M128 declaration-site reference variance

## 2026-11-22 implementation

The [approved contract](../../specs/128-reference-variance.md) follows
[M127 closure](milestone-127-reference-refinement-bridges.md#2026-11-22-independent-review-round-2-and-closure).
The gate audit identified `validateTypeParameters` as the backend refusal
for unconstrained ordinary contravariant types and covariant classes. The checker already
relates applied types using variance from the declaration. The backend
continues to validate actuals recursively, cast only the admitted concrete
input adaptation, and dispatch by the checked declaration and substituted
application. No new JVM representation or subtype rules were needed.

The four-package fixture passes widened and narrowed interface and class views
through helpers, locals and an inherited interface default. It composes covariance and
contravariance in both nesting orders, distinguishes receivers and types in
different packages, and checks identity on the widened parcel and box getter. The
classfile checks compare the erased input and getter slots and the cast in
the concrete actual with the generic owner's erased input. Located rejection
checks cover reverse assignments for classes and interfaces, invalid in/out
positions, a same-spelled foreign type, invariant assignment, and unused
optional or Integer actuals. No original language-library files changed.

## 2026-11-22 focused and staged validation

The initial focused run caught a reserved identifier in the optional and
Integer rejection sources, so those sources were rejected during parsing.
After correcting the identifier, the focused run passed seven cases.
That first candidate covered contravariant types and covariant interfaces.
The approved scope also includes covariant source classes. The first fresh
run was interrupted before wrapper exit could be timed. Its input manifest,
partial output and interruption record remain in `build/m128/`.

The corrected candidate adds covariant `Box<out T>`, nested class output,
identity across the widened class helper and additional semantic checks for
the class variance declarations. The focused run includes M127 refinements,
existing invariant/covariant views, protocol negatives and generic projection.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.reference*' --tests '*GenericReferenceCompilerTest.invariantApplicationsRemainLogicalAndCovariantProducerUpcastsWork' --tests '*GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' :cli:prepareCompiler --offline --console=plain --max-workers=2
$sourceRoot = 'jvm/src/test/resources/programs/reference-variance'
$inputs = Get-ChildItem -LiteralPath $sourceRoot -Filter '*.ceylon' -File -Recurse | Sort-Object FullName | ForEach-Object FullName
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $sourceRoot --out build/m128/revised/cli-final --entry app::run $inputs
java --limit-modules java.base -cp build/m128/revised/cli-final/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The corrected focused run passed seven cases in 26 seconds of Gradle-reported
time. The staged compile and isolated class-directory launch exited 0. Stdout
matched all 11 fixture lines, including the receiver tags, widened payload,
both nesting orders and the nested class view. Logs are in `build/m128/revised/`.

## 2026-11-22 frozen candidate

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, the [fresh offline completion command](development-feedback.md#2026-11-22-m128-declaration-site-reference-variance)
exited 0. The wrapper took 585.0646904 seconds and all 577 tests passed.
Two JVM cases extend the existing reference variance family. All previous test
identifiers remain.

The 569 frozen inputs match SHA-256
`a82055eaf224945dfd21c046803701f686f096086d48e0830d0ac29dcdd40594` before
and after the run. Timing, task output, copied XML and input and test deltas
are in `build/m128/revised/`. Independent review is pending.

## 2026-11-22 independent review round 1 and closure

Independent round 1 **approved** the frozen candidate with no findings.
The reviewer reconciled all 569 input paths and hashes and the 577 fresh
results. The staged compiler ran a separate nine-line retained-call probe
with both variance directions combined. It confirmed one receiver evaluation,
argument ordering, inherited default and actual dispatch, and distinct
receivers. A separate well-typed nested stream-covariance application still
received located backend rejection and published no output. The reviewer
preserved inputs and outputs under `build/m128/revised/round1-review/`.

The user authorized one local commit per completed milestone in the batch.
M128 is closed within spec 128. M129 generic owner methods are next. R2
remains open.
