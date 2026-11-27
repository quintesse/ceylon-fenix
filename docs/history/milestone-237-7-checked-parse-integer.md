# M237.7 checked Integer parsing in the selected mixed runtime

## 2026-11-27 implementation decisions

The verified export retains all nine declarations of the original Integer parser unit. The shared checked lowering allocates both callable surfaces, the two package-local helpers and the five package-local constant fields by declaration identity. Both radix suppliers evaluate their attached checked source expressions. The public wrapper's omitted-radix entry calls its own supplier and then the two-argument wrapper. The package-local implementation and live runtime limits supply the checked arithmetic and errors.

The parser required ordered exists/is narrowing, a literal Character case with a checked else, and definite assignment for its three eager but deferred locals. The shared function emitter preserves direct returns in the checked holder path so javac verifies completion and sees the same abrupt branches as the source checker. The application path retains its existing assignment and switch admissions. Code-point reads and membership call the real selected String slots, including the newly selected nullable first getter. Character interpolation calls the native Unicode string operation. Both accumulation tests and the strict suffix comparison use their checked operands and order.

The source export supplies the exact three native Integer.parse methods and annotations. A source and slot ledger binds them and the String.first excerpt to compiled targets. The ordinary compiler authenticates the new profile and resolves the known static or shared callable by model identity. Public optional and union numeric carriers now identify their actual box owner. The new Ceylon caller tests both physical arities and narrowing, and an independent Java observer passes the real parsed Integer to a separately compiled Ceylon arithmetic class. [Approved contract](../../specs/r4-checked-parse-integer.md)


## 2026-11-27 focused and frozen completion

The selected linkage and independently built cumulative Float CLI cases passed the focused run. The final focus also checked the exact native String excerpt row.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **595.3174482 seconds** on Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks executed. The 99 CLI, 421 JVM and 174 checker identities match all 694 from M236.6, with zero errors, failures or skips. CLI finished last. The 1,079 before-and-after hashes match SHA-256 `e18d0d7bd914f3116d9de43e8b94c2fe068fbb54049c4aa59b919cdfc14031b9` on `150b4e45c6e0ecf7ce5900497e50b7b18cf000d4`. See `build/m237-7/completion/`.

## 2026-11-27 reproducibility and strict linkage

Two independent 257-stream verified source exports produced the same selected JAR at SHA-256 `aa0e0fba93d12e7e3b4238c427269be26931c241d3f1d79f136d4a9426ab8161` and the same selection report at `efb1437961a4479909423d8baf17ed48eeba5b9a69c0c5321e812b33b96ba697`. Both archives have 259 classfiles and 312 verified payloads. The 36,913-byte index hashes to `cca36464505a39d0abb16c50ec86bc881c42fd29e8b544952a5586df32070e89`. The new parser holders and binding record extend the previous inventory. Only the Integer and String classfiles changed among existing owners. Their existing slots retain the same disassembled instructions, with constant-pool indices normalized. The complete Float classfile, mixed Float binding data and prior wrapper output bytes match.

The selection report attributes all nine checked parser declarations, the native Integer parse contract and native String.first. The new ledger records the four checked methods, five constant fields, their radix suppliers, three exact native forwarders and the native String excerpt. It verifies the four actual parser calls to String and both leaves of the nullable first getter. The source export independently reproduces each input and excerpt hash. Java reflection confirms preserved native union, parameter name and default metadata.

The ordinary Ceylon parser caller uses all four public arities and actual Integer unboxing. Its five exact oracle lines pass after relocation in an empty-home JVM with `-Xverify:all` and only `java.base`. The independent Java consumer uses the real parser, wrapper, Integer box, ParseException and Character owners from that runtime. It checks decimal and alternate radix bounds, signed zero, ASCII case, all decimal SI suffixes, ordinary radix-36 digits, the strict suffix threshold, precise supplementary-character text, both overflow messages and the illegal-radix assertion. It verifies the Integer's defining source and original descriptor before calling an independently compiled Ceylon arithmetic class. An authenticated older selected runtime rejects the new caller, and a modified binding record is refused before any output is published.

