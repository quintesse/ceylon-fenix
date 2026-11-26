# M225 — Link native String.containsEvery to the selected Category default

The user approved `String.containsEvery` as the replacement for the proposed `String.split` route. The implementation baseline is closed M224 at `ffc220abf1581f61da856bc1572f44be682fb82d`. A separately compiled Ceylon application will call the public inherited method on a String, exercise the original Ceylon loop and observe its Boolean result. M188 already linked a native String prefix method to the List companion. M225 adds a runtime-owned Category implementation driven by the verified source selection and a call back into native String membership. [M188 linkage](../docs/history/milestone-188-packaged-text-list.md) · [M224 contract](r4-selected-contextual.md)

## Source and JVM linkage

Use the explicit local source export pinned at `060c4faecbcf0f334565832354683b4bb1d31e2c`. The following paths are relative to that export.

| Source | Required contribution |
| --- | --- |
| `language/src/ceylon/language/Category.ceylon` | The common interface at line 60 declares contravariant `Element` with an Object bound. Line 82 declares formal `contains(Element)`. Lines 88–97 implement `containsEvery({Element*})` with a for/else loop. Bind the argument, loop variable, formal call, negation and both returns from this checked body. |
| `language/src/ceylon/language/String.ceylon` | The checked String satisfies the inherited `Category<Object>` application. Its native `contains(Object)` refinement at line 541 links the callback to String's implementation. Resolve `containsEvery` as the inherited Category declaration on the checked receiver. |
| `language/runtime/ceylon/language/String.java` | Retain the String scalar bridge at lines 1268–1273, companion accessor at 3340–3343 and boxed delegation at 3350–3353. The existing boxed and scalar membership methods at 1195–1212 handle Character, boxed String substrings and other Objects. Record any internal ABI adaptation in the native extraction. |

Compile the native String methods against the generated Category protocol and companion. The outer call boxes a scalar String when required. The companion opens the supplied iterable's iterator once, reads until the library-owned Finished sentinel, invokes the receiver's virtual `contains` once per visited item and returns false at the first failure. Exhaustion returns true, including for an empty input. A stateless companion may carry just the receiver if its generated ABI has no use for a reified Object parameter.

The public Ceylon witness needs an exact String receiver and a String operand traversed as its original Character iterable. The underlying protocol uses the verified runtime `Iterable.iterator`, `Iterator.next`, Character box and Finished identity. The existing Ceylon declaration retains its full `{Object*}` parameter type. Wider application-side iterable transport, unrelated Category members and full library closure remain future work. [Original Category source](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Category.ceylon) · [Pinned native String source](../jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/ceylon/language/String.java)

## Witness and artifact acceptance

Build the mixed runtime through the explicit-export builder and compile an ordinary Ceylon application separately through the staged compiler with that artifact as its explicit `--language-runtime`. A minimal application has the following output in order, `true`, `false`, `true`, `false`.

~~~ceylon
shared void run() {
    print("A🚀BC".containsEvery("🚀A"));
    print("A🚀BC".containsEvery("CZ"));
    print("A🚀BC".containsEvery(""));
    print("".containsEvery("A"));
}
~~~

Launch with full JVM verification, explicit local paths and a relocated runtime. Inspect the emitted calls and defining code sources, including the actual Category implementation, native String and the independently built application. The runtime must supply a single owner for each language class used by the call. Show the native invocation of the generated companion and the companion's virtual call back through Category. Extend the same linkage case with a counted or guarded iterable at the JVM boundary. A boxed substring must exercise String membership; a missing item followed by a cursor read that throws must return false before that read. Use the canonical empty or Finished owner to verify exhaustion.

Use the checked tree, refined declarations and counterpart bytes from the explicit export that supplied this build. Continue publishing the runtime and deterministic selection report together. Tie the interface, formal, common default, inherited call edge and selected native members to the resulting class entries or bindings. Reconcile pinned inputs, generated owners, native adaptations and retained dependency owners in the existing provenance and entry indexes. Preserve M224's accepted selection contributions. Reject a modified pinned input before publication and use existing linkage verification to protect callers from missing or altered bindings. Keep the R4.2, whole-inventory and complete-replay gates open. [Implementation handoff](r4-selected-string-contains-every-handoff.md)

## String.split after R6

Preserve both pinned tokenizers during R0–R6 and defer the public `String.split` linkage. The original native Java calls `org.eclipse.ceylon.compiler.java.language.StringTokens` and passes `!discardSeparators` to its `keepSeparators` parameter. The selected JVM Ceylon class receives `discardSeparators` directly. The Java helper calls `token(start, false)` for a regular token at line 120. The corresponding JVM Ceylon branch calls `token(start, true)` at line 236, skipping the count increment and setting `lastTokenWasSeparator`. The Java path yielded `["abc"]` for a default split of `"abc"`. A scratch translation of the pinned JVM body yielded `["abc", ""]`.

After R6, reconcile the JVM regular-token flag and constructor polarity against the documented public behavior. Preserve the true separator branch at line 223. Cover plain input, Unicode, leading/trailing and repeated separators, keeping/discarding, grouping, the positive-limit remainder, empty input and nonpositive limits through the Singleton branch, lazy callback order and repeated Finished. The JS body has the same regular-token argument at line 131 and requires separate verification before any cross-backend claim. [Pinned Ceylon tokenizer](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/StringTokens.ceylon)
