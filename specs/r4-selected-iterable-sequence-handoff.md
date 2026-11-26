# M229 implementation handoff

## Investigation on the M228 product

The investigation ran against the M228 round-2 first export and `string.jar` (SHA-256 `5d6d2fb280d97c7273ee28bc3b12d7151bc2a2d35e7b7c3431896a114fc72c32`). The exported and bundled Iterable.ceylon both hash to `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`. The staged frontend checked 223 units. Its existing `VerifiedStreamUnit.verifySequence` passed on the explicit export's own method, type parameters, package and syntax. It verifies the applied constructors and operands, stored branch receiver, assertion's type and empty literal, asserted value identity and nonempty return. Expose or share this verification with the selected emitter. [Existing verifier](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedStreamUnit.java) · [Mixed-product integration](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SelectedSequenceRuntimeProduct.java)

The ordinary source-library command produced a `producer.Finite(boolean)` with public `iterator()`, `acquisitions()` and `pulls()`. The Ceylon source declares `satisfies Iterable<Integer?,Null>` and constructs a private cursor, which obtains its next index from a counter on the producer. The classfile implements the real `ceylon.language.Iterable<ceylon.language.Integer,ceylon.language.Null>`. It carries no element-descriptor accessor, and Java also boxes the nonnullable Integer view with this carrier. Supply the descriptor through a checked JVM convention. Inspecting Java generic arguments cannot recover element nullability. A probe-only Java rendering using explicit descriptors, actual M228 native Array and actual ArraySequence/Empty passed the strict JVM launch:

~~~text
false ceylon.language.empty_ opens=1 pulls=1
true ceylon.language.ArraySequence opens=1 pulls=4
~~~

M228 has no selected Iterable.sequence entry. A baseline attempt to compile a separate Ceylon Reader containing `input.sequence()` with `--library` produced the existing located diagnostic “Source libraries support direct calls to supplied members and print”. The approved mixed path can use a separately compiled Java observer and genuine Ceylon producer. The existing M49 ordinary application checks exercise source dispatch. The probe files below are local investigation artifacts. Its `Bounded` rendering exercised component compatibility only. The acceptance witness must invoke the actual shipped method. [M49 evidence](../docs/history/milestone-49-iterable-sequence.md) · [M228 product](../docs/history/milestone-228-selected-array-sequence.md#round-2-implementation-handoff)

~~~powershell
$probe = 'build/m229/investigation'
$runtime = 'build/m228/round-2-repro/first-output/string.jar'
java -cp 'cli/build/parser/lib/*' "$probe/Checked.java" build/m228/round-2-repro/first-export
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$probe/sources" --out "$probe/producer.jar" --language-runtime $runtime "$probe/sources/producer/Finite.ceylon"
javap -classpath "$probe/producer.jar" -p producer.Finite
$cp = "$probe/producer.jar;$runtime"
javac --release 25 -proc:none -classpath $cp -d $probe "$probe/Bounded.java"
java -Xverify:all --limit-modules java.base -cp "$probe;$cp" Bounded
~~~

## Implementation and verification

1. Bind the `Iterable.ceylon:294` method from the verified explicit source selection. Reuse the existing checked body validation on these declaration identities. Lower the original eager constructor, conditional and result arms. The existing native Array constructor performs the traversal and verifies supported storage. The existing ArraySequence constructor supplies its own nonempty assertion. [Native storage](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SelectedArrayRuntimeProduct.java) · [Body contract](r4-selected-iterable-sequence.md)
2. Limit the JVM binding to the inherited default body for the admitted application. A generated default-body entry with explicit descriptor operands is a viable bounded seam for the independent JVM caller. If publishing a virtual source-method slot, preserve actual reachable refinements and the public descriptors used by M228. Array already defines its own zero-argument snapshot. Empty.ceylon:56 and Sequence.ceylon:80 return the receiver, and Sequential.ceylon:37 also refines the base. A generic-looking dispatch path that silently evaluates the base body on those receivers would misrepresent the checked source. Keep ordinary application lowering and existing classpath behavior. [Published Iterable support](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/IterableMapRuntimeProduct.java)
3. Extend the established selected product's verification, selection/branch records, omission descriptions, fingerprints and source attribution. Distinguish the unchanged imported source from the JVM descriptor and return adaptations. Extend the existing CLI linkage family. Compile the small Ceylon producer once with the in-process CLI if practical, include its JAR when compiling the Java observer and in the same relocated run. Guard the receiver counts before and after replay. Inspect the caller and shipped method, including reuse of the same element descriptor in both constructor calls and passage of the freshly constructed Array to ArraySequence. [Shared CLI test](../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java) · [Existing Java observer](../cli/src/test/resources/programs/language-slice/NullableArrayObserver.java)
4. Run the affected linkage family and any modified shared verifier cases. Use distinct explicit source exports for reproducibility. Freeze the code, build and fixtures, and run the standard clean command once. Record hashes, test totals, timing, affected coverage, peer and unchanged cases and last task. Compare to M228 round 2 (568.860014 seconds, 694 tests, selected case 12.885 seconds) and M225 batch start (589.1847235 seconds, 694 tests, selected case 12.068 seconds). Investigate any runtime growth trigger and meet the independent 630-second ceiling. The reviewer can reuse matching frozen evidence. [Development feedback](../docs/usage/development-feedback.md#runtime-growth-review)

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~
