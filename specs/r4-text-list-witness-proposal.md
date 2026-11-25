# Proposed R4 text and List witness after M185

M186–M188 were approved on 2026-11-25. The batch extends the M185 mixed-runtime
witness through the pinned String, Character and List implementations. Each
milestone delivers a runnable result with a separate review and closure.

## Baseline and route

M185 is closed at `ce29aed`. Its verified 98-entry runtime already supplies
Character, Iterator, Finished, Callable, List and Tuple. The List projection
has indexed access and traversal slots. The Iterable projection has the map
default, and tested Callable producers provide fixed-unary invocation.
[M185 evidence](../docs/history/milestone-185-packaged-map.md)

On Temurin 25.0.4.1, compiling the complete pinned native String.java against
the exact M185 runtime JAR with `javac --release 25 -proc:none -implicit:none
-XDrawDiagnostics -Xmaxerrs 1000`, empty source and module paths and an empty
destination exited 1 with 323 diagnostics and zero classes. Missing
dependencies include SearchableList, List companions, StringTokens and
metadata. The count includes cascades. In a separate scratch probe, four
original static methods for size and pad compiled and passed checks for
supplementary code-point count, omitted space, explicit supplementary fill
and unchanged receiver at equal size under `java.base` with full verification.
These runs establish a feasible native leaf and an unresolved full-file
closure. They did not execute new Fenix code or rerun the maintained suite.
Ignored scratch evidence is in `build/r4-post185-planning-d79b99b6/`.
Six independent staged CLI inputs typechecked, then failed compilation with
located diagnostics and published no JAR. The probes covered padding,
Character membership, a List prefix argument, construction from a Character
stream, a binary predicate factory, and everyPair.
[Planning evidence](../docs/history/r4-gate-audit.md#2026-11-25-text-witness-planning-probes)

The bounded route uses the original native bodies for the selected methods,
checks their declarations, and records explicit omissions. A List.get-only
witness would miss the original List.startsWith fallback and its binary
predicate. Starting with the complete String source would couple this witness
to unrelated parts of the full product.
[Prior execution investigation](r4-execution-investigation.md#proposed-deliveries-and-handoffs)

## M186 · Linked String construction, code-point reads and padding

Publish the bounded String owner on a compatible successor to M185. Bind the
checked String constructor and selected native bodies for boxing, code-point
size, indexed access, iteration, and pad. Compile a separately linked Ceylon
caller that constructs String from existing String text, the canonical
empty input and a real `Singleton<Character>`. Extend the existing
checked Singleton projection to that closed type with a validated box and
descriptor, independent cursors and canonical empty rest.
Exercise empty text and `"A😀"`. Check size two, the supplementary
Character at index one, null at the ordinary out-of-bounds index, the original
OverflowException at an index outside the 32-bit range, and canonical
Finished. Independently observe the boxed String and Character owners.

Call `"x".pad(3)` and `"x".pad(3, '😀')` and check `" x "` and `"😀x😀"`.
Inspect the omitted call through the real native default and the explicit call
through the full-arity slot. Trace an effectful receiver and supplied arguments
once in order and a throwing supplied argument before entry. Keep ordinary
application scalar String transport where existing paths require it. Verify
checked type selection, boxing at the public boundary and refusal of
unsupported linked members or incompatible inputs with no published output.

Start with the checked native source pin, CharacterRuntimeProduct,
EmptySequenceRuntimeProduct, LanguageLibraryBuilder and LanguageRuntime.
The upstream constructor has String, Array.ArrayIterable and generic
iterator paths. Preserve the relevant original bodies and prove the admitted
inputs. Record exactly what any native extraction omits, including the Array
fast path if it is outside the selected shape. Check the real List and Iterable
slots and bridges with javac and javap before integrating ScalarLowering and
JavaEmitter. Preserve the current Iterable map admission rules.

## M187 · Fixed-binary Callable through original everyPair

Use the pinned `pairs.ceylon` unit and lower the original everyPair body over
the public Iterator protocol. Accept a bounded fixed-binary Boolean predicate,
with independently compiled Ceylon producer and consumer and the actual
runtime `Callable.$call$(Object,Object)` slot. Use Character and optional
Character inputs needed by the List fallback. Preserve left and right type
identity at the callable boundary and evaluation order of the paired pulls.
Probe the checked Anything parameters of the List fallback and the
two-position argument tuple before freezing the ABI. The existing
Integer-or-null descriptor does not supply general union or subtype queries.
Stop for reassessment if representing these checked declarations requires
broad descriptor or collection machinery.

Verify a matching supplementary pair, null data distinct from Finished, empty
and unequal-length inputs, short-circuit on the first false result, and the
same thrown exception with no later pulls. Inspect the original body's order
when either input exhausts and the binary slot and descriptor in the emitted
classes. Reject incompatible predicate types and unavailable callable forms
at the source location. Reuse CallableRuntimeProduct, LinkedIterator and
SourceLibrarySymbols. General spread, variadic callables, polymorphic
callables and additional pairs functions remain open.

## M188 · Original List prefix dispatch in the packaged witness

Wire String.startsWith to the upstream fast path for a boxed String argument
and the checked original List.startsWith default for a non-String list. The
default uses the size guard and everyPair with null-sensitive equality. Run
matching and mismatching supplementary prefixes, empty and too-long prefixes,
boxed String equality, and native membership for String and Character with
an unrelated Object control. Verify the fallback using an actual Character
list and inspect calls to the List implementation and the binary predicate.
Keep the List parameter's original checked type. Diagnose unsupported linked
carriers at the boundary instead of silently substituting private traversal.

Extend the M185 packaged Ceylon fixture with these text operations and
omitted/explicit padding. Retain eager and lazy map timing at the shared
call site, canonical Finished, nullable Singleton, both emptyOrSingleton
branches, boxed value and descriptor evidence, and the linked scalar control.
Reuse the independent Java observer and record a deterministic output oracle.
Verify a relocated launch with explicit inputs, full verification, and only
`java.base`. Compare class origins, public call sites, bridge signatures,
class/resource inventories and hashes against a clean isolated rebuild.
Reject absent, substituted or incompatible runtime inputs with no output
publication.

## Checkpoints and full-product work

Start each approved milestone from the preceding reviewed baseline. Use the
existing builder, JVM and CLI test families and share preparation without
dropping prior cases. Freeze inputs and follow the timed offline completion
command required by the [development guide](../docs/usage/development-feedback.md).
M185's clean run passed 681 fresh tests in 601.9389039 seconds, leaving about
28 seconds before the 630-second limit. Record timing, test totals, coverage,
manifest and isolated replay evidence. Reassess scope if the first ABI probe
requires broad List or metamodel machinery or if the full run exceeds budget.

The combined witness runs against a bounded product. R4 closure still requires
complete trusted JVM selection and descriptor processing, mixed compilation
of the complete target, explicit local registration and resource seams where
needed, two-way class/resource reconciliation, and collection and scalar
witnesses against that independently reproduced complete product.
[R4 gate audit](../docs/history/r4-gate-audit.md#2026-11-25-reassessment-after-the-packaged-map-witness)
