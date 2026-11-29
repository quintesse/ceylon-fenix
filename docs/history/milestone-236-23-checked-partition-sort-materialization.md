# M236.23 checked partition and sort

The independently approved M236.22 baseline is `814d3486794b93f400d74125841ac5630f68ac02`.
Its two authenticated archives match SHA-256
`8670d506ec5d6b5af9fc6e931d1d689a2f0c529dede1ae0def2e624a3feba85c`.
The preceding first-missing report is saved as
`build/m236-23/previous-first-missing.tsv` and matches
`06423b08c7c202e4281a18563241bfb3464ff57940290a9450aef8b7e98f91a1`.
[Contract](../../specs/r4-checked-partition-sort-materialization.md)

Partition reuses the checked object, cursor and statement lowering. Its
view and cursor capture the original receiver, checked length and actual
descriptors. Their checked bodies use the real Array size constructor, native
set and prefix span and checked ArraySequence. The short-chunk path copies
the prefix and leaves previously returned chunks independent of source
mutation. Array, String and Tuple use their original pinned forwarders.

The registered generic sort materializes an Array before testing empty.
On the empty branch, the checked assertion uses the actual receiver's
absence before consulting boundary evidence. Sequence.sort has its own
nonempty body and companion. The existing JVM projection gives Sequence
implementations separately invariant Iterable absence types, so explicit
covariant default resolution is emitted at SequenceSpans, Singleton and
the pinned Tuple slot. The real mixed source compile accepted the separate
Sequence and Sequential descriptors and javac emitted the Tuple bridge.
Both checked body routes call the original native Array.sortInPlace.
Array.sort sorts its native clone. Its native AbstractList and Comparator
remain the implementations called by Collections.sort. The supported scalar
reference backing extends as recorded in the import note.

The exact checked allocation now retires the 22 previous partition rows.
One has a checked body receipt, ten have physical verified dispatch, and
eleven read references are accounted for by their checked refinement slots
or by the verified invocations that consume them. The report follows the
original size, empty, iterator and next lexical owners. The new bounded
first-missing report records `Iterable.indexes` and its read of size.
The checked segment returns the public Range result and has no selected
Range or Measure class or native measure holder. The existing internal
integer-measure loop does not supply a public result carrier. The complete
inventory still reports each checked and native obligation.

Early source probes resolved projected source ownership and proved the
native Tuple accessor, covariant invocation and bridge from actual classfiles.
Early caller probes isolated library admission of carried partition views and
kept the previous stored Character sequence path in the applied-class caller.
The ordinary and separately compiled Ceylon and typed Java witnesses now
exercise genuine nullable chunks, eager length validation, deferred cursor
effects, repeated exhaustion, comparator exceptions, stable ties, native
Array mutation and supplementary Character ordering in the registered product.

## 2026-11-29 round one validation

The focused registered mixed case passed in 83.223 seconds, the selected
String case in 26.785 seconds, and the pinned descriptor refusal in 0.165
seconds. The focused wrapper completed in 1m53s. One earlier run found that
the new sequence preflight intercepted an incumbent stored Character
argument. The repaired check uses the existing admission unless both
source and destination have the checked materialization shape, or the
destination is the exact new partition stream. A second earlier run found
that the ordinary test method shared the typed observer's predecessor
accumulator fixture signature. The maintained witness now has its own
signature, and both observer calls execute independently.

The full clean inputs are frozen with 1,228 paths and manifest SHA-256
`8a61d20b19e21ab3a9bcb58c4956231a77cd9616fd5a79c639e4db26503d545a`.
The working baseline and documentation pins were recorded alongside the
JDK and proposed command in `build/m236-23/completion`.

The clean offline wrapper passed all 694 unchanged test IDs in
704.5587643 seconds under the batch timing override. It ran all 28 tasks,
with CLI finishing last. CLI passed 99 tests, JVM passed 421 and the
typechecker passed 174. The frozen inputs still match after completion.

Against M236.22, the wrapper moved +7.8846275 seconds, registered linkage
moved 102.529 to 103.825 seconds, and selected linkage moved 28.550 to
29.273 seconds. The other 97 CLI cases moved 543.233 to 550.062 summed
JUnit seconds with a +0.059 median case movement. The unchanged JVM cases
moved 1,024.788 to 1,022.281 seconds and the checker cases moved 150.262
to 152.906. The immediate comparison opened no growth flag. Cumulative
M229 differences remain +135.3669824 seconds for the wrapper, +70.732 for
registered linkage, +15.452 for selected linkage, +5.286 for the JVM
inventory control, and +7.020 for the collision control. The complete
XML, phase boundaries, input manifest and timing screens are in
`build/m236-23/completion`.

