# M71 original Sequence.collect on views

M71 starts at closed M70 `2680042681a914cfd5d3f5299257993060bd7db3`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review).

Subsequence and Reverse inherit the original Sequence.collect body. The
checked local List initializes its size from the physical receiver and
delegates lastIndex lazily. Its indexed getter reads the input through
Sequence.getElement and invokes the projection. The original List iterator
reads the projected values through List.getElement. The existing Array
constructor consumes that iterator and supplies the resulting Array to
ArraySequence. Element nullability comes from the physical sequence
owner. Result nullability comes from the applied callback result type.

The view-use proof follows the arguments into direct typed Iterable helpers.
Collect and its retained member reference consume a view safely. The proof
continues following the physical view through sequence(), so sending that
result to the materialized sort slot still yields a located diagnostic.
ArraySequence, Empty and native Array retain the existing collect path for
each owner. The ordinary Iterable default still executes for stream producers.

The provenance comparison checked twelve byte-identical original Ceylon
files against the pinned upstream Git blobs, bootstrap resources and staged
typechecker JAR. No upstream Ceylon or native implementation files changed.
The build and executable probes used the bundled resources. The comparison
is under `build/m71/upstream-provenance.tsv`.
[Source provenance](../../IMPORTS.md#m71-original-sequence-projection-on-views)

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :typechecker:test --rerun --tests '*StreamProtocolTest' :jvm:test --rerun --tests '*StreamCompilerTest' :cli:test --rerun --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in 95.3870856 seconds. All 29 checker, 29 JVM and
one CLI tests passed. The first focused invocation exposed a checker test
that still used the old contract-only descriptor. The test now checks
the contract model, the original indexed target and the lazy getter.

The witness captures the reverse of the middle of
`{9,0,4,null,7,0,8}`. Direct collect through `{Integer?*}` and a retained
call through `{Integer?+}` each visit `0,7,null,4,0` once and before
returning. The retained call captures the receiver before the callback
factory runs. Each replay of the saved result produces `null,7,null,4,null`
with no callback effects. In the throwing case, the projection visits
`0,7,null,4` and throws at `4` while collect constructs the result.
A separate tail-only program demands Sequence.getElement with no
Reverse owner emitted. The JVM checks the Sequence owner and adapter
source locations, the distinct List.getElement and cursor locations,
and the native Array constructor.

The rejection batch verifies a located diagnostic and no application
publication for raw view escapes and for `sequence().sort` reached
through a widened helper. Existing sort on a materialized sequence
executes alongside the view collect. Existing checked cases exercise
Array, ArraySequence, Empty and ordinary Iterable collect.

The staged compiler and all its dependency JARs were copied to
`build/m71/isolated`. The isolated class launch and executable JAR launch
both matched the 32-line witness and produced empty stderr. The generated
Java shows both views inheriting the Sequence collect default and shows
that the adapter's input read and the cursor's projected-result read
call different methods.

~~~powershell
Push-Location build/m71/isolated
java --class-path 'lib/*' compile.java --out application --entry run witness.ceylon
java --limit-modules java.base -cp application/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file application.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C application/classes .
java --limit-modules java.base -jar application.jar
Pop-Location
~~~

The compiler logs, outputs, generated source and map, focused wrapper log
and copied XML are under `build/m71/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **453.0570689 seconds**.
All **435 tests** passed with zero failures, errors or skips. The
505 frozen inputs matched before and after, with manifest SHA-256
`a61d226d598e00ec6db775192b21e104a97ddaa98d69064e4020902beac8fbc5`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m71-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 505 frozen inputs and reconciled
the 435 passing test records with the timed run. Independent probes
verified eager view order, nullable results, retained receiver and
factory timing, and projection failure at the call. Direct helper
probes checked physical dispatch for Subsequence, Reverse, ArraySequence,
Empty, ordinary Iterable and native Array, along with the existing
sort on materialized results. The reviewer confirmed the distinct
Sequence and List indexed reads, class and JAR execution, and all
twelve canonical source hashes. Widened raw returns and captures and
`sequence().sort` on a physical view yielded located diagnostics
without application publication. The probes are under
`build/m71/review/`.

## 2026-11-20 milestone closure

M71 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 505 reviewed code, build, test
and fixture inputs. Verification is under `build/m71/closure/`.
