# M236.5a checked comparison protocol

## 2026-11-27 split evidence

The normal source-library compiler with the reviewed M237.5 runtime exits 1 for a named-package top-level `least<T>` constrained by `Comparable<T>` and forwarding to `smallest`. The diagnostic is `least.ceylon:1:1: error: Unsupported source-library declaration`. The generic class method probe exits 1 with `Forwarder.ceylon:2:5: error: Source library methods require one positional list without method type parameters`. The existing runtime has a physical `smallest_` owner and the checker accepts the bound and call. A concrete ordinary app exercises its own scalar call path. Separately compiling and invoking the generic Ceylon slot with an independent erased-bound Java actual is needed to exercise the checked forwarding call and operand dispatch.

The authorized split keeps `Comparable`, `Comparison`, `Ordinal`, `Enumerable`, `smallest` and `largest` together in M236.5a with that forwarding path. The eleven numeric units remain in M236.5b. See the [envelope specification](../../specs/r4-checked-numeric-protocol-emission.md).

## Implementation decisions

The selected build allocates the six units from canonical root declarations in the full checked export. Comparison-case bodies, the four Comparable defaults and both extrema pass through the existing scalar IR and Java emitter. Ordinal and Enumerable reuse the checked receiver and term projection whose native Character bridge is already maintained. The selected ABI keeps Object erasure for self-constrained virtual receiver slots and uses Comparable erasure for the static extrema. Their checked recursive type bound is retained in the JVM signature. The prior nonselected profiles keep their previous emitter inputs and output.

The ledger accounts for 29 source branches, the three shorthand `reversed` refinements and derived singleton, constructor and companion slots. It confirms each allocation against compiled classfiles and records checked references, signatures, emitted JVM calls and native linkage. The 223-unit canonical top-level owner index selects roots for this group. Full transitive per-site dependency classification and the 11 remaining original units carry forward under the approved envelope.

The source-library extension checks the exact canonical static targets, recursive bound and two checked positional parameter reads, then uses the existing owner collision, isolated javac, source mapping and publication paths. Tests use generic Ceylon `least` and reordered `greatest` in the same source-library product as the prior producers, native Character for comparison, native Byte and Character for enumeration, and an independent Java actual for virtual comparison, ties, self inequality and inherited defaults. The ordinary Ceylon application uses an independently declared `Rank` so the existing admitted concrete ordering path links to the same runtime slots. A concrete Character argument is a native scalar in ordinary app lowering and the focused probe rejects it as a generic application argument. The new erased forwarding slot executes successfully with actual boxed Character without changing that existing app admission.

## 2026-11-27 focused and frozen completion

The focused CLI run passed the expanded selected linkage case, linked asserted ranking in classes and JARs, and combined registration with the independent producers.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedAssertedRankingRunsInClassesAndJars' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The frozen wrapper exited 0 in **591.6085138 seconds** on Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks executed. The 99 CLI, 421 JVM and 174 checker tests passed and their 694 identities match M237.5. CLI finished last. Before and after manifests agree on all 1,062 inputs at SHA-256 `126217322438627d02bf7139a91ded754a04a3d9378563d30806b244b50e32fc` on `b89d61b5a806aa881c1860c41a9b14e590f2dcaa`. Logs, XML and exact command are under `build/m236-5a/completion/`.

## 2026-11-27 reproducible runtime and linkage

Two independent 257-stream verified source exports produced identical JARs and selection reports. The selected runtime SHA-256 is `95db100082adeaf5c2bd8879b6cc7ccb5822500b23b70bf94c40dae4e697ae76`. The selection report SHA-256 is `908d7f757d1ff54fae5098db634b4d99d55faada99c98d8985f2588ff22e3fe7`. Each archive matches its index of 288 payloads. The 34,327-byte index SHA-256 is `8e007680aeea21e4d896133ff8f5bc2680b6d138092898116c209a215a29ed97`. The only new payload is `checked-ordering.tsv`. Six earlier classfiles changed for checked generic or case metadata. The unchanged native Byte and Character classfiles, six original Ceylon sources, generated wrapper sources and unrelated selection rows all match M237.5. Exactly 29 selected branch rows changed from omitted to emitted.

The separate source-library build emits `producer.least_.least` and `producer.greatest_.greatest`. Each method has one `invokestatic` to the matching runtime holder with descriptor `(Lceylon/language/Comparable;Lceylon/language/Comparable;)Lceylon/language/Comparable;`. The latter method forwards its second parameter first. The normal application also links to both holders. The distinct application classes, observer classes, producer JAR and runtime JAR run with `-Xverify:all --limit-modules java.base` from a relocated directory with a separate empty home. The previous application's compiled classes, producer and both observers also replay against the current runtime.

