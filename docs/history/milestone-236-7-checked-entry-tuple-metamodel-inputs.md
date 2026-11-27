# M236.7 checked Entry, Tuple and metamodel inputs

## 2026-11-27 implementation

M236.7 builds on reviewed M237.8 at `46f778672dc3bbed23aad2be78ee5faf75274590`. The source-backed registered descriptor product uses the complete checked Entry and Applicable declarations, checked Variance and its three cases, and the exact expanded TypeArgument. The selected mixed and descriptor-only products retain their separate bindings. [Specification](../../specs/r4-checked-entry-tuple-metamodel-inputs.md)

The native Tuple selection extends the existing compiled owner from the pinned raw Java source. It uses the original array ownership and empty check, initializer, flattening factories and suffix extraction. The original right-to-left descriptor fold uses the registered descriptor positions and the actual reified value at each position. Empty contributes bottom to the element union. A stored null contributes Null, while the registered Nothing object and Variance cases contribute their own class descriptors. The selected declarations and native signatures preserve the difference between static bounds and actual ordered runtime values.

The original Metamodel methods resolve declared and overridden variance from the checked installed Singleton declaration and collect boxed String keys and original items into a JDK HashMap. The collector remains private. The JVM Applicable interface retains the checked two logical Callable arguments and uses the published single-parameter Java Callable. Its derived zero-argument entry calls the existing canonical empty singleton and the sequenced method. The isolated javac probe required the already-catalogued Sequenced and Annotation/Annotations/NamedArgument inputs and a projected Sequential wildcard in the Tuple constructors. It compiled all native methods together after those fixes without an additional prerequisite.

The checked source library calls the public runtime Entry constructor for both the constructor and arrow, uses the ordered Tuple factory path for TypeArgument, and reads the actual Entry properties. Source attribution records link the class and formal rows, existing Variance projection, expanded alias, package-local stringify, native span and real bytecode edges. The defining-loader-bound runtime keeps the existing semantic Nothing and nominal owners and rejects altered payloads.

Full reflective named application, the 19-interface group, general Tuple and collection behavior and wider model integration remain open.

## 2026-11-27 validation and reproducibility

The existing focused combined registration case passed with the independently compiled Ceylon producer and Java witness in the authenticated JAR and expanded-directory loaders. The new Ceylon caller emits the real public Entry constructor for both source forms, reads pair, string and hash, and executes equality and coalescing. The typed observer compares the original native Tuple initializer and factory with the checked TypeArgument output. It checks the exact ordered reified positions, nullable rest, canonical end, copied versus shared arrays and precise Nothing and Variance value descriptors. The original native variance methods use the installed Singleton.Element; the named collector returns a JDK HashMap, preserves item identity and a present null, and takes the last value for a distinct equal boxed key. The derived Applicable.apply() and the explicit empty argument both send the same canonical Empty to the independently supplied implementation.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first frozen check passed in 602.967079 seconds. The subsequent native source audit found that the declared closed Type helper used the Java Object class. Upstream Metamodel derives the static descriptor using the Ceylon Anything owner. The helper now uses that owner. The regression checks both the helper and the exact descriptor passed by the separately compiled TypeArgument caller. It fails against the first candidate with `declared closed Type uses Ceylon Anything`. The earlier validation and reproduction files remain in `build/m236-7/before static descriptor correction/`.

The corrected clean command exited 0 in 595.4764876 seconds on Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1. All 694 predecessor IDs passed, with 99 CLI, 421 JVM and 174 typechecker cases and zero failures, errors or skips. The CLI finished last. All 1,087 build and test inputs matched SHA-256 `b9608a33f3ee1ea328a1f9e9484c4c5011689aacd73b21330604530ff0d3fd04` before and after the run. The three changed inputs from the first candidate are the Tuple projection, its runtime index pin and its observer. See `build/m236-7/completion/` for the exact wrapper log, timeline, XML, test IDs and manifests.

Two independent 257-input verified source exports produced JAR SHA-256 `32f291d622ef9cc43793b6761947f80db98ea7dfec2e72f62c92ec7971584624`. Both have 263 indexed payloads and 225 classes. Their 32,192-byte index hashes to `b935c591a1e33f26676677100982c12ff9947fc04f613a1a7647460c40a5b50f`. The four new records account for 22 declaration rows, three exact Metamodel spans, the checked stringify site, native Tuple spans, source and class hashes and emitted call edges. The earlier checked type protocol record remains byte-identical. The producer emits Java Tuple and records the ordered Type and Variance inputs and the TypeArgument alias in its declaration metadata.

The separate Ceylon application, Ceylon library and Java actual passed under strict verification from relocated JAR and exact expanded images with an empty home. The archived Type witnesses replayed against their own authenticated predecessor. That launcher refused the new runtime fingerprint as expected. The earlier runtime refused the new producer, and an altered binding record failed before caller publication. The fresh earlier binary descriptor artifact and mixed JAR and report were byte-identical to their reviewed products. Their plain and registered or strict relocated controls passed. See `build/m236-7/repro.log` and `prior-replay.log`.

## 2026-11-27 runtime growth review

The corrected wrapper moved from 595.4576733 to 595.4764876 seconds against M237.8. The combined registration case grew from 51.454 to 52.804 seconds. The selected linkage control moved from 23.603 to 23.687 seconds with the same artifact bytes and coverage. The remaining 72 command cases decreased from 471.316 to 469.528 seconds. No marginal growth screen fired.

