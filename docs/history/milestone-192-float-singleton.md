# M192 independently compiled Float Singleton transport

## 2026-11-25 Implementation

Starting from `3532366c23436d8766837bcc11f036be07045e9c`, the
`--float-singleton` product adds a verified binding for the exact
`Singleton<Float>` and `Iterator<Float>` transport. The builder adds
Float to the existing Java runtime constructor's descriptor and
payload checks. The original storage, first element, cursor and
exhaustion bodies supply the transported values.

The compiler emits a runtime Float box in the public Singleton and
uses the original getter and iterator calls. The linked `Float|Finished`
carrier preserves the object returned by the verified `next()`.
Ceylon recovery checks Finished and invokes the runtime
`doubleValue()`. Application-private cursors and erased stream
slots keep their original carrier. Source libraries admit the
exact runtime cursor view.
The runtime product identifies and pins the Float Singleton binding
record and all class and resource payloads.

The maintained witness separately builds a producer and a consumer.
A Java observer drives their original JARs and the same class bytes
packaged in the registered application. It checks runtime box
identity, raw signed-zero bits, reified singleton and cursor
descriptors, canonical Finished, and mixed equality and hashes on
a traversed 42.0. It refuses incorrect descriptor and payload pairs.
Ceylon rejects an incompatible Singleton result and cursor argument
before publishing. The packaged Ceylon witness preserves the 46-line
prefix and appends four Float checks in both modes.

