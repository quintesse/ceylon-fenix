# M202 deterministic scalar helper numbering

## 2026-11-25 Reproduction, cause and implementation handoff

The investigation used M201 at `1ed5acc14ede61bf1cce4657a4ed56e55370e901`,
Temurin 25.0.4.1+1 on Windows and the unchanged boxed.ceylon fixture at
SHA-256 `ea51c4fa5172f249a20013bd6e53380086d96df489316b81cd3bff235118d66f`.
The M201 runtime SHA-256 was
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
[M197 discrepancy](milestone-197-numeric-replay.md#2026-11-25-isolated-replay-and-artifact-reconciliation) ·
[Scoped contract](../../specs/r4-deterministic-scalar-helpers.md)

Two fresh invocations of the unchanged M201 compiler, with the same
source argument, runtime and entry, produced 57 classes apiece. Four
class hashes differed: `Program$$arraySequence`, `Program$$closure1`,
`Program$$emptySequence` and `Program$$t12`. The archived M197 final pair
also differed in `Program$$closure10` and `Program$$closure13`. A diff of
the archived generated Java showed a permutation of `$b3`, `$b4` and
`$b5` across declarations, overrides and call sites.

An instrumented scratch copy of `ScalarLowering.bind` reported the
declaration and allocating call site for each early index. The fixture's
`computed`, `widen` and `run` consistently took indices 0–2 in the
ordered source declaration pass. The next three allocations were the
refined roots `ceylon.language::Iterable.collect`, `.map` and `.reduce`
from the generic-method variable initialization in `ScalarLowering.lower`.
The `members` set is backed by IdentityHashMap. During its iteration,
`variables.computeIfAbsent` calls `bind(rootFunction)` on first
encounter and consumes a sequential name. A different first encounter
permutes the names observed by javac. Private closure references and
implementations follow the same permutation.

### Scratch fix and isolated measurements

A scratch version ordered this one traversal by the canonical refined
root's qualified name and its identity position among the owner's members
for ties. It retained the identity-keyed maps, root computation, variable
positions and binding allocator. The working probe put the compiled scratch
lowerer ahead of the staged compiler JARs. A source-only `git archive` of
M201 independently applied the same source change and ran
`:cli:prepareCompiler` offline with no sibling legacy checkout. All 15
staging tasks executed in 15 reported Gradle seconds. That staged compiler
rebuilt the M201 runtime byte-for-byte.

| Comparison with first fixed working compile | Class inventory | Different class hashes |
| --- | ---: | ---: |
| Second fresh working process | 57 | 0 |
| Fresh working process with output path containing spaces and a percent sign | 57 | 0 |
| Independently staged isolated compiler with rebuilt and relocated runtime | 57 | 0 |

Generated Program.java matched across the fixed runs at SHA-256
`9ad606c4741e8739160bd57f7b2506fba76068da82d408ef3644327a1587315b`.
A single sorted, complete `javap -p -s -c -l` listing over all 57 owners
was byte-identical between working and isolated compiles at SHA-256
`8fa4feafbdb365fb65a486e5741b7e390800dd172aecb18be2ccf31c052ea199`.
Replacing just the three binding identifiers in order of first appearance
explained all generated Java differences between the original and scratch
compiles. Every fixed class comparison used original class bytes.

Both working and isolated outputs passed the 41-line oracle in ordinary
and registered launches with `--limit-modules java.base -Xverify:all`.
Identical logical source arguments preserved source-map.tsv byte-for-byte
between baseline, fixed and isolated outputs. A separate control supplied
Windows backslashes instead of forward slashes in the source argument.
The map preserved that spelling while the class bytes still matched.

### Dispatch and evaluation controls

An additional Ceylon program logged evaluation of its Float base and
Integer or Float argument before power and addition. The fixed compiler
retained four independent JVM targets, `Float.power(DJ)D`,
`Float.power(DD)D`, `Float.plus(DJ)D` and `Float.plus(DD)D`. The JVM
printed the base before the exponent on every call, with results 3.375,
1.224744871391589, 4.5 and 2.0 in order. Two existing isolated JVM tests
also passed. They exercise the root and refinement method-variable identity,
generic owner/method substitutions, source-map positions, and observable
recursive protocol dispatch and evaluation.

~~~powershell
$p = 'build/m202/investigation'
python "$p/probe.py"
python "$p/stable.py"
python "$p/controls.py"
$iso = "$p/isolated/ceylon-fenix"
& "$iso/gradlew.bat" -p $iso :jvm:test --tests '*GenericReferenceCompilerTest.genericOwnerMethodsKeepOwnerAndMethodSubstitutionsDistinct' --tests '*GenericReferenceCompilerTest.recursiveProtocolsPreserveDispatchTruthTableAndEvaluation' --offline --console=plain --max-workers=4
java -cp "$p/fixed;cli/build/parser/lib/*" cli/compile.java --entry run --out "$p/overloads" --language-runtime build/m201/implementation/runtime.jar "$p/Overloads.ceylon"
java --limit-modules java.base -Xverify:all -cp "$p/overloads/classes;build/m201/implementation/runtime.jar" org.eclipse.ceylon.fenix.generated.Program
~~~

The archive, candidate source, compiler logs, maps, both class inventories
and disassembly are under `build/m202/investigation/`. The evidence
supports a change confined to deterministic allocation of generic root
names. Production implementation, the maintained suite and independent
review remain. M201's preceding clean wrapper took 532.834938 seconds;
batch-start M197 took 524.359 seconds.

## 2026-11-25 Implementation and focused verification

The generic-member initialization pass orders checked methods by the
qualified name of their canonical refinement root and the root's
position by identity in its owner's declared members. The first
encounter of that root allocates its binding. Other members of the
same family use the same variable. The allocator, source order and
identity lookup remain in use. This confines the change to the order
of fresh generic root bindings.

The existing Byte and numeric replay case compiles the unchanged
boxed.ceylon in two fresh CLI processes with identical source and
runtime inputs. The second output path contains spaces and a percent
sign. The case compares all relative class names and hashes, the
generated Java and the source map, and keeps the 41-line oracle in
ordinary and registered launches. The generic owner substitution and
recursive dispatch controls also passed.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' :jvm:test --tests '*GenericReferenceCompilerTest.genericOwnerMethodsKeepOwnerAndMethodSubstitutionsDistinct' --tests '*GenericReferenceCompilerTest.recursiveProtocolsPreserveDispatchTruthTableAndEvaluation' --offline --console=plain --max-workers=4
~~~

The focused wrapper exited 0 in 28 seconds. The isolated Float
overload control produced the four original JVM descriptors and
preserved base-before-argument evaluation. XML is in
`build/m202/focused/`.

### Independent compiler staging and artifact comparison

A source-only Git archive of M201 plus the candidate changes matched
all build and test input bytes in the working tree. It had no sibling
legacy checkout and independently staged its compiler offline. Its
rebuilt 130-entry runtime and the working rebuild match the M201 JAR
byte-for-byte at SHA-256
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
All class and resource entries, bindings, provenance and 74 omission
rows are unchanged.

Four fresh processes compiled the unchanged scalar fixture with the
same logical source name. Two used the working compiler, the third
wrote to a relocated output path, and the fourth used the isolated
compiler and relocated runtime. In every case all 57 relative class
names and their SHA-256 values matched in both directions. The
generated Java SHA-256 was
`9ad606c4741e8739160bd57f7b2506fba76068da82d408ef3644327a1587315b`.
The source-map SHA-256 was
`1e77c820317380277d02cff81ffe305bb6517271b39184c0a5dd06b1b0383f66`.
It also matched the original M201 map with the same source argument.
The four raw complete `javap -p -s -c -l` logs matched at SHA-256
`d57dfeb5dc7885411311162177939ba17aaa04ce523efed76915ea8790b27b1a`.

All eight launches matched the unchanged 41-line output under
`java.base` and full verification. The reproduction command is
`python build/m202/reproduce.py`. The staged files, outputs, named
class inventories and overload disassembly are in
`build/m202/implementation/`.

## 2026-11-25 Frozen clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **533.7399824 seconds** on Windows 11 Pro
build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
All 27 tasks executed. The fresh suite ran 688 tests (96 CLI, 421 JVM
and 171 typechecker) with zero failures, errors or skips. Test
identities match M201 and M197. CLI check finished last, followed by
compiler staging, in all three clean runs.

The before and after 788-path manifests match at SHA-256
`be89da55f6d182ac86f4a8f1936fd2dd8b5b38b361be668c3d77ce786b126e47`.
The command log, timestamped task timeline, XML, input and test
inventories and comparison are under `build/m202/completion/`.

| Seconds | M197 | M201 | M202 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 532.835 | 533.740 |
| Expanded Byte and numeric replay | 14.933 | 18.307 | 24.226 |
| Remaining 95 CLI cases, summed | 494.807 | 499.824 | 495.696 |
| All 421 JVM cases, summed | 766.865 | 772.335 | 759.744 |
| All 171 typechecker cases, summed | 108.046 | 108.909 | 106.692 |

The wrapper increased by 0.905 seconds (0.17%) from M201 and 9.381
seconds (1.79%) from M197. The expanded case increased 5.919 seconds
(32.33%) from M201 and 9.293 seconds (62.23%) from M197. It crossed
the per-case threshold. No other case crossed it. The summed test
times measure work across overlapping forks.

### Matched runtime growth investigation

On each warmed checkout, the same wrapper freshly ran the expanded
Byte and numeric replay and two unchanged controls. All ran serially
on the same machine with four Gradle workers.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M197 | M201 | M202 |
| --- | ---: | ---: | ---: |
| Wrapper | 39.026 | 43.461 | 46.198 |
| Byte and numeric replay | 13.939 | 16.829 | 21.978 |
| Float transport | 13.053 | 14.607 | 14.228 |
| Boxed Float owner | 8.188 | 8.403 | 8.238 |
| Two unchanged controls, summed | 21.241 | 23.010 | 22.466 |

The focused comparison reproduces 5.149 seconds of growth from M201
in the affected case. The unchanged controls sum to 0.544 seconds
less. `build/m202/matched-timing/matched.json` and its adjacent logs
and XML record the comparison.

The phase probe instrumented only scratch copies and ran the single
Byte and numeric replay case with the same offline wrapper options.
M201 timed its in-process scalar compile. M202 timed both fresh
compiler invocations through generated class output. The alternative
compiled the exact `compile.java` entry point once with JDK 25 and
then used it in two new JVMs. Its phase includes the precompile and
keeps the identical inputs, relocated output, artifact comparisons
and verified launches.

| Phase variant | Entire case, seconds | Scalar compile phase, seconds |
| --- | ---: | ---: |
| M201 in-process | 19.038 | 1.194 |
| M202 source launcher, first | 24.532 | 6.318 |
| M202 precompiled launcher, first | 24.085 | 6.321 |
| M202 source launcher, repeat | 24.212 | 6.401 |
| M202 precompiled launcher, repeat | 24.191 | 6.272 |

The fresh source processes account for 5.123 and 5.206 seconds of
growth in the scalar compile phase over the in-process baseline.
The phase change with precompilation ranged from 0.003 seconds slower
to 0.129 seconds faster. The candidate retains the actual source
launcher and both fresh compiler processes. A compile in the existing
JUnit JVM would lose the independent startup states that exercise the
original nondeterminism. The candidate input manifest and clean run
still match. The reproducer is `python build/m202/phase.py`. Per-trial
XML, logs and `phases.json` are under `build/m202/matched-timing/`.

## 2026-11-25 Independent review round 1

**APPROVED** against `1ed5acc` and manifest
`be89da55f6d182ac86f4a8f1936fd2dd8b5b38b361be668c3d77ce786b126e47`.
All 788 actual input paths, sizes and digests and five frozen documentation
hashes matched. The M201 and M197 timing worktrees matched their validated
inputs. The fresh task log and XML establish the same 688 test identifiers
with zero failures, errors or skips.

The ordering pass compares the canonical refined roots using qualified name
and identity position in the declared member list. The generic-member
predicate restricts this pass to one type parameter. The root map, variable
lookup and binding allocator continue to use declaration identity. An
independent execution probe defined unrelated generic `copy` methods on two
interfaces and exercised their concrete overrides with logged receiver and
argument evaluation. Two fresh compiler processes, including a relocated
output, produced identical class inventories and source maps. Verified
`java.base` launches dispatched to the correct override and evaluated the
receiver before the argument. `javap` showed distinct erased private slots
for the two roots. The original Float overload control also retained all
four descriptors and its evaluation trace.

An independent source-only archive matched all frozen build and test
inputs and had no sibling legacy checkout. Offline compiler staging
executed all 15 tasks in 11 Gradle seconds. A new working compiler replay
and isolated compiler replay rebuilt the 130-entry M201 runtime byte-for-byte
at `d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
Four fresh compiles matched every one of the 57 class names and hashes,
generated Java, source maps and complete descriptor, instruction and line
disassembly. The raw javap digest matched the implementor's evidence at
`d57dfeb5dc7885411311162177939ba17aaa04ce523efed76915ea8790b27b1a`.
All eight ordinary and registered verified launches matched the unchanged
41-line oracle. Logs and artifacts are under `build/m202/review/`.

The clean wrapper ran in 533.7399824 seconds, up 0.905 seconds from M201
and 9.381 seconds from batch-start M197. CLI check finished last in all
three runs. The replay case rose from 18.307 seconds to 24.226 seconds
against M201, crossing the case threshold. The matched warm runs reproduced
5.149 seconds of growth in this case with 0.544 seconds less work across
the two unchanged controls. The independent reviewer verified all case
and phase measurements against the archived XML. The two fresh processes
account for 5.123 to 5.206 seconds beyond the previous in-process phase.
Precompiling the launcher changed the phase by +0.003 and −0.129 seconds
and gave up the source-launcher path for those compiles. Running inside an
existing JVM would lose the independent startup states needed to detect
the original binding-order issue. The measured residual cost is required
for that coverage. The timing finding is resolved and the matching clean
run remains the completion evidence.
[Completion and timing evidence](development-feedback.md#2026-11-25-m202-runtime-growth-investigation)

## 2026-11-25 Closure

[Independent round 1](#2026-11-25-independent-review-round-1) approved
private scalar helper determinism and resolved the replay case's timing
finding. The working and staged production and test inputs matched the
reviewed 788-path manifest at SHA-256
`be89da55f6d182ac86f4a8f1936fd2dd8b5b38b361be668c3d77ce786b126e47`.
The matching clean offline command passed 688 fresh tests in
533.7399824 seconds. All 57 named scalar classes and the 41-line oracle
matched in the working and independently staged isolated replays.

M202 is closed. The next action is to investigate replaying both
witnesses against the independently rebuilt successor runtime.
[Approved M203 scope](../../specs/r4-float-witness-next-batch.md#m203--replay-both-witnesses-against-the-rebuilt-successor)
