# Approved M86–M88 batch — slice a saved JoinedSequence

Planning baseline on 2026-11-20 is M85 commit `ae154d007e5ac83e7cf3dff6dc473d683f4bb990`. The user approved this batch on 2026-11-20 with independent review and one local closure commit per successful milestone. The [M83–M85 batch](jvm-chain-queries-proposal.md) closed with lazy chain queries working alongside sequence joins and native Tuple append.

## Goal and choice of stage

The project goal is Ceylon source compatibility and execution of the original language library on JDK 25 with standard JVM artifacts and explicit local inputs. Count newly executed original bodies, preserved source bytes and justified native adaptations alongside observed behavior. This stage lets a program slice the result of concatenating saved sequences, including an interval crossing the join and a descending interval, with the ownership, evaluation and copy behavior of the original library.

| Candidate | Observable result | Dependencies and sequencing |
| --- | --- | --- |
| JoinedSequence spans and measures | A slice at the join returns the exact captured operand. A partial crossing produces a fresh materialized sequence; a full descending span returns a view. | The captures, indexed lookup, cursor, ArraySequence, Subsequence and Reverse already execute. The missing fallback is the original generic `Sequence.span`. Prove the view and copy path first, then the span that one-ended spans and measures call. |
| Pair-valued `slice(index)` | Split the sequence at one position and use each half separately. | At the cutover the result is the pair of captured operands. Elsewhere `Sequence.slice` computes two one-ended spans, so this builds on the proposed stage. A separate M85 probe of `[left,right]` isolates the additional blocker: the fixed Tuple cannot carry sequence-valued positions today. |
| Positional Tuple slicing | `Integer n = ["tag",1,2][1...].first;` | The checker already retains the suffix type. Native Tuple span checks the first bound with `Util.toInt`, can delegate to a terminal's span, and may rebuild and reverse a cross-terminal result. Joins can be Tuple terminals; this batch supplies their span before tackling the native and positional contracts. |
| Broader standalone library linkage | Consume a collection owner from two independently built applications using a local runtime JAR. | The linked boxed slice already shares Finished and selected Integer operations. Sharing generated collection owners would require decisions about runtime type/slot identity, packaging, and the supported consumer boundary. That work can proceed as a separate stage once a concrete independently compiled producer/consumer case justifies the ABI. [Current linkage](../docs/usage/jvm-language-library.md) |

The proposed roadmap is joined slicing, then reassessment of pair-valued split or native Tuple slicing, with broader library closure and independent linkage as later outcomes. Pair-valued split requires evidence that independently typed halves retain their original owners. Native Tuple slicing requires positional typing and execution across prefix and terminal. Neither follow-on has batch authority.

## M86 — traverse and materialize views of a saved join

Start with M81's matching Integer or nullable Integer elements, canonical Empty, ArraySequence and nested JoinedSequence operands. Admit direct `sublist(from,to)` and `reversed` on the physical join and the reverse of that sublist. Execute the original inherited Sequence bodies with the existing Subsequence and Reverse owners. Allow immutable storage and direct typed helpers using the matching `[E+]` or `E[]` types. Preserve the distinct Empty refinements when a widened helper receives Empty.

For `xs = {1,2}.sequence().append({3,4}.sequence())`, `xs.sublist(1,2)` replays 2, 3 and `xs.reversed` replays 4, 3, 2, 1. The sublist captures the joined owner and clipped endpoints. An invalid sublist returns canonical Empty. Reversing a Reverse returns its exact captured owner. Check size, positional reads, nullable elements at the join and fresh cursors. View construction may read the bounds required by the source. It must preserve the original deferred element reads. Test a successful argument path and a failure that prevents a later bound from being evaluated.

Admit direct `Array(view)` for these proven Integer/nullable-Integer sublist/reverse results, including the corresponding ordinary sequence view through the same helper. Iterating `Array(xs.sublist(1,2).reversed)` prints 3, 2. Exercise Empty from a disjoint sublist. Use the existing native List-copy adaptation: read size, check conversion to JVM int, open one iterator and pull exactly the reported size. Confirm the order and absence of a terminal pull with a focused instrumented probe. A size outside int range fails before cursor opening without allocating a large array. This public example supplies the eager copy used internally in M87. Scope the constructor admission to these proven values; retain the ordinary Iterable constructor path and existing Array behavior. Establish this path before taking on the two-ended fallback.