The prior M237.5 selected archive, an unrelated generic top-level function and a generic class method still give their expected diagnostics without publishing a JAR. A modified authenticated ordering record is refused before source-library publication. A separately compiled scalar control replays all nine lines through the chosen Byte, Float and Integer classes. The M219 archived Float artifact replays all 41 scalar and 377 combined lines. A fresh complete Float build is byte-identical to the previous complete profile and also replays 377 lines. See `build/m236-5a/repro.py`, `build/m236-5a/repro.log`, `build/m236-5a/numeric-replay.log` and the separate disassemblies under `build/m236-5a/repro/`.

## 2026-11-27 runtime growth review

| Measure | M236.5a | M237.5 | M238.4 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 591.609 | 596.104 | 589.231 | 569.192 |
| Selected linkage, JUnit seconds | 21.293 | 21.104 | 19.856 | 13.821 |
| Combined registration, JUnit seconds | 44.118 | 44.124 | 43.546 | 33.093 |

The wrapper decreased 4.496 seconds (0.75%) from M237.5. Expanded selected linkage increased 0.189 seconds (0.90%). Unchanged registration decreased 0.006 seconds. The four unchanged linkage peers moved between −0.274 and +0.006 seconds. Median unchanged CLI, JVM and checker case deltas were −0.011, −0.012 and −0.001 seconds. No marginal screen opened.

The wrapper is 22.417 seconds (3.94%) above M229 and retains the cumulative screen. The serial CLI command class grew 22.389 seconds. The existing expanded selected and registration cases account for 18.497 seconds of that increase. The remaining 72 command cases account for 3.895 seconds, with the class startup shifting −0.214 seconds and the wrapper tail +0.241 seconds. No additional per-case screen opened. The earlier descriptor phase investigation localized the registration work, and the prior primitive-wrapper review isolated the builder and observer growth for selected linkage. [M238.4 measurements](milestone-238-4-binary-runtime-descriptors.md#2026-11-27-runtime-growth-review) · [M237.5 measurements](milestone-237-5-full-primitive-wrapper-iterables.md#2026-11-27-runtime-growth-review)

Three alternating matched samples rebuilt both exact products against the same verified source export. The M237.5 phase used its original changed compiler classes and fixtures against the same provisioned dependencies. The existing compiler, javac and strict launch phases exercised their respective witnesses.

| Phase median, seconds | M237.5 | M236.5a | Change |
| --- | ---: | ---: | ---: |
| Selected runtime builder | 6.229 | 6.278 | +0.049 |
| Ceylon producer library | 3.036 | 3.094 | +0.059 |
| Ordinary Ceylon application | 2.789 | 2.890 | +0.102 |
| Shared observer javac | 1.089 | 1.106 | +0.017 |
| Strict main observer launch | 0.445 | 0.464 | +0.019 |

The sampled marginal work is about 0.245 seconds across checked slot reconciliation, normal source-library forwarding, ordinary application dispatch and the independent Java and native observations. The new checks use the existing selected builder, compile and launch processes. The isolated replay outside the timed suite verifies their outputs. The coverage distinguishes a real forwarded call from a local reimplementation and verifies separately defined native and inherited slots. See `build/m236-5a/matched phases/comparisons.json`, `build/m236-5a/completion/timing.json` and `build/m236-5a/critical-path.log`.

## 2026-11-27 independent review handoff

The candidate is staged on `b89d61b5a806aa881c1860c41a9b14e590f2dcaa`, and `python build/m236-5a/verify-staged.py` confirms all 1,062 frozen input hashes against the staged blobs and working files. `git -c core.whitespace=blank-at-eol,blank-at-eof,space-before-tab,cr-at-eol diff --cached --check` accepts the frozen Windows line endings. The review handoff, exact matched phase timings, XML, replay transcripts and compiled artifacts are under `build/m236-5a/`.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified the 1,062 frozen inputs, the 694 passing test identities and both reproduced 288-payload archives. The review reconciled the six selected units and their 29 source branches, the three shorthand refinements, and the unchanged Byte and Character classes. Independent probes passed for virtual refinements, shadowed target resolution and unsupported source-library shapes. Fresh binary-descriptor and complete Float replays also passed.

The reviewer accepted the 591.6085138-second clean run and the timing disposition. Against M237.5, selected linkage grew 0.189 seconds and registration decreased 0.006 seconds. Three matched phase pairs accounted for about 0.245 seconds of marginal work. The cumulative movement from M229 remains localized to the established linkage and registration cases.

## 2026-11-27 closure

The working tree and staged index match all 1,062 approved inputs at SHA-256 `126217322438627d02bf7139a91ded754a04a3d9378563d30806b244b50e32fc` on `b89d61b5a806aa881c1860c41a9b14e590f2dcaa`. M236.5a closes the six original ordering units and the bounded generic source-library forwarding path. M236.5b is next for the eleven remaining original numeric units. M236, M237, M238 and full-target mixed integration remain open.
