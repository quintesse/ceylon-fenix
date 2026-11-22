# Proposed M100–M110 paired-stream batch

Proposed 2026-11-21 from M99, `b7d0dc08e6a883a128ed056a8b28b60ac2e41ee5`. The user approved M100–M110 on 2026-11-21, including in-scope investigation, implementation, independent review and one local closure commit per successful milestone.

Closed 2026-11-22 after independent review of each milestone and the four staged batch exit runs. [Batch closure and reassessment](../docs/history/milestone-110-fixed-pair-traversal.md#2026-11-22-independent-review-round-1-and-batch-closure)

## Goal and route

Revive Ceylon on JDK 25 with source-compatible behavior and executable original library implementations. This batch makes it possible to combine two streams, traverse zipped records with checked positional types, and consume adjacent pairs from one stream. Count executed original declarations and record any native adaptations against the pinned revision. Keep the existing local distribution and runtime model.

| Stage | Exit evidence |
| --- | --- |
| M100–M104, two cursors and eager consumers | Two independent sources can be queried, visited and folded in lockstep with observable pull order, early termination and nullable elements. |
| M105–M108, lazy results and zipped records | Scalar mapping and fixed-pair zipping produce replayable streams. Checked absence and positional types survive the admitted direct helper and traversal boundaries. |
| M109–M110, adjacent records and direct binding | Original `paired` traverses one source. A loop binds two immutable names per yielded pair and preserves the existing loop control behavior. |

Extending Tuple slices or append would improve more operation/owner combinations on existing sequences. Generalizing destructuring first would add useful syntax, with recursive shapes and rest-owner proofs beyond M99. Paired streams give the existing fixed pair a new role as the result of original library algorithms and make one additional pattern form useful in a complete program. Independently compiled collection producers and consumers remain a later checkpoint. A concrete two-compilation probe should establish which owner, slot and metadata agreements are necessary before selecting a shared collection ABI. Full mixed-source library compilation and compatibility work remain roadmap outcomes under the [library reuse investigation](language-library-reuse-report.md).

## Milestones and acceptance

| Milestone | Runnable result and regression evidence | Prerequisite |
| --- | --- | --- |
| M100 — ordered cursor conditions | A source helper with two `!is Finished` bindings in a `while` sums corresponding elements of `{1,2,3}` and `{10,20}` to `33`. Trace left opening before right, one pull per tested clause, no right pull after left exhaustion, the unmatched left pull when right ends first, and the same ordering on failure. Exercise bindings in the loop body and preserve checker rejection outside their scope. Bound this to ordered cursor captures and the needed `if`/`while` forms. | M99 stream carriers and single-capture control flow |
| M101 — original `anyPair` and `everyPair` | Compare `{1,2,3}` and `{10,20}` using exact binary Boolean callbacks. Show a match on the second pair, a failed universal predicate on the first pair, and empty defaults `false`/`true`. Verify decisive results stop both cursors and callbacks. Start with Integer inputs. | M100, bounded binary callable specialization |
| M102 — original `eachPair` | Visit those same two pairs with a `void` callback and print `11`, `22`. A throwing callback prevents subsequent pulls. Exercise asymmetric lengths and effect ordering. | M100–M101 |
| M103 — original `foldPairs` | Fold the same inputs to `33`, or return the initial value unchanged when there is no pair. Admit an exact ternary callback and a closed Integer accumulator. Assert accumulator threading and callback argument order. Keep existing original fold regressions active. | M100–M102 |
| M104 — nullable paired inputs | With `{null,2}` and `{10,20}`, an admitted predicate sees the null paired with `10`. Test nullable Integer on either side and ensure null data never acts as the exhaustion sentinel. Add a typed String/Integer comparison or effect control on the existing scalar carriers if needed to establish heterogeneous signatures for M108. | M101–M103 |
| M105 — original lazy `mapPairs` | Map `{1,2,3}` and `{10,20}` to `11`, `22` using an Integer callback. Creation opens no cursor and invokes no callback. Each traversal opens both sources in order, stops at the shorter side and replays independently. Test the ordered `if` captures and failure during opening or pulling. Start with possibly empty inputs and exact traversal. | M100–M104, original lazy stream object lowering |
| M106 — checked absence on `mapPairs` | Pass a result from two nonempty listed streams through a direct `{Integer+}` helper and traverse it. With a possibly empty input the result has the broader type. Verify that a falsely annotated `{Integer+}` result still fails checking and that constructing either view remains lazy. | M105, existing checked nonempty stream transport |
| M107 — traverse a stream of fixed pairs | A listed stream of `[String,Integer]` pairs crosses a direct helper and feeds ordinary traversal and M99 `let`. Check each position retains its type, yields its value and preserves source evaluation order. Include homogeneous Integer pairs and a nullable Integer position regression. Bound transport to exact closed pairs over the exercised scalar domains. | M99 fixed pairs, M106 stream transport |
| M108 — original `zipPairs` | `zipPairs({"a","b"},{1,2,3})` yields `["a",1]`, `["b",2]` via the original binary callback and `mapPairs`. Exercise fresh pair production, independent replay, unequal lengths, and the empty case. Verify fixed positional types and checked absence through an admitted helper. | M104–M107 |
| M109 — original `Iterable.paired` | `{1,2,3}.paired` yields `[1,2]`, `[2,3]` through the M107 consumer. Trace one cursor open and the initial pull at cursor creation, then one new pull per emitted pair. Empty and singleton streams yield no pair. Check replay, nullable elements and the original overrides when Empty or Singleton is an admitted receiver. Scope this milestone to traversal. | M100 and M107–M108 |
| M110 — fixed-pair patterns in traversal | `for ([a,b] in numbers.paired)` binds each pair once in position order. Compare with an ordinary iterator plus M99 `let`. Check `break`, `continue`, and exhaustion vs. `else` using the existing loop contract. Keep bad arity a located checker error and nested/rest patterns a located JVM boundary. Run the batch oracle through the staged CLI. | M99, M107–M109 |

Keep the initial producer domain to checked listed streams and the admitted owners needed by the examples and tests. General pattern expressions, nested and variadic patterns, general pair-stream query or materialization support, `findPair`'s optional pair result, the other `zip` overloads, open callable ABI work and standalone collection linking remain distinct scope decisions. Any new operation requires a supported checked type and a proven runtime owner. Unsupported well-typed uses must report a located compiler diagnostic, exit 1 and leave fresh application output absent. Preserve the original public library API and source bytes.

## Batch exit program

```ceylon
shared void run() {
    value numbers = {1,2,3};
    value offsets = {10,20};
    print(anyPair(numbers, offsets, (Integer n, Integer offset) => n+offset==22));
    print(foldPairs(numbers, offsets, 0,
        (Integer total, Integer n, Integer offset) => total+n+offset));
    for (n in mapPairs(numbers, offsets, (Integer n, Integer offset) => n+offset)) {
        print(n);
    }
    for (pair in zipPairs({"a","b"}, numbers)) {
        let ([label,n] = pair);
        print(label);
        print(n);
    }
    for ([a,b] in numbers.paired) {
        print(b-a);
    }
}
```

Expected stdout is `true, 33, 11, 22, a, 1, b, 2, 1, 1`, one item per line, with empty stderr and exit 0 under `--limit-modules java.base` in embedded and explicitly linked class directories and executable JARs. The staged M99 public checker accepted the complete example and inferred `[String,Integer]` for `pair`, `String` for `label` and `Integer` for `n`, `a` and `b`. The full output is an acceptance oracle derived from the source bodies.

## Investigation and first handoff

On Temurin 25.0.4.1, temporary examples checked with `java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $src` and compiled with `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src`. A two-cursor `while` checked with both bound values as `Integer` and failed lowering at the condition list. `anyPair` and `mapPairs` checked and reached the unsupported local-scalar-read path. Ordinary traversal with `let` over both `zipPairs` and `paired` checked and stopped at stream element admission. Direct pattern iteration checked and stopped at loop lowering. Each negative compilation exited 1 with its fresh output directory absent. The scalar loop and fixed-pair `let` control ran successfully. Nested, rest and expression patterns also checked and stopped in lowering in separate probes.

The checker inferred a nonempty `zipPairs` result only when both inputs were statically nonempty. A mixed-absence zip assigned to a nonempty result failed checking. `paired` remained possibly empty even for a nonempty source. The bundled and staged `pairs.ceylon`, `zip.ceylon`, `Iterable.ceylon`, `Empty.ceylon`, `Singleton.ceylon` and `Tuple.ceylon` matched the pinned upstream blobs byte for byte at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

Start M100 in `ScalarLowering` at `IfStatement`, `WhileStatement`, condition capture and binding views, and trace their lowering through `ScalarIr` and `JavaEmitter`. The current single-capture path is an implementation constraint. Evaluate clauses as ordered regions with each successful binding visible to later clauses and the body. Verify short-circuit behavior with instrumented cursors, including next-call counts, a throwing right pull on an exhausted left, and a throwing left pull keeping the right untouched. Recheck the first accepted spec against the current baseline if approved.

At the eager stage, trace declaration identity and original-body retention through `VerifiedStreamUnit` and the backend's existing exact callable handling. `pairs.ceylon` contains the original bodies. At the lazy stage, inspect `mapPairs`'s nested `Iterable`/`Iterator` owners and `FirstAbsent|SecondAbsent`, then `zip.ceylon`'s call to `mapPairs` and `Iterable.ceylon`'s `paired` cursor. Preserve construction, opening and pulling as separate events. At the consumer stage, trace `Tree.PatternIterator`, the streams' admission and owner tracking, and M99's fixed pair projection. Reuse checked bindings and existing loop targets. If an unchanged original body needs an additional capability outside the proposed scope, identify the blocker before enlarging the batch.

Promote the probes into `StreamProtocolTest`, `StreamCompilerTest` and `CompileCommandTest` or their existing behavior fixtures. Combine compatible successes, retain independently observable failures and use real subprocesses for packaging. Record original declarations exercised and native adaptations separately. Follow the [development validation guide](../docs/usage/development-feedback.md), including one timed fresh-suite invocation per frozen candidate and independent review. M99 ran 516 tests in 546.4485202 seconds, leaving 53.55 seconds under the 600-second limit. Eleven successful full runs at that rate take about 100 minutes before implementation, review or retries. Diagnose any over-budget candidate without dropping required coverage.

If approved, close each reviewed milestone with one local commit and use that hash as the next baseline. Reassess at M104 and M108. Pause on an unresolved review or validation failure, a material scope change, or a user decision. At M110, compare the paired-stream exit evidence with the cost of extending pattern support or proving a separately compiled producer and consumer.
