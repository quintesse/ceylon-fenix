# M224 — Compile the selected JVM Contextual class and its resource

Approved in the R4.2 batch. The implementation baseline is closed M223 at `42726484bce1390bf5cb32e17daf758a39b961f5`. The input is the same explicit local export at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. Produce a mixed runtime containing the original JVM implementation of `ceylon.language::Contextual` and its nested `Using`, callable through the original `Obtainable` slots from a separately compiled Java program. [Approved batch](../PLAN.md#approved-r42-batch--m223m225)

## Selection and lowering

Use one successful trusted frontend check of the export. Emit the checked JVM owner at line 69, `get` at 77, its nested `Using` at 88, `obtain` at 92 and `release` at 101. Their native headers are at 54, 58, 61, 63 and 64 respectively. The selected outer `Element` parameter, outer `threadLocal` field, inner `newValue` constructor input and mutable `previous` field belong to those same checked owners. Use the two distinct narrowed declarations for `newValue` within `obtain` and the narrowed `null` declaration within `get`. The assertion carries the source description `not properly initialized`. [Unchanged source](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Contextual.ceylon)

Bind Java constructors and instance calls by resolved declaration and receiver, retaining the `Element` substitution. The source has the following seven uses of members declared by `java.lang.ThreadLocal` in `java.base`.

| Line | JVM member | Use |
| --- | --- | --- |
| 75 | `<init>()V` | Initialize a separate `ThreadLocal<Element>` for each Contextual instance. |
| 78, 93 | `get()Ljava/lang/Object;` | Read the current thread's binding once per executed occurrence. |
| 95, 97, 103 | `set(Ljava/lang/Object;)V` | Install a factory result, install a direct value, or restore the prior binding. |
| 105 | `remove()V` | Remove the current thread's binding when the saved value is null. |

Generate the shared `ceylon.language.Contextual` and `ceylon.language.Contextual$Using` owners, with each resource bound to its creating Contextual. Generate `ceylon.language.Obtainable` with `obtain()V` and `release(Ljava/lang/Throwable;)V` and its parent `ceylon.language.Usable` from their checked Ceylon declarations. Link the actual refinements to their original formal slots. The source saves one previous value per Using instance. Nested scopes use separate resources. The same resource supports successive lifetimes.

## Closed descriptor applications

Keep the Ceylon declaration and implementation byte-for-byte original. Exercise three closed applications in this build: `Contextual<Integer>`, `Contextual<Integer?>` and `Contextual<Integer()>`. The enclosing instance retains the element descriptor. A missing or null binding returns null when `Element` admits null and throws `ceylon.language.AssertionError` with the source description otherwise.

For `is Element() newValue`, use the existing reified native fixed-arity callable representation. Its descriptor records the return type and the argument tuple. A supported factory accepts zero arguments and returns a subtype of the actual `Element`. Invoke the original native `Callable.$call$()` exactly once during a successful factory obtain. For these applications the return relation includes identity, `Integer <: Integer?` and `Null <: Integer?`. A callback with type `Integer()` is itself a direct value for `Contextual<Integer()>`. A callback returning such a callback is a factory for that same context. Distinguish them before invocation, including when a Java variable or resource field has erased the static type. Document the descriptor boundary and reject unsupported element descriptors or unclassifiable callable shapes at the bounded Java linkage boundary. General reified subtyping, defaulted and variadic callables, and ordinary Ceylon application lowering are later work.

## Product and acceptance

Provide a documented mixed-builder invocation taking an explicit export and fresh destination. Build the selected Contextual and protocol owners from checked trees, and compile their support from source with the isolated JDK compiler. Native Callable and its existing AbstractCallable projection, boxed Integer, Null, Empty, descriptors and the bounded Ceylon assertion class already exist. The historical fixed-unary callable slice supplies these dependencies. Preserve the selection-driven leaf bindings and existing historical products. Publish the runtime and deterministic selection report together using M223's refusal and publication semantics. The report must identify the selected Contextual bodies, field and type contributions, protocol declarations and seven emitted platform uses, and distinguish support or omitted branches from emitted bodies. Bind these records to the resulting JAR digest, entries and code mappings.

Compile a Java observer separately against the published JAR. Relocate the runtime and observer and launch a fresh JVM with verification enabled, an explicit classpath and only `java.base`. Verify the defining origins of Contextual, Using, both resource interfaces, Callable, AbstractCallable, the assertion and descriptor. Check the following observable results in one launch.

1. For `Contextual<Integer>`, an initial read raises the Ceylon assertion and its message contains `not properly initialized`. Enter an outer resource holding boxed 11, then a distinct inner holding boxed 22. Observe 11, 22, 11, followed by the assertion after releasing the outer resource. A second Contextual has independent state. Confirm the no-previous-value bytecode calls `ThreadLocal.remove()`.
2. Construct a reusable resource with a counted `Integer()` factory. Construction calls it zero times. Two successive obtains each call it once, returning 1 and 2 respectively. Multiple gets in one lifetime return the installed value without another invocation.
3. For `Contextual<Integer?>`, get returns null before first use and after cleanup. With an outer 11, a resource containing direct null installs null and restores 11. A factory declared to return Integer installs its result through the covariant branch. A factory declared to return `Integer?` can return null. A factory declared to return Null can likewise install null.
4. For `Contextual<Integer()>`, install the same counted nullary Integer callback directly and check Java reference identity and zero invocations on that obtain. A distinct nullary factory returning that callback runs once and installs the callback itself. Reading the context invokes neither callback.
5. Inside an outer binding, a factory throwing a sentinel fails its obtain before installation. Verify identical exception and preserved outer value. In a separate successful inner binding, throw a sentinel in the protected body, pass the same failure to `Obtainable.release` through normal resource unwinding in the observer and verify the outer value is restored. Exercise normal release with null as well.
6. While the creating thread has 11 bound, a second thread using the same Contextual initially sees the assertion, can bind and release 22 with its own Using, and sees the assertion afterward. The first thread retains 11 throughout. Propagate worker failures to the observer and use bounded synchronization.
7. Reject an unsupported element descriptor and an unclassifiable Java callable with deterministic failure before either can change an active binding. Verify a changed Contextual or supporting pinned source is refused before publication. Preserve an existing output on refusal.

Update implemented usage, the milestone history, feedback history and the affected R4 progress row. Compare the clean completion run with M223's accepted 568.3972248 seconds. [Development feedback](../docs/usage/development-feedback.md#runtime-growth-review) · [Implementor handoff](r4-selected-contextual-handoff.md)