The earlier selected Ceylon and Java artifacts replay unchanged against this mixed runtime. The historical checked Float parser, parse-result and formatter portions match their 8-, 2- and 20-line oracles. The nine-line scalar witness and the archived 41- and 377-line standalone Float replays pass. The freshly built standalone Float archive retains its predecessor bytes and passes the 377-line witness. The two-argument binary descriptor profile reproduces its earlier archive and all 46 lines in plain and both registered modes. The enhanced M236.6 descriptor profile reproduces its archived bytes and passes both Nothing launches and the typed loader observer. See `build/m237-7/repro/` and the logs in `build/m237-7/`.

## 2026-11-27 runtime growth review

| Measure | M237.7 | M236.6 | M237.6 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 595.317 | 592.564 | 585.500 | 569.192 |
| Selected linkage, JUnit seconds | 23.272 | 21.805 | 21.962 | 13.821 |
| Combined registration, JUnit seconds | 51.467 | 51.272 | 43.882 | 33.093 |

The wrapper increased 2.754 seconds (0.46%) on M236.6. Selected linkage increased 1.467 seconds (6.73%) and registration increased 0.195 seconds. Unchanged CLI linkage peers moved from −0.056 to +0.054 seconds. Median deltas for unchanged CLI, JVM and checker cases were +0.008, +0.0045 and 0 seconds. No new marginal threshold was reached.

The wrapper is 26.126 seconds (4.59%) above M229 and reaches the cumulative screen. Selected and registration linkage account for 27.825 seconds of the full CLI command class's 26.047-second increase. The other 72 command cases together decreased 1.777 seconds. CLI remains last. [Prior matched registration evidence](milestone-236-6-checked-type-metamodel-protocols.md#2026-11-27-runtime-growth-review)


Three alternating matched pairs rebuilt the exact preceding and current selected artifacts and exercised their respective Ceylon and Java sources. The current profile also compiled and launched the new ordinary Ceylon parser witness.

| Phase median, seconds | M236.6 | M237.7 | Change |
| --- | ---: | ---: | ---: |
| selected source build | 6.705 | 6.748 | +0.043 |
| Ceylon library | 3.231 | 3.187 | -0.044 |
| Ceylon application | 2.965 | 2.992 | +0.027 |
| observer javac | 1.218 | 1.247 | +0.029 |
| strict relocated observer | 0.558 | 0.572 | +0.014 |
| Integer Ceylon compilation | — | 2.891 | +2.891 |
| strict Integer launch | — | 0.170 | +0.170 |

The sum of phase medians increased 3.130 seconds. The new independently compiled caller and strict launch contribute 3.061 seconds. The shared phase medians move by +0.070 seconds in total. The clean case increased 1.467 seconds with the full suite running. See `build/m237-7/matched phases/comparisons.json`, `build/m237-7/completion/timing.json` and `build/m237-7/critical-path.log`.

## 2026-11-27 independent review handoff

The candidate is staged against M236.6. `python build/m237-7/verify-staged.py` matches all 1,079 frozen input blobs and working files. The reproducible builds, source verification, strict launches and runtime growth evidence are in `build/m237-7/handoff.md` and its referenced logs.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 1,079 frozen inputs, 694 matching passing test identities, both 312-payload artifacts and the nine checked parser declarations. The three native forwarder excerpts and String.first retain their verified source and JVM bindings. Independent checks covered all radices, suffix cutoffs and an ordinary Ceylon caller with both success and else narrowing paths. The prior mixed Float and descriptor witnesses passed strict replay.

The reviewer accepted the 595.3174482-second clean run and the timing disposition. The selected linkage case increased 1.467 seconds against M236.6. Three matched phase pairs measured 3.1302 seconds of marginal work, with 3.061 seconds in the added ordinary Ceylon compiler and strict launch processes. The two cumulative timing flags remain localized to the expanded linkage and registration cases.

## 2026-11-27 closure

The staged and working files match all 1,079 approved inputs at SHA-256 `e18d0d7bd914f3116d9de43e8b94c2fe068fbb54049c4aa59b919cdfc14031b9` on `150b4e45c6e0ecf7ce5900497e50b7b18cf000d4`. M237.7 closes checked Integer parsing in the selected mixed runtime. M237.8 is next for complete native Integer and M236.7 is pending. The M236, M237 and M238 envelopes and full-target R4.2 integration remain open.
