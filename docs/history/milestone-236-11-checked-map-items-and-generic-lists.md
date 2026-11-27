# M236.11 checked Map items and closed type argument lists

## 2026-11-27 implementation

The registered source builder emits a checked nested `Map.Items` on the
existing Map writer and checks the source's qualifying type and Collection
item substitution. It allocates the original getters, predicate-taking
`Iterable.any`, sequence holder, coalesced and frequency paths, Map defaults,
and the four formal Generic getters in the existing checked graph. It checks
the member paths and their compiled invocations, including the original
Entry projection, inherited virtual Map calls and the long language hash.
Summary and the native BaseMap use shared Map equality and hash behavior.

An earlier javac probe caught the broad Java return of the pre-existing
BaseIterable and primitive-wrapper coalesced overrides. The new default
uses their return bound, preserving all eight real overrides. The sequence
holder calls the no-argument virtual method and preserves an existing
nonempty result by identity. ArraySequence and canonical Empty supply
the additional Collection edges and covariant clone bridges directly.
The source-level List and Singleton absence relationships are unchanged.
Native storage shares the declared same-loader Type and positional Tuple
descriptors already used by Metamodel. Optional scalar and admitted Object
item storage retain the definite carrier where the original materializer
requires one.

The existing pinned native source contributes two parsed closed Generic
list helper overloads. The first substitutes the already authenticated
Type descriptor for the unavailable Anything descriptor field. Both calls
take their maps through the public Generic getters, then call the checked
Map view and sequence holder. The test-only NativeArgumentMaps receiver
passes real maps from the registered Character and Singleton<Nothing>
owners. It exercises the original helpers without manufacturing a
production applied class or function.

The separate Ceylon consumer calls live Items and clone and reads both
Generic lists. The typed observer additionally checks Iterable any/map
overrides, independent cursors, duplicates and null, native snapshot
identity, frequency-map counts, long hash and bridge, and the exact
layout and references of both native results. Its mutable carrier is an
InternalMap backed by LinkedHashMap. Both views and snapshots run under
the registered archive and expanded directory.

## 2026-11-27 source reproduction and relocated witnesses

Two independent verified 267-file source exports produced the byte-identical
registered artifact, SHA-256
`74dd67d95c9acf9318803884b73a83c6a3c97d9a0235c461ec0b3f5123c01ffd`.
The 64,371-byte authenticated index has SHA-256
`2af3126784ff206f9235fa7a920a7478190e66608de9b074a35f04730aef9dc3`.
All 531 indexed payloads include 452 classes. The product adds nine
classfiles. Of the 443 predecessor classfiles, 426 retain exact bytes.
The shared class changes include the new view, materializer and native
links and line-table movement in generated Array and Iterable companions.
The old key-view and nominal ledgers retain exact bytes. Shared container
record changes refresh the changed class hashes.

Both relocated artifact forms passed the current ordinary application and
the separate Ceylon and typed Java callers. The typed caller verifies the
native map and summary behavior and rejects the reversed pair descriptor,
a different instantiation of Type and a same-name Type from another
registration. It also confirms a virtual no-argument sequence override,
the canonical empty alternative and a distinct impossible-Absent assertion.
The archived M238.7 product and launcher replayed in both forms, and a fresh
compiler also produced an ordinary caller for that runtime. Cross-profile,
index, changed Items class, checked ledger, initializer, raw-source and
pre-registration checks rejected incompatible inputs. Exact original
modules_ and ModelError recompiled to the same class bytes.

The source-built observations are in `build/m236-11/repro/commands.json`.
The archived procedure is `python -u build/m236-11/repro.py`.

The changed shared owners retain all 119 independently enumerated
public and protected descriptors and their staticness. The checked Items
ledger contains 47 rows, including the two native spans and their
actual interface and static calls. See
`build/m236-11/repro/predecessor-abi.json` and the archived ledger.

## 2026-11-27 clean validation and runtime growth

