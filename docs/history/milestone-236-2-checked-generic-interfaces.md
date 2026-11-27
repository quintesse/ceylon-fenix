# M236.2 checked generic interfaces and native refinement

## 2026-11-27 implementation

The selected runtime allocates the four original interface roots
before resolving their checked applications. The selection boundary
matches each qualified root in its pinned unit. All owner and member
links then use declaration identity. The ordinary `Correspondence`
owner shares a compilation unit with the three mutators and remains
outside the emitted roots.

The generic renderer uses checked type variables and formal members,
with distinct logical types, Java carrier types and erased JVM
descriptors. It records applied cases in source order, maps Ceylon
`Object` to the Java object bound, and keeps `Nothing` as logical
metadata. The existing type printer encodes exact applied parent and
case names. Type variable metadata records position, variance, defaults
and the explicit Key bound. Gettable keeps its checked sealed status
in declaration evidence and uses an implementable JVM interface for
the established native implementor shape.

The bounded formal carrier rule keeps the selected declared-void
instance results as Object. The JavaBean escape applies to a
declared-void formal with one required input whose name starts with
`set` followed by an uppercase letter. This gives `$setIfAssignable`
and preserves the source method name in runtime metadata. The existing
erased-slot guard ignores the return descriptor when detecting a
duplicate. The selected `Array` header restores
`IndexedCorrespondenceMutator<Element>` after checking its type
application and refined member by identity. Its projected native
reference-storage setter retains the original bounds guards. The
setter's existing CONTRACT row still binds the direct Array method.
The separate generic-interface ledger records the restored parent and
native refinement edge.