### Independent round one findings

The reviewer confirmed all 22 exact prior partition positions, the native
null-first short chunk, and a separate library returning an actual sorted
result. Stored partition `.size` and `.empty` were refused in ordinary and
separately compiled Ceylon. The stored ordinary nullable sort actually
iterated its two values but used the private empty holder for first, size and
empty. Bytecode showed the private holder accesses following an authentic
sort call. A bound positive nonempty test also failed admission.

Round two selects the virtual Iterable metadata calls for the admitted
Sequence-valued partition view. The physical Sequential from sort supplies its
indexed read, first element, size and empty result. The bound nonempty test
narrows the single saved carrier to the registered Sequence. The checked
producer follows immutable aliases and original result declarations. Exact
ordinary and separately compiled controls pass with nullable first/index,
both empty cases and an independently traced single input traversal. The
runtime source projection and public ABI are unchanged by this adapter repair.

### Round two focused validation

The exact ordinary partition probes now report size two and empty true for
their respective inputs. The ordinary sorted result reports first four,
size two and empty false, and its explicit nonempty binding yields four.
The maintained independent library exercises both sorted arms and compiled
indexed metadata. The JVM observer confirms that those reads use the saved
sequence with one receiver cursor acquisition and the original pulls.

The focused wrapper passed in 1m55s. Registered and selected CLI tests
took 83.912 and 27.525 seconds, and the descriptor refusal took 0.171 seconds.
The baseline remains `814d3486794b93f400d74125841ac5630f68ac02`.
The 1,228 frozen paths now match SHA-256
`26ab9c4ec8df5094ac3f9e2679ce91ef7f4586a713711075b3a136b913b22b16`.

All 694 unchanged test IDs passed in 702.7648537 seconds under the batch
timing override. All 28 tasks executed and CLI finished last. The totals
were 99 CLI, 421 JVM and 174 typechecker tests. The before and after input
manifests match. The wrapper moved +6.0907169 seconds against M236.22 and
-1.7939106 against round one. Registered linkage moved 102.529 to 103.410
seconds against M236.22, selected linkage moved 28.550 to 28.675, and the
other 97 CLI cases moved 543.233 to 547.309 summed JUnit seconds. Both
immediate comparisons opened no growth flag.

The cumulative M229 wrapper difference is +133.5730718 seconds. Registered
and selected linkage move +70.317 and +14.854 seconds over the batch. The
JVM inventory and collision controls move +5.383 and +7.276. Raw XML,
wrapper evidence, timeline, coverage and input comparisons are in
`build/m236-23/round-2/completion`.

### Independent round two findings

Both strict layouts passed the round-one metadata and bound nonempty
reproductions after the direct carrier fixes. Review then reproduced four
additional checked boundaries. The ordinary nullable sort formal received
an empty representation, the helper result lost its registered Sequential
carrier, and the ordinary partition formal did not select the actual empty
or size getters. The separate generic sort of a checked nonempty Iterable
failed to transport its result to the declared Sequence.

Round three proves each supplied actual and return arm in the ordinary
declaration-identity worklist before choosing a public materialization
carrier. Checked calls and immutable aliases then preserve the physical
sequence or partition view. The private finite fold remains executable,
and the unrelated private fixed-Tuple widening retains its predecessor
diagnostic. Generic sort with checked Nothing absence still executes the
actual Iterable body and assertion, and its successful Sequence result
uses the existing registered nonempty carrier. The exact independent
formal and return probes pass. The maintained separate observer also
checks the positive nonempty descriptor and the original assertion on a
lying empty source.

The additional ordinary helper test passed both checked return arms for
sort and partition. It returned sizes two and one and first items seven
and eight for the supplied or independently sorted result, and sizes
three and two for the supplied or independently partitioned result.
The focused observer fixture assigns the ordinary sort producer a
distinct signature so the incumbent Array.select reflection check keeps
its exact target. The independent ordinary private regression probe retains the
original located unsupported widening diagnostic.

### Round three focused validation

The focused wrapper finished in 1m53s. The registered and selected cases
took 83.230 and 26.883 seconds, and the descriptor refusal took 0.169 seconds.
The exact 1,228 frozen paths at `814d3486794b93f400d74125841ac5630f68ac02`
match SHA-256
`f9a949f7a89a521a40047f7a4ece5b9d0967fcb2695c65926b74fd01e814d5f3`.

