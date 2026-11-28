# M238.10 registered open nominal types

## 2026-11-28 implementation

Base `f661efa660becdce0fdea3333ff1c83b25036803`.
[Specification](../../specs/r4-registered-open-nominal-types.md)

The common checked owner graph allocates four open interfaces and the
inherited TypedDeclaration.openType formal. Original native producers
resolve registered Class, Interface and TypeParameter semantic
identities. The model checks and installs the checked source hierarchy
before publishing it. It reuses the earlier graph's Character,
Singleton, Iterator and Anything identities and supplies Object and
the declaration-only ancestor edges without adding physical class
or constructor entries.

The verified hierarchy is emitted from the checked declaration graph
with separate owner and ordered parameter rows. It records actual
extended types, substituted satisfied type recipes, parameter
variance, defaults and bounds. The registered launcher checks the
ledger's source digests and supplies it to the installed graph. The
graph checks its build-derived digest and validates each reused
owner, Unit and parameter identity. Its scope guard permits direct
lazy wrappers before authorizing initialization. The mandatory
Sequence view can expose its real Iterable<Element,Nothing> direct
edge without initializing that edge's own maps.

All four native files retain their pinned source and license bytes in
the export. The refined Class and Interface compile whole. The
common source uses the existing registered declaration cache and a
scope check before the original lazy body. The variable uses the same
cache and validates the producing parameter identity. The projected
Metamodel restores the original class, interface, variable, list and
rendering paths. Its rendering adaptation distinguishes the public
Ceylon Package from the Java model Package. The existing checked
Array reference materializer accepts the exact OpenType and declared
variance Tuple descriptors used by the original Map.Items list route.
Individual Tuple values retain their actual element descriptors.
[Imports and adaptations](../../IMPORTS.md#m23810-registered-open-nominal-types)

A standalone focused launch used the verified export, the ordinary
application, the separate Ceylon library and a separately compiled
Java observer. It exercised all four argument getters, exact narrow
faces and both overloads of the restored rendering family. Singleton
and Iterator share the actual Object declaration. Sequence has its
own covariant Element key, a declared Anything default and the
substituted Singleton open variable. A foreign parameter with a copied
scope and Unit fails identity validation. A deeper unadmitted wrapper
refuses calls that would initialize its own maps.

## 2026-11-28 frozen validation and runtime growth

The final integrated registered CLI gate passed in 1m12s. The clean
wrapper exited 0 in 635.8635426 seconds on Windows 11, Temurin
25.0.4.1+1 and Gradle 9.2.1. All 28 tasks executed. CLI finished last
and all 694 prior IDs passed freshly with zero failures, errors or
skips (99 CLI, 421 JVM, 174 typechecker). The batch override covers
the 5.8635426 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The before and after manifests match for 1,167 inputs. SHA-256
`509379b2e7f21539ea9c02838f4b273aa0c57e8c79d90954f338b5afeae535e8`.
The existing registered case adds original open callers, hierarchy
and cache assertions, and an altered ancestor registration refusal.
It keeps the earlier applied, iterable and snapshot cases and adds
no test IDs.

Against closed M236.12 the clean wrapper fell 80.6301439 seconds.
The expanded registered case fell from 89.877 to 78.127 seconds and
the unchanged selected linkage case from 30.743 to 26.248 seconds.
Other unchanged cases in the CLI compile-command class fell 59.496
summed seconds. M229 remains 66.6717607 seconds lower on the wrapper.
The cumulative registered and selected cases are 45.034 and 12.427
seconds above M229, both above the investigation thresholds. These
two cases account for 57.461 seconds of the 63.326-second cumulative
increase in the CLI compile-command class on the critical path. Its
other cases account for 5.866 summed seconds. The matched phase
comparison below separates current work from inherited growth. The
detailed screens and unchanged controls are
in `build/m238-10/completion/timing.json` and
`build/m238-10/critical-path.log`.

## 2026-11-28 source reproduction

Two source-only exports independently produced identical 861,845-byte
JARs, SHA-256
`3f582508266167eecdfd4b32b71364eec18feb6791eb190efc408d365d9aab73`.
Each archive has 572 indexed payloads and 486 classfiles. The
69,825-byte index SHA-256 is
`376f087b74f241a05626ad68f148cb9c08ea5bb875f5babf23182c76a966082a`.
The 12 added payloads comprise four checked interface classes, four
native classes, two hierarchy support classes, and two evidence
ledgers. Of the predecessor payloads, 531 are byte-identical. Fifteen
predecessor classfiles changed for reference-array packing, the formal
open-type slot, registered graph installation or the linked native
open-type implementation. Fifteen predecessor ledger/index payloads
reflect those changed bindings and digests.

The new binding ledger carries actual classfile and source-span
attribution. The authenticated hierarchy ledger contains 26 type rows
and 26 ordered parameter rows. The reproduction script and command
record are `build/m238-10/repro.py` and
`build/m238-10/repro/commands.json` (93 commands).

Relocated ordinary Ceylon, separate Ceylon and typed Java passed
against the exact JAR and its exact expanded directory with JVM
verification and only `java.base`. Archived and fresh predecessor
callers replayed. The verifier checked every class in the 476-owner
predecessor archive; 461 were identical and all public/protected
member names, descriptors and staticness survived across the 15
changed classes. Independent javac of the two whole new native
owners reproduced both packaged classfiles exactly. The four raw
source imports match their pinned upstream blobs. Digest, altered
hierarchy, raw native input and pre-registration negative probes
passed.

## 2026-11-28 matched timing

Three alternating matched pairs rebuilt each profile's exact
registered archive and the same selected archive. The sum of 21
phase medians was 46.470101 seconds for M236.12 and 46.913352
seconds for M238.10 (+0.443251). The largest phase changes were
registered source building (+0.234392), the two authenticated typed
launches (+0.066284), the combined expanded launch (+0.064140), and
typed javac (+0.061065). The separate Ceylon library including the
new open caller changed −0.006984 seconds. The unchanged selected
build control changed −0.092006 seconds.

The registered build authenticates two additional ledgers and
compiles ten new classfiles. The separate Ceylon and Java outputs
run the native maps, paired layout and hierarchy probes with the
earlier observables intact. The small matched increase is consistent
with the additional source and execution work. The much larger clean
change tracks the broad change in unchanged CLI cases. The
historical cumulative screens still track the earlier expanded
registered and selected behavior families.

See `build/m238-10/matched phases/comparisons.json` for individual
samples and medians, and the
[M236.12 closure](milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-closure)
for the preceding matched disposition.

## 2026-11-28 independent review and round two repair

Round one required changes on candidate
`509379b2e7f21539ea9c02838f4b273aa0c57e8c79d90954f338b5afeae535e8`.
Both ordinary compilation and `--library` compilation refused a
direct open subtype test on a map lookup, list index or parameter
default with “Type tests require an exact admitted union case”.
The native variable's public constructor also accepted a distinct
model parameter with the genuine Singleton.Element name, scope
and Unit when the caller initialized it directly.

The shared checked source path recognizes an optional only when it
is exactly the nullable form of one known open carrier. It uses the
existing reference type test for its definite arm, so null does
not match. Wider unions keep the ordinary admission checks. The
registered witness verifies matching and missing values for all
three expressions through both caller entry points.

Native lazy initialization now verifies registered parameter
identity before the original class/interface name lookup. The
original function-container refusal remains. The typed witness
checks direct canonical construction and catches a lookalike at
both declaration lookup and rendering. The generated bytecode
audit verifies the exact call from lazy initialization to the
shared identity guard. The imported raw Java files are unchanged.

### Frozen round two validation

The targeted CLI and JVM tests passed in 1m18s. The same offline
clean command then executed all 28 tasks and exited 0 in
656.9986704 seconds, with CLI the last test task. All 694 test IDs
passed freshly (99 CLI, 421 JVM, 174 typechecker) with zero failures,
errors or skips. The batch override covers the 26.9986704 seconds
over the normal cap. The before and after manifests agree on 1,167
inputs with SHA-256
`5ae932f732872324298d02d40f19bb66663fef11d5ede66d14ad143f952d2f53`.

The clean wrapper rose 21.1351278 seconds from round one, which
triggered a growth review. The registered case rose from 78.127
to 81.846 seconds and the unchanged selected case rose from 26.248
to 27.211. The other CLI compile-command cases account for 14.441
seconds of the 19.122-second increase in that test class. No
individual case met the growth threshold against round one.
Against the closed M236.12 baseline, the wrapper fell 59.4950161
seconds and the registered and selected cases fell 8.031 and
3.532 seconds. Against M229 the wrapper remains 87.8068885
seconds higher and the two cases remain 48.753 and 13.390 higher.
See `build/m238-10/round-2/completion/timing.json` and
`build/m238-10/round-2/critical-path.log`.

### Round two reproduced products

The two isolated exports produced 861,855-byte archives, SHA-256
`16fcbcf20a0922efcd137dc40cbbe06c608d4c0595e34428c6d06d838ca56563`.
Both have 572 indexed payloads and 486 classes. The 69,825-byte
entry index SHA-256 is
`e1e1770a24bb76b2660d3832e424bfffa61ec4852a63af01e9c127c837234238`.
Against round one the only changed payloads are OpenTypeVariableImpl,
its open nominal attribution, and the entry index. Against M236.12
the altered owner set stays the same as round one.

All 93 reproduction commands passed. They verify strict relocated
JAR and expanded registrations for current and predecessor callers,
native source pins and two exact whole Open owners, registration
negatives, and every predecessor public and protected slot. The
ClassFile audit retained 461 exact classfiles and the prior ABI
of the remaining 15. The round-one strict pre-fix reproduction
accepted the direct lookalike in both registrations. The round-two
fixture refuses it in both while preserving the real variable and
function-container behavior.

The first supplemental replay retained the round-one index assertion
and stopped after both builds. Its artifacts already matched the
round-two bytes. The ignored replay script was updated to assert
the round-two index, and full supplemental reproduction then passed.
The frozen suite had succeeded before this correction.

### Round two matched timing

Three alternating pairs rebuilt the exact archives for each round and
reproduced the unchanged selected artifact. The sum of 21 phase
medians fell from 46.892560 to 46.858288 seconds (−0.034272).
Registered source building changed −0.078377 seconds, the unchanged
selected build −0.084632, separate Ceylon compilation −0.003317,
typed javac −0.009037 and the two registered typed launch witnesses
+0.014118. Both round-two runtime layouts execute the additional
nullable and identity probes alongside their prior checks.

The +21.135128-second clean increase is absent in the matched phases.
The broad change across unchanged clean cases, including the selected
case, accounts for the clean timing signal. The cumulative growth
of the two expanded CLI cases predates this repair.

All six raw timing rows completed. A stale profile label stopped
summary generation after the measurements. The corrected
`summarize-phases.py` verified the alternating order and all 21
phase samples in each row and reconstructed the medians from the
original `phase-timing.log`. See
`build/m238-10/round-2/matched phases/comparisons.json`.

## 2026-11-28 closure

Independent round two approved the exact 1,167-input candidate at
base `f661efa660becdce0fdea3333ff1c83b25036803` with manifest SHA-256
`5ae932f732872324298d02d40f19bb66663fef11d5ede66d14ad143f952d2f53`.
The reviewer independently exercised ordinary and separately
compiled Ceylon subtype tests for nullable argument-map, list and
default results. Strict JAR and expanded-directory callers
verified the actual null nonmatch, genuine parameter identity,
foreign lookalike refusal and function-container refusal. The
independent replay recorded 25 successes and 26 expected refusals.

The reviewer verified both identical source-built 572-payload
archives, the predecessor public and protected member descriptors,
and the 694 fresh passing clean tests in 656.9986704 seconds. The
approved batch timing override covers the 26.9986704-second
excess. The reviewer independently recomputed the corrected
matched change of −0.0342725 seconds and accepted the timing
disposition. Working and staged production, build and fixture
inputs matched the approved manifest before the local commit.
This closes M238.10. Registered mixed source allocation groundwork
is next under M239.1. Wider R4.2 work remains open.
