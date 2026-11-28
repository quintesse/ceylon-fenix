# M236.12 checked Iterable loops and native reference-array wrappers

## 2026-11-28 implementation

Base `9777232d69d399b56caa53312507c12dfba879f7`.
[Specification](../../specs/r4-checked-iterable-loops-and-reference-wrappers.md)

The first isolated javac probe against M238.9 found six missing
native override slots. The complete pinned AbstractArrayIterable and
ObjectArrayIterable sources and the already whole AbstractArrayIterator
compile together once the checked Iterable owns those slots. The
shared verified stream body lowering carries real iterator, callable,
narrowing, accumulator and absence checks from the original Iterable
declarations into the six defaults. The build audits the physical
slots and actual checked Callable dispatch. The original Array and
String bodies retain their different refinement and callback order.

Ordinary and separate registered callers use the same Iterable ABI.
Flow-local selection keeps existing private iterable transport and
uses exact concrete Java element and absence arguments for checked
external Integer/Integer? Iterable parameters. A source-library
receiver supplies its original checked Null or Nothing fact. The
Iterator-only Java Iterable contract remains a SAM. The native
reference wrapper uses the existing reference sequence materializer
with its declared element descriptor, including definite numeric
boxes. It preserves its source array alias and snapshot references.

The initial strict observer reached the untouched wrapper's one
argument `$getType$` call and exposed the projection's assumption
that Java and Ceylon generic arities always match. The registered
mixed TypeDescriptor projection now uses the logical element arity
of the exact installed AbstractArrayIterable owner. The raw native
files stay unchanged. The typed test also checks rejection of the
two-argument request that would treat backing storage as a Ceylon
type parameter.

The ordinary reducer's String test narrows its false arm to the
checker’s optional Integer complement. The callback now keeps that
arm in the same native Integer carrier as its input. The observer
uses a scalar result from ordinary Ceylon to check a find match and
an absent result, and checks actual Integer reference identity at
the separate Ceylon and Java boundaries. The original top-level
Boolean stream negative test keeps its existing diagnostic.

