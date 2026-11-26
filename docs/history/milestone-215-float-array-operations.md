# M215 public Float Array operations

## 2026-11-26 Implementation and focused verification

The verified `--float-array-operations` successor links exact checked
`Array<Float>` construction, `ofSize`, reads and mutation to the original
JVM Array owner. The compiler selects the checked declaration and
actual constructed type, including the named constructor's synthetic
result type. Source libraries forward the real javac Array type and can
widen it to the verified List or Iterable without changing its identity.
The Ceylon bootstrap sources and the native Array resource stay pinned.

Array mutation uses the original `set` and `setJavaItem` bodies.
A native `set` returns null. Source assignment yields the right operand
after a successful call, with the receiver, index and right operand
evaluated in written order. The compiler also retains the written order
of specified named arguments. A Float stream literal used as a constructor
input retains its deferred elements and supports repeated iteration.
A direct fixed listed Tuple evaluates its elements before construction.
The named initializer stores positive zero when filled with negative zero.
The Iterable constructor, wrapping and mutation retain the negative-zero
bit. Prior runtime products and other element types retain their earlier
representations. [Contract](../../specs/r4-float-array-operations.md) |
[Provenance](../../IMPORTS.md#m215-public-float-array-operations)

The maintained Float case adds 25 lines to the 133-line prefix. The
application and the two independently compiled source libraries reach the
verified constructor and setter descriptors. The Java observer checks
the separate library owner paths, nullable reads, list and iterable
identity, live backing and independent copies under both loader routes.
It checks the exact native bounds errors and the typed binary32 and
binary64 factories, including observable two-way writes. The causal
record and class mutations verify that refused inputs leave the
published runtime, both libraries and the application archive unchanged.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The initial focused wrapper passed in 21 seconds and the expanded case
took 19.665 seconds. The supplied investigator archive
`build/r4-post203-plan/m215-array-probe.zip` has SHA-256
`496fe0eff6aa01013d1e93bc0c294656d5a52021852aa8fa89d9ce03e232e748`.

### Growth finding and packaging comparison

The preliminary matched Float case ran in 19.457 seconds, up 0.442
seconds from M214 and 5.205 seconds (36.5 percent) from M203. That crossed
both case thresholds. The 55.525-second wrapper grew 0.492 from M214 and
5.819 from M203. The unchanged Byte and boxed Float peers were within
0.055 seconds of M214.

Six pairs packaged the same complete M215 application class directory
through the external JDK jar executable and the JDK jar tool provider.
The executable took 0.171–0.176 seconds. The provider took
0.021–0.076 seconds, saving 0.098–0.151 seconds. Each pair retained
entry order and matching uncompressed bytes for every entry. The
maintained case uses the tool provider with the same inputs. Separate
Ceylon compilation, real packaged JVM launches, causal refusal checks
and their diagnostics remain exercised.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **544.0738724 seconds**, 85.9261276 seconds
under budget. All 27 tasks executed. The 688 fresh tests comprise
96 CLI, 421 JVM and 171 typechecker tests, without failures, errors
or skips. Test identities match M214. Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 used four workers.
The 852 inputs and five document hashes match the freeze. Input
manifest SHA-256 is
`31b995014bbdfbd70628272c8587dc6972e118f47bf1911becfa9a733db5a702`
on base `bfec14a8635e0bd0ce4afaa3019424da6fb53945`.
Reports and logs are in `build/m215/completion/`.

The clean wrapper increased 1.998 seconds from M214. The Float case
took 19.074 seconds, up 0.196, and Byte replay took 28.799, up 0.345.
CLI check finished last, followed by compiler staging.
[Development feedback](development-feedback.md#2026-11-26-m215-public-float-array-clean-validation)


## 2026-11-26 Independent review round 1

**CHANGES REQUIRED**

The frozen 852-path candidate `31b995014bbdfbd70628272c8587dc6972e118f47bf1911becfa9a733db5a702` passed the canonical clean command in 544.0738724 seconds. Independently checked XML reports accounted for 96 CLI, 421 JVM and 171 typechecker tests, with zero failures or skips and the same test identities as M214. The wrapper increased 1.998 seconds and the clean Float case increased 0.196 seconds.

- **P2. The checked fixed Tuple constructor input fails in independent source libraries.** A staged `--library` compile containing only `shared Array<Float> direct(Float first) => Array<Float>([first, -0.0]);` inside a shared class exited 1 with no output JAR. It reported six unrelated fixed-unary Integer callable errors from bundled ArraySequence and Empty. The ordinary and registered application paths accepted the same direct Tuple shape with ordered effects. The explicit Tuple visitor skips the selected constructor input, but the generic visitor can still request private Tuple support from the selected literal or its expression wrapper. Suppress the private support request for that exact selected constructor input in both paths, preserve demand from ordinary private tuples, and cover the independently compiled constructor alongside that control.
- **Runtime growth remains open.** The final matched Float case took 19.586 seconds, up 5.334 seconds from the M203 matched control and 0.571 seconds from M214. Byte replay, boxed ownership and total wrapper timings remained within their thresholds. Independent inspection of the six paired packaging archives confirmed the same 84 ordered entries and payload bytes, with one two-second DOS timestamp tick on generated manifest entries. The JDK jar ToolProvider saved 0.098–0.151 seconds per pair, median 0.149. The attempted consolidation of distinct refusal stages suppressed a required diagnostic and was withdrawn. After the fix, repeat the hash-checked matched run and finish measured attribution of the remaining increase to the separate producer and consumer compilations, effect witnesses and refusal phases.

The reviewer independently compiled a separate producer and consumer, ran ordinary and registered application and Java observers with verification, and checked named evaluation order, indexed assignment in value position, nullable reads, mutation through List and Iterable aliases, live rest, primitive aliases, copy independence and canonical Finished. Negative and upper-bound writes evaluated their operands once and left storage unchanged. The observer distinguished the Ceylon Float payload from both Java wrappers and preserved raw NaN and signed-zero bits. Strict javac and checked producer compilation rejected unsupported carriers or slots. A genuine M214 runtime preserved private Array behavior and refused the new public slot. Registered manifest and reindexed older Array controls stopped before witness output or publication. Independent staging reproduced the exact 156-entry M214 and 159-entry M215 runtimes, with 153 identical shared entries and no missing dependencies. Protected artifact, Ceylon and native input, and frozen documentation hashes matched. Scratch witnesses and logs are in `build/m215/review-round-1/`.

## 2026-11-26 Round 2 fix and focused verification

The generic stream-demand visitor now recognizes the checked Array
input through its expression wrapper and selects the native constructor
input carrier before considering private Tuple demand. The independently
compiled producer now exercises the fixed Float Tuple case. Its caller
inspects the original Iterable constructor binding and observes signed zero.
The application evaluates both Tuple elements in written order and still
constructs and reads an ordinary private Integer Tuple in the same program.
The maintained focused wrapper passed in 23 seconds. Both packaged routes
retain the 133-line prefix and now add 28 Array lines.

### Isolated staging and runtime reconciliation

`python build/m215/replay.py build/m215/round-2-replay` copied the staged
compiler to an isolated directory with an empty user home and reproduced
both verified products. M214 retains the exact 156-entry SHA-256
`e9ae5e6a6417bb65e095e2ab641f7a7372808a5341229801efbd3734a42ea960`.
M215 has 159 entries at
`59d87b692c3af787ec73b03014ac9693b8865fea1b292f280ae2903cd954fadf`.
It adds the operation ledger and two listed-stream helper classes.
The original Array class and the omissions and entry ledgers change.
The other 153 entries match byte-for-byte. Array, Float, List and
Iterable Ceylon sources and the pinned Array and metadata Java sources
match the upstream blobs. The six selected Array classes rebuilt with an
empty sourcepath and module path against the verified M214 product
match the published bytes. `jdeps` found no missing dependencies.

Both successor loaders reproduced the 161-line oracle. M214
reproduced the 133-line prefix and a direct JVM setter consumer
failed against it. Strict javac rejected both Java primitive array
views as Ceylon Float transports. The damaged record, substituted
genuine M214 owner and removed record were refused by both compilation
and registration, and all five protected artifacts kept their digests.
The independently compiled Java observer passed both loader routes.

### Growth reconciliation

The final hash-checked matched command passed all three selected cases.
The Float case took 19.453 seconds, up 0.438 seconds from M214 and
5.201 seconds (36.5 percent) from M203. The wrapper took 55.950 seconds,
up 0.916 from M214 and 6.244 from M203. The unaffected boxed Float and
Byte cases increased by 0.219 and 0.265 seconds from M214. The two
optimized M215 matched runs span 19.453–19.586 seconds. M214 has one
comparable optimized matched result at 19.015 seconds. Its archived
unoptimized run used the external observer compiler and took 19.802.

The M203-to-M214 increase of 4.763 seconds includes the retained checked
Float constructors and instance members, stream extrema and public parser,
builder and formatter witnesses, live indexed List and Iterable dispatch,
and the native Array storage observer. The earlier matched controls show
14.252 seconds at M203, 18.191 at M209, 18.664 at M212, 19.098 at M213
and 19.015 at M214. Earlier reviews retained the cases and removed repeated
archive inflation and external observer compiler setup.
[M211 archive comparison](milestone-211-float-format-helpers.md#measured-refusal-archive-setup) |
[M214 compiler comparison](milestone-214-float-array-storage.md#growth-finding-and-same-candidate-comparison)

The new record refusal takes 0.200–0.245 seconds in a fresh registered
JVM over six trials, with median 0.207. Its paired compiler verification
takes 0.005–0.007 seconds. This required fresh JVM result accounts
for the 0.201 seconds by which the final matched case crosses the batch
threshold. It tests the registered entry check independently from the
compiler check and the positive registered application. Publication
differences over three alternating pairs were −0.086 to +0.096 seconds,
with median +0.051. Five pairs of real ordinary, registered and observer
launches found median increases of approximately 0.005, 0.006 and 0.007
seconds respectively while checking the complete outputs. The positive
launches and fresh registered refusal remain separate.

Four warmed compiler phase pairs place the median difference at −0.047
seconds for the two source-library compilations and +0.005 for the
application. The paired differences span −0.079 to +0.198 and −0.045
to +0.258 respectively. This comparison shows variable phase times.
The approximately 0.283 seconds measured for publication, the two
new refusal paths and expanded launches leaves about 0.155 seconds
of the 0.438-second milestone delta unexplained by those phase medians,
within the movements in both unaffected peers. Phase probes and the
wrapper comparison measure separate processes and cannot reconstruct
the exact matched wall time. The attempted consolidation of the
signature and unsupported-builder refusal commands lost the required
body diagnostic. Both commands remain independent.

Phase records are in `build/m215/phase/`. The preliminary, optimized
round-1 and frozen round-2 comparisons are in
`build/m215/preliminary-matched/`, `build/m215/optimized-matched/` and
`build/m215/matched-timing/`.
[Development feedback](development-feedback.md#2026-11-26-m215-matched-timing-comparison)

## 2026-11-26 Round 2 frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **546.0465754 seconds**, 83.9534246 seconds
under budget. All 27 tasks ran and the 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), without skips. The test
identities match M214. The run used Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and four workers.
The 852 paths retain manifest SHA-256 `f9dc10f7a5fc765e4d1b9fb6148df9ce39bda51ab051e790c0086279f1bb9321`,
and the five documentation hashes match. The baseline is
`bfec14a8635e0bd0ce4afaa3019424da6fb53945`. Reports, the test
identity comparison and the timing logs are in `build/m215/round-2/`.

The wrapper changed +3.971 seconds from the comparable M214 clean.
The Float case took 19.221 seconds (+0.343), and Byte replay took
29.063 seconds (+0.609). CLI check finished last, followed by
compiler staging. The equivalent batch-start comparison is the
matched run above.
[Development feedback](development-feedback.md#2026-11-26-m215-public-float-array-clean-validation)


## 2026-11-26 Independent review round 2

**APPROVED**

The generic visitor now skips private sequence demand for the identity-selected Array input and its expression wrappers while traversing the element expressions. The separate fixed Tuple visitor and existing private Tuple selection retain their guards. The only production change since round 1 is this selector correction. The other five changes extend the maintained producer, observer, application, output oracle and bytecode assertion.

An isolated copy of the freshly staged compiler accepted the unchanged round-1 `producer/TupleFactory.ceylon` reproducer with `Array<Float>([first, -0.0])`. Disassembly shows the native Array constructor and Float list carrier, with no private ArraySequence reference. A separate strict javac invocation and a fully verified JVM run confirmed the expected two elements, raw negative-zero bits, the native Array origin and the independently compiled producer origin. The ordinary and registered paths both printed `1, 2, -0.0, 29` on separate lines for a parenthesized effectful Array input followed by a private Integer Tuple read. The verified M214 predecessor rejected the exact public-Array producer before publication and ran the private Tuple read under both loaders. The independently republished M214 and M215 runtimes match the round-1 JAR bytes exactly. Scratch commands and output are in `build/m215/review-round-2/`.

The canonical clean wrapper exited 0 in 546.0465754 seconds. The reviewer verified 852 identical before and after inputs at SHA-256 `f9dc10f7a5fc765e4d1b9fb6148df9ce39bda51ab051e790c0086279f1bb9321`, five documentation hashes, and all 688 JUnit cases, including 96 CLI, 421 JVM and 171 typechecker tests. Case identities match round 1 and M214 with no failures, errors or skips. CLI check and compiler staging finished last. The comparable clean wrapper increased 3.971 seconds from M214 and 1.973 seconds from round 1. The clean Float case took 19.221 seconds, up 0.343 from M214.

The runtime growth finding is closed. The frozen matched Float increase is 5.201 seconds over the M203 batch control and 0.438 over M214. The independent registered ledger refusal takes 0.200–0.245 seconds across six fresh verified launches, with median 0.207. It exercises a distinct admission path and accounts for the 0.201 seconds above the batch investigation threshold. The compile refusal median is 0.006 seconds. Publication and three expanded positive launches add approximately 0.051 and 0.018 seconds in paired measurements. Warmed library and application compile pairs show changes near measurement variation. The remaining local gap of approximately 0.155 seconds is smaller than both unchanged control changes, 0.219 for boxed ownership and 0.265 for Byte replay. The preceding 4.763 seconds of measured cumulative growth accompanied the previously accepted Float operations, parser and formatter, collection, and native storage coverage. The archive optimization retained all 84 ordered entries and their payloads while saving a median 0.149 seconds. The refusal merge lost a required body diagnostic, so both checks remain. [Timing reconciliation](#growth-reconciliation)

## 2026-11-26 Closure

[Independent round 2](#2026-11-26-independent-review-round-2) approved
M215. All 852 working and staged inputs match the reviewed SHA-256
manifest `f9dc10f7a5fc765e4d1b9fb6148df9ce39bda51ab051e790c0086279f1bb9321`
and the five reviewed documentation hashes match. The clean offline
check passed 688 fresh tests in 546.0465754 seconds. Independent
replay verified the repaired source-library Tuple constructor, the
private Tuple control and the exact predecessor. The measured compiler
and registered loader refusals and near-peer variation close the
[matched growth finding](#growth-reconciliation).

The closure preserves the reviewed line endings and final blank line.
The staged whitespace check accepts CRLF and the final blank line.

M216 binds the pinned native Float sum and product implementations
across the verified Array, List and Iterator routes.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
