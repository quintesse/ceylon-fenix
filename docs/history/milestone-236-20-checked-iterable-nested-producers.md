# M236.20 checked nested and chained Iterable producers

[Approved contract](../../specs/r4-checked-iterable-nested-producers.md) · [M236.19 baseline](milestone-236-19-checked-iterable-indexed-paired-interpose-by.md#2026-11-29-closure)

## 2026-11-29 implementation

The registered mixed build shares the checked two-clause cursor for original
`expand` and `Iterable.product`. The two generator bindings, exact lexical
scope, applied types and yield come from the verified source graph. The cursor
acquires the outer iterator once, opens a fresh inner iterator for each outer
element, and distinguishes Finished from a present null. Product constructs
the existing real Tuple with separate left and right descriptors. FlatMap
calls virtual map with the original callback and its streamed result type, then
flattens the stream actually returned by that receiver.

The checked chain object retains all ten refinements and constructs the
checked `ChainedIterator` in its own source owner. The generated slots preserve
left-to-right effects, short-circuiting and the right-to-left first attempt
of findLast. Cycled uses the canonical empty iterator initially, restarts the
actual receiver after Finished, and retains the checked infinite-size assertion
and authored string expressions. The checked contains default passes its
actual guarded equality callback to virtual any. Native String and Array
membership and the existing Collection behavior retain their own providers.

The twelve pinned Array, String and Tuple forwards call the shared checked
companion. Their physical Java returns retain their erased descriptors.
The generated captured iterable uses the existing BaseIterable projection
and carries the logical Null/Nothing arguments through its descriptors.
Immutable collecting values and their aliases are selected through explicit
checked demand. Previously supported private chain paths retain the ordinary
private transport. Reified narrow remains open with its separate tests.

## 2026-11-29 round one validation

At `068cc733e5512d8d7ae2182c521be78b758bfe6d`, the frozen 1,209-input
manifest has SHA-256 `23027bf546f12d462db29a622b0b98e07f47e8f9ae973f57d67bac241eac6a4a`.
The clean offline wrapper exited zero in 701.271278 seconds under the
approved batch timing override. CLI finished last. The same 694 test IDs
passed, with 99 CLI, 421 JVM and 174 typechecker cases. The focused CLI
group exercised the new integration case and the earlier private collection
and paired-stream batch cases.

The 941,379-byte archive has SHA-256
`8a043d6bb8d1f5c689b0bb97df3f0525fb5d3b270c4644e6b7547800824c9fde`,
627 indexed payloads and 531 classes. Its 76,297-byte index has SHA-256
`5575a01cafae6ab99c9924cb6867fb2a1cd8f5982f0be9ffc295729e999358e4`.
The 31-row nested ledger records seven checked body slots, five checked
caller boundaries, both generator clauses and the yield of each nested
producer, and thirteen native spans. The shared Iterable companion has
21 authenticated provider and dispatch rows. Ordinary and separately
compiled Ceylon callers exercise all twelve native forwarding slots.

## Independent round one review and compiler repairs

The reviewer requested changes after reproducing incorrect transport for
ordinary named and conditional collecting callbacks, unavailable canonical
empty results in block collectors, and a mixed chain attempting to consume a
registered Array through an application-private call. The pure private
chain and exact registered `expand` and membership controls passed.

The compiler now follows checked collecting demand through immutable aliases
and scoped named functions. It uses the checked input and actual Iterable
result descriptors when generating the real native Callable, including the
exact common element and absence for an inferred branch with an empty arm.
The checked empty path reads the registered singleton. An ordinary named
function retains its own nullable parameter representation behind the adapter,
and a local named collector shares the closure lowering and capture rules.
A separate own named collector calls the verified method on its actual owner.
Both chain operands participate in the same proof. A mixed pair uses registered
transport, and a closed private pair retains the existing private path. These
changes are in caller compilation and fixture coverage. The runtime source
and its authenticated payloads are unchanged from round one.

## 2026-11-29 round two validation

At `068cc733e5512d8d7ae2182c521be78b758bfe6d`, the 1,209 frozen inputs
have manifest SHA-256 `c7ab16a5d1f7505714279fd7f891e134b124c4fa2d6c52fdc2b1fbc6c71859f1`.
The four focused CLI cases passed with the expanded ordinary and separate
compiler witnesses. The clean offline wrapper exited zero in 697.8893226
seconds under the batch timing override. All 28 tasks ran and CLI finished
last. All 694 predecessor test IDs passed with zero failures, errors or skips.
The tasks recorded 99 CLI, 421 JVM and 174 typechecker cases.

Independent strict JAR and directory probes replayed the named, conditional,
empty and mixed-chain findings. The separate caller preserved the actual map
override and its observed collecting descriptors for nullable Element and
Nothing absence. Captured branches and cursor restart passed under both
registrations. The earlier private chain printed `1,2,3,4` and private fold
and comprehension printed `5,4,6` on both compiler/runtime profiles. Direct
and aliased private `Array(stream).chain` forms keep their predecessor
refusals. The review used the frozen caller build and the exact representative
archive, with no candidate edits during the replay.

The clean delta is -6.6002827 seconds from M236.19 and -3.3819554 seconds
from round one. Registered linkage moved from 101.418 to 101.937 seconds.
Selected linkage moved from 29.284 to 28.819 seconds. The 97 other CLI cases
moved from 552.193 to 545.611 summed JUnit seconds. The cumulative M229
wrapper delta is +128.6975407 seconds. The existing cumulative registration,
selected linkage, JVM binary inventory and collision screens remain visible.
The immediate comparison has no new individual growth flag. The commands,
XML, test identity comparison and input hashes are under
`build/m236-20/round-2/completion`.

Both independent source roots contain 283 inputs. They build the same 627
indexed payloads and 531 classes. The archive and index reproduce the round
one bytes above, and each authenticated entry digest matches. The independent
allocator inventories also match, with SHA-256
`6c8ac4d315778a538945b0bd7001f5509a510f7abf46c06e09016b7d656a5f1f`.
Their scoped first-missing reports both have SHA-256
`06423b08c7c202e4281a18563241bfb3464ff57940290a9450aef8b7e98f91a1`.
The earlier View, predicate, throwable and key ledgers retain their bytes.
The staged companion audit verifies 21 provider and invocation paths.

The replay recorded 167 commands, including 86 strict JVM launches with
44 successes and 42 expected refusals. It checks the ordinary application,
the separately compiled Ceylon and typed Java callers, archived predecessor
profiles, and relocated JAR and expanded registrations. A mutated nested
ledger and a mutated `ChainedIterator.class` are rejected at compile and
launch. The predecessor ABI audit finds 493 identical classfiles, and the
28 changed classfiles retain every prior public and protected slot. All
predecessor classes remain present. The paired build archives, index and
class inventory, `javap` witnesses and strict command log are in
`build/m236-20/round-2/repro`.

Three interleaved pairs across 23 matched phases measure summed medians of
54.5286592 seconds for M236.19 and 55.1036124 seconds for M236.20, a
+0.5749532-second delta. The registered source build moved +0.1014488 seconds
and the selected build -0.0414400. Ordinary and separate Ceylon caller
compilation moved +0.2154338 and +0.2574371. Typed observer compilation moved
+0.0091458. Strict typed JAR and expanded launches moved -0.0009951 and
-0.0616082, and the two-loader witness moved +0.0551287. The small matched
increase is concentrated in compiling the additional call and witness paths.
The earlier typed and private cases and both strict launch forms still run.
Raw measurements and medians are in `build/m236-20/round-2/matched phases`.

## 2026-11-29 closure

Independent round two approved the exact 1,209-input candidate at
`068cc733e5512d8d7ae2182c521be78b758bfe6d` with manifest SHA-256
`c7ab16a5d1f7505714279fd7f891e134b124c4fa2d6c52fdc2b1fbc6c71859f1`.
The reviewer confirmed both caller modes and both registered layouts. The
collector preserves its checked parameter and stream result descriptors and
passes the actual callable to virtual map. The review also checked the existing
private chain, fold and comprehension against the predecessor. The working
tree and index were reverified before closure.

The clean run passed 694 tests in 697.8893226 seconds under the batch timing
override. Both source builds reproduced 627 indexed payloads and 531 classes.
The 167-command replay included 86 strict launches, and the matched change was
+0.5749532 seconds. The independent review accepted the measured caller
compilation cost and retained the predecessor ABI and both strict layouts.
M236.21 takes up checked fold, scan and max. M239, M240 and R4.2 remain open.
