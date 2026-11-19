# M61 — first and last matching index

## 2026-11-20 implementation

M61 starts at closed M60 `9b70b86c89cf52945f464a76a3bea544a25cc90c`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m61--first-and-last-matching-index).

The original List.firstIndexWhere and List.lastIndexWhere execute on
verified materialized sequence carriers. The checked forward loop
increments after the unsuccessful branch. The reverse loop
decrements before the read. Both call the same virtual size and
getFromFirst slots, bind a present element, and invoke the predicate
only after that binding succeeds. The first match in the chosen
direction returns its index immediately.

The verified Empty refinements return null. Their checked callback
retains its Nothing input. Direct and retained calls evaluate the
callback expression and dispatch through the same private slot as
List. The slot carries an optional Integer and exact Empty reads
recover the checked Null result. The JVM reuses the private adapter
already used by the verified Empty collect method for compatible
callback expressions on exact Empty.

M61 executes four additional original bodies and adds zero native
adaptations.
[Source provenance](../../IMPORTS.md#m61-original-first-and-last-matching-indexes)

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 1 minute 7 seconds. It ran
24 JVM and one CLI test and reused 20 passing checker results on
identical checker inputs from the preceding run. The checker covers
the original List and Empty slots, exact Null, Integer? and the
applied present and Nothing predicate inputs.

The shared fixture checks first and last matches on a nullable
sequence, misses, maybe-empty and inferred materialized List
receivers. A stateful predicate observes `4, 7` in the forward
direction and `9, 7` in reverse, with no call for the intervening
null or any later element. Direct and retained Empty calls evaluate
the predicate factory without running its callback. The retained
form uses a typed local captured by a lambda. Source-defined
same-spelling methods still dispatch to their own implementations.

The failure harness checks a direct forward query and a retained
reverse query that throw on the second predicate invocation.
Their output prefixes show the direction before failure. Wrong
predicates and arbitrary List receivers fail with located
diagnostics before publication. The source map records both List
loops and the original Empty refinements.

The isolated staged CLI program printed `1` and `3`.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m61/indices-app --entry run build/m61/indices.ceylon
java --limit-modules java.base -cp build/m61/indices-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both explicit boxed-runtime launches matched all 1,491 shared stdout
lines, exited 0 and had empty stderr.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer build/m61/boxed.jar
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m61/linked-shared --entry run --language-runtime build/m61/boxed.jar jvm/src/test/resources/programs/streams/success.ceylon
jar --create --file build/m61/linked-shared.jar -C build/m61/linked-shared/classes .
java --limit-modules java.base -cp 'build/m61/linked-shared/classes;build/m61/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -cp 'build/m61/linked-shared.jar;build/m61/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

Eight Ceylon inputs match the pinned upstream revision. The sibling
checkout supplied the comparison hashes. Validation used bundled
sources and explicit local dependencies. Focused XML, logs, launch
streams and hash comparisons are under `build/m61/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **493.5325592 seconds** with
**420 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`b22c9a3c1afcb8b74e3804f52062c6f178726488fe1ce5f61201f57ab2e6b1dc`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m61-offline-completion)

## 2026-11-20 independent review, round 1

**CHANGES REQUIRED**. The reviewer matched the 501-input manifest
and checked the linked oracles, source hashes and directional behavior.
A checked retained Empty query could not cross a typed return.
`Null(Boolean(Nothing)) retain([] xs) => xs.lastIndexWhere`
used different private callable interfaces at the member value and
the function result. The caller also rejected a checked compatible
`Boolean(Integer)` factory at indirect invocation. The round 1
compiler exited 1 with both diagnostics and published no application.
The comparison Empty.select probe executed successfully. The reviewer
programs are under `build/m61-review/`, and first-candidate evidence
is archived under `build/m61/round-1/`.

## 2026-11-20 retained Empty transport correction

A retained Empty index query now uses the canonical private callable
interface for its checked `Null(Boolean(Nothing))` type. The checked
indirect call uses the existing Nothing-input argument adapter,
including after the callable crosses a typed return. The receiver is
evaluated at capture. The factory runs once at invocation, and the
original Empty body returns Null without invoking the predicate.
The shared program covers the returned and grouped call alongside
the existing locally retained and captured cases.

The revised focused wrapper ran 20 checker, 24 JVM and one real CLI
test in 1 minute 22 seconds with exit 0.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The former repro printed `factory` and `null` on separate lines.
The Empty.select and nonempty index transport control printed
`factory, true, factory, 5, 0`, also one value per line. Both runs
exited 0 with empty stderr.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m61/retained-transport-app-r2 --entry run build/m61-review/retained-transport.ceylon
java --limit-modules java.base -cp build/m61/retained-transport-app-r2/classes org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m61/transport-control-app-r2 --entry run build/m61-review/transport-control.ceylon
java --limit-modules java.base -cp build/m61/transport-control-app-r2/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both explicitly linked revised class-directory and JAR launches
matched all 1,495 expected stdout lines with empty stderr. The launch
script and streams are under `build/m61/` with `linked-r2` names.

## 2026-11-20 revised frozen candidate and completion

The fresh revised offline wrapper exited 0 in **485.3738583 seconds**
with **420 tests** and zero failures, errors or skips. All 501 inputs
matched before and after. Manifest SHA-256
`b1994b03a4c13aa0fb76cf65ce7cbca072b491f0ee30e785bfe9cceb4226eb56`.
Three input files changed since round 1, covering the lowering correction
and the shared source and stdout oracles.
[Revised completion evidence](development-feedback.md#2026-11-20-m61-revised-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED** with no findings. The independent Sol reviewer matched the
501 revised inputs, reconciled the 420 fresh passing tests, and checked
both 1,495-line linked launch oracles. The original failure probe
printed `factory` and `null`, with no callback effect.

A separate class-directory and JAR probe matched nine expected output
lines with empty stderr. It covered typed argument transport, closure
capture and a source-defined callable with the same checked shape.
An ordinary wider Integer? predicate continued to receive a located
backend diagnostic. The script, source and launch streams are under
`build/m61-review-r2/`.

## 2026-11-20 milestone closure

The user approved one local commit per independently verified milestone
in the batch. M61 is closed within the approved directional index
scope. The closure check matched all 501 live and staged code, build,
test and fixture inputs to the approved manifest, including the input
inventory. The staged paths and verification are under
`build/m61/closure/`.

[Independent review](#2026-11-20-independent-review-round-2) ·
[Offline completion](development-feedback.md#2026-11-20-m61-revised-offline-completion)
