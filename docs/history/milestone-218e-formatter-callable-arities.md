# M218e checked formatter callable arities

The user approved implementation, independent review and local closure as
part of the M204–M219 batch. Baseline `c4350a348654a194e161048faec9c40d305d8826`
is the closed M218d checkpoint. See the [contract](../../specs/r4-formatter-callable-arities.md).

## 2026-11-26 Implementation and focused checks

The application closure representation uses the checked finite required
minimum and maximum arity. Its private JVM interface and implementation
have one invocation method per admissible prefix. Passing a fixed view
uses the existing closure adapter and dispatches to the applicable method.
The Character or Null fixed alternatives use the verified optional Character
carrier. The Binary.set-specific lowering and the published source-library
callable shapes retain their prior execution paths.

Both imported formatter declarations use the M212 completion helper for
supplied and omitted formals. The shorter closure bodies call the verified
native owner default helpers in order and finish at the full formatter
entry. The full callable passes all arguments. Ordinary checked application
functions with supported scalar defaults call their existing definition-owned
default bodies through the same private overloads. They preserve earlier
parameter dependencies and definition-specific outputs even when two
references share one checked callable signature.

~~~powershell
.\gradlew.bat :cli:prepareParser :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The maintained case passed with 333 output observations under both verified
launchers. The new 34 lines preserve the full 299-line M218d prefix.
The case checks all inferred arities, all fixed prefixes, the fifth optional
views, alias and deprecated targets, Unicode, explicit null, supplied
argument side effects, abrupt cutoff and the separate ordinary defaults.
The ClassFile check verifies the exact formatter owner and full descriptor
for every overload and the exact ordered sequence of omitted default helper
descriptors. All earlier case coverage remains active. Focused XML is in
`build/m218e/focused.xml`.

The isolated prior audit examples for fixed and inferred formatter callables,
the deprecated reference and the ordinary default case each passed both
loaders. The staged range-effects probe also exercised an immutable copy,
explicit null and Character, dependent default effects in order and a
throwing supplied argument. The original zero-, six- and named-indirect
fixtures still fail checking at their original source locations. Their
independent logs and generated programs are in `build/m218e/second-probe/`.

## 2026-11-26 Exact source audit and preflight

`python build/m218e/audit.py exact-audit` compared the original 53-source
matrix against M218d and the candidate, with the same complete owner JAR.
All semantic outcomes match. Both loaders ran all 33 previously executable
sources with byte-identical stdout. The eight new executions are
`UnaryFmtRef`, `AllFmtRef`, `PartialFmtRef`, `DepFmtRef`, `OrdinaryDefault`,
`Float3Callable`, `Float4Callable` and `Float5Callable`, bringing the total
to 41. The original zero-, six- and named-indirect forms remain negative.

A fixed unary reference passed through an ordinary checked value parameter
and returned from an ordinary checked function. Both launchers printed
3.5 and 4.5. An ordinary defaulted range with dependent defaults also ran
without any runtime argument and printed 18 and 15. Baseline and candidate
source-library builds refused the same public String callable shape with
the same located signature diagnostic. The genuine M217 runtime refused
the new formatter callable form. Logs are in `build/m218e/controls/`.

The staged preflight matched both established complete-owner and M217
runtime archives and all 333 observations under both launchers. It rebuilt
the earlier 299-line entry and all 102 Program class bytes, and retained
separately compiled producer and consumer classes. Both altered-record
refusals and protected artifact hashes matched. Evidence is in
`build/m218e/exact-audit/` and `build/m218e/replay-preflight/`.

## 2026-11-26 Initial clean attempt and updated expectation

The first frozen clean run reported a failing assertion in
`CallableCompilerTest.positionalDefaultsRejectOtherDeclarationAndReferenceForms()`
at +28.607 seconds. Its first source expected an initialized reference to a
one-parameter ordinary defaulted function to fail. The reference compiled
under the approved application defaulted-callable behavior. The other five
source shapes retain their unsupported status. The run was cancelled after
recording the failure and the wrapper exited at 111.4450312 seconds. Only
the identified wrapper client for this invocation was stopped. Its test
workers exited before focused validation resumed. The 876-path manifest,
wrapper log and cancellation are retained in `build/m218e/completion/`.

