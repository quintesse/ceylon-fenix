# Proposed M89–M99 overnight program for sequence and Tuple slicing

Planning baseline, 2026-11-20, is M88 commit
`7f813764e7c67d80051a3025f769032edfb1f517`. The user approved all 11
milestones on 2026-11-20, including in-scope investigation, implementation,
independent review and one local closure commit per successful milestone.
Overnight describes the intended work session. The completion
condition is the reviewed M99 program below, subject to the stop conditions.

## Capability and route

A caller can add a typed prefix to existing data, take a slice that crosses
the prefix boundary in either direction, split the result of a concatenation
or a Tuple at an index, and bind and use both halves. Successful programs must
preserve Ceylon's checked types, operand identities, copy and evaluation
behavior on the supported owners. Count original Ceylon bodies executed and
record each native adaptation against its pinned source.

| Stage | Exit evidence | What it supplies |
| --- | --- | --- |
| M89–M91, split saved sequences | One typed helper splits an array-backed sequence, Empty and a nested join. Both captured operands survive the seam by identity. | A fixed pair can carry separate sequence owners across a typed boundary. |
| M92–M94, slice a closed Tuple | The program can traverse a descending range, assign a literal suffix head to `Integer`, and take a measured slice of the same tagged record. | Checked positional results, native bounds and a concrete physical result for each slice. |
| M95–M97, slice across a terminal | A descending cut crosses from a joined terminal into the stored prefix. A measured cut inside the terminal returns the captured sequence at the join seam. | Reverse view, delegating and reconstructing native operations, and owner information for their results. |
| M98–M99, split and unpack | A shared helper splits the prefixed sequence. The caller binds both halves with a two-name immutable `let` and traverses each. | The existing original split body dispatches on a new owner. Precise bindings also work on an ordinary heterogeneous pair. |

The [existing M89–M91 proposal](jvm-sequence-split-proposal.md) is the
detailed contract and 12-line executable checkpoint for the first stage.
This program carries it forward. Pair transport alone does not implement
native Tuple slicing. The native branches, checked suffix types and an
independent `let` blocker account for the additional milestones.

Two other routes were considered. Starting with destructuring would immediately
unpack `[7,"tag"]`, but a program would still have no split pair to unpack.
It fits at the consumer end of this batch. Building collections in separate
compiler invocations would instead demonstrate independent producer/consumer
linkage. That needs shared runtime slot and owner identity beyond today's local
boxed runtime. It would not supply the native split/slice implementations.
Reassess independent linkage against a concrete two-compilation example at
exit. Other directions include more Tuple operations and additional terminal
owners if required by a demonstrated source program.

## Milestones and acceptance

**M89 — put two sequence references in a fixed pair.** For matching Integer
or nullable Integer elements, admit Empty, materialized and joined owners as
elements of `[left,right]`, preserving each position separately through an
immutable local and direct typed helper. For
`Integer[][2] boxes(Integer[] a, Integer[] b) => [a,b];`, a first argument
containing 1, 2 and a second argument of `[]` retain those identities after
projection. Cover exact `[]` and nonempty position types, and the expanded
two-position spelling. Evaluate the expressions once, left to right. Pair
creation and projection must avoid size or cursor reads on the halves.
Retain scalar Tuple behavior and the located diagnostic for mutable escape
of a joined owner through a projection. No later stage relies on pair traversal.

**M90 — run ordinary and Empty split.** Use M89 for the checked
`Sequence.slice` pair expression and `Empty.slice` refinement. On
`xs = {1,2,3,4}.sequence()`, `xs.slice(2)` yields fresh halves containing
1, 2 and 3, 4. At 0 the result contains canonical Empty and the exact
receiver. At the signed minimum both directional bounds select the receiver.
Check a nullable payload, exact `[][2]`, widened dispatch and a failure
computing the prefix which prevents suffix evaluation.

**M91 — run joined split.** For the join of 1, 2 and 3, 4, `slice(2)` reads
only the left size once and creates a fresh pair of the captured operands.
At 1 the lexical fallback calls the two virtual directional slots and yields
1 and 2, 3, 4. Run the first-stage oracle in all four package forms. Check
exact and widened calls, nested capture identity, null, failure timing and
the same helper on ordinary and Empty inputs. A positional Tuple passed to a
split still reaches the located JVM boundary at this checkpoint.

