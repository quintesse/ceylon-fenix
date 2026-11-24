# Proposed M161–M162 · Execute the original `nothing` getter

**Planning baseline** — `9051541`, after M160. The user approved the two application milestones, independent review and one local commit per verified milestone. The batch ends when a packaged Ceylon program evaluates the complete upstream `nothing.ceylon` getter, catches its genuine assertion failure, and shows that a second read creates a fresh failure.

The long-term goal is to run unchanged Ceylon source with ordinary JVM tooling and explicit local inputs. M161 lets a call that always throws appear where a checked application expression expects a value. M162 uses that capability to compile and execute an original library getter in the application. This is a bounded R3 control-flow increment. Standalone publication would require a separate consumer to demonstrate ownership and linkage. An R4 mixed-library build would also require a verified source and native dependency closure and regeneration from pinned inputs. The application batch needs no new runtime product. [R3–R4 roadmap](language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)

### Choice of stage

| Candidate | Observable gain | Dependencies and cost |
| --- | --- | --- |
| `Nothing` results and original `nothing` | A failure can occur at a typed value position, preserve evaluation order through cleanup, and be observed by its Ceylon handler. The getter adds one completely executable upstream source file. | One control-flow feature followed by checked selection of one block getter. Both reuse the assertion class, assertion text and cleanup proved in M152–M156. The original `process.ceylon` also reads `nothing` at lines 171, 448 and 452. Running `process` needs further native and platform support. |
| Standalone `increasing` and `decreasing` | Moves two working comparator bodies into an independently addressable JAR. | The M160 linked probe already executed a direct alias and a closed comparator reference with the expected results. Their source maps still point into the application. Each original file also contains a projected callable and two Entry comparators. Publishing just the two plain comparators adds two standalone bodies and zero complete units. Whole-unit publication also needs callable and Entry contracts. |
| Original `parseBoolean` | A caller can distinguish true, false and invalid input via a standard parser. | A staged frontend probe accepted the caller. Code generation rejected it. The source requires a string-literal switch with an else arm, construction of `ParseException`, the `Boolean\|ParseException` result, ordered presence/type narrowing and an optional Boolean result. A separate literal-switch witness typechecked and failed the current singleton-only switch gate. This is a candidate for a parsing batch with its own witnesses. |

### M161 · Use a non-returning function in a typed expression

Admit a direct call to an ordinary, non-generic top-level application function with checked result `Nothing`, one required positional parameter list, and a body that exits with an already supported explicit throw. Start with a block containing ordinary effects followed by the throw. Accept this call in a return expression, an ordinary positional argument and one arm of an already supported Boolean conditional. Bound the surrounding result or parameter to non-null String, Integer, Boolean or an already executable concrete source class. Require one normally completing arm in the conditional. The typechecker determines assignability and whether control can complete normally.

~~~ceylon
Nothing failAsString(AssertionError problem) {
    print("fail");
    throw problem;
}
String choose(Boolean ok, AssertionError problem) =>
    if (ok) then "ok" else failAsString(problem);
String mark(String text) { print(text); return text; }
void accept(String a, String b, String c) { print("unexpected call"); }
shared void run() {
    value problem = AssertionError("bad");
    print(choose(true, problem));
    try {
        try {
            accept(mark("left"),choose(false, problem),mark("right"));
        } finally { print("cleanup"); }
    } catch (AssertionError e) { print(e === problem); }
}
~~~

The required stdout lines are `ok`, `left`, `fail`, `cleanup`, `true`, in order. Require exit 0 and empty program stderr. The source checker already warns about catching an Error outside the Exception hierarchy. Also put the failing call directly into the middle argument and an Integer return, and exercise a normally completing concrete-reference arm with an identity assertion. An earlier operand and the failing function's own arguments must each run once in source order. The untaken arm, later operands and callee body must remain unexecuted.

Start at `ScalarLowering.scalar`, application-function registration, direct calls, returns, argument adaptation and conditional result selection. Follow the lowered expression through `ScalarIr`, `ExpressionRegions` and `JavaEmitter`. The existing `Kind.BOTTOM` serves sequence and uninhabited-callback contexts and currently prints as `java.lang.Object` in a Java signature. The source property to preserve here is abrupt completion. No successful path may produce a dummy object, null or primitive default, execute an unbox, or substitute the emitter's synthetic epilogue exception for the source exception. Keep any Java implementation signature private to the application. Exercise valid existing stream and callback behavior through the maintained suite.

**Boundary.** Source-library exports, method refinements, higher-order bottom-result callables, generic instantiations, bottom-typed storage/parameters and new throwable types remain separate. A body such as `Nothing wrong() => "value";` must still fail source checking. A well-typed unsupported use must receive a located backend diagnostic before publication. Record the M161 executable result as a compiler prerequisite. It adds no original library unit.

### M162 · Evaluate the original block getter on every read

Use M161 to admit an immutable top-level computed block getter of exact result `Nothing` in an application. Include a renamed ordinary source getter with equivalent behavior to exercise this declaration form. Admit the original getter by checked declaration identity for a resolved read or explicit named import, including an alias. A read compiles the checked getter body into the application once and invokes it on every evaluation. Imports, application startup, and untaken branches must leave the getter unevaluated.

