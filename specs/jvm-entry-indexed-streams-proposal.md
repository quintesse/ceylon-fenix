# M111–M122 Entry and indexed-stream batch

Proposed and approved 2026-11-22 from M110, `d024c538a96061f562b1ed84ea9982922b5d8894`. Approval covers in-scope implementation, independent review and one local closure commit per successful milestone.

Closed 2026-11-22 after independent review of all twelve milestones.
The standalone capstone matched its 12-line oracle in embedded and
linked class directories and executable JARs. The final completion
run passed 565 tests in 584.0591633 seconds.
[Batch closure and reassessment](../docs/history/milestone-122-unzip-entries.md#2026-11-22-independent-review-round-1-and-batch-closure)

## Goal and route

Revive Ceylon on JDK 25 with source-compatible behavior and executable original library implementations. This batch lets an application construct keyed records, zip two streams into records, index a stream including null items, and recover separate key and item streams. Keep checked types and absence information through the admitted boundaries. Record each original declaration exercised against the pinned upstream source.

| Stage | Exit evidence |
| --- | --- |
| M111–M114, records and consumers | Direct and listed Entry values reach typed readers, the original pair getter and a keyed traversal pattern. |
| M115–M118, original producers | The original zip and indexing bodies produce replayable records with checked absence, cursor-local indices and correct null handling. |
| M119–M122, original projection and composition | Project record members lazily, return both stream views in a checked Tuple, and run the complete program in the four CLI packaging modes. |

Optional fixed pairs and original `findPair` are a smaller starting point. The staged compiler rejects their optional carrier, and pair materialization adds dispatch and collection-owner work. Nested Tuple patterns also check today and require recursive lowering and owner proofs. Entry extends the M110 pipeline with practical named roles and gives the batch several original bodies to execute through one program. Separately compiled producers and consumers remain a distinct roadmap checkpoint. The [M110 closure](../docs/history/milestone-110-fixed-pair-traversal.md#2026-11-22-batch-reassessment) identifies the current application-private stream interfaces, Tuple carrier and dispatch slots. Probe two independent compilations before choosing a shared ABI. Full mixed-source library compilation and source compatibility remain later roadmap outcomes.

## Milestones and acceptance

| Milestone | Runnable result and regression evidence | Prerequisite |
| --- | --- | --- |
| M111 — closed Entry construction and reads | Print `seed` and `7` from `"seed"->7` through an immutable local and direct helper with exact `String->Integer` types. Use the original constructor parameters and key/item declarations. Exercise effectful operands once in key/item order, constructor spelling and checker rejection of null keys. | M110 exact checked transport; first handoff below |
| M112 — original `Entry.pair` | Bind `let ([label, number] = entry.pair);` and print the same two values. Check exact positional typing, one receiver evaluation and two distinct constructed Entries. Exercise Integer keys and nullable scalar items needed by the later indexed pipeline. | M111, M99/M110 fixed-pair projection |
| M113 — listed Entry streams | Traverse `{"a"->1,"b"->2}` via a direct typed helper using ordinary loop variables and member reads. Check exact element and absence types, fresh cursor replay, ordered construction effects and a null item distinct from Finished. Cover possibly empty and statically nonempty inputs. | M111–M112, M107 stream transport |
| M114 — keyed traversal binding | `for (key->item in entries)` prints the same values as the ordinary traversal. Check single element evaluation, immutable bindings and key/item types, nullable items, break, continue and loop-else. Include a located checker rejection for an incompatible binding type. | M113 and M110 loop control |
| M115 — closed Entry constructor as callback | Execute a directly supplied `Entry<String,Integer>` callback through an exact binary source helper with String and Integer inputs. Verify its exact result and the same constructor semantics as M111. Admit only the callable shape needed by original zip and preserve higher-order rejection boundaries. | M111, M105 binary specialization |
| M116 — original `zipEntries` | Zip `{"a","b"}` and `{1,2,3}` and bind `a->1`, `b->2` through M114. Check both asymmetric lengths, empty inputs, nonempty only when both inputs are statically nonempty, independent replay, and cursor and callback effects. | M113–M115 and M105–M108 original `mapPairs` |
| M117 — original `Iterable.indexed` | Traverse `{"left",null,"right"}.indexed` as `0->"left"`, `1->null`, `2->"right"`. Check deferred opening, zero-based counter per cursor, interleaving and no counter update on exhaustion. Preserve checked absence and evaluation order on failed pulls. | M113–M114, original cursor lowering and bounded post-increment |
| M118 — indexed Empty and Singleton owners | Exercise the original Empty and Singleton overrides through direct and checked Iterable receivers for the admitted element domain. Use `[].indexed.empty` for the direct Empty case and a typed receiver for keyed traversal. Prove the bounded Singleton constructor, captured element and indexed dispatch needed to yield one record with key zero, including a null item. | M117, existing Empty owner path and bounded Singleton construction |
| M119 — closed unbound Entry member references | Apply a typed `Entry<String,Integer>.key` or `.item` reference through a direct exact source helper to two distinct receivers. Exercise nullable-result adaptation with `Entry<Integer,String?>.item`. Confirm receiver is chosen on invocation. | M111–M112 and existing unary callables |
| M120 — original `Iterable.map` from Entry | Map a saved `zipEntries` result with `Entry<String,Integer>.key` and an indexed nullable result with `Entry<Integer,String?>.item`. Check independent cursors, no work at view construction, exact projection types and retained absence. | M116–M119 and the existing original map path |
| M121 — Tuple transport for two stream views | Return `[indexed.map(Entry<Integer,String?>.key), indexed.map(Entry<Integer,String?>.item)]` from a direct typed application helper and bind both views with `let`. Verify exact independent positions, checked absence, no eager pulls and interleaved consumption. | M120 and M99 fixed-pair transport |
| M122 — original `unzipEntries` | Replace the source helper with the unchanged original function. Verify both projections, empty and nonempty typing, null items, and opening the source afresh for each traversal, including traversing one projection twice with the other untouched. Run the batch exit through the packaged CLI. | M116–M121 |

Limit Entry keys to Integer and String and items to the exercised Integer, String and nullable String shapes, with exact stream and helper signatures. Reuse existing owner and dispatch paths where they preserve the checked types. Entry equality, hash, string, coalescing, arbitrary Key/Item, broader keyed patterns, Map/Set, new public ABI, and unrelated Tuple or pair-stream materialization are outside the proposed batch. Preserve source bytes and the Ceylon-facing API. Unsupported checked cases should produce a located JVM diagnostic, exit 1 and leave a fresh output directory absent.

## Batch exit program

~~~ceylon
shared void run() {
    value direct = "seed"->7;
    let ([label, number] = direct.pair);
    print(label);
    print(number);

    for (key->item in zipEntries({"a","b"},{1,2,3})) {
        print(key);
        print(item);
    }

    value indexed = {"left", null, "right"}.indexed;
    let ([indices, items] = unzipEntries(indexed));
    for (i in indices) { print(i); }
    for (item in items) {
        if (exists item) { print(item); }
        else { print("missing"); }
    }
}
~~~

Expected stdout is `seed, 7, a, 1, b, 2, 0, 1, 2, left, missing, right`, one item per line, with empty stderr and exit 0 under `--limit-modules java.base` in embedded and explicitly linked class directories and executable JARs.

## Investigation and first handoff

On Temurin 25.0.4.1, the staged checker accepted the complete exit program and inferred the correct Entry bindings, `{Integer+}` for indices and `{String?+}` for items. Reproduce with `java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $src`. Baseline `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src` exited 1 at EntryOp and the keyed loop pattern, leaving fresh output absent. Separate checked probes reached rejection at Entry stream admission for `zipEntries`, optional fixed Tuple admission for `findPair`, stream use and element admission for `zipPairs(...).sequence()`, and flat two-name binding for nested Tuple let. The exit stdout above is derived from source inspection.

The original `Entry.ceylon` declares a final class with covariant type parameters and a non-null key bound. Its constructor stores both parameters and its pair getter constructs the checked tuple. Start M111 at `ScalarLowering` syntax and type admission, construction and member dispatch. Trace application-private representation through `ScalarIr` and `JavaEmitter`. Prove that the explicit original constructor spelling and the operator agree, member selection uses the checked declarations, and lowering neither duplicates side effects nor conflates a null item with a missing Entry. Compare reusing the source-class carrier with a private representation if the existing generic path needs boxed scalar work. Use exact checked shapes at the boundary and scope body admission to the declarations exercised.

The investigator separately compiled and ran a stream producer with `shared {Integer*} produced() => {11,22};`. A second application using the producer's classes via `--java-dependency` exited 2 at the reserved `ceylon.language` package check with fresh output absent. Inspection with `javap -p` showed the stream producer function and its return carrier were private to the generated application. The probe identifies binary intake and exported callable/carrier design as separate prerequisites for collection linking.

The bundled `Entry.ceylon`, `zip.ceylon`, `unzip.ceylon`, `Iterable.ceylon`, `Empty.ceylon`, `Singleton.ceylon` and `pairs.ceylon` matched the upstream Git blobs at `060c4faecbcf0f334565832354683b4bb1d31e2c41`. The investigator also matched `Tuple.ceylon`.

At M114 trace the checked keyed pattern alongside the existing Tuple pattern path. For M115–M118, trace the original `zip.ceylon` into `mapPairs`, then the `Iterable.ceylon` indexed cursor and the Empty and Singleton overrides. In particular, the cursor increments its position only on a yielded item. For M119–M122, trace the static member references in `unzip.ceylon` through original `Iterable.map`, and prove both stream positions retain their checked absence and share the upstream value while opening independent cursors. The lazy projection claims apply to the default-map owners exercised. Singleton has a separate eager map override. Verify original source maps and provenance at each applicable milestone.

Extend existing JVM stream and CLI behavior families. Reuse fixtures where assertions remain independently observable. Follow the [validation guide](../docs/usage/development-feedback.md) for focused checks and one timed prescribed completion command per frozen candidate. M110 passed 543 fresh tests in 560.0748526 seconds, leaving about 40 seconds under the limit. At that rate, twelve completion runs alone are about 112 minutes. Preserve all required coverage and investigate stalls or regressions before retrying.

If approved, check the scope against the current baseline at each handoff, request independent review, and close each reviewed milestone with one local commit. Reassess after M114 and M118. Pause for an unresolved validation or review failure, a material scope change, or a required user decision. After M122, use the exit results and remaining carrier gaps to reassess optional pair search, broader Entry behavior and the two-compilation probe.
