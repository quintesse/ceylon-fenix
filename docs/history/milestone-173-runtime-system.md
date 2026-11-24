# M173 runtime and system JVM objects

## 2026-11-24 implementation and focused validation

The [approved M173 proposal](../../specs/r4-runtime-system-proposal.md)
selects the original JVM bodies of `runtime` and `system`. The source
baseline is `ecc9fc051480dae1fcee3870df996aed5df22075`. Both existing
Ceylon inputs match upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` byte-for-byte.

| Source under `language/src/ceylon/language/` | Upstream and Fenix Git blob |
| --- | --- |
| `runtime.ceylon` | `a62a09e2bd7326189fe2af52324043b79c953c10` |
| `system.ceylon` | `6d0d9a6a0ba3e57f0f2f511fceee6ec3d0d72f3a` |

The trusted check combines the header members with their JVM actuals by
checked declaration identity and the existing native merge. It resolves
15 JDK fields and methods across the two objects by exact owner, member,
descriptor and static or instance shape. The checked imports resolve the
`Int` alias, the nested `defaultCharset` import, and the static
`default` bean properties. The JVM emitter projects those resolved
bindings through typed expressions and uses the ordinary library
initialization and object emitter for all 19 getters. The existing
`Integer.power(JJ)J` runtime helper evaluates the original exact Float
integer limit.

The JAR extends M172 with four classes and three records. It has 32 class
entries and 11 resources. The new class entries are `runtime_`,
`system_`, `$FirstAccess` and `InitializationError`, all under
`ceylon/language/`. The 28 M172 class entries retain their digests. The
existing entry, source and omission records extend their inventories. The
three new records pin getters and accessors to source coordinates, give
the actual JDK descriptors, and map generated positions. The executable
example is documented in the [usage guide](../usage/jvm-language-library.md#read-the-jvm-runtime-and-system-objects).

The focused JVM-object bootstrap tests passed with the existing JVM-leaf
tests. They exercise the original checked bodies and the rejection of a
wrong field descriptor, the alternate `Math.ulp(float)` overload, and a
missing instance method. Diagnostics include the original source name,
line and column. The existing JVM builder and CLI leaf, Iterator and
source-library regressions passed during focused work. The final targeted
CLI case passed in a wrapper run of 21 seconds after correcting the
classfile assertion to account for the existing generated conditional
return and unreachable epilogue.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :jvm:test --tests '*LanguageLibraryBuilderTest' :cli:test --tests '*CompileCommandTest.linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment' --tests '*CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --tests '*CompileCommandTest.sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer' --offline --console=plain --parallel --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment' --offline --console=plain --max-workers=4
~~~

The focused case compiles the Ceylon application through the source
launcher and the Java observer using javac against only the runtime JAR.
The clean JVM restricted to `java.base` validates every property, exact
floating-point bits, both renderings, clock brackets, signed timezone
changes and locale changes on the same objects. It also reads a changed
JVM version property, observes the Ceylon assertion when the JDK returns
null, and then verifies that the initialized epsilon retains its bits.
The classfile audit confirms three constructor stores, the
`Math.ulp(D)D` overload, per-read platform calls and `i2l` directly after
`TimeZone.getOffset(J)I`. Application and runtime class inventories are
disjoint. An incompatible class in the runtime JAR and a user native
object are rejected. The prior application class digests remain intact.

The product covers the two original JVM objects. The R4 inventory still
tracks the remaining original sources and deferred metamodel/runtime
families. A full-source error census is pending.


## 2026-11-24 source-only replay

The replay copied the 642 hash-verified build inputs to
`build/m173/source-only/ceylon-fenix` with no sibling reference checkout
or seed distribution. Offline staging executed all 15 actionable tasks,
exited 0 and reported 16 seconds. The command was:

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

From a separate working directory the builder reproduced the runtime
JAR SHA-256
`d7f364d0e0af633c6e7d4a2969b24174daa2f04c8dbdc2d737d6030d1e891e07`.
JDK `jdeps --list-deps` reported `java.base`. The separately compiled
Java observer ran with empty source and module search paths and the
relocated JAR, then launched under `java.base` and printed `linked`.
A separate CLI build of the M171 scalar example printed `true` twice.
The independent M172 Ceylon libraries and Java observer printed `42`,
`null`, `finished` and `finished` through the same runtime bytes. An
entryless library with a stored object compiled against the shared
initialization error; its emitted owners were the source object and
its package's first-access cell.

The commands, output streams, JARs, class listings and disassembly
are archived under `build/m173/replay.ps1` and `build/m173/replay/`.
The runtime entry deltas and records are under
`build/m173/static-artifact/`.

## 2026-11-24 initial timed check

The clean offline wrapper ran all 667 tests successfully in 713.2372377
seconds. The milestone remains open at this checkpoint because the run
exceeded the completion limit. The initial logs, matching frozen inputs,
test identifiers and timing comparison are archived in
`build/m173/over-budget/`.
[Environment, command and timing analysis](development-feedback.md#m173-runtime-and-system-jvm-objects)


## 2026-11-24 retry and review candidate

The same 642-input candidate passed all 667 tests on the unchanged
retry. It ran in 694.4905499 seconds, 64.4905499 seconds over the
completion limit. The paired M172/M173 baseline cases and the source
launcher JDK profile are documented in the
[development feedback record](development-feedback.md#m173-runtime-and-system-jvm-objects).
The profiled JDK options increased the sampled source launch times.
Both clean runs used the same worker and launch settings and covered
the same 667 identifiers.

The candidate for independent inspection is based on
`ecc9fc051480dae1fcee3870df996aed5df22075`, with manifest SHA-256
`6350f3148478da3c3347c87edb9c41d75196cda42ad0161a71e95a499509b15b`.
The manifest, XML, wrapper logs, timing controls and verified replay
are under `build/m173/`. Functional and artifact evidence is available.
The milestone remains open at the timing gate and awaits independent
review.


## 2026-11-24 round 1 findings and fixes

Round 1 requested changes for an ordinary bootstrap integrity gap and the
clean-suite timing miss. The reviewer reproduced binary linkage against a
genuine runtime JAR while supplying a compiler JAR whose
`runtime.integerSize` header had been changed from `Integer` to `Float`.

Ordinary bootstrap now verifies the two original source digests before
parsing. The linked CLI test replaces each staged header independently
and launches the compiler with the genuine runtime JAR. The modified
`runtime.integerSize` and `system.milliseconds` cases exercise the
binary-link boundary. The test requires an exit-3 input diagnostic
identifying the affected source, an absent new output and unchanged
class digests for the prior successful application.

The CLI consumers now take private copies of four older deterministic
runtime JAR fixtures. Tests that compare the public builder and API
still build independently, and the new runtime/JVM leaves/Iterator
tests retain their public builder launches. The source-stream
regression uses the public command helper for ten ordinary checker and
lowering diagnostic permutations. The subprocess form covers successful
compilation, class and JAR execution, overwrite rejection, representative
checker and lowering diagnostics and all corrupted bootstrap cases.


The focused bootstrap and builder families and the CLI runtime, stream,
Comparison and boxed artifact cases passed. A final CLI run passed the
runtime case with both input rejections and the independent Comparison and
ordering builder parity cases. Focused logs and XML are under
`build/m173/round2/`.

## 2026-11-24 revised clean validation

The documented clean offline command exited 0 in 608.7177126 seconds.
All 667 tests executed freshly and passed, preserving all preceding test
identifiers. The matching 642-input manifest SHA-256 is
`2fd5548f49d1ccf95f25a6487de3723ff5e4e1efa3650f69e332f15829761803`.
The clean timing gate is satisfied and the revised candidate is ready
for independent review.
[Command, environment, counts and timing evidence](development-feedback.md#2026-11-24-m173-round-1-fixes)


The revised source-only replay staged all 15 tasks in 16 seconds.
Its `environment.jar` reproduced SHA-256
`d7f364d0e0af633c6e7d4a2969b24174daa2f04c8dbdc2d737d6030d1e891e07`.
The independent observer printed `linked`, the scalar example printed
`true` twice, and the separate Iterator artifacts printed `42`,
`null`, `finished` and `finished`. The entryless fixture linked the
runtime's initialization error and emitted two source-owned classes.
`jdeps --list-deps` reported `java.base`. Commands and outputs are under
`build/m173/round2/replay.ps1` and `build/m173/round2/replay/`.


## 2026-11-24 independent review and closure

Round 2 **approved** the 642-input candidate at manifest SHA-256
`2fd5548f49d1ccf95f25a6487de3723ff5e4e1efa3650f69e332f15829761803`.
The reviewer verified ordinary bootstrap rejection for both altered
headers, the preserved fixture and subprocess coverage, the 667 fresh
passes in 608.7177126 seconds, and the matching source-only replay.
A separate cold-access probe with 12 concurrent readers observed the
same canonical instance for each runtime owner across all readers.
The worktree and staged build inputs were verified against the approved
manifest. M173 closes within the
[approved scope](../../specs/r4-runtime-system-proposal.md).
