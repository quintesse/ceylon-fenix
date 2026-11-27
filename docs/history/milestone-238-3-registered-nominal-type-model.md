# M238.3 registered Character and Singleton nominal types

## 2026-11-27 implementation

The exact model-bearing descriptor product authenticates two new
bindings. The selected Character and Singleton model objects supply
the declaration kind, original unit and modifier and parameter facts.
The JDK classfile reader independently checks public final owners,
the reified method, formal parameters and the Singleton reified
constructor. Character is attributed to its verified native input.
Singleton is attributed to its Ceylon source and checked initializer.
The Java Object bound is checked as a JVM shape. The source model
supplies Element covariance and reports no explicit constraint or
default for these applications.

The existing private bootstrap uses the authenticated nominal record
to select the new handoff. It registers both concrete class keys and
constructs the two corresponding class declarations and units. The
original descriptor units remain in their package. The actual
TypeParameter has the same source unit, declaring class, scope and
container. The graph uses real package member lookup with an identity
check on the current module and bound declaration. String retains
its package lookup. The exact earlier M238.2 index selects the earlier
bootstrap and the M190 profile still follows its own launcher path.

A full byte-pinned upstream TypeDescriptor is staged as a selection
input. Javac checks the owner, Java parameter types and exact source
location of each selected method. The output's nominal Class subclass
uses the original delegation, type argument loop, type application
and use-site variance logic. The substitutes for global discovery and
metamodel recursion are the installed graph's own lookups and resolver.
The original static qualifier branch is retained in bytecode. Both
witnesses are top level and take the null qualifier and empty use-site
variance paths. Their source-declared variance is carried by the actual
Element model parameter. The generated JVM enum switch helper belongs
to the selected variance body.

