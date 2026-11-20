# M88 directional spans and measures over saved sequence joins

## 2026-11-20 implementation and focused validation

Implemented the [approved M88 scope](../../specs/jvm-joined-sequence-slicing-proposal.md#m88--prefixes-suffixes-and-measured-slices)
from M87 commit `df8b5abe9a04948aeaa41ee6e0dc6a8393ad9885`.

- Prefix, suffix and measured index expressions and their direct calls
  evaluate the receiver and each bound once in source order. The
  checked original overrides take the exact left or right capture at
  the cutover.
- A lexical fallback uses the corresponding original Sequence default,
  which dispatches inclusive `span` on the physical receiver. The
  probe observes exact left-capture identity for `xs[-1:3]`. Both
  indexed and direct measured partials allocate fresh array backings.
- The JVM exercises the distinct size reads. Prefix and suffix seams
  consult only the left size. The left measure seam also reads only
  the left size, and the right measure seam reads left then right.
  The `-1:3` redispatch consults the left size again. Negative prefixes,
  past-end suffixes and zero lengths retain their checked guard effects.
  A failure from the consulted right size propagates unchanged.
- A nested capture, cross-seam nullable payloads and reading
  a saved result through a direct typed helper exercise the carrier
  proof. For `xs[3:9223372036854775807]` the joined fallback wraps and
  yields the full Reverse. The same helper yields canonical Empty
  for an ordinary ArraySequence. Both owners exercise the same
  typed entry point.
- Separate JVM rejection cases cover pair-valued split, retained method
  values, mutable result storage and an attempted Array copy after a
  reversal can restore the join. The compiler publishes no application
  for these cases.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.joinedDirectionalSlices*' :jvm:test --tests '*StreamCompilerTest.joinedDirectionalSlices*' --tests '*StreamCompilerTest.joinedSequence*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
python build/m88/provenance.py
~~~

The focused wrapper exited 0 in 24 seconds as reported by Gradle.
The source map locates the three lexical fallback calls and the virtual
span dispatch in the original defaults. A separate measure-only CLI
probe demonstrated redispatch and wraparound with no public inclusive
span expression. The packaging fixture begins with the 11-line stage
oracle and retains earlier view, span, Tuple append and lazy chain
coverage in all four launch forms.

Ten original Ceylon sources matched the pinned Git blobs, bootstrap
resources and staged checker JAR. The existing native copy conversion,
iterator and loop anchors matched the pinned Array reference.
Only the provenance comparison read the sibling checkout.
[Original bodies and native adaptation](../../IMPORTS.md#m88-directional-spans-and-measures-over-saved-sequence-joins)


## 2026-11-20 frozen candidate and completion

The timed offline wrapper exited 0 in **551.9353768 seconds**. All
**481 tests** passed across the three freshly executed test tasks, with
zero failures, errors or skips. Both 524-input manifests match SHA-256
`914dd965d955d5a10f55d38dcc83cf10fc475c4482b84908fdcf8570fb62a45e`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m88-offline-completion)


The exact stage source separately produced `3`, `2`, `3`, `2`, `1`,
`2`, `3`, `4`, `2`, `3` and `0`, one item per line, in all four
launch forms under `--limit-modules java.base`. The full stdout bytes
matched including the final line ending. Each launch exited 0 with
empty stderr. Public CLI probes for method capture, pair-valued split,
Array of a possible restored join, a String bound, mutable storage and
positional Tuple slicing each exited 1 with a located diagnostic and
produced no application. The raw streams and stage disassembly are
under `build/m88/`.

~~~powershell
pwsh -NoProfile -File build/m88/exact-stage.ps1 *> build/m88/exact-stage/package.log
python build/m88/exact-stage-results.py
pwsh -NoProfile -File build/m88/rejection.ps1
~~~


## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 524 live inputs against the frozen
manifest, checked the archived and live reports, and compared all ten
pinned Ceylon files. The stage program matched the exact 11 lines across
all four package forms. Bytecode inspection confirmed lexical
`invokespecial` calls and virtual inclusive `invokeinterface` calls.
Independent probes exercised prefix-only and suffix-only demand,
nullable and guarded results, shared helpers, cutover priority and
overflow alongside an ordinary control. The helper escape and
directional call on a derived view both received located diagnostics.
Sources and compiled probes are in `build/m88/review-round1/`.

## 2026-11-20 milestone and batch closure

Closed M88 and the M86–M88 batch under the user's authorization after
independent round-one approval. The working tree, staged index and
committed tree match the inventory and bytes of all 524 reviewed code,
build, test and fixture inputs. Verification records are in
`build/m88/closure/`. The four package forms of the stage program matched
the 11-line oracle with empty stderr and exit 0 under
`--limit-modules java.base`.
[Integrated stage program](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.ceylon) ·
[Output oracle](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.txt) ·
[Timed completion](development-feedback.md#2026-11-20-m88-offline-completion)

## 2026-11-20 batch reassessment

Reassess pair-valued split and native positional Tuple slicing before
choosing the next batch. The joined split probe reaches the checked
`Integer[][2]` result and the independent `[left,right]` control isolates
the missing sequence-valued Tuple positions. A split milestone needs
to carry each typed half while preserving the exact captures at the
seam. The positional Tuple suffix probe retains the checked Integer
head after the cut. A separate native Tuple milestone needs to
preserve that position type while treating stored prefix elements and
the terminal according to the checked native dispatch. Both candidates
need fresh scope approval.
[Planning probes](../../specs/jvm-joined-sequence-slicing-proposal.md#planning-evidence)

## 2026-11-20 next batch investigation

Planning baseline was the M88 closure commit
`7f813764e7c67d80051a3025f769032edfb1f517`. On Windows with Temurin
25.0.4.1, the public staged checker and compiler were run against small
programs from the Fenix root. The resulting [M89–M91 proposal](../../specs/jvm-sequence-split-proposal.md)
has a runnable prerequisite for each original split body.

| Probe | Executed outcome |
| --- | --- |
| `value p = [left,right];` for two nonempty Integer sequences | Checked as `[Integer+][2]`. Compilation failed at 4:13 on the fixed Tuple position domain. With `[left,[]]` the checker preserved `[[Integer+], []]`, including the two precise projections. Compilation failed at 3:18 on the same domain. |
| Typed pair constructor and projection helpers | `Integer[][2]` and `[Integer[],Integer[]]` denoted the same checked type. The short spelling hit the length-bearing source type rejection at 1:1. The expanded spelling exposed the position restriction at 1:1 and joined-value use at 1:66 when the first argument carried a join. |
| `value p = left.slice(1);` on a materialized sequence | Checked as `Integer[][2]`; compilation failed at 3:15 on the position domain. |
| `value p = xs.slice(2);` on a saved join | Checked as `Integer[][2]`; compilation failed at 5:15 on both the join use and the position domain. |
| `value e = [].slice(0);` | Checked as `[][2]`. Compilation failed at 2:15 on the position domain. |
| Complete proposed stage program | Checked with `Integer[][2]` for all four pair locals. Compilation hit the length-bearing source type rejection at 1:1. Changing only the return annotation to the expanded spelling exposed the tuple-position and joined-use restrictions. |
| `Integer n = ["tag",1,2][1...].first;` with the tuple saved in a local | Checked as Integer. At 3:17 the JVM rejected the fixed Tuple use and the range index. |
| Projected half in mutable storage, and a wrong cut type | Mutable storage typechecked and reached the current pair signature rejection. The separate `left.slice("2")` program failed checking at 3:16 on the String argument. |

All well-typed cases in the table had checker exit 0. Each compilation
in the table exited 1 and left its output directory absent. The
located diagnostic for mutable storage *after* pair support is an
acceptance requirement, distinct from today's signature rejection.

A positive control assigned `cut = -9223372036854775808`, then traversed
`xs[...cut-1]` and `xs[cut...]` for the join of 1, 2 and 3, 4. It
repeated both operations on its ordinary left operand. The control
checked, compiled and launched with exit 0 under `--limit-modules java.base`.
It printed **1, 2, 3, 4, 1, 2, 3, 4, 1, 2, 1, 2**, one item per
line. Both directional bounds therefore select full sequences at the
signed-minimum cut on M88. The proposed exact identities come from the
original bodies. No split operation ran in this control.

A Java source-launcher probe using the staged `CeylonTypechecker.check`
inspected the checked `Tree.QualifiedMemberExpression` for
`xs.slice(0)`. Receivers declared `[Integer+]`, `Integer[]`, and `[]`
selected `Sequence.slice`, `Sequential.slice`, and `Empty.slice`
respectively. Each refined `List.slice`. Looking up the same member on
the verified physical declarations returned `Sequence.slice` for
ArraySequence, `Empty.slice` for Empty, and `JoinedSequence.slice` for
JoinedSequence. The probe exited 0.

The five bootstrap resources for Sequence, Sequential, Empty,
ArraySequence and Tuple matched the unfiltered Git blobs at their
original paths under `language/src/ceylon/language` at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Source inspection of
`Sequence.ceylon` located the pair expression at line 229 and the joined
override at lines 436–439. `Empty.ceylon` line 262 returns a pair
containing the receiver twice. Native `Tuple.java` from the same
revision (`12a53ca022fd08f9b574e252becf02bd40eadf93`) narrows
the first bound of `span` before reading size. For a reverse span
wholly in the terminal it delegates with reversed relative bounds.
A crossing case spans the terminal in ascending order, constructs a
Tuple, then reverses it if requested. `spanFrom` checks size before
calling `span`, and `spanTo` first checks for a negative end. These
distinct native paths support investigating positional slicing in a
later batch. They were inspected only.

The temporary sources and command logs used
`%TEMP%/ceylon-m88-batch-f75ad78c-0c68-495a-a9ba-47b8f10400db/`.
To reproduce the stage boundary, save the exact source from the proposal
as `$source`, set `$out` to a fresh absent path and run the first two
commands. For the positive control, replace the split calls with the
four directional traversals described above and run all three.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $source
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $source
java --limit-modules java.base -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

All compiler and launcher commands used the staged Fenix JARs. Only
the source comparison and native reference inspection used the sibling
checkout. No production inputs changed or milestone completion suite
ran during this planning investigation.

## 2026-11-20 overnight batch probe

On Windows with Temurin 25.0.4.1 and the staged M88 compiler, a
positional Tuple probe saved
`value t = ["tag",1,2];` in `shared void run()` and assigned
`Integer suffixHead = t[1...].first;`. It printed that head,
`t[0:2].size`, `t[2..0].first`, and `t.reversed.size`.
Run the checker and compiler commands above with this source and a fresh
output path. Checking exited 0 and reported the Tuple as
`[String, Integer, Integer]` and the suffix head as `Integer`.
Compilation exited 1 without publishing output. The JVM rejected fixed
Tuple use at all four operations and reported the single-index restriction
at the suffix. This identifies a JVM lowering boundary after successful
checking. It supplies no runtime evidence for Tuple slicing or reversal.

The [M89–M99 overnight proposal](../../specs/jvm-sequence-and-tuple-overnight-proposal.md)
retains the split draft as its first checkpoint and adds closed Tuple
slices, terminal dispatch, and a two-name split consumer. Its evidence
table records the staged CLI probes and the positive open-Tuple control.
The proposed batch is awaiting approval.

## 2026-11-20 overnight batch authorization

The user approved M89–M99 for overnight execution, with independent
review and a local commit after approval for each milestone.
Implementation starts with M89 at `7f81376`.
