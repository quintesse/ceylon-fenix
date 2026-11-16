# M22 — original Comparison cases

**Closed after independent review round 2 and explicit user authorization, 2026-11-16.** The user approved the complete proposal on this date and requested implementation followed by independent review/fix cycles, stopping before closure or commit. Baseline `e0122ba310ddde796bbc2e74b37d835a4c3cb23e`. The user subsequently requested "close and commit"; see the [closure record](../docs/history/milestone-22-comparison.md#2026-11-16-milestone-closure).

Execute the complete unchanged `Comparison.ceylon` as the next executable language unit, with one literal-initialized String property on an enumerated base and a formal getter returning that base. A caller can reverse a comparison through a base-typed reference, read its inherited label and compare singleton identities. The delivered gain is **three original executable getter bodies and one complete file**, bringing the running total to **eight bodies in six complete unchanged files** within admitted domains. The stored constructor parameter and empty case initializers are accounted for separately.

## Starting point

The repository is `E:\ProjectsOther\ceylon\ceylon-fenix`. M21 closed at `32d82b5773fb6a180cae24c09041a51b6f818aad` after independent review approved round one. It supplies empty enumerated bases, stateless singleton cases, proven `Object.string` refinements, per-application/per-loader lazy ownership, and all five executable originals (`not`, `and`, `or`, `identical`, `Finished`). Its clean run passed 315 tests in 437.261 s.

The investigation used clean `main` at `e0122ba310ddde796bbc2e74b37d835a4c3cb23e`. This accepted maintenance commit replaces the expression record with a sealed interface and 22 records. It keeps the M21 language contract. Its clean run passed 316 tests in 544.806 s. The subsequent same-host comparison passed in 550.563 s on the pre-refactor inputs and 523.690 s on the restored refactor. All three numbers are historical measurements. Planning used focused probes on HEAD.

## Candidates compared

Costs below describe implementation surface relative to this checkout. Expected outputs are acceptance targets.

| Candidate and executable caller | Dependencies and relative cost | Gain and follow-on |
| --- | --- | --- |
| **Comparison** · `reverse(smaller).string` → `larger`, `reverse(reverse(smaller)) === smaller` → `true` | Moderate. Reuse M21 case identities and holders, constructor-backed String storage from ordinary classes and checked dispatch. Add literal super arguments, inherited concrete storage, a formal class getter and its reference-returning refinements, plus a four-declaration unit pin. | Three original bodies, one complete file. Gives comparison producers and consumers a real three-valued result. `Comparable` operators and algorithms can build on it. |
| **Select identity from functions.ceylon** · `identity<String>("A")` → `A` | Smallest. The generic calling convention already executes a user equivalent. Establish a new trust boundary for one selected declaration and its metadata in an intact multi-declaration file. Selection must leave sibling `noop` unavailable. | One original body, zero complete files. Useful for later partial-unit linking. Completing `noop(mark())` with its observable argument effect adds variadic `Anything*` evaluation, a sequence/domain policy and a distinct calling-convention decision. |
| **Iterator<String>** · A user `Once` returns `"A"`, then `finished` twice. A caller observes `A / finished / finished` through `Iterator<String>`. | Larger. M21 supplies the sentinel. The original interface declares `Element\|Finished next()`. Execution adds a union carrier, type narrowing on a single evaluation, generic substitution/variance and verified interface selection. Start with a disjoint String element domain or decide how null-as-data and overlap with Finished work. | One declaration-only file, zero original algorithm bodies. A useful first iterator protocol for user implementations. Iterable, looping and original stream algorithms require further work. |
| **Constrained addition** · `plus<String>("A","B")` → `AB`, or a user `Word` implementing `Summable<Word>` returns another `Word` | Larger. `plus.ceylon` uses `given Value satisfies Summable<Value>` and `x+y`. `Summable.ceylon` adds a self case, recursive bound and formal `plus`. Generic dispatch needs a genuine parameter/result adaptation, and the String caller needs a faithful operation bridge. | One original function body/file and the declaration-only Summable unit if both are admitted. Opens source-level algebraic operations. |

Comparison fits between selection-only work and protocol work. All three executable bodies call only `this` or another case value. Its `see(interface Comparable)` is a metadata dependency. Choosing Comparison puts a useful result type under execution without deciding the generic comparison convention.

## Executable contract

The following exact caller passed source checking at the investigation revision. The accepted contract requires exit 0, empty stderr and stdout `larger\nsmaller\nequal\ntrue\ntrue\nfalse\n` from class directories and an executable JAR.

~~~ceylon
Comparison reverse(Comparison c) => c.reversed;
shared void run() {
    print(reverse(smaller).string);
    print(reverse(larger).string);
    print(reverse(equal).string);
    print(identical(reverse(equal), equal));
    print(reverse(reverse(smaller)) === smaller);
    print(reverse(larger) === larger);
}
~~~

The reusable user-language checkpoint also passed source checking. Require `east\nwest\ntrue\n`.

~~~ceylon
abstract class Direction(shared actual String string) of east | west {
    shared formal Direction opposite;
}
object east extends Direction("east") { opposite => west; }
object west extends Direction("west") { shared actual Direction opposite => east; }
Direction turn(Direction d) => d.opposite;
shared void run() {
    print(east.string);
    print(turn(east).string);
    print(turn(turn(east)) === east);
}
~~~

1. Extend M21's same-batch, top-level, non-generic enumerated base with two independent, optional features. The first is **one required immutable `shared actual String string` initializer parameter** refining the genuine `Object.string`. Each direct singleton case supplies exactly one listed plain String literal to that parameter. The other is **one shared formal immutable value of exactly the enumerated base type**, with a user-chosen name and no setter or body. Admit either feature alone, both together, or the existing empty shape.
2. Each case implements a declared formal property with an expression-bodied, exact-result refinement, in shortcut or explicit form. Resolve the checked case declaration, base formal and virtual slot together. Evaluate its ordinary admitted expression on every read. `this` and references to any admitted case widen to the base through the existing checked edge. Access through a direct case, inferred local, base-typed parameter/result or previously admitted generic transport must agree. Reference-valued getters unrelated to this formal remain outside the singleton extension.
3. The case constructor passes its decoded literal to the private base constructor, which initializes a final field once before the holder publishes the case. Inherit the concrete field getter on both base and case receivers. Keep the existing abstract string slot for M21's all-case implementation shape. A getter that reads a sibling obtains that sibling lazily on invocation. Its body must never become part of case initialization. The one application/defining-loader ownership rule remains sufficient for this literal-only initializer.
4. Verify ordinary evaluation separately from initialization. Use an effectful receiver `Direction marked() { print("receiver"); return east; }` with `print(marked().opposite.string);` and require `receiver\nwest\n`. On a skipped short-circuit branch require silence from `marked`. Two generated callers, including named aliases, must see the same cases. In a fresh loader, simultaneous first reads of opposite cases and then their reciprocal getters must terminate, return initialized labels and agree with the corresponding singleton identities. Existing M21 isolation tests cover separate applications/loaders.

## Evidence and provenance

On Windows/Temurin `25.0.4.1+1`, `.\gradlew.bat :cli:prepareCompiler --offline --console=plain` succeeded, 14 tasks up-to-date. Ran each Ceylon probe with the staged `cli/build/parser/lib/*` via `cli/typecheck.java` and `cli/compile.java --entry run --out <fresh-destination> <case.ceylon>`. Launched the successful control with `java -cp <destination>/classes org.eclipse.ceylon.fenix.generated.Program`. Eleven checks passed. One compile and launch passed. Ten compilations exited 1 with empty stdout and absent output directories. The 23 check/compile/launch subprocesses took 59.002 s summed. The integrated suite was not rerun in planning.

| Probe on HEAD | Observation |
| --- | --- |
| Exact Comparison caller above | Unsupported `Comparison` at 1:1 and qualified member expression at 3:11. |
| Exact Direction caller above | Empty-base requirement at 1:1, empty-super-arguments requirement at 4:1 and 5:1, and unproven `Object.string` refinement at 8:11. |
| Empty case/control + `Label(shared actual String string)` + generic `carry<String>` + original Finished | Class-directory launch exited 0 with empty stderr and exactly `stop\nfalse\nstored\nA\nfinished\n`. Proves relevant pieces in isolation. |
| One stored base String alone · one formal getter alone · ordinary reference getter on an M21 case | Separately rejected the base/argument shape, the formal/shortcut shape, and the ordinary reference-valued case getter at 2:32. |
| Original identity · original plus · Once iterator | First two reached unsupported reads at 1:27. Iterator reached `UnionType` at 3:19 and `IsCondition` at 11:9. The recursive bound/dispatch trace for plus comes from source inspection. |
| Defaulted base parameter · case passing `mark()` to base | Both checked and failed empty-base admission even with an empty entry body. Keep both as independent rejection examples when enabling the literal subset. |

A read-only Java probe of the staged checked model found the case list `larger, smaller, equal`. The stored parameter refines `Object.string` by declaration identity. Each synthesized `reversed` value has the exact declared type `Comparison` and refines the same base formal. The right-hand term types are the specific cases `equal`, `larger` and `smaller` at original lines 25, 31 and 37 respectively. A base receiver resolves `Comparison.reversed`. A direct `equal` receiver resolves `equal.reversed`. Both a base receiver and a direct `smaller` receiver resolve `Comparison.string`.

The upstream Git blob `060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/Comparison.ceylon`, bundled bootstrap file and staged typechecker JAR entry matched byte-for-byte. Size **1,287 bytes**, SHA-256 **`45b9f3b7875263e5cfef0ecf7c6f540c00a98d82e80dc1557a6cb1aaa9b4ea12`**. The explicit Git comparison read the reference checkout. Compiler probes used staged Fenix inputs. The original literal super arguments are at lines 24, 30 and 36. The only initializer work authorized here is storing the corresponding String in its base instance.

## Implementation handoff after approval

| Checkpoint | Change and verification |
| --- | --- |
| 1 · User declarations | In JVM `ScalarLowering`, extend declaration inventory, `enumerationType`, `singletonSuperclass`, checked refinement families and `property`. Resolve the checked constructor parameter, all case edges, concrete string provider and formal property before lowering any use. Reuse ordinary parameter/state storage, physical String checks, subtype consumption and `computedGetter`. Accept source declaration order independently of compilation order. Exercise state alone, formal alone and the combined Direction example through the public JVM compiler. |
| 2 · Private JVM representation | Carry the checked optional literal argument and source location through `ScalarIr.ObjectType` and `ExpressionRegions` into `JavaEmitter`. Preserve typed `StringLiteral`, `ThisExpr`, `SingletonRead` and `MemberCall` nodes. Emit one private abstract base with a final String field/concrete getter when present, one abstract virtual formal slot when declared, and a private final case with `super(literal)` plus its existing lazy holder. Trace the singleton reads, base field load, actual virtual target and source map for **all three** original return expressions. Reject Java enums, name-based inverse tables and constant folding of original getter bodies as substitutes for that evidence. |
| 3 · Original unit | Extend semantic `LanguageBootstrap`, `CeylonTypechecker` and `TypecheckResult` alongside `VerifiedFinishedUnit`. Hash the actual parser input and attach an invocation-owned, internally constructed capability to the ordinary and prepared check routes. Verify all four top-level declaration identities, anonymous classes, case membership, constructor/refined String property, base formal and all actual getter relations. Match cases by checked identity because source declaration order differs from the case list. Generalize shared whole-unit machinery only where Finished's exact checks survive. |
| 4 · Selection and packaging | Extend the resolved-use and named-import path in `ScalarLowering` for any of the four genuine declarations, including aliases and a type-only use. Select the complete unit once, including referenced siblings. Verify no-use omission, homonyms/source-label impersonation, fresh models and public-result detachment. Limit extra documentation and metadata to verified owners/nodes, including the base's `see(interface Comparable)`, `by("Gavin")`, `tagged("Comparisons")`, the formal's `since("1.2.0")`, and the three case tags. Check missing, changed and swapped parser bytes, preserve all five existing pins and prove that `Comparable` stays out of executable output. Exercise standalone class/JAR launches with only `java.base` application dependencies. |

Keep negative cases independently observable. Frontend-invalid inputs such as direct abstract construction or a missing formal implementation retain semantic diagnostics. Valid Ceylon using `Signal(mark())`, interpolation/singleton reads as super arguments, a defaulted parameter, extra base state/initializer statements, or an unrelated case reference getter receives a located unsupported diagnostic before generation, including in unused declarations. Preserve the scalar-only print/template rule (`print(equal)` still rejects), missing root-member protections, rejection of general class inheritance, and exact input-file/line/column reporting. New output paths stay absent after rejection and existing published output stays intact.

Extend the existing `ReferenceObjectCompilerTest`, `GenericReferenceCompilerTest`, typechecker `OriginalAndOrTest` and relocated `CompileCommandTest` families as appropriate. During edits run only affected behavior cases. After freezing inputs, time **one** completion run on JDK 25 from wrapper invocation through exit:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Require exit 0, fresh CLI/JVM/typechecker tests including real packaged launches, and **under 600 s**. Record command, JDK, total time, counts, coverage changes, frozen input identity, preservation and source/bytecode evidence in `docs/history/development-feedback.md` and the M22 milestone record. Follow existing `specs/022-…`, `PLAN.md` and history conventions after approval. Reuse identical completion evidence for independent review. Keep the milestone open if required coverage exceeds the time budget.

**Approved scope.** Comparison is M22, with the one-literal inherited String property, one exact base-returning formal property, complete-unit selection and existing private lazy ownership described above. General constructor expressions, effectful/cyclic initialization, arbitrary superclass state, shared library ownership, individual-body linking, `Comparable`/operators, Iterator/Iterable and native/runtime ABI work remain separate decisions. This proposal adds no library API, source adaptation or production dependency. Repository files and milestone status were unchanged during investigation.


Implementation status and review phase are tracked in [the M22 history](../docs/history/milestone-22-comparison.md). [Independent review handoff](022-comparison-review-handoff.md).
