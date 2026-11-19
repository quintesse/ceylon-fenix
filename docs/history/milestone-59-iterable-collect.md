# M59 — original eager projection on Iterable

## 2026-11-19 implementation

M59 starts at closed M58 `abdedea065b52af79a69353311e4eda15a6a23e0`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m59--original-iterablecollect).

The checked original Iterable.collect uses the unchanged
`map(collecting).sequence()` expression. The backend emits both verified
virtual calls at the source locations and forwards the applied Result
nullability flag to sequence. The open map body preserves the receiver's
runtime absence guarantee. A direct collect evaluates its receiver,
evaluates the mapper expression and traverses eagerly. A retained call
captures its receiver and evaluates the mapper expression at invocation.
The saved sequence replays its contents without invoking the mapper.

The private Iterable interface owns the shared collect slot.
ArraySequence and Empty implement the same descriptor through their
existing refinements. A call through a widened Iterable parameter
dispatches to the physical receiver. Ordinary source producers inherit the
default, including producers refining map. Exact Array still calls the
original List.collect path. The JVM reports unsupported source-defined
collect refinements at their declarations.

M59 executes one additional original body. The project reuses the
already implemented materialization path and adds zero native
adaptations.
[Source provenance](../../IMPORTS.md#m59-original-eager-projection-on-iterable)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 1 minute 22 seconds with
18 checker, 24 JVM and one CLI test passing. The checker verifies the
original root in both direct and retained calls. The maybe-empty
type retains the original empty-branch intersection. The JVM records
the added Iterable body at line 936 and the existing ArraySequence,
Empty and List paths. The default and concrete overrides share one
slot and the same parameter and return carriers. The exact-Array
demand test selects List.collect without the Iterable default.

The shared run checks receiver and factory effects, immediate callback
effects in source order, replay of the saved result, nullable elements,
reference identity and virtual source map dispatch. The widened
parameter receives ArraySequence and Empty and uses direct and
retained calls on both. Empty effects show that the factory runs once
per collect and the callback never runs. The JVM failure harness
checks direct and retained stream collects that stop at a throwing
callback. The rejection cases check wrong callbacks, a premature
nonempty assignment, unsupported receiver shapes and a located
diagnostic for a well-typed source collect refinement. Failed
compilations publish no application.

The staged CLI also ran a probe with an implicit receiver, using
an inferred direct call and a grouped retained nullable call. It
printed `4` and `null first` on separate lines.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m59/implicit-app --entry run build/m59/implicit.ceylon
java --limit-modules java.base -cp build/m59/implicit-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both explicit boxed-runtime launches matched all 1,415 shared stdout
lines, exited 0 and had empty stderr.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer build/m59/boxed.jar
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m59/linked-shared --entry run --language-runtime build/m59/boxed.jar jvm/src/test/resources/programs/streams/success.ceylon
jar --create --file build/m59/linked-shared.jar -C build/m59/linked-shared/classes .
java --limit-modules java.base -cp 'build/m59/linked-shared/classes;build/m59/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -cp 'build/m59/linked-shared.jar;build/m59/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

Eight relevant Ceylon inputs match the pinned upstream blobs. The
sibling checkout supplied the comparison hashes. The compiled
applications and validation use the bundled sources and explicit
local dependencies. Logs, focused XML, linked stdout and stderr, and
hash comparisons are under `build/m59/`.

## 2026-11-19 frozen candidate and completion

The fresh offline wrapper exited 0 in **490.2515023 seconds** with
**418 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`4e40a00cf9926970a6cff02152b4addc30a61f60fe3a3c002cc972bbd54102d0`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m59-offline-completion)

## 2026-11-19 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched
the 501 candidate inputs, reconciled all 418 passing tests, checked the
eight upstream Ceylon blobs and independently matched both linked
1,415-line output oracles. Generated code confirmed that Iterable,
ArraySequence and Empty expose the same private collect descriptor.

Independent class-directory and JAR probes matched all nine output
lines with empty stderr. They covered null-only and nullable
projections and an unrelated source collect method. A retained call
through a widened receiver preserved the original nonempty assertion
when the source immediately finished. A separate probe verified a
source map override returning Empty. The factory and override ran,
and the callback and source iterator had no effects.

The review scripts, source probes and launch streams are under
`build/m59-review/`.

## 2026-11-19 milestone closure

The user approved one local commit per independently verified milestone
in the batch. M59 is closed within the approved Iterable.collect scope.
The closure check matched all 501 live and staged code, build, test and
fixture inputs to the reviewed manifest and verified the input inventory.
The staged paths and verification are under `build/m59/closure/`.

[Independent review](#2026-11-19-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-19-m59-offline-completion)
