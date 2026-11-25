# R4 runtime-owned Float and Singleton transport

Approved on 2026-11-25 for implementation, independent review and local
closure commits at each milestone.

## M191 — Verify one runtime-owned Float

Extend the descriptor-bearing runtime with one native
`ceylon.language.Float` owner. Select the original binary64 constructor,
box and unbox, nominal descriptor and public instance equality and hash.
Reuse the existing primitive helpers and implementation-level numeric
carrier. Public equality accepts genuine Float and Integer boxes, including
symmetric mixed equality and consistent hashes, with strict bounds at
both signs of 2^53. Exercise signed zero, NaN, infinities and fractional
values with an independent Java observer. Verify the defining artifact
and class identity and reject altered payloads before application output.

The existing boxed scalar witness must build without its own
`ceylon.language.Float` class and produce the same 41 lines. Its Byte
helper and the older runtime products retain their behavior. The
combined M190 witness continues to work with ordinary and registered
launch. Reproduce the artifact from a frozen, isolated checkout.
General numeric protocols, the rest of the native Float class and
metamodel behavior remain open.

## M192 — Transport Float through the original Singleton

Exercise a `Singleton<Float>` from an independently compiled
producer through an independently compiled consumer using the
verified runtime. The Singleton's `.first` and first iterator pull
must return the identical runtime-owned box. Signed-zero bits survive
the transport, and repeated exhaustion returns canonical Finished.
Verify the Singleton and cursor descriptors and registered defining
owner. Ceylon code must recover and use the traversed Float, and a
separate Java observer must show symmetric equality and consistent
hashes for traversed 42.0 and boxed Integer(42).

Reject the wrong checked type and incompatible Java descriptor or
payload. The transport uses the runtime-owned Float class. Preserve
the combined M190 46-line prefix under ordinary and registered launch.
Keep this milestone within the tested Singleton transport.
