# M224 selected JVM Contextual and resource protocols

Implemented 2026-11-26 from closed M223 at
`42726484bce1390bf5cb32e17daf758a39b961f5`.
[Approved batch](../../PLAN.md#approved-r42-batch--m223m225) ·
[Contract](../../specs/r4-selected-contextual.md) ·
[Usage](../usage/jvm-language-library.md#build-the-jvm-contextual-runtime-from-a-pinned-source-export)

## Checked selection and mixed emission

The explicit-export builder verifies 257 pinned streams and checks all
223 declaration units. It retains the actual selected Contextual and
resource protocol declaration nodes and the resolved ThreadLocal
expression nodes. The resource verifier uses the same model to check
Usable's two cases, the Obtainable and Destroyable relationships, and
the Throwable contract. The Java projection follows Contextual's checked
fields, nested owner, functions, statement order and refinement models.
It preserves the enclosing Element type in the ThreadLocal application
and binds the two narrowed `newValue` references separately.

| Selected body | Source line | Header line |
| --- | --- | --- |
| `Contextual` | 69 | 54 |
| `get` | 77 | 58 |
| `Using` | 88 | 61 |
| `obtain` | 92 | 63 |
| `release` | 101 | 64 |

The published report marks 15 contributions. They include the nine
Contextual declarations, Usable and the three Obtainable declarations,
and the original leaves. It reports the seven ThreadLocal uses at
75, 78, 93, 95, 97, 103 and 105. The source map includes their lines in
generated Java. Destroyable remains a verified source dependency.
The four original source hashes match the export bytes. The
Contextual digest is
`a1c2527e4a0e2e4ce78a5312844b9b1fd5e9f17a1debca1cc7a8712e02217040`.

The existing fixed-unary callable slice supplies the native call
interface, native AbstractCallable projection and closed descriptor
support. The generated JVM boundary admits Integer, Integer|Null and
the nullary Integer callable. A nullary factory invokes the real
Callable method once. Descriptor checks precede installation and
distinguish an Integer callable value from a factory that returns it.
Usable is projected as the parent interface of Obtainable. The
Obtainable release slot uses `java.lang.Throwable` for the optional
Ceylon argument. The ordinary Ceylon application compiler's Contextual
lowering remains open.

## 2026-11-26 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingCallableSourceAndChangedCallableDescriptorBeforePublication' :cli:test --tests '*CompileCommandTest.linksSelectedContextualAndRunsRelocatedJavaObserver' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --tests '*CompileCommandTest.selectedJvmLeavesRejectInvalidPinsBeforePublication' --offline --no-build-cache --console=plain --max-workers=4
~~~

All seven cases passed. The new case compiled the observer with the
produced runtime as its sole classpath dependency. It relocated the JAR
and observer outside the build tree and ran with `-Xverify:all`,
`--limit-modules java.base` and an explicit two-entry classpath. It
checked eight defining origins and printed `contextual`. The observer
verified nested and reusable scopes, isolated enclosing instances,
factory invocation counts, nullable direct and factory values, erased
callable value identity, sentinel propagation, and live cross-thread
isolation. It rejected an unsupported element descriptor, an erased
Java callable without supported reification and an incompatible arity.
The test checked the restore and remove calls in release bytecode,
matched branch ABI and ThreadLocal mappings to the published artifact,
and refused a changed Contextual pin while preserving an existing
publication. The focused observer case took 6.681 seconds. Logs and XML
are under `build/m224/focused.log` and `build/m224/focused/`.

~~~powershell
python build/m224/repro.py
~~~

Two differently named source exports and output directories produced
byte-identical `contextual.jar` and `selection.tsv`. The JAR has 78
classes and 20 resources, SHA-256
`9aa3cd26e052eb7366985d61960d781b1d5e6388dc2f891302023b8aada58e84`.
The report has SHA-256
`2593bfc1dc753cbef3299f8d18d63f552845e45d419b5ad7118e4570b6151bb0`.
The probe matched every indexed payload, all shared fixed-unary
payloads outside the regenerated source, omission and entry records,
the historical fixed-unary artifact fingerprint, and both M223
output fingerprints. It used the staged compiler and explicitly
supplied export paths. Logs and artifacts are under
`build/m224/repro.log` and `build/m224/repro/`.

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **560.9331601 seconds** on Windows 11 Pro 26200
with a Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks
executed freshly. All 693 tests passed, with 98 CLI, 421 JVM and 174
checker cases and zero failures, errors or skips. The CLI suite finished
last, followed by CLI checks and compiler staging. The new Contextual
case is the only change to the M223 test identities.

Before and after manifests match for all 939 frozen code, build and
fixture inputs, SHA-256
`12f25a8a534277d0ecde1686d968fa477f6cee619233accfc86fcf8ac6e13fe0`.
The wrapper log, timeline, manifests, input and test deltas, documentation
hashes, XML and timing comparison are under `build/m224/completion/`.

## 2026-11-26 runtime growth review

The clean wrapper was 7.464 seconds (1.31%) faster than M223's
568.3972248-second clean run. The CLI suite began at +16.115 seconds,
1.162 seconds earlier than M223. The new Contextual case took 6.522
seconds. Comparable independent runtime build and linkage cases
measured 9.019 for boxed Float, 9.672 for JVM leaves, 10.705 for Iterator
and 13.378 for Tuple, with a 10.189-second median. The leaves case took
9.857 seconds at M223. The full-source checker case took 3.753 seconds,
versus 4.342 at M223. The unchanged CLI, JVM and checker control groups
had median changes of −0.053, −0.043 and −0.003 seconds respectively.
Neither the wrapper nor individual cases crossed the thresholds.
[M223 clean baseline](milestone-223-selected-jvm-leaves.md#2026-11-26-fresh-clean-validation)

M222's batch-start command was incremental. Its comparable case
times are 7.052 seconds for the historical leaves witness and 3.862
seconds for the full-source checker. The leaves increase is within
the previously reviewed M223 expansion. The 95 unchanged CLI cases
shared with M222 have a +0.007-second median change. No individual
comparison crossed the thresholds. [M222 incremental baseline](milestone-222-complete-jvm-library-frontend.md#2026-11-26-fresh-incremental-validation)

## 2026-11-26 independent review round 1

**APPROVED.** The independent reviewer matched all 939 frozen inputs and
reused the fresh clean run. Review verified the selected tree-to-emitter
link, matching JAR and report bytes, and indexed payload reconciliation.
Bytecode inspection confirmed one native nullary callable invocation
and separate restore and remove branches. A separate compiled Java
probe rejected variadic, unreified and wrong-result factories while
preserving the active binding. The matched runtime comparison had no
growth triggers. Review artifacts are under
`build/m224/review-round1-z75wcbm2/`.

## 2026-11-26 closure

The working and staged code, build and fixture inputs matched all 939
paths in the independently approved manifest
`12f25a8a534277d0ecde1686d968fa477f6cee619233accfc86fcf8ac6e13fe0`.
All 693 clean offline tests passed in 560.9331601 seconds with zero
failures, errors or skips. The selected JVM Contextual class and its
resource protocols are closed within the Java linkage scope of M224.
M225 advances native-to-generated Ceylon linkage. Whole-library R4.2,
R4.3 and R4.4 remain open. [Independent review](#2026-11-26-independent-review-round-1) ·
[Completion evidence](development-feedback.md#2026-11-26-m224-fresh-clean-validation)
