# M30 investigation — ordinal stepping and signed offsets

## 2026-11-17 candidate comparison against closed M29

Initially clean `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc`. M29 executed the original Number defaults on concrete source witnesses and connected the existing Numeric and Comparable paths. Its accepted clean run took 479.8253209 s, with 345 fresh tests, exit 0, and 120.1746791 s below the budget. Those measurements apply to M29. The existing closure covers 26 original bodies, 17 complete files and three additional intact selected-owner files. [Closure](milestone-29-number.md#2026-11-17-milestone-closure) · [Library reuse roadmap](../../specs/language-library-reuse-report.md)

| Candidate | Observable result and dependencies from M29 | Relative cost and follow-on |
| --- | --- | --- |
| **Ordinal + Enumerable with one original scalar getter** | A concrete Step advances through an Ordinal view. Enumerable dispatches to the actual offset and signs its value. Needs bounded covariant self getters, two child refinements and one checked scalar member on Integer. All three owners already have checked source in the distribution. | Moderate. Three defaults and the scalar sign body, with no generic boxing or runtime import. Finishes Integral's second parent and supplies an endpoint capability for future ranges. |
| Native Integer as a generic numeric witness | `times<Integer>(4,5)` through original times. Existing arithmetic uses `long`, while generic Numeric dispatch expects a reference implementing the actual virtual slot. A bounded specialization could preserve the body but changes generic call/closed-value lowering. A boxed witness would need a matched representation and scalar/reference boundaries. Upstream Integer.java also references generated Integral, Binary, Exponentiable and runtime/metadata types. | Larger representation decision. Practical access to existing arithmetic clients with a built-in, zero newly exercised original Ceylon bodies from times itself. The same boundary for Float adds a new scalar domain. |
| Complete Integral | Original modulo handles a non-positive modulus by throwing `AssertionError` with interpolated modulus; otherwise it tests the remainder and conditionally adds the modulus. Divides invokes `(other % (this of Other)).zero`. M29 supplies Number and self narrowing. Needs Enumerable/Ordinal, the source remainder slot/operator, zero/unit and the actual error/construction/text contract. | Combines two parent branches, exception and operator work. Two further Integral bodies after those prerequisites. Eligible for reconsideration once Enumerable runs. |
| Complete Exponentiable | `base^exponent` with two distinct source numeric classes. Requires `PowerOp`, a self case for the base, a second independently Numeric-bound exponent and substitution at the power slot. Existing Number.powerOfInteger does not provide `power(Other)`. | Moderate. Delivers a mixed-type operator and one complete original interface, **zero original bodies**. Useful independent arithmetic follow-on. |
| Only Ordinal, or only Integer.sign | Exact Ordinal-only witness supplies its own next/previous getters. Scalar sign alone adds a single qualified getter on Integer. | Lower cost. Ordinal has zero original bodies; sign alone leaves the first real client unsupported. Both are bounded checkpoints inside the recommendation. |
| Native Java sign implementation or intrinsic for Enumerable | The upstream static `getSign(long)` is self-contained. Copying it into each application's generated code needs a source/import or generation convention. An intrinsic such as `Long.signum` is shorter. | Both could implement the getter's numeric contract. The checked source getter already consists of two comparisons on the existing carrier; selecting it executes a fourth unchanged Ceylon body and carries its source map. No Java native source import, general native selection or permanent ABI is needed. |

**Recommendation awaiting approval.** Select complete Ordinal and Enumerable on exact source witnesses, and only the original `Integer.sign` native-header getter on scalar Integer. Java and Ceylon compare a saved signed long with zero, perform no arithmetic and return the same constants in all three cases. The reversed order of their two tests has no observable effect on this immutable scalar. This equivalence is specific to sign. Other native headers can differ from the JVM implementation, e.g. upstream native `Integer.neighbour` checks overflow. Compiling its header as a general policy would be unjustified. [Spec 030 and acceptance program](../../specs/030-enumerable.md) · [Implementation handoff](../../specs/030-enumerable-implementation-handoff.md)

## Observed baseline

On Windows PowerShell, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, `.\gradlew.bat :cli:prepareCompiler --offline --console=plain` succeeded with 14 tasks up to date. Each case below used a fresh staged CLI process and a fresh output target. All failed compiles exited 1, produced empty stdout and left the target absent.

| Actual M29 probe | Result |
| --- | --- |
| Exact spec program | Typecheck 0. Compile rejects Step satisfaction at 3:1, Ordinal view at 11:1 and Enumerable view at 12:1. |
| Concrete control with the same caller observations | Typecheck/compile 0. Classes and executable JAR each emitted the exact 18-line spec oracle, exit 0, empty stderr. JAR jdeps printed `java.base`. These were ordinary source bodies. None of the four proposed original bodies executed in this control. |
| Standalone scalar getter / direct Ordinal / unused Enumerable alias | All check. `Integer s(Integer x) => x.sign;` fails compile at 1:25; a Point with both Ordinal formals implemented fails satisfaction at 1:1. `import ceylon.language { Steps=Enumerable }` alone fails at 1:26. |
| Renamed source pair / overrides / bound method | `Cursor<out T>` / `Steps<T>` with renamed members, `move(2)` and `gap(other).sign` checks. Compile rejects the constrained interfaces at 1:1 and 2:1 and the refined parameter bridge at 7:86. A class overriding successor with an expression calling a marked function and overriding offsetSign checks but fails at satisfaction. An exact bound `Integer(Step)` from an Enumerable view checks and also fails before publication. |
| Frontend errors / out-of-scope shapes | Renaming formal implementation offset to distance yields missing offset at 3:1; passing 8 to offsetSign yields Integer-to-Step mismatch at 17:51. Both checker and compile report those errors. Valid unused `Enumerable<out Step>` fails backend at 13:1; `Enumerable<Integer>` fails at 1:1, `(17).positive` at 1:25. |
| Alternatives | A complete Integral witness calling modulo and divides checks; compile rejects satisfaction at 8:1. Both `W(2)^W(3)` and distinct `W(2)^V(3)`, where V satisfies Numeric<V>, check and reject PowerOp at 10:26 and 14:26. `times<Integer>(4,5)` checks and fails generic reference admission at 1:25. Engineering costs above are source-inspection estimates. |

An invocation-local Java probe loaded `LanguageBootstrap.load()`. It asserted reciprocal self declarations, the parent application and shared Ordinal refinement roots. The checked getters at Enumerable:78–79 resolve to Enumerable.neighbour; Enumerable:94 resolves its call to Enumerable.offset and its qualified read to the *direct native-header declaration* Integer.sign. The latter's refined root is Number.sign. The checked Integer:466–468 tree contains nested Integer IfExpressions with Integer `This` operands and typed `SmallerOp` / `LargerOp` conditions. Model inspection alone does not run the getter. In a separate scratch Java source, executing the verbatim pinned upstream static `Integer.getSign(long)` on MIN_VALUE, −1, 0, 1, MAX_VALUE gave −1, −1, 0, 1, 1.

| Resource at `language/src/ceylon/language/` | Bytes | SHA-256 |
| --- | ---: | --- |
| Ordinal.ceylon | 2,097 | ebd0df864f4f3bddad7ec6e11a4174b66d1b9beb138914c5048d7c9b4b2e608f |
| Enumerable.ceylon | 3,399 | 8a1a0434750235703fa3f31eaa38cf2de24048880fbce83d3a3dd8595dac57bb |
| Integer.ceylon | 17,980 | c76d6697c08e19a8844fa13b570808f03e3c82a66529f35b930f5764ba273f4b |

All three matched across Fenix resources, staged typechecker JAR entries and upstream blobs at `060c4faecbcf0f334565832354683b4bb1d31e2c`. Only the explicit provenance/reference reads used the sibling checkout. The native method inspected was `language/runtime/ceylon/language/Integer.java` at that revision. No production source, original resource, fixture or test changed. No full suite ran for planning.

## Reproduction

Save the [spec's first block](../../specs/030-enumerable.md#acceptance-example) as `accept.ceylon` in a scratch directory. To reproduce the successful control, drop the `satisfies` clause and the two `actual` markers, and return Step from each view. Define on Step the three ordinary members `shared Step successor => neighbour(1);`, `shared Step predecessor => neighbour(-1);` and `shared Integer offsetSign(Step other) => scalarSign(offset(other));`. Define `Integer scalarSign(Integer n) => if (n<0) then -1 else if (n>0) then 1 else 0;` and replace both direct `observed(...).sign` expressions with `scalarSign(observed(...))`. Save as `control.ceylon`. From ceylon-fenix:

~~~powershell
$p='build/m30-investigation-c78084e'
$src=Join-Path $p 'accept.ceylon' # or control.ceylon
$out=Join-Path $p ('out-'+[guid]::NewGuid())
java -cp 'cli/build/parser/lib/*' cli/typecheck.java $src
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src
# Only for a successful compile
java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out/classes" .
java -jar "$out/app.jar"
jdeps --print-module-deps "$out/app.jar"
~~~

Exact local probe inputs and all CLI commands, streams and exits are in ignored `build/m30-investigation-c78084e/` (`accept.json`, `control.json`, other case JSON, `probe.py`). `OrdinalOwners.java` / `model.txt` capture the model inspection, `bytes.py` the three-way byte comparison, and `NativeSign.java` the native-method experiment. To rerun the owner inspection use `javac -cp 'cli/build/parser/lib/*' -d $p "$p/OrdinalOwners.java"` then `java -cp "$p;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.OrdinalOwners`. The accepted M29 validation remains applicable only to the closed baseline.

## 2026-11-17 broader numerical scope requested

The user asked whether taking on the full numerical part would make faster progress.
The [follow-up investigation](../../specs/030-numerical-scope-investigation.md) traces the
native and library dependencies, records a staged compiler probe and an isolated JVM
native-source probe, and recommends two larger deliveries. The original Ordinal/Enumerable
proposal remains an unapproved alternative. No scope or implementation has been approved.

## 2026-11-17 narrow proposal superseded

The user selected the broader practical Integer/Float direction and asked for the concrete [acceptance contract](../../specs/030-practical-numbers.md) and handoff for approval. See the [new planning record](milestone-30-practical-numbers.md). Ordinal examples remain available for the follow-on numerical protocols.
