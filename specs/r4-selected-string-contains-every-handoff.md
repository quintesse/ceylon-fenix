# M225 implementation handoff

**Approved scope.** Implement from closed M224 at `ffc220abf1581f61da856bc1572f44be682fb82d`, with 693 fresh tests in 560.9331601 seconds. M225 extends the explicit-export builder's source-driven build and publishes the new native-to-generated linkage. [Contract and application witness](r4-selected-string-contains-every.md)

## Preliminary evidence

At M222 revision `13a9d190e7fe60c354202197af7a3ce9db05cb68`, the full checker verified 257 source streams and 223 units. The isolated compilation used Temurin 25.0.4.1+1 and the M219 complete-Float runtime, SHA-256 `dea7377efb25db3efbe9307dc3f105caf126a4c7695b1d57363a93e31a8dcfb5`. This was a readily available ABI probe. Determine the String, Character and traversal support actually present in the M224 product before extending it.

| Input | SHA-256 |
| --- | --- |
| `language/src/ceylon/language/Category.ceylon` | `8d1795598b62bf331783648ae89a826656f51def8d6ea756707ed3bea6514878` |
| `language/src/ceylon/language/String.ceylon` | `4c695cf6a306b228a6bbebe6d29e2bf7eade61f80278aad6ecb2fa7eafa44208` |
| `language/runtime/ceylon/language/String.java` | `95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740` |

Appending the three retained String methods in the contract to the existing `StringRuntimeProduct.extract` projection gave five javac errors. The baseline lacks the Category companion and its interface slots, and the native companion constructor references `Object.$TypeDescriptor$`. A scratch projection bound the loop's formal call, early false and exhaustion true from the pinned Category body. With a receiver-only companion, explicit Category implementation on String and the baseline's real iterator, Character boxes and Finished, isolated javac and `java -Xverify:all` passed. Empty input, Unicode membership and boxed substring membership returned true. A missing Character and a missing item followed by a forbidden read returned false. `javap -c` showed the native call into the companion and the companion's interface dispatch back to `contains`. A separately invoked *unmodified* staged Ceylon compiler rejected the public source witness at its first call with `Unsupported JVM scalar type: {Object*}`. No production Category implementation was exercised by this probe.

On M224, `--selected-contextual` supplies Character, Iterator and Finished, while the historical `--string` product supplies native String, Iterable and List support. The three retained call-edge members still need the projected Category interface and companion. An isolated compilation against the M224 String support JAR and the scratch Category projection passed with only the recorded receiver-only ABI adaptations. The bytecode and guarded observer passed. The unmodified M224 compiler continued to reject the Ceylon caller. The exact re-probe is in `build/m225/baseline.py`, with logs under `build/m225/baseline/`.

The first investigation is in ignored `build/m225-preliminary/`. From the repository root, the following commands repeat its saved positive and negative controls with the frozen JARs. The final command is expected to exit 1 with the baseline diagnostic.

~~~powershell
$probe = 'build/m225-preliminary'
$alt = "$probe/alternatives"
python "$alt/probe.py"
$classes = "$alt/category-after/classes"
$cp = "$classes;$probe/baseline.jar"
javac --release 25 -proc:none -cp "$cp" -d "$classes" "$alt/CategoryCases.java"
java -Xverify:all -cp "$cp" CategoryCases
javap -cp "$cp" -c ceylon.language.String 'ceylon.language.Category$impl'
java -cp "$probe/lib/*" cli/compile.java --entry run --language-runtime "$probe/baseline.jar" --out "$alt/category-client" "$alt/category-client.ceylon"
~~~

The saved files `alternatives/category-before.txt`, `alternatives/CategoryCases.txt`, `alternatives/category-bytecode.txt` and `alternatives/category-client.txt` hold the respective outputs. To repeat the product test on a fresh checkout, publish the selected runtime from a local pinned export, compile the four-observation witness in the contract as an ordinary client using the documented staged CLI, then run the emitted application with only its output and the relocated runtime. Include exact post-M224 commands and results in the M225 history.

## Implementation checkpoints

1. Extend `VerifiedLanguageSourceSet` at the existing checked-result handoff. Select the common Category interface, formal `contains`, default `containsEvery` and the real declaration and receiver of the callback. Verify that `elements` is the selected parameter, the predicate's argument is the selected loop variable and that the for/else returns the original Boolean cases. Resolve String's refinement against that formal. The Ceylon default has common/CEYLON selection and no JVM-over-header pair. String's native bytes are paired with the checked String unit in the export manifest. Carry the verified native bytes or revalidate the digest on the bytes actually consumed so a file cannot change between check and emission. [Selection frontend](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageSourceSet.java)
2. Generate the bounded Category protocol and companion from these selected dependencies. Reuse the existing checked traversal and boxed membership representations. Lower each virtual callback on the actual receiver and consume the iterator in order. Keep the original Ceylon source byte-identical. The existing source-shaped loop in StringBuilder's `containsAny` and M188's native List companion are implementation references. [StringBuilder traversal](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/StringBuilderRuntimeProduct.java) · [Existing text linkage](../docs/history/milestone-188-packaged-text-list.md)
3. Reuse the native String projection, runtime-owned boxed Character, `Iterable`, `Iterator` and canonical Finished from the library build as needed. Apply the selected behavior only to the appropriate runtime artifact. Use the pinned native String ranges, including its existing Character/String checks, and document the precise declaration or metadata adaptations. Extend `LanguageLibraryBuilder`, the normal runtime verifier and the deterministic source selection report at their existing seams. Include generated Category entries and the real native binding; preserve support and omissions accurately for earlier products. Report this body only after isolated compilation and verification produce the corresponding artifact. [Native source projection](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/StringRuntimeProduct.java) · [Builder](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LanguageLibraryBuilder.java) · [Runtime verifier](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LanguageRuntime.java)
4. In the checked String lowering, recognize the inherited declaration and require the verified runtime capability. Evaluate the String receiver and operand in Ceylon order, once each. Transport the String operand as the runtime's Character iterable. Keep the ordinary public argument checks for source types and the existing located failure behavior for unsupported inputs. A compiler-side String search would bypass the new linkage. [String lowering](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LinkedString.java)
5. Extend an existing native-String or selected-runtime linkage family. Share the successful frontend pass, build and packaged launch across examples. Compile the Ceylon caller separately against the published runtime, using ordinary application admission. Verify the observed output, origins and call targets. At the JVM boundary use a guarded cursor for exact exhaustion/early exit and include a boxed substring to exercise the same virtual String callback. Reuse the established pin/refusal and protected-output checks. Keep optional investigation tooling out of the compiler distribution. [CLI linkage tests](../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java)

## Validation and review

Use the affected checker, builder and CLI cases for focused feedback. After freezing production, build and fixture inputs run one timed clean offline completion from the project root.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Record wrapper time through exit, JDK, exact input manifest, all fresh test totals, coverage change, last task and case-time comparisons in the milestone and feedback records. Use the accepted M224 timings for immediate comparison and M222 for the batch start, recording the command difference. M223's accepted clean run was 568.3972248 seconds. Apply the wrapper and case growth review and the under-630-second completion limit. Review must distinguish the Ceylon client's output from the bytecode, owner and checked-body evidence proving the linkage. The split discrepancy and its post-R6 follow-up are recorded in the contract and require no production change for M225. [Development validation and runtime growth](../docs/usage/development-feedback.md#runtime-growth-review) · [M223 timing](../docs/history/milestone-223-selected-jvm-leaves.md)
