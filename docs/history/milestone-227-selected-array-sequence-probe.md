# M227 selected Array and ArraySequence scope checkpoint

## 2026-11-26 investigation

**Decision needed before implementation.** On M226 at
`2f65f1331867db34133cec7f19891d0fbc65faf5`, the native copy and snapshot
worked for the selected runtime's existing `Integer|Null` descriptor.
The planned four-member `ArraySequence` cannot implement the published
nonempty sequence interface. Its required tail operation brings a second
sequence owner and two iterable operations into the mixed build.
[Approved batch](../../PLAN.md#approved-r42-batch--m226m228)

### Inputs and selected bodies

The JDK 25.0.4.1 probe used the first explicit source export and the
published `string.jar` from the M226 repeat build. The JAR SHA-256 was
`6066931a814f9715b8bdbab3d035e5a9f58942d8fc4c8b6a2e6243bc3feb63b1`.
The staged frontend rechecked all 223 declaration units and 257 source
pins. It resolved these edges on the original AST.
[M226 artifact and rebuild](milestone-226-selected-string-contains-any.md#2026-11-26-source-preservation-and-reproducible-product)

| Original site | Checked declaration |
| --- | --- |
| `ArraySequence.ceylon:25` constructor assertion | `Array.empty` |
| `ArraySequence.ceylon:28,33,35` | `Array.getFromFirst`, `Array.size`, `Array.iterator` |
| `ArraySequence.ceylon:38` | `Array.first`, followed by the original null type assertion on the other branch |
| Inherited `ArraySequence.rest` | `Sequence.rest` |
| `Sequence.ceylon:370` in `Subsequence.iterator` | `Iterable.take`, `Iterable.skip`, `Iterable.iterator` |

### Executed storage and snapshot probe

The probe used the original `Array.java` at SHA-256
`bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`.
The native constructor at lines 116–122 uses the non-List iterator loop at
160–178, dispatches List and Array inputs to their copy paths, and selects
the reference storage branch for a nullable descriptor. The JAR already
represents `Integer|Null` in either member order. A probe-only component
lookup accepted that one closed application and supplied
`ceylon.language.Integer.class`, matching the upstream union's rule to
skip the Null alternative. The allocated storage was
`ceylon.language.Integer[]`. Both the Array and the sequence owner retained
the original element descriptor in their nominal type arguments.
[Earlier Float storage projection](../../specs/r4-float-array-storage.md)

Native `sequence()` at lines 2000–2009 returned canonical Empty for an
empty source. For a nonempty source it called `copyArray()` at 1629–1669,
constructed another Array with the copied storage and passed that Array
to the probe's Java rendering of the checked constructor and three
delegates. A producer of boxed `1, null, 3` opened once and received four
reads through Finished. The snapshot preserved all three positions after
two mutations on the original Array. Indexing outside the bounds returned
null and repeated exhaustion returned canonical Finished. Separate
List and Array constructor inputs preserved ordering. Direct construction
of the nonempty owner over an empty Array raised a Ceylon assertion.

This execution isolated the desired edges by compiling the probe owners
against temporary interfaces with the three inherited methods omitted.
The runtime classpath contained only the observer, the two probe owners
and their nested iterator, and the real M226 JAR. The observer verified
the loaded origins under `-Xverify:all --limit-modules java.base`. The
same run then invoked all three inherited slots and received three
`AbstractMethodError`s. This probe establishes the storage convention
and identifies the missing dispatch edges. M227 remains open.

### Public JVM obligations

JDK 25 javac, using the actual M226 JAR as its only dependency, exited 1
for both source compilations. The first pass rejected the planned owners
for the first two missing methods shown below. Adding a first getter in
the second compile exposed the third missing method. An isolated execution
confirmed these exact erased descriptors.

| Receiver | Required JVM method | Preserved implementation |
| --- | --- | --- |
| `Array` as `List` | `getRest()Lceylon/language/List;` | Native lines 2747–2751 and 2774–2777 delegate to `List$impl`. The selected String JAR lacks it. The earlier Float profile already projects the checked live `List.Sublist` path. |
| `ArraySequence` as `Sequence` | `getFirst()Ljava/lang/Object;` | Its original refinement reads `array.first` and checks whether Element admits null. |
| `ArraySequence` as `Sequential` | `getRest()Lceylon/language/Sequential;` | `Sequence.ceylon:87–90` returns Empty or constructs `Subsequence(1,lastIndex)`. The view retains the original outer sequence, has its own first, size, indexing, rest and iterator, and traverses via the checked take/skip expression. |

The existing M67 lowering compiled these tail bodies into application-local
owners. A fresh ordinary Ceylon compile of `Array(values).sequence()` for
`{Integer?*}` against M226 printed `3, 1, -1, 3` (the caller prints −1 for
null). Its output directory contained `Program$$array` and
`Program$$arraySequence`. A selected mixed runtime needs its own source-backed
tail implementation for separately compiled clients.
[M67 owner and traversal evidence](milestone-67-subsequence-tails.md)

### Reproduction

Run from the project root with the staged compiler and M226 source export.
The investigation directory holds the source generator, frontend visitor,
Java observer, Ceylon witness, exact generated candidate sources, compiler
diagnostics, and loader output. The first two javac failures inside the
Python probe and the three caught dispatch errors are its expected results.

~~~powershell
$probe = 'build/m227/investigation'
$runtime = 'build/m226/repro/first-output/string.jar'
java -cp 'cli/build/parser/lib/*' "$probe/Checked.java" build/m226/repro/first-export
python "$probe/candidate.py"
javap -cp $runtime ceylon.language.List ceylon.language.Sequential ceylon.language.Sequence ceylon.language.Iterable
java -cp 'cli/build/parser/lib/*' cli/compile.java --out "$probe/app" --entry run --language-runtime $runtime "$probe/app.ceylon"
java -Xverify:all --limit-modules java.base -cp "$probe/app/classes;$runtime" org.eclipse.ceylon.fenix.generated.Program
~~~

### Decision

1. **Stage the required work.** First link bounded nullable native Array
   storage and its existing List tail projection into the selected runtime.
   A following increment can link the checked sequence first and tail
   implementations, including the nested view and its traversal, then
   complete the snapshot. Keep the original `Iterable.sequence()` default
   behind that checkpoint. Each increment can compile and relocate an
   observer for its public contracts.
2. **Expand M227 in place.** Include both tails, the nullable first
   assertion and their required iterator paths before publishing the
   snapshot. This keeps the batch numbering and increases the code and
   behavioral coverage in one review.
3. **Defer this collection path.** Retain the known storage convention
   and revisit the snapshot when the selected runtime has the view bodies.
   The dependent M228 default would also wait.

The staged route keeps the native storage proof independently reviewable
and gives the sequence view its own linkage and timing evidence. The
investigation changed documentation only. Production implementation,
completion validation and independent implementation review are pending.

## 2026-11-26 approved staging

The user selected the staged route. M227 links the nullable native Array
constructor, storage and live List tail. M228 links the checked ArraySequence
first and tail, nested view and traversal, and native Array snapshot. M229
links the original Iterable.sequence() default. Each milestone receives
independent review and a local closure commit. The probe above records the
M226 baseline. [M227 contract](../../specs/r4-selected-nullable-array.md) ·
[Implementation handoff](../../specs/r4-selected-nullable-array-handoff.md)
