# M236.17 checked SearchableList inclusion ranges

## 2026-11-28 implementation

The base d966d7736536d83f87afc274fe805fae5999617f contains the independently
approved M236.16 fixed-index profile. The earlier 283-file source exports
produced the same 1a1deecec0ca9f1849fa6b8cb2753be3e8aa3871c306f9a54a72e4fdd4ac85f2
archive with 589 authenticated payloads and 498 classes.
[M236.16 closure](milestone-236-16-checked-searchable-list-includes-at.md#2026-11-28-closure)

The compiler verifies the original SearchableList default expressions and
for/else statements, including the two size reads, their left-associative
signed length arithmetic, and the exact virtual calls. The registered
SearchableList interface and companion share the same three bodies. They use
a package-private Integer cursor specialization derived from the existing
VerifiedMeasure and verified Sequence.Reverse models. This is the exact
registered traversal specialization, so the earlier private application
Range and Measure carriers require no ABI change. The allocator receipts
bind the checked forward measure, the reversed occurrence, the real native
successor and the indexed neighbour. Positive and nonpositive sizes follow
the source factory selection. The forward cursor does no terminal arithmetic
on opening or on its first pull. The reverse cursor uses checked neighbour
on its first indexed pull, including when that read overflows.

Array and String keep 24 native spans including six zero suppliers. All
six Array inclusion calls use the actual companion. Each generic String
boxed fallback uses that same companion on the original receiver. Static
String enters the original native fast path or boxes the original text after
its own normalization. The actual body slots are registered with the same
owner and source allocator. The String projection qualifies Defaulted only
in the appended spans, preserving the preexisting String iterator bytes.

The typed observer distinguishes the checked and native paths, including
the forward indices 1 and 2, reversed 1 and 0, extreme signed length
overflow, first-pull successor wrap, first reversed-pull neighbour failure,
early exits, actual nullable storage and virtual firstInclusion. Both
normal compiler modes preserve named receiver and argument order, both
arities, optional results and actual Array and String patterns.
[Specification](../../specs/r4-checked-searchable-list-inclusion-ranges.md)

## Frozen validation

The standalone root executed the fresh wrapper command on Windows 11 and
Eclipse Temurin JDK 25.0.4.1+1.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in 627.5940168 seconds, below the normal 630-second gate. All 28
tasks executed and CLI finished last. CLI 99, JVM 421 and typechecker 174
made 694 identical IDs with zero failures, errors and skips. The focused
CLI and JVM checks including the earlier Measure traversal and private
saved-measure query refusal passed on the same inputs in 1m20s. The 1,185
frozen paths match across the run at
37b283a9549cc17977385a1fb29ff2a1d0b3da097fff37ca5e2921795bebeb03.

Both 283-file isolated source exports reproduced the 890,632-byte archive
070be029bee49f63c93e0a515cd586d853073af308466c78ca6c5addb856b121
with 591 authenticated payloads and 499 classes. The 72,179-byte index
fingerprint is 96aefcbaa26123a18837bc02c4bf118aebbb4e51cf9ba40a03dfb8dbdd4ee3e1.
Both inventories and scoped first-missing reports match. The output adds
one package-private cursor class and one stage ledger to the preceding
archive. Array, String, SearchableList and its companion retain every
previous visible descriptor and staticness. All 494 other predecessor
classes are byte-identical, including String's native iterator. The
preceding fixed-index and Correspondence ledgers are unchanged.

The 123 recorded replay commands include 67 strict JVM launches using an
empty home, java.base and -Xverify:all. There were 34 successful launches
and 33 expected refusals over both archive forms and earlier profiles.
The exact separate caller checks use an explicit exists binding and
preserve native Integer boxes and null. Independent predecessor probes also
confirmed the existing source-library admission boundary for implicit
exists statement bindings and optional locals initialized from unrelated
own-call expressions. Evidence is in build/m236-17/completion and
build/m236-17/repro.

## Runtime growth

The M236.16 comparison is -74.6679158 seconds at wrapper exit, -14.452 for
expanded registered linkage, -4.759 for the unchanged selected linkage
and -51.964 summed over other command cases. Against the M229 batch start
the corresponding changes are +58.4022349, +50.483, +11.042 and -4.619.
The earlier cumulative growth remains visible within the successful clean
run.

Three interleaved pairs measured 23 identical phase names. The sums of the
phase medians are 49.598217 and 49.658964 seconds, a +0.0607473 second
difference. The explicit source build moved +0.004229, the separately
compiled Ceylon library +0.051840, the typed Java compiler -0.005950 and
the two-loader witness -0.005694. The unchanged selected build retained its
earlier exact output and moved +0.001848. The matched phases did not
reproduce the large drop in full wrapper time. The raw commands and samples
are in build/m236-17/matched phases. All previous coverage remains active.

## 2026-11-28 closure

Independent round one approved the exact 1,185-path manifest
37b283a9549cc17977385a1fb29ff2a1d0b3da097fff37ca5e2921795bebeb03
at d966d7736536d83f87afc274fe805fae5999617f. Independent ordinary, separate
and typed probes confirmed the real native range entries, nullable results,
canonical Empty, original named order, and the checked overflow and reverse
failure paths in both strict layouts. Separate explicit exists bindings
worked for exact calls and same-library forwarding. The reviewer confirmed
the exploratory implicit guard and unsupported optional local restrictions on
the predecessor, outside this milestone.

The approved clean passed all 694 tests in 627.5940168 seconds. Both isolated
products reproduced 591 authenticated payloads and 499 classes, with 67
strict launches and every predecessor public/protected descriptor intact.
Matched phases moved +0.0607473 seconds. M237.10 is next for complete native
exceptions and stack traces. M239, M240 and full R4.2 remain open.
