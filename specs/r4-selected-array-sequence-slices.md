# M231 selected ArraySequence slicing

## Implementation contract

Link the original ArraySequence refinements for `measure`, `spanFrom` and `spanTo` on the nonempty nullable-Integer result of M230 collect. A separately compiled Ceylon caller must invoke the selected refinement through a Sequence-typed receiver after proving that its actual owner is ArraySequence. The three bodies occur at lines 109–118, 136–146 and 148–158 of the selected ArraySequence.ceylon. They refine the corresponding Sequence methods, which share the formal Ranged roots. The Sequence view returns `Element[]` for all three methods. ArraySequence's directional results narrow to `ArraySequence<Element>|[]`. Its measure result remains `Element[]`. The native Array methods return `Array<Element>`. These were all checked on M230's own verified export.

* `measure(from,length)` returns canonical Empty for `from > lastIndex || length <= 0 || from + length <= 0`, in source order with JVM long addition. Otherwise it constructs a fresh ArraySequence over the result of native `array.measure(Integer.instance(from),length)`. This copies even when the whole sequence fits.
* `spanFrom(from)` returns this for `from <= 0`, constructs ArraySequence over native `array.spanFrom(Integer.instance(from))` for `from < size`, and returns canonical Empty otherwise.
* `spanTo(to)` returns this for `to >= lastIndex`, constructs ArraySequence over native `array.spanTo(Integer.instance(to))` for `to >= 0`, and returns canonical Empty otherwise.

Select the checked methods, parameters, guard operators/operands, receiver's size or lastIndex, empty literal, identity returns, backing range endpoints, constructor and element application from the explicit export. Reuse the checks for common Ranged refinement identity, native slots, backing field and range endpoints in `VerifiedSequences.slice` where possible. That verifier checks the range construction within the body. The selected verifier must also establish which guarded arm evaluates it. Keep reified descriptor identity on the new Array and ArraySequence. Attribute the native Ceylon headers to their native counterpart entry points, each Ceylon body to its real emitted owner, and any auxiliary interface to its dispatch role. Sequence's own three default bodies still depend on Sequence.span and belong to later work. [Existing slice verifier](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedSequences.java) · [Selected source verifier](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedSelectedSequence.java)

### Native operations

Extend the selected Array projection's existing pinned-line extraction. The boxed native directional entries `(Lceylon/language/Integer;)Lceylon/language/Array;` at lines 847–849 and 852–854 call the native span implementation with `(from,Integer.instance(size))` and `(Integer.instance(0),to)`. Select the original shared span operand normalization, inclusive clipping, checked conversion, reference-array copy, reversal and constructor at 857–879, 977–987 and 989–991. The measure entry `(Lceylon/language/Integer;J)Lceylon/language/Array;` uses 994–1010, 1044–1045 and 1047–1049. Both use the original EMPTY_ARRAY at line 77, the existing descriptor-plus-storage constructor, boxed Integer's instance and longValue, Util.toInt and JDK Arrays.copyOfRange. The remaining storage variants are unreachable on the selected native Array. Preserve native span's reverse arm as part of the required dependency. Public Ceylon lowering of a general span expression is M232 work. The native empty sentinel is Object[0]. At the Sequence boundary the checked Ceylon empty branches return canonical Empty. [Native projection](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SelectedArrayRuntimeProduct.java) · [Ceylon projection](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SelectedSequenceRuntimeProduct.java)

### Caller and virtual dispatch

Use an actual Ceylon Sequence-typed receiver at the call site. The bounded source shape below keeps the static type of the receiver intact while proving its runtime implementation. The type test on covariant `ArraySequence<Anything>` needs only the nominal class in this context. Equivalent proof through the compiler's own trusted construction and narrowing of an M230 result is acceptable.

~~~ceylon
shared Integer?[] suffix(Sequence<Integer?> source, Integer from) {
    if (is ArraySequence<Anything> actualSource = source) {
        return source.spanFrom(from);
    }
    return source;
}
~~~

One bounded route is a JVM slice interface implemented by the selected ArraySequence, with virtual slots accepting primitive long endpoints and returning the established Sequential carrier. Under the checked proof the caller can project its Sequence receiver to this interface for `invokeinterface`. Existing source-library signatures already transport `Sequence<Integer?>` and `Integer?[]`. Restrict the refinement proof to the same stable receiver declaration in the true arm and keep evaluation order. An unrestricted Sequence parameter, an alias of a different receiver or a name match alone cannot establish this proof. A full Sequence interface solution is also viable if it implements the genuine reachable refinements and does not introduce unsupported behavior to published owners. M230's archive has four concrete Sequence implementations: ArraySequence, Sequence.Subsequence, Singleton and Tuple. Adding abstract methods to Sequence affects all four. A throwing synthetic default or a fallback that silently runs the ArraySequence body for any Sequence would invalidate that public contract. Preserve ordinary application slice lowering. [Source-library admission](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SourceLibrarySymbols.java) · [Source lowering](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java) · [Existing public sequence carriers](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LinkedSingleton.java)

