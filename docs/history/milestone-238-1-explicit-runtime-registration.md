# M238.1 explicit runtime registration

## 2026-11-27 implementation

The existing generated launcher admits the verified descriptor-bearing
language JAR and its exact expanded directory. JAR enumeration and
directory traversal feed one authenticated entry verifier. The compiler
embeds the exact index length and SHA-256 from the verified compilation
artifact. The descriptor witness index is 11,948 bytes. The exact
compiler-supplied length bounds reads without imposing the former
fixed 64 KiB ceiling on a later larger selected target.

The expanded path checks each index ancestor in order before opening
the index file. After authenticating the index, it walks only declared
directory prefixes and compares actual entry names by exact spelling.
Nonregular entries and linked or redirected paths are refused. Each
accepted file read is bounded by its pinned length plus one. Relative
names, payload bytes and descriptors are validated before the
registration and its loader are returned. Ceylon package facts remain
separate from JVM loader ownership.

The caller keeps the explicit local directory tree stable during
registration. The existing link and junction checks and pinned
payload digests apply while the snapshot is captured. The snapshot
isolates later disk changes. Concurrent replacement of path
components falls outside the reviewed registration contract.

The runtime loader uses snapshot bytes and the canonical artifact root
as its code source. A failed recheck and a conflicting root leave the
active snapshot usable. The application uses its own loader with that
runtime loader as parent. The generated launcher remains self-contained
on `java.base`. The compiler's `--language-runtime` argument still
uses the verified JAR. Plain classpath launch and the earlier Float
and mixed selected runtime witnesses retain their entry points.
[Contract](../../specs/r4-explicit-runtime-registration.md) ·
[Usage](../../docs/usage/jvm-language-library.md#launch-with-explicit-language-runtime-registration) ·
[Inventory](r4-inventory.md#2026-11-27-m2381-explicit-runtime-registration)

This checkpoint establishes one explicit language artifact per
registration. Real Ceylon model registration, multiple modules and
dependency linking, reflective type identity and the metamodel and
serialization cycles remain open.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :cli:prepareCompiler --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

All four focused cases passed. The final combined registration check
passed in 35.115 JUnit seconds after adding explicit directory index
and extra resource refusals. One application compilation supplies both
registered launches. A single shared Java observer checks the physical
forms, alternate and mutated roots, loader ownership and preserved
snapshots. The Float combined replay copies the complete launcher
family and checks both embedded index constants against its own runtime.
See `build/m238-1/focused.log`, `focused-final.log` and focused XML.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **582.9829674 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. All 99 CLI, 421 JVM and 174 checker
tests passed with zero failures, errors or skips. The 694 identities
match M236.3, M237.2 and M229. CLI finished last.

The 1,038 code, build and fixture inputs match before and after at
SHA-256 `b330ca136eafcb1f35dff62720d6a12c0e5d2e8eac30f9e1b4bc1e3db0499302`
on base `8fb3d5b05dc593b5e0ffb7d9fc58c5c06213a4a5`. See the manifest,
wrapper log, task timeline, test XML and identities in
`build/m238-1/completion/`.
[Feedback history](development-feedback.md#2026-11-27-m2381-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 8.338 seconds longer than M236.3 (+1.45%), 7.911
seconds longer than M237.2 (+1.38%) and 13.791 seconds longer than
M229 (+2.42%). None of those comparisons met the wrapper threshold.
The expanded registration case adds the second strict application
launch, two separate refusal launches and shared directory, loader
and mutation probes. It increased 3.253 seconds from M236.3 and
3.913 seconds from M229. Both increases are below the case threshold.

| Group | Cases | M229 JUnit seconds | M237.2 JUnit seconds | M236.3 JUnit seconds | M238.1 JUnit seconds | Median change to M236.3 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Expanded combined registration | 1 | 33.093 | 33.110 | 33.753 | 37.006 | +3.253 |
| Existing selected linkage | 1 | 13.821 | 19.206 | 19.294 | 19.535 | +0.241 |
| Other unchanged CLI cases | 97 | 505.196 | 504.922 | 503.803 | 506.668 | +0.001 |
| Unchanged JVM controls | 419 | 753.716 | 752.187 | 751.158 | 760.989 | +0.006 |
| Unchanged checker | 174 | 111.308 | 110.952 | 110.448 | 111.826 | +0.002 |

The other two JVM controls are the existing collision and native-input
rejection cases. Their M238.1 times were 7.556 and 0.045 seconds,
versus 7.323 and 0.045 at M236.3. Four unchanged linkage peers moved
by at most 0.115 seconds against M236.3, 0.267 against M237.2 and
0.282 against M229. JUnit group totals sum across overlapping forks.

The existing selected linkage case retains its cumulative batch
flag at +5.714 seconds (+41.34%). M236.3 already accounted for 5.473
seconds of that increase. The M237.2 cumulative phase review accounted
for roughly 4.423 seconds of earlier required fixture growth. The
selected artifact, report and witness inputs are unchanged by the
registration work, and this descriptor-free path emits no registered
launcher. The marginal 0.241 seconds is within the observed linkage
peer range against the batch baseline. The existing coverage is
retained.

Seven rotating strict launch samples measured a median of 0.215
seconds for the M236.3 JAR, 0.217 for the M238.1 JAR and 0.329
for the expanded directory. The samples use the same runtime payload
and exact Ceylon witness. See `build/m238-1/completion/timing.json`
and `build/m238-1/phase-timing.json`.
[M236.3 baseline](milestone-236-3-checked-boolean-stream-holders.md#2026-11-27-runtime-growth-review) ·
[M237.2 review](milestone-237-2-native-metadata-foundation.md#2026-11-27-independent-review-round-1) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducibility and strict relocation

~~~powershell
python build/m238-1/repro.py
python build/m238-1/phase-timing.py
~~~

Two independent source-only descriptor product builds took 3.729 and
3.636 seconds. Both match SHA-256
`4a7bce448e41d4c81a30c321c07cd8a294a0c7cefda3917394c1bf6fc2bb1849`.
All 107 indexed payload sizes and hashes verified in each. The
11,948-byte authenticated index matches SHA-256
`192bf7f89f3765da33244abe4b2711ce67e9e3edf72eb7de96be913b9f1763f4`.
The expanded directory matches the archive entry set, including
the index itself. A separate JAR with explicit empty directory
entries for authenticated prefixes also passed.

The combined witness compiled once with the verified JAR. The
application, JAR and expanded runtime were relocated to an isolated
directory. Both registered forms reproduced all 46 oracle lines
under `-Xverify:all --limit-modules java.base` with only the
application on the JVM classpath. Plain classpath launch passed,
and all 35 ordinary application classfiles match M236.3.

The independent Java probe confirmed the module and package facts,
class code sources, per-loader singleton identity, exact misses,
conflict refusal and unreplaced class, descriptor and resource bytes
after changing an expanded copy. The replay created actual Windows
junctions at the allowed index and class directory prefixes pointing
outside the supplied root. Both were refused with exit 2 and empty
application output. Maintained tests also reject absent roots or
entries, extra files and directories, case aliases, duplicate ZIP
entries, changed payloads and substituted indexes.

Compile-time directory input was refused before publication. A
fresh rebuild of the descriptor-free selected product reproduced
the prior JAR and report byte for byte, and an application compiled
against it has no registered launcher. See `build/m238-1/repro.log`.

## 2026-11-27 independent review handoff

Review at `8fb3d5b05dc593b5e0ffb7d9fc58c5c06213a4a5`. The
1,038-input manifest under `build/m238-1/completion/` verifies the
frozen working and staged inputs. The two descriptor archives are in
`build/m238-1/repro/isolated launch/` and
`build/m238-1/repro/second input/`. The strict replay includes the
same compiled Ceylon application, expanded runtime, archived runtime
and independent loader/snapshot probe.

## 2026-11-27 independent review round 1

**APPROVED.** A fresh independent reviewer verified all 1,038 frozen
inputs and confirmed the 694 passing test identities, the
582.9829674-second clean run and the timing disposition. The
registration case increased by 3.253 seconds. The earlier selected
linkage case retained its cumulative 5.714-second increase against
M229 and moved by 0.241 seconds against M236.3.

The review checked both 107-payload archives, their authenticated
index and exact expanded image, and the strict 46-line replays.
Usage and the specification record the reviewed stable-tree
requirement. The earlier review session ended before a verdict.

## 2026-11-27 closure

The working tree and index match the reviewed 1,038 build and
fixture inputs at manifest SHA-256
`b330ca136eafcb1f35dff62720d6a12c0e5d2e8eac30f9e1b4bc1e3db0499302`
on base `8fb3d5b05dc593b5e0ffb7d9fc58c5c06213a4a5`. M238.1 closes
verified registration from an explicit JAR or exact expanded
directory. The broader M238 model and runtime work remains open.
M237.3 is next and M238.2 is pending.
