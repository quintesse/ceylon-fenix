# M237.6 complete Float in the selected mixed runtime

## 2026-11-27 implementation decisions

The existing selected String output now compiles the 122-slot native Float from its explicit verified source export in the same javac invocation as the selected owner set. Its parser, formatter, StringBuilder and Character span use the original checked roots from that export's semantic model. The historical complete Float builder retains its own profile and source selection. The numeric and descriptor capabilities are admitted by an authenticated mixed runtime record and its exact entry index.

The shared Iterable index default uses the original checked cursor algorithm. The selected `SequenceSpans` intersection redeclares the existing List index slot to resolve javac's abstract/default conflict, preserving the selected List and Array implementations. The checked Nothing-extremum call exposed the absence of the historical bottom descriptor factory. The mixed descriptor adds its pinned field and factory while preserving the selected Null and union code. Empty union projection uses the canonical bottom descriptor.

The native comparison failure uses the selected boxed String Exception constructor alongside the existing Java String path. The selected String retains the original measure, repeat and reversed excerpts. Selected Util retains its existing code and adds the pinned Throwable-message method. The main ledger verifies all six calls in emitted bytecode and distinguishes parser and formatter calls into `java.base`.

The historical enhanced static equality body accepts private Fenix numeric carriers. The historical instance method delegates directly to that body, which the mixed runtime probe observed accepting such a carrier. The selected mixed adaptation limits the instance entry to native Float and Integer instances before using the shared equality body. Static private-carrier dispatch and the original strict mixed-integer boundary remain intact. The independent M219 product retains its exact archived contract and bytes. [Approved contract](../../specs/r4-mixed-complete-float.md)

## 2026-11-27 focused and frozen completion

The selected relocated linkage case and the independently built cumulative Float CLI case passed the focused run. The clean run used the same frozen production, build and fixture inputs.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **585.5000678 seconds** on Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks executed. The 99 CLI, 421 JVM and 174 checker tests match the 694 identities in M236.5b, with zero failures, errors or skips. CLI finished last. The 1,070 before-and-after input hashes match SHA-256 `24ae86a8dcdade9df1831af7615ab962782a2ec6011597a09e37a39acaae00fa` on `2c524530c0ec6a9c2f9707e55b24e757fe4dce9b`. See `build/m237-6/completion/`.

## 2026-11-27 reproducibility and linkage

Two independent 257-stream verified exports built the same selected JAR at SHA-256 `3368f568b77d196d492d7a0c06d840530a51e33288bfa6b3241ce4d3af47a412` and selection report at `a7c81c0031b35d0b8b6303800a3f5b106a930db913c6d2d7902d807b26f5fc36`. Each contains 257 classes and 309 verified payloads. The 36,574-byte index has SHA-256 `9ef9bd94dff0b38dd76434a6bfe2fa0337ed981be93e93d7aac4988f1fa41a99`. The new entries are eight helper classfiles and two binding ledgers. Seven prior classfiles carry the required Float, shared owner and bottom descriptor changes. The five additional Iterable compilation-unit classfile changes have identical `javap -p -c -s` output. All other predecessor classes and generated sources match.

The selection report retains the 257 source digests. The new ledger verifies 122 Float constructors and methods with the same descriptors as M219, including 18 synthetic bridges. It records 38 checked and four Fenix bindings, eight source-attributed helper classes, nine invocation sites to six shared member slots and two JDK leaves. The report marks 59 additional emitted branch rows, for 319 total, and two additional emitted platform rows, for 31 total. The former Float scalar projection gives way to the pinned complete source, and the native inventory changes only the Float disposition. Selected Array, Integer, Byte and Character classfiles retain their prior bytes.

The relocated application, separately compiled Ceylon library and independent Java observer pass in a fresh JVM using `-Xverify:all --limit-modules java.base` and an empty home. Bytecode inspection confirms erased interface calls to Number, Exponentiable and Comparable and invocation of all four formatter default suppliers. The observer passes the same native Float read from the live double-array view into the checked code. It verifies both array views, indexed and streamed aggregate dispatch, signed zero, NaN, checked Nothing and Null, native comparison failure, equality around ±2⁵³ and all five formatting arities. The independently compiled Ceylon parser, parse-result and formatter witness portions reproduced the historical 8-, 2- and 20-line oracles against the mixed runtime. Those runs entered the historical witness suffixes directly by removing their calls into the older Singleton fixture chain.

