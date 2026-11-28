# M236.16 checked SearchableList fixed-index search

## 2026-11-28 implementation

The base is 52d88d8af47b3e8860b63be6794c6afd4963032f. Its independently
approved M236.15 profile has 586 authenticated payloads, 496 classes and
archive SHA-256 c29ae95b573015d28794cd89f15f67b0af9b0d5c4e310df738338cb2f785e833.
[M236.15 evidence](milestone-236-15-checked-correspondence-companion-dispatch.md)

The new product reserves SearchableList and its companion in the verified
source allocator. Its public defaults and companion calls use the same two
receiver-explicit bodies. The allocator joins the checked indexed read,
the equality operator and both virtual occursAt uses to the staged invoke
slots and real providers. The source guard checks that the original null
assertion is applied to the interface's own Element. The output check verifies
the Finished, descriptor test and assertion routes and requires both actual
virtual invoke occurrences. The companion constructor stores the supplied
descriptor and actual receiver. The native accessor checks verify which
descriptor and receiver reach that constructor. The Array forwarding method
has one exact, direct route to this companion. The String bridge, its two
overloads and the code-point and narrowed empty paths have separate slots.

Array uses the original object identity and equality tests, the existing
native Ceylon primitive equality calls and the Java carrier switch. The
pinned Ceylon and Java String storage arms cannot be reached by the selected
native Array writer. Array's shorterThan continues to resolve to the inherited
List body through its new direct SearchableList interface. String uses the
already narrowed String owner for the original empty check. All original
List and Correspondence calls remain present through the selected hierarchy.

The callers preserve evaluation of a named receiver, pattern and index in
written order, reordering only the saved values into the JVM slots. The
ordinary compiler follows checked Array carrier demand through existing
immutable aliases and the checked constructor result. It retains the old
private Array construction path. The checked empty literal has Element
Nothing and therefore widens safely at the public Java List boundary despite
the Java Empty owner's Void parameter. A direct Java receiver verifies
inherited defaults and early exit using independently owned List cursors.

The two range-dependent inclusion queries and inclusion traversal remain open.
The separate consumer witnesses specifically cover authenticated Array,
String and Empty values, with the independent JVM receiver exercising the
selected SearchableList ABI.
[Specification](../../specs/r4-checked-searchable-list-includes-at.md)

## Independent round one and round two repair

The round-one frozen input SHA-256 96cc5dc26db94205ae6b7b90d05f7ea5dfc301d1681695315fa775a963fdaf06
passed all 694 tests in 719.4462506 seconds with the authorized batch timing
override. Independent review reproduced a refusal of canonical Empty when it
came from a stored local or an exact typed parameter. It also confirmed that
the actual staged loop and String fallback used the correct receiver, but
that the proof only checked invoke descriptors at those sites. Round one
required changes. Its result and growth data are in build/m236-16/round-1.

The round-two compiler consumes the checked registered Empty carrier,
retaining the actual stored value across immutable aliases and exact formals.
Both ordinary and separate Ceylon cover saved and explicitly passed Empty.
The staged proof validates both actual virtual occursAt receiver operands.
In the boxed String fallback it validates the branch to the original
receiver's accessor. In the static fallback it validates the branch to
String.instance on the original text and the boxed call on that result.
Negative JVM controls substitute another receiver with the same descriptors.
The archive bytes are identical to round one.

## Round 2 validation

Fresh wrapper command from the standalone root on JDK 25:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in 702.2619326 seconds, CLI last, with all 28 tasks executing and the
same 694 tests as M236.15. The CLI, JVM and typechecker ran 99, 421 and 174
tests respectively with zero failures, errors or skips. The authorized batch
override covers 72.2619326 seconds above the normal gate. The 1,183 build
inputs match before and after at
f1643852715497665fa2e20e93d1b3a121658d05b4747244daf2ec4900e2d055.
The prior focused CLI and JVM checks ran freshly on these same inputs and
passed in 1m29s. Raw results and manifests are under build/m236-16/completion.

Two independent 283-file source exports in relocated paths reproduce the
886,583-byte JAR SHA-256
1a1deecec0ca9f1849fa6b8cb2753be3e8aa3871c306f9a54a72e4fdd4ac85f2.
The authenticated 71,938-byte index is
9ab4a8e20f30666fc8a6390183e7ff965a71919acf7e4508f981e7758dc53834,
with 589 payloads and 498 classes. Their independently rendered allocation
inventories and scoped first-missing reports match. SearchableList and its
companion are the two new classes. Array and String are the only two changed
predecessor classfiles, with all earlier public and protected slots and their
staticness preserved. The other 494 classes are byte-identical. Five reused
ledgers refresh only these class fingerprints. Prior Iterable and
Correspondence companion ledgers remain byte-identical.

Relocated strict replay used an empty home, java.base and -Xverify:all.
There were 64 strict launches across the two production layouts and earlier
profiles, with 32 successes and 32 expected refusals. They include ordinary
and independently compiled Ceylon plus the typed JVM caller, real nullable
and primitive Arrays, Java-boxed storage, both native String paths, canonical
Empty boundaries and unchanged predecessor behavior. The ABI audit exited
successfully. The replay harness had an outdated wording check on the audit's
final line, corrected against the recorded output without rerunning completed
commands. The 118 raw command outcomes are in build/m236-16/repro/commands.json.

## Runtime growth

The M236.15 comparison is +8.1283322 seconds at wrapper exit, +1.394 for the
expanded registered case, +1.016 for the unchanged selected case and +5.702
summed over the other command cases. The cumulative M229 comparison is
+133.0701507 at wrapper exit, +64.935 registered, +15.801 selected and +47.345
other command-case work. The cumulative signal remains recorded.

Three isolated, interleaved pairs matched 23 phases, with sums of phase
medians 52.530857 and 52.500024 seconds (-0.0308328). The expanded registered
source build moved from 12.928578 to 12.865695. Separate Ceylon compilation
moved from 4.362186 to 4.403538, typed observer javac from 1.465943 to
1.473713 and the two authenticated loader witnesses from 1.176540 to
1.206132. The matched selected source build produced the exact earlier
String artifact and selection ledger each time, with its median changing
from 7.711603 to 7.721741. The standalone phases did not reproduce the clean
wrapper increase. No timed coverage was removed.

## 2026-11-28 closure

Independent round two approved the 1,183-input manifest
f1643852715497665fa2e20e93d1b3a121658d05b4747244daf2ec4900e2d055
at 52d88d8af47b3e8860b63be6794c6afd4963032f. Independent ordinary and separate
probes ran the prior Empty local and formal shapes, including an effectful
producer through both layouts. The original receiver and arguments were
observed once in source order. Independent production-verifier probes
accepted the exact staged bytes and rejected an alternate receiver at either
checked virtual call and at each native String fallback.

The approved result is 694 fresh tests in 702.2619326 seconds under the batch
override, 64 strict replay executions and two identical 589-payload source
builds. The ABI comparison reports 494 unchanged classes and both changed
predecessor owners with all earlier visible slots. Matched phases moved
-0.0308328 seconds. M236.17 continues with the range-dependent checked
inclusion operations. M239, M240 and full R4.2 remain open.