The earlier checked attribution ledger and bundled runtime annotations
are reused. The fixed archive profile extends the prior profile and
admits the archived earlier products. The ordinary source-library
emitter, diagnostics and reserved-package policy are unchanged.
Ordinary Correspondence defaults, other owner shapes and the native
Gettable metamodel implementors, including `ValueImpl` and
`ValueConstructorImpl`, remain open.
[Contract](../../specs/r4-checked-generic-interfaces.md) ·
[Provenance](../../IMPORTS.md#m2362-checked-generic-interface-sources) ·
[Inventory](r4-inventory.md#2026-11-27-m2362-checked-generic-interface-checkpoint)

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The two CLI tests passed in 18.392 and 9.055 JUnit seconds. The JVM
rejection and trusted export tests passed. The new rejection probe
checks a separate export from the pinned streams and renames its
checked Gettable formal to produce a real erased slot collision
against the existing generic setter. The production emission stage
raises the collision before returning JVM sources. The existing
staged input is byte-identical and no product is published. JVM test
resources use the same pinned files as the frontend and CLI tests.
See `build/m236-2/focused-final.log` and `build/m236-2/focused-*.xml`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **578.50318 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. The 99 CLI, 421 JVM and 174 checker cases passed with
zero failures, errors or skips. All 694 identities match M237.1,
M236.1 and M229.

All 987 frozen build and fixture inputs match before and after the
clean check at SHA-256
`d7e7cabc8a45e63efddf740a57e4c9b3967378ec2f0d3ba3562dd69633af2314`
on base `b6fb1b875b26360b563b160e0d8176f058ffb31f`. The wrapper log,
task timeline, XML, case identity comparison and manifests are in
`build/m236-2/completion/`.
[Feedback history](development-feedback.md#2026-11-27-m2362-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper spent 3.849 seconds less than M237.1 (−0.66%),
7.654 seconds more than M236.1 (+1.34%) and 9.311 seconds more
than the M229 batch baseline (+1.64%). CLI finished last in all four
runs. The expanded CLI case adds the generic observer to the existing
separate Java compilation and relocated process. The JVM rejection
case adds a checked export and isolated formal allocation probe.
Neither the overall nor any individual growth threshold triggered.

| Group | Cases | M229 JUnit seconds | M236.1 JUnit seconds | M237.1 JUnit seconds | M236.2 JUnit seconds | Median change to M237.1 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 17.426 | 18.253 | 18.484 | +0.231 |
| Expanded JVM collision | 1 | 4.551 | 4.762 | 4.891 | 7.572 | +2.681 |
| Unchanged CLI | 98 | 538.289 | 536.315 | 546.287 | 542.129 | −0.0015 |
| Unchanged JVM controls | 419 | 753.716 | 756.469 | 761.694 | 757.752 | −0.005 |
| Unchanged checker | 174 | 111.308 | 110.292 | 113.759 | 111.881 | −0.001 |

The JVM controls exclude the earlier native-input rejection case for
comparison with the M237.1 growth grouping. That case took 0.017 seconds
here versus 0.018, 0.004 and 0.004. The maximum absolute differences for
the five unchanged selected linkage peers were 0.767 seconds to M237.1,
0.332 seconds to M236.1 and 0.523 seconds to M229. JUnit group totals
sum overlapping forks. See `build/m236-2/completion/timing.json` for
the detailed comparison.
[M237.1 baseline](milestone-237-1-native-source-foundation.md#2026-11-27-runtime-growth-review) ·
[M236.1 baseline](milestone-236-1-checked-emission-foundation.md#2026-11-27-round-2-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m236-2/repro.py
~~~

Two independent exports each verify all 257 original pinned streams
from bundled resources. Both builds use the selected builder from an
isolated working directory with explicit local inputs. They took
7.296 and 6.620 seconds and produced identical JAR and report bytes.
Each archive contains 144 classes and 37 resources, with all 180
indexed payload sizes and hashes independently verified.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `73b9d5581138c16e6139017b149dd0017a35ceb051c1329d872548233bb53e7e` |
| `selection.tsv` | `06d90bb5ff82aa6082cfc2cb2446ae6f9099ccaf3cb63e0a2a64d5fd3dd3724c` |

Four interfaces and the new binding ledger account for all new
entries. The Array class and three archive records account for the
only changed prior payloads. The old and new native Array setter
instructions and resolved constant-pool targets match. All other class
bytes, component licenses, prior family ledgers, all 257 source rows,
116 platform uses with 29 emitted, three shortcut attestations and the
eight full wrapper source outputs match M237.1.

Only 16 of 2,198 branch rows change, all from omitted to emitted Ceylon
sites. The report accounts for 125 emitted occurrences across
dispositions and 1,481 omitted CEYLON occurrences. The original
Correspondence owner stays omitted and the existing Array.set native
CONTRACT row is byte-identical. The ordered cases, parameter defaults,
bounds, formal slots and Array's native edge join through the new
ledger. See `build/m236-2/repro.log`, `repro/branch-delta.tsv`
and `repro/array-set-bytecode.txt`.

## 2026-11-27 relocated replay and frontend boundary

~~~powershell
pwsh -NoProfile -File build/m236-2/replay.ps1
pwsh -NoProfile -File build/m236-2/inspect.ps1
~~~

The separate Java observer compiled with the selected runtime as the
sole classpath input, and the packaged consumer verified its own and
the runtime owners' distinct JAR origins after relocation. Its
finite producer creates a real nullable Integer Array. Calls through
the indexed interface and directly against Array each return null
and update the same live array and previously obtained tail. The
negative and past-end index exceptions preserve both native messages
and storage. The typed fixture exercises the three Gettable methods
and the keyed formal with distinct reference types, boxed identity and
null item values. Reflection confirms the actual generic applications
and the runtime-retained metadata.

Caller disassembly records `invokeinterface` and `invokevirtual`
against the same erased native setter descriptor. Runtime disassembly
records the abstract members, generic signatures and annotations.
The ordinary frontend rejects an application declaration satisfying
Gettable from a different module. The selected and archived category,
sequence, native helper and ordinary Array witnesses passed under
`-Xverify:all --limit-modules java.base`.
See `build/m236-2/replay.log`, `interfaces-bytecode.txt`,
`observer-bytecode.txt` and `sealed-frontend.log`.

## 2026-11-27 independent review handoff

The candidate uses the approved M236.2 contract at M237.1
`b6fb1b875b26360b563b160e0d8176f058ffb31f`. Review can reuse the clean
suite evidence when the 987 code, build and fixture bytes agree with
`build/m236-2/completion/inputs-before.json` and
`inputs-after.json`. The two verified runtime builds and their
reports are under `build/m236-2/repro/`.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 987 input hashes and recounted
694 fresh tests with identical identifiers and zero failures, errors
or skips. The clean run took 578.50318 seconds and triggered no
runtime-growth threshold.

Both runtime builds, all 180 indexed payloads in each archive, eight
full generated wrapper sources and four upstream source pins were
verified. Strict replay passed for the combined and separate Java
consumers. An independently compiled probe checked the runtime
annotations, generic signatures, method-handle dispatch, native Array
mutation and bounds behavior. The reviewer also verified the ordinary
compiler's JVM void convention and sealed-module enforcement.
Independent probe sources and artifacts are under
`build/m236-2/review-round-1/`.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The working tree and index match the independently approved 987-input
manifest
`d7e7cabc8a45e63efddf740a57e4c9b3967378ec2f0d3ba3562dd69633af2314`
on base `b6fb1b875b26360b563b160e0d8176f058ffb31f`. M236.2 closes the
four selected checked generic interfaces and the native Array
refinement. The M236 envelope remains open. M237.2 native metadata
definitions are next, with M236.3 and M238.1 pending.
