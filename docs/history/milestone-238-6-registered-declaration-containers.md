# M238.6 registered module and package declarations

2026-11-27. Implementation starts at M236.10 commit
`e561a12673349c2242ff93fa6be2f3b256fa5f20`. The
[approved scope](../../specs/r4-registered-declaration-containers.md)
uses original declaration wrappers, verified semantic graph objects and
the existing source-backed registered product.

## Implementation

The source-backed descriptor builder compiles the pinned whole
`modules_.java` and projects checks for its three native query contracts
from the same verified Ceylon graph as Module, Package, Import,
Declaration, AnnotatedDeclaration and Identifiable. It records the
checked interface hierarchy, case alternatives, assigned JVM slots,
native refinements and omitted methods in
`META-INF/ceylon-fenix/registered-declaration-containers.tsv`. The
builder audits the actual native invocations to Metamodel and the
reference snapshot helpers. It compiles the same isolated Java source
graph as the predecessor with one owner for each source and no
classfile overlay.

The previous private bootstrap handoff publishes the graph, immutable
installed module inventory and the graph-local identity maps together.
Canonical wrappers are cached under the graph lock. Each module caches
its member Tuple and dependency snapshot under its own lock. These
wrappers keep the original Module, Package and Import equality, hash,
rendering and descriptors. The checked Identifiable defaults are
recorded as identity comparison and identity hash bridges over the
original declarations. The native overrides keep their value semantics.

The boot module is identified by the verified provider already installed
by the graph. Only its actual JDK package names and unqualified exports
populate the semantic package list. Its packages have no Ceylon Unit
or class holder. Language-module package/import navigation calls the
original native lookup through the installed semantic model. Direct and
imported package lookup can reach the same boot Package wrapper through
different paths. Module find uses only available installed identities
and their exact declared coordinates. The default query uses the
installed default-module flag. The current graph has neither a default
module nor a provider field for the `java.base` import.

The original two-argument Util sequence helper constructs the member
Tuple and preserves its per-position native descriptors. The two
selected reference snapshot sites feed their populated prefix through
the existing Tuple/List iterator adapter into checked Iterable.sequence.
Only the exact registered Module and Import descriptors extend the
selected native Array component admission. The native copy and
materializer supply ArraySequence for nonempty input and canonical
Empty for zero dependencies.

The wrappers use the actual binary descriptor-holder classes for
annotation evidence. The projected Metamodel predicate retains the
original general, constrained-bottom and typed mirror paths, including
the defining-loader lookup and the two-argument ModelError path through
the existing Util.rethrow. Prior incomplete applied-metamodel
diagnostics retain their existing refusal path. The registered Ceylon
caller supports `annotated<Annotation>()`. Typed mirror and constrained
variant checks execute the real Java bridge. Package member queries,
annotation construction and the wider declaration/metamodel surfaces
remain subsequent scope.

The compile entry points admit the checked singleton, concrete
declaration interfaces and their public Sequential carriers under the
authenticated combined index. Local lookup uses the original model
declaration identities and the published native reference carrier, with
optional narrowing, exact Ceylon argument evaluation order and direct
JVM dispatch. Separate Ceylon signatures use the real interface
types and do not embed the runtime. The prior selected profiles and
previously registered artifact indices remain supported.

