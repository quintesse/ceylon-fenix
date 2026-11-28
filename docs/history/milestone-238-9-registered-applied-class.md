# M238.9 registered applied classes and primary initializers

## 2026-11-28 implementation

Base `0fb0c10569dfce9da3c53b4c2f34702ba6693cf6`.
[Specification](../../specs/r4-registered-applied-class.md)

The existing registry installs the actual checked Character and
Singleton declarations with their authenticated required parameter
names, source Units and type links. The model accepts Character,
Singleton<Character> and Singleton<Nothing>. The fixed JVM tuple
descriptor comes from the semantic Reference's substituted initializer
type, including a required Nothing element for the bottom application.
The actual ClassImpl preserves the lazy dispatcher and the original
Callable, positional and named methods. Character's parameter and
return use the actual native box, with the original intValue filter
for the physical constructor. Singleton's public constructor keeps
its descriptor signature and gains runtime-visible @Ignore only on
its hidden descriptor parameter.

The compiler emits Class and ClassModel carriers with the same
verified reification as the native model. It routes the separate
Ceylon caller through the actual Applicable, Callable, Generic and
ClassModel slots. Only checked initializer positions use the native
tuple argument path. The selected Tuple does not currently satisfy
the runtime Iterable ABI, and the selected Array factory refused an
Entry descriptor. Named source literals therefore present their real
typed Entry values through the existing BaseIterable and Iterator.
The original native namedApply still validates by name, handles repeated
names, and populates the actual reference Array before calling Util.