## Investigation on the M230 product, 2026-11-27

Baseline `1b578f5cc875a718e0d3d4081b9b481d32bb3cde` supplied the explicit first export and selected runtime SHA-256 `339e2b4ec7bfe45c4412ae78cc68c3d5d7d295c725e30c48b2581970474bd06a`. A fresh verified-export probe resolved all nine methods on ArraySequence, Sequence and Array, inspected the return types above and asserted each root's identity. The selected report still omits each new ArraySequence body and native header. Javap confirmed the existing concrete Sequence implementations and absence of slice methods on the selected Sequence interface.

The scratch extractor obtained the baseline's generated native Array source and appended the exact pinned reference-storage method arms above. Standard javac compiled this class against M230, and a strict java.base launch put only that scratch class directory ahead of M230 and its previously compiled Ceylon producer. The observer obtained the real ArraySequence/backing Array from `new Finite(true).collectOffset(8)`. It exercised the added **native components**, not shipped M231 Ceylon bodies. Results were:

| Native operation on 9, null, 11 | Observed return |
| --- | --- |
| spanTo(1), spanFrom(1) | [9, null], [null, 11] |
| measure(-1,3), measure(-1,10) | [9, null], [9, null, 11] |
| span(2,0) | [11, null, 9] |
| measure(1,Long.MAX_VALUE) | Empty native Array with Object[0] storage |
| measure(2,-1) directly on the native owner | IllegalArgumentException from the reversed copy bounds |

Every copy retained the input descriptor and had independent storage. Nonempty copies retained the Integer[] component and the saved prefix survived mutation of the input backing Array. The Ceylon measure guard prevents the negative length from reaching that last native call. Separate current source-library CLI probes rejected unguarded and guarded Sequence-typed `source.spanFrom(from)` at the invocation with the existing located unsupported-call diagnostic. Neither published a caller. The scoped Ceylon type guard and all three real virtual call paths still need implementation evidence.

~~~powershell
$p = 'build/m231/investigation'
$export = 'build/m230/repro/first-export'
$runtime = 'build/m230/repro/first-output/string.jar'
$cp = "$runtime;build/m230/replay/relocated product/producer.jar"
java -cp 'cli/build/parser/lib/*' "$p/Checked.java" $export
java -cp 'cli/build/parser/lib/*' "$p/Extract.java" "$export/language/runtime/ceylon/language/Array.java" "$p/ceylon/language/Array.java"
javac --release 25 -proc:none -cp $cp -d "$p/classes" "$p/ceylon/language/Array.java" "$p/Probe.java"
java -Xverify:all --limit-modules java.base -cp "$p/classes;$cp" Probe
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$p/src" --out "$p/caller.jar" --language-runtime $runtime "$p/src/reader/Reader.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$p/src" --out "$p/nominal.jar" --language-runtime $runtime "$p/src/reader/NominalReader.ceylon"
~~~

## Implementation and independent review evidence

1. Build from the verified export, recognize the selected archive by its own checked capability, retain prior pin sets, update the selection/provenance, binding inventory and omissions. Verify deterministic source-only products and the runtime class/resource inventory. The selected source files and public Ceylon contracts stay byte-for-byte intact.
2. Compile the Ceylon caller separately against this archive. In the shared relocated launch pass it the actual nonempty M230 collect result through its Sequence type. Inspect the caller's checked virtual slot and descriptor, ArraySequence's branches, boxing at each native boundary and the calls to the proper native Array entries. Verify use of the existing backing Array, both directional delegates to native span, descriptor propagation, the checked ArraySequence constructor and runtime origins.
3. Exercise interior, clipped, singleton and wholly outside cases with retained nulls. Check canonical Empty for zero/negative lengths, out-of-bounds starts and a wrapped `from + length` (for three elements, `from=1,length=Long.MAX_VALUE`). Include both signed extremes for appropriate directional branches. Check receiver identity on both full directional branches, independent Array and storage on successful measure including a full result, and fresh cursors ending in canonical Finished. Preserve reverse-union descriptor identity on copied views. Verify captured mapper/pull counts stay fixed during slicing and replay. A protected backing mutation distinguishes a copy from the original. Keep earlier snapshot and live-tail checks.
4. Verify a different Sequence implementation can follow a source-written alternate branch, and an unrelated or unproven receiver is diagnosed before publication unless supported by genuine dispatch. Check compatibility with the previous selected runtime and the ordinary application's established slice/default behavior. Extend the existing selected CLI linkage case and reuse its build/launch setup.
5. Freeze production/build/test inputs, run the development guide's clean offline command once, and record timing, fresh totals, expanded case, peer/unchanged cases and the final task. Compare M230 (575.649 s, 694 tests, selected linkage case 15.607 s) and M229 batch start (569.192 s, 694 tests, case 13.821 s). The batch's 630-second exception is advisory. Investigate triggered growth and obtain independent review before closure. [Development feedback](../docs/usage/development-feedback.md#runtime-growth-review) · [M230 evidence](../docs/history/milestone-230-selected-iterable-collect.md)
