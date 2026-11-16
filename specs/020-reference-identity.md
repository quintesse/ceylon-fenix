# M20 — execute the original `identical` on source objects

**Accepted for implementation, 2026-11-16.** Baseline `63b260e`. The [milestone record](../docs/history/milestone-20-reference-identity.md) contains the compiler probes, source-byte comparison and approval. [Implementor handoff](020-reference-identity-implementation-handoff.md)

## Approved outcome and acceptance example

~~~ceylon
class Ticket(String label) {}
class Stamp() {}
Ticket mark(String label, Ticket ticket) {
    print(label);
    return ticket;
}
shared void run() {
    value first = Ticket("A");
    print(identical(mark("left", first), mark("right", first)));
    print(identical(first, Ticket("A")));
    print(identical(first, Stamp()));
}
~~~

Expected stdout is `left\nright\ntrue\nfalse\nfalse\n`, with exit 0 and empty stderr. Today the caller typechecks, then JVM compilation stops at the first call on the unsupported `Identifiable` type. The bootstrap already checks the entire 863-byte `identical.ceylon`. Its sole shared method has two genuine `Identifiable` parameters and compares them on line 20. Its `see (function identityHash)` resolves in descriptive metadata. Evaluating the body needs neither hashing nor a native function call.

The proposed gain is **one additional original body and one additional complete unchanged file**, bringing both totals to four within their admitted domains. M19 widened the domain of three existing bodies. This is standalone, source-linked application execution in the private JVM layout.

## Strongest competing complete file — `Finished.ceylon`

~~~ceylon
Finished end() => finished;
shared void run() { print(end().string); }
~~~

Expected stdout is `finished\n`. The caller typechecks today, but the backend rejects the result type and property read. The full file would also require separate callers to receive the **same instance**. Its abstract enumerated base names the object as its sole case. The object has both a value and an anonymous subclass, and its getter refines `Object.string`. The current trust handle binds one method, the emitter produces final classes and interfaces, and no application owner initializes a top-level singleton. Genuine execution needs all three changes and an initialization lifetime decision. It would put the sentinel in place for iterators. The formal `Iterator.next()` still returns `Element|Finished` and needs union representation, narrowing and an element-domain decision before even a supplied iterator can use it. [M19 candidate analysis](../docs/history/milestone-19-string-transport.md#191-investigation-and-proposed-scope-2026-11-15)

## Smaller alternative — select one body from a multi-declaration file

~~~ceylon
shared void run() { print(identity<String>("A")); }
~~~

Expected stdout is `A\n`. The baseline checks it and then rejects the read of the unselected function. M19 can already carry this argument and result. Selecting the checked `identity` declaration from intact `functions.ceylon` would unlock per-declaration selection while its sibling `noop(Anything*)` remains semantic-only. It buys **one body and zero complete files**. Whole-file execution also requires evaluated and packed variadic arguments, even for the empty `noop` block. For this milestone, `identical` offers a new user operation and keeps the sole-method trust rule.

## Implementation and validation

1. **Implement the common language operation.** Admit checked `===` on existing concrete source-class references and on exact `ceylon.language::Identifiable` parameters of direct, non-generic, single-list top-level functions. Permit an admitted instance or an already proven parameter to flow into such a required parameter. Check the fresh declaration, frontend subtyping and the actual non-null carrier. Represent those parameters privately as `java.lang.Object` with a distinct logical Identifiable type in the compiler. Lower to JVM reference comparison with left-to-right, once-only evaluation. The supplied `Boolean same(Identifiable x, Identifiable y) => x === y;` checkpoint must print `true` for an alias and `false` for a fresh instance. Preserve the frontend error for direct `Ticket() === Stamp()`. The library call on those arguments is legal.
2. **Select and execute the whole original.** Add the verified parser-byte pin from the planning record. On both checker routes bind the sole shared method and its parameters to their invocation's models. Extend the owning declaration's metadata rule for its docs, `shared`, `tagged("Comparisons")` and the checked `see` target. Keep the existing predicates' permissions local to their sites. Select by resolved use or named import, including aliases. Lower the intact specifier through the same operation as user code. Follow the generated caller into the single mapped method at `identical.ceylon:20` and verify reference comparison there. A same-named user function, an unused original, and a changed parser input must stay distinguishable.
3. **Extend the integrated suite.** The reference-object family (`ReferenceObjectCompilerTest`) owns operator behavior, including the user-defined checkpoint. Extend the existing original-function selection and bootstrap tests for the fourth pin, preserving predicate-specific assertions. Contrast the checker-invalid String and disjoint direct operator with checker-valid `identical(true, true)`, which must receive a located backend rejection before emission because Boolean uses a primitive carrier. Carry the acceptance calls into the existing CLI class-directory/JAR fixture alongside its M19 trace so one compilation and both real launches cover them. Require the standalone `java.base` dependency check.

**Budget.** Use focused cases during edits. Combine compatible successes and reuse existing compiler invocations for provenance and emission assertions. The reviewed 305-test run took 523.332 s, leaving 76.668 s. Measure the actual delta on frozen inputs with the single applicable completion command from the development workflow, including CLI and packaged runs. Record environment, elapsed time, exit, totals and coverage changes in [feedback history](../docs/history/development-feedback.md). Completion requires under 600 s. Apply the [clean offline regeneration rule](../docs/usage/development-feedback.md) for affected production outputs.

**Decision recorded.** The user approved the fourth whole file on already executable concrete source instances, with the same bounded identity operation available to user code and `java.lang.Object` as the private carrier for a checked Identifiable parameter. Wider `Identifiable` storage, callable/generic positions, Boolean identity, value equality, runtime type tests, native ABI and cross-application singleton ownership remain open. Preserve the public library signature and original source bytes.
