# M236.5b checked numeric protocol emission

## 2026-11-27 implementation decisions

The selected runtime consumes the eleven byte-pinned original units in the approved handoff. The verified export retains their branches by canonical declaration identity in the same checked model as the ordering family. The selected emitter allocates checked interfaces, bound signatures, executable bodies and the two static holder slots before body lowering. The number emitter now shares its default and companion path with Invertible, Integral and Binary. Numeric operator lowering selects its normal checked virtual protocol slot. The separate whole-Float profile continues to use its previously admitted source set and JVM ABI.

The published self-typed virtual slots erase to Object. The two holders erase to Summable and Numeric respectively. The Numeric-bound `times` holder dispatches through the checked Multiplicable slot. Integral's assertion admission identifies the leading guard's actual throw node in the verified modulo body and the canonical AssertionError constructor. Its String interpolation dispatches to the checked Object.string getter allocated on Integral. Binary's pinned default expression supplies `set$bit`, while the omitted-argument overload calls the virtual supplier and `set` on its receiver. The selected Binary method also carries the checked `Defaulted` metadata on `bit`.

The first integration run exposed an earlier demand-selection walk that still visited the body of an admitted source-library forwarder. It demanded the bundled arithmetic function and tripped the application-machinery check. Demand selection now skips exactly the checked forwarding declaration bodies owned by the source-library emitter and still visits user imports and other declarations. Forwarding accepts an exact recursive bound and the canonical target in the authenticated runtime allocation. Ordinary applications and unrecognized source-library shapes keep their existing admission paths.

The selected graph ledger records source attribution, recursive cases, parameter constraints, exact erased and generic slots, checked target references, classfile invocation edges, derived slots and native Byte bridges. The complete mixed-source dependency graph and unresolved cross-family edges carry into M239. No upstream source bytes or native Byte/Character bodies were edited. [Approved contract](../../specs/r4-checked-numeric-protocol-emission.md)

The artifact audit caught eight newly emitted sources recorded in the selection report without packaged provenance rows. The initial clean attempt was interrupted before completion. The selected allocator now contributes every checked numeric source digest to the packaged provenance, and the existing CLI observer verifies all eleven rows against the pinned export.

## 2026-11-27 focused and frozen completion

The entire GenericReferenceCompilerTest family and the selected linkage, legacy Binary and cumulative Float CLI cases passed the focused run. The selected linkage case also passed after the packaged provenance correction.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linksOriginalBinaryDefaultsAcrossIndependentArtifacts' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The corrected frozen wrapper exited 0 in **590.7022878 seconds** on Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks executed. The 99 CLI, 421 JVM and 174 checker test identities match M236.5a, with 694 passes and zero failures, errors or skips. CLI finished last. The 1,066 before-and-after input hashes match manifest SHA-256 `20dcfd1014d6e7fc92c12c46d72ef5bd4563c5376166a7efcf777e13b2414244` on `171365ef4aa3ad9b65816ec6af1b0b497d888944`. See `build/m236-5b/completion/`.

## 2026-11-27 reproducibility and linkage

Two independent 257-stream verified exports produced the same selected JAR at SHA-256 `6acee3dbbc24373874daa47e174b74403206300c527ce3dbea66e8975fedc1f3` and selection report at `dd7014266659e1f0ebe2c349e0ef67769dadd1c3faa4088148beb517c51d8592`. Each matches its 299 indexed payloads and 35,457-byte index SHA-256 `b19366f119107fef223f9c20dbd18cb690173a74d29593489e922049bff34070`. Ten new classes and the numeric ledger were added. The five changed prior classes are Summable, Invertible, Binary and the last two interfaces' companions. Prior Byte, Character, Integer, Float and ordering classfiles and the generated wrapper sources match M236.5a. All eleven source digests appear in the packaged provenance. The eleven-unit ledger accounts for 66 branches, with 63 newly emitted and three prior owner rows reconciled. Actual bytecode also confirms nine bodies, the Binary default argument, Number's refinement, the Integral Object.string slot and five native Byte bridges.

The current relocated application, generic source-library JAR, independent observer and selected runtime pass with `-Xverify:all --limit-modules java.base` and an empty home. The generic Ceylon producer issues the real `plus_` and `times_` static calls, while `times_` uses the inherited `Multiplicable.times` slot. The strict observer detects the reversed forwarding input order, exact modulo interpolation and short circuit, reversed `divides` receiver and virtual Binary supplier. Ordinary Ceylon application compilation exercises both arithmetic and extrema on direct source witnesses.

