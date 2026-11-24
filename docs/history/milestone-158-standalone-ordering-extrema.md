# M158 standalone ordering extrema

## 2026-11-24 investigation and implementation

[Spec 158](../../specs/158-standalone-ordering-extrema.md) extends the
same ordering product with both complete pinned extrema units.
The builder checks the four ordering sources together. It lowers
the extrema through the existing checked function, virtual ordering
operator and expression sequencing paths. The standalone emitter
gives the checked functions their public Java signatures with a
Comparable-bounded Element. Existing Comparable and Comparison
class bytes are preserved.

The exact staged payload adds `smallest_.class` and `largest_.class`.
Both original source digests and the updated omission and entry
records are published with the artifact. The builder rejects
missing or modified inputs before staging and preserves an existing
destination.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingOrModified*' --tests '*GenericReferenceCompilerTest.*Order*' :cli:test --tests '*CompileCommandTest.builds*SliceAndRunsSeparateJavaConsumer' --tests '*CompileCommandTest.invokesOriginalExtremaWithSeparateJavaConsumer' --offline --no-build-cache --console=plain --max-workers=4
~~~

Eight JVM and five CLI tests passed. The source pin case now covers
all four ordering sources. A separate javac and Java process used only
the boxed ordering artifact and `java.base`. The consumer observed
one virtual `x.equals(x)`, the nonreflexive cutoff, one right-side
comparison through the default, tie identity, right-side overrides
with and without delegating to the default, and exact failure propagation
from either equality or comparison.

The staged ordering JAR, `build/m158/final-ordering.jar`, has SHA-256
`65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b`.
All earlier product archives reproduce their [M157 digests](milestone-157-standalone-comparable-runtime.md#2026-11-24-focused-validation).
The M157 ordering payload matches every common non-record entry.
The two new owners were the only added entries. Recursive jdeps
reported `java.base`. The disassembly shows the Comparable-erased
descriptors, one virtual equality call and one right-side virtual
ordering call. The existing application linker still rejects the
ordering JAR with exit 2 and no publication. Logs, inventories,
artifacts and disassembly are in `build/m158/`.

## 2026-11-24 completion validation

The fresh offline suite passed 640 tests in 541.1400383 seconds with
exit 0 and zero failures, errors or skips. The matching 615-input
manifests have SHA-256
`00f53d1674bbf7f9900ca58f361671e0933db2b30e502a61e51f9e32aa2230ad`.
All 639 M157 test identifiers remain. The CLI adds one separate Java
consumer for the extrema and the builder families extend their
inventory and pin checks.
[Command, environment and coverage](development-feedback.md#2026-11-24-m158-standalone-ordering-extrema)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M158 against `1339557`. The
reviewer verified the 615 frozen inputs and reused the 640-test
completion result. The independent staged build reproduced the
ordering archive and the three earlier product bytes. Dependency
analysis reported only `java.base`. The existing application
compiler rejected the standalone ordering JAR and published no output.

The separately compiled Java probe checked both generic Element
signatures, argument order, and exact virtual argument and result
identity. A throwing right-side override propagated the original
instance with no formal comparison. A nonreflexive left operand
and a throwing argument each cut off the later operations. The
probe exited 0 with empty stderr. Its sources and outputs are in
`build/m158/review-round-1/`. Closure matched the staged inputs
to the approved candidate.