Against the M229 wrapper at 569.1917819 seconds, the cumulative increase is 26.2847057 seconds or 4.618%. Selected linkage and registration account for 29.577 seconds, including 9.866 and 19.711 seconds respectively. The remaining 72 command cases decreased from 473.164 to 469.528. The CLI remained on the critical path. Earlier attributed linkage and registration expansions carry forward. The required separate producer and typed observer account for the M236.7 registration expansion.

Three alternating matched pairs rebuilt the exact predecessor and candidate artifacts and executed the phases of combined registration. The sum of phase medians moved from 16.781073 to 20.536163 seconds, adding 3.755089. Compiling the independent Ceylon producer took 2.819803 seconds. Staging its package into the application archive took 0.326488. The shared builder, compiler, Java and launch phases moved by +0.608799 seconds in sum. All earlier coverage ran. See `build/m236-7/completion/timing.json`, `critical-path.log` and `matched phases/comparisons.json`.

The corrected staged candidate is ready for independent review. Broader registered runtime linkage and full-target integration remain open.

## 2026-11-27 independent review round 1 and repair

**CHANGES REQUIRED.** The reviewer showed that an ordinary registered Ceylon read of `Entry<String,Integer?>` rendered its Integer item as a Java object identity string. Reading the same item as an optional value then threw because the application cast the runtime Integer to its private Integer box. The round 1 artifacts and validation are archived in `build/m236-7/review-round-1-candidate/`.

Registered Entry now routes both string interpolation positions through the checked stringify projection. The selected boxed Integer delegates through the existing pinned `Integer.toString(long)` slot. A nullable Integer getter first casts to the actual registered box and uses the compiler's existing nullable numeric boundary, including the ordinary application's expected carrier. The existing source-library boundary keeps its runtime linked box. The registered component selector also recognizes the checked singleton null type used by arrow expressions.

The new checks cover ordinary exact value 17, defaulting, exists narrowing, the separate nullable local, integer key and item rendering, a null item and the fallback. The Ceylon checker rejects a nullable key against Entry's Object bound. The separate checked source library exercises the same present and absent box through exists and string conversion.

## 2026-11-27 round 2 verification

The focused combined registration case passed. A separately compiled ordinary Ceylon caller stored present and absent values in nullable locals and printed 17 and -1. The nullable-key negative compiler probe failed at the checked Object bound. The normal application and independent source-library regressions ran against the real Integer, Entry and native text slots. Classfile inspection shows the public Entry getter, the native Integer unboxing call and the pinned static Integer rendering call.

The frozen offline clean command exited 0 in 596.1313244 seconds. All 694 predecessor test IDs passed with 99 CLI, 421 JVM and 174 typechecker cases and zero failures, errors or skips. The CLI finished last. The 1,087 production, build and fixture inputs match SHA-256 `fd441f849114bf5623f995f5f511bc1f0e850113b25361602ccba4a60d9e6836` before and after the run and in the index.

Two verified 257-input exports produced JAR SHA-256 `d29b47c4076f935b9826d42de1b0b1ace44dbebb86672df3d3c2294d77a7ace7`, with 263 indexed payloads and 225 classes. The 32,192-byte index hashes to `053c6173197fb38e82395e0ef0891f88414838747f000c57609f56e2fc5e0450`. Round 1 and round 2 keep the same entry names. Only Entry, stringify and three authenticated records change bytes. Strict source-backed JAR and directory application and library runs and prior profile replays passed. They preserve the exact original named-argument and variance methods, the declared Ceylon Anything descriptor and the reified pair.

The wrapper moved +0.6736511 seconds against M237.8. Combined registration measured 52.931 versus 51.454 seconds, and the selected linkage control measured 24.022 versus 23.603. No marginal screen fired. Against M229 the wrapper moved +26.9395425 seconds. The two cases that already exceeded the cumulative screen account for 30.039 seconds (+19.838 combined registration and +10.201 selected linkage). The other command-case work moved -4.922 seconds and the unchanged global controls retained millisecond-scale median changes. The CLI remained on the critical path. Earlier milestone records attribute the inherited cost to verified producer/runtime and relocated execution phases, which this milestone retains.

Three alternating matched predecessor and repaired candidate builds and executions increased the sum of phase medians by 3.726525 seconds. The independent producer compilation accounts for 2.817801 seconds and its package staging for 0.311841. Shared builder, Ceylon, Java and launch phases moved by +0.596883 seconds. The predecessor, round 1 and round 2 artifacts ran through the corresponding authorized profiles. See `build/m236-7/completion/`, `matched phases/comparisons.json`, `repro.log` and `prior-replay.log`.

## 2026-11-27 independent review round 2

**APPROVED.** The reviewer verified all 1,087 frozen inputs, the 694 passing predecessor test identities and both identical 263-payload source builds. The repaired ordinary Ceylon caller reads the real Integer through Entry.getItem and Entry.getKey, executes Integer.longValue and renders through the original Integer text slot. The typed Java observer and separate Ceylon producer verified the present and absent Integer branches in the registered JAR and directory. Independent probes covered exact text, defaulting and narrowing. The previous strict profile replays passed. The reviewer accepted the 596.1313244-second clean run and the 3.726525-second increase in matched phase medians, concentrated in the separate producer and packaging.

## 2026-11-27 closure

The working files and index match the approved manifest SHA-256 `fd441f849114bf5623f995f5f511bc1f0e850113b25361602ccba4a60d9e6836` on `46f778672dc3bbed23aad2be78ee5faf75274590`. M236.7 closes checked Entry, Applicable, Variance and TypeArgument, the native reified two-element Tuple path and the selected registered metamodel input methods. M238.5 is next for the joint source build of the selected mixed numeric and collection runtime and the registered runtime. The M236, M237 and M238 envelopes and full-target R4.2 integration remain open.