The same maintained test identity now executes the ordinary source shape,
including the zero- and one-argument fixed views and inferred range. It
continues to assert all five other refusals. Production inputs and the
333-line CLI fixture are unchanged from the first frozen attempt.


## 2026-11-26 Round 2 canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **536.4417862 seconds**, 93.558 seconds below
budget and 5.337 seconds below the M218d clean. All 27 tasks executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips. All 688 test identities match M218d. The check used
Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
with four workers.

The 876 source, fixture and build paths retained SHA-256
`1d6412b70e410d01b6eaddd1844bf98ae123fb4cd9ebd97d1aa995ebfdf35534`.
The five frozen documentation hashes match. The CLI worker started at
+14.187 seconds, the checker at +11.602 and two JVM workers at +15.925
and +15.937. The CLI check and staging finished last. Float took 20.879
seconds against 20.555 in M218d, and Byte took 28.197 against 28.139.
No common case or the wrapper crossed the clean growth criteria. The full
XML, input and document hashes, timing comparison and worker sample are
in `build/m218e/round-2/`.
[Development feedback](development-feedback.md#2026-11-26-m218e-round-2-clean-validation)

## 2026-11-26 Staged reproduction

`python build/m218e/replay.py build/m218e/replay` used the fresh staged
compiler, an empty user home and explicit local inputs. The pinned Float
sources and both established runtime archives are byte identical. The
ordinary and registered packaged launchers matched all 333 observations.
Separate rebuilding of the previous entry matched all 102 earlier Program
classes and the 299-line oracle. The separately built producer and consumer
classes, observer and genuine predecessor controls also matched. A tampered
runtime record was refused with the expected fingerprint diagnostic in
both source compilation and registered loading. Every protected digest
was preserved. Staged artifacts and logs are in `build/m218e/replay/`.

The comparable clean JVM test that now executes ordinary callable arities
retains the original identity. Its runtime moved from 5.406 to 5.739 seconds
as one unsupported case became an actual compile and execution while five
existing refusals remain. The full wrapper ran 5.337 seconds faster than
M218d with all 688 identities unchanged.


## 2026-11-26 Matched growth reconciliation

The matched run verified all 876 frozen paths and used the original three
CLI test identities and settings:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Matched measure | M203 (s) | M218d repeat (s) | M218e (s) |
| --- | ---: | ---: | ---: |
| Float transport | 14.252 | 21.024 | 21.149 |
| Byte transport | 25.624 | 26.263 | 26.587 |
| Boxed Float owner | 8.264 | 8.276 | 8.300 |
| Wrapper | 49.706 | 57.198 | 57.733 |

Float grew 6.897 seconds against M203 and still crosses the cumulative
threshold. The established M218d measurements account for 6.772–7.189
seconds of batch growth. M218e stays within that measured range. The local
Float change is +0.125 seconds. Unchanged Byte and boxed owner cases move
+0.324 and +0.024 seconds. The comparable clean Float case adds 0.324
seconds, within the 0.417-second repeated matched spread measured on the
prior candidate. The expanded CLI fixture adds 34 lines and 23 Program
classes. Its source-library and runtime work and launch count are unchanged.
[Prior timing review](milestone-218d-checked-float-callable-references.md#2026-11-26-round-2-matched-growth-reconciliation)

In reversed-order staged compile groups the same M218d source added 0.031
and 0.038 seconds to the warmed medians, with exact older Program class
bytes. Expanding the fixture added another 0.037 and 0.068 seconds in those
warmed groups. The expanded first compile added 0.119 and 0.158 seconds
relative to the old compiler on the old fixture. Observer javac moved
+0.004 and −0.003 seconds with byte identity. Ordinary, registered and
observer launch medians added less than 0.001, 0.001 and 0.005 seconds.
The exact ClassFile closure check took 0.003 seconds warmed, and adding
the new classes to the JDK jar tool pass with digest verification added
0.007 seconds. These measured phases account for the local increase within
the existing batch range. Logs, phase values and staged hashes are in
`build/m218e/matched-timing/`, `build/m218e/phase/` and
`build/m218e/closure-phase/`.


## 2026-11-26 Independent review of corrected freeze

**APPROVED**

The sole input change after the cancelled attempt is `CallableCompilerTest.java`. Its existing test identity now invokes the original ordinary defaulted declaration through inferred and fixed zero- and one-argument views. The five unrelated negative source rows are identical. The 29 focused JVM cases and one focused CLI case all passed. Production and maintained CLI fixture bytes match the first freeze.

The independently staged formatter probe used the real static and deprecated owners under both verified loaders. Each supported arity produced the expected text. Fixed Character-only and Null-only views transmitted the supplementary separator or null through ordinary helper argument and result slots. Disassembly verified separate JVM invocation overloads, the original `(DJJILceylon/language/Character;)Ljava/lang/String;` target and the exact omitted default helper suffix in formal order for each owner and each arity. The independent no-runtime ordinary probe verified zero required arguments, dependent defaults, fixed forwarding, a void defaulted call and abrupt cutoff during both supplied argument and default evaluation. A failed supplied argument suppressed later argument and default effects. A failed default suppressed the later default and function body.

The original zero- and six-argument formatter cases and named indirect call retain their located checker failures. The genuine M217 runtime refused the new formatter reference. The portable source-library formatter callable produced the same located signature diagnostic on both compilers. The accepted inferred Binary.set argument shapes printed 130 and 0 on both loaders with M218d and M218e. The explicit fixed two-parameter Binary.set assignment is an inherited limitation outside this formatter checkpoint. Both compilers report the same incompatible generated callable signatures. Sources, logs and disassembly are under `build/m218e/review-round-2/`.

The original audit retains all 53 case identities and 47 successful typechecks. Both loaders reproduced the 33 earlier executable outputs exactly and ran eight new forms for a total of 41. Fresh replay matched all 333 lines and the exact 299-line predecessor prefix under both packaged loaders. The 102 prior Program classes, eight producer classes and 18 consumer classes matched byte for byte. All five staged compiler JAR hashes and both 159- and 160-entry runtime hashes match the retained artifacts.

The corrected freeze `1d6412b70e410d01b6eaddd1844bf98ae123fb4cd9ebd97d1aa995ebfdf35534` retained 876 input files and five document hashes. All 688 fresh test identities passed in 536.4417862 seconds, down 5.337 from M218d. The first CLI case began at +15.141 seconds while the checker and JVM forks were active. The comparable clean Float case increased 0.324 seconds without crossing both growth thresholds. The same-identity JVM defaults case performed the new real execution in place of one refusal and took 0.333 seconds longer.

The exact matched Float case ran in 21.149 seconds, up 0.125 from M218d and 6.897 from M203. That cumulative value is inside the reconciled M218d range of 6.772 to 7.189 seconds. Byte and boxed controls increased 0.324 and 0.024 seconds. Opposite-order blocks measured the complete newly expanded first compile at +0.119 and +0.158 seconds. The measured extra closure verification and package hash work added 0.003 and 0.007 seconds. The three full launches added medians of 0.000, 0.001 and 0.005 seconds. The named measurements account for the local increase and preserve the existing cumulative coverage. This closes the growth review. [Matched growth reconciliation](#2026-11-26-matched-growth-reconciliation)


## 2026-11-26 Closure

M218e closes the formatter callable arity checkpoint after
[independent approval](#2026-11-26-independent-review-of-corrected-freeze).
The working tree and index matched all 876 reviewed inputs at SHA-256
`1d6412b70e410d01b6eaddd1844bf98ae123fb4cd9ebd97d1aa995ebfdf35534`,
the five reviewed document hashes and the exact authorized paths. The
canonical offline check executed all 688 fresh tests in 536.4417862 seconds.
The matched growth finding is closed. [Canonical evidence](#2026-11-26-round-2-canonical-completion)

Both launchers matched all 333 observations and retained the 299-line
predecessor prefix. The 102 predecessor Program classes, source-library
classes and runtime archives matched byte for byte. The original audit
executes 41 forms and retains all 33 previous executable results.
M218 continues with constrained reified Absent forwarding.