The affected registration and selected linkage cases passed in 1m36s.
One frozen offline wrapper completed all 28 tasks freshly in
639.4516259 seconds, with CLI last. The exact 694 previous IDs passed
across 99 CLI, 421 JVM and 174 typechecker tests. There were no failures,
errors or skips. The 9.4516259 seconds above the normal cap are covered
by the authorized batch override. All 1,132 inputs before and after
matched SHA-256
`d3eb65978d986111ef5f5a7f067684f832edaed90fa903b73872e27e4e4d6293`
at base `7fb6d3063db83bcc80ad3dbc98bb79f2e6a1b039`.

The wrapper fell 93.8965061 seconds against approved M238.7.
Registration fell from 90.163 to 75.914 seconds and byte-identical
selected linkage from 31.315 to 26.797. No immediate screen fired.
The other CLI command cases fell 69.977 summed seconds. The unchanged
CLI, JVM and typechecker groups fell 71.091, 300.661 and 45.734 summed
seconds across overlapping tasks. The cumulative M229 comparison
still triggers the wrapper and expanded-case screens. The wrapper
grew 70.259844 seconds, including 42.821 and 12.976 more summed
seconds in the two expanded CLI families. See
`build/m236-11/completion/timing.json` and
`build/m236-11/critical-path.log`.

Three alternating matched pairs rebuilt both exact registered profiles
and the unchanged selected artifact. The sum of phase medians grew
0.129816 seconds, from 44.481828 to 44.611644. The registered source
build added 0.147323 seconds, the separate Ceylon caller added
0.026618 and typed javac added 0.051308. The strict two-loader launch
added 0.006657. The selected build took 0.057327 fewer seconds.
The added Items and list checks use the existing compiler, javac and
registration processes. The isolated measurements account for the
increment while the full suite's other case groups ran faster.
See `build/m236-11/matched phases/comparisons.json`.

The current compiler refused the separate Items and Generic source
against the archived M238.7 profile with exit 1 and no publication.
The additional javap transcript records Map's Entry.getHash call and
64-bit addition, the frequency accumulator, the holder's virtual
sequence call and the concrete Collection clone refinements.
See `build/m236-11/repro/refused-predecessor-items.log` and
`build/m236-11/repro/items-javap.txt`.

## 2026-11-28 round 2 traversal and shallow snapshots

Independent review found that the ordinary and source-library visitors
admitted indexing the two Generic lists but missed their exact element
types for for-loop traversal. The separate tuple-valued Items view also
needed its registered Collection membership and cursor slots. The caller
now selects both exact reference-list element types and the exact
Collection element carriers for the shared loop lowering. The maintained
ordinary and separate callers read both real Generic lists and traverse
the native variance Items view. Both call its checked contains with the
original native tuple. The witnesses check populated and empty results.

Review also found that definite Integer and Character Items clones went
through the ordinary primitive Array constructor. That route reboxes at
read time. Items now retains the declared descriptor and materializes its
current projected references into the actual typed Array backing used by
ArraySequence. It still uses canonical Empty for zero elements. The native
Array copy paths preserve the source instance's actual storage kind so
that measuring and slicing these snapshots retain the same references.
Ordinary Array construction retains its existing primitive storage
classifier. The typed test verifies long[] and int[] for ordinary
Integer and Character arrays, stable identity for definite box reads
and slices, and nullable Integer references and a stored null.

The maintained earlier ordinary String traversal fixture now selects its
generated method by parameter and return descriptors. Both traversal
functions take Collection after erasure, and reflection method order
varied. The exact matcher keeps the earlier String check and the new
tuple check bound to their respective implementations.

