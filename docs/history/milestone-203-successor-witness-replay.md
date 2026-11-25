# M203 successor witness replay

## 2026-11-25 Investigation and implementation handoff

The probe used M202 at `afae5a4`, Temurin 25.0.4.1+1 on Windows and the
M201/M202 runtime at SHA-256
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
The scalar oracle remains 41 lines. M197's combined oracle consists of
the singleton-map combined, Float, Byte and numeric output files. Their
concatenation is 65 lines. [M197 replay](milestone-197-numeric-replay.md) ·
[M201 aggregation](milestone-201-linked-float-aggregates.md) ·
[M202 deterministic compilation](milestone-202-deterministic-scalar-helpers.md) ·
[M203 contract](../../specs/r4-successor-witness-replay.md)

### Reachable Ceylon and Java boundary

A scratch entry called the original `numeric()` and then
`replay.FloatWitness.observe()` through one explicit Java dependency.
The fixture adapter fetched the actual Float box from the separately
compiled Ceylon producer's Singleton, used the same reference as both
Number and Exponentiable, and called the separately compiled Ceylon
consumer's sign, fraction and powerOf. It then supplied a real
`producer.Values(2,false)` to that consumer's sum and product. The resulting
70 lines retained the 65-line prefix and appended −1, −0.25, 0.0625,
2.75 and −0.0.

Disassembly showed the adapter calling the Ceylon methods. The Ceylon
consumer invoked Number.getSign, Number.getFractionalPart and
Exponentiable.power through their interfaces and invoked Float.sum and
Float.product with the public Iterable descriptor. Both Float static
methods traverse the original runtime slots. A scratch control attempted
to import producer.Values and consumer.Consumer directly into a Ceylon
application with both genuine Ceylon library JARs given as
`--java-dependency`. The compiler exited 1 with missing referenced generic
Iterable and Singleton classes on the imported Java surfaces. The explicit
static Java interop entry used by the probe compiled successfully.

### Registered launch and ownership

The compiler emitted no RegisteredProgram class for the combined source
with an external Java dependency. The scalar compile against the exact
same runtime verified its index and emitted the four launcher classes.
The probe packaged those four files, both independent Ceylon libraries'
class files, and the explicit adapter into the combined application.
It checked destination collisions. RegisteredProgram's class loader
selects the Program from its own packaged application location and its
embedded fingerprint verifies the explicitly supplied runtime.

The registered command's classpath contained only that application.
During the actual combined entry, the adapter confirmed that the
Program, adapter, Values and Consumer shared the named
`ceylon-fenix-application` loader. Its parent defined Float, Number and
Exponentiable, was named `ceylon-fenix-language`, and had the platform
class loader as parent. Float's code source resolved to the explicit
runtime JAR. The ordinary runs checked that these classes used the
system application loader and Float had the same runtime artifact origin.
All checks ran in both application packaging forms. The direct compile
behavior and the explicit fixture packaging distinguish the measured
result from general registered loading of arbitrary dependencies.

### Isolated build and runtime reconciliation

A fresh `git archive afae5a4` supplied the independent source checkout
with no sibling legacy tree. `:cli:prepareCompiler` staged all 15 tasks
offline in 12 reported Gradle seconds. Both working and isolated compilers
rebuilt the Float-aggregate runtime, compiled the Ceylon source libraries
and scalar and combined apps, and compiled the fixture Java entry with
empty source and module paths. The two runtime JARs were byte-identical.
All 57 named scalar classes and all 56 named combined classes in this
scratch fixture package matched by SHA-256. The Ceylon library archives
matched by entry content. Both independently staged sets passed eight
launches each: two applications, two packaging forms, and ordinary and
registered loading with full verification and only `java.base`.

The runtime contains 97 classes and 33 resources. Its 129 index rows
exactly matched the size and SHA-256 of every entry except the index
itself, checked in both directions. The source ledger has 95 data rows
and the omission ledger has 74. Compared with M197 there are eight
additions, four changes and zero removals.

| M197 delta | Entries |
| --- | --- |
| Added classes | Multiplicable, Numeric, Number, Number$impl and Exponentiable |
| Added records | number-protocol-bindings.tsv, boxed-float-protocol-bindings.tsv and float-aggregate-bindings.tsv |
| Changed class | Float |
| Changed records | library-entries.tsv, library-sources.tsv and library-omissions.tsv |

The runtime omission row describing exact Float Singleton transport
predates M200's source Iterable compiler support. The handoff should
state that distinction alongside the genuine remaining native Array
precision, native List fast paths, extrema, parse/format, other owner
and metadata omissions.

