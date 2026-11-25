# M201 original Float sum and product

Publish `Float.sum({Float*})` and `Float.product({Float*})` on the
existing runtime Float class. Lower their checked Ceylon bodies from the
pinned Float.ceylon. A separately compiled Ceylon caller can aggregate
an Empty, a Float Singleton or an exact M200 source Float Iterable through
the same published methods. [Approved scope](r4-float-witness-next-batch.md#m201--link-original-float-sum-and-product-bodies) ·
[ABI and body probe](../docs/history/milestone-201-linked-float-aggregates.md)

## Checked selection and same-owner publication

Select the two direct shared static function declarations by fresh model
identity from the verified native Float class. Both functions have Ceylon
bodies and a single required `Iterable<Float,Null>` parameter. Follow
the checked syntax and bindings for the initial Float literal, the mutable
Float accumulator, the loop's immutable Float variable, the compound
assignment and the return. Preserve original source attribution at
Float.ceylon lines 68–74 and 86–92. The original Ceylon unit stays intact.

Stage the generated members on the existing boxed Float owner before the
runtime javac invocation. Each is public static and has JVM descriptor
`(Lceylon/language/Iterable;)D`. The upstream Java generic parameter
`Iterable<? extends Float, ? extends java.lang.Object>` accepts both
M200's source producer and the Float Singleton. Keep the verified binding,
entry fingerprints, source provenance and omissions aligned with the
selected source implementation.

Acquire the public iterator once, call the original erased next slot once
per pull, and compare the result with the canonical Finished. For each Float
payload accumulate its binary64 value in encounter order using the checked
operation. Sum starts with positive zero and product starts with one.
Preserve abrupt completion and consume all elements in the regular case,
including after a NaN. Retain the native Float protocol methods, its
previously selected static helpers, and existing standalone scalar callers.

## Ceylon calls and input representations

Bind a direct call to the selected Float static declaration on a verified
runtime that supplies its published slot. Emit the Float owner and public
descriptor at the call site. A matching spelling on another class or
function cannot select this runtime binding. Evaluate the argument once.

Use the existing Empty, Singleton<Float> and Iterable<Float,Null> runtime
objects. The canonical Empty exposes a Java Void element, Singleton uses
Void for absence, and the exact M200 source Iterable uses runtime Null.
The Ceylon model proves Empty's bottom element is admissible. Confine any
Java generic conversion for that input to the checked Empty boundary and
preserve its identity and iterator. Exclude projected or optional Float
elements and private or incompatible JVM representations from the public
call. Reuse the established boundary on the standalone packaged entry when
its argument is a known public input.

## Execution and review

- Use a separate Ceylon consumer to call both static methods with the
  runtime Empty, a runtime Float Singleton and M200's compiled source
  producer. Inspect the call sites, runtime class origin and the loop's
  interface dispatch, sentinel test, arithmetic and result.
- Check Empty's positive-zero sum and unit product. Check negative-zero
  Singleton and source-stream result bits. Cover NaN, encounter order
  with addition and multiplication vectors whose reordered results
  differ, and a throwing pull. Confirm the first exception propagates
  and later pulls are skipped. Preserve M200's box and cursor identity
  and existing numeric witnesses.
- Verify a missing or substituted aggregation owner/binding refuses the
  linked call before publication. Exercise independently compiled code
  and runtime registration with explicit artifacts. Share existing test
  setup where practical.

The native Array and List fast paths, Array's float-precision accumulation,
extrema, parse/format and remaining overloads stay in the omission record.
General user static-method lowering and broader collection interfaces are
outside M201. The probe found no need to change the runtime collection ABI.

Run focused cases while editing and the single clean offline completion
on frozen inputs. Compare with M200 (548.993741 seconds, 688 tests) and
batch-start M197 (524.359 seconds, 688 tests), including the Float case
and unchanged controls. Record the product delta and runtime growth review
before independent approval. [Development feedback](../docs/usage/development-feedback.md)