~~~ceylon
import ceylon.language { impossible=nothing }
String pick(Boolean ok) => if (ok) then "ok" else impossible;
shared void run() {
    print(pick(true));
    try {
        try { print(pick(false)); }
        finally { print("cleanup"); }
    } catch (AssertionError first) {
        try { print(pick(false)); }
        catch (AssertionError second) { print(first === second); }
    }
}
~~~

The packaged witness must print exactly `ok`, `cleanup`, `false` on separate lines, exit 0, and produce empty program stderr. Compare an uncaught read against the existing assertion contract. Its error class is `ceylon.language.AssertionError`. Its message is `Assertion failed: nothing may not be evaluated`, the platform line separator, then a tab followed by `violated false`. Verify the library assertion's location at `ceylon/language/nothing.ceylon:21` and a separate application read location in the source map. A source declaration named `nothing` in its own scope must still select its own body. Exercise an unused import or untaken read and a direct unaliased read as focused cases.

* **Provenance.** The bundled `typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/nothing.ceylon` contains one complete declaration at lines 19–22. The 858-byte file has SHA-256 `4a3eb129d7c7ae28d59485a1705cb31b23f3188ee1073bc89c93e7841969282b`. Its Git blob `f794436970a85c5b3d5ab5b864b4bf1df6021cdf` matches `language/src/ceylon/language/nothing.ceylon` at upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. Keep the complete source bytes, header, declaration, annotations and assertion body. Record the new execution in `IMPORTS.md`. A pin failure must prevent selection and publication. The sibling checkout was used only to compare the historical blob.
* **Lowering and source text.** Extend checked bootstrap selection and application value inventory for this declaration. `VerifiedLanguageFunction` currently carries method syntax, while the original declaration is a `Tree.AttributeGetterDefinition`. Use the existing per-invocation checking and pin mechanisms with the correct declaration kind. `ScalarLowering.topLevelValue` currently inventories application attributes and distinguishes stored initializers from computed expression getters. Feed the block to the existing computed-accessor emission and lower its real assertion. M152's `sourceAssertion` looks up source text by display name and the block path excludes library units. Supply the selected verified unit's own text and origin, even when an application input has the same display name. Check the named import, assertion, description and the `false` condition by their checked source identities. Tests should detect a substituted hard-coded throw or cached first-access failure.
* **Ownership.** Run the capstone in an embedded class directory and a packaged application with the existing verified ordering runtime explicitly supplied, under `--limit-modules java.base`. The getter body belongs to the application in both cases. Assert that the embedded application supplies its genuine assertion owner and the linked application uses the verified runtime's copy. Reuse existing packaging checks for the explicit classpath, including checking the actual packaged owner inventory. Report one further complete original Ceylon unit executed and identify its assertion dependency separately.

The admitted block getter may have already admitted effects followed by an unconditional supported throw or a literal-false source assertion, with no path to a result. Ordinary stored attribute initialization and failure caching retain M132 semantics. A normal block getter of another result type, a mutable/settable bottom property, a new general-purpose runtime owner, library API changes, module resolution and native `process` implementation are outside this batch.

### Investigation and validation handoff

On 2026-11-24 the two witnesses above passed the staged M160 source checker on Temurin 25.0.4.1+1. The first compiler run exited 1 with `Unsupported JVM scalar type: Nothing` at the declaration and failing conditional arm. The second exited 1 at the out-of-scope import and at the bottom-typed use. Neither produced an application. Changing only the first witness's declared `Nothing` to `String` gave a successful executable control with the five expected lines under `java.base`. A renamed source block getter failed at its declaration. The invalid `wrong` example failed the frontend. An executed String-returning control with the identical described `assert (false)` produced the specified Ceylon failure class and message with exit 1. These are M160 measurements. The M161 and M162 executions remain acceptance targets.

To reproduce, save either source block above as `probe.ceylon` under `build/next-batch/` and choose a fresh output directory for each compilation. Use the repository's JDK 25 staged CLI (`./gradlew.bat :cli:prepareCompiler --offline` provisions it from local inputs).

~~~powershell
$probe = 'build/next-batch/probe.ceylon'
$out = 'build/next-batch/fresh-app'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java $probe
java -cp 'cli/build/parser/lib/*' cli/compile.java --out $out --entry run $probe
~~~

For the successful String control, launch `java --limit-modules java.base -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program`. Inspect the program's stdout, stderr and exit independently of compile warnings. For the candidate, add focused cases to the existing JVM compiler/conditional and CLI compiler/packaging families. The typechecker/bootstrap family can check pinning and declaration identity without a packaged launch.

Freeze each milestone's code, build and fixtures separately. Normally time `.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4`. If a production build or generator change affecting outputs is required, use the guide's single clean offline completion command. Use one suite invocation at a time. Retain every existing test and packaged launch, then record command, environment, elapsed time through wrapper exit, test totals and coverage changes in `docs/history/development-feedback.md`. M160 passed 643 fresh tests in 554.0447512 seconds, giving 75.9552488 seconds of measured headroom at that baseline. Each new milestone must finish in under 630 seconds on the normal JDK 25 machine. Leave it open if necessary coverage exceeds the budget. [Validation workflow](../docs/usage/development-feedback.md) · [M160 evidence](../docs/history/development-feedback.md#2026-11-24-m160-linked-extrema-and-asserted-ranking)

Finalize M161 against this baseline, validate and independently review it, then use its closed commit as the M162 baseline. Reassess after the original getter runs. Standalone publication becomes a candidate if a separate consumer needs its owner. The broader `parseBoolean` and resource-handling routes remain future decisions.