### Failure controls

For each compiler trial the final probe used an unused output path and
asserted the actual diagnostic. Compile and registered launch each
exited 2 for a missing Float owner, a changed aggregate binding, and
a binding accompanied by a matching forged index. The latter failed
the compiler's trusted binding fingerprint and the launcher's embedded
index fingerprint respectively. A separate explicit JAR containing the
runtime's reserved Float class exited 2 at compilation. These trials
produced no app stdout or new output. Accepted combined class directory,
application JAR and runtime content digests matched before and after.
An earlier trial using an already existing output directory reached the
normal output-exists check; the final trials used the causal
input-specific diagnostics above.

### Next measured dependency group

The pinned native Float and Array sources at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` were reprobed from scratch
against the successor using M197's same bounded javac controls. Full
Float still reports 18 diagnostics and full Array 317 including
cascades. Exact native Float.sum has two missing Array references.
Removing the Array branch in scratch allows the original List and
iterator paths to compile. The joint unchanged sum/Array control
reports 319 diagnostics. These native dependencies remain separate
from the already published checked Ceylon aggregate loops.

Two exact native methods, Float.smallest(double,double) and
Float.largest(double,double), compiled with their original Name metadata
against the successor without any new runtime class. A verified
`java.base` runner checked both results for finite values, negative
versus positive zero by raw bits, and propagation of NaN. The pinned
Float.ceylon also contains the two original static Ceylon expressions.
The two-operand extrema are therefore a bounded next group to evaluate.
Generic stream min/max, full Array and generated parse/format holders
have separate prerequisites. This measurement proposes no new milestone
or API decision.

### Reproduction

The scratch adapter and combined Ceylon entry, native inputs, complete
working and isolated runtime/application outputs, disassembly, oracle
outputs, and diagnostic logs are under `build/m203/investigation/`.
The following commands use the one-time scratch setup recorded there.

~~~powershell
$p = 'build/m203/investigation'
python "$p/isolated.py"
python "$p/refusals.py"
python build/m197/float-probe.py build/m201/implementation/runtime.jar "$p/native"
python "$p/extrema.py"
~~~

The runtime and witness checks above are investigation evidence.
The maintained replay, frozen completion, timing review and independent
approval remain. M202's clean wrapper took 533.7399824 seconds and its
expanded Byte/scalar replay took 24.226 JUnit seconds. M197's clean
batch-start baseline was 524.359 seconds. R4 still requires both
witnesses on the independently rebuilt full product.

## 2026-11-25 Implementation and focused verification

The maintained Byte and numeric replay builds the M201 Float aggregate
runtime once. It retains the separate Byte libraries, the Number witness
and their Java observers. It adds the two separate Float libraries and an
explicit Java fixture adapter, then compiles the combined Ceylon entry
against that adapter. The entry calls the original numeric method once and
then the adapter. The five new oracle lines follow the unchanged 65-line
prefix. The scalar sources and 41-line oracle are unchanged.

The adapter passes one Float box through Number and Exponentiable and calls
the Ceylon consumer with `Values(2,false)` for the two checked aggregates.
The test checks the adapter and consumer call sites, the public Iterable
and Iterator descriptors and the runtime aggregate bytecode. During the
real combined entry, the adapter checks both defining loaders and code
sources for the Program, adapter, producer, consumer and source Cursor,
and for Float, its interfaces, Singleton and the canonical terminal object.

The direct external Java dependency compile emits no registration launcher.
The fixture checks exactly four scalar launcher classes and inspects their
entry-index fingerprint before copying them into the combined classes.
Each copy refuses an existing target. The combined package checks every
fixture class digest and disjointness from the runtime class inventory. Both
witnesses ran in class directories and JARs in ordinary and registered modes
under `--limit-modules java.base -Xverify:all`. Registered launches supplied
only the application on the launcher classpath and the explicit runtime as
its argument. The checks exercise fixture packaging through the existing
compiler and launcher surfaces.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused wrapper exited 0 in 29 Gradle seconds. The replay case took
27.942 JUnit seconds. The original Byte rejection controls and the new
missing Float and changed aggregate trials reached their input-specific
rejections. The accepted runtime, Scalar JAR, combined JAR and both class
inventories kept their digests. Logs and XML are under `build/m203/focused/`.

## 2026-11-25 Frozen incremental validation

The only changed execution inputs since M202 are the existing CLI test and
three test fixtures. The frozen offline wrapper reused production build
outputs and forced all test tasks to run freshly.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

It exited 0 in **527.9467171 seconds** on Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 688 tests ran freshly, with zero failures, errors or skips (96 CLI,
421 JVM and 171 typechecker). Test identities match M197 and M202. The
before and after 791-path manifests match at SHA-256
`426e797b6ed49e520675067cb299358bff00582ae3b35a05ee8e46b7c7d935bc`.
The command and task timeline, XML, input manifests and comparison are in
`build/m203/completion/`.

| Seconds | M197 clean | M202 clean | M203 incremental |
| --- | ---: | ---: | ---: |
| Wrapper | 524.359 | 533.740 | 527.947 |
| Expanded Byte, scalar and combined replay | 14.933 | 24.226 | 27.553 |
| Float transport control | 12.268 | 13.712 | 13.935 |
| Boxed Float owner control | 9.378 | 9.235 | 9.438 |
| Remaining 95 CLI cases, summed | 494.807 | 495.696 | 498.568 |
| All 421 JVM cases, summed | 766.865 | 759.744 | 773.621 |
| All 171 typechecker cases, summed | 108.046 | 106.692 | 100.540 |

The CLI was last in the incremental run and was followed by staging in both
clean runs. The last CLI suite finished at approximately +527.756 seconds
in M203, +533.542 in M202 and +524.167 in M197 by the XML timestamps. Clean
and incremental wrapper seconds include differing preparation. The last
accepted identical incremental command was M170, which took 601.0565489
seconds for 659 tests before these behavior families were added.
[M170 timing record](development-feedback.md#m170-packaged-r3-witness)

The affected case added 3.327 seconds (13.73%) from M202, below the case
threshold. It added 12.620 seconds (84.51%) from M197. M202's review
resolved the earlier growth attributable to two fresh scalar compiles.
No other case crossed the threshold against either baseline. JUnit sums
measure work across overlapping forks.

### Independent source-only rebuild, packaging and execution

The reproduction archived `afae5a4`, copied the four changed test inputs
and verified all 791 frozen input hashes in the source-only checkout. There
was no sibling legacy checkout. Offline compiler staging executed all 15
tasks in the independent checkout. Both staged compilers independently
rebuilt the successor and compiled the five separate Ceylon libraries, the
Java fixture and observers and both witnesses. Javac used empty source
and module paths and an explicit classpath.

The 57 scalar and 59 combined class entries match by name, size and
SHA-256 in both directions. Both complete application JAR entry inventories
match, with 58 scalar and 61 combined entries. The combined JAR includes
the application license resource. The separately compiled libraries and
Java observer outputs, generated Java, source maps and launcher source
also match by entry. The scalar Program.java digest remains
`9ad606c4741e8739160bd57f7b2506fba76068da82d408ef3644327a1587315b`.
Class-map rows are compared with the same logical paths in both checkouts.

Each rebuild passed all eight oracle launches. Both ordinary classpaths
name the application and runtime explicitly. The registered launches
name only the application on the classpath and take the relocated runtime
as an argument. The loader and origin checks ran through the actual
combined entry. The separate Byte and Number observers also passed for
both rebuilds. Disassembly traces Program to the Java adapter, through
the Ceylon consumer to the Number and Exponentiable interface slots and
the Float aggregate methods. The runtime's aggregate bodies use public
Iterable.iterator and Iterator.next, and the cursor obtains canonical
Finished from the runtime.

### Runtime inventory and refusals

The two runtime JARs match each other and M201/M202 byte-for-byte at
SHA-256 `d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
They contain 97 classes and 33 resources. All 129 entry-index rows match
the actual non-index payloads by path, size and digest in both directions.
The index hash `0182af45c6951b7fa9710a1e5f9d6463c68c70ad307291f9b09109cbf6b1631a`
matches the registered launcher constant. The 95 source ledger rows,
74 omission rows, module version and all six package descriptors are
byte-identical across the rebuilds. The reproduction also verified 63
provenance row digests against their available checked sources or staged
inputs in each checkout. The remaining rows reference pinned upstream
Java or license inputs whose recorded provenance is unchanged.

