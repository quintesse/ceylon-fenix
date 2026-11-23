# M139 finalizers on typed catches

## 2026-11-23 investigation and implementation

The approved [cleanup scope](../../specs/139-typed-catch-finally.md) builds on
M138 commit `502d9310ef100ea82bd26cd5fae2826ce3d87d3b` and the typed catch
implementation from M136. The batch investigator's disposable overlay under
`build/m138-140-investigation-42f30bf/` exercised one Java `finally` after the
existing typed handler. It executed the later Entry-map composition in
`overlay-capstone/`. The capstone fixture belongs to M140.

The implementation adds the optional cleanup block to the existing statement
IR and emits one native Java `finally`, including the Ceylon clause and body
locations. Catch bindings leave scope before cleanup lowering. Checked lowering
identifies the active finalizer by its callable frame, its enclosing loop and
whether a nested handler contains explicit OverflowException throws. This
preserves internal loop control, returns from nested lambdas and locally caught
throws. The resource, catch-count and exact checked catch-type gates still
apply. This increment adds no original library-body execution.

## 2026-11-23 staged witness and focused validation

The relocated M138 compiler rejected the specification witness at `3:5`
with exit 1 and left the requested destination absent. With the M139 staging
bundle, the source checker, compiler and JVM exited 0 with empty stderr.

~~~powershell
$probe = 'build/m138-140-investigation-42f30bf/cleanup.ceylon'
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java $probe
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m139/cleanup-out $probe
java --limit-modules java.base --class-path build/m139/cleanup-out/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The program printed `before`, `true`, `cleanup` and `done`. The generated Java
contains one native `finally`, and the source map lists the clause at `8:7`.
The full command and output captures are in `build/m139/witness.json`.

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.typedCatch*' --tests '*JvmCompilerTest.unsupportedExceptionShapes*' --tests '*JavaInteropCompilerTest.typedCatch*' --tests '*GenericReferenceCompilerTest.completeOriginalNumericBodiesAndExactReferencesExecute' --tests '*LoopCompilerTest.integerRangeFailuresReachTheOriginalDemandedOperation' :cli:test --tests '*CompileCommandTest.typedOverflowCatch*' --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

Six focused cases passed in 22.3812525 seconds with exit 0. The JVM oracle
checks normal fallthrough, matched and rethrown identity, finalizer order,
nested lambda return, local loop transfers and an explicit throw caught
inside cleanup. The Java interop case checks exactly one cleanup on an
unmatched failure and the original failure object. A second invocation
checks that a called cleanup can replace the pending failure without adding
a suppressed exception. The admission cases assert a located unsupported
diagnostic before emission and publication. Existing original numeric and
loop failure tests and the embedded and linked M136 CLI checks also passed.
The focused logs, timing and XML are under `build/m139/`.

## 2026-11-23 completion validation

The frozen candidate passed 600 fresh tests (64 CLI, 371 JVM, 165 checker)
in 425.8180039 seconds with exit 0 and zero failures, errors or skips. All
600 previous test identifiers remain. Two typed-catch tests and the existing
admission test have expanded coverage for cleanup behavior and boundaries.

Both 609-input manifests match SHA-256
`ffe8090a9b5ee0ff23324bd9c03c17e61b4ba8b1a2b35b88ee2f6e73a1602373`.
The logs, reports, manifests and deltas are in `build/m139/`.
[Completion command and environment](development-feedback.md#2026-11-23-m139-finalizers-on-typed-catches)

The candidate is ready for independent review.

## 2026-11-23 independent review and closure

Independent review round 1 **approved** M139 against `502d931`. The reviewer
matched all 609 inputs and reused the frozen run of 600 fresh tests in
425.8180039 seconds.

With the relocated compiler, independent probes verified that cleanup runs
before pending returns and enclosing loop transfers complete. Nested cleanup
verified rethrow identity and a break local to the finalizer. The probes also
used the same identifier in disjoint scopes and checked source locations for
the generated finalizers. An explicit escaping throw and source-library use
each failed with the output absent. Sources and products are under
`build/m139-review-round1/`.

Closure matched the working and staged compiler, build, test and fixture
inputs against the approved manifest. The batch proceeds to the packaged
Entry-map witness in M140.