The actual ModuleImpl and Metamodel readers now use the original
ObjectArrayIterable constructions and sequence calls. Module and
Import use their public element descriptors, including when the
physical array component is ImportImpl. The existing graph, cached
dependency identity and published snapshot helper ABI still serve
their existing callers. A controlled native prefix complements the
public registered graph, whose installed modules are available.
[Imports and adaptations](../../IMPORTS.md#m23612-reference-array-views-and-checked-iterable-loops)

## 2026-11-28 frozen validation and runtime growth

The final integrated CLI and original JVM graph rejection passed in
1m19s. The timed clean command exited 0 in 719.3221604 seconds on
Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks ran,
and all 694 prior test IDs ran freshly with zero failures, errors or
skips (99 CLI, 421 JVM and 174 typechecker). CLI finished last. The
batch override covers the measured 89.3221604 seconds above the
normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The before and after manifests match for 1,157 inputs. SHA-256
`0fee13e27add856a949e6a0cc28fe15bfeffc73f44354b7b7d438a2bebd001f2`.
The existing registered case gained ordinary, separate Ceylon and
typed Java loop and wrapper checks in both authenticated layouts.
The enclosing case keeps prior registered and standalone observers.
The suite added and removed zero IDs. Evidence is under
`build/m236-12/completion/`.

The wrapper fell 14.0281385 seconds from closed M238.9 (733.3502989).
The expanded registered case fell from 91.038 to 90.012 seconds. The
unchanged selected linkage case fell from 31.009 to 30.101 seconds.
No immediate wrapper or individual case growth threshold fired.
Other unchanged CLI command cases fell 11.555 summed seconds and
the tail after that test class rose 0.276377 seconds. The wrapper
remains 150.1303785 seconds above M229. The cumulative registered
and selected cases remain 56.919 and 16.280 seconds above M229.
Inherited default-body, Float and shared builder flags also fell
against M238.9. The unchanged cases' wider spread appears in the
historic project group sums and the preceding review's paired controls.
See `build/m236-12/completion/timing.json` and
`build/m236-12/critical-path.log`.

Three alternating pairs reproduced the exact registered artifact for
each profile and the same selected control. The sum of 21 phase
medians moved from 48.206358 to 48.699722 seconds (+0.493365).
The registered runtime build changed +0.087857 seconds, the
ordinary typed Ceylon compile +0.070339, separate Ceylon library
+0.161459, typed javac +0.068469, caller packaging +0.054436 and
the two authenticated typed executions +0.039588. These phases
include the new loop sources and witnesses. The unchanged selected
source build moved +0.014823 seconds and reproduced its existing
artifact bytes. No coverage was removed. The matched evidence
accounts for the small attributable cost alongside the larger clean
variation. See `build/m236-12/matched phases/comparisons.json`.

## 2026-11-28 source reproduction and strict replay

Two separate 276-file exports reproduced the same 836,712-byte
registered runtime JAR. SHA-256
`c3cedbd6e75b8bc10120a39658a8929b361ed0af2c7a01120373f6a8fabb9535`.
The 68,184-byte index authenticates 560 entries, including 476
classfiles. Its SHA-256 is
`c94c9b20f4f7787d4fb6b844f6afa1d189b7dad28c4cc21e674e48447e5ddc25`.
All 449 unrelated predecessor classfiles match byte-for-byte. The
ClassFile audit checked every public and protected field and method
descriptor and staticness in the 24 changed predecessor classfiles.
The shared authenticated digests track restored native bodies,
the new defaults and shifted source positions. The preceding key
ledger, nominal initializer ledger and checked declaration recipes
retain their expected rows.

The two whole reference wrapper source digests match their pinned
upstream Git blobs. Independent javac against the verified archive
reproduced both wrapper owners and the original anonymous iterator
byte-for-byte. The 118-row loop ledger lists six original checked
declarations, actual callback and cursor sites, and 12 exact checked
and native slot signatures. The runtime and caller disassembly are
under `build/m236-12/repro/`.

Separate compiles and launches from a relocated path with an empty
user home passed under `-Xverify:all --limit-modules java.base`.
Both JAR and exact expanded directory layouts used the current
ordinary Ceylon application, separately compiled Ceylon consumers and
typed Java observer. The strict runs checked live mutation and native
strided aliases, distinct boxed snapshot references, exact nullable
descriptor and canonical empty, original native boundary failures,
default forward versus native reverse findLast, supplementary String
code points, callback order and short-circuit, first nullable partial
and checked absence. The public graph exposed two modules and one
cached import. The separate controlled Module array exposed only its
populated prefix. Prior strict archives, a freshly compiled prior
caller, positional/named Class replays, stored spreads and listed
argument refusals, fingerprint tampering and raw-source refusals
also passed. The 91 logged commands include 53 expected successes
and 38 expected refusal outcomes.

## 2026-11-28 round 2 receiver absence repair

Independent round-one review found that skipped, taken and coalesced
views could reach an empty checked reduce with no representation of
their declared Null absence. It also found that a mapped empty
BaseIterable declared with Nothing incorrectly acquired Null. The
repair separates descriptor access from the checked emptiness test.
The default keeps one acquisition and returns null only for exact Null
absence. Exact Nothing raises the original Ceylon assertion. A Java
SAM without absence evidence remains usable for the other slots.

The same verified source graph proves Null for the three view results
and for Array, String and Empty. It proves Nothing for the selected
Sequence path and the original open Absent parameter for Mapped and
BaseIterable. Mapped gets the source's actual descriptor through the
interface, and BaseIterable reads the descriptor stored by its
constructor. Separately compiled receiver classes emit the actual
closed checked type. The integrated compatibility observer also uses
an ordinary producer and a source library built against a prior
profile. Their checked optional producers emit the same descriptor
provider as a concrete Java method, callable by the registered
runtime and valid in the prior profile. The source bodies and whole native wrappers
retain their exact upstream bytes. The integrated test passes actual
views through the supported Iterable boundary in both Ceylon caller
families. The direct source-library Array.skip chain still emits the
existing direct-member admission diagnostic.

The final focused CLI and JVM gates passed in 1m21s. The refrozen
clean command exited 0 in 714.0621667 seconds on the same host.
All 28 tasks executed, CLI finished last, and the same 694 test IDs
passed freshly with zero failures, errors or skips. The batch
override covers the 84.0621667 seconds above the normal cap.
Before and after match the 1,157-input manifest SHA-256
`7cdd984363417f4aecbe8977689eb4fd6f619af59f5a633a686ef0a06486a134`.
Four compiler sources and the existing typed observer changed from
round one. The pinned native files are byte-identical.

The wrapper fell 5.2599937 seconds from round one and 19.2881322
seconds from closed M238.9. The registered case moved from 90.012
to 89.333 seconds (91.038 at M238.9) and the unchanged selected
case from 30.101 to 29.966 seconds (31.009 at M238.9). Neither
immediate comparison triggered a growth screen. The cumulative
wrapper delta versus M229 is +144.8703848 seconds, with +56.240
seconds in the evolving registered case and +16.145 in the
unchanged selected case. The complete immediate, closed and
cumulative comparisons are in `build/m236-12/round-2/completion/`.

Two fresh 276-file exports reproduced the same 837,953-byte archive.
SHA-256 `e161b728a533e3431d20719769a7cfaa83567921dfc13b4ae322aaafd4e49f6f`.
The 68,187-byte index verifies the same 560 payload names and 476
classes. SHA-256
`918e24177153754a60052687a6047ce7651be7308dfa223d372d674d9c4c4149`.
The round-two archive has 463 exact classfiles from round one and
adds the descriptor provider while retaining every prior public and
protected JVM slot in the 13 changed classes. Six authenticated
records changed. The checked loop ledger has 127 rows including
nine source-proven receiver absence bindings. The fixed original
wrapper classes remain identical. Disassembly shows Mapped obtains
the descriptor by a real interface invoke on its source.

Strict relocated current and predecessor applications passed in both
layouts, including the restored wrapper cases, the independent native
classfile rebuild and authentication refusals. Against closed M238.9,
446 classfiles remain exact and the ABI audit retains all previous
public and protected slots in the 27 changed owners. The evidence is
under `build/m236-12/round-2/repro/`.

Three alternating pairs reproduced both exact registered artifacts
and the unchanged selected artifact. The sum of 21 phase medians
fell from 49.250712 to 48.875689 seconds (-0.375023). Registered
source building changed -0.136945 seconds, separate Ceylon
-0.055128, typed javac +0.050531, two strict typed launches
+0.010987 and selected source building +0.000787. No coverage was
removed. See `build/m236-12/round-2/matched phases/comparisons.json`.

## 2026-11-28 round 3 Collection absence repair

Independent round-two review identified that the real native Map
and its projected Items and Keys are registered Collection receivers.
The default now uses the checked Collection supertype as nominal
evidence for Null absence. This follows any exact reified Iterable
descriptor. The check is against the actual runtime Collection
interface, and the builder verifies that JVM instruction against
the original checked Collection declaration. The selected
StringBuilder has a narrower Java carrier. Its generated provider
uses the Null absence verified from its original Ceylon supertype.

The typed observer supplies genuine `InternalMap<String,Integer?>`
items to the ordinary and separately compiled registered Ceylon
callers. It also checks native Map, Map keys, mapped items and
StringBuilder through Java with a callback that fails if invoked.
An explicitly reified Nothing Collection probe verifies precedence
over the nominal fallback. The prior mapped Nothing assertion,
genuine empty views and unknown Java SAM cases remain in the same
strict witness.

The round-three focused gate passed in 1m30s. The refrozen clean
command exited 0 in 716.4936865 seconds on the same host. All 28
tasks ran freshly, CLI finished last, and all 694 previous IDs
passed with zero failures, errors or skips. The batch override
covers the 86.4936865 seconds above the normal cap. The before and
after manifest SHA-256 is
`12d517beac92d06ea701600ba69bf7a31f387f28e6141ae7b4c2abf8e161bab6`
for 1,157 inputs. Two compiler sources and the existing typed
observer changed from round two.

The clean wrapper rose 2.4315198 seconds from round two and fell
16.8566124 from closed M238.9. The expanded registered case measured
89.877 seconds (89.333 in round two and 91.038 at M238.9). The
unchanged selected case was 30.743 (29.966 and 31.009). No growth
screen fired against round two, round one or the closed predecessor.
The cumulative wrapper change versus M229 is +147.3019046 seconds.
The registered case is +56.784 and the selected case +16.922
seconds against that batch start. Previously observed broad CLI,
JVM and typechecker variation remains visible in the historical
controls. See `build/m236-12/round-3/completion/timing.json` and
`build/m236-12/round-3/critical-path.log`.

Two isolated 276-file exports reproduced the same 838,216-byte
archive, SHA-256
`e7bbca0104bababa86bc6390fadd069d8a184fbd643e686d2173de2a96750aaa`.
The 68,187-byte index authenticates 560 payloads and 476 classfiles.
Its SHA-256 is
`f771e9fa0aa6a863c10ab31015baac87520eb52fdfbb0d972b8b090f96d1c4ff`.
Round three preserves 469 exact classfiles and all previous ABI
slots in the seven changed classes. Only the loop and mixed Float
records and the index changed among the other payloads. The
129-row loop ledger records the two new source-proven absence facts.
The JDK disassembly confirms the nominal Collection test and the
exact descriptor precedence. See `build/m236-12/round-3/repro/`.

The relocated strict current and predecessor JAR and directory
replays passed, including the original native wrapper recompilation
and source and archive authentication refusals. The ABI audit against
closed M238.9 retained 445 exact classfiles and every prior public
and protected slot in the 28 changed classfiles.

Three alternating matched pairs reproduced each exact registered
artifact and the same selected archive. The sum of 21 phase medians
fell from 50.757893 to 49.582367 seconds (-1.175526). Registered
source building changed -0.534533 seconds, the unchanged selected
build -0.463064, the separate Ceylon caller -0.042014, typed javac
+0.005376 and two strict typed launches +0.004917. The additions
retain the existing test coverage. See
`build/m236-12/round-3/matched phases/comparisons.json`.

## 2026-11-28 closure

Independent round three approved all 1,157 frozen inputs at
`9777232d69d399b56caa53312507c12dfba879f7`, manifest SHA-256
`12d517beac92d06ea701600ba69bf7a31f387f28e6141ae7b4c2abf8e161bab6`.
The reviewer independently exercised genuine live and mapped Map.Items
through the strict registered layouts and confirmed that explicit
Nothing evidence still takes precedence. The working tree and Git
index match the frozen input bytes. The two source exports and all 560
indexed payloads reproduce, including the original native wrapper
classfiles. The prior ABI audit retains every published slot in the
changed classes.

The clean result is 694 fresh passing tests in 716.4936865 seconds.
The batch override covers the 86.4936865-second excess. The matched
sum fell 1.175526 seconds, with no immediate growth flag. M236.12
closes with the selected checked Iterable bodies and native reference
wrappers. M238.10 takes up registered open nominal types. R4.2 and
the full-target build and exit milestones remain open.