Focused registration and the selected linkage control passed in
1m32s. The refrozen clean offline wrapper ran all 28 tasks and
all 694 previous IDs freshly in 632.2412533 seconds, with CLI last.
The 99 CLI, 421 JVM and 174 typechecker tests reported no failures,
errors or skips. The 2.2412533 seconds above cap are recorded under
the batch timing override. The 1,132 build and fixture hashes matched
SHA-256 `acda5994b4cc6fc6f5b9b94047b866b0e623d9a45fb3f79aabb50735d985467b`
at base `7fb6d3063db83bcc80ad3dbc98bb79f2e6a1b039`.

From round one, the wrapper fell 7.2103726 seconds, registration
0.141 seconds and selected linkage 0.686 seconds. No immediate screen
fired. Against approved M238.7, the wrapper fell 101.1068787 seconds,
registration 14.390 and selected linkage 5.204. The cumulative M229
wrapper delta is +63.0494714 seconds. Registration and selected linkage
account for +42.680 and +12.290 summed seconds. Other unchanged control
groups and overlap are recorded in
`build/m236-11/round-2/completion/timing.json`.

Both independently rebuilt 267-file inputs reproduce JAR SHA-256
`4f4405b686b20b49d2aedcd685348ef324abc6f3e9eacff58fd0c7ae6d4a45d1`
and 64,371-byte index SHA-256
`84ab6d5c50766e27a1839357b54842efea47d4e549c03d04e5c604ad8442ad48`.
All 531 indexed payloads and all 452 class entries retain their
names. Exactly four classfiles changed from round one. They are
Array, its ArrayIterator and ArrayType, and Map.Items. The 448
other classfiles are exact, including Metamodel and ArraySequence.
The five affected records hold the reauthenticated Array hashes,
the checked reference snapshot evidence and the new entry index.
The current native results and both kinds of Ceylon callers passed
with the exact relocated JAR and expanded directory.
See `build/m236-11/round-2/repro-final/artifact-delta.json` and
`build/m236-11/round-2/repro-final/commands.json`.

Three alternating matched pairs reproduced both exact registered
products and the byte-identical selected control. The sum of phase
medians fell from 45.083029 to 44.801640 seconds, a change of
-0.281389 seconds. The registered source build changed -0.106039,
the separate Ceylon caller -0.081817 and typed javac -0.019559.
The typed JAR and directory runs changed -0.000835 and +0.011528.
The added witnesses share the existing verified compiler, javac and
registration runs. See
`build/m236-11/round-2/matched phases/comparisons.json`.

The archived round-one compiler exits 1 for the new callers in both
ordinary and separate modes. The ordinary compile identifies both
Generic list loops and the tuple Collection member expression. The
round-two compiler runs both callers against the exact current
registered product. A separate Java probe confirms that round one
reboxes both definite values. The corrected runtime keeps both
references while ordinary Integer and Character Array construction
uses the same primitive backing in both rounds.
See `build/m236-11/round-2/identity-proof.log` and the
round-one ordinary and separate refusal logs.

Eleven frozen inputs changed from round one. Their exact bytes and
hashes are recorded in the round-two input delta.

## 2026-11-28 independent review round 2

**APPROVED.** Independent review verified the 1,132 frozen inputs and
both source builds, with 531 authenticated payloads and 452 classes.
The reviewer confirmed definite Integer and Character reference
identity for shallow clones while ordinary arrays retain primitive
storage. Type and Tuple traversal and membership passed in ordinary
and separately compiled Ceylon, alongside fourteen replay cases and
the predecessor ABI checks. Review accepted all 694 fresh passes in
632.2412533 seconds under the batch timing override and the
-0.281389-second matched phase median change.

## 2026-11-28 closure

The working tree and staged index matched the approved manifest
SHA-256 `acda5994b4cc6fc6f5b9b94047b866b0e623d9a45fb3f79aabb50735d985467b`
at base `7fb6d3063db83bcc80ad3dbc98bb79f2e6a1b039`. M236.11 closes the
checked Map.items view and both native Generic list helpers on actual
registered maps. M238.8 is next for registered applied Interface.
The M236, M237 and M238 envelopes and full R4.2 remain open.
