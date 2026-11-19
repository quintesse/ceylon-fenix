# Approved M58–M65 batch — stream projection and immutable sequence navigation

Planning baseline is closed M57 at `c5f5fe6ef2ebe40c55bf990b250ca30b610a1a4c`, dated 2026-11-19. The user approved implementation on 2026-11-19 with independent review and a local commit for each verified milestone. [M57 closure](../docs/history/milestone-57-sequence-collect.md#2026-11-19-milestone-and-batch-closure)

## Goal and route

Revive Ceylon on JDK 25 by executing the original language-library bodies with ordinary classes and JARs and explicit local dependencies. Count newly executed original bodies and justified native adaptations separately. Full Ceylon and language-library source compatibility remains the project goal.

This stage turns an admitted stream into a saved projection, then finds, trims and stably orders elements using the original immutable sequence operations. M58–M59 close the projection path over the current stream domain. M60 groups the boundary getter and one-ended slice wrappers. M61–M64 establish eager and lazy predicate-based navigation. M65 adds stable comparison-based ordering to the existing materialized sequence owners. The stage exits with the combined class-directory and executable-JAR program below.

The view route also advances original source execution. `rest` and `exceptLast` add the nested Subsequence owner, whose iterator calls virtual `take(to+1).skip(from).iterator()`. Reverse introduces a second owner, a descending cursor, its own span override and double-reverse identity. Both would introduce new dispatch targets for existing slots, including the separate original `Sequence.collect` default. Stable sorting instead exercises binary callback transport, the original Comparison singletons and a bounded native Array path on the existing owners. General Range and Tuple support, sequence views, broad collection interfaces, and arbitrary source List or Sequence implementations are outside this stage.

## M58 — preserve nonempty stream projection

Admit original `Iterable.map` on the existing exact nonempty stream domain. A listed nonempty stream mapped to nullable text must materialize as `[String?+]` and retain a null first element. Use a source producer that inherits the default as well as a literal. Cover direct inferred projection and explicitly closed retained projection where the checked shape supports them.

Extend the existing checked projection path in `ScalarLowering` and its stream protocol selection. Keep `Absent=Nothing` from admission through the projected iterator and materialization, with Result nullability carried independently. Reuse the verified original map body and iterator. For a two-element source, check zero callback calls at construction, exactly two in traversal order per complete traversal, and fresh iteration on replay. Keep the maybe-empty result and existing checked rejection of incompatible projections. Verify the original materialization assertion for a nonempty producer that ends immediately, including through a widened receiver. Reassess M59 against the resulting dispatch seam.

## M59 — original Iterable.collect

For the admitted nonempty and maybe-empty stream representations, execute the verified `Iterable.collect` body, which calls virtual `map(collecting).sequence()`. A nonempty stream projects to `[Result+]`; a maybe-empty stream retains the original checked absence-dependent result. Cover inferred direct calls and retained explicitly closed methods. An empty source runs the callback factory once and calls the callback zero times. Verify receiver/factory order, eagerness, null data, reference preservation, failure at the throwing callback, and replay of the saved result.

The existing `collectRoot` admission is sequence-oriented, and the generated Sequential interface already extends the private Iterable interface. Reuse the private slot descriptor with its erased callback and result-nullability argument on Iterable; keep concrete overrides. Check each combination of checked owner and physical receiver. A materialized ArraySequence or Empty widened to Iterable must still reach its concrete override. Include actual widened calls through function parameters for both carriers. Add a source-map or generated-code assertion for the default and concrete paths since their public output can agree. Preserve M56 exact Array dispatch and M57 grouped and retained calls. Require a located diagnostic for unsupported source-defined refinements. If an admitted widened carrier cannot preserve dispatch with the shared private slot, return to the batch decision before widening representation.

## M60 — immutable sequence boundaries and one-ended windows

For `[Integer?+] xs = {null,4,7}.sequence()`, `xs.lastIndex` yields Integer `2`. A maybe-empty view yields optional Integer `2` for that receiver and null for Empty, whose exact result is Null. Include a singleton, a physical-carrier-proven inferred List from a slice, and one side-effecting receiver expression.

Build on the internal Sequence getter used in slicing. Verify the exact `List.lastIndex` root, `Sequence.lastIndex` body and `Empty.lastIndex` refinement in `VerifiedSequences` and connect the public read through `ScalarLowering`. Preserve primitive/optional adaptation and existing slice dispatch. The checker must continue to reject assigning a maybe-empty result to Integer without narrowing.

On `{null,4,7}.sequence()`, `initial(2)` yields null and 4, while `terminal(2)` yields 4 and 7. Execute the original Sequential defaults through virtual `spanTo` and `spanFrom`, and the original Empty refinements on empty receivers. Reuse M52–M54 slice dispatch and storage behavior.

Cover zero, ordinary negative, equal, oversized and both signed extremes. Derive the extreme oracles from the original `length-1` and `size-length` expressions under the established Integer semantics. Verify full-range reuse and canonical empty where dictated by the bodies, plus receiver and length evaluation once. Cover direct calls and retained methods on the same sequence shapes.

## M61 — first and last matching index

On `{null,4,7,4,null}.sequence()`, `firstIndexWhere(isFour)` yields `1` and `lastIndexWhere(isFour)` yields `3`. On misses or exact Empty the result is null. Verify the original List loops and Empty refinements, indexing through the current virtual getter. Pass only present values to the checked `Element&Object` predicate, stop at the first match in each direction, and test progress through nonmatching values with a stateful predicate.

Extend the position-query coverage from M55. Preserve the exact Empty Nothing-input callback contract and evaluate its argument even when the callback body is never executed. Check direct and retained forms, incompatible predicates, callback failure and a user-defined method with the same spelling.

## M62 — lazy matching indexes

On the same sequence, `indexesWhere(isFour)` returns an Integer stream yielding `1, 3`. Lower the checked original List comprehension over `0:size` on the known finite owner with its ordered exists and predicate conditions. Reuse the existing stream iteration and materialization paths. Exact Empty runs its original refinement.

Prove zero callback work when the lazy result is created, prefix demand, ascending order, null skipping, and fresh callback effects on replay. Check that a throwing predicate fails during demand and that an empty receiver never calls it. Keep any specialization of the range generator tied to the verified owned-size body.

## M63 — one-sided eager trim

On `{null,0,4,null,7,0,null}.sequence()`, `trimLeading(isZero)` yields `4,null,7,0,null` and `trimTrailing(isZero)` yields `null,0,4,null,7`. Execute the checked Sequential defaults, their explicit List super calls, the virtual span and then virtual `sequence()`. Exercise both actual span results, ArraySequence and Empty, through their current `sequence()` slots.

Use the proven finite owned size for the original directional loops. Keep interior nulls, skip nulls at the scanned edge and preserve exact callback order and short circuit. Verify all-trimmed, singleton and empty cases, direct and retained calls, eager callback failure and preservation of the saved result on replay.

## M64 — two-ended eager trim

On the same input, `trim(isZero)` yields `4,null,7`. Execute the original Sequential wrapper and List body with both directional loops, `break` and `for/else`. Verify the original Empty refinement. A single surviving value may be tested once per direction. A stateful predicate must observe the original two scans and their early exits. Check no-match, all-trimmed, existing interior nulls and failure during the second scan. Reuse the finite iteration and virtual materialization proven at M63.

## M65 — stable sort on materialized immutable sequences

On `{4,null,7}.sequence()`, sorting with the descending, null-last comparator below yields `7,4,null`; traversing the input afterwards still yields `4,null,7`. Admit direct and retained calls on the existing materialized sequence domain. Preserve the checked nonempty result on Sequence, the maybe-empty result on Sequential and the exact Empty result. Evaluate receiver and comparator expression once in source order for direct calls. For a bound method, evaluate the receiver at capture and the comparator expression at invocation. Exact Empty executes its original refinement, preserves receiver identity and evaluates the comparator expression without invoking the comparator.

Trace the verified `ArraySequence.sort` body to its nonempty assertion over native `Array.sort`. The pinned JVM implementation returns canonical empty for an empty array and otherwise clones the array, sorts the clone in place, and wraps it in ArraySequence. Its stable JDK sort maps the original `smaller`, `equal` and `larger` cases to ordering signs via singleton identity. Adapt that path to the existing private reference storage in `ScalarIr` and `JavaEmitter`, keeping the clone's element nullability and reference identity. In `VerifiedArray`, `VerifiedSequences` and `ScalarLowering`, bind the checked declaration, binary callback and concrete owners. Use the existing Comparison and two-argument callable machinery where it fits. The internal sort of the clone is part of this milestone. Public Array sorting and mutation, the separate Sequence default and general Iterable sorting remain outside its scope.

Verify stability with distinguishable source objects whose keys compare equal, preservation of object identity, nullable elements observed by the comparator, and ordered results for empty, singleton and mixed inputs. Test eager failure propagation from a throwing comparator without changing the source or returning a partial result. Use an explicit effect to distinguish comparator construction from invocation. Check an incompatible comparator at the frontend and a well-typed arbitrary List receiver at the backend. Report the unchanged original refinements and the native adaptation separately in provenance. Exact sort comparison counts are implementation-dependent.

## Batch exit program

```ceylon
Integer? project(Integer n) {
    print(n);
    if (n == -1) { return null; }
    return n;
}
Boolean zero(Integer n) => n == 0;
Boolean seven(Integer n) => n == 7;
Comparison descendingNullLast(Integer? x, Integer? y) {
    if (exists x) {
        if (exists y) { return y <=> x; }
        return smaller;
    }
    if (exists y) { return larger; }
    return equal;
}
shared void run() {
    {Integer*} input = {-1,0,4,-1,7,0,-1};
    Integer?[] saved = input.collect<Integer?>(project);
    Integer?[] trimmed = saved.trim(zero);
    print("trimmed");
    print(trimmed.lastIndex else -1);
    print(trimmed.firstIndexWhere(seven) else -1);
    for (index in trimmed.indexesWhere(seven)) { print(index); }
    value sorted = trimmed.sort(descendingNullLast);
    for (item in sorted) { print(item else -1); }
    for (item in trimmed) { print(item else -1); }
}
```

Expected stdout is `-1, 0, 4, -1, 7, 0, -1, trimmed, 2, 2, 2, 7, 4, -1, 4, -1, 7`, one value per line. Run in the existing CLI class-directory/JAR and explicitly linked coverage. Check exit 0 and empty stderr, both traversal orders, and exactly one set of projection effects.

## Validation and handoff

Use checked declaration identity and original body/source locations throughout. Preserve the existing materialized receiver proofs, call staging, and explicit dependency rules. For well-typed receivers outside the approved scope, require a located unsupported-JVM diagnostic and no published application. Preserve unrelated source members and frontend diagnostics for invalid arguments. Use the existing `StreamProtocolTest`, `StreamCompilerTest` and shared stream CLI program. Combine compatible cases, with separately observable rejection and failure causes. Keep the original Ceylon sources byte-for-byte and record any native adaptation against the pinned upstream revision.

M57's offline run took 477.1485078 seconds for 416 fresh tests, about 123 seconds below the 600-second per-candidate limit. Use focused cases during edits. Freeze inputs at each milestone and time the applicable full offline command once through exit. Record environment, command, elapsed time, totals and coverage in the development-feedback record. Each approval uses independent review of the same inputs, then one local commit if the batch is approved. Recheck dispatch after M58 and finite loop and carrier assumptions after M63–M64 before advancing. [Development validation](../docs/usage/development-feedback.md) · [M57 validation](../docs/history/milestone-57-sequence-collect.md#2026-11-19-independent-review-round-2)

## Planning evidence

On Windows with Temurin 25.0.4.1, the staged M57 CLI checked the exit program successfully and inferred `Integer?[]` for both saved and trimmed results. Compilation exited 1 at the collect call (10:24) and published no application. Public lastIndex checked as Integer, Integer? and Null for the three tested receiver types, then failed JVM lowering at the first read. The isolated reverse and composed rest/exceptLast samples typechecked and failed lowering at their first view read. Files are under the ignored `build/m57-next-planning/`.

```powershell
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java --types build/m57-next-planning/exit.ceylon
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m57-next-planning/exit-out --entry run build/m57-next-planning/exit.ceylon
```

Independent investigator probes under `build/post-m57-investigator/` confirmed checked nonempty map, maybe-empty and nonempty collect, and the proposed lookup/trim shapes. The compiler rejected the nonempty map at its current Iterable default gate, both collect calls at the concrete-receiver gate, and the aggregate lookup probe at its first lastIndex read. Checked-model inspection resolved the three Sequential super calls to List and the following sequence call to Iterable on a static List result. The production route proposed here relies on the verified List bodies returning only canonical empty or virtual spans on the admitted materialized receiver. Existing physical owners can dispatch both results through the identity sequence implementations. This carrier proof comes from source and model inspection. Runtime execution of the one-sided and two-ended trim paths is M63–M64 acceptance evidence.

The investigator's `control.ceylon` compiled and ran on M57 with `--limit-modules java.base`. A materialized sequence passed through a maybe-empty stream parameter ran the existing `map().sequence()` composition and printed `4, 7, saved, null, 7`. The same program ran the one-ended slice expressions used by initial and terminal at Integer minimum and got size `2` from each on a two-element sequence. The six relevant local language source blobs matched the pinned legacy checkout. The probes used the sibling checkout for provenance inspection only.

The added sort probe, `build/m57-next-planning/sort.ceylon`, checked the nullable comparator and inferred `[Integer?+]` for the nonempty result. The staged M57 compiler exited 1 at the sort member (11:26) and published no application. Source inspection traced the clone and comparator adapter in pinned `language/runtime/ceylon/language/Array.java`. Stable ordering and source preservation are future execution evidence.
