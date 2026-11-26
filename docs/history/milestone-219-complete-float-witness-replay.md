# M219 complete Float witness replay

## 2026-11-26 Implementation

M219 extends the maintained Float transport case at baseline
`38d9a83e4e6b8f683f46b859e8804ccfef3681b0`. The new test-only prelude in
the aggregate chain invokes the existing combined numeric and Float
adapter. The original observation bodies and Float compilation controls
are unchanged. Scalar and combined application classes, the runtime and
the separate libraries are built before relocation. The external adapter
uses the separately compiled Ceylon producer and consumer. The combined
fixture receives exactly four launcher class files from the same build's
scalar package after checking the runtime index fingerprint and class
collisions.

The focused test command ran the existing Float and Byte families
successfully. The expanded Float test used 22.724 seconds and the
unchanged Byte test used 26.138. The predecessor Byte case still builds
and verifies the exact `--float-aggregates` product, including the
located `PairExtrema.ceylon:6:` refusal. The maintained Float test checks
the new 377-line oracle under both JAR launchers along with the selected
native ABI, direct compiler slots, separate caller and runtime owner
origins, and existing negative controls.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
~~~

[Approved replay contract](../../specs/r4-complete-witness-replay.md)

## 2026-11-26 Independent source-only rebuilds

Run from the repository root with provisioned offline Gradle dependencies
and JDK 25. The output directory must be new. At the working-tree freeze,
the replay overlaid only the manifest-verified M219 test inputs and replay
driver on the exact source archive. After closure, the same command can
use the committed source without either input override.

~~~powershell
python scripts/replay-r4-witnesses.py build/m219/replay --commit 38d9a83e4e6b8f683f46b859e8804ccfef3681b0 --manifest build/m219/completion/inputs-before.json
~~~

Two fresh source roots, each with its own Gradle project cache, staged the
compiler with `:cli:prepareCompiler --offline --no-build-cache --console=plain
--max-workers=4 --no-daemon`. Both started without project outputs or a
sibling legacy checkout. Each used its own staged compiler, an empty Java
home directory and explicit local language artifacts. All 16 relocated
application JVMs limited modules to `java.base`, enabled full verification
and used only explicit application and runtime paths.

The scalar retained 41 lines at normalized LF SHA-256
`218f032dba19a7dac905146b90efc0d000b0348208ae01ed8e8e8a599c70b16b`.
The combined ordinary and registered runs matched the original 70 lines
and exactly 307 new Float observations, normalized LF SHA-256
`7fb150c762d77c687d4424b3486d1271328aa08faad834f5129376cbf84d9a96`.
Both outputs matched in the directory and JAR forms of both source builds.
The files include 57 scalar classes, 180 combined classes, identical
generated sources, source maps and native origins, and the ordered class
and declaration payloads of five separate Ceylon source libraries. The
Float producer has eight classes and the Float consumer has 18. Application
ZIP packaging compares entry order and payload bytes. Runtime JARs compare
byte for byte. Separate Byte, Float and Number observers passed for both
rebuilds, with the combined adapter enforcing defining class loader and
origin for the program, traversal and runtime owners in every mode.

Staged compiler archives matched in entry names and order. Apart from two
ANTLR grammar path constants, their payload bytes matched too. The first
probe identified absolute paths in the compiled `getGrammarFileName`
methods of `CeylonLexer` and `CeylonParser`. The final driver records the
raw class digests and requires exact agreement after replacing only the
one path constant in each affected compiler class. All runtime and witness
comparisons use the unadjusted outputs of the original stages.

### Runtime inventory and refusal evidence