**M92 — inclusive native span on closed scalar Tuples.** Admit `t[a..b]`
and `t.span(a,b)` for an established fixed prefix with a proven Empty
terminal. Include Integer, nullable Integer, and the existing String/Integer
tagged prefix. For `t = ["tag",1,2]`, traversing `t[2..0]` yields
2, 1, tag. `t[-2..0]` contains tag and `t[7..9]` is canonical Empty.
A full nonempty ascending span makes a fresh Tuple and copies its prefix.
Descending copies reverse the order of nullable metadata as well as the values.
Accept dynamic Integer bounds, keeping the checker's ordinary sequential
result. Preserve receiver/argument evaluation and failure order.
Native `span` applies checked signed-int narrowing to the first bound
before reading size. A first bound of 2147483648 fails with
`2147483648 cannot be safely converted into a 32-bit integer`; the same
number as the second bound can be clipped. Reuse the project's overflow
mapping. Keep an unproved terminal blocked at compile time.

**M93 — directional slices with a typed suffix.** On the same closed
owners, support direct `spanFrom` and `spanTo` and their bracket forms.
For the tagged input above, `[Integer,Integer] s = t[1...];` and
`Integer n = s.first;` yield 1, and `t[...1]` contains tag, 1.
Pass the suffix to a direct helper with the checked two-position signature.
Only the literal suffix bracket receives the positional refinement supplied by
the checker. Preserve the broader result for a dynamic cut or a method call.
`t[2147483648...]` returns Empty after the size guard. A sufficiently negative
suffix reaches native narrowing and fails. A negative prefix returns Empty
before consulting size. At a zero suffix the native full-span copy is fresh.
Keep `String n = t[1...].first;` a checker failure.

**M94 — measure a closed Tuple.** On the M92 domain support
`t[from:length]` and `t.measure(from,length)`. For `t = [7,8,9]`,
`t[-1:3]` contains 7, 8, `t[1:99]` contains 8, 9 and `t[7:1]` is
Empty. Native measure adds a negative start to length in signed 64-bit
arithmetic, sets start to zero, reads size, tests and clamps. Consequently
`t.measure(-1,-9223372036854775808)` produces all three elements. Exercise
zero length, nullable positions, and the exact prefix boundary where the
native crossing branch calls `Empty.measure(0,0)` before construction. An
oversized start in measure goes through its long comparison. Preserve M92's
different first-bound failure and the new Tuple's ownership of copied storage.

**M95 — reverse a Tuple using the original sequence view.** Bind the native
forwarder to the original `Sequence.reversed => Reverse()` for closed
Integer and nullable Integer Tuples and their M78 open-prefix counterparts
with Empty, ArraySequence or M81 joined Integer-domain terminals. For
`t = [0,1,*{2,3}.sequence()]`, replaying `t.reversed` twice yields
3, 2, 1, 0 each time. Double reversal returns the exact original Tuple.
Prove a direct sequence helper can read endpoints, index, size and traverse
these views. View construction defers element reads. The original cursor
computes its starting index at opening and reads the outer sequence on pulls.
Check a nullable tail, an owner whose consulted size throws at cursor opening,
and that unrelated existing reversals still dispatch correctly. This supplies
the view needed for a reverse crossing in M96.

**M96 — span across an array-backed or joined terminal.** Extend M92/M93
over the matching Integer/nullable Integer terminal domain of M95, including
an empty terminal behind a widened spread. For
`t = [0,1,*left.append(right)]`, where left contains 2, 3 and right contains
4, 5, `t[2..3]` returns the exact left capture and `t[5..4]` yields 5, 4.
`t[1..3]` reconstructs a Tuple with prefix 1 and the captured left terminal.
`t[3..1]` produces its Reverse with traversal 3, 2, 1. Check those owners
through widened reads using a focused JVM identity/dispatch fixture. A
terminal-only descending cut forwards reversed relative bounds. A crossing
descending cut asks for an ascending terminal span, constructs a Tuple, then
reverses it. Also check the prefix-only branch skips the terminal empty test
after the required size read, and that an exception before copying prevents
later terminal access. Prove `t[2...]` retains its checked nonempty element
type. Preserve the full-copy rule for the closed control. Admit only terminal
operations reached by these calls and the promised reads of their results.

**M97 — measure across or wholly in a terminal.** Extend M94's measure to
the M96 inputs. For the same `t`, `t[2:2]` returns the exact left capture,
`t[1:3]` contains 1, 2, 3 with left retained behind a one-element prefix,
and `t[4:99]` returns the exact right capture. At `t[0:2]`, the request
ends precisely at the prefix boundary. Native code delegates a zero-length
measure to the terminal and constructs a fresh Tuple. Verify this call with
an instrumented terminal, along with the original size check ahead of an
empty-result test. Exercise an array-backed terminal whose partial measure
makes a fresh backing, a nullable crossing, and failure before result
construction. Dynamic length does not introduce a more precise static type.

