# M236.18 checked Iterable predicate streams

## 2026-11-28 implementation

Base b0c0c1ecda36d2413017f952430440cae916acc8 contains the approved
native throwable and stack trace runtime. Its verified 283-file exports
produced the same 595-payload archive with 502 classes.
[M237.10 closure](milestone-237-10-complete-native-exceptions-and-stack-traces.md#2026-11-28-closure)

The original checked filter comprehension, select expression and two
predicate-controlled Iterable object expressions emit through the shared
checked stream and Java control-flow representation. The comprehension
analyzer supplies the same generator, guard and yield bindings used by
the application-private compiler. The six generated classes capture
the receiver, predicate and lexical cursor or buffered value under
their resolved source identities. Each iterator owns its mutable state.
Filter opens the underlying cursor at iteration. SkipWhile scans at
iterator creation and retains the first rejected value, including null.
TakeWhile stops on rejection but keeps the source's distinct natural
exhaustion branch. Both iterator string refinements follow the actual
enclosing view and its checked bounded rendering.

The registered companion binds authenticated receiver and element
descriptors. The eleven pinned native forwarders retain their callable
entry layouts. Array.filter directly compiles the original native
live-storage loop with its two anonymous classes. The retained bounded
Java adaptation applies the selected Null type bound and qualifies the
existing metadata and helper names. The staged verifier checks the
original receiver and returned-stream sequence route, array bounds and
descriptor operands, and source-backed concrete calls. The registered
ABI uses exact supported unary predicates, with Ceylon closure
arguments supplying reification when the receiver has no exact descriptor.

Ordinary and independently compiled Ceylon witnesses use a supplementary
String, a real one-Integer Tuple and a mutable nullable native Array.
The typed JVM witness observes cursor opening, pulls, null values,
rejection, exhaustion, live identity, descriptors, faults, and select
on independently overridden filter and sequence methods. It also requests
a finite prefix of a genuinely unbounded cursor. Predicate closure
aliases stay within the registered path when a checked use demands it.
[Implementation contract](../../specs/r4-checked-iterable-predicate-streams.md)

## Frozen validation

Windows 11 and Temurin JDK 25.0.4.1+1 executed the standalone wrapper.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in 631.4311808 seconds under the approved batch timing override.
All 28 tasks ran with CLI last. CLI 99, JVM 421 and typechecker 174
reported 694 test IDs identical to M237.10 with zero failures, errors
and skips. The four focused CLI and JVM cases passed in 1m24s.
The 1,197 frozen project inputs match the manifest
`2fed606f000d6a8a0a8eafc550884f779c33e8df897aaca184e3d8c59adeb5cc`.

## Independent review and round-two repair

Round one required changes for ordinary typed private filter aliases
and helper results, and for the separately compiled exact Iterable
boundary with plain or wider-reified Java callbacks. The previous
runtime ran both private controls. The first candidate instead forced
its private carriers through the registered interface. Its generic
default also inferred Element from callable metadata, either refusing a
plain Callable or picking the wider argument descriptor.

The checked demand scan now recognizes private class construction
through immutable aliases and all proved helper return arms. The
registered path uses a JDK 25 ScopedValue keyed to the exact receiver
and callable. It feeds authenticated checked Element into the default
while dispatching on the original virtual slot. A direct body overload
would bypass a native or custom refinement. The original view
captures Element before returning. The maintained witness exercises
plain and wider callbacks, distinct receiver and callback refusals,
nested restoration, failure propagation and later fresh cursors.
The classfile audit follows the checked adapter's actual lambda target
and proves that native forwarders call their original receiver's
companion, with that receiver also passed to its constructor.

The focused clean-input checks passed the integrated CLI and original
virtual select regression. The fresh standalone wrapper passed 694
identical test IDs in 632.2051459 seconds under the batch timing
override. It executed all 28 tasks with CLI last. CLI 99, JVM 421 and
typechecker 174 completed without failures, errors or skips. All 1,197
code, build and fixture inputs matched before and after the run, at
manifest SHA-256
`00ca174995ee84b6ff5d0f0a38b9e960a6e5c11c6b05a7456afaa5819af94641`.

## Round-three carrier repair

Independent review confirmed the round-two callback evidence and the
native forwarded receiver. Three ordinary predecessor forms still
failed: filtering a private filter result, filtering a private
comprehension, and filtering a private input through a same-module
typed formal. Each equivalent program printed 2 and 3 on the
predecessor runtime.

The private carrier proof follows the existing checked comprehension
generator and earlier private filter, map, coalesced and
defaultNullElements views as well as immutable initializers and helper
returns. Each view follows its checked Iterable declaration. An exact
ordinary formal qualifies
only through a locally compiled procedure with known direct callers
and private evidence for every supplied actual. Escaping, defaulted
and variadic formals stay outside that proof. Mixed private and
registered actuals produce a located carrier diagnostic. Separate
published signatures use the existing registered boundary.

The final focused wrapper ran one CLI and 14 JVM cases successfully.
The fresh clean wrapper crossed midnight and exited 0 on 29 November
after 631.3652144 seconds under the approved timing override. All 28
tasks ran with CLI last. The 99 CLI, 421 JVM and 174 typechecker
results retain the same 694 IDs with zero failures, errors or skips.
The 1,197 frozen inputs matched before and after at SHA-256
`7b675ee0d0899dc098cc5cd11de9afd9f38e91282078f0d646d187ac38ed1672`.

## Round-four finite producer repair

Independent round three reproduced two older maybe-empty Iterable
paths with a plain finite enumeration. Private filter/fold printed
5 and private comprehension/filter printed 2 and 3. Both had lost
their private carrier. The revised worklist settles public demand
before testing the private producer proof. It continues to propagate
public demand through dependent predicate results and receivers.
The private proof recognizes a finite plain listing in checked
maybe-empty transport and an explicitly initialized local whose
checked assignments all preserve the private carrier.

The predecessor comparison covered typed literals, helpers and
formal arguments, eager select, immutable aliases, private views,
comprehensions and private reassignment. It also checked that the
nonempty comprehension, incompatible Empty transport and mixed
public/private demand produce located diagnostics. The maintained
ordinary fixture tests both the private finite calls and actual
registered cardinality and predicate calls on a finite enumeration.

The final focused CLI case passed after accounting for its additional
nonempty native listing descriptor in the classfile check. Fourteen
focused JVM cases passed against the same production inputs. The
fresh clean wrapper on 29 November completed all 28 tasks with CLI
last in 721.714109 seconds under the batch timing override. The 99 CLI,
421 JVM and 174 typechecker tests retained 694 identical IDs with no
failures, errors or skips. The 1,197 frozen inputs match before and
after at SHA-256
`d28640a4dd40f33c1aa0e55da6ea225cab2e935177f55c60acba11694dd43ada`.

Two relocated builds using 283 verified source inputs reproduced
the 910,451-byte archive at SHA-256
`4ed1ab98801da8441d598311f7c9f5a3f9f6045302fc8d12affb8cb1c0d5805a`.
Each contains 605 indexed payloads and 511 classes. The authenticated
73,787-byte index has SHA-256
`c7316841c89482bc98681da373cb330c2e4542d8efc35c46b510ef341e407c05`.
Both allocation inventories and first-missing reports reproduce
exactly. Of 502 predecessor classes, 491 are byte-identical and
the other 11 retain their public and protected slots and staticness.
The six changed co-located helpers retain identical instruction and
descriptor listings. Seven earlier ledgers update only the
authenticated fingerprints of changed classes.

Strict replay across verified JAR and expanded layouts completed 37
successful launches and 38 expected refusals. The source-only
replay checks current ordinary, separate and typed clients, exact
predecessor profiles, omitted/corrupt inputs and a private
comprehension trace. The production route verifier accepted the
exact staged classes and rejected eight independent substitutions
of the actual receiver or its companion constructor operand.
Commands, archive deltas, classfile evidence and manifests are in
`build/m236-18/repro` and `build/m236-18/completion`.

The matched growth investigation ran three interleaved pairs of 23
phases. The summed medians were 55.5918074 seconds for M237.10 and
56.1900939 seconds for M236.18, a +0.5982865-second change. The
registered builder, unchanged selected builder and both strict
launch routes remained within 0.050 seconds of their predecessor
medians. The ordinary and separate Ceylon compile steps account for
+0.547587 seconds together while exercising the additional
predicate and prior private paths. The clean slowdown appeared
across all three unchanged test cohorts and did not recur in the
paired linkage work. No coverage was removed.

## 2026-11-29 closure

Independent round four approved all 1,197 frozen inputs at SHA-256
`d28640a4dd40f33c1aa0e55da6ea225cab2e935177f55c60acba11694dd43ada`
against `b0c0c1ecda36d2413017f952430440cae916acc8`. Working files
and index were checked against the exact manifest before closure.
The reviewer confirmed the predecessor private aliases, helpers,
comprehensions, filter chains and existing views, and replayed the
finite fold and comprehension plus private reassignment and
recurrence. Both strict registrations passed actual helper-dependent
public promotion, ordinary effects and the plain and wider Callable
controls, including nested scope and virtual refinements.

The clean and matched timing evidence, independently reproduced
archives and output receipts, strict relocations and ABI checks
support closure of this selected slice. M236.19 is next for indexed,
paired, interpose and by. M239, M240 and the full R4.2 target remain
open.