Negative probes retain the existing diagnostics and leave no output for an older selected archive, a different recursive bound, a shadowed target, an unrelated generic declaration and a generic class method. A modified numeric ledger is refused before publication. The prior M236.5a ordering producer and observers pass against the new runtime. A fresh binary-descriptor artifact matches the archived bytes and replays all 46 lines as a plain app and through JAR and expanded-directory registration. The existing nine-line scalar control and both archived M219 Float replays pass. The freshly built complete Float archive keeps its prior bytes and passes the 377-line replay. See `build/m236-5b/repro.log`, `build/m236-5b/numeric-replay.log` and `build/m236-5b/binary-replay.log`.

## 2026-11-27 runtime growth review

| Measure | M236.5b | M236.5a | M238.4 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 590.702 | 591.609 | 589.231 | 569.192 |
| Selected linkage, JUnit seconds | 22.249 | 21.293 | 19.856 | 13.821 |
| Combined registration, JUnit seconds | 44.300 | 44.118 | 43.546 | 33.093 |

The wrapper decreased 0.906 seconds against M236.5a. Selected linkage increased 0.956 seconds (4.49%) and unchanged registration increased 0.182 seconds. The four unchanged CLI linkage peers moved from −0.011 to +0.225 seconds. Median deltas for unchanged CLI, JVM and checker cases were −0.001, +0.012 and +0.001 seconds. No marginal threshold was reached.

The wrapper is 21.511 seconds (3.78%) above M229 and retains the cumulative screen. The serial CLI command class grew 22.596 seconds. Established selected linkage and registration account for 19.635 seconds of that growth. The remaining 72 command cases account for 2.960 seconds with class startup −1.143 seconds and wrapper tail +0.057 seconds. The same two cumulative case flags remain. CLI is still the last finishing test task. Earlier matched samples localized the descriptor and primitive-wrapper work. [M238.4 timing](milestone-238-4-binary-runtime-descriptors.md#2026-11-27-runtime-growth-review) · [M237.5 timing](milestone-237-5-full-primitive-wrapper-iterables.md#2026-11-27-runtime-growth-review) · [M236.5a timing](milestone-236-5a-checked-ordering.md#2026-11-27-runtime-growth-review)

Three alternating matched pairs rebuilt both exact products and used the corresponding checked Ceylon and Java fixtures with the same provisioned dependencies.

| Phase median, seconds | M236.5a | M236.5b | Change |
| --- | ---: | ---: | ---: |
| selected source build | 6.234 | 6.307 | +0.073 |
| Ceylon library | 3.037 | 3.087 | +0.050 |
| Ceylon application | 2.853 | 2.897 | +0.044 |
| observer javac | 1.087 | 1.160 | +0.073 |
| strict relocated observer | 0.454 | 0.522 | +0.068 |

The sampled marginal work was about 0.308 seconds across checked compilation, the two independent Ceylon forwarders and the expanded Java comparison. The check reuses the existing selected build, Ceylon compiler, javac and strict observer processes. The expanded observer distinguishes the actual virtual calls, argument order and default dispatch. See `build/m236-5b/matched phases/comparisons.json`, `build/m236-5b/completion/timing.json` and `build/m236-5b/critical-path.log`.

## 2026-11-27 independent review handoff

The candidate is staged on `171365ef4aa3ad9b65816ec6af1b0b497d888944`. `python build/m236-5b/verify-staged.py` matches all 1,066 frozen input hashes against the staged blobs and working files. The staged whitespace check treats the frozen Windows line endings as line terminators. The reproducible build and replay evidence, timing measurements, compile logs and handoff are in `build/m236-5b/`.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer confirmed 1,066 frozen inputs, 694 fresh passing test identities and both reproduced 299-payload archives. All eleven pinned source hashes match the packaged provenance. The ledger accounts for 66 numeric branches, including 63 newly emitted branches. Strict current and prior witnesses verify the original virtual defaults and operators, generic Ceylon forwarding and the native Byte paths.

The reviewer accepted the 590.7022878-second clean completion and the growth disposition. Selected linkage grew 0.956 seconds against M236.5a, and the three matched phase pairs measured approximately 0.308 seconds of marginal work. The cumulative wrapper difference from M229 is 21.511 seconds, with the established linkage and registration cases accounting for 19.635 of the CLI command class's 22.596 seconds of cumulative growth.

## 2026-11-27 closure

The working tree and staged index match all 1,066 approved inputs at SHA-256 `20dcfd1014d6e7fc92c12c46d72ef5bd4563c5376166a7efcf777e13b2414244` on `171365ef4aa3ad9b65816ec6af1b0b497d888944`. M236.5b closes the eleven remaining numeric units and completes the 17-unit target with M236.5a. M237.6 is next and M236.6 is pending. The M236, M237 and M238 envelopes and full-target mixed integration remain open.