The clean offline wrapper executed all 28 tasks and passed 694 unchanged
test IDs in 711.6393453 seconds under the batch timing override. CLI
finished last. CLI passed 99 tests, JVM 421 and the typechecker 174. Both
input manifests match the frozen identity. The wrapper moved +14.9652085
seconds from M236.22 and +8.8744916 from round two. Registered linkage moved
102.529 to 104.740 seconds, selected linkage 28.550 to 29.333, and the
other 97 CLI cases 543.233 to 553.805 summed JUnit seconds from M236.22.
Both immediate comparisons opened no growth flag.

The accumulated M229 wrapper difference is +142.4475634 seconds. Its
registered and selected cases differ by +71.647 and +15.512 seconds after
the batch's source and separate caller coverage. The JVM inventory and
collision checks differ by +5.629 and +6.914 seconds. Exact run, input, XML
and timing records are in `build/m236-23/round-3/completion`.

### Independent round three findings

Both strict layouts passed the ordinary sort formal, sort return and
partition formal controls, the separate Nothing-to-Sequence proof and
its lying-empty assertion, and the incumbent private fold. Review then
found that a canonical Empty alternative caused the whole ordinary
result to fall back to its private representation. An exact checked
Tuple sort also produced a public Sequence that an ordinary Sequential
formal failed to carry.

Round four accepts all checked result or actual argument arms when they
remain in the selected runtime representation. The checked proof recognizes
the canonical Empty literal and its immutable aliases alongside a proved
sort result. It preserves native Empty through return and conditional
lowering, and selects the formal only after all supplied arguments prove
compatible. A genuine selected nonempty Sequence widens to Sequential at
the same checked Element type. The unrelated fixed-Tuple private widening
continues to receive the incumbent diagnostic. The exact review controls
now produce `2, 4, 0, true` and `2, 21`. An ordinary conditional with an
aliased Empty produces `2, 7, true`.

### Round four focused validation

The focused wrapper passed in 1m55s. Registered and selected CLI cases
took 84.393 and 27.286 seconds, and the descriptor refusal took 0.173
seconds. The registered case now exercises canonical Empty as a return
and ordinary helper operand alongside the actual native sort. It also
checks the genuine covariant Tuple result at a Sequential helper formal.
The exact 1,228 freeze matches SHA-256
`16671489ed5bf067c780e953a8660c4ac5d543b45918684d8aa5bdbf4a9cb301`
at `814d3486794b93f400d74125841ac5630f68ac02`.

All 694 unchanged test IDs passed in 708.4698185 seconds under the batch
timing override. The clean wrapper executed all 28 tasks. CLI finished
last and passed 99 cases, alongside 421 JVM and 174 typechecker cases.
The inputs still match the freeze. The wrapper moved +11.7956817 seconds
over M236.22 and -3.1695268 from round three. Registered linkage moved
102.529 to 104.182 against M236.22, selected linkage 28.550 to 29.122,
and the remaining 97 CLI cases 543.233 to 551.463 summed JUnit seconds.
Both immediate timing comparisons opened no growth flag.

The cumulative M229 difference is +139.2780366 seconds for the wrapper,
+71.089 for registered linkage, +15.301 for selected linkage, +5.171 for
the unchanged JVM inventory control, and +6.908 for the collision control.
Raw XML, inputs and phase boundaries are in `build/m236-23/round-4/completion`.

### Round four independent review and round five repair

Independent review required changes at the exact round four freeze. The
earlier return, formal and inferred Empty controls passed in the relocated
JAR and expanded layouts. A matching ordinary conditional refused its
second arm when the immutable empty value carried an explicit `Integer?[]`
annotation. The annotation hid the literal from the initial static Empty
check, leaving the two branches on the generic conditional path.

Round five follows immutable declaration initializers through matching
checked Sequential types and requires the actual canonical empty literal.
A parameter or arbitrary Sequential expression contributes no such proof.
Whole-result selection still requires a genuine selected sort on another
arm. The ordinary fixture covers explicitly typed Empty on a return arm
behind an alias, and at a checked formal with a genuine sorted sibling.
The separate library verifies explicit Empty and genuine sorted returns
through statement branches and the typed Java observer checks both result
identities and size. Its general Boolean conditional expression remains
subject to the existing separate-library expression admission.

The exact ordinary reviewer reproduction now returns `2, 7, true`.
The canonical return control returns `2, 4, 0, true`, the genuine fixed
sort formal returns `2, 21`, and the prior private fold returns `5`.

### Round five focused validation

The focused offline wrapper passed in 1m56s. Registered linkage took
85.760 seconds, selected linkage 27.394 and the JVM descriptor refusal
0.176. Its archived XML is in `build/m236-23/round-5`. The 1,228-input
freeze SHA-256 is
`fc61d8fa5985abee740f2dfc55ca3cea7f7eb605bcbc3702185860c8fc73b58f`
at base `814d3486794b93f400d74125841ac5630f68ac02`.

