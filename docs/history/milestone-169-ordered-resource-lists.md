# M169 ordered resource lists

## 2026-11-24 implementation

[Spec 169](../../specs/169-ordered-resource-lists.md) admits direct
source Destroyable constructions followed by at most one final
Obtainable. Each successful acquisition encloses the rest of the
list. Lowering installs each checked immutable binding while lowering
later initializers and the body. Each initializer and its expression
preludes stay inside the previously acquired resources' protection.
Each scope reuses the M167 and M168 cleanup IR and original protocol
slots. User catch and finally remain outside the resource lifetimes.

At upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`,
`typechecker/en/modules/execution.xml` (blob
`b12660b9822d72361dd63ffbe4a6b1c8679acd8c`) places all resource
expression evaluation before any obtain call. The pinned JVM
`StatementTransformer.java` applies obtain before evaluating the next
resource. The admitted final-position rule makes those orderings agree.
Nonfinal Obtainable entries receive a located diagnostic using checked
protocol identity, including when the interface is imported by alias.
The sibling checkout provided this provenance comparison only.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*Resource*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.orderedResourceListsNestAcquisitionsAndPreserveSuppressionOrder' --offline --no-build-cache --console=plain --max-workers=4
~~~

Five resource and exception family cases passed. The positive witness
uses earlier bindings in later resource expressions, returns through
reverse cleanup, and checks failing constructor, failing argument and
failed final obtain paths. It verifies that only successful acquisitions
clean up and that earlier cleanup precedes source handlers and finally.
The rejection case verifies a nonfinal Obtainable through a checked
interface alias and a list with two Obtainables, alongside the existing
negative boundaries for union carriers and reused Destroyables.

The Java observer ran the mixed list under `java.base`. It checked
the primary and both suppressed failures by reference, with the
release failure before the earlier destroy failure. The second
focused invocation also verified that a first failure during release
becomes the primary for the remaining earlier cleanup. The Ceylon
fixture imports a Java façade with three no-argument methods.

The staged CLI independently typechecked and compiled a short list
that uses earlier binders in both a later constructor and the final
Obtainable expression. The generated class directory ran under
`java.base` with exit 0 and the expected eight-line trace.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m169/direct.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m169/direct-app --entry run build/m169/direct.ceylon
java --limit-modules java.base --class-path build/m169/direct-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The source, focused logs and XML are under `build/m169/`.

## 2026-11-24 suite timing checkpoint

The first full offline invocation passed 658 fresh tests and exited 0
in 740.7845675 seconds. The JVM and checker tests began within 1.621
seconds and filled the four worker slots. The CLI's first test started
at 169.430 seconds and its tests took 571.187 seconds. Build and staging
were current. The XML, stopwatch and start offsets are under
`build/m169/first/`.

## 2026-11-24 completion validation

The same offline command on the same frozen inputs passed all 658
tests in 597.6811102 seconds with exit 0 and zero failures, errors
or skips. The CLI's first test started after 1.507 seconds. All 657
M168 test identifiers remain. The 624-input before and after manifests
match SHA-256 `d45036211699578043f3040adf5aa53845c91d83ad5a0bc72331fdcd31fc964a`.
The build and compiler used the existing local inputs. The sibling
checkout was used separately for the provenance comparison.

[Command, environment and coverage](development-feedback.md#2026-11-24-m169-ordered-resource-lists)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M169. The reviewer verified
the 624 frozen inputs and specification and reused the 658-test
completion evidence. The independent staged probe used a verified
ordering runtime and ran the linked classes under `java.base`. It
confirmed lexical binding visibility, reverse cleanup on continue
and break, and earlier cleanup after the final obtain failed. The
program matched its trace with exit 0 and empty stderr. The probe
source and command results are under `build/m169/independent-review/`.

Closed within [spec 169](../../specs/169-ordered-resource-lists.md)
under the approved batch. M170 follows with the packaged witness
and R3 exit audit.