## M87 — inclusive two-ended spans

Support both `xs[a..b]` and direct `xs.span(a,b)` on the same joined producer domain. Accept dynamic bounds and evaluate receiver, lower bound and upper bound once in order. Use the checked JoinedSequence override and its lexical `super.span`. Calls made inside the inherited Sequence body still operate on the physical receiver.

With the same four-element join, verify the following outcomes. Use identity checks in the JVM test family where printing cannot distinguish owners.

| Bounds | Required result |
| --- | --- |
| `-4..1`, `2..8` | The exact left and right captures respectively; a capture may itself be a join. |
| `0..3`, `3..0` | The join itself for the full ascending span; a Reverse capturing it for the full descending span. Run an ordinary ArraySequence through the same helper: its full ascending span is a fresh ArraySequence. |
| `1..2`, `2..1` | Fresh ArraySequences containing 2, 3 and 3, 2. The fallback materializes `Array(sublist(...))` or `Array(sublist(...).reversed)`, then wraps that array. Verify replay and the untouched input. |
| `-5..-2`, `8..6`, `1..1` | Canonical Empty in both disjoint directions; one element, 2, in the interior singleton case. |

Include both orders of signed Integer extremes, a nullable cross-boundary interval and an index deeper than one nested join. Check that a seam branch avoids the fallback cursor/copy and respects the original short-circuit size reads; preserve propagation of a failure from a consulted operand. Reuse M86's bounded views and copy path for partial slices. Require the physical receiver, both exact captures, possible Reverse, fresh ArraySequence and Empty results to remain sound through saved locals, nonempty guards and direct helpers. At minimum admit size, index and traversal of each possible result. Ordinary slices outside joined flows retain their previously supported operations, including retained calls.

## M88 — prefixes, suffixes and measured slices

Support `xs[...to]`, `xs[from...]`, `xs[from:length]` and their direct `spanTo`, `spanFrom` and `measure` calls. These original JoinedSequence overrides each check the cutover first. Pin their comparisons and their distinct operand reads. On a miss they call the corresponding Sequence default. Its call to `span` must redispatch to the M87 JoinedSequence override. For the four-element join:

- `xs[...1]` and `xs[2...]` return the exact left and right captures. `xs[0:2]` and `xs[2:8]` do likewise. `xs[1:2]` returns 2, 3 in a fresh ArraySequence.
- `xs[-1:3]` takes the measure fallback, whose virtual span is `span(-1,1)`. It must return the **exact left capture**. This distinguishes redispatch from a generic copy. `xs[4...]`, `xs[...-1]` and a zero or negative length produce canonical Empty.
- Preserve signed 64-bit arithmetic in `from+length-1`. For `xs[3:9223372036854775807]`, the computed end wraps below zero; the descending span returns a full Reverse, 4, 3, 2, 1. The existing ArraySequence measure guard has different overflow behavior. Compare the two owners through the same typed helper.

Exercise a dynamic cutover, receiver/bound effect order, a nullable or nested capture, and reading a returned slice again through a supported helper. Verify Empty propagation and existing standalone view, Range, fixed Tuple append and lazy chain behavior within the integrated suite. Keep pair-valued `slice(index)`, arbitrary result escape, method-value capture on possible joins, mutable storage, additional join operand types, broader library publication and a general collection ABI for separate decisions. Wrong bound types remain source-checking failures. A well-typed unsupported receiver, capture or use must produce a located JVM diagnostic with exit 1 before publishing an application.

## Stage exit and implementation handoff

~~~ceylon
[Integer+] joined([Integer+] left, Integer[] right) => left.append(right);
void show(Integer[] xs) { for (x in xs) { print(x); } }
shared void run() {
    value left = {1,2}.sequence();
    value right = {3,4}.sequence();
    value xs = joined(left,right);
    for (x in Array(xs.sublist(1,2).reversed)) { print(x); }
    show(xs[2..1]);
    show(xs[...1]);
    show(xs[2...]);
    show(xs[1:2]);
    print(xs[7:2].size);
}
~~~

