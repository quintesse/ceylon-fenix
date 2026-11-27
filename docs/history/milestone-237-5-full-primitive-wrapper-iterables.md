# M237.5 complete primitive-wrapper compilation and iterable views

## 2026-11-27 implementation

The selected product compiles every active declaration in all eight
verified wrapper expansions. Only the compilation copies change the
Generated import and omit two unused imports. The golden generated
sources retain their original bytes. Each indexed family contains the
outer owner, with marker, package-private iterable and anonymous cursor.
The original constructors and static from and instance witnesses retain
their guards. The static iterable factories use the actual primitive
carrier, with all thirteen existing array aliases, copy and clone paths
still present.

The initial isolated javac probe of the complete wrappers reported
160 errors on M236.4. Each failure fell under the expected invariant
iterator signature, absent Null descriptor, inherited override
declarations or super.sequence call. The resolved implementation compiles
all eight families together. The selected Iterable iterator returns a
producer wildcard with the same JVM descriptor. Taken consumes that
wildcard and Skipped forwards it. Subsequence and the existing Java
List observer narrow locally only where the invariant List cursor
requires the exact same element type.

The bounded BaseIterable projection supplies the unresolved checked
Iterable defaults and implements Category<Object>. The existing Category
companion calls virtual contains. The native wrapper overrides retain
their original generic and erased signatures and run through this
inheritance path. The real NativeMap views use the same defaults. Their
nullable values exercise coalesced and virtual map, including a genuine
Integer-or-Character result descriptor. Selected descriptor composition
removes Null, deduplicates alternatives and retains a distinct empty
alternative set for Nothing. This leaves the former direct union and
separate runtime profiles available. Array materialization admits the
five original primitive scalars and nullable Integer. An arbitrary union
can describe a lazy mapped result. The materializer accepts only its
declared storage domain.

Iterable's checked sequence helper uses the real Array constructor and
keeps its erased descriptor for existing collectors. The native
constructors retain the original five unboxing arms for iterator and
sized List routes, Character code point extraction from String, direct
copies for matching native storage, and nullable reference copies.
Independent constructor copies and nested native wrapper views keep the
cursor's order and original element descriptor. The active model keeps
List and Sequential separate from the bounded Iterable hierarchy.

