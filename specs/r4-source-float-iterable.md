# M200 source Iterable of Float

A separately compiled Ceylon source class can implement
`Iterable<Float,Null>`, supply a fresh source `Iterator<Float>` on each
call, and give a second Ceylon library the original Float payloads and
canonical Finished. The M199 runtime already supplies the required JVM
owners and method descriptors. [Approved scope](r4-float-witness-next-batch.md#m200--traverse-runtime-float-values-through-a-source-iterable) ·
[Investigation](../docs/history/milestone-200-source-float-iterable.md)

## Linked contract

- Resolve the language module's checked Iterable.iterator and Iterator.next
  declarations. For the exact source applications export
  `ceylon.language.Iterable<ceylon.language.Float,ceylon.language.Null>`
  and `ceylon.language.Iterator<ceylon.language.Float>`. The JVM iterator
  method returns the runtime Iterator; next returns Object for the checked
  `Float|Finished` union.
- Allow a closed source class to satisfy the exact Iterable and a separate
  closed source class to satisfy the exact Iterator. Check the refined
  iterator and next result types. Require the precise Float element, Null
  absence and existing runtime class on the admitted boundary. Preserve
  the Integer/nullable Integer paths, fixed-pair shapes and the existing
  Float Singleton behavior. Keep Float-specific admission separate from
  the Integer map receiver/callback conditions.
- A scalar Float payload entering the raw next slot uses the existing
  runtime Float factory. A guard that consumes it as a scalar can read
  its double value. A raw union forwarded across the boundary preserves the
  actual box or Finished. The payload and its nominal descriptor come from
  the explicit runtime. Source Iterable and Iterator implementations use
  their own artifact origins. Their published JVM interfaces do not
  require a reification accessor.

## Observable behavior

Compile the source producer and consumer independently against one verified
runtime. Traverse two distinct Float values through Ceylon's interface
calls, then observe Finished. Include a signed-zero input, a nonzero finite
input and repeated exhaustion. A separately compiled Java observer
interleaves two cursors from one producer, checks the runtime Float payload,
its descriptor, and identity of the exhausted values. Check an initially
empty stream and a cursor that delivers its first value and throws on the
second pull. Confirm that an exception propagates through the Ceylon consumer
at that pull. Inspect the public interface calls and ensure the producer
publishes the checked JVM generic signatures.

Reject optional Float stream elements or incompatible element applications
with a located diagnostic and preserve previously accepted output. Retain
existing regressions for standalone private Float cursors, Float Singleton
and protocols, nullable Integer, and the captured Iterable.map behavior.
General Array, List, Float map and aggregate linking belong to other work.

## Implementation and validation

`LinkedIterable.carrier` currently selects Integer and Integer? with Null
absence. `LinkedIterator` already has the checked Float result application.
`SourceLibrarySymbols` restricts source numeric cursor implementations to
Singleton transport and builds the projected Iterable signature using a
fixed Integer element. `ScalarLowering.linkedIterableTransport` admits only
Integer source cursor conversions. Extend the exact Float paths using the
admitted runtime Float and its boxed union. Leave standalone applications
on their established representation. Record the new boundary alongside
the runtime's existing Float collection omissions.

Reuse an existing Float source-library test's runtime build and independent
artifact setup where practical. Verify the unchanged runtime ABI, compare
the complete product inventory with M199 and account for any changed
metadata. Run the affected Float and nullable/captured-map cases, followed
by one timed clean offline completion on frozen inputs. Compare with M199
(528.5389336 seconds, 688 tests) and batch-start M197 (524.359 seconds,
688 tests). Record the critical path, expanded case and timing investigations
before independent review. [Development feedback](../docs/usage/development-feedback.md)
