# M198 linked Number and Exponentiable

## 2026-11-25 Investigation and implementation handoff

The investigation used M197 at `6bd77c3`, Temurin 25.0.4.1+1 on Windows,
the staged Fenix CLI, and the 122-entry verified M197 runtime at SHA-256
`00c1be1c397711f388d1158a627a5458063396a4b077970f1b15f67e12390259`.
The reference revision is `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The isolated javac probes used an empty source path and module path,
disabled annotation processing and implicit source compilation, and
supplied each earlier compilation output on its explicit classpath.
[M197 artifact evidence](milestone-197-numeric-replay.md#2026-11-25-isolated-replay-and-artifact-reconciliation) ·
[M198 scoped contract](../../specs/r4-linked-number-protocols.md)

### Shared parents, bounds and refinement

Inspection of the pinned Ceylon sources and `VerifiedNumericUnit` found four
required owners. Numeric inherits Invertible and Multiplicable. Number's
positive, negative, fractionalPart, wholePart and three Integer-argument
methods are formal. Its magnitude and sign defaults operate on the receiver.
Its compare default refines the exact original Comparable.compare, obtains
one difference from inherited subtraction and tests the difference's sign.
Exponentiable's power takes the independent Numeric-bounded exponent and
returns its self type. `javap -s` on the M197 JAR showed that both the
Comparable argument and Invertible's self slots erase to Object.

Scratch Java projected the four owners with Object-first interface bounds
and a Number companion. A second javac invocation compiled `Step`, which
satisfied Number and Exponentiable, and `Count`, a separate Numeric
exponent. A third invocation compiled an observer. A JVM restricted to
`java.base` and full verification ran the observer successfully. It checked
three signs, the magnitude result and positive magnitude identity, the
same canonical smaller case through both Number and Comparable, the
inherited Comparable predicate, and power, division and subtraction.
The observer printed:

~~~text
sign=-1,0,1 magnitude=2 compare=smaller power=-8 shared.divided=-1 minus=-5
~~~

`javap -p -s -c -v` showed calls to Number.getSign with `()J`,
Number.getMagnitude with `()Ljava/lang/Object;`, and Number.compare and
Comparable.compare with the identical Object-to-Comparison descriptor.
The observer invoked Exponentiable.power with Object input and output.
The Step class has a public synthetic bridge that casts its Object
argument to Count and invokes `Step.power(Count):Step`. It inherits one
Number.compare default. The scratch companion's compare issues exactly
one interface call to minus, reads the resulting Number and selects an
existing Comparison singleton.

| Scratch negative | Observed result |
| --- | --- |
| `Number<java.lang.String>` | javac exit 1, self outside its bound |
| `abstract class BadExponent implements Exponentiable<BadExponent,java.lang.String>` | javac exit 1, String outside the Numeric exponent bound |
| Pass Step to `Exponentiable<Step,Count>.power` | javac exit 1, Step cannot convert to Count |
| Recompile only Exponentiable with exponent bound `E extends Numeric<E>` and substitute the class | javac exit 0. The new power descriptor is `(Lceylon/language/Numeric;)Ljava/lang/Object;`. The unchanged observer exited 1 with `NoSuchMethodError` for `power(Object)`. |

The scratch defaults are Java ABI controls. The production builder still
needs to lower the checked Ceylon bodies. The required substituted-descriptor
rejection is at compiler validation time, before any accepted output is
replaced. The scratch substitution measures the underlying JVM failure.

### Current Fenix compiler

The M197 standalone compiler built the existing Number fixture and the
JVM reproduced all 34 lines of `programs/number/expected.txt`.
The generated source map attributes the three bodies to Number.ceylon
lines 47–49, 61–63 and 110–113. Inspection of its emitted Java showed the
self/negated branches, short-circuit sign branches and a single difference
local. Its private Number.compare and Comparable.compare use the same
binding. Its three private Integer-argument Number methods take Object.
The public projection needs primitive long parameters, matching both the
checked concrete parameter type and the pinned native Float signatures.
The pinned Float implementation already refers to the Number companion
accessor. Reading that native file was the only use of the sibling checkout.

A separate scratch Ceylon source implemented all formals of
`Number<Step> & Exponentiable<Step,Count>`, leaving all Number defaults
inherited. Exact protocol-typed arguments on three methods accessed
sign, magnitude and power. An ordinary source compilation and verified
execution produced `-1`, `2`, `-8` and `true` (the last result compared
with the original smaller singleton). Compiling the same implementation as
a source library with the M197 slice diagnosed Count's unsupported
source type on line 1 and the single-interface class restriction on line 7.
`SourceLibrarySymbols` and `JavaEmitter.libraryObject` contain the two
single-parent assumptions. The existing declaration-map writer already
iterates all parents.

### Reproduction

The Java probe, exact scratch sources, compile and disassembly logs,
rejected substitution and Ceylon outputs are in
`build/m198/investigation/`. The following commands use the frozen M197
compiler distribution and runtime. The Java probe writes its generated
interfaces and witnesses under that directory.

~~~powershell
$p = 'build/m198/investigation'
$runtime = 'build/m197/replay-final/products/working.jar'
python "$p/probe.py"
javap -classpath $runtime -s ceylon.language.Comparable ceylon.language.Invertible
javap -classpath "$p/impl;$p/api;$runtime" -p -s -c -v witness.Step
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp "$p/api;$runtime" -d "$p/impl" "$p/src/BadExponent.java"
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp "$p/api;$runtime" -d "$p/substituted/api" "$p/substituted/source/Exponentiable.java"
java --limit-modules java.base -Xverify:all -cp "$p/substituted/api;$p/impl;$p/api;$runtime" Observe
java -cp 'cli/build/parser/lib/*' cli/compile.java --out "$p/standalone" --entry run jvm/src/test/resources/programs/number/success.ceylon
java --limit-modules java.base -Xverify:all -cp "$p/standalone/classes" org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --out "$p/source-dual" --entry run "$p/ceylon/witness/Step.ceylon" "$p/ceylon/witness/run.ceylon"
java --limit-modules java.base -Xverify:all -cp "$p/source-dual/classes" org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$p/ceylon" --out "$p/linked-dual.jar" --language-runtime $runtime "$p/ceylon/witness/Step.ceylon"
~~~

The linked product, production Ceylon and Java witness, full validation and
independent review are pending. M197 supplies the preceding and batch-start
timing baseline. Its clean wrapper ran 688 tests in 524.359 seconds with
105.641 seconds to the completion limit.

## 2026-11-25 Implementation and focused verification

The `--number-protocols` runtime selects the four verified Ceylon
units and derives their Java bounds, applications and slot signatures
from the checked model. The Exponentiable verifier checks the formal
power declaration, including its use of the first type parameter for
the result and the second for the input. The Number defaults use the existing checked
lowerer and expression sequencing, with the linked owner as the
companion receiver. The companion invokes `Invertible.minus` exactly
once in `compare`. It reads the saved difference and selects the
published `larger_`, `smaller_` or `equal_` singleton.

Source library admission uses the checked identities of the two
published parents. It requires exact source-library self and numeric
exponent types and checks the typed and erased inherited signatures
with the shared refinement roots. The source-library artifact records
both applied parent edges. Javac generates the erased power bridge
that casts its argument to `Count` and calls `Step.power(Count)`.
The Ceylon witness invokes the erased Exponentiable slot, the
Comparable compare and ordering slots and the primitive Integer
formal on Number. The separate Java observer exercises all three
sign and comparison cases, magnitude identity, subtraction,
multiplication and the distinct exponent through explicit local
JARs with full verification and `java.base`.

The existing scalar and combined Byte replay case builds the successor
once, uses the existing javac invocation for both Java observers, and
keeps both oracles and the Byte Singleton observer. The new checks reject
incorrect self satisfaction, an invalid exponent type, a primitive
exponent outside the selected source-library range, the wrong power
argument and an incompatible Exponentiable JVM descriptor. The invalid
inputs leave no new JAR and the accepted witness remains byte-identical.
The standalone Numeric/Number tests and existing Character, additive,
Binary and Byte CLI cases ran in the focused pass.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksOriginal*' --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' :jvm:test --tests '*GenericReferenceCompilerTest.numericalProtocolsAcceptanceExecutes' --tests '*GenericReferenceCompilerTest.numericOwnersSelectOnlyActualParentClosure' --tests '*GenericReferenceCompilerTest.numericAbruptCompletionPreservesOriginalAndCollidingUserOrigins' --offline --console=plain --max-workers=4
~~~

The focused wrapper exited 0 in 1m09s. All 9 selected cases passed.
The expanded CLI case took 16.661 JUnit seconds in this run.
XML copies are in `build/m198/focused/`.

### Runtime reconciliation

Two local builds produced the same 128-entry successor at SHA-256
`9911fb85f013ba6748315fa1a07f22582ca42ed65b115450e9ed070bbd69a6bd`.
Compared with the verified M197 runtime, 119 entries are byte-identical.
The six additions are four interfaces, `Number$impl.class` and the
numeric binding record. The three updated metadata records are the
provenance, entry index and omission ledger. There are 71 omission
rows. The reconciled archive inventory, both digests for each changed
entry and the four unchanged source hashes are in
`build/m198/completion/runtime-delta.json`. The builder resolves
checked original units through classpath resources, verifies each by
its pinned SHA-256 and records the upstream path. Gradle uses the Fenix
project's own sources and packaged resources.
[Reproduction commands](../usage/jvm-language-library.md#link-a-source-library-implementation-of-number-and-exponentiable)

### Frozen clean validation and review handoff

The wrapper exited 0 in 533.3498381 seconds, 96.6501619 seconds below
the completion limit. The host was Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). The test
identifiers match M197. The expanded CLI case covers the new linked
runtime, source-library signatures, Ceylon and Java calls, compiler
and runtime refusals, and existing scalar and combined replays.

The 781-path before and after manifests match at
`df5fb1c3ab49955004e038bcd0056215b4073b10a9f20224751ce24c69fc87dc`.
The wrapper log, task timeline, manifests, input and test deltas,
JUnit XML copies and runtime timing comparison are under
`build/m198/completion/`.

| Seconds | M197 | M198 | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 533.350 | +8.991 |
| Expanded Byte Singleton and Number protocol CLI case | 14.933 | 18.199 | +3.266 |
| Other 95 CLI cases, summed | 494.807 | 501.646 | +6.839 |
| All 421 JVM cases, summed | 766.865 | 779.923 | +13.058 |
| All 171 typechecker cases, summed | 108.046 | 109.746 | +1.700 |

CLI check was the last check task in both runs. Gradle then finished
compiler staging. M197 is the previous run and the batch-start
baseline. The wrapper grew 1.715% and the expanded case grew 21.9%.
Neither growth threshold was reached. The unchanged cases triggered
no individual threshold. JUnit sums measure case work across
overlapping forks.
[Development feedback](development-feedback.md#2026-11-25-m198-linked-number-protocols-clean-validation)

The documented compiler and observer sequence also ran against the
distribution staged by the clean check. The resulting runtime had the
same SHA-256. The runtime JAR, source-library JAR, javac output and full
javap disassembly are under `build/m198/implementation/`. The observer
printed `linked numeric defaults and distinct exponent dispatch`.

## 2026-11-25 Independent review round 1

**APPROVED** against `6bd77c3` and the frozen manifest
`df5fb1c3ab49955004e038bcd0056215b4073b10a9f20224751ce24c69fc87dc`.
The actual tracked and untracked input set matched all 781 frozen paths,
sizes and SHA-256 hashes. The frozen specification, usage, provenance,
README and interop hashes also matched. The M197 completion input manifest
matches the M198 comparison baseline. Recounted XML contained 96 CLI,
421 JVM and 171 typechecker cases with the same 688 identifiers and zero
failures, errors or skips. The clean wrapper log showed all 27 tasks
executed and the suite evidence was reused for these inputs.

An independent `LanguageLibraryBuilder --number-protocols` invocation
using `cli/build/parser/lib/*` rebuilt the same 128-entry JAR at SHA-256
`9911fb85f013ba6748315fa1a07f22582ca42ed65b115450e9ed070bbd69a6bd`.
Archive comparison verified six additions, three metadata replacements,
119 byte-identical entries, 71 omission rows and the four original source
hashes. Inspection of the checked selection and `javap -p -s -c -v` output
confirmed the recursive bounds and applied parents, primitive Number slots,
the companion's single `Invertible.minus(Object)` call followed by sign
checks, and the erased `Exponentiable.power(Object)` bridge that casts to
`Count` and forwards to `Step.power(Count)`.

The source-library probe compiled the fixture with its two parent edges
reversed and an explicit `Step.compare(Step)` override returning `larger`.
An independently compiled Java observer called the Ceylon wrappers and
both Number and Comparable views. The override handled direct comparison
and inherited ordering, and the observer also exercised inherited magnitude,
sign and distinct-exponent dispatch. `javac` used explicit JARs and empty
source and module paths. The observer exited 0 under
`java --limit-modules java.base -Xverify:all` and printed
`reversed parents, virtual comparison override and shared slots`.

Three further probes used the staged `cli/compile.java --library` entry
point. Adding `getSign()` to the original fixture exited 1 with a located
`Generated library signature collision: getSign()` diagnostic. Adding an
unrelated third parent exited 1 at the class declaration. Removing the
Number binding record from the otherwise intact runtime exited 2 and
rejected the unexpected Exponentiable entry. The three refusals left no
new JAR and the accepted witness kept its digest. The matching suite
also exercised wrong self and exponent inputs and refusal of a substituted
power descriptor.

The existing Binary and additive source-library fixtures compiled using
the successor runtime. The Byte Singleton producer still compiled using
the predecessor runtime. An independent standalone compile and verified
`java.base` launch of `jvm/src/test/resources/programs/number/success.ceylon`
matched all 34 lines of its oracle. The review commands, probes and
disassembly are under `build/m198/review/`.

For the comparable clean command, the wrapper grew 8.9912559 seconds
(1.715%) from M197 to 533.3498381 seconds. M197 also starts the batch.
CLI check was the last check task in both runs. The expanded replay case
grew 3.266 seconds (21.9%) from 14.933 to 18.199 seconds. The comparison
group of nine separate-compilation and packaged-launch CLI cases had a
median of 11.392 seconds in M197. No other test crossed the individual
growth threshold. The elapsed time and growth evidence support closure.
[Completion and timing evidence](development-feedback.md#2026-11-25-m198-linked-number-protocols-clean-validation)

## 2026-11-25 Closure

[Independent round 1](#2026-11-25-independent-review-round-1) approved
M198 and the clean run of 688 fresh tests in 533.3498381 seconds.
The working tree and staged production and test inputs match the
reviewed 781-path manifest at SHA-256
`df5fb1c3ab49955004e038bcd0056215b4073b10a9f20224751ce24c69fc87dc`.

M198 is closed within the approved linked numeric protocol contract.
The next milestone investigates the native Float projection for
the published Number and Exponentiable interfaces.
[Approved M199 scope](../../specs/r4-float-witness-next-batch.md#m199--dispatch-boxed-float-through-the-published-protocols)