The graph admits just its own Character and Singleton<Character>
applications. It checks the original class identities, arity and
argument shape before completing and caching a conversion under the
same graph monitor. Ordinary descriptor factory calls, accessors,
nominal equality and the existing union projection remain in the
same TypeDescriptor owner.
[Contract](../../specs/r4-registered-nominal-type-model.md) ·
[Provenance](../../IMPORTS.md#m2383-registered-nominal-type-conversion) ·
[Inventory](r4-inventory.md#2026-11-27-m2383-registered-nominal-type-applications)

## 2026-11-27 focused validation

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingModifiedAndMisplacedLanguageDescriptorsBeforeStaging' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The combined registration, complete Float, selected linkage and
descriptor JVM cases passed in 36.322, 23.545, 17.035 and 0.169
JUnit seconds. The typed observer exercises actual descriptor results,
both registered forms, argument identity, exact declaration membership
and cache reuse. It refuses unsupported nested applications, unions
and foreign or unbound owners and runs after a failed recheck.
The earlier template source-attribution check was adjusted to use the
existing Singleton ledger's owner column during development.
See `build/m238-3/focused.log` and focused XML.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0 in
**582.6350914 seconds**. The 99 CLI, 421 JVM and 174 checker cases
match M238.2. All 694 passed with no failures, errors or skips.
CLI finished last.

The 1,046 inputs have matching before and after manifests at SHA-256
`6bb486d288dede4c656a276c266ab7a1d8dd6d0fe13b12683ede340efd9f86e9`
on `71c3fe79e61d0ae195a8ef449386b6927c621fb6`. The wrapper,
full XML, timeline and comparisons are in `build/m238-3/completion/`.

## 2026-11-27 runtime growth review

| Measure | M238.3 | M238.2 round 2 | M237.3 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 582.635 | 579.976 | 578.037 | 569.192 |
| Combined registration, JUnit seconds | 42.170 | 41.606 | 37.191 | 33.093 |
| Selected linkage, JUnit seconds | 19.845 | 19.632 | 19.889 | 13.821 |

The wrapper increased 2.659 seconds (+0.46%) from M238.2 and
13.443 seconds (+2.36%) from M229. Both measurements are below
the wrapper growth screen. The 630-second batch reference was met.
The combined registration case moved by +0.564 seconds (+1.36%)
from M238.2. Its earlier cumulative signal against M229 is
+9.077 seconds (+27.43%). The selected linkage case moved by
+0.213 seconds against M238.2 and retains its earlier cumulative
signal at +6.024 seconds (+43.59%). The four unchanged CLI linkage
peers moved between −0.099 and +0.020 seconds from M238.2.
The remaining CLI, JVM and checker median case deltas were
+0.001, −0.0105 and 0.000 seconds. The round 2 M238.2 decision
accounts for the retained builder, packaged model and exact
registration coverage. This stage uses the same test processes and
adds the nominal source selection and the two typed conversions.
[M238.2 growth review](milestone-238-2-explicit-runtime-model-graph.md#2026-11-27-round-2-clean-validation-and-growth)

Five alternating phase runs reproduced the exact before and after
products. The baseline builder restored the three changed compiler
sources and the earlier registered adapter resource. Each phase used
the same 46-line application, explicit artifact forms and strict
launch flags.

| Phase | M238.2 median, seconds | M238.3 median, seconds | Delta |
| --- | ---: | ---: | ---: |
| Build the exact descriptor runtime | 5.248 | 5.341 | +0.093 |
| Strict registered JAR launch | 0.256 | 0.262 | +0.005 |
| Strict registered directory launch | 0.487 | 0.485 | −0.002 |
| Compile the observer group | 0.825 | 0.832 | +0.007 |
| Copy the typed test application | 0.162 | 0.169 | +0.007 |
| Run the full shared observer | 3.545 | 3.687 | +0.142 |

The measured phase deltas total about 0.252 seconds. Most of the
cost is pinned method selection during the build and the repeated
typed graph, loader and cache checks within the existing observer.
The remaining clean-case difference is small against the cumulative
signal and the prior clean and focused spread. The selected profile
still reproduces its prior bytes and all prior scenarios run.
See `build/m238-3/phase-timing/comparisons.json` and
`observer-timing/comparisons.json`.

## 2026-11-27 reproducible product and strict relocation

Two independently staged builds used the 64 verified model source
inputs and the full pinned nominal descriptor input. Both packaged
184 classes and 31 resources with identical bytes. All 214 indexed
payloads verified. An independent empty-path JDK compile produced
all 95 imported model classfiles byte-for-byte. Compared with
M238.2, the three changed prior classes are TypeDescriptor, the
Fenix graph adapter and its Graph. Character, Singleton and their
reified calls keep their prior classfiles. The four new nested
descriptor owners are Class, Generic, Resolver and the JDK enum
switch helper. The String binding and descriptor properties also
match the prior artifact.

| Artifact or record | SHA-256 |
| --- | --- |
| Descriptor runtime JAR | `f39f7651d223adf7b944d855fd57e9aafe4fbb7819db856b3b0122f343f3f747` |
| Entry index, 26,190 bytes | `3ada8682a9ecbf913246e344f75b2bb243c240a2165e21d553287dee384bebd9` |
| Nominal bindings | `7a046818d8c7af65b812ad6c283198be05a105bf8c22adb8814fb6a7e13ca11d` |
| Nominal method selection | `b55b861ca58bc8db89d9593c8e5c5843342aec6a06e05abab4093ceda553467c` |

The current application replayed the 46-line oracle from a
relocated registered JAR, exact expanded directory and plain
classpath launch. The two older descriptor products also replayed
with their archived and freshly generated launchers. The same typed
observer ran against the M238.2 model-only graph in both forms.
The independent current observer compiled against the verified
runtime alone. The standalone harness compiled against the
application and ran under `-Xverify:all --limit-modules java.base`
with the harness and application on the process classpath. It
confirmed separate produced type and declaration identities and
preserved canonical types after a failed recheck.

The compiler and launcher refused missing, substituted and
independently reindexed nominal binding bytes. The source builder
refused missing and altered raw model sources and upstream
TypeDescriptor. The bytecode verifier refused real owner/header
mismatches for the binary name, formal name and arity. The
descriptor-free selected product reproduced the previous JAR and
report and emitted no registration launcher. Focused and fresh
suite evidence covers the previous Float profiles.

The staged raw upstream Java file retains its upstream whitespace and header.

Artifacts and transcripts are under `build/m238-3/repro/`.
See `repro.py`, `repro.log`, `header-probe.log` and
`nominal-abi.txt` for the reproducible checks.

## 2026-11-27 independent review handoff

Review the staged candidate against
`71c3fe79e61d0ae195a8ef449386b6927c621fb6`. The working and staged
records under `build/m238-3/completion/` cover all 1,046 build and
fixture inputs. The main risks are checked source-to-binary
attribution, preservation of the upstream algorithm around its
resolver substitutions, nominal graph identity across loaders and
rechecks, and selection of the three distinct descriptor profiles.

Broader declaration loading, qualifier and member conversion,
non-nominal descriptor conversion, the metamodel and serialization
cycles remain open.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 1,046 frozen inputs and the
694 passing cases from the 582.6350914-second clean run. Both
source-built archives reconciled all 214 indexed payloads. The review
checked the 58,286 unchanged upstream bytes, all three method
selections and the corresponding JVM calls. Independent strict
replay exercised canonical graph cache reuse, foreign-owner and
arity refusal, separate registration identities and both earlier
descriptor profiles. The earlier accumulated timing findings and
the measured 0.252-second marginal phase increase were accepted.

## 2026-11-27 closure

The working tree and staged index match the 1,046 reviewed build
and fixture inputs at SHA-256
`6bb486d288dede4c656a276c266ab7a1d8dd6d0fe13b12683ede340efd9f86e9`
on `71c3fe79e61d0ae195a8ef449386b6927c621fb6`. M238.3 closes the
two registered nominal applications. The broader M237 and M238 work
remains open. M237.4 is next and M238.4 remains pending.
