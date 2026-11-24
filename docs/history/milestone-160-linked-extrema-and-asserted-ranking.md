# M160 linked extrema and asserted ranking

## 2026-11-24 investigation and implementation

[Spec 160](../../specs/160-linked-extrema-and-asserted-ranking.md)
binds the verified original smallest and largest declarations to the
ordering runtime for already admitted exact source self types. The
existing argument and checked-type logic proves eligibility. The
runtime call uses the verified erased Comparable signature. Its
result is recovered as the checked concrete reference. Closed
function values use the same binding through the existing callable
adapter. The lowerer retains an application body for any admitted
fallback use and omits it if no local call needs it.

The final asserted-ranking program uses a text presence test, a
checked Integer case, a positivity condition, original extrema,
catchless cleanup and an exact AssertionError handler. It reports
named winners and ties and makes invalid-input cutoff observable.
A nonreflexive rank skips comparison and a failing first argument
preserves its instance and skips the second argument.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.*Order*' --tests '*LanguageLibraryBuilderTest.*Ordering*' :cli:test --tests '*CompileCommandTest.linksCheckedComparable*' --tests '*CompileCommandTest.invokesOriginalExtremaWithSeparateJavaConsumer' --tests '*CompileCommandTest.linkedAssertedRanking*' --offline --no-build-cache --console=plain --max-workers=4
~~~

Seven JVM and three CLI cases passed. They cover actual source
overrides, a closed extrema function value, a homonymous source
function, linked case and interface ownership, and the 38-line
asserted-ranking oracle in the class directory, plain JAR and
manifest-linked JAR under `java.base`. The tests check source
locations and absence of shadow classes. A same-sized mutation
of largest_.class is rejected before publication.

The staged compiler ran the same 38-line oracle in embedded mode
and against each of the four runtime products. All exited 0 with
empty runtime stderr. Only ordering mode omitted the two original
extrema bodies from the application source map. Linked plain and
manifest-linked JAR runs also passed. Recursive jdeps with the
runtime on the classpath reported `java.base`.

A separate staged application verified that each linked extremum
called a throwing right-side override without calling its formal
compare or proceeding to the tail. The two entry points each exited
1 with the original OverflowException and exact injected message.
The first-argument failure identity check is part of the packaged
oracle. Primitive arguments to the generic extrema retained the
same located unsupported diagnostic with boxed Comparison and
boxed ordering.

The four staged builder products reproduce the complete
[M157 predecessor digests](milestone-157-standalone-comparable-runtime.md#2026-11-24-focused-validation)
and the finalized
[M158 ordering digest](milestone-158-standalone-ordering-extrema.md#2026-11-24-focused-validation).
The source, outputs and artifact probes are under `build/m160/`.

## 2026-11-24 completion validation

The fresh offline suite passed 643 tests in 554.0447512 seconds with
exit 0 and zero failures, errors or skips. The matching 617-input
manifests have SHA-256
`95a5f332cc23fd6e1c040ef5728c4cd3fd9c9dcf5d3c2706f1599df5cee858cf`.
All 642 M159 test identifiers remain. The CLI adds one packaged
asserted-ranking case.
[Command, environment and coverage](development-feedback.md#2026-11-24-m160-linked-extrema-and-asserted-ranking)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M160 against `30ebd54`. The
reviewer verified the 617 frozen inputs and reused the 643-test
completion result. The independent Ceylon probe used an aliased direct
smallest call and a closed largest function value, effectful let and
conditional arguments, a discarded result and a failure in the first
argument. The ordering and boxed Comparison applications each
printed the expected 19 lines under `java.base` with exit 0 and empty
stderr. Their source maps showed the expected runtime and application
owners.

The independent review also confirmed the four runtime JAR digests
and the 38-line manifest-linked capstone. The independent source
and outputs are in `build/m160/review-round-1/`. Closure matched the
staged inputs to the approved candidate.

## 2026-11-24 batch reassessment

M152–M160 closes the approved assertion, cleanup and ordering batch.
The asserted-ranking witness combines checked text and Integer
narrowing, original AssertionError handling, catchless cleanup and
the standalone Comparable and extrema bodies. The same 38-line
application result runs with each reviewed runtime and in embedded
mode. The linked directory, plain JAR and executable JAR share the
verified ordering product.

The standalone product executes the four original Comparable defaults
and the two complete original extrema units against the unchanged
Comparison owners. The compiler retained the original Ceylon source
bytes and the approved runtime products. The final full suite passed
within the development limit. Broader condition shapes, throwable
handling, resource statements and further complete library units
remain open beyond this batch.
