# Checked Iterable indexed, paired, interpose and by views

## Outcome and baseline

Run the four original checked view constructors and the first/last defaults needed by interpose. Three concrete owners supply fourteen original forwarding statements for the four view operations. Array contributes its own native by, skip and take methods and their actual nested ArrayIterable. These native views also restore the character-array branch in the original public String constructor. A separate Ceylon consumer sees the same entries, tuples, Unicode characters, guarded conversions and receiver refinements as an ordinary client.

The reviewed M236.18 baseline is `57304e767f9e40b3f79bd892220ed11f7c85bb23`. Two 283-input exports produced a 910,451-byte JAR at SHA-256 `4ed1ab98801da8441d598311f7c9f5a3f9f6045302fc8d12affb8cb1c0d5805a`, with 605 indexed payloads and 511 classes. The 73,787-byte index has SHA-256 `c7316841c89482bc98681da373cb330c2e4542d8efc35c46b510ef341e407c05`. The independently approved 1,197-input candidate passed all 694 tests in 721.714109 seconds under the approved timing override and met 75 strict launch expectations. Three matched pairs measured +0.5982865 seconds across 23 phases. Reuse the checked capture and cursor lowering, exact scoped reification, receiver-explicit body entries, and demand-first carrier proof. [M236.18 closure](../docs/history/milestone-236-18-checked-iterable-predicate-streams.md#2026-11-29-closure) · [Predicate streams](r4-checked-iterable-predicate-streams.md) · [Iterable companion](r4-checked-iterable-companion-dispatch.md)

## Pinned sources

Use revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Source within language | SHA-256 |
| --- | --- |
| src/ceylon/language/Iterable.ceylon | `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd` |
| src/ceylon/language/Array.ceylon | `42cbacc8d032d18bc8bb7477ee180acf5afb2e5bbc97e304773d53ec29debaa6` |
| src/ceylon/language/String.ceylon | `4c695cf6a306b228a6bbebe6d29e2bf7eade61f80278aad6ecb2fa7eafa44208` |
| src/ceylon/language/Entry.ceylon | `77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144` |
| src/ceylon/language/Tuple.ceylon | `e5a4d7eb5f893c0626e243531c6770edfb4c5532084f1765c124a1d3315f0735` |
| runtime/ceylon/language/Array.java | `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da` |
| runtime/ceylon/language/String.java | `95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740` |
| runtime/ceylon/language/Tuple.java | `3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3` |
| runtime/ceylon/language/Integer.java | `b18ddd9b572b01753899fd9d2728f787424302e1f3af54461592b8fd72b1d796` |
| runtime/org/eclipse/ceylon/compiler/java/language/AbstractArrayIterable.java | `3aca40c9788affcf0b6711d629f97a733acda4b40954231cb8ab1332929147eb` |

## Checked bodies and real native slots

| Checked declaration in Iterable.ceylon | Required checked operation | String.java | Tuple.java | Array.java |
| --- | --- | --- | --- | --- |
| by, 1183 | Assert positive step; return the same receiver at 1; otherwise save one pull and discard up to step−1 further values in source order | 3174 | 1129 | Native by at 1985 |
| indexed, 1255 | Per-cursor index, postfix increment only for a present element, genuine Entry<Integer,Element>; preserve Absent | 3226 | 1203 | 2948 |
| paired, 1300 | Prefetch previous at iterator construction, return overlapping two-element tuples, size=max(0,outer.size−1), empty=outer.size<2; absence Null | 3231 | 1208 | 2954 |
| interpose, 1551 | Assert step≥1; retain current until consumed; use the actual `(step+1).divides(++count)`, exact Element|Other and original Absent | 3253, 3258 | 1213, 1218 | 2980, 2986 |

Bind the checked interpose default parameter `step=1`. Include the suppliers separately from these fourteen forwards. String:3263 and Array:2992 call the companion supplier. Verify Tuple's supplier body at 1222 independently. Keep interpose's exact size formula and virtual empty, first and last refinements. Reuse M236.18's generated capture/cursor lowering for receiver, immutable parameters and per-iterator state; distinguish exhaustion from a null element throughout. Retain all authored iterator/view string refinements. The canonical Entry constructor takes two descriptors and both objects. A pair's stream element descriptor describes a two-position tuple of Element; its produced value is an actual Tuple with the original value-dependent reification. Prove the generated typed binding and the published wildcard/native return against these separate contracts.

Add public checked first (Iterable.ceylon:237) and last (254) on the existing SAM. First pulls once, returns a present null unchanged, and when exhausted asserts the *actual receiver's* Absent admits null before returning null. Last initializes from virtual first and then traverses this through a fresh iterator. Preserve both operations for observable receiver overrides and unstable iteration. Retain genuine concrete refinements: Array.java:1910/1922, String.java:2228/2244 and Tuple.java:250/339. Reconcile the current concrete getters, covariant bridges, checked descriptor proofs and outer virtual calls before introducing inheritance; include the original native getter if adding a default would otherwise select an incompatible inherited body.

## Array view and String constructor

Select the full original Array.ArrayIterable nested class (Array.java:1159–1200), both constructors, `newInstance`, `get` using the outer `unsafeItem`, and `stringValue`. Its upstream superclass `AbstractArrayIterable<Element,java.lang.Object>` uses the second argument for the backing **array carrier**. That existing whole owner extends `BaseIterable<Element,Null>` and supplies the actual start, step, length, cursor and virtual refinements. Preserve the distinct generic roles and the native access to the outer Array's backing field.

Select Array.skip/take/by (1951–1995), including their actual identity returns, validation/conversion order, `toInt` checks, offsets, lengths and steps. A unit-stride int[] view returns a Java String over its code points via `stringValue`. A different storage or stride returns null. Restore the original complete `String(Iterable<? extends Character,?>)` algorithm (String.java:87–111), retaining the existing erased constructor descriptor. It reuses a String's value directly, checks the concrete Array.ArrayIterable and otherwise pulls Character boxes and appends their code points. Attribute any required Java signature narrowing against the checked String constructor and preserve old compiled clients. Preserve original JDK failures for invalid code points or view bounds.

## Verification and split evidence

1. Allocate all checked sites, default suppliers, generated nested owners, native refinements and constructors through the common allocator and M239.2 receipts. Reuse the companion's body-entry checks for concrete forwarding and preserve genuine inner virtual calls. Confirm the actual classfile type test and `Array$ArrayIterable.stringValue` invocation in String, the JDK code-point constructor in the fast path, and the cursor fallback. Keep the separate Array, String and Tuple writers authoritative for their physical owners.
2. Compile ordinary and separate Ceylon calls plus a typed Java observer. Exercise Array, String, Tuple and an independent receiver; observe acquisition/pull order, iterator restart, receiver identity, step assertions and default supplier, empty/nonempty and nullable inputs. Include a lying nonempty receiver to check first's original assertion, and a first override with independently observable traversal for last. Inspect the typed bounds and reification of nullable indexed items, both tuple positions and a mixed-type interposed separator. Check size/empty/first/last overrides and finite prefixes from unbounded streams. Test native Array by against the original checked arithmetic and int conversion, including invalid or unrepresentable steps.
3. Test supplementary code points from Array<Character>. Make an actual start-offset, unit-step skip/take view and a positive nonunit by view. Mutate the backing Array after creating a view and before constructing the String. Verify the direct character-array result, fallback code points, empty view and String-to-String copy against the source branches. Preserve earlier live array, native wrapper and iterable dispatch behavior. Use strict relocated JAR and directory consumers, two independent source builds, complete authenticated output checks and one frozen completion with matched timing peers.
4. Keep the family together unless an actual ABI or descriptor blocks one part. If a separate typed caller cannot transport reified nullable Entry or Tuple positions with the existing owner, retain that failing signature/witness and keep the affected operation open until the real descriptor/bridge works. If first/last cannot get exact Absent from an independent receiver, keep interpose open with them and require a checked-evidence path preserving the SAM. The by plus native Array view and complete String constructor form an independently executable split only once both the optimized unit-step and iterator fallback callers run. A classfile/ABI collision on the native Array source requires a located provider/slot and an independently demonstrated remaining subgroup. Nominal counts or a missing receipt alone are insufficient split evidence.
