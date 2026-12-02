# Bootstrap M23 — compile the original map implementations into the Fenix-built runtime

**Started 2026-12-02 from M22 commit `088a5871`.** M22 compiles calls to the selected runtime's map slot. M23 concerns the code behind that slot. Its first deliverable is the Fenix-built default and the Singleton and Empty refinements emitted from the checked Ceylon bodies.

## Implementation handoff

| Checked declaration | Original expression | Required JVM behavior |
| --- | --- | --- |
| Iterable.map | `{ for (elem in this) collecting(elem) }` | Capture the receiver and callback. Produce independent cursors. Acquire the source iterator when a mapped cursor is requested, deliver null as data, and stop on canonical Finished. Carry the applied Result and Absent descriptors. |
| Singleton.map | `Singleton(collecting(element))` | Read the element, invoke the callback exactly once during the call, and construct the covariant result using its descriptor. Emit the public Iterable bridge in modes exposing that interface. |
| Empty.map | `this` | Return the original Empty instance without invoking the callback. |

Start at `CheckedProducerSyntax.from`, which retains the checked generator, iterator, optional guard and terminal expression. Trace the existing private path from `ScalarLowering.comprehension` through `ScalarIr.Producer` to `JavaEmitter.producer`, together with the existing public cursor path in `CheckedPredicateBody`. Reuse the checked generator and expression lowering for a yield whose type differs from the input. Supply the selected runtime's iterator, erased Callable slot and reified descriptors through bindings. Lower the Singleton and Empty specifiers as checked reads, invocation, construction and receiver return. Derive virtual dispatch and covariant bridge requirements from the refined declaration and selected owner.

Delete the body emitters in `IterableMapRuntimeProduct`, `SingletonMapRuntimeProduct` and the map-specific part of `EmptySequenceRuntimeProduct` as their callers migrate. Trace the remaining metadata writers, provenance checks, companions and native forwards before removing either product class. Keep the existing authenticated runtime inventory and explain any surviving owner-specific wiring by its concrete build-mode caller.

## Supported runtime modes

The `--singleton-map` runtime must build the eager operation before a public Iterable owner exists. The `--iterable-map` runtime adds the default and Singleton bridge. Empty acquires its public Iterable interface later, in the `--string` family. Float nonempty profiles also supply the receiver's absence descriptor. Registered mixed runtimes require the receiver-explicit entry point for native forwarding. Preserve each exposed surface and its existing classfile authentication.

### Baseline inspection and constraints

JDK classfile and archive inspection of the existing M183, M184 and M186 probe JARs found `BaseIterator` in all three and `BaseIterable` in none. The public mapped view can implement the selected Iterable and ReifiedType interfaces. Its cursor can extend BaseIterator. The public cursor latches exhaustion; subsequent pulls must return Finished without pulling the source again. A callback failure must propagate the original exception and permit a later pull to resume.

Empty's physical return is Iterable. Preserve the erased adaptation for returning the same Empty object. Singleton alone needs the covariant bridge. In the registered build, `IterableCompanionProduct.moveBody` currently recognizes an exact Java method header, and the sequence and loop products splice at the generated mapped class. Migrate those callers to the emitted binding or preserve their verified owner and ABI. Resolve each checked refinement in its own typechecker graph; the registered Iterable and bundled Singleton/Empty models may come from different graphs.

## Completion evidence

Extend the existing packaged map family, including the M22 one-caller fixture. Verify eager Singleton dispatch, lazy source dispatch, independent cursors, nullable callback delivery, Finished identity, Empty identity and a throwing callback at its original evaluation point. Inspect the result/absence descriptors, the Singleton bridge and the native forward. Include evidence that changing a checked terminal expression changes the generated behavior, using an isolated checked fixture while retaining pinned production inputs. One distinguishing yield is `second(first(item))`, with an observable trace from each callback. Existing SingletonMapObserver, StringObserver and FloatSingletonObserver cover failure and resumption, Empty identity, and chained Nothing versus Null absence descriptors.

Run affected cases during edits. Freeze inputs, run the sibling-free clean offline suite from the development guide, compare with M22's 617.487-second baseline, and record independent review. The language source files, public API and supported build modes are preserved throughout.