The initial source evidence is under `build/m237-5/probe/`. The common
NonNull resource and license retain the pinned origin. The eight native
catalog rows mark complete generated owners. Earlier exact selected
artifacts keep separate trusted selectors.
[Contract](../../specs/r4-full-primitive-wrapper-iterables.md)
[Provenance](../../IMPORTS.md#m2375-complete-generated-primitive-java-wrappers)
[Inventory](r4-inventory.md#2026-11-27-m2375-complete-primitive-wrapper-families)

## 2026-11-27 focused validation

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The final focused test passed in 20.174 JUnit seconds. The typed fixture
and preserved observer group ran all eight factories with live primitive
storage, distinct snapshots, named guards and annotations, canonical
empty cursor and sequence, actual descriptor identity, UTF-16 code
units, scalar edge values, native floating equality and short-circuit
membership. Strided rest and last retain the original endpoint rules.
The independent sized List, native Array and String source cases were
also exercised. The NativeMap observer checks each newly inherited
operation, null filtering and replacing, mixed result reification, and
independent snapshots of real keys and nullable items. The previous
descriptor registration case and pinned native-input rejection also
passed during targeted development. See `build/m237-5/focused-good.log`
and the retained focused logs and XML.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
executed all 28 actionable tasks. The wrapper exited 0 in **596.1041465
seconds**. All 694 tests passed with zero failures, errors or skips.
The 99 CLI, 421 JVM and 174 checker identities match M236.4. CLI
finished last. The batch's 630-second reference was met.

The 1,056 inputs on `3b1686f2824a7162fccd83bcdc86b1194eebb97d` have matching
before and after manifests at SHA-256
`0b7efd33a2828f6e0a7055136cc259322155a221d8eba87f6386d6d13510e303`.
The wrapper, timeline, full XML and comparisons are under
`build/m237-5/completion/`.

## 2026-11-27 reproduction and relocated consumers

Run `python build/m237-5/repro.py` from the repository root with the
prepared compiler. Two independent exports verified the 257 explicit
source streams. Both outputs produced byte-identical JARs, reports
and golden wrapper sources, without a sibling checkout dependency.

| Artifact | SHA-256 |
| --- | --- |
| Selected String JAR | `ef13d854ec43093692be2e58880932b271e57ae6fc932adcf30115b32dabe725` |
| Selection report | `46d0882ef51efb30c632b170b707a87a252198382c043f5ba200c4aafb7d6bae` |
| 34,212-byte entry index | `b082c7b5dac74a19092cbf639b514d06676e08b949a27a7f2cfd150b529784fc` |

Each JAR contains 239 classes and 49 resources including its index.
All 287 indexed payloads match their sizes and digests. All 32 wrapper
classfiles have explicit source and class digests, with zero deferred
helpers. The eight catalog rows retain their original source hashes
and identify complete generated owners. The compatible branch report
adds exactly 12 checked inherited Iterable occurrences. The earlier
annotation, native-metamodel, generic and Boolean-stream ledgers retain
their bytes. The extra support classes are the original NonNull
definition and three BaseIterable companion classes for stride, null
filter and callable behavior.

Of the 211 previous classfiles, 190 retain their exact bytes. Eight
outer wrappers and thirteen related Array, Sequence, Iterable,
BaseIterable, Null and descriptor classfiles changed. Disassembly
confirms identical executable code and erased slots in Array's
ArrayType and ArrayIterator, Sequence, Reverse and its cursor, and
Subsequence. The generic Taken cursor input widens to the producer
wildcard. The independently compiled prior application producer and
existing interfaces still link.

Independent javac reproduced all 32 family classes and NonNull
against the selected runtime. The external Java fixture compiled
against the JAR alone and passed after relocation under strict JVM
verification. It included the actual Boolean singleton identities.
Prior erased Ceylon producers and newly compiled producers both pass
collection, span, sequence and Boolean traversal witnesses. Relocated
current and earlier generic, annotation, and native map consumers pass.

The preceding selected artifact admits fresh applications through its
original fingerprint. The binary descriptor JAR reproduces M238.4
byte for byte and runs a fresh registered application with all 46 lines.
The numeric replay preserves the current selected scalar application and
the separate complete Float JAR and its 377-line combined oracle. An
altered wrapper cursor, missing authenticated wrapper record and stale
index each fail application publication. The library builder refuses
missing or changed NonNull source before publishing. See the build and
continuation logs in `build/m237-5/repro.log` and
`build/m237-5/repro-resume.log`, the numeric replay log and the annotated
JVM disassembly in `build/m237-5/repro/javap-wrapper-families.txt`.

## 2026-11-27 runtime growth review

| Measure | M237.5 | M236.4 | M238.4 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 596.104 | 584.634 | 589.231 | 569.192 |
| Selected linkage, JUnit seconds | 21.104 | 19.745 | 19.856 | 13.821 |
| Combined registration, JUnit seconds | 44.124 | 43.331 | 43.546 | 33.093 |

The wrapper grew 11.470 seconds (+1.96%) from M236.4, and the expanded
selected case grew 1.359 seconds (+6.88%). Neither reaches its marginal
growth screen. The unchanged registration case moved +0.793 seconds.
The four unchanged linkage peers moved between −0.018 and +0.146 seconds.
The unchanged CLI, JVM and checker median case deltas were +0.053,
+0.001 and +0.001 seconds. CLI remained last.

The cumulative wrapper movement is +26.912 seconds (+4.73%) against
M229 and crosses the growth screen. The established flags are +7.283
seconds for selected linkage and +11.031 seconds for registration.
The serial 74-case CLI command class accounts for 24.865 seconds of
wrapper growth. The named cases contribute 18.314 seconds of that
increase. The other 72 command cases total +6.551 seconds, with the
largest at +1.185 seconds. The startup before the class moved +1.562
seconds and the tail moved +0.485 seconds. The existing registration
and Float outputs match their pinned predecessors. Test timing
variance across the unchanged cases contributes to the observed
wrapper movement. CLI corpus startup and the other cases use the
same coverage and show no additional individual risk signal.
[M238.4 cumulative investigation](milestone-238-4-binary-runtime-descriptors.md#2026-11-27-runtime-growth-review)

Five alternating samples rebuilt both exact JARs and reports. Separate
paired compilations and launches used the same producer and application
surfaces, runtime-only serialization compilation and strict verification.

| Phase median, seconds | M236.4 | M237.5 | Change |
| --- | ---: | ---: | ---: |
| Selected runtime builder | 6.105 | 6.338 | +0.233 |
| Main shared observer javac | 0.961 | 1.019 | +0.057 |
| Strict main observer launch | 0.406 | 0.450 | +0.044 |
| Native serialization observer javac | 0.814 | 0.817 | +0.003 |
| Strict native serialization observer launch | 0.358 | 0.376 | +0.018 |

The sampled work adds about 0.355 seconds. It comes from genuine
source compilation and live view, snapshot and inherited operation
coverage. The selected test uses its existing two observer launches.
The additional stand-alone replay is milestone evidence outside the
timed suite. The pair establishes the marginal cost of the affected
phases. It cannot account for all variation in the integrated case
or the unchanged tests on the cumulative critical path.
See `build/m237-5/builder-timing/comparisons.json`,
`build/m237-5/observer-timing/comparisons.json` and
`build/m237-5/critical-path.log`.

## 2026-11-27 independent review handoff

The candidate is staged on `3b1686f2824a7162fccd83bcdc86b1194eebb97d`.
Run `python build/m237-5/verify-staged.py` to confirm that all 1,056 frozen
inputs match the staged blobs. The only whitespace exclusions are
the preserved original NonNull source lines. Review the archived
complete build profiles, strict replays and growth comparisons in
`build/m237-5/`.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 1,056 frozen inputs and the
694 passing tests in 596.1041465 seconds. Both artifacts reconciled
all 287 indexed payloads. Isolated javac independently reproduced
all 32 wrapper-family classes and the original NonNull class.
The review also verified the twelve checked inherited occurrences,
strict replay with earlier Ceylon fixtures and a separate snapshot
probe.

The reviewer compared the largest marginal unchanged CLI movement,
the canonical Empty and native Callable case, in two alternating
samples per profile. Median times were 13.338 seconds in M236.4
and 13.311 in M237.5. The 1.204-second increase observed in the
full suite did not recur. The reviewer accepted the cumulative
localization and the measured 0.355-second marginal phase cost.
The unchanged case measurements are recorded in
`build/m237-5/review-unchanged-control.json`.

## 2026-11-27 closure

The working tree and staged index match the 1,056 reviewed inputs at
SHA-256 `0b7efd33a2828f6e0a7055136cc259322155a221d8eba87f6386d6d13510e303`
on `3b1686f2824a7162fccd83bcdc86b1194eebb97d`. M237.5 closes the
complete primitive wrapper families, their live iterable views and
bounded snapshot materialization. M236.5 is next. The M237 envelope,
complete source integration and replay remain open.
