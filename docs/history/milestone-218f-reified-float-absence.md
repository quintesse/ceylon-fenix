# M218f constrained reified Float absence and source audit

The user approved implementation, independent review and local closure as
part of the M204–M219 batch. Baseline `72a4a557032bea833afb6c9f6c7b94a160f90ce9`
is the closed M218e checkpoint. See the [contract](../../specs/r4-reified-float-absence.md).

## 2026-11-26 Implementation and focused checks

The selected top-level function signatures keep the exact checked `A` in
both `Float|A` and its `Iterable<Float,A>` or `Float|A` input. The app gives
each selected private JVM method an initial TypeDescriptor parameter and
uses the genuine runtime Float box for its `Float|A` slot. A checked open
call forwards that local descriptor. Closed calls construct the canonical
Null or Nothing descriptor. The exact type and linked carrier, never a
stream's physical absence marker, determine the binding. The ordinary
checked scalar and optional Float conventions remain available at closed
callers.

The candidate accepts a checked immutable local reference to either
polymorphic Float extrema. Direct uses take the actual checked type
argument from that occurrence, including inferred applications. The
scope rule rejects escaping values and retains the earlier monomorphic
callable path. Source demand follows constrained stream arguments, includes
producers used only through those arguments and respects established
private stream components. Array/List retain their physical identity.

Open native extrema enforce the existing Ceylon Nothing assertion before
returning or discarding the result. Null permits the native result on the
same checked stream. The native iterator retains full traversal and actual
exceptions after decisive values. Scoped discarded-result lowering retains
the guard and effects even when the final value is unused.

~~~powershell
.\gradlew.bat :cli:prepareParser :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The maintained case passed with 357 observations on both launchers and
preserved all 333 prior lines. It tests forwarding through a separate
`Float|A` identity, one misleading nonempty source through generic helpers,
its immediate discarded-result assertion, an explicit Null view of that
same instance, both polymorphic extrema references, a true throwing tail
and a mutation through the same Array/List backing. The bytecode check
confirms the leading TypeDescriptor, actual Ceylon Float carrier and
verified native minimum descriptor. It observes the closed assertion test
inside open methods and a direct forwarding read without a replacement
constant or marker call. XML is in `build/m218f/focused.xml`.

## 2026-11-26 Complete-owner omission reconciliation

The publisher removes the obsolete `Remaining Float source linkage` row.
The updated complete-owner JAR is `dea7377efb25db3efbe9307dc3f105caf126a4c7695b1d57363a93e31a8dcfb5`.
The preceding complete-owner digest is `f3346b1eaf72242ea1568e8aabb73846d623726ae2720d7c0cd703d536d1c668`.
Both have the same 160 ordered entries, and only the omission ledger and
entry inventory change. The new metadata sizes and SHA-256 values are
pinned. The compiler continues to check all historical pins when reading
an exact earlier ledger. Registered applications still pin the exact input
artifact entries used at compile time. The 159-entry M217 archive remains
unchanged. Neither imported Float source nor any runtime class changes.

## 2026-11-26 Final M218 source and JVM audit

`python build/m218f/audit.py exact-audit` replayed all 53 original audit
sources. The 47 successful typechecks and six original semantic refusals
are unchanged. Ordinary and registered launches retained byte-identical
stdout for all 41 M218e executable forms. `MinForward`,
`MinForwardInferred`, `OrdinaryForward` and `GenericStaticRef` now run on
both loaders, bringing the total to 45. The two well-typed backend controls
still refused are `CompareObjControl` and `EqualsControl`. These sources
exercise ordinary `Object.equals` on unrelated source instances and neither
uses Float. The verified Float `equals(Object)` case remains executable.
The six semantic refusals cover metamodel syntax, nonconstructible plain
type-alias operations, arities zero and six, and named indirect use. The
reports include every source identity and its actual outcome.

The complete owner retains all 38 checked bindings, comprising one value
constructor, 29 instance slots and eight static slots. The native owner
supplies all 118 pinned JVM constructor and method descriptors, including
18 bridges, original metadata and four required Fenix service methods.
The maintained candidate executes construction, direct and aliased calls,
Object equality and numeric interoperability, standalone Float streams,
fixed and defaulted callables, and the constrained reified forms through
the verified owner. The earlier Java-only Comparable, Serializable,
valueOf and power-helper probes remain in scope. The new artifact drops
the obsolete Float linkage row and retains unrelated runtime omissions.
[Complete JVM owner evidence](milestone-218a-complete-native-float-owner.md)

The warm staged replay preserved 125 predecessor Program classes and
separate library classes. Both complete-owner generations execute the new
forwarding witness with the current compiler. A registered launch pinned
to the reconciled archive refuses the historical entry index, while the
same historical archive passes when it is the explicit verified compiler
input. The genuine M217 product and the changed complete-owner record
received their causal refusals and protected outputs matched.