The two independently published complete runtime archives have SHA-256
`dea7377efb25db3efbe9307dc3f105caf126a4c7695b1d57363a93e31a8dcfb5`
and 160 entries, consisting of 114 classes and 46 resources. All 159
non-index payloads match their entries by size and hash. The source ledger
contains 104 rows, including 70 checked directly against isolated source
files and 34 upstream attribution rows. The pinned `Float.ceylon`,
`parseFloat.ceylon`, `formatFloat.ceylon` and imported native
`Float.complete` retain their verified source bytes. The original native
JVM method inventory has 118 descriptors including 18 bridges. The four
Fenix extensions remain, and all 38 checked slots in the current owner
binding correspond to actual descriptors. The Java owner includes the
recorded M217 iterator minimum correction and Fenix adaptations. The
original checked early returns remain tracked after R6.

Each rebuild republished the genuine M203 predecessor at its exact old
digest. The complete runtime adds 31 entries, changes 14, removes the old
Float aggregate binding record and retains 115 entry payloads. The current
75-row omission ledger removes only the former Float source linkage row
from the initial complete owner. Restoring that row and corresponding entry
index row reproduced both historical ledger digests. The current runtime
retains non-Float scope limits and wider compiler and library omissions.

The first rebuild separately refused an absent archive, a removed owner,
a conflicting explicit dependency, a changed Float class, a changed
complete-owner binding and a reindexed changed binding. Every compiler
refusal left the output absent. The registration-compatible negative
cases also failed before the application printed anything for both
directory and JAR launches. The reserved-name conflict is a compiler
dependency admission check. All 266 protected artifact and output
digests were unchanged after each negative. The commands, results,
class and resource inventories, exact digests and raw logs are in
`build/m219/replay/`.

The archived M203 and M218f launch outputs were also compared directly.
The unchanged 70-line M203 prefix has LF SHA-256
`f2ba95a8a9db9a8664eb956ae0b7b675feddb2d0f2233ca7a5d39a3dc8cd735d`
and the 307-line M218f suffix has SHA-256
`ad5d427aefb447f9a859d14470f25c1d28c57f7694ed41f4c8d2ed219a585ea1`.
Their exact concatenation matches the relocated combined output, and
the relocated scalar output matches archived M203. The direct
comparison is in `build/m219/replay/historical-oracles.json`.


## 2026-11-26 Fresh incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The exact wrapper exited 0 in **527.1085555 seconds**. All 688 tests ran
freshly and passed with no failures, errors or skips. Test identities
are unchanged. This includes 96 CLI, 421 JVM and 171 typechecker tests.
The host was Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1,
Gradle 9.2.1 and four workers. All 881 frozen inputs retained SHA-256
`a99dabff33ea58be6ffc6ea67137841f83c0442c3c8e6aebf5d0c1f75924b5d5`.
The five reviewed document hashes also match.

The first CLI case began at +1.626 seconds, with the checker
starting at +1.655 and the first JVM suite at
+1.640. The CLI suite finished last. The equivalent M203
incremental wrapper used 527.9467171 seconds (-0.838
seconds change). The wrapper did not cross the growth threshold. M218f used the clean completion command,
so its wrapper is not a direct incremental baseline.

| Case seconds | M203 incremental | M219 incremental | Difference |
| :--- | ---: | ---: | ---: |
| Singleton Float transport | 13.935 | 22.041 | +8.106 |
| Singleton Byte transport | 27.553 | 28.070 | +0.517 |
| Boxed Float owner | 9.438 | 9.065 | -0.373 |

The accumulated Float case growth needs matched review. The unchanged
Byte and boxed Float cases are companion controls. The command records,
all XML, case identity and timing comparisons are in
`build/m219/completion/`.

## 2026-11-26 Matched runtime growth

`python build/m219/matched.py matched-timing build/m219/completion` ran the
same three cases on the frozen input and repeated once with
`matched-repeat` as the first argument. The M218f comparison uses its
previous matched repeat. The main suite comparison uses the same M203
incremental command and remains 0.838 seconds faster overall. The M218f
clean Float case is context for the local case cost only.