Relative to M197, five classes were added (Multiplicable, Numeric,
Number, Number$impl and Exponentiable), together with the Number,
boxed Float and aggregate binding tables. Float and the entry, source
and omission ledgers changed. No entry was removed.

All six negative compiler trials exited 2 before emitting any output.
The no-runtime trial rejected the missing path. The removed Float
owner produced a missing-entry diagnostic, and an extra Java dependency
containing Float was refused as a reserved owner. Changed Float bytes
and a changed aggregate binding failed their entry fingerprints. A
matching forged index still failed the compiler's trusted aggregate
binding check and the launcher's embedded index fingerprint. For each
runtime failure, both registered forms exited 2 before any witness
stdout. Across all trials, 127 accepted file digests remained identical,
covering both complete application output directories, application JARs
and the runtime JAR. The attempted output destination remained absent.

~~~powershell
python build/m203/reproduce.py build/m203/rebuilt
~~~

The reported run is in `build/m203/implementation-final/`.
`comparison.json`, `refusals.json`, the two artifact trees and per-command
stdout and stderr preserve the evidence. An earlier proof compared only
JAR classes with the full output directory and exposed the combined
license resource. The final proof compares each full application
inventory, accounting for the JAR tool's added manifest.

### Remaining R4 scope and next dependency group