The descriptor-to-model graph, both validation bodies, projected
native constructor handling and the complete DefaultValueProvider
compile together in the existing authenticated product.
[Imports and adaptations](../../IMPORTS.md#m2389-registered-applied-classes-and-primary-initializers)

A pre-completion direct source-library probe for
`Class<Character,[Character]>.exactly(Type<Character>)` returned
`Source libraries support direct calls to supplied members and print`.
The provisional clean invocation was stopped before completion. The
final caller selection verifies the inherited Type owner and the exact
registered application, so separate Ceylon can call it directly.
The final witness also calls inferred self-union, native Singleton
membership and null membership through the registered Class faces.

## 2026-11-28 clean validation and runtime growth

The final focused gate passed in 1m48s. The frozen working and staged
inputs total 1,151 at base `0fb0c10569dfce9da3c53b4c2f34702ba6693cf6`
with SHA-256
`a2b736dbb8c9bf429b548ab000b8505ad61478470183b507fb4be757973566c0`.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in 718.3005001 seconds on Windows 11, Temurin
25.0.4.1+1 and Gradle 9.2.1. All 28 tasks executed and CLI finished
last. All 694 existing test IDs passed freshly, covering 99 CLI, 421 JVM
and 174 typechecker cases with zero failures, errors or skips. The batch
timing override covers 88.3005001 seconds above the normal cap.
See `build/m238-9/completion/` for the before/after inventories, exact
command, wrapper timestamps, output, reports and counts.

The wrapper grew 75.5113276 seconds from approved M238.8 and
149.1087182 seconds cumulatively since M229. The registered witness
grew 11.323 seconds to 89.416 and the unchanged selected witness grew
3.765 seconds to 29.914. Other unchanged cases in the CLI command
class added 56.574 summed seconds. Medians for unchanged CLI, JVM
and typechecker case IDs grew 0.119, 0.4595 and 0.045 seconds. The
JVM and typechecker tasks completed 133.504 and 81.904 seconds later
on the wrapper clock. Their test forks overlap with CLI, so these
totals do not add to wrapper time. The immediate case screen flagged
Byte separate transport and common default-body emission, both of
which use existing behavior. The cumulative screens and each case ID
are in `build/m238-9/completion/timing.json`; task overlap and CLI
critical-path attribution are in `build/m238-9/critical-path.log`.

## 2026-11-28 source reproduction and strict registration

Two isolated source trees with 274 files each reproduced the same
826,129 byte registered JAR, SHA-256
`814b7ab969ba162adec1e7ee75730be0379fab334c2aed8248157ca07bf1361e`.
The index covers all 556 payloads, including 473 classfiles. Both
indexes match SHA-256
`f7d9f52939af0c3574d334100b5990f9761ac1393aaaac3cf643056e6161f748`,
and the exact expanded directory contains the same bytes at every path.
The checked Class ledger has 44 data rows. The initializer-parameter
ledger has two data rows, with SHA-256
`1bfe83c1dad005f54907495f699754ad6e936cc496e0758696e71726819becc6`.
The predecessor key-views ledger and nominal-initializers ledger are
byte identical. The 121 applied-Interface rows, 138 declaration-container
rows, 14 Entry/Tuple source rows and 64 primitive-array binding rows keep
their scopes and sources. Only shared class fingerprints changed in
those ledgers. The nominal binding refreshes only the Singleton digest.
See `build/m238-9/repro/predecessor ledgers.txt`.

The fresh ordinary application, separately compiled Ceylon library
and typed Java observer ran from the relocated application classpath
with `-Xverify:all --limit-modules java.base` and an empty user home.
Both verified runtime forms passed, including the original native
Character path with a supplementary code point, the retained argument
identity, exact names and counts, duplicate names, the Nothing negative
and per-registration dispatcher identity. The tracked unified program
retains its 46-line output and the prior typed application retains all
51 previously asserted lines. See `build/m238-9/repro/commands.json`
for exact compiler, isolated javac and strict launch commands.

All 461 prior classfiles remain present. 456 match byte-for-byte.
The five changed files retain every public or protected JVM member
descriptor and staticness in the predecessor. The four newly imported
Java source files match the pinned upstream Git objects. The original
whole DefaultValueProvider independently compiles to the exact runtime
bytes. The classfile and caller disassembly records the native filter,
constructor handles and checked interface slots. See
`build/m238-9/repro/previous ABI.txt`, `runtime javap.txt` and
`caller javap.txt` in the same evidence directory.

The archived strict observer and a freshly compiled older typed
application passed with both archived runtime forms. Mismatched
registration profiles and altered class, source and parameter pins
were rejected. Missing initializer rows were rejected before execution.
An archived runtime still refuses the new Singleton application,
and the current profile still refuses Iterator<Character> and an
unadmitted Array declaration literal. The earlier scratch replay
mistakenly expected the archived profile to refuse the already
supported Iterator declaration literal. The corrected replay uses
the new Singleton application and required no candidate changes.

## 2026-11-28 matched timing investigation

Three alternating pairs ran the exact accepted M238.8 compiler and
the M238.9 compiler with the normal builders, independent source
callers, isolated javac, separately packaged runs and both verified
forms. Every pair reproduced its entire pinned registered artifact
and the same selected control. Across 21 phases, the sum of medians
changed from 48.039211 to 48.107649 seconds (+0.068438). The
registered source build changed +0.028950 seconds, separate Ceylon
+0.053430, typed javac +0.006395 and the two-loader witness
+0.047253. The selected source build changed -0.069731 seconds.
See `build/m238-9/matched phases/comparisons.json`.

The immediate wrapper change tracks the difference in run conditions
across all three projects rather than the bounded Class work. Against
M229, the registered and selected witnesses account for +72.416
summed seconds while other cases in the CLI command class account
for +69.416 seconds. The previous milestone records attribute the
additional registration and selected phases to their real source,
separate compilation, JAR and directory launch behavior. This
increment preserves those executions and their outputs.

Three further alternating pairs ran only the two unchanged cases
flagged by the immediate individual threshold. The exact Gradle test
methods ran freshly on current and predecessor compiler distributions.
Median Byte separate transport changed from 35.690 to 35.244 seconds
(-0.446) and common default bodies from 21.814 to 21.658 seconds
(-0.156). Each profile passed all three repetitions. The paired
wrapper median fell from 37.455978 to 37.089954 seconds. The control
logs, test XML and medians live in `build/m238-9/unchanged comparisons/`.
Both case-level clean increases disappear in the controlled comparison.

## 2026-11-28 round 2 repairs

Independent review found three defects in the first delivery. A direct
Character was rejected, but an unspread tuple or sequence was flattened
into the positional argument list. A Class test compared descriptor
equality instead of checking result covariance and tuple contravariance.
The constructor audit selected an overload by name and recorded zero-arity
`invokeExact`.

Both compiler entry points now build the actual native argument sequence.
They pack listed operands in source order and expand only a final explicit
spread. An unspread Character tuple or sequential value is one operand.
The original Applicable and Metamodel validation handles empty, excess
and incompatible values. The bounded Class test retains the original
registered applications and delegates result subtyping to the semantic
model. It checks the requested fixed Character or Nothing argument tuple
contravariantly. The ledger records and verifies the exact JVM descriptor
of both the unary dispatch method and its signature-polymorphic invocation.

The focused ordinary and separate cases passed in 1m28s. They cover
listed Character, explicit literal and sequential spreads, a mixed
prefix and tail, empty and excess arity, unspread Tuple and Sequential,
and both directions of the fixed-tuple narrowing. The integrated Java
observer separately checks native parameter, Callable, named dispatch
and the covariant Singleton result. It executes on both verified runtime
forms. The controlled strict output format remains identical.

A late focused compile of a bare positional call with observable operands
exposed a separate lowering issue. The compiler emitted a Java cast as an
expression statement, and javac returned `not a statement`. The provisional
clean was stopped after 253.0385973 seconds. Statement calls now discard
the result at the real native invocation. The maintained ordinary and
separate witnesses call that statement shape, and the strict standalone
order probe checks that both operands run exactly once in source order
before the native excess-arity failure.

The final focused gate passed in 1m 30s.

## 2026-11-28 round 2 clean validation

The 1,151 final frozen inputs match SHA-256
`5c060b34425ef527db5e44e4ed840ed5255987337398f5dae7a16a6822247eca`
at the same M238.8 base. Eleven inputs changed from round one.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the wrapper
exited 0 in 776.2136795 seconds. All 28 tasks ran freshly. The
694 test IDs are unchanged and all passed, covering 99 CLI, 421
JVM and 174 typechecker cases with zero failures, errors or skips.
CLI finished last. The batch timing override covers 146.2136795
seconds above 630. See `build/m238-9/round-2/completion/`.

The wrapper increased 57.9131794 seconds from round one and
133.4245070 seconds from approved M238.8. The registered case
ran in 93.539 seconds, up 4.123 and 15.446 seconds respectively.
The unchanged selected case ran in 32.135 seconds, up 2.221 and
5.986. No individual screen fired versus round one. Other unchanged
CLI command cases added 42.128 summed seconds and the CLI process
tail added 7.258 seconds. All unchanged CLI cases added 49.361
summed seconds against round one. Unchanged JVM and typechecker
cases added 43.056 and 6.955 summed seconds. Their forks overlap
the CLI critical path. Cumulative M229 wrapper growth is 207.0218976
seconds. The registered and selected witnesses account for +60.446
and +18.314 summed seconds since M229. The individual screens and
unchanged-group comparisons remain in the full
`build/m238-9/round-2/completion/timing.json` and
`build/m238-9/round-2/critical-path.log`.

The two final source builds reproduce JAR SHA-256
`58c9cf93753f2d7cf15537577e0fa305edc520ea3427d5b96aa8af1e9ab02a29`
and 67,642-byte index SHA-256
`5759578f907de95e80465f7ff8e7bd88eede4aee3e85ac70b93354fb49e5b914`.
All 556 indexed payloads and 473 classfiles remain present. Nine
archive entries changed from round one. These are three Metamodel
classfiles, five attribution or fingerprint ledgers, and the index.
The checked Class ledger now has 45 data rows. Its unary row specifies
`(Ljava/lang/Object;)Ljava/lang/Object;` for both the exact audited
method and the actual invokevirtual target. The predecessor comparison
still finds 456 byte-identical classfiles and retains all public and
protected slots on five changed classfiles.

Strict current and predecessor replays, raw source pins and
authentication negatives passed. The independent bare-call probe
logged the two distinct operand effects once, in order, before the
real native arity failure. It passed both relocated forms. See
`build/m238-9/round-2/repro/commands.json`, `runtime javap.txt` and
`round-one-artifact-delta.json` in that evidence directory.

Three alternating controlled pairs reproduced each round's exact
registered JAR and the same selected control. The 21 phase medians
totaled 48.397392 seconds in round one and 48.447089 in round two
(+0.049698). The registered source build changed -0.005025 seconds,
separate Ceylon +0.118513, typed javac +0.013265, strict two-loader
execution -0.010451 and selected source building -0.078660. All
published source/launch and authentication checks ran. The matched
phase delta is consistent with the broader clean variance. The
round-one comparison with accepted M238.8 independently measured
+0.068438 seconds. See
`build/m238-9/round-2/matched phases/comparisons.json`.

The preceding accepted comparison flagged the unchanged plain listed
variadic rejection, default-body and separate Byte cases. Three
alternating pairs against the accepted compiler measured +0.016 seconds
for listed variadic rejection (16.607 to 16.623) and +0.087 for default
bodies (20.719 to 20.806). The paired wrapper median fell 0.044809
seconds. All repetitions passed. The separate Byte case uses the
unchanged Float-aggregates profile and showed +0.396 seconds versus
round one. Its round-one matched control against the accepted profile
measured -0.446 seconds. The focused inputs, logs and XML are under
`build/m238-9/round-2/unchanged comparisons/`. Together with the
unchanged project groups and the registered phase comparison, the
controls account for the clean timing flags as run variation.

## 2026-11-28 round 3 stored arguments

Independent round two found that the checked argument plan worked with
literal operands and external Character[] parameters, but an ordinary
`Character[] args = [first()]` went through the private fixed-Tuple
proof. A real `Singleton<Character>` also failed the exact Sequential
admission, including when widened to Character[].

The registered profile now recognizes the exact checked Character tuple
shape and constructs its native Tuple for a stored literal. Direct
widening and widening after a local read retain the same object. The
Singleton and the canonical Empty are the existing native owners.
The ordinary and source-library paths still pack one listed reference
or expand a final explicit spread. The private callback and fixed-Tuple
proofs remain in place for their own carrier shapes. The stored Tuple
and Singleton methods exercise both native arity and element validation,
and the separate concrete Singleton witness checks the exact boxed
Character identity. This repair changes compiler admission and caller
lowering. It needs no runtime writer or pin changes.

## 2026-11-28 round 3 clean validation

The final focused gate passed in 1m29s. Six inputs changed from round
two. All 1,151 frozen inputs at base
`0fb0c10569dfce9da3c53b4c2f34702ba6693cf6` match SHA-256
`c4f14fcd0fc0b5dfa27452d3fdc6499969085067e52edbb422c8db09a592772c`.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the fresh
wrapper exited 0 in 733.3502989 seconds. All 28 tasks executed.
CLI finished last and all 694 existing tests passed, covering
99 CLI, 421 JVM and 174 typechecker IDs with zero failures, errors
or skips. The batch override covers the 103.3502989-second excess.

Against round two, the wrapper fell 42.8633806 seconds and the
registered and unchanged selected cases fell 2.501 and 1.126
seconds to 91.038 and 31.009. Other commands in the CLI test class
fell 32.642 summed seconds, and the tail after that class fell
7.625 seconds. Unchanged CLI, JVM and typechecker cases fell
40.261, 11.785 and 1.257 summed seconds respectively. Their
forks overlap. No immediate individual or wrapper screen fired.

The wrapper grew 90.5611264 seconds compared with approved M238.8
and 164.1585170 seconds compared with M229. The cumulative registered
and selected changes were +57.945 and +17.188 seconds. Against
M238.8 the only flagged individual cases were the unchanged
Byte separate transport and default-body cases already measured
in alternating controls. See
`build/m238-9/round-3/completion/timing.json` and
`build/m238-9/round-3/critical-path.log` for the complete comparisons.

The two isolated 274-file source exports reproduce the exact round-two
826,534-byte JAR, SHA-256
`58c9cf93753f2d7cf15537577e0fa305edc520ea3427d5b96aa8af1e9ab02a29`.
The 67,642-byte index is unchanged, with SHA-256
`5759578f907de95e80465f7ff8e7bd88eede4aee3e85ac70b93354fb49e5b914`.
All 556 indexed payloads and 473 classfiles verify. The exact expanded
tree carries the same bytes. Compared with approved M238.8, 456
predecessor classfiles are byte identical and five changed files
preserve all prior public and protected JVM slots.

The 87-command isolated replay includes the fresh ordinary,
separate Ceylon and typed Java callers, predecessor replays, and
authentication negatives. An independent 12-program matrix covers
six stored forms in both strict registered runtime forms. A spread
passes the original element at runtime twice, with one initializer
effect. An unspread call evaluates initialization once and raises
the native `Invalid argument 0` exception before constructor
dispatch. The private Integer sequence remains refused. The clean
replay adds no runtime model inputs. See
`build/m238-9/round-3/repro/commands.json`.

Three alternating round-two and round-three pairs reproduced the
exact registered artifact and the unchanged selected control.
The sum of 21 phase medians fell from 48.805462 to 48.473646
seconds (-0.331816). Registered source building changed -0.163948
seconds, separate Ceylon -0.047654, typed javac -0.030008, strict
two-loader execution -0.024131 and selected source building
-0.102816. The ordinary typed Ceylon compile changed +0.045785.
No coverage was removed. The preceding Byte and default-body
growth signals are backed by the matched round-one and round-two
unchanged controls. See
`build/m238-9/round-3/matched phases/comparisons.json`.

## 2026-11-28 independent review round 3

**APPROVED.** The independent reviewer verified all 1,151 frozen inputs,
694 fresh passes in 733.3502989 seconds, both byte-identical source
builds and the unchanged round-two archive with 556 indexed payloads and
473 classfiles. Independent stored and typed callers confirmed the
checked spread distinction, native validation, original evaluator
behavior and Class variance. The private argument refusal held. The
review covered 23 and 24 strict replays across its two replay sets,
predecessor ABI and the matched phase change of -0.331816 seconds.

## 2026-11-28 closure

The working files and staged index matched the approved manifest
SHA-256 `c4f14fcd0fc0b5dfa27452d3fdc6499969085067e52edbb422c8db09a592772c`
at base `0fb0c10569dfce9da3c53b4c2f34702ba6693cf6`. M238.9 closes the
original registered applied Class and primary initializer branch for
Character and Singleton. The batch timing override covers 103.3502989
seconds. M236.12 takes checked Iterable loops and native reference-array
wrappers next. The M236, M237 and M238 envelopes and whole-library R4.2
remain open.
