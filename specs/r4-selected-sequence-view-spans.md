# M232 selected Sequence and view spans

## Scope and call contract

Extend the M231 nullable-Integer product so a separate Ceylon caller can apply the original `span(Integer from, Integer to)` to a Sequence and its selected views. Link the checked Sequence default, ArraySequence refinement, nested Subsequence and Reverse refinements and their reachable dependencies. The actual M230 collect result supplies the root for the Ceylon witness. Use standard JVM output and the existing explicit runtime input. Keep the source and its public Ceylon API unchanged.

| Checked body | Required JVM behavior |
| --- | --- |
| `ArraySequence.span`, ArraySequence.ceylon:121–133 | For the chosen direction check the original empty guards. Otherwise call the M231 native Array.span with both boxed endpoints and construct a new ArraySequence with the receiver's element descriptor. Even full forward and descending spans copy. |
| `Sequence.span`, Sequence.ceylon:232–251 | Compare direction first. Return canonical Empty outside the receiver. A full forward span returns this, a full descending span returns virtual reversed. Partial spans create ArraySequence over a fresh native Array of `sublist(from,to)` or `sublist(to,from).reversed`. The two constructor invocations use the original element descriptor. |
| `Sequence.sublist`, 101–107, and `Subsequence.sublist`, 372–376 | The default checks ordered, overlapping bounds before constructing Subsequence with clamped indices. A sublist of that view applies its stored offset and clamps and delegates to outer.sublist. Keep the captured original outer and inclusive bounds. |
| `Subsequence.span`, 378–387 | For ascending input call outer.span with `largest(from+this.from,this.from)` and `smallest(to+this.from,this.to)`. Descending input uses `smallest(from+this.from,this.to)` and `largest(to+this.from,this.from)`. The translated endpoints may cross or overflow. The outer receiver then determines its own result using its actual refinement. |
| `Sequence.reversed`, 122, and `Reverse`, 280–306 | Capture outer. Size delegates to outer; first delegates to outer.last and last to outer.first. Reversing the view returns the original outer. The index translation is `size-1-index`; getFromFirst and span delegate to outer with translated endpoints. Each iterator captures the same outer and a fresh descending index. It returns canonical Finished below zero, otherwise it calls the checked outer Sequence.getElement with the **postdecremented** index. |
| `Sequence.getElement`, 270–277, and last-element refinements | Read getFromFirst once and on null perform the original reified element assertion. Preserve null as data for the admitted descriptor. Implement the reachable last reads for ArraySequence and Subsequence, including native Array.java:1922–1924 for ArraySequence.last and the original reified checks for null. Reuse existing Array, Subsequence iterator/take/skip and cursor ownership. |

The selected Integer carrier lacks `smallest(long,long)` and `largest(long,long)`. The verified source defines the strict comparisons and the pinned native Integer.java has the equivalent primitive helpers at 294–300. Bind or lower the checked clamps with correct operand order and long arithmetic, and record the selected implementation. The source's nullable element assertion, descriptor propagation and existing canonical singletons apply to new views. Whole List slicing, sorting, joined sequences, repeat and generalized reification remain separate.

### Verified selection and caller admission

Use the explicit export's checked declaration and statement identities. Inspect `VerifiedSequences.verifySpanBody`, `verifyReversal` and view-navigation verification for constructor and argument identities, typed range expressions, checked targets, named bounds and iterator decrement. Verify the actual bounds, branch conditions, relevant receivers and return arms when the shared verifier only tests a subset. M231's selection report lists ArraySequence.span and Sequence.span, but its branch walker visits Tree.Declaration. Nested `Subsequence.span`, `Reverse.span` and other shortcut refinements are Tree.SpecifierStatement. Attribute these bodies to their exact checked statements and emitted methods in the binding ledger, separately from the full declarations. Reconcile any additional branch rows with the existing report semantics. [Ordinary checked bodies](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedSequences.java) · [Selected verifier](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedSelectedSequence.java) · [Branch collection](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageJvmDeclarations.java)

M231's compiler marks direct `measure/spanFrom/spanTo` calls only in the true arm of an immutable `Sequence<Integer?>` parameter's ArraySequence nominal test. The runtime slice interface has those three methods. Preserve its old receivers and capability discriminator. A bounded span/view interface with real default and override bodies can supply virtual dispatch to the three selected owners. Add sound provenance for view-producing calls on the proven receiver, for example `source.reversed.span(from,to)` and a nonempty view obtained from `source.sublist(...)` or `source.rest`. Keep provenance tied to the actual checked receiver, methods and true-arm bindings, including nested views. Private Ceylon classes Reverse and Subsequence need no source-visible type names. Evaluate operands once in source order. A generic Sequence slot is an alternative only if the actual refinements on all admitted receivers remain correct. M231's public Tuple and Singleton each have their own span. Older artifacts and ordinary application lowering must continue working. [Current caller proof](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LinkedArraySequenceSlices.java) · [Selected runtime](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SelectedSequenceRuntimeProduct.java)

### Default-body witness