[Approved scope](../../specs/r4-boxed-float-proposal.md#m192--transport-float-through-the-original-singleton) ·
[Usage](../usage/jvm-language-library.md#link-float-through-the-original-singleton) ·
[Provenance](../../IMPORTS.md#m192-original-singleton-with-a-runtime-float-element)

## 2026-11-25 Focused validation and isolated replay

The focused wrapper passed the new transport case, the M191 boxed
Float scalar case and the M190 combined witness in 54.685 seconds.
The new test took 13.227 JUnit seconds and includes ClassFile
inspection of native boxing, unboxing and Iterator.next calls.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --console=plain --max-workers=4
~~~

The 758 frozen inputs were staged offline with no sibling legacy
checkout. The 110-entry runtime JAR reproduced at SHA-256
`1617b59165d8b5850de3f8e5c62f985aa69589658a2c69f8413099b30fba7f55`.
Relative to M191, only Singleton, its cursor, the binding record
and the index and omissions records differ. The M191 boxed Float
and M190 module-descriptor runtime variants reproduce at their
previous SHA-256 values.

Both checkout builds produced identical producer, consumer and
observer class bytes. The application JAR contains the original
producer and consumer bytes, with no embedded language owner and
no private Float box. The Ceylon witness returned the expected
50 lines through ordinary and registered launches from both class
directories and JARs. The relocated runtime path contains a space
and percent sign. The observer passed in both checkouts and Jdeps
reported `java.base` as the only dependency. The M192 runtime also
matched the original 41-line scalar witness in both launch modes,
with Byte in the app and Float in the explicit runtime.

The M191 runtime refused the new producer at compile time and
the registered launcher refused it as a substituted runtime.
The compile and launch outputs are in `build/m192/replay/products/`.

~~~powershell
python build/m192/reproduce.py build/m192/completion/inputs-before.json --output build/m192/replay
~~~

## 2026-11-25 Clean validation and runtime growth review

The clean offline wrapper passed all 684 tests and executed all
27 tasks in 495.1704882 seconds. The 758 frozen inputs match
before and after at manifest SHA-256
`057ad385a615eaa73dffa57c2e0e73350d05c8143defe704f6c06d1c191da4f7`.

The wrapper is 3.588 seconds faster than M191 and 33.362 seconds
slower than the M190 batch start. The new 12.176-second case is
below the 12.939-second median of comparable M191 cases. The two
new batch CLI cases took 21.735 seconds in M192. The 90 earlier
CLI cases added 11.755 seconds in aggregate versus M190, within
the 25.439-second aggregate shift already investigated at M191.
No renewed per-case threshold surfaced. A process-level diagnostic
measured the new runtime build, separate compilation and verified
launches to account for the added work.
[Timing evidence](development-feedback.md#2026-11-25-m192-float-singleton-clean-validation)

## 2026-11-25 Independent round 1 finding and fix

The first review reproduced a regression under the new runtime.
An application-private Float iterator boxed its next result with
the runtime Float, while its private loop and erased Iterable
operations still expected the existing private Float box. This
mismatch failed at execution in a loop, a first-element read and
an any callback. The M191 runtime retained the prior behavior.

Select the runtime Float result carrier at verified Iterator<Float>
calls and at the exact source-library ABI. Preserve the existing
private result type elsewhere. Immutable locals retain an exact
linked result when they store one of those pulls. An explicit
boundary to a private result snapshots the value and converts
the payload while retaining canonical Finished. This preserves
both representations without changing the runtime JAR.

The combined suite case now exercises a private for loop, first
read and any callback under the new runtime and moves a linked
pull across a private union helper. It retains 50 lines of output.
Its public entry's bytecode still casts and calls through the
runtime Float, and the independent producer and consumer still
contain only their own class payloads.

## 2026-11-25 Round 2 focused validation and isolated replay

The focused command above passed all three cases in 53.686
seconds. The expanded transport case took 12.871 JUnit seconds,
against 13.227 in the first focused run.

The isolated build reproduced all 110 entries of the runtime JAR
and the producer, consumer and observer class bytes. The application
and scalar oracles matched through ordinary and registered launch.
An independently replayed private Float loop, first and any probe
printed `-0.0`, `-0.0` and `true` with both the rebuilt M191 runtime
and the revised M192 runtime. Runtime artifacts, probe logs and
the 758-input manifest are under `build/m192/`.

~~~powershell
python build/m192/reproduce.py build/m192/completion-round2/inputs-before.json --output build/m192/replay-round2
~~~

## 2026-11-25 Round 2 clean validation and timing

The timed clean command passed all 684 cases in 486.0067559
seconds, with all 27 tasks executed. The 758 inputs matched
before and after at SHA-256
`0ce6f0a4a294f519f80f7f778c1d3052c6b7b0f2a20e579277bfc68104e1a501`.

The wrapper took 9.164 seconds less than round 1 and 12.752
seconds less than M191. The expanded case took 12.036 JUnit
seconds, down 0.140 seconds from round 1. No comparable
individual case crossed the growth threshold. Relative to the
M190 batch start, the wrapper grew 24.198 seconds, while the
added CLI cases took 21.413 seconds. The 90 carried-forward
CLI cases gained 1.396 seconds in aggregate. The previous
matched comparison and the measured new coverage account
for the batch-start signal.
[Round 2 feedback record](development-feedback.md#2026-11-25-m192-round-2-private-float-regression-fix)

## 2026-11-25 Independent round 2 and closure

The reviewer approved all 758 frozen inputs at manifest SHA-256
`0ce6f0a4a294f519f80f7f778c1d3052c6b7b0f2a20e579277bfc68104e1a501`.
The frozen working and isolated paths matched. The 684-test clean
result, exact 110-entry runtime and older payloads, separately
packaged class bytes, 50-line combined and 41-line scalar oracles,
Jdeps, slot bytecode and refusal behavior all passed review.

The formerly failing private Float loop, first and any probes passed
with both runtime variants and both launch modes. The independent
review extended those probes to lazy comprehension, filtering and
closure recovery, checking signed zero and NaN. It also exercised
linked results crossing into a private return and a mutable
`Float|Finished` local, with reassignment, narrowing and canonical
exhaustion in both launch modes.

The reviewer resolved the batch timing finding. The two added CLI
cases accounted for 21.413 seconds of JUnit work, while the 90
existing CLI cases took 1.396 seconds longer in aggregate. The
wrapper finished 12.752 seconds faster than M191. M192 is closed
within the approved separately compiled Singleton<Float> scope.
[Round 2 validation](development-feedback.md#2026-11-25-m192-round-2-private-float-regression-fix)

## 2026-11-25 M191–M192 batch reassessment

The batch is complete. The runtime owns the selected Float box and
nominal descriptor, and the original Singleton transports that
same box across separately compiled producer and consumer classes.
The 41-line scalar witness and 50-line extended combined witness
exercise the bounded artifact in both launch modes.

R4 remains open for the complete reproducible JVM language product.
Remaining work includes trusted source selection, mixed JVM
implementation closure and class/resource inventory reconciliation,
followed by collection and scalar witnesses against that complete
artifact. The next milestone requires a bounded proposal and scope
approval.
[Current gate audit](r4-gate-audit.md#2026-11-25-reassessment-after-float-singleton-transport)