The omission ledger's exact Float Singleton transport row describes
runtime selection. M200 and this replay demonstrate compiler-emitted
exact source Iterable<Float,Null> traversal across artifacts using the
same public slots. Other collection transport, native Float Array and
List fast paths, Float-precision Array accumulation, stream extrema and
parse and format still have recorded omissions. The same artifact also
retains bounded collection, reification, metamodel, serialization, other
native owners and metadata coverage. Module/package descriptors are
present. Full declaration selection and implementation mapping still
need reconciliation against the target source inventory.
[Full R4 target inventory](r4-inventory.md)

The pinned native controls in the investigation ran against exactly
this runtime digest. Full Float and Array yielded 18 and 317 javac
diagnostics, including cascades. The exact Float.sum body had two
unresolved Array references, and the unchanged sum/Array pair yielded
319 diagnostics. The original List and iterator paths compiled with
only the Array branch excluded in the scratch control. The exact native
Float.smallest(double,double) and Float.largest(double,double) pair
compiled without any new runtime class. Their verified runner checked
finite results, both signs of zero and NaN. The pair extrema are the
next bounded group to evaluate. Full native Array, stream extrema and
generated parse and format holders remain separate. This identifies a
measured group for planning, and R4 still requires both witnesses on
the full independently rebuilt runtime.

### Matched runtime growth comparison

The same three-case CLI command ran serially in warmed M197, M202 and
M203 checkouts. All three worktrees matched their recorded completion
inputs. The control cases cover separately compiled Float transport and
boxed Float ownership.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M197 | M202 | M203 |
| --- | ---: | ---: | ---: |
| Wrapper | 37.219 | 46.909 | 49.706 |
| Expanded Byte, scalar and combined replay | 14.349 | 22.293 | 25.624 |
| Float transport control | 12.944 | 14.541 | 14.252 |
| Boxed Float owner control | 8.279 | 8.322 | 8.264 |
| Two unchanged controls, summed | 21.223 | 22.863 | 22.516 |

