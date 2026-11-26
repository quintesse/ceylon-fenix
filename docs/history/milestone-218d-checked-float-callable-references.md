# M218d checked Float callable references

The user approved implementation, independent review and local closure as
part of the M204–M219 batch. Baseline `c055ec2a0ced11a97d2b38cffe04dfd7b07f1be4`
is the closed M218c checkpoint. The approved fixed-arity application scope is
in the [contract](../../specs/r4-checked-float-callable-references.md).

## 2026-11-26 Implementation and focused checks

Checked Float callable expressions lower through the existing typed closure
IR. The constructor and transparent source class alias call the verified
Float constructor. A fixed bound method captures its Float box at value
creation. The outer unbound callable acquires the receiver and returns a
bound method or directly invokes the property. Ordinary source constructors
and shared unbound members use the same closure machinery and retain
ordinary virtual dispatch.

The checked static references call the verified pair, parse and aggregate
owners. Explicit closed extrema use the actual checked absence argument
and the existing verified descriptor and nonempty assertion. Exact immutable
local references to these stream callables propagate checked input demand.
An admitted listed argument retains deferred effects and Array or List
inputs retain native indexing dispatch and physical identity. A checked
nonnull Float parse result prints through the existing runtime Float or
ParseException string operation.

~~~powershell
.\gradlew.bat :cli:prepareParser :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused test passed on the final maintained fixture. Both verified
launchers preserve the 256-line prefix and report 295 observations. The
case exercises imported and source constructor aliases, pair argument order,
bound capture and unbound receiver effects, Object equality, original parsing
and overflow, runtime Array/List dispatch, optional extrema, deferred listed
suppliers and a virtual source-class override. It walks the closure classes
instantiated by this entry and checks the concrete pinned JVM Float owner
and descriptors through both closure layers. It retains all older refusal
and runtime-origin checks.

A separate compact app compared all 29 selected instance slots with their
unbound invocation equivalents under the ordinary and registered loaders.
All 58 values matched in pairs, including conversion, Comparison,
language hash, numeric equality and signs. The exact closed stream probe
used a real source producer, native Array, canonical Empty, a forwarded
callable alias and deferred listings. It printed 2.75, true, `<null>`, 2.0,
3.0, 3.0 and 4.5 through both launchers. The focused XML, exact source
probes and stdout are under `build/m218d/`.

## 2026-11-26 Exact source audit and boundaries

`python build/m218d/audit.py exact-audit` compared all 53 sources from
the original M218 audit on the M218c and candidate tools with the same
complete Float owner JAR. The semantic results are identical for all 53.
All 20 earlier executable forms ran and retained exact stdout under
each loader. The constructor and imported constructor value, bound
static import, unbound Float method and property, pair and parsing
references, explicit closed minimum, ordinary class unbound and
constructor controls, both transparent source class-alias forms and the
aliased property reference bring the total to 33. The earlier bound Float
reference also continues to run, now through the real owner on the
complete runtime. The 53-file audit, diagnostics and outputs are in
`build/m218d/exact-audit/`.

The ordinary constructor and unbound method controls also ran with no
runtime argument. The existing portable source-library Float callable
refusal gave the same located signature diagnostic on M218c and the
candidate. The genuine M217 owner refused the new Float constructor
value. A source class alias whose constructor changes its argument was
refused. The type alias call and value failed the original language check
because a plain type alias is not a class constructor. Ranged formatter
callables and open generic extrema references remain outside this slice.


## 2026-11-26 Canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **542.264635 seconds**, 87.735 seconds below
budget and 2.008 seconds below the M218c clean. All 27 tasks executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips. All 688 test identities match M218c. The check used
Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
with four workers.

