# M236.9 checked Summary and Map factories

## 2026-11-27 implementation

Built on M236.8 at `84213f7b8d52fae4e3ead3ed11c91c109f621a48`. The registered mixed product selects the actual checked declarations from retained `Iterable.ceylon`, `Map.ceylon` and `Array.ceylon`. The source export and its pinned native Array input are unchanged. The new owners are assembled with the selected shared sources in the existing single javac invocation. The compiler uses the graph's declaration and expression identities for checked bodies and the authenticated classfile bindings to call the real virtual summarize slot and the two map entry points.

The body writer keeps source execution order for constructor initialization, nullable bindings, chain traversal, named arguments, existing-node accumulation, bucket allocation and iterator state. Each callback is carried through the existing runtime Callable with its real unary or binary erased slot and the checked scalar argument and result types. An ordinary program's private tuple or sequence carrier triggers a diagnostic when passed as a registered stream. The Ceylon language declarations retain their original signatures.

The JVM Map ABI retains the key descriptor already passed to BaseMap and uses it with the existing item descriptor for the checked default clone. Summary supplies both directly and returns itself from its original clone override. The unchanged InternalMap owner keeps its native copy override. The selected mixed Array stages the original native named marker, long-size check, size delegates, and fill body. A nullable applied GroupEntry descriptor remains on the Array while its underlying reference array uses the actual GroupEntry component.

The maintained independent Ceylon and JDK witnesses cover two rehash boundaries, traced hash and equality, original key retention, present-null definitions and fallback, independent cursors and reified entries, eager failure and exhaustion, source mutation after construction, null-group skipping, default and captured chooser behavior, clone dispatch, and the real native size clipping and reference fill. Set-valued keys, the Set family and broader generic collection support remain open.

[Approved specification](../../specs/r4-checked-summary-map.md) · [M236.8 source graph and allocation](milestone-236-8-checked-owner-dependency-graph.md) · [M237.9 InternalMap](milestone-237-9-checked-internal-map.md)

## 2026-11-27 clean validation and runtime growth

The focused registered Map, selected String linkage and both source-pin rejection cases passed. The final focused registered Map rerun passed in 1m04s, exercising the Ceylon callback paths and the private stream diagnostic. On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen command below exited 0 in 610.5807229 seconds. CLI finished last. All 694 preceding test IDs ran freshly, including 99 CLI, 421 JVM and 174 typechecker cases with zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 1,102 frozen inputs match SHA-256 `5575ec71e500b0152a29fffaa2f40f3a66da02c93c23a1b00ab07f6575be467f` at `84213f7b8d52fae4e3ead3ed11c91c109f621a48`. The clean wrapper dropped 5.4140274 seconds against M236.8. The expanded registered case took 67.296 seconds against 67.769, while selected linkage took 24.896 against 24.807. No marginal screen fired. The CLI command class started 1.001 seconds earlier and its remaining command-case work decreased 3.499 summed seconds. Its final wrapper tail decreased 0.529 seconds.

The M229 comparison trips the cumulative wrapper and the two previously expanded CLI case screens. The wrapper increased 41.3889410 seconds from 569.1917819. The registered case added 34.203 seconds and the selected case added 11.075 seconds, for 45.278 summed case seconds of new checked, native and registration coverage across the batch. Unchanged CLI and JVM controls moved -4.124 and -5.652 summed seconds. The typechecker controls moved +2.834 seconds. These overlapping case sums measure work and do not represent the wrapper critical path. Full input and JUnit evidence is under `build/m236-9/completion/`. The CLI timing decomposition is in `build/m236-9/critical-path.log`.

## 2026-11-27 reproducible products

Two independent 258-file verified exports produced identical JARs with SHA-256 `b5213230dae9ec4c64ada3b2fe7c9643196fbb1001210519e3ed73f31ca634b0`. The 58,482-byte index SHA-256 is `555df5df5b019de9a3ccfdd2bcdc2cf075130d91a51a63e2b36616f5855802ea`. Each JAR contains 482 authenticated payloads, including 408 classfiles. The checked Summary record has 43 rows for selected owners and executable sites, signatures, overload and provider entries, and audited bytecode calls. Both exports match the original Iterable, Map, Array and native Array source pins.