The prior selected artifact rejects the new source-library caller without publishing output. A tampered mixed binding ledger is rejected before publication. Earlier selected Ceylon and Java artifacts pass unchanged against the new runtime. The nine-line scalar control and archived 41- and 377-line M219 replays pass. A fresh complete Float archive matches its preceding independent build and the archived Float class and marker, then reproduces all 377 lines. The fresh binary-descriptor JAR matches its predecessor byte-for-byte and passes the 46-line plain, registered JAR and registered expanded-directory replay. See `build/m237-6/repro/`, `build/m237-6/current oracles/` and the audit logs in `build/m237-6/`.

## 2026-11-27 runtime growth review

| Measure | M237.6 | M236.5b | M238.4 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 585.500 | 590.702 | 589.231 | 569.192 |
| Selected linkage, JUnit seconds | 21.962 | 22.249 | 19.856 | 13.821 |
| Combined registration, JUnit seconds | 43.882 | 44.300 | 43.546 | 33.093 |

The wrapper decreased 5.202 seconds against M236.5b. Selected linkage decreased 0.287 seconds and combined registration decreased 0.418 seconds. Four unchanged CLI linkage peers moved from −0.144 to −0.006 seconds. Median deltas for unchanged CLI, JVM and checker cases were −0.006, −0.021 and 0 seconds. No marginal threshold was reached.

The wrapper is 16.308 seconds (2.87%) above M229, below the combined 15-second and 3% wrapper screen. The two established expanded cases retain their individual cumulative flags and grew 18.930 seconds between them. The CLI command class grew 17.121 seconds overall, while its other 72 cases decreased 1.807 seconds. Class startup moved −0.921 seconds and the wrapper tail moved +0.108 seconds. CLI remains last. [Earlier cumulative evidence](milestone-236-5b-checked-numeric-protocols.md#2026-11-27-runtime-growth-review)


Three alternating matched pairs rebuilt the exact predecessor and candidate artifacts and used the corresponding Ceylon and Java fixtures with the same provisioned dependencies.

| Phase median, seconds | M236.5b | M237.6 | Change |
| --- | ---: | ---: | ---: |
| selected source build | 6.491 | 6.547 | +0.055 |
| Ceylon library | 3.065 | 3.130 | +0.065 |
| Ceylon application | 2.923 | 2.913 | −0.010 |
| observer javac | 1.160 | 1.196 | +0.036 |
| strict relocated observer | 0.509 | 0.546 | +0.037 |

The sum of phase median deltas is 0.183 seconds. The expanded case reuses the existing selected build, Ceylon compiler, Java compiler and relocated launch. See `build/m237-6/matched phases/comparisons.json`, `build/m237-6/completion/timing.json` and `build/m237-6/critical-path.log`.

## 2026-11-27 independent review handoff

The candidate is staged against M236.5b. `python build/m237-6/verify-staged.py` matches all 1,070 frozen inputs with their staged and working bytes. Review handoff, artifact inspection, strict launches and runtime growth evidence are in `build/m237-6/handoff.md` and its referenced logs. The frozen Ceylon fixture keeps its terminal blank line to preserve the exact tested bytes.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified the 1,070 frozen inputs, the 694 matching passing test identities and both 309-payload products. The source-built mixed Float has 122 constructor and method slots, including 18 synthetic bridges, and 42 checked or Fenix bindings. All eight helper classfiles and six shared ABI links were verified alongside the exact predecessor bytes for unaffected owners. Independent strict probes confirmed erased generic bridges on live-array boxes and the actual inherited iterator lookup. The descriptor and legacy Float profiles passed strict replay.

The reviewer accepted the 585.5000678-second clean completion and the timing disposition. The selected case took 21.962 seconds against 22.249 in M236.5b, with about 0.183 seconds of measured marginal work across the five matched phase medians. Both individual cumulative flags remain accounted for by the selected linkage and combined registration cases. The cumulative wrapper remained below the combined screen.

## 2026-11-27 closure

The staged and working files match all 1,070 approved inputs at SHA-256 `24ae86a8dcdade9df1831af7615ab962782a2ec6011597a09e37a39acaae00fa` on `2c524530c0ec6a9c2f9707e55b24e757fe4dce9b`. M237.6 closes complete native Float in the selected source-built runtime. M236.6 is next and mixed Integer parsing is pending. The M236, M237 and M238 envelopes and full-target R4.2 integration remain open.