The 874 source, fixture and build paths retained SHA-256
`7d207be4a8c1d678a6eb006b6448f5dcb84be9fb32515e1dc5bae85a68c29a9f`.
The five frozen documentation hashes match. The CLI worker started at
+16.413 seconds, the checker at +12.486 and two JVM workers at +17.818
and +17.829. The CLI check and staging finished last. Float took 20.635
seconds against 20.432 in M218c, and Byte took 28.286 against 28.300.
No common case or the wrapper crossed the clean growth criteria. The full
XML, input and document hashes, timing comparison and worker sample are
in `build/m218d/completion/`.
[Development feedback](development-feedback.md#2026-11-26-m218d-clean-validation)


## 2026-11-26 Staged reproduction

`python build/m218d/replay.py build/m218d/replay` ran from the fresh
isolated staged tools with an empty user home. The complete Float and
authentic M217 products reproduced their established digests and ordered
160- and 159-entry archives. The pinned source bytes match. The packaged
ordinary and registered launches matched all 295 lines. Recompiling the
prior entry reproduced its 256-line oracle and the same Program classes.
Separately compiled producer and consumer classes also match M218c.

The independent observer verified original owner classes, descriptors
and Finished. The older standalone Float forms retained their results and
causal predecessor refusals. The modified complete-owner record was
refused in both source compilation and registered loading. All protected
artifact digests remained unchanged. The artifacts, hashes and logs are
in `build/m218d/replay/`.


## 2026-11-26 Independent review round 1

**CHANGES REQUIRED**

**P2. A checked transparent Float class alias crashes unbound method and property lowering.** The independent `TransparentAliasUnbound.ceylon` declares `class Real(Float original) => Float(original)` and stores `Real.plus` and `Real.strictlyNegative`. The source passes the original typechecker. M218c gave the prior located unsupported class-declaration diagnostic. The frozen M218d compiler with the exact complete runtime exits 3 with an internal missing semantic model error at the ordinary source method path. The isolated `TransparentAliasPropertyOnly.ceylon` also exits 3 at the ordinary property path. Both failures produce empty stdout and publish no application. The selector admits the verified Float slot through the qualifier's checked Float type. The subsequent identity branch still compares the alias declaration with the original Float owner and sends the slot through the unrelated ordinary member resolver. Keep slot selection and lowering consistent for the approved transparent alias, or give a located boundary diagnostic for an excluded form. The probes and diagnostics are in `build/m218d/review-round-1/`.

The isolated compiler reproduced all 58 paired observations across the 29 required instance slots in both verified launchers. The ordered callable witness retained constructor argument and receiver evaluation, virtual dispatch, signed zero and the original supplementary Unicode parse failure. On first-argument or bound-receiver failure it printed only the expected effects and catch markers. A separate source exercised the four closed min and max callables with null results, signed zero, a source producer and repeated lazy suppliers. JVM disassembly showed two nominal Null descriptors, two exact Nothing descriptors, and both native extrema invocations for each applicable absence. Ordinary source constructor and unbound method controls ran without a runtime. The genuine M217 product and a nontransparent class alias received located refusals. Returning a monomorphic Float stream callable or passing it into an ordinary higher-order parameter remains outside the application-local checked transport in this checkpoint. M218c and the candidate both refused those inputs. The current diagnostic identifies the private and public callable carrier boundary.

The reviewer checked the 53 original audit case identities, 47 unchanged successful typechecking results, all 20 prior outputs and the 13 newly executable forms under both loaders. The new packaged ordinary and registered logs match all 295 observations with the exact 256-line M218c prefix. Both archived runtime products reproduce byte for byte with the established 159 and 160 entries. The canonical clean passed all 688 fresh tests and matching test identities on the 874-path freeze `7d207be4a8c1d678a6eb006b6448f5dcb84be9fb32515e1dc5bae85a68c29a9f` and five matching document hashes. The wrapper ran 542.264635 seconds, down 2.008 from M218c. The CLI first test began at +17.125 seconds with two JVM forks and the checker overlapping. Float took 20.635 seconds versus 20.432 and Byte took 28.286 versus 28.300. No comparable clean case crossed both growth thresholds. The corrected freeze still needs the prescribed clean and matched comparison.

## 2026-11-26 Round 2 transparent alias dispatch

Unbound member selection now verifies the original Float slot together with
an admitted qualifier. The Float declaration and checked transparent aliases
share the public Float lowering branch. Ordinary source classes keep their
existing virtual dispatch. The instance member and property cases both use
the actual selected Float declaration when building the closure.

The maintained entry now observes `Real.plus` and `Real.strictlyNegative`,
including one acquisition per receiver and one property evaluation. The
focused case passed with 299 exact output lines and the existing descriptor
checks. Both byte-identical independent round-1 source probes also ran on
both verified launchers. Disassembly verified the actual Float `plus` and
`getStrictlyNegative` instructions. The checked immutable local stream
callable path remains the application boundary. The contract states the
separate limit on helper parameters and results carrying those stream
callables. The focused XML and alias outputs are in
`build/m218d/round-2/` and `build/m218d/alias-r2-preflight/`.


## 2026-11-26 Round 2 canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **541.7784689 seconds**, 88.222 seconds below
budget and 2.494 seconds below the M218c clean. All 27 tasks executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips. All 688 test identities match M218c. The check used
Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
with four workers.

The 874 source, fixture and build paths retained SHA-256
`596d95562857ebe92ea0ae4a90cb52e8d4915967b9510706a0d27599477f23e3`.
The five frozen documentation hashes match. The CLI worker started at
+15.913 seconds, the checker at +13.099 and two JVM workers at +17.454
and +17.465. The CLI check and staging finished last. Float took 20.555
seconds against 20.432 in M218c, and Byte took 28.139 against 28.300.
No common case or the wrapper crossed the clean growth criteria. The full
XML, input and document hashes, timing comparison and worker sample are
in `build/m218d/round-2/`.
[Development feedback](development-feedback.md#2026-11-26-m218d-round-2-clean-validation)

## 2026-11-26 Round 2 staged reproduction

`python build/m218d/replay-r2.py build/m218d/replay-round-2` used the
fresh staged compiler and an empty user home. Both runtime archives
and pinned Float source files reproduced their established bytes. The
packaged ordinary and registered launches matched all 299 observations.
Recompiling the M218c entry retained its 256-line oracle and all 64
Program classes byte for byte. The separate source libraries preserve
all earlier class bytes. The observer retained the owner, descriptor and
Finished checks.

The prior-runtime and altered-record refusals reproduced and the protected
artifact digests matched. The byte-identical alias sources ran through both
launchers using the isolated freshly staged compiler. Their existing results
are 3.0 and true for the two-member probe and true for the property-only
probe. Disassembly verified the actual Float member instructions. The
artifacts, hashes and logs are in `build/m218d/replay-round-2/` and
`build/m218d/alias-r2-final/`.


## 2026-11-26 Round 2 matched growth reconciliation

The two frozen matched runs verified the same 874 inputs. They used the
same three test identities and settings as the M203 and M218c comparisons:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Matched measure | M203 (s) | M218c (s) | M218d initial (s) | M218d repeat (s) |
| --- | ---: | ---: | ---: | ---: |
| Float transport | 14.252 | 21.060 | 21.441 | 21.024 |
| Byte transport | 25.624 | 26.410 | 26.416 | 26.263 |
| Boxed Float owner | 8.264 | 8.260 | 8.284 | 8.276 |
| Wrapper | 49.706 | 57.341 | 57.824 | 57.198 |

The cumulative Float case crosses the growth threshold against M203 in
both comparisons, at +7.189 and +6.772 seconds. The established M218c
comparison accepts and accounts for +6.808 seconds of cumulative tests and
required compiler, publisher and refusal work. The same frozen M218d
input case varied by 0.417 seconds between the two runs. Its individual
changes from M218c are +0.381 and −0.036 seconds. The clean case adds
0.123 seconds. The patched source and maintained fixture do not add a JVM
launch, a source library compile or a publisher invocation. They add
43 output observations and 38 Program class files in the existing case.
[Earlier cumulative timing](milestone-218c-standalone-float-streams.md#2026-11-26-round-4-matched-growth-reconciliation)

The staged phase controls alternated app compiles in two opposite orders.
For the same M218c sources the warmed medians moved by −0.004 and −0.012
seconds and all Program classes matched. The expanded app adds +0.070 and
−0.003 seconds in the warmed groups and +0.088 and +0.096 seconds in each
first-compile comparison. Observer javac medians moved −0.005 and +0.004
seconds with class identity. Across five paired launches per route, the
expanded application added median 0.006 seconds ordinary and 0.009 seconds
registered. The existing observer added 0.006 seconds. A separate replay of
the maintained ClassFile closure walk had a warmed median of 0.004 seconds.
The same in-process JDK jar tool and class-byte verification added 0.012
seconds with the larger archive. Both packaged class inventories reconciled.

The observed necessary work is about 0.13 seconds on the first-compile
path and agrees with the clean-case increase. The initial matched residual
falls within the measured repeat variation. This accounts for the local
cost atop the previously accepted cumulative work. Match XML and logs are
in `build/m218d/matched-timing/` and `build/m218d/matched-repeat/`. The raw
phase values, compiler hashes and package timings are in
`build/m218d/phase/` and `build/m218d/closure-phase/`.


## 2026-11-26 Independent review round 2

**APPROVED**

The selector now requires the original Float qualifier or an admitted transparent class alias and uses the same verified original member for lowering. Both byte-identical round-1 alias reproducers ran using the freshly staged compiler and unchanged complete runtime. The combined method and property probe printed 3.0 and true, and the isolated property probe printed true. Both verified loaders agreed. Disassembly showed `Float.plus(Lceylon/language/Float;)Lceylon/language/Float;` and `Float.getStrictlyNegative()Z`. A separate ordinary class with the same member names still dispatches onto its own methods and properties. It printed 5.0 and true both with and without an explicit runtime. The original imported constructor and property and ordinary constructor and unbound references matched their established audit observations.

The genuine M217 artifact and a nontransparent Float alias still produce located refusals without creating application outputs. The revised contract records the existing application-local stream callable scope. Both unchanged helper escape probes receive checked carrier diagnostics at their parameter or result boundary. The full prior 53-source audit retains all 20 earlier executable forms and adds the same 13 forms, with 47 of the 53 typechecking. The independent review retains round-1 evidence for the 29 instance slots, all four extrema callable descriptors, abrupt evaluation and virtual dispatch. The corrected frozen scope changes only the unbound alias selection and its maintained witness.

Independent archive checks matched all 299 lines under both packaged loaders and the prior 256-line prefix. All 64 prior Program classes, eight producer classes and 18 consumer classes reproduced byte for byte. The fresh staged compiler, preflight stage and restored replay have identical five JAR hashes. Both 159-entry M217 and 160-entry complete runtime bytes match their established artifacts. Independent sources, output, bytecode and validation scripts are under `build/m218d/review-round-2/`.

The canonical wrapper exited 0 in 541.7784689 seconds, 2.494 faster than M218c. The 874 before and after file hashes at `596d95562857ebe92ea0ae4a90cb52e8d4915967b9510706a0d27599477f23e3`, all five document digests and all 688 fresh test identities match. The CLI first case began at +16.767 seconds. CLI, two JVM forks and the checker overlapped at each early sample through +90 seconds. Float increased 0.123 seconds and Byte decreased 0.161. No common clean case crossed both growth thresholds.

The two exact matched measurements on the same freeze put Float at 21.441 and 21.024 seconds, a 0.417-second spread. M218c took 21.060 seconds and M203 14.252. The new case's cumulative growth ranged from 6.772 to 7.189 seconds around the already reconciled 6.808 seconds. Its Byte and boxed control repeats varied by 0.153 and 0.008 seconds. The isolated first compile of the expanded fixture added 0.088 and 0.096 seconds in reversed-order blocks. The extra genuine closure verification took 0.004 seconds, packaging with output digest verification added approximately 0.012, and the ordinary, registered and observer launch medians added 0.006, 0.009 and 0.006. The measured work agrees with the canonical increase. The same-freeze controls account for the remaining matched spread. The timing finding is closed. [Growth reconciliation](#2026-11-26-round-2-matched-growth-reconciliation)


## 2026-11-26 Closure

M218d closes the approved fixed-arity Float callable checkpoint after
[independent review round 2](#2026-11-26-independent-review-round-2).
The 874 reviewed source, build and fixture inputs retained SHA-256
`596d95562857ebe92ea0ae4a90cb52e8d4915967b9510706a0d27599477f23e3`.
The five reviewed document hashes and the exact authorized commit paths
were verified in the working tree and index. Canonical offline validation
passed all 688 fresh tests in 541.7784689 seconds. The matched growth
finding is closed. The staged whitespace check used Git's `cr-at-eol`
setting to retain the reviewed final line endings in the new Java source
and contract. [Canonical evidence](#2026-11-26-round-2-canonical-completion)

Both verified launchers matched 299 observations, preserving the 256-line
M218c prefix. The pinned runtime and all 64 earlier Program classes
reproduced byte for byte. Checked transparent aliases and the original
Float qualifier use the same verified member lowering. The original audit
now executes 33 forms and preserves the 20 previous results. M218 continues
with formatter callable arities and the remaining source acceptance work.