The preceding mixed product gained eight classfiles and one binding record. Array, Iterable, Map and BaseMap carry the new slots. The seven other changed shared-source classfiles have identical fields, JVM descriptors and executable instructions by javap. The remaining 389 predecessor classfiles match byte-for-byte. Independent javac on the whole retained InternalMap file reproduced both of its released classfiles exactly.

Strict JAR and exact expanded-directory replays ran the ordinary app, the independently compiled Ceylon methods, and the Java observer. The same product replayed complete native Float and Integer and their legacy callers, registered Nothing/Entry/Tuple and InternalMap, real primitive wrappers, and prefix and follow behavior. The compiler refused missing and tampered Summary records. Historical selected and two-argument descriptor artifacts rebuilt byte-for-byte, and fresh compilation against prior Map and Entry archives used the Ceylon fixtures from each archive's approved revision. The replay harness initially paired the pre-Map archive with a later Map fixture. Repeating that probe with the matching fixture resolved the expected unsupported-type diagnostics without changing frozen inputs.

The source export, duplicate JARs, selected binding table, exact payload delta, disassembly and launch evidence are under `build/m236-9/repro/`. The command transcript is in `repro.log` and `repro-resume.log`.

## 2026-11-27 matched phase review

Three alternating M236.8 and M236.9 pairs rebuilt both exact registered outputs and the exact selected control. The sum of phase medians moved from 40.969118 to 41.697198 seconds (+0.728080). The separate Map caller with SummaryCalls added 0.128474 seconds, the typed observer javac added 0.125990, the ordinary typed compile added 0.078984, the registered source build added 0.079175 and the two strict observer launches added 0.032900. The selected source-build control moved +0.045698 seconds. The unchanged native String, boxed Float, JVM leaf linkage and contextual observer peers varied by at most 0.106 seconds in the clean run. The small new marginal cost comes from binding, compiling and exercising the additional checked bodies, callbacks and typed observer cases shared with the existing registration test.

The raw repeated timings and phase medians are under `build/m236-9/matched phases/comparisons.json`. The candidate is staged for independent review. The broader Set, keys and R4.2 work remains open.

## 2026-11-27 round 1 repair

Independent review exposed three genuine normal compiler failures. The separate compiler rejected a checked `Map<String,Character?>` result in its source signature and rejected `if (exists prior)` inside the checked accumulator before lowering. The ordinary compiler rejected a real `Array<Integer>` receiver at the registered carrier boundary. The repair supplies the actual Character JVM box for the nullable map element, validates positive checked presence bindings and routes them through the existing single-evaluation narrowing machinery, and admits the real registered Integer Array at its checked parameter and native named-constructor paths. Different Array profiles keep their existing rules. The existing private-stream refusal remains an executable control.

The shared checked allocator now claims the new Summary writer files, the selected slots on existing Iterable, Map and Array owners, the native Array marker, and the real javac-derived anonymous owners. It reuses the same slot-collision, writer, staged-owner and bytecode checks as the existing checked families. The compiler consumes the allocated chooser supplier and omitted-argument slots in the actual writer. The authenticated record retains checked signature roles and applied-reference types for the resolved calls. The shared audit checks Entry.key's actual invokevirtual, the chosen Iterable default and the chooser's two static invokes. It resolves checked Integer.remainder and verifies the native primitive provider and the actual LREM instruction used inline in Summary, alongside the existing equality, hash, magnitude and callback operations.

## 2026-11-27 round 2 verification

The registered Map and selected linkage CLI cases and the shared allocator collision case passed together. The final pinned registered Map case passed again and ran the maintained Ceylon and Java checks for optional Character, positive-exists and native Array transport. Its classfile checks include the original inline remainder and real Entry.key and default chooser dispatch.

