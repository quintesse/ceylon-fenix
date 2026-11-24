# M163 optional reference expressions

## 2026-11-24 implementation

[Spec 163](../../specs/163-optional-reference-expressions.md) uses the
existing optional reference carrier for an `if` expression over one exact
concrete nongeneric source class. Its two arms use that class, that same
optional class, or null. The existing condition and expression-region paths
handle selection and assignment. The result keeps the underlying JVM
reference.

For `else`, lowering checks that the result and normal fallback have the
exact present type. It snapshots the left operand and uses a presence check
before reading the snapshot as non-null. The other branch evaluates the
fallback. A direct admitted `Nothing` fallback uses abrupt expression
completion, so its failure propagates only when selected.

The staged M162 CLI typechecked the optional join and default example and
rejected each through JVM carrier admission. The implementation changes one
JVM lowering file and needs no new IR, runtime owner or
`ceylon.language` source. Production dependency declarations and build wiring
are unchanged.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' --offline --no-build-cache --console=plain --max-workers=4
~~~

All 15 cases passed after grouping a conditional used as an operand of
`else` in the test source, as required by the parser. The new execution test
checks both identities, positive and negative presence paths, reverse arm
order, nested selections used as receivers and a direct throwing fallback
on both a present and absent path. The rejection test checks located
diagnostics before emission or publication for non-optional reference joins,
optional and wider default results, and standalone reference `then`.
The focused log and XML are in `build/m163/`.

The same staged CLI example now passes typechecking and JVM compilation.
Launching the generated class directory with `--limit-modules java.base`
prints `found` and `fallback` on separate lines, exits 0 and produces
empty program stderr.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m163/default.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m163/class-directory --entry run build/m163/default.ceylon
java --limit-modules java.base --class-path build/m163/class-directory/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The local source and command results are in `build/m163/default.ceylon`
and `build/m163/cli-witness.json`.

## 2026-11-24 suite checkpoint

The first unfiltered run executed 649 tests and had one failure in
`StreamCompilerTest.unsupportedViewsAndUnusedMembersFailBeforeEmission`.
That batch still expected an optional source-reference arm and an exact
reference fallback to be rejected. The conditional execution family
now exercises both as positive cases. The stream batch retains its
unrelated rejection cases. A second focused run passed these 16 cases
with the compiler staging task current.

The first run's CLI worker started 167 seconds after wrapper launch.
The JVM JAR and staged CLI libraries needed refreshing, and the JVM and
typechecker test workers acquired the four slots before the CLI worker.
The CLI ran its 80 tests in 523 seconds. Report timestamps put the
failed run beyond 630 seconds. PowerShell stopped on Gradle's failure
stderr before writing the stopwatch result. The first run's reports
and start timestamp are in `build/m163/first/`.

## 2026-11-24 completion validation

The revised candidate passed all 649 tests in 587.3065083 seconds,
with exit 0 and zero failures, errors or skips. All 647 M162 test
identifiers remain. The 620-input before and after manifests match
SHA-256 `cb7b86897a36930b7648e7353dc0a82789de69f31d35fdc67c85ffc39fc4d55d`.
The staged JARs were current, and the CLI worker started one second
after wrapper launch. The production build and compiler paths use
the local Gradle projects and their provisioned dependencies.
Source inspection found no sibling checkout path in those inputs.

[Command, environment and coverage](development-feedback.md#2026-11-24-m163-optional-reference-expressions)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M163. The reviewer matched
all 620 frozen inputs and the specification and reused the passing
649-test completion evidence.

A separate staged CLI probe exercised an exact source class,
`exists` narrowing, an aliased original `nothing` fallback and argument
ordering. Its generated classes ran under `java.base`, preserved identity,
executed the fallback only when selected and exited 0 with empty program
stderr. The checker and compiler emitted the existing warning for
catching `AssertionError` in the probe. Two separate programs passed
typechecking and received located JVM diagnostics for a subtype arm
or fallback outside the exact carrier. The probe sources, commands,
exit codes and streams are in `build/m163/independent-review/`.

Closed within [spec 163](../../specs/163-optional-reference-expressions.md)
under the user's approved M163–M170 batch. M164 follows with exhaustive
type-case switches.
