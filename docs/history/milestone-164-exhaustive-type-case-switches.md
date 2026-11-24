# M164 exhaustive type-case switches

## 2026-11-24 implementation

[Spec 164](../../specs/164-exhaustive-type-case-switches.md) extends JVM
switch admission to an existing non-null union carrier with exactly two
disjoint checked alternatives. Each alternative is Integer or an already
admitted concrete nongeneric source class. The checker distinguishes
shorthand type cases on arbitrary expressions from explicit `is` cases
that can narrow a named value.

Statement and expression switches save the selector once. Singleton cases
keep their identity tests. Type cases use the existing exact-case test
and the checked type of each synthetic variable. A case-local read of
the snapshot unboxes Integer or casts a source reference through the
existing carrier boundary. Bindings restore in each arm's lowering scope.
No new IR, native owner, library source or build dependency is required.

The closed baseline typechecked shorthand type cases on an effectful
selector and explicit `is` cases on a saved selector. JVM syntax
admission rejected these as non-singleton arms. The checker requires
shorthand for the direct call used in this milestone.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' --tests '*ReferenceObjectCompilerTest.singletonSwitch*' :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest.exactTypeSwitchesRejectUnsupportedShapesBeforePublication' --offline --no-build-cache --console=plain --max-workers=4
~~~

Both invocations passed. The positive checks cover a mixed Integer and
source reference, a disjoint source-class pair, a selector read once, the
boxed Integer narrowed for arithmetic and text, and the source reference
narrowed for member access. The selected arm runs between surrounding
arguments; an abrupt arm prevents the later argument from running.
Existing singleton statements and expressions still execute and reject
the prior unsupported cases.

Backend diagnostics reject a wider or nullable selector, grouped or
literal cases, `else` and a new selector binding before publishing.
The second focused run also verified that missing and overlapping type
cases fail in the checker.

The staged CLI typechecked and compiled the positive source, and its
generated class directory matched the 22-line trace under `java.base`
with exit 0 and empty stderr.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m164/switch.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m164/class-directory --entry run build/m164/switch.ceylon
java --limit-modules java.base --class-path build/m164/class-directory/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The source, expected trace, command results and focused logs are in
`build/m164/`.

## 2026-11-24 suite timing checkpoint

The first full offline invocation passed 651 fresh tests in 719.5575244
seconds with exit 0 and zero failures, errors or skips. Build and staging
tasks were current. The JVM and typechecker tests started about 1.5
seconds after launch and filled the four worker slots. The first CLI
test started after 168.437 seconds and the CLI tests took 550.946
seconds. The delayed worker start accounts for the over-budget result.
The stopwatch, XML, frozen manifests and measured test offsets are in
`build/m164/first/`.

## 2026-11-24 completion validation

The same offline command on the same frozen inputs passed all 651
tests in 583.1063903 seconds with exit 0 and zero failures, errors or
skips. The CLI's first test started after 1.505 seconds. All 649 M163
test identifiers remain. The 620-input before and after manifests
match SHA-256 `a7764053258ec4c46a3f25a38644a8700ceba8fd66f21d54041c1a9850cbb2e7`.
The existing local Gradle projects and staged library inputs supplied
the build and execution. No build or compiler lookup of the sibling
checkout was added.

[Command, environment and coverage](development-feedback.md#2026-11-24-m164-exhaustive-type-case-switches)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M164. The reviewer verified
the frozen inputs and reused the 651-test completion evidence. A staged
CLI probe exercised a subclass instance under its checked base case,
selector evaluation order, and a failing selector that skipped case arms
and later arguments. Its 13-line trace matched under `java.base` with
exit 0 and empty stderr. The source and command results are in
`build/m164/independent-review/`.

Closed within [spec 164](../../specs/164-exhaustive-type-case-switches.md)
under the approved batch. M165 follows with multiple exact catches.