The same frozen clean offline command ran all 694 prior test IDs in 612.8709766 seconds on Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1. CLI finished last. The counts were 99 CLI, 421 JVM and 174 typechecker, without failures, errors or skips. The 1,102 frozen working and staged paths match SHA-256 `47fb1c21c40dec179251c1322da6bdfe73c972a47b374f20a23b726062c431b6` at `84213f7b8d52fae4e3ead3ed11c91c109f621a48`.

The clean wrapper moved -3.1237737 seconds from M236.8 and +2.2902537 seconds from round 1. Registered Map took 67.378 seconds against 67.769 and 67.296, while selected linkage took 24.554 against 24.807 and 24.896. No marginal threshold fired. Against round 1 the CLI command class began 0.487 seconds earlier and spent 3.323 more summed seconds on its other cases. The closing tail shortened by 0.285 seconds. Against M229 the wrapper grew 43.6791947 seconds and the two previously expanded CLI cases account for 45.018 summed case seconds. The unchanged CLI, JVM and typechecker control sums moved -1.078, -7.932 and -0.388 seconds against that baseline.

Two independent 258-file exports reproduced JAR SHA-256 `315a0ae92c1a0924fb7e50d5d6f2ef14f701c78dd286455c2767c8e17c234126` with 482 authenticated payloads and 408 classfiles. Its 58,482-byte index SHA-256 is `38d074b339fc9e344b3696c63316fa16aee66777f8bc231e717f7733e1e342f1`. All round-one classfiles match. The two entry changes are the 138-row named summary binding record and the corresponding index. The exact Round 1 comparison, native and checked classfile evidence and the clean wrapper reports are retained under `build/m236-9/round-2/`.

Strict relocated JAR and expanded-directory replay passed with the repaired ordinary and separate Ceylon callers, the older numeric, wrapper, prefix, follow and registered map witnesses, and both old runtime forms. The source-compiled current artifact refused missing and altered checked records. The preceding Map, Entry and standalone historical products replay with their own archived fixtures and pins. The 138-row Summary record SHA-256 is `a39c6ec42884d9ec9db25493fdb6a22a2262eea23ed902d39b3b3935875e516a`. It contains 76 checked signature edges, 14 checked dispatch instructions, two derived invokes and 12 applied-reference rows.

Three alternating matched pairs against M236.8 rebuilt the same respective registered and selected products. The phase median sum changed from 41.237362 to 41.879276 seconds (+0.641914). The separate Ceylon Map consumer added 0.250841 seconds, the typed observer javac added 0.156850, and ordinary typed Ceylon added 0.132556. The two strict launch witnesses added 0.042654, the registered source build decreased 0.123359, and the selected source-build control moved +0.016513. The earlier round measured +0.728080 seconds on the same comparison. Runtime growth remains concentrated in the existing registered test's additional consumer compilation and execution. The matched phase data, exact run logs and staged verification are under `build/m236-9/round-2/`. The repaired candidate is ready for independent review.

## 2026-11-27 independent review round 2

**APPROVED.** Independent review verified all 1,102 frozen inputs, the identical 482-payload source builds, and all 408 unchanged runtime classfiles from round one. The reviewer confirmed the shared allocator consumes the checked declaration graph and verifies the actual remainder instruction, Entry.key invocation and chooser call sites. Independent probes ran named native Array construction and size behavior, nullable Character and positive-exists accumulator paths, omitted and explicit chooser calls, private stream rejection, and historical profile replay. The review accepted the 694-case clean result in 612.8709766 seconds and the matched phase increase of 0.641914 seconds against M236.8.

## 2026-11-27 closure

The working tree and Git index matched frozen manifest SHA-256 `47fb1c21c40dec179251c1322da6bdfe73c972a47b374f20a23b726062c431b6` at `84213f7b8d52fae4e3ead3ed11c91c109f621a48`. M236.9 closes the original checked eager Summary, two map factory arities and inherited Map.clone in the registered mixed runtime. M236.10 is next for live map keys and checked Set factories. The M236, M237 and M238 envelopes and full R4.2 remain open.