A separate uncaught discarded-result probe raised the original Ceylon
AssertionError with `violated is Absent null` in both loaders. A closed
nullable result forwarded through `Float|A` preserved null and negative
zero. An escaping polymorphic reference received the located direct-local
application diagnostic. The focused and isolated reports are in
`build/m218f/controls/`, `build/m218f/exact-audit/` and
`build/m218f/replay-preflight-corrected/`.


## 2026-11-26 Canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **541.3837298 seconds**, 88.616 seconds below
budget and 4.942 seconds above the M218e clean. All 27 tasks executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips. All 688 test identities match M218e. The check used
Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
with four workers.

The 879 source, fixture and build paths retained SHA-256
`54a1961ce14602a3b67e3b7bae255b4831b9dae39622fa81cd1802ab1e1ccf39`.
The five frozen documentation hashes match. The CLI worker started at
+15.249 seconds, the checker at +12.741 and two JVM workers at +16.802
and +16.811. The CLI check and staging finished last. Float took 20.959
seconds against 20.879 in M218e, and Byte took 28.335 against 28.197.
No common case or the wrapper crossed the clean growth criteria. The full
XML, input and document hashes, timing comparison and worker sample are
in `build/m218f/completion/`.
[Development feedback](development-feedback.md#2026-11-26-m218f-clean-validation)

## 2026-11-26 Fresh staged reconciliation

`python build/m218f/replay.py build/m218f/replay` used an isolated fresh
compiler, an empty user home and explicit artifacts. The two complete
archives share 158 unchanged entries, including all runtime classes and
binding records. The reconciled archive has 114 classes and 46
resources. Its entry index covers 159 paths, its provenance has 104
data rows and its omissions ledger has 75 data rows. The pinned source
files and the authentic M217 artifact retain their original bytes.

Both packaged entry routes match all 357 observations. The old entry
recompiled with the historical runtime retains all 125 Program classes
and the 333-line oracle. Separate producer and consumer classes match.
The new forwarding form runs under both complete artifacts when explicitly
compiled against each. Cross-ledger registered substitution is refused
early. The malformed complete-owner record is refused both by the compiler
and the registered launcher with its exact entry diagnostic. The genuine
M217 inputs keep their prior constraints and generation boundaries. All
protected digests agree after the refusals. The archive, JVM and compiler
reports are in `build/m218f/replay/`.

## 2026-11-26 Matched runtime growth

The three-case replay used `python build/m218f/matched.py matched-timing build/m218f/completion`
and repeated once with `matched-repeat` as the first argument. Both use
the same frozen candidate and suite filter. The commands, XML, input
checks and comparison tables are under the corresponding run directories.

| Matched seconds | M203 | M218e | M218f first | M218f repeat |
| :--- | ---: | ---: | ---: | ---: |
| Wrapper | 49.706 | 57.733 | 57.866 | 57.133 |
| Singleton Float transport | 14.252 | 21.149 | 21.527 | 21.182 |
| Singleton Byte transport | 25.624 | 26.587 | 26.331 | 25.996 |
| Boxed Float owner | 8.264 | 8.300 | 8.284 | 8.327 |

The Float case crosses the cumulative batch threshold by 6.930–7.275
seconds. M218e had already reconciled 6.897 seconds of cumulative growth.
That retained scope includes native owner archive and bytecode checks,
separately compiled callable and stream cases, both launch paths and
specific bad-artifact refusals. This increment keeps the same compiler,
publisher and JVM launch counts in the maintained case. It adds 24
observations, two generated Program classes and 6,039 uncompressed Program
bytes. The local difference is 0.033–0.378 seconds, with a 0.345-second
spread on identical inputs. The fresh clean local difference is 0.080
seconds.

The two reversed-order blocks in `build/m218f/phase/phases.json` compare
the two staged compilers on the same M218e sources and historical runtime.
Their warmed medians differ by −0.034 and +0.000 seconds, with identical
Program class bytes. Using the expanded fixture on the current compiler
adds 0.010 and 0.008 seconds warmed. First expanded compiles versus the
historical compiler and fixture add 0.073 and 0.037 seconds. The observer
Javac output is identical and its elapsed differences change sign. The
paired median launch increases are 0.001242 seconds ordinary, 0.002872
registered and 0.000156 for the observer. The new classfile inspection
takes 0.000690 seconds median. The measured packaging and digest
difference is 0.000416 seconds. These values account for the clean
increment and the repeat. The first sample's remaining difference fits
the observed identical-candidate variation, including 0.335 seconds for
the unchanged Byte case across the same pair. The original batch
attribution still applies, and the new required descriptor and replay
checks add only the measured small local increment.


## 2026-11-26 Independent review round 1

**APPROVED**

The checked reified path requires the exact constrained type parameter and supported input and result applications. Independent applications applied local polymorphic minimum and maximum references inside helpers with distinct checked type parameter declarations. The named, explicit and inferred calls ran with both exact complete-runtime generations under ordinary and registered launch. They distinguished Nothing from Null using the same empty source instance, preserved a negative-zero result, and reached both genuine throwing tails after decisive infinities. The discarded maximum guarded Nothing before subsequent source effects. Disassembly reads the incoming descriptor from local slot zero at the native calls and forwards that object to the boxed `Float|A` boundary. It uses the verified native min and max JVM slots, the actual Ceylon Float carrier and the runtime `containsNull` guard. The separate uncaught discard application raised `ceylon.language.AssertionError` with the exact message and no subsequent output under both launchers.

The independent compile and registered inputs were pinned to explicit runtime artifacts. Swapping the registered runtime between the two complete generations refused both directions before application output. Each hybrid old/new omission ledger and entry inventory was refused by the compiler at the entry inventory fingerprint. Genuine M217 and an escaping polymorphic reference received located refusals. The earlier monomorphic application forms remain covered. The ordinary package-qualified call still receives the established unsupported syntax diagnostic on both compilers and stays outside this reification slice. Independent source, disassembly, control artifacts and logs are in `build/m218f/review-round-1/`.

The two complete archives have the same 160 ordered entries. Independent comparison found only the removal of the `Remaining Float source linkage` row and the corresponding changed entry inventory row. All runtime classes, binding records and pinned source files retain their exact bytes. The authentic 159-entry M217 artifact is unchanged. The staged compiler JARs match the approved preflight and fresh reconstruction. Both packaged logs match all 357 lines and the exact 333-line M218e prefix. The 125 prior Program classes, eight producer classes and 18 consumer classes reproduce byte for byte.

The original 53-source audit retains 47 successful typechecks, all 41 prior runnable outputs and the four new `GenericStaticRef`, `MinForward`, `MinForwardInferred` and `OrdinaryForward` executions. The two remaining well-typed backend controls, `CompareObjControl` and `EqualsControl`, exercise ordinary Object equality without Float. The unchanged native owner still supplies all 38 checked Float bindings, the pinned JVM inventory and the existing service methods. This completes the approved M218 Float linkage scope. The original pinned Ceylon min and max early returns are still tracked for correction after R6, and the M219 integrated replay remains pending. [Post-R6 follow-up](../../PLAN.md#post-r6-follow-up)

The canonical clean completed all 688 fresh tests in 541.3837298 seconds on the exact 879-path freeze `54a1961ce14602a3b67e3b7bae255b4831b9dae39622fa81cd1802ab1e1ccf39`. Every before and after input hash, five document digests and prior test identity match. The first CLI case started at +16.095 seconds while the checker and two JVM forks were active. The wrapper increased 4.942 seconds from M218e, Float increased 0.080 and Byte 0.138. No common clean case crossed both growth thresholds.

The two same-frozen matched runs measured Float at 21.527 and 21.182 seconds. The 0.345-second spread accounts for the first run's residual after the measured work. The repeat is 0.033 seconds above M218e and 6.930 above M203, around the previously reconciled cumulative cost. Byte varied 0.335 seconds on the same freeze. Opposite-order stage blocks measured the expanded first compile at +0.073 and +0.037 seconds against M218e, with unchanged predecessor Program bytes. Warm expansion added 0.010 and 0.008 seconds. New bytecode verification and package work are each approximately one millisecond or less, and the positive launches are essentially flat. The evidence closes the runtime growth review. [Matched growth evidence](#2026-11-26-matched-runtime-growth)

## 2026-11-26 Closure

M218f and the agreed M218 Float linkage scope closed after independent round 1.
All 879 reviewed source, build and fixture paths and the five reviewed
documents were verified in the working tree and staged snapshot. The manifest
SHA-256 is `54a1961ce14602a3b67e3b7bae255b4831b9dae39622fa81cd1802ab1e1ccf39`.
The clean offline check passed all 688 tests in 541.3837298 seconds, and the
matched runtime growth review accepted the measured increment.

The complete runtime retains 38 checked Float bindings, 118 pinned JVM
descriptors including 18 bridges, and four Fenix service methods. All 45
runnable inputs in the 53-source audit and both forms of the 357-line Float
witness were checked. The two well-typed audit exclusions are the general
Object equality controls. Exported generic and escaping polymorphic
callable ABI remain broader compiler work. The historical post-R6 source
extrema follow-up stays recorded, and M219 will replay both witnesses on
a source-only rebuild.
