# M216 native Float sum and product

## 2026-11-26 Implementation and focused verification

The verified `--float-native-aggregates` runtime publishes the pinned
JVM sum and product bodies on the existing `ceylon.language.Float` owner.
The compiler binds checked Array<Float>, List<Float> and admitted
Iterable arguments to the same `(Lceylon/language/Iterable;)D` signature.
Passing a List uses its verified Iterable view and preserves the receiver
for native indexed dispatch. The registered payload identifies the new
native bodies separately from the earlier checked-body projection.
The M201 runtime and the separately checked M206 extrema retain their
existing paths.
[Contract](../../specs/r4-native-float-aggregates.md) |
[Provenance](../../IMPORTS.md#m216-native-float-sum-and-product)

Classfile verification checks the float load, arithmetic and widening
instructions, the double load and arithmetic instructions, and the
separate List and Iterator calls. It verifies that a recognized Array
with reference backing continues at the List dispatch test. The
published Array projection can execute both primitive representations.
There is no generic reference-backed Float factory in the selected
product.

The independently compiled Ceylon caller and Java observer exercise
binary64 sum 1.0 and product 1 − 2⁻⁴⁶ through the typed Array factory.
A test-only erased MethodHandle exercises the same native owner with
binary32 storage and produces sum 0.0 and product 1.0. Strict javac
rejects ordinary typed calls using the distinct Java Float and Double
Array views. The observer checks both loader routes, the exact original
Array contents after setting negative zero, identity results, one List
size read, ordered indexed reads, no cursor for List, canonical
Finished and unchanged exception identity after NaN, signed zero
and infinity. The application evaluates each Array argument once and
adds six lines to the previous 161-line witness. The matched Byte
family still verifies the M201 checked loop bytecode and behavior.

The preliminary matched run passed the three expanded and control cases.
The Float case took 19.675 seconds, up 0.222 from M215 and 5.423 from
M203. That crosses the accumulated batch case threshold. The wrapper
was 56.036 seconds, up 0.087 from M215.

### Isolated runtime reconciliation

`python build/m216/replay.py` published both products with the staged
compiler and an empty user home. The 159-entry M215 artifact retains
SHA-256 `59d87b692c3af787ec73b03014ac9693b8865fea1b292f280ae2903cd954fadf`.
M216 also has 159 entries and SHA-256
`66499ad7941131aa9a1f4e6bad78300afff277d53017a645ee2ec2cf098e7f9c`.
The native aggregate record replaces the checked-body record. Float.class
and its entry, omission and source ledgers change. The 154 other entries
match byte-for-byte. Disassembly of the remaining Float methods matches
after normalizing constant-pool indexes. The upstream JVM excerpt matches
the attributed normalized lines, and `jdeps` found no missing dependencies.

The two packaged launches produced the 167-line oracle and the predecessor
replayed 161 lines. The typed observer compiled with an empty sourcepath
and module path. The predecessor rejected the new exact Array and List
caller before publication. Both the genuine predecessor Float owner
substitution and altered native ledger were refused by compilation and
registration. Every refusal preserved the five protected artifact hashes.
Reports are in `build/m216/replay/`.

### Matched timing and growth reconciliation

The hash-checked matched command passed all three cases. The Float case
took 20.020 seconds, up 0.567 from M215 and 5.768 (40.5 percent) from
M203. The wrapper took 56.783 seconds, up 0.834 from M215. Byte replay
increased 0.309 seconds and boxed Float ownership decreased 0.022.
The preliminary M216 run took 19.675 seconds for the same Float case.
The two measurements show 0.345 seconds of local variation. The
preceding 5.201 seconds of batch growth retain the already reviewed
Float member, parser, formatter and collection work. M215 added the
real public Array producer and consumer, both loader routes, native
backing aliases, assignment and fixed Tuple inputs, and the separate
Array operation ledger refusal. M215 also retained the earlier refusal
and separate compilation coverage when moving packaging to the loaded
JDK jar tool.

The two M216 matches used identical production, build and fixture
inputs. The replay between the preliminary run and freeze reproduced
the successor from the same staged compiler. Supplemental records
in `build/m216/preliminary-matched/input-provenance.json` capture the
staged JAR and test report hashes and the manifest verified after the
preliminary run.

Six fresh Java launches of the added native-ledger refusal took
0.201–0.242 seconds, with median 0.205. They exercise the registered
loader independently of the compiler admission check. Six strict
in-process javac refusals took 0.029–0.052 seconds, with median 0.033,
after compiling the valid observer. Both typed incompatible Array
views produce located errors and publish no class. Combining a Java
compilation expected to fail with the positive observer compilation
would lose validation of the compiled observer. The registered
application, the new ledger refusal and the earlier refusal subprocesses
stay independent. Across three alternating publication pairs, the
successor changed by −0.036 to +0.054 seconds, with median +0.021.

Five alternating positive launch pairs replayed the ordinary, registered
and observer outputs. The median changes were about +0.001, +0.000 and
+0.003 seconds, respectively. The warmed, paired source-library and
application compilation times changed by median minus 0.008 and minus
0.025 seconds. Those compile pairs ranged from minus 0.039 to plus
0.144 seconds and from minus 0.077 to plus 0.110 seconds, respectively.
The separation between the warm pairs and initial JVM pair keeps the
startup effect visible in the recorded measurements.

These phase medians account for approximately 0.259 seconds of new
work. The remaining 0.308 seconds in the final comparison are within
the 0.309-second unchanged Byte control movement and the repeated
Float case spread. The preliminary 0.222-second increase also matches
the scale of the measured new work. The phase probes and matched test
runs are separate measurements.
Reports are in `build/m216/phase/`,
`build/m216/preliminary-matched/` and `build/m216/matched-timing/`.
[M215 growth reconciliation](milestone-215-float-array-operations.md#growth-reconciliation) |
[Development feedback](development-feedback.md#2026-11-26-m216-matched-timing-comparison)

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **547.5441457 seconds**, 82.4558543 seconds
under budget. All 27 tasks ran and the 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), without skips. The test
identities match M215. The run used Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and four workers.
The 857 paths retain manifest SHA-256 `ca66dc3ea7b0667c1b6fa718145b1572e25742bd9ee6c07017e6baba0acfc0ca`,
and the five documentation hashes match. The baseline is
`849c586a5988e62d48b08a63b1451c89c94e0b2c`. Reports, the test
identity comparison and the timing logs are in `build/m216/completion/`.

The wrapper changed +1.498 seconds from the comparable M215 clean.
The Float case took 19.652 seconds (+0.431), and Byte replay took
29.069 seconds (+0.006). CLI check finished last, followed by
compiler staging. The equivalent batch-start comparison is the
matched run above.
[Development feedback](development-feedback.md#2026-11-26-m216-native-float-aggregates-clean-validation)


## 2026-11-26 Independent review round 1

**APPROVED**

The reviewer verified all 857 frozen input paths at SHA-256 `ca66dc3ea7b0667c1b6fa718145b1572e25742bd9ee6c07017e6baba0acfc0ca`, five documentation hashes and the 688 fresh test identities from the matching clean run. The 96 CLI, 421 JVM and 171 typechecker cases passed without errors, failures or skips. The canonical wrapper took 547.5441457 seconds, up 1.498 from M215. The clean Float case gained 0.431 seconds, and CLI check and staging finished last.

The original checked Float unit matches the upstream file. The native source excerpt matches the normalized header and pinned Float.java lines. Isolated publication with the freshly staged compiler reproduced both 159-entry runtimes and found 154 identical shared entries and a complete, matching entry index. Both new methods expose `(Lceylon/language/Iterable;)D` on the verified Float owner. Independent disassembly confirmed primitive binary32 loads and operations before widening, binary64 loads and operations, the branch to the List test after other Array backing, and the separate indexed and cursor paths. Normalized `min` and `max` disassembly matched the predecessor. The maintained Byte replay still checks and executes the M201 checked loop projection.

A separately compiled producer and Ceylon consumer passed a strict javac boundary and verified JVM execution. The probe checked distinct binary32 and binary64 sum, product and underflow, empty identities, NaN, signed zero, one List size read, ascending indexes, one acquired cursor per call, canonical Finished, propagation of the same exception after NaN and the original M206 extrema cutoff. The typed binary64 carrier retained Array dispatch through Array, List and Iterable formals. Only a test-local erased MethodHandle exercised Java Float storage, and strict Java compilation refused both Java primitive-wrapper carriers with two located type diagnostics. Both ordinary and registered Ceylon launches produced the same single-evaluation witness. The genuine M215 artifact rejected the new typed Array and List calls. An altered ledger and a substituted predecessor Float with a rewritten index each failed compiler and registered admission before output. Protected runtime and library digests matched, and `jdeps` reported no missing dependencies. Scratch inputs, commands and outputs are in `build/m216/review-round-1/`.

The accumulated runtime growth finding is closed. The frozen matched Float case took 20.020 seconds, up 5.768 from M203 and 0.567 from M215. The 5.201 seconds already present at M215 retain the previously reviewed Float and public Array behavior and separate artifact checks. The six fresh native-ledger registration refusals add a median 0.205 seconds and the six distinct typed javac refusal trials a median 0.033 seconds. The checks prove rejection in two different execution paths and retain a successful typed observer build. Median paired publication and positive-launch increases were approximately 0.021 and 0.005 seconds. Warmed producer and consumer compilation and application compilation showed median movements of −0.008 and −0.025 seconds. The measured added phases leave about 0.303 seconds of the local case increase, within the 0.309-second change in the unchanged Byte case and the 0.345-second spread between matched Float runs on the same candidate. Preliminary report and staged JAR digests also matched. [Timing reconciliation](#matched-timing-and-growth-reconciliation)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M216. All 857 working and staged inputs match the reviewed SHA-256
manifest `ca66dc3ea7b0667c1b6fa718145b1572e25742bd9ee6c07017e6baba0acfc0ca`
and the five documentation hashes match. The clean offline check passed
688 fresh tests in 547.5441457 seconds. The isolated replay reproduced
the exact M215 artifact and the successor's native aggregate branches.
The measured admission and carrier refusal costs and control variation
close the [matched growth finding](#matched-timing-and-growth-reconciliation).

M217 awaits a traversal decision between checked early returns and
original JVM full traversal, together with the proposed correction
to the original iterator minimum operator.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
