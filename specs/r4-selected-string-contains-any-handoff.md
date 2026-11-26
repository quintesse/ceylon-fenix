# M226 implementation handoff

Use the M225 baseline `c79bfb5ba6f7bb8e9aa703ca9f2ce2d0b37571a0` and the approved M226 contract. One existing mixed build, one Ceylon compilation, one Java compilation and one relocated launch can demonstrate both method paths. [Contract](r4-selected-string-contains-any.md) · [M225 closure](../docs/history/milestone-225-selected-string-contains-every.md#2026-11-26-closure-and-batch-reassessment)

## Executed baseline probe

On 2026-11-26 the staged compiler at M225 compiled the following one-line input against its published selected String JAR.

~~~ceylon
shared void run() { print("A".containsAny("ZA")); }
~~~

~~~powershell
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/m226/investigation/app --entry run --language-runtime build/m225/repro/first-output/string.jar build/m226/investigation/any.ceylon
javap -classpath build/m225/repro/first-output/string.jar 'ceylon.language.Category$impl'
~~~

Compilation exited 1 with `Unsupported JVM scalar type: {Object*}` at 1:27. Disassembly showed one receiver constructor and the sole `containsEvery(Iterable)` companion method. Source inspection identified the positive predicate in the original `containsAny` loop and its two native bridge ranges. M225 already supplies the Category formal, native membership, iterable protocol, boxed String and canonical Finished.

## Implementation checkpoints

1. Extend `CategoryRuntimeProduct` to project each checked method onto the shared interface and companion. Reuse the existing member/parameter/variable identity checks and derive the condition polarity and branch values from each AST. Resolve each inherited slot against the same checked String, retain the selected native refinement, and use each invocation's actual line for its callback record. Update pre-publication method lookup for both methods. [Category projection](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/CategoryRuntimeProduct.java)
2. Extend `StringRuntimeProduct.categoryMembers` with the exact native scalar and instance ranges. Keep M225's receiver-only companion accessor and shared membership methods. Update selected-runtime omission records and fingerprints after inspecting actual product changes. Retain the established builder entry point and product names. [Native extraction](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/StringRuntimeProduct.java) · [Runtime verification](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LanguageRuntime.java)
3. Extend exact checked-member recognition and scalar lowering to both slots under the selected runtime capability. Reuse the one-operand boxing, virtual resolution, evaluation order and located rejection. Avoid a new mode for this additional method. [String call recognition](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LinkedString.java) · [JVM lowering](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java)
4. Extend `linksNativeStringToSelectedCategoryAndRelocatedCallers`, its Ceylon fixture and `CategoryObserver.Guarded`. Check both branches' report rows, exact output, origin checks, callback opcode and separate method descriptors in the existing run. Reuse the tampered companion and changed native-pin checks. Cover the new method's bounded operand failure with the in-process CLI. Compare repeated product and report bytes from explicit exports outside the timed suite as needed. [CLI linkage case](../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java) · [Java observer](../cli/src/test/resources/programs/language-slice/CategoryObserver.java)

## Validation and review

Run the affected CLI linkage case during edits. Freeze code, build inputs and fixtures, then time this command through exit on JDK 25.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Record the candidate input manifest, exact command, environment, wrapper seconds, last task, fresh totals, changed coverage and changed/unchanged case timing in the milestone and development feedback history. M225 supplies the preceding and batch-start clean baseline of 694 tests in 589.1847235 seconds. Use the clean-run XML for the existing linkage case's baseline. Investigate growth under the documented thresholds and the separate 630-second ceiling before independent review. Record exact source preservation, adaptation and artifact evidence. [Runtime growth review](../docs/usage/development-feedback.md#runtime-growth-review) · [M225 completion](../docs/history/development-feedback.md#2026-11-26-m225-fresh-clean-validation)