All three concrete selected receivers refine span. Slicing a tail or a reverse of an ArraySequence tests the nested override and eventually ArraySequence.span, so it cannot establish execution of Sequence.span. Exercise the **shipped checked default separately**. A small independently compiled Java observer receiver can implement the selected bounded protocol and inherit the default, supplying known finite size, element reads, iteration and descriptor. Exercise empty, full forward, full reverse and both partial-copy arms. When the default requests sublist or reversed, use the shipped checked view bodies. A dispatch trace or bytecode inspection must show actual selected default execution and its native Array/view dependencies. The Java observation is a test of the inherited body. The separate Ceylon witness establishes the checked source-call and real library view path.

This avoids importing another collection solely to enter the default. A genuine library receiver would also work, but the two investigated examples add substantial dependencies: Sequence.Repeat inherits span but constructs CycledIterator for traversal, and JoinedSequence falls back to super.span outside its seam cases and requires both chained iteration and two original sequence operands. Preserve their existing ordinary application evidence.

## Investigation at M231, 2026-11-27

On clean baseline `b8a15e0f66268005a18a829dca1831ae44ec7da5`, `VerifiedLanguageSourceSet.check` inspected the explicit M231 first export. Its checked models resolve the same Ranged root for all span methods. Reverse, Subsequence, ArraySequence, Tuple and Singleton each select their own implementation. Repeat selects Sequence.span and JoinedSequence's explicit super call resolves to Sequence.span.

An ordinary Fenix Ceylon program compiled and ran with strict verification. For root `[1,null,3,4,5]`, its sublist bounded by 1 and 3 produced the following results. These preserve the pinned source's crossed-endpoint behavior. The program prints `-9` for null elements.

| Expression | Observed values |
| --- | --- |
| view.span(4,6) | [5,4] |
| view.span(-5,-4) | [null,1] |
| view.reversed.span(0,1) | [4,3] |
| joined.span(1,2), joined.span(2,1), on [7,null] appended to [8,null] | [null,8], [8,null] |
| joined.span(3,0), joined.span(5,8) | [null,8,null,7], [] |

The program's source map includes Sequence.ceylon:233, 240 and 249 for the inherited branches. The ordinary executable uses private application lowering. Separately, a Java probe ran against the unmodified M231 selected JAR (SHA-256 `f59ac87754781f160a4f9a30fec364e0f673138b79cde969cb0db5775ca42bfb`). Native Array.span on endpoints `(5,3),(1,-3),(3,1),(-6,-2)` returned `[5,4],[null,1],[4,3,null],[]`. Each result and the existing Subsequence tail of the ArraySequence held the original reverse-order Null|Integer descriptor. Finally the source-library CLI rejected a nominally guarded `source.reversed.span(from,end)` at the call on M231 and published no caller. None of these runs claims selected M232 emission.

~~~powershell
$p = 'build/m232/investigation'
$runtime = 'build/m231/repro/first-output/string.jar'
java -cp 'cli/build/parser/lib/*' "$p/Checked.java" build/m231/repro/first-export
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/oracle" "$p/oracle.ceylon"
java -Xverify:all --limit-modules java.base -cp "$p/oracle/classes" org.eclipse.ceylon.fenix.generated.Program
javac --release 25 -proc:none -cp $runtime -d "$p/classes" "$p/Native.java"
java -Xverify:all --limit-modules java.base -cp "$p/classes;$runtime" Native
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$p/src" --out "$p/reader.jar" --language-runtime $runtime "$p/src/reader/Reader.ceylon"
~~~

## Acceptance and review

1. Build reproducibly from verified exports. Compile the Ceylon caller against the local runtime, and run it with the real M230 collect producer and observer after relocation under strict JVM verification. Prove the invocation uses a virtual span and that nested views call their outer's actual span. Check guards prevent using a different receiver or admitting an unsupported Tuple/Singleton through an unguarded Sequence projection. Exercise older M231 call and artifact recognition.
2. Cover forward, descending, full, partial, empty and clipped ranges on ArraySequence, nested sublists and Reverse. Verify the two crossed-endpoint examples above and representative signed extreme translation with wrapping addition/subtraction. Compare canonical Empty, fresh independent result cursors and repeated canonical Finished. Verify null positions, descriptor identity for both nullable union orders, view-versus-copy behavior and double reversal identity. Confirm source acquisition, pull and mapper counts remain stable during these observations.
3. Exercise actual default-body branches independently. Verify full-forward identity and full-reverse view, partial copy isolation, source arrays and descriptor propagation; compare full-range ArraySequence.span's copy with the default's identity/view results. Inspect native span and native materialization at their respective sites, and record original-body/shortcut attribution, JVM adapters, owner origins and omissions. Extend the existing selected CLI test's shared mixed build and relocated launch. Preserve ordinary app oracles and M231's measure/directional paths.
4. Freeze code/build/fixtures, run the clean offline suite, record time, test totals, affected case, unchanged peers and last task. Compare M231 (567.388 s, 694 tests, selected linkage 15.025 s) against the new run and also M229 batch start (569.192 s, 694 tests, selected linkage 13.821 s). The batch's 630-second advisory exception applies. Investigate growth triggers and obtain independent review before local closure. [M231 baseline](../docs/history/milestone-231-selected-array-sequence-slices.md) · [Development feedback](../docs/usage/development-feedback.md#runtime-growth-review)