[Native pins and adaptation inventory](../../IMPORTS.md#m2386-registered-declaration-containers) · [Usage](../../docs/usage/jvm-language-library.md#registered-declaration-containers)

## 2026-11-27 clean validation and growth

The focused offline run passed the existing registered integration and
selected linkage cases. The registered case compiles ordinary Ceylon and
a separate source library, verifies their native and interface
invocations, and checks same-loader Java actuals in both registration
forms. The earlier graph, type, mixed numeric, Map, Summary and key-view
witnesses run in the same test.

The following command used Temurin 25.0.4.1+1 and Gradle 9.2.1 on
Windows 11. The wrapper exited 0 in 724.8287802 seconds, with CLI last.
All 694 predecessor IDs ran freshly. The 99 CLI, 421 JVM and 174
typechecker tests passed with zero failures, errors or skips. The
overnight batch override covers the 94.8287802 seconds above 630.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 1,118 frozen build and test inputs match SHA-256
`ea16630bf643917dc2d88c7e8340c7c6af5a1c5dc800f247348a667ad79d90b9`.
The wrapper, fresh XML, identities and growth comparison are under
`build/m238-6/completion/`.

| Clean measurement | M229 | M236.9 round 2 | M236.10 round 2 | M238.6 |
| --- | ---: | ---: | ---: | ---: |
| Wrapper seconds | 569.192 | 612.871 | 709.546 | 724.829 |
| Registered integration case seconds | 33.093 | 67.378 | 85.575 | 87.278 |
| Selected linkage case seconds | 13.821 | 24.554 | 31.318 | 30.765 |

The immediate wrapper change is +15.2823794 seconds. The registered
case grew 1.703 seconds, the byte-identical selected control fell
0.553, and the other CLI command cases grew 13.804 summed seconds.
That class started 0.272 seconds later and its final wrapper tail
grew 0.057 seconds. The unchanged comparison groups grew 13.837
summed seconds for CLI, 14.399 for JVM and 3.084 for the typechecker.
The suites overlap. No immediate runtime-growth screen fired.

Against M229 the wrapper is +155.6369983 seconds. The two expanded
test families account for 71.129 summed case seconds in that comparison.
The wider CLI, JVM and checker controls also carry substantial inherited
growth. Relative to M236.9, the selected-product case still crosses
the cumulative case threshold despite using the exact same selected
archive and taking less time than M236.10. Keep the full coverage and
the batch cap exception in the record.

## Reproducible product and strict execution

Two separate 262-file verified exports rebuilt the same source-only
archive without a runtime or build dependency on the sibling checkout.
Its JAR SHA-256 is
`67c03080f3a419a3c5b93052236929d9f414ff6dbc5f3dee27f0ae3d839c87c7`.
The 61,238-byte index authenticates 506 payloads and has SHA-256
`9b8c8516507fa8acfaffb00a734b4417989516cdb766b22d47a0b2a95482b224`.
The combined artifact has 430 classfiles. All 418 predecessor JVM
owners remain present. Of these, 406 retain exact class bytes and 12
changed shared classes retain all predecessor public and protected
fields and descriptors, including staticness. The extra owners
are six checked interfaces, the native holder, three native
wrappers, original ModelError and the original Nullable annotation.
The 138-row declaration-container record includes 52 parsed native
members, 25 checked/native refinement connections and ten deferred
checked methods.

A separate javac invocation reproduced `modules_.class` and
`ModelError.class` byte-for-byte from their whole original files. The
raw native sources and Nullable also matched the pinned upstream Git
blobs. The authenticated index matches every entry and the exact
expanded image. Repository whitespace checks report the original
whitespace in the byte-preserved native copies and Util excerpt.

The relocated ordinary Ceylon application and the separately
compiled library used the actual Module, Package and Import JVM
interfaces, with no runtime copies. The typed Java actuals checked
stable identity within each loader and isolation between two
registrations, original string/equality/hash behavior, six language
packages, actual java.base export flags, the sole import, and the
member and snapshot sequence representations and descriptors.
They also exercised constrained-bottom annotation filtering,
typed mirror loading and the original ModelError for a missing mirror.

The mixed 46-line ordinary witness and the typed Nothing, Entry,
Map, Summary, Set, and numeric witnesses passed with the matching JAR
and directory registrations. Archived M236.10 typed applications
and observers replayed with their matching artifacts in both forms.
The current and archived launchers reject exchanged artifacts. A
changed Package.class, a changed declaration ledger and a changed
pinned ImportImpl source all failed before publication or registration.
The native module queries also failed before the graph was installed.

The exact commands, artifact and class deltas, index, source checks
and javap output are under `build/m238-6/repro/`. The checked
predecessor ABI audit is `build/m238-6/abi-audit.log`.

Three alternating matched phase pairs rebuilt the exact predecessor
and candidate archives and the byte-identical selected control.
The sum of phase medians increased 0.354329 seconds. The whole
registered build added 0.260861 seconds for the checked owner and
native source projection, and the separate Ceylon caller added
0.100177 seconds. The Java witness compile and strict two-loader
observer added 0.047487 and 0.036829 seconds. The selected build
took 0.112205 fewer seconds. The new coverage uses the existing
compilation and launch processes. The paired measurements localize
the added work and account for the much wider clean-run change in
conjunction with the unchanged controls. See
`build/m238-6/matched phases/comparisons.json`.

A separate typed Java witness also exercised a positive
`$annotations$` mirror loaded by its defining application loader,
the sequenced and constrained-bottom true branches, and the
optional-bottom false branch in both registration forms.
See `build/m238-6/strict-sequenced.log`.

## 2026-11-27 round 2 ledger repair

Independent round 1 found that the key-view emitter read the shared
allocation list through its final length when writing the ledger.
The declaration-container writer runs later and added 43 unrelated
rows to that previous record. The key-view emitter now snapshots
its contributions and calls as it finishes emission. The existing
registered integration case checks the exact predecessor ledger
SHA-256 and its 163 data rows.

The exact M236.10 ledger is 26,394 bytes at SHA-256
`8e92fcccabeb9a746520846c69e5dc300e0fd663fb833ebcfbe9e2f703b143ff`.
The round-one copy had 206 rows and SHA-256
`31471aceab308ca51199c2b626c1458fff08875bb138f8a3c9bfc517b8fed9ad`.
The repaired authenticated index replaces that one record's length
and digest. Its SHA-256 is
`c4c559fa077d8629d2179f169ea720829065c37434bb141f211f81e4bdcca154`.
Both focused CLI cases passed with the repaired, pinned product.

The frozen clean offline wrapper exited 0 in 723.7733123 seconds.
All 694 predecessor IDs ran freshly, with 99 CLI, 421 JVM and
174 typechecker cases and zero failures, errors or skips. CLI finished
last. The batch cap exception covers 93.7733123 seconds. All 1,118
working and staged build and fixture inputs match SHA-256
`46d7e632a6467df285e29629228f8a6bc23af5fac79c0b9f6d646fe04ea3915a`
at `e561a12673349c2242ff93fa6be2f3b256fa5f20`.

The wrapper took 1.0554679 fewer seconds than round one, and the
registration and selected control changed +0.036 and -0.287 seconds.
Against M236.10, the wrapper grew 14.2269115 seconds, registration
grew 1.739 and selected linkage fell 0.840. Other CLI command
cases grew 14.902 summed seconds. The command class started 1.617
seconds later and its final wrapper tail fell 3.206 seconds. No
immediate screen fired. The cumulative wrapper delta is +154.5815304
seconds from M229; the two expanded cases account for 70.878 summed
case seconds in that comparison, alongside larger unchanged control
groups. Both full rounds retain all predecessor coverage.

Two fresh 262-file exports produced the same 506-payload JAR at
SHA-256
`2ab7b865306592bc022853063ef7fe9d5f56c9667f87052f3eb3c04cc3a2ba5d`.
The predecessor key-view ledger matches byte-for-byte. Comparing
against the round-one product found exactly two changed archive
entries, the key-view ledger and the authenticated entry index.
All 430 runtime classfiles and all other payloads match round one.
The 138-row declaration-container ledger and the original holder
and ModelError classfiles retain their verified bytes.

The ordinary, separate Ceylon and typed Java witnesses passed with
the repaired JAR and exact expanded directory. The archived M236.10
paths and mismatched-index refusals replayed in both forms.
Changed-class, changed-ledger and changed-raw-source checks retained
their refusal paths. The original holder refused all queries before
graph installation. The retained logs, exported inputs and class
comparisons are under `build/m238-6/round-2/repro/`.

Three alternating matched pairs rebuilt both rounds' exact indexed
artifacts and the byte-identical selected control. The sum of phase
medians fell 0.250336 seconds, including 0.106339 fewer seconds
for the registered source build and 0.017443 fewer for the selected
build. The strict two-loader observer changed +0.001047 seconds.
The witness set and execution layout stayed the same. The separately
typed sequenced-mirror probe also passed with both repaired inputs.
See `build/m238-6/round-2/matched phases/comparisons.json` and
`build/m238-6/round-2/strict-sequenced.log`.

## 2026-11-27 independent review round 2

**APPROVED.** Independent review reverified the 1,118 input hashes and
both reproduced runtime products. The repaired 163-row key-view ledger
is byte-identical to M236.10. Only that ledger and its authenticated
index differ from round one. All 430 runtime classfiles and all 138
declaration-container ledger rows retain their previously reviewed bytes.
The separate ordinary Ceylon verification and nine independent strict
replays passed. Review accepted all 694 fresh passing tests in
723.7733123 seconds under the overnight timing override and the
matched phase median sum change of -0.250336 seconds from round one.

## 2026-11-27 closure

The working tree and index matched SHA-256
`46d7e632a6467df285e29629228f8a6bc23af5fac79c0b9f6d646fe04ea3915a`
at `e561a12673349c2242ff93fa6be2f3b256fa5f20`. M238.6 closes the
registered modules singleton, native declaration containers and their
selected query, annotation and sequence paths. M238.7 is next for
registered type parameter maps. The M236, M237 and M238 envelopes
and full R4.2 remain open.
