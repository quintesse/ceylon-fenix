# M45 — source nonempty producers and original first

## 2026-11-19 implementation

M45 starts from closed M44 at `fa7d40005fa1424f2eec2c0f96ac113b069dbef6`
under the [approved batch](../../specs/jvm-nonempty-streams-next-batch.md#m45--source-producers-and-original-first-on-nonempty-receivers).

The private generated Iterable interface has a receiver operation for
whether exhaustion is permitted. Listed producers and source classes
whose checked Iterable supertype fixes Absent to Nothing return false.
The original map comprehension forwards the operation to its captured
receiver. Its existing virtual iterator path and its lazy callback stay
in the unchanged source body. The original `defaultNullElements` keeps
its virtual call to `map`, including an exact source override. Filter
and coalesced retain the possibly-empty default.

The lowering for both verified `is Absent null` assertions tests the
receiver operation before binding null. On failure it constructs the
existing Ceylon `AssertionError` using the checked assertion's original
documentation literal as the exception message. The literal preserves
the source line break in the first assertion. First still tests Finished
before this branch and adapts the erased getter result using the checked
member type. All library `.ceylon` sources and their pins are unchanged.

The backend selects original `size` and `count` by demand. Size selects
count transitively, since its source calls count virtually. Existing
source refinements and direct reads keep the same slots. This makes a
text-only first program free of incidental numeric references, so the
test exercises assertion-owner staging through the emitted reference
to `ceylon.language.AssertionError`. The boxed linked slice supplies that
owner directly. The assertions share one lowering in the candidate.

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' :typechecker:test --tests '*StreamProtocolTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The focused wrapper completed successfully. The JVM fixture exercises
listed and source first, an exact interface chain, virtual first and map,
one iterator acquisition and pull, nullable and null-only payloads, and
empty results from filter and coalesced. The failure fixture covers
direct and widened first, widened reduction, retained and chained map,
and the derived stream returned by defaultNullElements. The outputs
verify acquisition and pull order and the Ceylon assertion owner and
source messages. The checker examines first's substituted result in
exact and possibly-empty receiver views.

The CLI success fixture ran from a class directory and a JAR.
A text-only malformed producer raised the first assertion after
defaultNullElements in both embedded and boxed linked applications.
The embedded application references the assertion owner without numeric
helpers in its generated Java. The boxed linked application staged no
native origins and copied no Ceylon classes. A split-loader invocation
verified that the thrown class is the runtime JAR's AssertionError.
Focused output is under `build/m45/focused.log`.

## 2026-11-19 first frozen candidate

The original linked-slice fixture checked for the numeric helper from
the previously unconditional count body. The wrapper was stopped after
148.1734505 seconds when this assumption failed. The log and manifest
are under `build/m45/first-candidate/`.

The fixture now calls the unchanged `size` body and expects the two
elements counted by its virtual call to `count`. The test still
verifies mixed-runtime staging and the same linked Finished identity.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders' --offline --console=plain
~~~

The focused recheck passed. Its output is in
`build/m45/focused-original-linkage.log`.

## 2026-11-19 frozen candidate and completion

The corrected candidate passed **395 fresh tests in 508.2673104 seconds**.
All 498 build, code and fixture inputs matched before and after. Manifest
SHA-256 `4f04a7b21077988f819777a31efec531129d9ecab65e0a088312087ee52a5936`.
The candidate awaits independent review.
[Command, environment and XML counts](development-feedback.md#2026-11-19-m45-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 498 frozen inputs and the
395-test completion run. Independent CLI probes verified virtual first
through inherited, exact and widened views, and virtual direct and
retained null replacement. Size and retained count dispatched to the
source interface's count refinement. With the original linked slice,
widened map, retained null replacement and widened retained reduce
reached the appropriate Ceylon assertion after one iterator acquisition
and pull. Exact direct and retained reduce produced located diagnostics
and published no output. Evidence is under
`build/m45/independent-review/`.

## 2026-11-19 milestone closure

M45 is closed under the user's batch authorization. Closure matched all
498 working-tree inputs and staged blobs against the approved SHA-256
manifest. The verification record is
`build/m45/closure/verification.json`.
[M46 scope](../../specs/jvm-nonempty-streams-next-batch.md#m46--original-reduce-on-nonempty-receivers)
