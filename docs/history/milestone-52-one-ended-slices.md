# M52 — one-ended immutable sequence slices

## 2026-11-19 implementation

M52 starts at closed M51 `3285e8c821b57a16482c322f308fff415ea10749`
within the [approved slicing batch](../../specs/jvm-sequence-slicing-batch.md#m52--one-ended-slices).

Bracket suffixes and prefixes and direct and retained `spanFrom` and
`spanTo` calls dispatch through checked `Ranged` slots. An unchanged
`ArraySequence` refinement selects the full, disjoint or interior
path. Full slices return the same owner. The original `Empty`
refinements return their receiver. Disjoint nonempty slices return that
same canonical empty owner. `ArraySequence.spanTo` uses the unchanged
`Sequence.lastIndex` getter bound through `List.lastIndex` identity.

The interior paths use the precise backing ranges and constructor
calls selected from the pinned `ArraySequence` AST. A private native
Array operation clamps the full-width bound and shallow-copies the
backing references, including any nulls, with the original nullability
flag. Receiver and bound execute once in source order. A retained
method captures its receiver before later bounds execute.

The checker shares decimal, hexadecimal and binary literal parsing
between ordinary tuple lookup and suffix refinement. The suffix
offset is clamped before narrowing, preserving the known tuple
prefix. Literal overflow remains a located JVM diagnostic. Wrong
bound types get checker diagnostics. Two-ended, length-based and
public Array ranges get located lowering diagnostics before emission.

Bracket ranges support the existing explicit `Sequence|Empty` view.
In the first candidate, method calls on that view needed an explicit
`Sequential<Element>` annotation. The checker resolves the methods on
the union with a `List<Element>` result. The round 2 correction below
covers that checked view directly.

The bundled `Array`, `ArraySequence`, `Sequence`, `Empty`, `Ranged`
and `List` resources match their upstream Git blobs at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The sibling checkout
supplied the comparison blobs. The compiler and tests use the bundled
bootstrap resources and Gradle-provisioned dependencies.
[Provenance](../../IMPORTS.md#m52-original-one-ended-sequence-slices)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The focused wrapper exited 0 in 1 minute 25 seconds. The three tasks
passed 11 checker, 18 JVM and two real CLI tests. The shared oracle
checks actual receiver identity, canonical empty identity, independent
backing storage, the copied nullability flag, stored nulls, object
identity, extreme and radix bounds, receiver and bound effects, and
retained receiver capture. The JVM test verifies the original body
locations and the private Array source mapping. JVM negative cases
verify located diagnostics and unpublished outputs for wrong bounds,
literal overflow, two-ended `span`, length-based ranges, public Array,
and String slices. The CLI runs the shared oracle and the boxed Integer
slice fixture from both class directories and JARs.

The approved example in `build/m52/basic.ceylon` compiled through the
staged CLI and printed `7`, `9`, `4`, `7` on separate lines.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m52/basic --entry run build/m52/basic.ceylon
java --limit-modules java.base -cp build/m52/basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-19 frozen candidate and completion

The timed offline wrapper exited 0 in **462.6483766 seconds**. The
three test tasks passed 405 fresh tests with zero failures, errors
or skips. All 500 code, build and fixture inputs matched before and
after. Manifest SHA-256
`243046a9a7e3290b05150f5b10b8c6084caf9900d99af3f825a25c7caa3b9626`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m52-offline-completion)

After completion, the staged CLI compiled both the approved example
and the 1,035-line-output shared oracle against a separately built boxed
Integer language runtime. Both programs ran from a class directory and
an ordinary JAR with the linked runtime on the JVM classpath. All four
launches under `java --limit-modules java.base` exited 0, matched the
expected stdout, and produced empty stderr. The script and evidence
are under `build/m52/linked.ps1` and `build/m52/linked.log`.

## 2026-11-19 round 1 finding and correction

Independent review found that checker-valid direct and retained
`spanFrom` and `spanTo` on explicit `Sequence|Empty` receivers were
rejected. Direct use in a loop and a retained method in an inferred
local both failed. The matching bracket expressions already worked.
The reproductions are under `build/m52/review/`.

The pinned `List` refinements now share the verified `Ranged` slots.
Admission checks the actual receiver shape. The checked `List` result
retains the private sequence carrier through direct and retained calls,
inferred immutable locals and their capture, traversal, and indexing.
Those use sites require a value already lowered to the private
sequence carrier. Checker inference is unchanged, and arbitrary
`List` parameters keep their unsupported JVM diagnostic.

Both review reproductions compiled through the staged CLI and printed
`4`, `7`, `7`, `9` on separate lines. The arbitrary List control failed
with a located diagnostic and left no application. The focused checker,
JVM and CLI command above passed 11 checker, 18 JVM and two CLI tests
in 1 minute 27 seconds. The shared oracle exercises both direct calls,
both retained methods, chains of slices, stored nulls, replay/index,
inferred local capture, canonical Empty and full-width bounds.

## 2026-11-19 round 2 completion

The fresh offline suite exited 0 in **464.2203472 seconds** with
405 tests and zero failures, errors or skips. All 500 frozen inputs
matched before and after. Manifest SHA-256
`0f8602d14f1bb44afcc4aaa9c8362725a43908c722df4cd2d748412ca685ad2f`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m52-round-2-offline-completion)

The approved example and the expanded shared oracle were also run with
the separately built boxed Integer language runtime. All four linked
class-directory and JAR launches exited 0, matched their 4-line or
1,058-line stdout oracle, and produced empty stderr. Evidence is under
`build/m52/round-2/`.

## 2026-11-19 independent review round 2

**APPROVED.** The reviewer matched the 500 current inputs to the
frozen manifests and the passing 405-test record. The two round 1
reproductions now pass. Additional probes verified retained aliases,
inferred result aliases, chained slices, indexing, replay, nullable
elements and Empty. Arbitrary List parameters, explicit List locals
and mutable inferred List locals received located diagnostics and
published no application. Checker inference was preserved. Both
oracles matched in all four linked class-directory and JAR processes.
Review artifacts are under `build/m52/round-2/review/`.

## 2026-11-19 milestone closure

The approved M52–M53 batch authorizes a local commit after independent
approval. Closure matched all 500 working-tree inputs and staged blobs
to the reviewed round 2 manifest. Verification is recorded under
`build/m52/round-2/closure/`. M53 continues with inclusive two-ended
spans under its own review and verification.