| Matched seconds | M203 | M218f repeat | M219 first | M219 repeat |
| :--- | ---: | ---: | ---: | ---: |
| Wrapper | 49.706 | 57.133 | 59.316 | 58.632 |
| Singleton Float transport | 14.252 | 21.182 | 23.250 | 22.455 |
| Singleton Byte transport | 25.624 | 25.996 | 26.167 | 26.275 |
| Boxed Float owner | 8.264 | 8.327 | 8.303 | 8.336 |

The Float case crosses the cumulative threshold by 8.203–8.998 seconds
in the matched comparison. M218f already reconciled 6.930–7.275 seconds
against M203 for separately compiled transport, full native owner and
binding verification, and the maintained semantic and artifact checks.
M219 retains those operations. It adds construction of the full scalar
witness against the same complete runtime, one adapter source in the
existing isolated Javac invocation, a larger combined Ceylon application,
the guarded copies and 20 new combined output lines. The script's two
independent build stages and extra launch forms are separate from the
integrated test timings.
[Prior timing reconciliation](milestone-218f-reified-float-absence.md#2026-11-26-matched-runtime-growth)

Same-stage reversed input order measured 0.972632 seconds for the new
full scalar compile and 0.035146 seconds for the expanded combined compile
as warmed medians. The adapter Javac and packaging phases add 0.006586
and 0.002674 seconds. The ordinary, registered and Float observer JVM
launch differences are 0.023894, 0.013968 and 0.013021 seconds in five
pairs. Measured added work is about 1.068 seconds, close to the 1.082-second
local difference observed in the full suites. The repeated matched case adds
1.273 seconds over the M218f repeat. The remaining 0.205 seconds is smaller
than the unchanged Byte case's 0.279-second change on that same comparison.
The first matched Float sample is 0.795 seconds above the exact-freeze
repeat. M218f itself varied by 0.345 seconds across its two exact-freeze
runs. Against the first M218f sample (21.527), the first M219 residual beyond
measured work is 0.655 seconds, within the new case's repeat spread.

A scratch minimal scalar produces exactly the same four launcher bytes.
Retaining the full input exercises the original scalar witness's
compilation against the complete artifact inside the maintained suite.
The optional two-build replay goes on to execute those exact 41 lines
through all four forms. The local addition therefore has a measured
source and verification cost, with the residual consistent with the
same-candidate observations. All comparison and phase records are in
`build/m219/matched-timing/`, `build/m219/matched-repeat/`, `build/m219/phase/`
and `build/m219/packaging-phase/`.


## 2026-11-26 Independent review round 1

**APPROVED**

The two source-only builds used distinct archive extractions, fresh project caches and all 15 staging tasks each. Independent comparison of the five staged compiler JARs found the same ordered entries. Parsing the JVM constant pools confirmed that the two raw payload differences are the respective checkout path UTF-8 constants in `CeylonLexer` and `CeylonParser`. The rest of those class bytes match. The runtime, generated application files and source maps, independently compiled five Ceylon library payloads and Java observer classes match without normalization.

The independent review compared all 16 relocated JVM launches directly with the archived witnesses. The scalar matches the exact 41-line M203 output. The combined 377 lines concatenate all 70 earlier M203 observations and the exact 307-line Float suffix from M218f. All six separate observer launches agreed. Runtime classpaths and user homes are explicit and use only relocated application, observer, dependency and runtime artifacts. The directory and packed class inventories contain 57 scalar and 180 combined classes. Both builds copy the same four guarded launcher classes from their own scalar application, and the launcher class contains the matching index fingerprint. The original Float adapter verifies defining loaders and code origins for the program, stream, cursor, boxes and canonical Finished.

Two additional isolated registered launches paired each build's original combined application with the other build's byte-identical runtime. A JAR and a class directory in a separate path with Unicode, spaces and a percent sign each produced all 377 lines. Both forms refused the genuine historical complete-owner archive before printing any output. The six recorded negative categories retain their located causes. The compile-time conflicting dependency triggers reserved package admission, and the registration-compatible cases fail at startup. The replay creates no refused output directory. All 266 protected digests match the observed originals. Independent verifier scripts and cross-build launch evidence are in `build/m219/review-round-1/`.

The 160-entry complete runtime reproduces its established digest, with 114 classes and 46 resources and all 159 indexed payload fingerprints validated. The 42 owner binding rows include 38 checked slots backed by actual JVM descriptors. The preserved native owner inventory, original Ceylon bodies and M217 JVM adaptation remain attributable. Direct hash checks covered 70 available source files. The other 34 rows retain upstream attribution. Reconciliation reproduced the historical omission and inventory digests by restoring exactly the removed Float linkage row. Wider library and compiler omissions remain open. The genuine M203 predecessor retains its exact digest and the unchanged maintained Byte case still checks its located missing pair-extrema binding.

The prescribed incremental wrapper completed in 527.1085555 seconds on the exact 881-path freeze `a99dabff33ea58be6ffc6ea67137841f83c0442c3c8e6aebf5d0c1f75924b5d5`. All five reviewed document hashes matched and all 688 tests executed freshly. Every test identity matches M203 and M218f. The first CLI case began at +1.626 seconds while the checker and JVM cases also began within the same interval. The same-command M203 wrapper took 527.9467171 seconds. The Float case is the sole cumulative case flag. It increased from 13.935 to 22.041 seconds, and the latest M218f clean case gives local context at 20.959.

The exact matched Float runs measured 23.250 and 22.455 seconds on identical inputs, a 0.795-second spread. The repeat is 1.273 seconds above M218f and 8.203 above M203. The phase controls assign 1.068 seconds to the new work, dominated by 0.973 seconds to compile the original scalar witness for the actual guarded launcher. The measurement includes expanded combined compilation, adapter javac, app packaging and the genuine positive and observer launches. A trivial scalar source produced the same four launcher bytes and would omit the original scalar body coverage in the integrated case. The measured work matches the 1.082-second local incremental difference against M218f clean context. Same-freeze variation and the unchanged Byte control's 0.279-second movement account for the smaller repeat residual. This reconciles the cumulative Float cost. [Matched timing evidence](#2026-11-26-matched-runtime-growth)

The approved M204–M219 Float batch is complete. The overall R4 library, general binary Ceylon import and registration scope remain open. The original Ceylon min and max early-return corrections remain the approved post-R6 follow-up. [Project plan](../../PLAN.md#post-r6-follow-up)

## 2026-11-26 Closure

M219 and the authorized M204–M219 Float batch closed after independent round
1. The working and staged snapshots matched all 881 reviewed source, build
and fixture paths at manifest SHA-256
`a99dabff33ea58be6ffc6ea67137841f83c0442c3c8e6aebf5d0c1f75924b5d5`.
All five reviewed documents matched before closure. Closure normalized
two line endings in the specification with identical text. The reviewed
specification SHA-256 is
`84903af5f24752603cf9a9f25a3018e9e88c40d62d6fc4f1f02f70ff05bc7efa`
and the committed LF SHA-256 is
`ea516449679fdd5b3ba4b7dfe93bb1cd9a9ad6e0a27945f1dc51a6bbf4946fac`.

The fresh incremental suite passed all 688 tests in 527.1085555 seconds
and the independent review accepted the measured Float case growth. Both
source-only rebuilds reproduced the full verified Float owner, the 160-entry
runtime and the separate libraries. The 16 verified relocated launches
preserved all 41 scalar and 70 combined predecessor observations, with
307 further Float observations in the combined witness.

This closes the agreed Float runtime and source audit. Complete R4 library
declaration selection and mixed runtime inventory, general binary Ceylon
imports and registration of external dependency graphs remain open. The
post-R6 follow-up for the pinned checked Float extrema is unchanged.
[Project plan](../../PLAN.md#post-r6-follow-up)