### Round five frozen completion and timing

The clean offline wrapper passed all 694 unchanged test IDs in
706.3169678 seconds under the batch timing override. All 28 tasks ran
freshly. CLI finished last with 99 passes, alongside 421 JVM and 174
typechecker passes. The before and after input manifests match.

The wrapper moved +9.6428310 seconds relative to M236.22 and -2.1528507
from round four, with no immediate timing flags. The registered and
selected CLI cases moved +1.035 and +0.317 seconds from M236.22. The
other 97 CLI cases moved from 543.233 to 551.357 summed JUnit seconds.
Compared with M229 the wrapper is +137.1251859 seconds, registered and
selected linkage +70.471 and +15.046, and the JVM inventory and collision
controls +5.767 and +6.494. Exact inputs, task boundaries, fresh XML and
full comparison are in `build/m236-23/round-5/completion`.

### Round five source reproduction and strict launches

Two independently exported sets of 283 source inputs built the
same registered archive under separate relocated paths. Its SHA-256 is
`a031fdbda58bfadc0105f8d2deee2a7f308aef5339bd9896d5d2431d5e4c88fb`.
The index authenticates all 647 payloads, including 548 classfiles, and
the expanded copy matches all entries. The five new classfiles are the
two native Array sorting helpers, the checked partition view and cursor,
and the Sequence companion. All 543 predecessor classes remain present.
Of these, 492 retain exact bytes. The other 51 retain every old public
and protected JVM slot and its staticness. The historical selected String
archive and selection report reproduce byte-for-byte.

Both inspected allocation inventories have SHA-256
`bb9bae8bbfe480b9ef71effcdee77b115c7b49b0b96637b4b5b80ac2acab4d26`.
The same 22 predecessor partition obligations link by their original
checked occurrence identities. The new evidence records one checked
body, ten verified dispatches and eleven erased reads. Both first-missing
reports hash to
`d4cc44d17029e0578ced07220768eeac1ca12019ffd44c7a8e91e7a65b73a920`.
They identify the original `Iterable.indexes` body and its size read,
with the missing public Range/Measure provider stated explicitly.
Neither archive contains the missing provider.

Fresh ordinary and separate Ceylon callers and typed Java witnesses
passed using the relocated JAR and expanded layouts. The registered
51-line and combined 46-line outputs match their controls in both layouts.
The older application still runs with its own verified archive, and
rejects the changed fingerprint before dispatch. Registration also rejects
a modified materialization ledger and a plain unregistered classpath.
The independently compiled typed Empty tests passed both layouts and
retained canonical Empty identity as well as the concrete sorted
ArraySequence. The exact commands, output, allocation rows and ABI
audit are in `build/m236-23/round-5/repro`.

### Round five matched timing

Three interleaved pairs across 23 phases compare the exact M236.22 and
M236.23 compiler and runtime inputs. The sum of phase medians moved from
57.0206116 to 57.3014303 seconds, a difference of +0.2808187. The largest
individual increases were +0.125636 for the explicit source build,
+0.097251 for separate Ceylon compilation, and +0.094714 for the checked
ordinary caller. The paired phases also verify both authenticated
layouts, the prior selected runtime and expected refusals. The 97-case
CLI peer group ran slower in the clean suite and the matched linkage
measure does not reproduce its +8.124-second increase. Raw samples and
per-phase comparisons are in `build/m236-23/round-5/matched phases`.

## 2026-11-29 closure

Independent round five approved the exact 1,228 inputs on
`814d3486794b93f400d74125841ac5630f68ac02` with SHA-256
`fc61d8fa5985abee740f2dfc55ca3cea7f7eb605bcbc3702185860c8fc73b58f`.
The reviewer confirmed the typed canonical Empty conditional and helper
actual in both strict layouts, as well as an independently compiled
separate result forwarding the explicitly typed Empty through another
immutable alias. That result preserved both the canonical Empty identity
and the genuine sorted ArraySequence branch. Earlier review reproducers
and the private predecessor control also passed. The separate fixture
uses checked statement returns within the existing preflight boundary.
Working tree and index inputs matched the approved freeze before closure.

All 694 tests passed in 706.3169678 seconds under the batch timing
override. Both source builds reproduced 647 authenticated payloads and
548 classfiles. The report resolves all 22 partition obligations and
now identifies indexes and its missing Range/Measure provider. The
matched phase median sum moved +0.2808187 seconds. M236.24 takes up
source-backed public index ranges. M239, M240 and R4.2 remain open.
