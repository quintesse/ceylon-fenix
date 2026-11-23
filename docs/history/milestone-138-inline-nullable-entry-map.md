# M138 inline callback for original nullable Entry map

## 2026-11-23 investigation and implementation

The [approved witness](../../specs/138-inline-nullable-entry-map.md) was
checked with the staged M137 compiler from commit
`42f30bfa049fdab9a8f992b0fc5d9a65a77d5f4e`.

~~~powershell
$probe = 'build/m138-140-investigation-42f30bf'
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java "$probe/project.ceylon"
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/project-out" "$probe/project.ceylon"
~~~

The checked application reached the JVM admission fence at `9:41`.
The old Entry path required a directly supplied original `.key` or `.item`
member reference. A disposable lowering overlay reused the Entry member
signature for the exact inline callback and reached the existing required
lambda body and capture lowering. The generated application in
`build/m138-140-investigation-42f30bf/overlay-project/` matched the eight-line
oracle and mapped the callback invocation to `Iterable.ceylon:409:37`.

The integrated implementation selects this signature only in the existing
direct Entry-map admission path, checks the lambda's inferred input and
result there, and supplies the Entry input to ordinary lambda lowering. The
same map adapter transports the callback into the pinned default body. The
source and oracle live with the shared stream fixtures. JVM cases exercise
the existing M120 boundary and reject wider inputs, narrowed or different
results, and named or saved callbacks. This increment executes a new
composition of an already executable pinned body with its original bytes.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*EntryStreamCompilerTest' :cli:test --tests '*CompileCommandTest.lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in 26.1005712 seconds. All 15 JVM Entry tests and the
one new packaged CLI test passed. The packaged witness compiled in embedded
and boxed-linked modes and matched the exact stdout, empty stderr and exit 0
in five runs under `--limit-modules java.base`. The runs used the embedded
class directory and executable JAR, the linked class directory and plain JAR
with the explicit boxed runtime, and a linked executable JAR with a manifest
runtime classpath. Both source maps included `Iterable.ceylon:409:37`.
The CLI tests staged the source launcher and its JARs in the per-test
temporary directory and used an isolated home and explicit local classpath.

The rejection batch required located unsupported diagnostics for each case
with no emission or publication. Focused timing, logs and XML are under
`build/m138/`. The pinned `Iterable.ceylon` resource matched SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.

## 2026-11-23 completion validation

The frozen candidate passed 600 fresh tests (64 CLI, 371 JVM, 165 checker)
in 423.6164251 seconds with exit 0 and zero failures, errors or skips. All
599 previous test identifiers remain. The new packaged test exercises
delayed Entry pulling, nullable result transport and the callback's shared
count through the existing original map body. Five cases were added to the
existing JVM rejection test.

Both 609-input manifests match SHA-256
`d0e1d5a43b416593da9555f3ac223a20f422effb8458785ec88dc8aab1fa50f6`.
The wrapper timing, reports, manifests and test deltas are in `build/m138/`.
[Completion command and environment](development-feedback.md#2026-11-23-m138-inline-callback-for-original-nullable-entry-map)

The candidate is ready for independent review.

## 2026-11-23 independent review and closure

Independent review round 1 **approved** M138 against `42f30bf`. The reviewer
matched all 609 reviewed inputs and reused the frozen run of 600 fresh tests
in 423.6164251 seconds.

Using a relocated compiler and a boxed-linked executable JAR under
`--limit-modules java.base`, the reviewer exercised two independent cursors
whose callbacks shared the same count and saw an outer reassignment before
the first pull. The probe covered an explicitly typed, parenthesized
expression callback and the original map source location. An untyped lambda
parameter received a located unsupported diagnostic at `3:48`, with the
output absent. Review sources and products are in `build/m138-review-round1/`.

Closure matched the working and staged compiler, build, test and fixture
inputs against the approved manifest. M138 closes within the approved inline
nullable Entry map scope. The batch proceeds to M139.
