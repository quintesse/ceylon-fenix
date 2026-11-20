# Post-M79 JVM proposal for collection composition

Proposed on 2026-11-20 against M79 commit `b590d24ed598507135f42d830158f22e58ff69a6`. The user approved M80–M82 on 2026-11-20 with independent review and one local commit per milestone. The previous batch demonstrated a Range slice flowing into a Tuple spread. The next stage would let a program concatenate streams lazily, join saved nonempty sequences, and append to a typed Tuple using its actual JVM implementation.

## Why this batch

| Candidate | First observable result | Cost and follow-on |
| --- | --- | --- |
| Chaining and joining | Traverse two streams in order, then join saved sequences and append to a prefixed Tuple | Three runnable increments share original implementations. Both lazy chaining and JoinedSequence construct the same cursor. Open Tuple append calls its terminal's append slot. The main cost is proving which physical owners a widened call can reach. |
| Tuple slicing | Read a statically precise suffix such as `Integer x = [1,2,3][1...].first` | Native span narrows the first bound with checked `Util.toInt`, handles direction before clamping, and can return the terminal's own span or a reversed cross-boundary result. Positional recovery and those owner-dependent behaviors warrant a separate batch. |
| Fixed tuple destructuring | Bind an Integer and String with one `let ([number, word] = pair);` | The fixed Tuple already supplies positional reads. This would extend binding and control-flow lowering and would be a smaller first change. It leaves the shared library cursor and concatenation bodies unexecuted. |
| Widen converted tails to Iterable | Call `replay(xs.tuple().rest)` through a `{Integer*}` helper | M79's reviewer isolated this transport restriction. It can improve helper interoperability, but addresses fewer original bodies. This batch uses ordinary sequences as inputs and carries only its newly admitted results through bounded helpers. [M79 review](../docs/history/milestone-79-tuple-conversion.md#2026-11-20-independent-review-round-1) |

## Proposed milestones

**M80 — lazy stream chaining.** Start with direct calls on exact `Iterable` applications over Integer or nullable Integer, with the same element type on both sides, the existing bounded absence types, and canonical Empty. Accept listed streams, existing admitted producers using the inherited slot, and their checked direct helper parameters/results. `join({1,null}, {null,3})` in the probe below should traverse as 1, null, null, 3 on each of two passes. Preserve the typechecker's `Absent&OtherAbsent` and Empty refinement. Check a statically nonempty result with one nonempty argument, along with two possibly empty arguments.

Execute the original `Iterable.chain` anonymous object's iterator and `ChainedIterator.next`. Evaluate receiver and argument once in order. Chaining opens neither source. Opening a cursor opens only the left source. Its first Finished causes one right open and the first right pull in that same call. Cover an empty left iterator on a non-Empty receiver, early break before transition, a second independent cursor, and null as data. The physical Empty refinement returns the exact right operand and opens no iterator. A failure opening the right iterator must occur at transition. Admit traversal, explicit iterator reads, the existing single-generator comprehension and direct helper transport of the result. Other chain-object overrides include `any`, `size` and right-first `findLast`. Reject reachable unimplemented operations with located diagnostics, including through a widened helper. Cover an unrelated existing operation in the same program.

**M81 — saved sequence append and prepend.** Reuse the M80 cursor for the original `JoinedSequence` in `Sequence.ceylon`. Admit direct `append` and `prepend` on Empty, ArraySequence and the resulting JoinedSequence, through checked `[E+]` and `E[]` helpers over the same Integer/nullable-Integer domain. Append `{3,4}.sequence()` to `{1,2}.sequence()`, and prepend the latter to the former. Both results should replay as 1, 2, 3, 4. Check size 4, first 1, last 4, indexes immediately before and at the cutover, and negative/out-of-range indexes. Include a nullable cutover, a nested join, and a plain existing collection operation alongside a join.

Sequence tests its argument for nonemptiness and stores the two nonempty owners in the order selected by append or prepend. Its empty-argument branch returns the receiver. Both Empty refinements return the exact argument. Preserve those identities through widened helpers. Construction must preserve the captures without copying their elements. Lower the original size, first, last, indexed cutover and iterator bodies. Demand the checked operands' `size`, `first`, `last`, `getFromFirst` and `iterator` only where needed. Check that passing a physical Tuple to a widened append call receives a located diagnostic until the native override is admitted. JoinedSequence's specialized `slice`, `span*` and `measure`, and broader operations on the resulting owner, remain open.

**M82 — native Tuple append.** Add direct append for fixed Integer/String prefixes in the existing positional domain, a canonical Empty or supported open integer terminal, and a homogeneous sequence argument from M81's domain. Include converted closed integer Tuples and append through a typed nonempty sequence helper that can also receive ordinary sequences. Retain the checked head type and the checker's potentially widened union for the tail. The checked result of `["tag", *tail].append({4,5}.sequence())` for `tail = {2,3}.sequence()` is `[String, <String|Integer>*]`. Its head must assign to String, and its tail must replay 2, 3, 4, 5.

The native implementation tests `rest.getEmpty()`. With an empty terminal it reads the argument's size, uses checked `Util.toInt`, allocates prefix length plus that int using JVM int addition, copies the prefix, then pulls the argument's iterator through Finished. Appending Empty still produces a fresh Tuple. Check null payloads and exact cursor open/pull order. Use a focused JVM probe with a simulated size above `java.lang.Integer.MAX_VALUE` to verify failure before opening the cursor, and with size equal to that maximum to verify length overflow with a nonempty prefix without allocating a large input. With a nonempty terminal it keeps the prefix and delegates virtually to `rest.append(elements)`. The resulting Tuple constructor reads the terminal size. Preserve those operations and immutable input replay. Exercise an ordinary ArraySequence terminal and the M81 JoinedSequence terminal. Verify the Sequence identity branch and native fresh-Tuple branch side by side through the same widened call.