Proposed stdout is **3, 2, 3, 2, 1, 2, 3, 4, 2, 3, 0**, one item per line, with empty stderr and exit 0. Run the existing embedded and explicitly linked class directory/JAR configurations under `--limit-modules java.base`.

1. In `VerifiedSequences` and `VerifiedSequenceJoins` bind the newly used defaults/refinements, super target, operand comparisons and captures to checked declarations and pinned source. `Sequence.ceylon` contains the fallback, the two view classes and the overriding owner. Preserve the Ceylon API and bytes. Record newly executed bodies and reused or changed native adaptation separately in [IMPORTS.md](../IMPORTS.md).
2. Trace `ScalarLowering`'s selected bodies, `addJoinedSequence`, private spanning capability and `SequenceViewUses` together. Today the common nonempty interface excludes the generic span, and separate view/join proofs can meet at the same expression. Account for checked roots, nested captures, results that return an input unchanged, and distinct callers of a shared helper. Do not enable span across the entire private hierarchy without proving every reachable physical owner. For M86 reuse the checked-length List copy in `ScalarLowering.arrayOwner` / `JavaEmitter.arrayListCopy`; for M87 reuse the M86 source views, including their virtual cursor/index behavior. Preserve source-map attribution at the original branch, dispatch and copy sites. Escalate a need for new public API, a shared runtime ABI or a general dispatch redesign before widening the stage.
3. Extend `StreamProtocolTest`, `StreamCompilerTest`, `programs/streams` and the collection-composition packaging case in `CompileCommandTest`. Keep branch/identity/cursor checks in the focused JVM family, combine successful programs where practical and keep separate rejection causes observable. Freeze each milestone and run the single applicable timed fresh offline completion command. M85 passed 475 fresh tests in 541.3688434 seconds, leaving 58.6311566 seconds against the 600-second ceiling. Record actual command, timing and totals in feedback history, then independently review each milestone before a separate local closure commit if the batch is approved. [Validation workflow](../docs/usage/development-feedback.md) · [M85 evidence](../docs/history/milestone-85-lazy-chain-searches.md)

## Planning evidence

On Windows with Temurin 25.0.4.1, the staged public CLI checked the stage exit above, its `joined` result inferred as `[Integer+]`. Compilation exited 1 at 7:21 with both view-use and join-use diagnostics and at lines 8–12 on all five joined slice sites. Separate dynamic helper probes isolated the first two milestone boundaries: joined `sublist`/reversal failed at 2:58 and 3:39; `xs[a..b]` in a typed helper failed at 2:58. An ordinary view passed directly to Array also failed at 9:21. The positive control traversed the saved join and ordinary sequence span and reversed sublist, compiling and printing **1, 2, 3, 4, 2, 1, 2, 1** under `java.base` with exit 0.

All candidate alternatives probed reached the checker successfully. Joined `slice(2)` inferred `Integer[][2]` but compilation failed with both joined-use and fixed-Tuple position diagnostics at 5:20. The independent `[left,right]` control failed solely on the Tuple position domain at 4:18. The positional Tuple suffix assigned to Integer, then received two JVM diagnostics at 3:21. All rejected compilations exited 1 and published no application.

Temporary probe sources and outputs were written outside the checkout in `%TEMP%/ceylon-m85-plan-8515fb7f-f646-41ee-9907-3fee3755969d/`. Reproduce from the project root with the stage-exit source saved as `$source` and a fresh `$out`:

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $source
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $source
java --limit-modules java.base -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Use the last command only after successful compilation. Source inspection compared the bundled Sequence to upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c` (same Git blob `c27800e28dc85aa48ddaf9f21565d1646067fe37`) and traced native Array's `createArrayFromList` and native Tuple's `span` in the reference checkout. Compiler probes used the staged Fenix JARs. Future outputs and identity, failure and dispatch cases above are acceptance oracles derived from these bodies. No implementation or full candidate validation ran during planning.