The matched comparison measures 3.331 seconds (14.94%) specific to the
expanded case from M202 and 0.347 seconds less across the controls.
The M197-to-M202 case delta was already 7.944 seconds in these runs.
M202 retained both independent scalar compiles after phase measurements
accounted for their cost. M203 adds two independent Float compilations,
scalar packaging, four additional verified success launches and the
missing-owner and altered-binding checks from the combined entry. It
reuses the same runtime across both witnesses, one javac invocation for
all observers and two fresh scalar compiles. Complete isolated rebuilding
and additional artifact mutations run separately as completion evidence.
No additional case crossed the growth threshold. The matched logs and
XML are in `build/m203/matched-timing/`.
[M202 independent timing decision](milestone-202-deterministic-scalar-helpers.md#2026-11-25-independent-review-round-1)

## 2026-11-25 Independent review round 1

**APPROVED** against `afae5a4` and manifest
`426e797b6ed49e520675067cb299358bff00582ae3b35a05ee8e46b7c7d935bc`.
All 791 actual input paths, sizes and hashes and the frozen documentation
hashes matched. The M197 and M202 timing worktrees matched their original
validated inputs. The incremental task log shows all three test tasks
executed. Independent JUnit XML counts confirm 688 matching cases with zero
failures, errors or skips.

A fresh independent `python build/m203/reproduce.py build/m203/review/rebuilt`
run staged the source-only isolated compiler offline with all 15 tasks
executed in 11 Gradle seconds. Its comparison report matched the
implementation report byte-for-byte. The two rebuilds reproduced the
130-entry runtime at
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`,
the five source JARs, 57 scalar classes and 59 combined classes. The full
JAR comparisons included the manifest and combined license resource.
All 16 verified launches matched the unchanged 41-line scalar oracle
and the 70-line combined oracle with its unchanged 65-line prefix.
Independent checks reconciled all 129 index rows and all 95 provenance
rows, including upstream pins checked against the recorded Git revision.

The direct external Java dependency compile produced no registered launcher.
The fixture packages the four scalar launcher classes only after checking
their inventory, runtime index fingerprint and destination collisions.
The combined entry ran through the explicit Java adapter, the separately
compiled Float classes, and the verified runtime interface and aggregate
methods. Its real launches established the application and runtime loader
origins, including the source Cursor and canonical Finished. A scratch
probe invoked the actual fixture copy guards with a preexisting launcher,
a mismatched index and a duplicate source-library class. Each refused
before copying and preserved the existing bytes. This evidence covers the
explicit fixture package and its manually assembled registration path.

The independent rebuild repeated all six negative compiler trials and
the applicable registered refusals in both packaging forms. The compiler
and launcher diagnosed the affected owner, binding or index before witness
stdout. The new output path remained absent. Independent checks matched all
127 protected artifact digests after the trials. The scratch two-operand
extrema control also ran against the independently rebuilt runtime and
confirmed finite values, signed zero and NaN. The 74 omission rows and
native dependency probes preserve the documented scope, including pending
Array precision, native stream extrema, parse and format, and the full R4
inventory and witness replay.

The fresh incremental suite ran in 527.9467171 seconds. It used the same
command as the 601.0565489-second M170 reference. CLI finished last. M197
and M202 used the clean command, so their wrapper times are recorded
alongside the incremental result. The expanded case grew 3.327 seconds
from M202 and 12.620 seconds from M197 in those completion runs. The
matched warm controls confirmed +3.331 seconds from M202 and −0.347
seconds for the unchanged Float cases. The M197-to-M202 portion was
already +7.944 seconds under the same matched command. The additional
M203 work covers separate Float sources, both packaged entry forms and
causal refusals, reusing the runtime build and observer setup. The prior
M202 timing decision covers the retained fresh scalar compiles. No new
growth threshold crossed against the preceding accepted candidate.
[Incremental and matched timing evidence](development-feedback.md#2026-11-25-m203-matched-timing-comparison)

## 2026-11-26 Closure

[Independent round 1](#2026-11-25-independent-review-round-1) approved
M203. The working and staged production and test inputs matched all
791 paths in the reviewed manifest at SHA-256
`426e797b6ed49e520675067cb299358bff00582ae3b35a05ee8e46b7c7d935bc`.
The matching incremental offline invocation passed 688 fresh tests in
527.9467171 seconds. Independent source-only rebuilds reproduced the
130-entry runtime, 57 scalar classes and 59 combined classes. The
41-line scalar and 70-line combined oracles matched in all 16 verified
launches. Causal refusal probes preserved every accepted artifact.

M203 and the approved M198–M203 batch are closed. The combined
registered replay uses the compiler-generated scalar launcher inside
an explicitly assembled fixture. General Ceylon binary imports and
registered loading of an external dependency graph remain open.

## 2026-11-26 Batch reassessment

The successor publishes original Number and Exponentiable protocol
linkage, verified runtime Float dispatch, the checked Float sum and
product loops and their existing traversal slots. Separately compiled
source Iterable and Iterator implementations supply Float payloads and
canonical Finished. Deterministic helper allocation reproduces the
scalar classes across independently staged compilers. The rebuild and
runtime inventory cover this bounded product. R4 still requires full
JVM declaration selection, native and generated closure, complete
artifact reconciliation and both witnesses on the full independently
rebuilt runtime.

The next measured candidate is the original two-operand Float
`smallest` and `largest` group. The exact native bodies compiled against
the reproduced successor with existing metadata and no new runtime
owner. A verified run observed finite values, signed-zero ordering
and NaN. Native Float Array and List fast paths, Float-precision Array
accumulation, stream extrema and parse/format remain separate. The
native probe measured 317 diagnostics for full Array and 319 for the
unchanged Float.sum/Array pair, including cascades. Exact Float.sum
alone reported two unresolved Array references. Further milestone
scope awaits a separate request and approval.

The M197 clean baseline took 524.3585822 seconds, M202's clean run
took 533.7399824, and M203's incremental run took 527.9467171.
CLI remained the final test project. The matched case comparison
attributed 7.944 seconds of replay growth to the work already present
in M202 and 3.331 seconds to the added M203 coverage, with unchanged
Float controls taking 0.347 seconds less from M202. The matching
completion run stayed 102.0532829 seconds below the 630-second limit.
[Validation and timing](development-feedback.md#2026-11-25-m203-matched-timing-comparison)