## Stage exit

The following program typechecks on M79. The comprehension deliberately consumes the chained result through iteration. The existing comprehension materialization supplies an ordinary sequence to the join.

~~~ceylon
{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
[Integer+] join([Integer+] left, Integer[] right) => left.append(right);
shared void run() {
    value material = { for (x in together({1,2},{3})) x }.sequence();
    value joined = join({0}.sequence(), material);
    value result = ["tag", *joined].append({4,5}.sequence());
    String head = result.first;
    print(head);
    for (x in result.rest) {
        if (is String x) { print(x); } else { print(x); }
    }
}
~~~

After M82 this should print **tag, 0, 1, 2, 3, 4, 5**, one item per line, with empty stderr and exit 0. Exercise the embedded class directory, embedded executable JAR, explicitly linked class directory and explicitly linked JAR under `--limit-modules java.base`. Preserve the existing Range/Tuple batch program in the integrated suite.

## Implementor handoff and boundaries

- Start at `VerifiedStreamUnit`, `VerifiedSequences` and `LanguageBootstrap`. The six required original Ceylon units are already bundled. Pin the newly executed ChainedIterator bytes and check the declaration, captures and branches of each selected original body. Extend the existing original-body lowering and private IR. Record the native Tuple adaptation separately in `IMPORTS.md`.
- Trace `ScalarLowering` slot selection, `SequenceViewUses` helper/return tracing, `ScalarIr.FixedTupleOwner` and `JavaEmitter.fixedTuple`. Bind calls to checked declarations and select the implementation by physical owner. Prove newly reachable receivers and results through immutable locals, direct nonrecursive typed helpers and widened calls. Preserve existing supported calls elsewhere in the same compilation. Unproved uses require a located JVM diagnostic before application publication. At each handoff, confirm the next increment can reuse the actual cursor or terminal slot. Reassess before widening if the proof requires a general runtime ABI or a general rewrite of collection dispatch.
- Later stages can add original JoinedSequence slice overrides, other chain operations, Tuple slicing, and broader element unions. Singleton's specialized `chain => other.follow(element)`, `withTrailing` and its Singleton dependency, arbitrary third-party refinements, method-value escape, general converted-tail widening, serialization and standalone Tuple linkage are outside this batch. Existing narrower behavior continues to have its existing tests. Preserve public Ceylon API, source bytes, offline operation and local runtime linkage.
- Extend `StreamProtocolTest`, `StreamCompilerTest` and the CLI packaging family. Combine compatible successful cases, and keep distinct rejection causes visible. For each frozen candidate run one applicable timed completion command with all three test tasks fresh. M79 had 457 passing tests in 511.2060321 seconds, leaving 88.7939679 seconds below the 600-second ceiling. Record each actual time and original-body coverage, then obtain independent review and close each approved milestone with its own local commit under the approved batch scope. [Development validation](../docs/usage/development-feedback.md) · [M79 completion](../docs/history/development-feedback.md#2026-11-20-m79-offline-completion)

## Planning evidence

The staged JDK 25 CLI ran against the M79 baseline. A byte comparison matched bundled and staged Iterable, ChainedIterator, Sequential, Sequence, Empty and Tuple to pinned upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`. The native source inspection used matching blobs of `language/runtime/ceylon/language/Tuple.java` and `language/runtime/org/eclipse/ceylon/compiler/java/Util.java`. Only provenance comparison and source inspection used the sibling checkout.

| Probe in ignored `build/post-m79-join-planning/` | Observed result |
| --- | --- |
| `chain.ceylon` with `{Integer?*} join({Integer?*} a, {Integer?*} b) => a.chain(b);` | Typecheck exited 0. Compile exited 1 at 1:51 on the qualified member. |
| `join.ceylon` with direct append and prepend | Typecheck exited 0 and inferred `[Integer+]` for the join. Compile exited 1 on both qualified members at 1:47 and 7:15. |
| `tuple.ceylon`, `append-empty.ceylon` | Both checked. Compile exited 1 at 4:20 and 1:32 respectively with located Tuple-use diagnostics. |
| `batch.ceylon`, the stage exit | Checked with `[Integer+]|[]` for material, `[Integer+]` for joined and the precise String head. Compile exited 1 at 1:59, 2:54 and 6:20. None of the rejected fixtures published an application. |
| `control.ceylon`, `check-control.ceylon` | The spread control and comprehension materialization control both checked, compiled and ran with exit 0 under java.base. Their respective outputs were tag, 2, 3 and 1, 2, 3 on separate lines. |
| `slice.ceylon` | The checker typed `pair[1...].first` as Integer. Compile exited 1 at 1:55 for unsupported Tuple indexing. The separate coordinator destructuring probe reached a located unsupported LetStatement at 3:5. |

Commands used `java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types <file>`, `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out <out> <file>` and `java --limit-modules java.base -cp <out>/classes org.eclipse.ceylon.fenix.generated.Program`. The future cursor timing, owner identity and append outcomes above come from source inspection and are proposed acceptance oracles. No implementation, candidate-suite run or review took place during planning.