**M98 — split a Tuple through the original pair expression.** The pinned
native `Tuple.slice` forwards to `Sequence.slice`. Use M89–M93 and
M96 for its two directional results and per-position ownership. Admit closed
and supported open Integer/nullable Integer Tuples, including a widened
`Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);` also
called on Empty, ArraySequence and JoinedSequence. With the open `t`
above, cut 2 yields 0, 1 and 2, 3, 4, 5. The prefix is a fresh closed
Tuple and the suffix is the captured full join (delegated inclusive span).
With a closed `[7,8]`, cut 0 yields Empty and a copied Tuple, whereas an
ordinary ArraySequence returns its receiver at that cut. At the signed minimum
the native suffix guard passes and its first-bound narrowing throws, after the
prefix has been evaluated. Cover failure order independently from M90/M91.

Add **one heterogeneous split result** for a closed tagged Tuple with
`String|Integer` elements. For `p = ["tag",1,2].slice(1)`,
`p.first.first` prints tag and `p[1].first` prints 1. The checker reports
`<String|Integer>[][2]`. Extend M89's sequence-valued position proof to
this exact domain and the new physical Tuple halves. Keep the static union
at projection and test a subsequent read of both halves. This case does not
require arbitrary mixed terminals, wider unions, or a change to the language
library. Other uses of a possible Tuple or joined half still require the
corresponding owner proof, including after a helper returns.

**M99 — bind the two halves in one immutable statement.** Accept
`let ([before,after] = split(t,2));` in a supported function body with two
plain named bindings, a single evaluated right-hand side and a proven fixed
two-position result. Both names must retain the checked position type and
possible owners. The legacy backend evaluates the RHS into a temporary and
gets positions 0 then 1 for this pattern. Reuse fixed-pair reads, with no
cursor or size read on either half. Check an effectful RHS once, a throwing
RHS before following statements, and `let ([number,word] = [7,"tag"]);`
with distinct Integer and String bindings. Cover nullable data and a projected
joined half reaching a prohibited mutable escape under its new name. A pattern
with three required names over two elements stays a located checker error.
Nested and variadic patterns, pattern matching in loops, and general
destructuring expressions have separate lowering requirements.

## Program at batch exit

~~~ceylon
Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
void show(Integer[] xs) { for (x in xs) { print(x); } }
shared void run() {
    value left = {2,3}.sequence();
    value right = {4,5}.sequence();
    value t = [0,1,*left.append(right)];
    let ([before,after] = split(t,2));
    show(before);
    show(after);
    show(t[3..1]);
    show(t[2:2]);
    value tagged = ["tag",1,2];
    Integer n = tagged[1...].first;
    print(n);
}
~~~

Expected stdout, one item per line, is **0, 1, 2, 3, 4, 5, 3, 2, 1, 2,
3, 1** with empty stderr, exit 0 under `--limit-modules java.base`, using
embedded and explicitly linked class directories and executable JARs. This
is an acceptance oracle. On M88 this program passed typechecking and stopped
at compilation on the pair signature and the destructuring statement.

## Evidence behind the proposal

The [M88 investigation](../docs/history/milestone-88-joined-directional-slices.md#2026-11-20-next-batch-investigation)
isolated the three initial split blockers. Additional probes below used the
M88 staged public CLI, Windows and Temurin 25.0.4.1. Each well-typed case
reported checker exit 0. Rejected compilations returned 1 and left the fresh
application directory absent.

| Executed probe | Observed result on M88 |
| --- | --- |
| Closed tagged range program | Checker inferred `<String\|Integer>[]` for descending span, prefix and measure, `Integer[2]` for the annotated suffix, and `[String\|Integer+]` for reversal. Compilation rejected the first range at 3:18 and the fixed Tuple uses on the following lines. The separate wrong String suffix assignment failed checking at 3:14. |
| Open Tuple over joined terminal | Checker inferred `[Integer,Integer,Integer+]`, `[Integer+]` for its literal suffix, and `Integer[]` for dynamic-domain slices. Compilation rejected the first crossing at 4:19 on joined and fixed Tuple use. |
| Tagged Tuple split alone | Checker inferred `<String\|Integer>[][2]`. Compilation rejected the Tuple member at 3:15. |
| Two-name scalar statement and bad arity | The checker inferred Integer/String. The isolated compiler rejection was `LetStatement` at 2:5. Three names bound to two elements failed checking at 2:15. |
| Complete program above | The checker inferred `Integer[]` for both names. Compilation rejected the length-bearing pair signature at 1:1 and the statement at 7:5. |
| Positive control | Replacing everything after construction of open `t` with `print(t.first); print(t.size); for (x in t) { print(x); }` checked, compiled and ran under `java.base`. Output was **0, 6, 0, 1, 2, 3, 4, 5**. |

To reproduce, save the source as `$source`, choose an absent `$out`, and
run from the project root with the staged CLI. Use the final command for the
positive control. Investigation files were created under
`%TEMP%/fenix-m89-99-plan-7652d918-1d45-43be-bef8-d8d9951becd5/`.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $source
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $source
java --limit-modules java.base -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The bundled and staged Tuple, Sequence, Sequential, Empty and ArraySequence
Ceylon sources matched the five upstream blobs byte for byte at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Native Tuple and Util have
Git blob IDs `12a53ca022fd08f9b574e252becf02bd40eadf93` and
`21bf7eeaf4ff361e604fcb0d5c1a84b22ac63afc`. The sibling checkout supplied
source/provenance inspection only. The proposed branch, identity and failure
oracles above come from reading those implementations and the original
Sequence/JoinedSequence/ArraySequence bodies.

## Implementation, review and overnight handoff

1. At M89–M91 use the detailed first-stage handoff for checked member selection
   in `VerifiedSequences` / `VerifiedSequenceJoins`, genuine fixed-length pair
   syntax and projected owner tracking. At M92–M98 trace
   `ExpressionVisitor.refineTypeForTupleOpenRange`, `ScalarLowering.tupleIndex`,
   `tupleProperty`, `tupleCall`, `sequenceRange`, `rangeSlice`, the fixed
   Tuple owner in `ScalarIr` / `JavaEmitter.fixedTuple`, and `SequenceViewUses`.
   Distinguish the statically checked shape, the native branch's physical
   result, and the operations that result can support. Demand the underlying
   slots even when the only source call is the directional form or split.
2. The original `Tuple.java` methods `span`, `spanFrom`, `spanTo` and
   `measure` supply native branch order and checked conversions. In particular,
   their copy paths retain per-position nullability in Fenix, and the native
   constructor checks the resulting terminal's size. Use the original Reverse
   implementation for a crossing descending result. At M99 inspect
   `ExpressionVisitor.visit(Destructure)`, `LiteralVisitor.visit(Body)`,
   checked `LetStatement` / `Destructure` / `TuplePattern`, immutable-local
   lowering, and the existing projection boundary. Record source mapping for
   each new body or call, plus distinct original and adapted implementation
   coverage in [IMPORTS.md](../IMPORTS.md).
3. Require located JVM errors, exit 1, and no published application for
   reachable unsupported owners or retained operations. Use independent
   checker negatives for invalid source. Preserve the original public
   `ceylon.language` API and pinned source bytes, standard JDK 25 packaging
   and explicit local runtime inputs. General collection dispatch, a shared
   runtime ABI, unbounded unions and library API changes would require a new
   scope decision. The bounded native expansion can use private compiler APIs.
4. Add focused assertions to `StreamProtocolTest`, `StreamCompilerTest`
   and the collection-composition CLI fixture in `CompileCommandTest`.
   Extend existing successful program runs. Keep a distinct failure observable
   when that failure prevents another branch from running. Freeze each
   candidate, select exactly one timed full completion command from the
   [development guide](../docs/usage/development-feedback.md), and record
   environment, command, totals, elapsed time and coverage in feedback history.
   For the usual incremental case this is
   `.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2`.
   Production build/generator changes affecting outputs require the guide's
   clean command instead. Run only one suite at a time.
5. M88 passed 481 fresh tests in **551.9353768 seconds**, leaving **48.06
   seconds** against the strict 600-second limit. At that rate 11 successful
   full runs take about **101 minutes** before implementation, focused work,
   independent review or fixes. Sample focused cost as coverage grows. If a
   run exceeds the limit, diagnose and address measured cost without dropping
   behavior. Leave the milestone open if required coverage remains over budget.
6. If approved, work sequentially from the last reviewed closure. At each
   milestone, confirm the contract on that revision, run the chosen completion
   command on frozen inputs, record candidate identity and dispatch independent
   review. Use the milestone-workflow review/fix loop and its round limit.
   After approval, verify the identical code/build/test/fixture inputs, close and
   commit locally, then hand that hash to the next milestone. Reassess the next
   dependency at M91, M94 and M97. An in-scope adjustment may preserve the
   same acceptance obligations. Stop at M99, an unresolved review or validation
   failure, a material scope change, or a required user decision. For an
   interruption record the last closure hash, current milestone and phase,
   candidate manifest, timed evidence, reviewer/round/findings and next action.
