# R4 gate audit at the M170 baseline

## Baseline verification, 2026-11-24

Fenix main was clean at `c39a473be843d998e00d465a6668869b2ad251e5`. The
reference checkout HEAD matched the source pin
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Temurin was 25.0.4.1+1.
Recomputed the SHA-256 of each of the 626 paths in
`build/m170/inputs-after.json`, and every file listed in
`build/m170/audit/inputs-and-products.json`. All matched. Replayed the five
`run-*` command arrays from `build/m170/audit/commands.json` against the
checked-in 24-line oracle. All exited 0, with matching lines and empty stderr.
From an unrelated temporary working directory, ran the following with absolute
paths and a fresh destination:

~~~text
java -cp <fenix>/cli/build/parser/lib/* org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-ordering <temp>/ordering.jar
~~~

Exit 0. The 30-entry artifact reproduced SHA-256
`65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b`.
This probe used the staged compiler. The [M170 completion](milestone-170-packaged-r3-witness.md)
is the matching fresh-suite result, 659 passes in 601.0565489 seconds.
No fresh full-suite time is claimed for this investigation.

## Native semantic probe

Export just `language/src/ceylon/language` with `git archive --format=zip`
at the pin and extract into a scratch directory. With the current staged
compiler, compile and invoke the existing experiment from the project root:

~~~powershell
$probe = 'build/r4-investigation/semantic'
javac -cp 'cli/build/parser/lib/*' -d "$probe/classes" specs/experiments/language-library-reuse/LibraryModelProbe.java
foreach ($mode in 'any','jvm') {
    java -cp "$probe/classes;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.LibraryModelProbe "$probe/language/src" "$probe/$mode" $mode
}
~~~

Both probe processes exited 0 (they report diagnostics on stdout). The 223
non-descriptor units had 0 errors in ANY and 157 in JVM mode. JVM errors
by file were StringBuilder 74, serialization/NativeMap 16, process 15,
Contextual and StringTokens 9 each, runtime, serialization/NativeDeque and
system 8 each, formatFloat, identityHash, infinity, operatingSystem and
parseFloat 2 each. The probe explicitly binds units, bypasses descriptor
processing, and stops at checking. A future trusted build must validate the
module and six package descriptors, select the JVM branches and lower or
bind each selected implementation. Checking a declaration does not establish
that its owner can be loaded or called.

## Obligations and acceptance evidence still needed

| Original R4 obligation | Current evidence | Closure test |
| --- | --- | --- |
| Trusted source selection and real JDK signatures | Pinned subset builder and checked neutral source graph. JVM probe reproduces all 13 failing files. | Check complete trusted JVM selection including descriptors and Java replacements. Resolve real JDK overloads, bounds and instance members. Lower the selected syntax. Verify ordinary source admission separately. |
| Native linkage, helpers, holders, annotation and descriptor bodies, runtime metadata | Generated Finished/Comparison/Comparable/ordering owners, projected annotations and separately compiled native owners have bounded artifact tests. Several implicit carriers, annotation fields and metamodel are recorded omissions. | Compare declaration-to-owner, erased/generic signatures, bridges, defaults, reified arguments, native/generated references and metadata values to the agreed source contracts. Invoke across each required boundary. |
| Modern JDK and explicit local artifact seams | Isolated javac, verified local runtime argument, class-entry verification and relocated application runs exist for known products. | Supply the complete product explicitly, independently of plain Java inputs. Test metamodel-bearing registration and used-path resource lookup with a JDK 25 implementation. Fail locally for missing/conflicting/tampered inputs. |
| Entire closed mixed set compiled with standard javac | Builder stages selected generated Java plus pinned/adapted native sources into an isolated compilation. An independently reproduced ordering artifact is available. | Compile every real implementation in each mutually dependent source group together as needed. Verify source hashes, regeneration, native adaptations and required resources in a clean isolated checkout with no sibling, seed, legacy reader/fork or prebuilt Ceylon inputs. |
| All target classes/resources included | Existing slice manifests describe individual products. Source membership, generated declarations, execution and installed resources have distinct denominators. | Reconcile every source and build contract to concrete artifact owners/resources or justified replacement/out-of-target status. Compare expected and actual names and hashes in both directions, including synthetic outputs; require zero temporary omissions. |
| Singleton, iteration, emptyOrSingleton, text/List/Character, captured Callable | R2 reference-export Java consumers, R3 source-linked collection/capture cases and independent ordering runtime are separate witnesses. None executes this complete program. | Run one separately compiled Ceylon application in a new JVM using the independently built runtime. Observe canonical Finished identity, zero/one/null element, boxed value equality, default argument effects, supplementary Character and captured map evaluation. Inspect cross-artifact instructions and class origins. |
| Existing scalar programs; hash/ABI and separate JVM; no missing classes on used paths | M170 verifies five forms, actual linked owners and disjoint payloads for one representative application. | Run existing scalar coverage against the complete product, compare public/used ABI and class bytes, inspect JDK dependencies and execute representative linked paths with no compiler on the runtime classpath. Confirm reproducibility by rebuilding from clean source inputs. |

The [original gates](../../specs/language-library-reuse-report.md),
[R2 assessment](milestone-134-source-libraries-and-reference-bridges.md#2026-11-23-r2-reassessment)
and [R3 exit evidence](r3-exit-audit.md) govern the classification.
Full metamodel, serialization, process, service and resources behavior and
legacy JVM behavior-suite accounting remain R5. Their required build inputs,
owners, metadata, resources and functionality reached by R4 witnesses count
toward R4. Any open required entry keeps the R4 assessment open.

The [checked dependency table](r4-checked-dependencies.tsv) reports the shortest
reference distance from each acceptance root to every reachable Ceylon source
in the probe. Zero identifies the root and a dash means unreachable. To reproduce,
traverse the first two columns of the emitted JVM `semantic-edges.tsv` breadth
first from each root, including both member-expression and simple-type edges.
Seven roots reach 150 units each; emptyOrSingleton reaches 151. This source
graph includes annotations and declarations, omits unresolved Java references,
and cannot by itself predict emitted owners or runtime reachability. Compare
it with the actual outputs, native compilation and separate-process class
linkage when admitting an executable set.

## 2026-11-25 Reassessment after the packaged map witness

The M185 application approved in independent round 3 uses one public `Iterable.map` slot for
Singleton and a source producer. A relocated JVM sees eager and lazy
timing, the boxed result and its descriptor, canonical Finished,
one-null Singleton, both `emptyOrSingleton` branches and the linked
scalar `infinity`. The independent libraries and separate Java observer
cover the optional callback and defining artifacts. The latest slice
still has 98 entries. This application and the independent libraries
establish those paths against that slice.
[M185 review and closure](milestone-185-packaged-map.md#2026-11-25-independent-round-3-and-closure)

The collection and scalar obligation remains open for the complete
runtime. The combined application still needs the native text and List
paths, supplementary Character through that text/List path, and
default-argument behavior and effects. The standalone native Character
artifact exercised by M175 is separate evidence.

The target has 230 Ceylon units, 162 JVM runtime Java candidates after
the IDE exclusion, one maintained wrapper template and an unresolved
support closure. The next complete build must select all trusted JVM
sources and process the seven module/package descriptors, compile or
bind the real implementation closure, and reconcile every required
class and resource with the complete expected inventory. It must also
run the representative collection and scalar paths from independently
built complete artifacts. Source declarations, binary owners and
packaged resources remain separately accounted for.
[R4 target inventory](r4-inventory.md) ·
[R4 acceptance contract](../../specs/language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)

## 2026-11-25 Text witness planning probes

Baseline `ce29aed435ea859d433f2642cfc75b3ab722473a`, pinned legacy checkout
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Temurin 25.0.4.1+1.
Used the M185 round-3 replay's `products/working.jar`, SHA-256
`321e7f8f0d4df2f75b55f0b0cdb5c3bc6b96ee34e646c82fdf45a81aa6f791d6`.
Fresh isolated javac invocation, with scratch paths substituted below:

~~~powershell
javac --release 25 -proc:none -implicit:none -XDrawDiagnostics -Xmaxerrs 1000 -sourcepath <empty> --module-path <empty> -cp <runtime> -d <classes> ../ceylon-eclipse/language/runtime/ceylon/language/String.java
~~~

Exit 1, 323 diagnostics including cascades, zero classes. The log is in
`build/r4-post185-planning-d79b99b6/String-javac.txt`. A scratch Java
carrier with the original static getSize, pad default provider and two
static pad overload bodies compiled with `javac --release 25`. Running
`java --limit-modules java.base -Xverify:all -cp <classes> PadProbe`
exited 0. The four assertions cover supplementary size, space padding,
supplementary padding and receiver identity at the requested size.

A second scratch Java probe used the real binary name
`ceylon.language.String`, 12 verbatim native methods and the native
StringIterator with a reduced List<Character> header. Javac and a fresh
`java.base`-only, fully verified observer both exited 0 against the
M185 runtime. The observer checked supplementary indexed reads through
List.get, size and rest, out-of-range null and overflow, independent
cursors and canonical Finished, boxed equality/hash and membership,
and null-preserving boxing. This establishes compatibility of those
selected bodies with the tested List slots in isolation.

The investigator ran six independent staged CLI probes. Each
`cli/typecheck.java --source-root` call exited 0. Each
`cli/compile.java --library --source-root … --language-runtime … --out …`
call exited 1 and published no JAR.

| Probe | First reported boundary |
| --- | --- |
| String.pad with omitted fill | Direct calls to supplied members only |
| String.contains with Character | Direct calls to supplied members only |
| String.startsWith with List<Character> | Source-reference parameter types |
| String constructor with a Character stream | Linked Integer Iterable shapes only |
| Fixed-binary Boolean predicate factory | Fixed-unary Integer Callable shapes only |
| everyPair wrapper | Inline required reference parameter boundary |

These planning runs used the staged compiler and scratch inputs. No new
compiler behavior or suite result was established.
[Proposed batch](../../specs/r4-text-list-witness-proposal.md)


## 2026-11-25 Reassessment after the combined packaged witness

The M188 combined Ceylon application preserves the M185 map behavior
and adds native String membership, boxed equality, supplementary
Character, both padding forms and an effectful positional default.
It runs both the native String prefix fast path and the original
List prefix implementation through everyPair. A separate observer
checks the defining artifacts, bridge, List size guard and ordered
cursor acquisition and pulls. The timed clean build and isolated
replay concern the bounded 107-entry product.
[M188 review and closure](milestone-188-packaged-text-list.md#2026-11-25-independent-round-1-and-closure)

R4 remains open. The complete product requires selecting trusted JVM
sources, processing all seven module/package descriptors, and
compiling the full mixed implementation closure. It also requires
verified explicit local registration and resource lookup for the
used paths, two-way class/resource reconciliation with zero temporary
omissions, and the collection and scalar witnesses on the independently
reproduced complete artifact.
[R4 target inventory](r4-inventory.md) ·
[R4 acceptance contract](../../specs/language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)

M186 through M188 are closed after independent review. The next milestone
requires scope approval.
[End-of-batch reassessment](milestone-188-packaged-text-list.md#2026-11-25-batch-reassessment)

## 2026-11-25 Reassessment after original descriptor processing

M189 closed after independent round 1. The trusted builder processes the
seven original module and package descriptors and emits deterministic
metadata in the bounded 108-entry runtime. The JVM import records both
the declared version and its installed JDK resolution. The compiler
verifies that resource as part of the explicit artifact, and the
combined M188 application and observer reproduce against it.
[M189 review and closure](milestone-189-language-descriptors.md#2026-11-25-independent-round-1-and-closure)

The next approved step is M190 registration and runtime lookup tied to
the explicit artifact and its defining loader. The complete trusted JVM
source selection and mixed implementation closure, class and resource
reconciliation, and the collection and scalar witnesses on that complete
reproducible product remain R4 requirements.
[Approved M189–M190 scope](../../specs/r4-language-descriptors-proposal.md)

## 2026-11-25 Reassessment after explicit runtime registration

The M189–M190 batch is complete. The verified local artifact supplies
module and package facts, language class owners and resource bytes to
the registered launch of the bounded combined witness. Independent
review confirmed that the loader uses verified bytes after registration
and that the ordinary launch remains available.
[M190 review and closure](milestone-190-runtime-registration.md#2026-11-25-independent-round-1-and-closure)

The complete JVM product still requires the remaining trusted source
selection and mixed implementation closure, class and resource
reconciliation, and the collection and scalar witnesses against the
complete reproducible artifact. Measure the dependency closure and
execution cost of a first model-bearing consumer or an original JVM
native group before proposing the next milestone. Implementation of
the next milestone requires scope approval.
[Batch reassessment](milestone-190-runtime-registration.md#2026-11-25-batch-reassessment)

## 2026-11-25 Reassessment after runtime-owned Float

M191 closed after independent round 1. The reproducible 109-entry
artifact owns Float boxing, unboxing and nominal identity, including
symmetric mixed equality and hash behavior. The 41-line scalar
witness uses the verified runtime Float owner and keeps its Byte
helper. Ordinary and registered launches also preserve the combined
M190 witness. The full JVM product and original Float implementation
closure remain open.
[M191 review and closure](milestone-191-boxed-float.md#2026-11-25-independent-round-1-and-closure)

The next approved step is M192's separately compiled
Singleton<Float> transport. Its witness exercises an original
Singleton and cursor with the runtime-owned Float descriptor and
payload across producer and consumer artifacts.
[Approved M192 scope](../../specs/r4-boxed-float-proposal.md#m192--transport-float-through-the-original-singleton)

## 2026-11-25 Reassessment after Float Singleton transport

M191 and M192 are closed after independent review. The 110-entry
reproducible runtime owns Float boxing, nominal identity and mixed
numeric equality and hash. The original Singleton retains the box
through first and iterator pulls across independent source libraries.
The 41-line scalar and 50-line combined witnesses reproduce through
ordinary and registered launch. The private Float stream behavior
that the first review flagged also passes under both runtime variants.
[M192 review and closure](milestone-192-float-singleton.md#2026-11-25-independent-round-2-and-closure)

The complete JVM product still requires trusted source selection,
mixed implementation closure, reconciliation of the full class and
resource inventories, and both witnesses on that independently
reproduced artifact. The next proposal should identify a bounded
remaining implementation closure and measure its native, generated
and resource dependencies.
[M191–M192 batch reassessment](milestone-192-float-singleton.md#2026-11-25-m191m192-batch-reassessment)

## 2026-11-25 Post-M192 numeric planning probe

Fenix baseline `d647ab0`, legacy reference HEAD
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Temurin 25.0.4.1+1.
The M192 replay's `build/m192/replay/products/working.jar` had SHA-256
`1617b59165d8b5850de3f8e5c62f985aa69589658a2c69f8413099b30fba7f55`.
With empty source/module paths and output directory, ran:

~~~powershell
$probe = 'build/r4-post192-numeric'
New-Item -ItemType Directory -Force "$probe/empty","$probe/classes" | Out-Null
foreach ($owner in 'Byte','Float') {
    javac --release 25 -proc:none -implicit:none -XDrawDiagnostics -Xmaxerrs 1000 -sourcepath "$probe/empty" --module-path "$probe/empty" -cp build/m192/replay/products/working.jar -d "$probe/classes" "../ceylon-eclipse/language/runtime/ceylon/language/$owner.java"
}
~~~

Each exited 1 and emitted zero classes. Byte produced 26 diagnostics,
including cascades from absent Binary, Invertible, their companions and
metadata. Float produced 54 diagnostics, including cascades from missing
numeric protocol owners, Array, the Iterable indexed slot and parse and
format holders. Source inspection identified three paths in Float.sum,
through primitive Array, List indexed reads and general Iterator.
The counts describe standalone compilations against the M192 slice.
No compiler changes or fresh suite validation were performed.
[Approved batch](../../specs/r4-linked-numeric-witness-proposal.md)

## 2026-11-25 Reassessment after the numeric replay

The M193–M197 slice adds the checked additive and bitwise protocols,
the complete original native Byte owner and Byte Singleton transport.
The M197 replay reproduces the M196 product exactly at 122 entries.
The same isolated rebuilt JAR takes the unchanged 41-line scalar
and expanded 65-line combined witnesses through ordinary and registered
launch, with Byte and Float owned by the relocated runtime. Its numeric
delta from M192 reconciles all classes, resources and provenance
in both directions.

The projection still records 70 omission rows and the full JVM target
has a wider inventory. The remaining gate requires complete trusted JVM
source selection, the closed mixed implementation with generated metadata
and resources, zero temporary omissions and both witnesses passing against
the independently reproduced complete artifact. Existing boundaries include
partial Float and collection APIs, generic descriptors, metamodel and
serialization, and other native objects.

The original native `Float.sum` resolves its List indexed reads,
Float value and canonical iterator fallback against the current artifact.
The scoped exact method fails at two Array references. The complete
original Array candidate reaches a broader collection, descriptor,
metadata, serialization and metamodel closure. The pinning and diagnostics
are available for a future milestone proposal. The parse and format
holders remain separate dependencies.
[M197 artifact and dependency evidence](milestone-197-numeric-replay.md)

Independent round 1 approved M197 and the M193–M197 batch is closed.
Private scalar helper method numbering can vary under the archived
M196 compiler and remains an open application reproducibility issue.
The independently rebuilt runtime is byte-identical. Continued R4
implementation awaits separately requested and approved scope.
[M197 batch closure](milestone-197-numeric-replay.md#2026-11-25-independent-round-1-and-batch-closure)

## 2026-11-26 Post-M203 Float planning probe

Against the reproduced M203 runtime, isolated javac on Temurin 25.0.4.1+1
reconfirmed 18 diagnostics for the pinned `Float.java`. The remaining
immediate gaps are Array, the checked Iterable indexed slot, parse and format
holders, and the exception message carrier. A separate verified JVM probe of
the exact native iterator `min` branch returned `2.0` for `[2.0, 1.0]`.
This planning work used the archived runtime and made no compiler or fixture
changes. No fresh suite result is claimed. The command and proposed closure
criteria are in the [M204–M219 proposal](../../specs/r4-complete-float-witness-proposal.md).

After batch approval, a scratch extraction of the pinned Array storage,
factories and cursor compiled and ran against the same M203 runtime with
`--limit-modules java.base -Xverify:all -ea`; `jdeps --missing-deps` was
empty. The probe used an isolated descriptor guard for the three closed
nonnullable Float carriers. It reproduced binary32/binary64 sum results
of 0 and 1 and product results of 1 and 1−2^-46, including backing-array
aliasing and canonical Finished. The variant adding the original iterable,
List and Array copy constructors exposed one javac error for `List.getRest`.
The checked default uses a live Sublist view. Pinned `Array.ofSize(1, -0.0)`
stored positive zero. The iterable and factory paths preserve negative zero.
Full Array conformance and verified compiler linkage remain open.

The reproduction bundle is `build/r4-post203-plan/array-dependency-probe.zip`
(SHA-256 `5ac61c786fcddba16e48e4a2614411d2b5d584e7b2493bdddccf52fbe596cd19`).
Extract it in a fresh scratch directory and run `python <scratch>/probe.py`
with Python 3 and JDK 25. The bundle includes the probe, pinned inputs, M203
runtime, observed logs and scope limits. An extraction and rerun exited 0.

## 2026-11-29 upstream 1.3.4 bootstrap

Built the JVM language module from a fresh local clone of `ceylon-eclipse` at
`060c4faecbcf0f334565832354683b4bb1d31e2c` on Windows with Oracle JDK
8u333 and Ant 1.10.15. The tracked sources remained clean. With JDK 8 selected,
the equivalent Ant commands from the clone root are:

```powershell
ant -f dist/build.xml setup-repo install-compiler copy-compiler-binaries copy-jvm-compiler-libraries
ant -f language/build.xml ceylon.language.java
```

Both targets succeeded (18 s and 11 s). The second reported one warning about
the module importing JDK 7 while building on JDK 8. The language archive is in
`language/build/dist/repo/ceylon/language/1.3.4-SNAPSHOT/`. Copy the CAR
byte-for-byte with a `.jar` extension. Take common and model from the matching
module directories under `dist/dist/repo/org/eclipse/ceylon/`.

| JAR from this build | SHA-256 |
| --- | --- |
| `ceylon.language-1.3.4-SNAPSHOT.jar` | `7d9a2696b289ff7879a5d179691a4f695c0ab65288e653a759af7152dc813250` |
| `org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar` | `8565409901a5be7cf1bd8f47bf368ba380287b25b09070e830dd128a86aea9a4` |
| `org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar` | `a14332e745cfe1b655f1e9c366fea8a7cea750e380093b0848b3d2785e564aab` |

The hash pins identify these three supplied archives. The Ant commands record
the build origin. A fresh build can write different ZIP timestamps and
manifest metadata. Provision the supplied copies and verify the hashes above
before compiling or running the reference application with Fenix.

In a scratch directory containing the clone as `ceylon/`, place the
[reference application](../../PLAN.md#first-milestone--transpile-the-134-range-application)
in `src/demo/module.ceylon` and `src/demo/run.ceylon`. Compile with JDK 8:

```powershell
.\ceylon\dist\dist\bin\ceylon.bat compile --offline --src=src --rep=ceylon/language/build/dist/repo --out=modules demo
Copy-Item modules/demo/1/demo-1.car demo.jar
```

Place the three runtime JARs in `lib/` and select JDK 25. The plain Java
launcher calls the upstream compiler's generated entry point:

```powershell
'public class RunDemo { public static void main(String[] args) { demo.run_.run(); } }' | Set-Content -Encoding ascii RunDemo.java
javac -cp 'lib/*;demo.jar' -d classes RunDemo.java
java -cp 'lib/*;demo.jar;classes' RunDemo
```

The application exited 0 on Temurin 25.0.4.1+1 and printed six lines:
`1`, `2`, `3`, `a`, `b`, `c`. A separate Java consumer constructed both
ranges through `span_.span` and traversed both through the same `Iterable`
parameter to the canonical `finished_.get_()`. This establishes the upstream
reference result for the planned Fenix transpilation test.

### Fenix application and pruning

Before implementation, the ordinary compile command rejected the supplied
language JAR's manifest with exit 2. Supplying the three artifacts as
`--java-dependency` inputs rejected the reserved `ceylon.language`
binary package with exit 2. With no runtime inputs, compiling the two
explicit source files rejected the module descriptor, and compiling the body
alone reached the unsupported `Object`/Iterable lowering. The ordinary
checker rejected the descriptor and checked `run.ceylon` alone with exit 0.

The CLI now parses the supplied import-free descriptor and validates its
module directory, version and entry scope before passing the application
declarations through the existing checker. The three runtime inputs are
verified against the archive hashes above. The compiler stages the verified
language JAR bytes for javac. The published application contains its own
classes, generated sources and source map.
The [reproducible JDK 25 commands](../usage/jvm-execution.md#run-the-upstream-range-application)
compile the unchanged fixture via the public CLI, compile the emitted Java
with stock javac, and launch the separate application JAR.

The compiled program uses one body with an `Iterable.iterator` interface
call, `Iterator.next`, identity comparison to `finished_.get_()`, and the
checked `print_.print` binding. Both range operands are evaluated through
`span_.span` with their respective Integer and Character type descriptors and
boxes. The fresh launcher exited 0, used the supplied language JAR for the
checked runtime classes, and wrote exactly `1`, `2`, `3`, `a`, `b`, `c`
on six lines. Stock javac's application artifact contained only
`org/eclipse/ceylon/fenix/generated/Program.class`. The final separate
replay's generated Java, application JAR, bytecode listing, class-load origins
and launch output are under `%TEMP%/fenix-upstream-range-candidate-2`.

The existing `withFormatterInputs.ceylon` caller still constructs the legacy
Character carrier. Its loop and `FormatterInputs.cursor(Range<Character>)`
now invoke `Iterable.iterator` through the same checked runtime dispatch rule.
The focused test executes the descending, effectful endpoint case and checks
both compiled call sites. Removed `LinkedCharacterSpan` and its separate
iterator recognition from `ScalarLowering` and `SourceLibrarySymbols`.

Construction remains in the format-helper and mixed-Float runtime products.
`LanguageLibraryBuilder` emits and verifies `CharacterSpanRuntimeProduct`
for the checked format-helper slice and the mixed-Float slice.
`FloatFormatHelpersRuntimeProduct.Generator` emits a constructor for the
checked digit-range argument to `StringBuilder.containsAny` in
`formatFloat.ceylon`. The format helper consumers also construct ranges in
`FormatterInputs.span`, `FormatterInputs.digits`, and
`withFormatterInputs`. Retiring the carrier requires linking those original
construction sites to `span_.span`, testing the formatter's range membership,
endpoint evaluation and exhaustion against the upstream cursor, and updating
the existing constructor/import assertions and runtime pins. The broader
`PublicRangeProduct` migration stays open.
[Full-suite validation and timing](development-feedback.md#2026-11-29-upstream-134-range-application)

### Round 1 independent review

**Changes required.** The CLI admitted compilation-unit compiler annotations,
whitespace in the version, and platform-reserved module names. The new
runtime print call autoboxed Byte as a Java byte, so printing 255 yielded
`-1`. Review also identified the need to describe the exact archive pins and
timestamp-sensitive Ant provenance. The suite remained over budget.

The revised CLI rejects compiler annotations at either descriptor level,
enforces a nonempty double-quoted version without whitespace, and applies
the pinned ModuleVisitor restrictions for `default`, `ceylon`, `java`
and `javax` module names. The checked upstream print call uses Ceylon
scalar objects for all six supported scalar carriers and handles nullable and
union carriers before crossing that boundary. A separate regression app
checks scalar output, including high-bit Byte, nullable values, and a union.
The original descriptor and six-line range application remain unchanged.
The separate stock JDK replay passed again after the corrections, with the
application JAR, bytecode, runtime origins, and output recorded under
`%TEMP%/fenix-upstream-range-candidate-3`.

### Round 2 independent review

**Changes required on timing alone.** On 2026-11-29 the reviewer matched
the frozen candidate manifest and independently transpiled the unchanged
application, compiled its Java with stock JDK 25, inspected the application
JAR and bytecode, and ran it with the three supplied JARs. Both calls reached
the same loop, the six lines matched, and all eight checked runtime classes
loaded from the supplied language JAR. The migrated linked Character test
passed. Descriptor, missing-dependency, and scalar boxing probes closed the
round 1 behavior findings.

The clean suite passed all 696 tests in 731.816 seconds. The strict
630-second budget remains the sole blocker. The next timing investigation
is to profile the CLI critical path before another completion run. This
milestone remains open and uncommitted at base `4c776f4`.

### Round 3 approval and closure

**Approved and closed on 2026-11-29.** Independent review matched candidate
4's frozen manifest
`ab639590f0c977e4cba023103953dd0e2acc3e0eaa34ca0bac88e0fd54f8964e`
and reused its identical clean-suite evidence. All 696 tests passed with
zero failures or skips in 608.526656 seconds, 21.473344 seconds below the
limit. No runtime growth screen fired.

The reviewer matched the nine separate and grouped refusal diagnostics,
confirmed absence of published output, and verified identical artifacts
and source witnesses for the reusable workers. Stock-tool classpath
isolation, failure, timeout, and recovery were also exercised. The
reference application retained standalone javac and jar and its fresh
JVM launch with the three supplied bootstrap archives.

The completion and review evidence is in
`%TEMP%/fenix-upstream-range-candidate-4` and
`%TEMP%/fenix-upstream-range-independent-review-round-3`.
Closure checked the current and staged computation inputs against the
approved manifest and included the reviewed application, fixture
optimizations, and milestone records in the local commit. Work stops at
this milestone. [Completion timing and comparisons](development-feedback.md#cli-fixture-timing-investigation)

## Upstream empty and source-defined iteration

Baseline `81dc9ff` checked the named empty value and empty tuple syntax but
the backend tried to pass its private sequential representation to the
upstream Iterable parameter. The stateful source producer also checked
successfully. Its lowering rejected satisfaction of the runtime interface
and covariance into the loop helper. Baseline probes and the independent
Java ABI witness are in
`%TEMP%/fenix-iterable-investigation-c60e2dfa98af4332aa6a2ee8bd8e8c04`.

The supplied language JAR, built from upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`, provides
`ceylon.language.empty_.get_()` and the concrete ABI of
`ceylon.language.impl.BaseIterable` and `BaseIterator` from
`language/src/ceylon/language/impl/bases.ceylon`. The compiler passes
descriptors based on the checked type arguments to those base constructors.
The source classes implement the checked `iterator` and `next` slots
and own their state. The cursor returns upstream boxed elements and
the canonical `finished` sentinel. Source-built runtime modes keep their
previous iteration binding.

The standalone replay in `%TEMP%/fenix-upstream-iterable-candidate-1`
follows the [documented commands](../usage/jvm-execution.md#pass-empty-and-source-defined-iterables).
The public CLI compiled the unchanged range source with the same-package
witness. Stock javac compiled the generated Java, with an unchecked
operations note for erased Java iterator transport. The application JAR
contained the main class and two generated producer and cursor classes.
In a fresh JVM its exact output was `1`, `2`, `3`, `a`, `b`, `c`, `100`,
`101`, `1`, `7`, `11`, `2`, `7`, `11` on separate lines. The load log
confirmed the language protocol, empty singleton and base classes came
from the supplied language JAR. The maintained CLI test also checks all
six calls to the single compiled loop body and keeps the prior scalar
boxing assertions in the same second compile and launch.

The clean run passed all 696 tests with no skips in 692.1617804 seconds.
The previous accepted run took 608.526656 seconds. The expanded loop case
added 2.623 seconds, and unchanged cases across all three projects also
took longer. The candidate remains open at the 630-second completion gate.
[Validation and growth review](development-feedback.md#2026-11-29-upstream-empty-and-source-defined-iterable-application)

### Upstream iteration review round 1

The independent reviewer reported **CHANGES REQUIRED** on candidate 1.
It globally selected the upstream empty singleton, which broke the
existing sequence operations `empty.size`, `[].size`, the size of an
`Integer[]` initialized by `[]`, and `empty[0] else 9` in upstream mode.
The reviewer also reproduced rejection of `Iterator<Object>.next` when
the checked result simplifies to `Object`.

The correction keeps the existing sequence representation for those
operations. A checked empty value converts at an admitted upstream
`Iterable` boundary. The direct empty literal and singleton reference
use the upstream singleton there. Evaluated empty values, such as a
function result, retain evaluation before substituting the singleton.
`Iterator<Object>` admits the normalized `Object` result alongside the
existing checked element-or-`Finished` results. Slot lookup checks the
runtime mode and member name before resolving the original declaration.

The corrected public CLI independently compiled the four reported
sequence probes, which printed `0`, `0`, `0`, and `9`. A separate
stock JDK 25 `javac` and `jar` replay verified the original 14-line
application, its three classes and six calls to the same `show`, and
the origins of the loaded runtime classes. Standalone Character and
Object producers and a range's direct `next` calls also passed. Those
replays and the mixed regression test are in
`%TEMP%/fenix-upstream-iterable-candidate-2`. Review round 1 artifacts
are in `%TEMP%/fenix-upstream-iterable-independent-review-round-1`.

Candidate 2 passed the full 696-case clean suite in 690.0745202 seconds.
Its frozen inputs matched at completion. The candidate remains open
because the wrapper exceeded the 630-second limit.
[Candidate 2 timing and matched comparison](development-feedback.md#iterable-round-1-diagnosis-and-correction)

### Upstream iteration review round 2

The independent reviewer confirmed the four sequence regressions were
fixed and reported **CHANGES REQUIRED** for `Object` reification. Both
protocol constructors received the Java carrier's descriptor, and the
producer's inherited `sequence()` exposed that descriptor to callers.

The generated classes now use `java.lang.Object` in their Java generic
signatures and pass the canonical `ceylon.language.Object` descriptor to
both upstream bases. The maintained CLI case includes a finite source
producer of `Object` values. A stock JDK observer loads the packaged
application and compares the producer's, cursor's and inherited sequence's
element descriptors with the canonical descriptor in the verified language
JAR. The two focused CLI cases passed.

The review probe is in
`%TEMP%/fenix-upstream-iterable-independent-review-round-2`. The corrected
case and focused test reports are in `%TEMP%/fenix-upstream-iterable-candidate-3`.

Candidate 3 passed all 696 cases in 701.4786767 seconds with no skips.
The packaged witness preserved the earlier output and archive entry
hashes. The standalone descriptor probe reported `ceylon.language.Object`
on both protocol bases and `ceylon.language.ArraySequence<ceylon.language.Object>`
from the inherited `sequence()`. The milestone stays open at the timing
gate.
[Candidate 3 validation and timing](development-feedback.md#iterable-round-2-reification-correction)

### Upstream iteration review round 4

The independent reviewer verified the scoped bundled cache, the private
normalized javac classpath, fixture worker isolation, and real relocated
source launches with the optional startup cache. The archived application
and original sequence behavior remained correct. The verdict was
**CHANGES REQUIRED** for timing. Candidate 4 passed all 696 cases in
635.6786233 seconds. Its first cached-launch case also carried the whole
synthetic training compile and triggered the case growth screen.

The revised cache records during the first genuine eligible source
compile. An archive-only VM then assembles the cache. If it is unavailable,
later requests keep their ordinary source launches. The harness leaves the
compiler's errors and exit status intact. The four compile refusal groups
and the checker refusal group retain a located diagnostic for each input.
Java observers and executable JAR fixtures still use stock JDK tools through
the external test worker, and their application JVMs still start separately.
[Matched replays](development-feedback.md#remove-the-synthetic-startup-compile)

Candidate 5 passed the full 696-case clean suite in 619.7555205 seconds
with no failures or skips. It kept the production inputs from candidate 4
and changed only the two CLI test sources. Both timing comparisons stayed
below all growth screens. The candidate is ready for independent review.
[Validation and comparison](development-feedback.md#remove-the-synthetic-startup-compile)

### Empty and source-defined iteration — independent review round 3

**Changes required on timing alone.** The independent reviewer matched the
frozen inputs before and after replay. Stock JDK 25 reproduced the 14 lines,
six calls to the same loop, and all three application classes. Both protocol
bases and the inherited sequence retained the canonical Ceylon Object element
descriptor. The four prior empty-sequence programs and the argument evaluation
checks passed. All behavior findings are closed.

The clean suite ran 701.479 seconds with all 696 tests passing. The 630-second
limit blocks approval and the local closure commit. The reviewed changes remain
in the working tree at base `81dc9ff5`. Independent evidence is under
`%TEMP%/fenix-upstream-iterable-independent-review-round-3`.

### Iterable round 5 approval and closure

The independent reviewer **approved** candidate 5 on 2026-11-29. The
review matched the frozen computation inputs at
`b19bb3a0c5df8e9940704a184c597000e85a143181ad2778a098d2d92b40c3f6`
and accepted the normal 619.7555205-second clean run. All 696 tests
passed with no skips. Both timing comparisons stayed below the growth
screens.

The review compared 13 refusal inputs individually and in their assigned
groups, checking source positions, diagnostics, exit status, output streams
and absence of publication. Actual source-launch probes confirmed the
cache's recording, reuse, and fallback paths and stable emitted artifact
fingerprints. The bundled post-refinement cache remained scoped to fresh
bootstrap models and restored the previous thread setting.

Closure verified the working and staged computation inputs against the
approved manifest. The local commit includes the original Iterable
witness, its acceptance and regression coverage, the reviewed timing
changes and these milestone records. Work ends at this milestone.
The review and clean evidence are under
`%TEMP%/fenix-upstream-iterable-independent-review-round-5` and
`%TEMP%/fenix-upstream-iterable-candidate-5`.

## 2026-11-30 formatter Character span ownership

The original checked formatter constructs a digit range for
`StringBuilder.containsAny`. The standalone Float chain and selected/registered
mixed Float builds used a private CharacterSpan class for that expression.
The independently built `FormatterInputs` consumer also returned the
private carrier from its checked `Range<Character>` method.

Probes against the three local, pinned 1.3.4-SNAPSHOT archives established
that the two library environments need separate owners. Putting a retained
slice first on a combined classpath causes upstream `Range` construction
to fail on a missing member of the slice's `TypeDescriptor`. Putting
the upstream archive first selects its already compiled `Float` and
`formatFloat_` over the source-built slice classes. The selected String
archive shared 163 class names with upstream and the registered M236.26
archive shared 293. The direct compiler path now compiles the unchanged
`FormatterInputs.ceylon` against the supplied archives. Its exported
descriptors are `(II)Lceylon/language/Range;` and
`(Lceylon/language/Range;)Lceylon/language/Iterator;`.

The retained Float slices still execute their checked formatter and the
selected native Float implementation. They call the real upstream narrow
span factory and use its cursor. Their range adapter verifies the same
whole-archive hashes at first use. A platform-parent loader snapshots the
supplied classes and records their source archive URLs. Its maximum
retained class payload before definitions is 7,206,361 bytes over 1,360
entries. It consumes each byte array on class definition. The adapter
translates boxed code points, canonical Finished and Character overflow
at the slice boundary. It keeps no files open and installs no global
cleanup hooks. The registered public Range/Span/Measure projections
continue to serve their existing checked indexing and materialization
paths.

The implementation deletes the private CharacterSpan product and
replaces its generated classes, binding receipts, exact-entry indexes
and lowering references. No upstream Ceylon or native-language source
changed. The original independent consumer, formatter effects and mixed
Float assertions remain part of the ordinary CLI tests.
[Commands and provisioning](../usage/jvm-execution.md#compile-the-upstream-formatter-consumer)

The focused direct observer ran all nine original methods in a fresh
JDK 25 JVM. The retained formatter observer confirmed both endpoint
directions, effects, supplementary values, repeatable Finished and
Unicode overflow. The selected mixed Float observer added
`-12,345.62` and `0.00` cases to the existing checks. Both runtime traces
recorded the pinned language JAR as the source of `span_`, `Span` and
`Span$1anonymous_0_`. A separate bounded lifetime probe created and
exercised eight local product loaders. All eight became collectible.

Archive entry comparison against the previous products found four new
adapter classes and two removed CharacterSpan classes. The selected
and registered artifacts changed only the formatter class bytes, the
mixed Float receipt and the entry index in addition to that class
inventory change. Their native Float and registered public range classes
kept identical bytes.

Candidate 1 passed all 696 identities in 606.4409188 seconds and
triggered no timing-growth threshold.
[Validation, manifest and timing](development-feedback.md#2026-11-30-formatter-character-span-ownership)

### Character span review round 1

The independent reviewer verified the typed consumer, the fresh registered
formatter launch and the standalone and selected slice paths. The review
confirmed refusal of absent provisioning and of each of the three archives
when modified. It also confirmed that the new transport made an unrelated
registered `{Object*}` loop compile. The accepted compiler refused that
loop with a positioned stream element diagnostic. The review found
that an ordinary upstream application progressed past the previous
StringBuilder refusal and then failed with a carrier diagnostic while
lowering `iterator()`. Round 1 required changes to retain both boundaries.

The new local Iterable transport now requires a checked Character Range or
Span receiver. The upstream Builder and formatter slots are enabled in
source-library compilation. The ordinary upstream application keeps its
established admission checks. Regression cases assert the prior diagnostic,
exit status, empty stdout and absence of publication for both failures.
The direct typed consumer and original Character dispatcher still run.

Candidate 2 passed the four-case focused replay and all 696 normal clean
cases in 568.1217755 seconds. The expanded direct case exceeded the
individual growth threshold against the accepted Iterable baseline. The
matched replay attributed the growth to a separate typed formatter library
compile and launch and to the restored application refusal. The reused
original range witness and unchanged peer had comparable costs.
[Validation and timing](development-feedback.md#correct-the-formatter-compilation-boundaries)

### Character span round 2 approval and closure

The independent reviewer approved candidate 2 with manifest
`9180bd8d5db799b3dc29ae3f85011b0b48dbba713c90049a4a81672db5e51eef`.
Both located refusals matched the earlier accepted compiler. The direct
consumer preserved the typed Range and Iterator descriptors and its
artifact fingerprints. Stock JDK execution verified the supplied JAR
ownership in the direct, retained and mixed Float paths. The registered
public range family remained covered by the clean suite.

The reviewer closed the individual timing finding using the four matched
replays. The original witness and unchanged packaging peer retained their
costs. The additional time came from the independently published
source-library JAR, its fresh owner check, and the positioned refusal of an
ordinary application. Candidate 2 kept the full clean gate at
568.1217755 seconds for all 696 cases. The approved staged computation
inputs matched the frozen manifest, including three additions and the
deleted CharacterSpan product. The milestone closed with a local commit.
[Timing and reproduction commands](development-feedback.md#diagnose-the-expanded-direct-case)

## 2026-11-30 upstream Integer span subscripts

At `6a12d17a2bdcb1a6204c97c9f24edc140ea781a6`, the public compile
command with the registered runtime accepted
`Integer indexed(Integer offset) => (9..5)[offset] else -7;`. Its
generated Java called the registered `span_.span` and `getFromFirst`.
Calls with `1`, `-1`, and `5` printed `8`, `-7`, and `-7`.
With the three pinned 1.3.4-SNAPSHOT archives the same public command
exited 1 at line 1, column 36 with
`Indexed reads require a Sequential, Sequence or Empty receiver and one Integer key`.
The original source and registered output are in
`%TEMP%/fenix-subscript-baseline-89d40c627a4d40c082de480d2c5adef5`.

The shared linked index path now admits a read with one checked Integer
key on a directly constructed upstream Integer span, including a
parenthesized span. The lowering reuses the upstream factory, views
its result as `Range` at the call site and passes the receiver and key
to the same virtual `getFromFirst` emitter used for registered Range
and the checked Iterable table Sequence. The existing boxed result
conversion supplies the nullable result for `else`. The dedicated
registered subscript lowering branch is removed. Source-library
validation still uses `LinkedPublicRanges.indexed` for registered
callers, including a checked Range obtained by narrowing a value.

The existing upstream-range CLI case incorporates the migrated
operation in its packaged application. Its classfile assertion confirms
one `INVOKEVIRTUAL ceylon.language.Range.getFromFirst(J)Lceylon/language/Enumerable;`
instruction. A separate stock JDK 25 compilation of the generated
Java reproduced all three results. `javap` showed
`INVOKESTATIC span_.span` and one virtual index call, followed by the
Integer cast, null test, and unboxing of the hit. The fresh JVM loaded
`span_`, `Range`, `Span`, `Integer`, and `print_` from the provisioned
`ceylon.language-1.3.4-SNAPSHOT.jar`. The packaged witness contained
only the generated Program, its private integer box, and Fenix's
ByteValue and NumericValue support. The registered CLI case still runs
`IndexRangeCalls.guarded` and typed range, slice, and index producers
through `IndexRangeActuals`.

Retained range and sequence users still require `PublicRangeProduct`
and its generated `Range`, `Span`, and `Measure` bodies and allocation
records. They include the registered subscript admission, explicit
`get` and `getFromFirst` methods, slices, Range tests, and factories.
The Iterable companion still implements `indexes()` through
`measure_.measure`. Native Array and String indexing producers call
through that companion. The Sequence companion's
`indexes()` and `keys` use `span_.span`, while Sequential keys use
`measure_.measure`. Native Tuple calls the Sequence companion, and
the specialized String keys and indexes implementation constructs its
own registered Span. `IterableMaterializationProduct` joins the Sequence
range slots and companion into its sort/materialization writer.
The registered templates also use their own indexed read when slicing.
This milestone only migrates the direct Integer span read and leaves
those owners available to retained callers.

With the three pinned bootstrap JARs provisioned as in the
[upstream application guide](../usage/jvm-execution.md#run-the-upstream-range-application),
these commands recreate the stock proof from the project root. The
verified compiler distribution is built by `:cli:prepareCompiler`.

~~~powershell
$proof = Join-Path $env:TEMP ('fenix-range-subscript-' + [guid]::NewGuid().ToString('N'))
$source = New-Item -ItemType Directory "$proof/sources/demo"
$classes = New-Item -ItemType Directory "$proof/classes"
$emptyHome = New-Item -ItemType Directory "$proof/empty-home"
$fixtures = 'cli/src/test/resources/programs/upstream-range/demo'
Copy-Item "$fixtures/module.ceylon" $source.FullName
(Get-Content -Raw "$fixtures/indexing.ceylon").Replace('void runIndexed()', 'shared void run()') |
    Set-Content -Encoding utf8NoBOM "$proof/sources/demo/run.ceylon"
$lib = $env:FENIX_BOOTSTRAP_LIB
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
java "-Duser.home=$($emptyHome.FullName)" -cp 'cli/build/parser/lib/*' cli/compile.java --source-root "$proof/sources" --entry demo::run --out "$proof/app" --language-runtime $language --java-dependency $common --java-dependency $model "$proof/sources/demo/module.ceylon" "$proof/sources/demo/run.ceylon"
$emitted = Get-ChildItem "$proof/app/src" -Recurse -Filter *.java | ForEach-Object FullName
javac --release 25 -proc:none -cp $runtime -d $classes.FullName @emitted
jar --create --file "$proof/application.jar" -C $classes.FullName .
$program = 'org.eclipse.ceylon.fenix.generated.Program'
javap -c -p -cp "$proof/application.jar" $program
java "-Duser.home=$($emptyHome.FullName)" '-Xlog:class+load=info:file=build/upstream-range-subscript-class-load.log' -cp "$proof/application.jar;$runtime" $program
~~~

The source launch and stock tools exited 0. Their output, bytecode,
class inventory and full load log are under
`%TEMP%/fenix-upstream-range-subscript-candidate-1`.

The accepted compiler reconstructed from the base revision reproduced
the original upstream diagnostic and left no output directory. A
registered descriptor runtime rebuilt from the repository's pinned
source resources was accepted by both distributions. Compiling the
same witness against that JAR produced identical `Program.java` and
`Program.class`, and both registered launches returned `8`, `-7`,
and `-7`. Compiling `IndexRangeCalls.ceylon` as a separate library
also produced identical `consumer/IndexRangeCalls.class` bytes.
The refusal streams, registered runtime and hashes are in the same
report directory.

The clean suite passed all 696 cases in 629.232 seconds. The 61.110-second
increase over the preceding accepted run triggered timing investigation.
The matched replays passed and did not reproduce the clean increase in
the directly affected cases.
[Clean validation and runtime growth](development-feedback.md#2026-11-30-upstream-integer-span-subscripts)

### Integer span subscript round 1 approval and closure

Independent review approved candidate 1 with manifest
`6035881ef054017b3099f3de9751a03657c447612c787ba3a91af6c82245459b`.
The reviewer reproduced the base upstream refusal, accepted upstream
launch, and both registered launches. The registered Program class
matched SHA-256
`43d1f0ec3151d62b6daab01bcfaae3040ee96f08417b10869cc591bfb4ed1c1b`.
The upstream Range classes loaded from the pinned language JAR with
SHA-256
`7d9a2696b289ff7879a5d179691a4f695c0ab65288e653a759af7152dc813250`.

The reviewer verified that the span endpoints and key evaluate once in
order and the fallback evaluates only on a miss. Grouped, ascending
and singleton spans worked. Character span indexing, measure indexing
and Integer span slicing gave their retained positioned refusals.
Independent launch logs, class origins and bytecode are under
`%TEMP%/fenix-upstream-range-subscript-independent-2c2928b559ed44f2986ee1d4038cc505`.

Independent review closed the timing finding using the matched replays
and the phase-localized clean comparison. The host-level cause remains
unidentified. The staged computation inputs matched the approved
manifest, including the added witness. Closure was authorized under
the approved batch and recorded in a local commit.

## 2026-11-30 upstream measured Integer range subscripts

The public CLI at `fe9a706cce0c7c762a34b3764b84f5667381f83c` compiled
the measurable witness against the pinned three-JAR runtime. It
printed `5`, `-7`, `-7`, and `-8`, with 26 emitted classes.
The generated application loaded its private `$integerRange` and
`$integerMeasure`, and the caller dispatched the read through the
generated Range interface. The baseline source, application, disassembly, and
load trace are under
`%TEMP%/fenix-measured-index-baseline-181c8d56319f4c93a5f06a2e862acedb`.

An immutable local initialized by an exact Integer measure uses the
upstream carrier when every reference is a positive `is Range<Integer>`
guard of that local in a single-condition `if` statement and each
resulting view is used only for scalar
Integer reads. The compiler selects this path by checked declaration
identity and excludes its checked nodes from the two private allocation
inputs, the union-type scan and the saved segment list. The caller
constructs the native measure once, saves the result as a Sequential
reference, and uses a JVM Range test to narrow that result. An exact
producer guarantees the Integer argument when the result has the
Range owner. The guarded read uses the same boxed-result conversion
and virtual call as scalar span indexing. The checked body supplies
the fallback on an out-of-bounds read and the distinct empty path.

The original private producer still serves other clients, including
uses of `.first`, traversal and measures with mixed consumers. In a
single application the separate `.first` function and a guard using
both `.first` and a scalar subscript retained their private dispatch.
The independently selected measure in that application still used the
upstream factory. That program printed `9`, `19`, `5`, `-7`, `-7`,
and `-8`, and its private Measure loaded from its application JAR.
The retained registered test still verifies its Range family.
The unguarded `(2:4)[1]` probe exited 1 at line 1, column 27
with its existing indexed-read refusal and no publication.

The ordinary CLI test extends its existing packaged upstream program
and asserts the native factory, virtual indexed read, four additional
results, exact class origins, and absence of private measure and range
carriers. Recompiling all generated Java using stock JDK 25 produces
four classes for the measured witness, consisting of the Program,
its scalar Integer box, and the ByteValue and NumericValue support
classes. The disassembly has one `INVOKESTATIC ceylon.language.measure_.measure`,
one `INSTANCEOF ceylon.language.Range` and one
`INVOKEVIRTUAL ceylon.language.Range.getFromFirst(J)Lceylon/language/Enumerable;`.
In the fresh JVM, `measure_`, `Measure`, `Range`, `empty_`, and
`Integer` all loaded from the pinned language JAR.

Use the provisioned bootstrap runtime and the staged public compiler
from `:cli:prepareCompiler`. Run the following from the project root.

~~~powershell
$proof = Join-Path $env:TEMP ('fenix-measure-proof-' + [guid]::NewGuid().ToString('N'))
$classes = New-Item -ItemType Directory "$proof/classes"
$source = "$proof/run.ceylon"
@'
Integer indexed(Integer size, Integer offset) {
    value measured = 4:size;
    if (is Range<Integer> actual = measured) {
        return actual[offset] else -7;
    }
    return -8;
}
shared void run() {
    print(indexed(3, 1));
    print(indexed(3, -1));
    print(indexed(3, 3));
    print(indexed(0, 0));
}
'@ | Set-Content -Encoding utf8NoBOM $source
$lib = $env:FENIX_BOOTSTRAP_LIB
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$proof/app" --language-runtime $language --java-dependency $common --java-dependency $model $source
$emitted = Get-ChildItem "$proof/app/src" -Recurse -Filter *.java | ForEach-Object FullName
javac --release 25 -proc:none -cp $runtime -d $classes.FullName @emitted
jar --create --file "$proof/application.jar" -C $classes.FullName .
$program = 'org.eclipse.ceylon.fenix.generated.Program'
javap -c -p -cp "$proof/application.jar" $program
java '-Xlog:class+load=info:file=build/upstream-measured-class-load.log' -cp "$proof/application.jar;$runtime" $program
~~~

The candidate command transcripts, source and class inventory, and
both stock-JDK launches are under
`%TEMP%/fenix-upstream-measured-index-candidate-1`.

The public registered runtime compile and launch reproduced the four
original results. Its generated Program class matched the base hash
`63e9028ab3a358012308735defe3be62451a6f276a1cd5527389089bb9c4865a`.
The frozen clean gate passed all 696 cases in 607.074 seconds, 22.158
seconds faster than the accepted batch start. No timing threshold
triggered.
[Clean validation and runtime growth](development-feedback.md#2026-11-30-upstream-measured-integer-range-subscripts)

### Measured Integer range subscript round 1 approval and closure

Independent review approved the candidate with manifest
`5ddbbb7f2a3720dcacc2352631a582b7de1f0d6ee59d768288fcb0b92cbd5347`.
The reviewer built and ran the canonical and mixed applications on
stock JDK 25. The canonical case used the pinned factory, Measure,
Range, empty singleton and Integer. The mixed case loaded both the
pinned Measure and the application-owned private Measure. The
grouped probe verified once-in-order receiver and size evaluation,
key evaluation only on a nonempty range, and fallback evaluation
only on an indexed miss. Both zero and negative lengths took the
empty branch. Two guarded reads reused one factory call and printed
`11` and `0`.

The shorthand guards with complementary size reads kept the private
Measure and printed `5` and `100`. The aliased and multi-condition
probes reproduced the base compiler's positioned TypeAliasDeclaration
and ConditionList refusals. The comparison artifacts and class load
paths are in
`%TEMP%/fenix-measured-independent-2e9d0286137f450491a9e33f3e5ea807`.

Review accepted the 607.0735339-second clean run with all 696 cases,
compared with 629.2317887 seconds at the accepted batch start.
No growth threshold triggered. The 1,258 staged computation inputs
matched the approved manifest, which includes the added measure-use
selector and records no deletions. The approved single milestone
closed with a local commit.

## 2026-11-30 upstream inclusive Integer span slices

At `18b9b71ba57a7ecf9424b626cccbbaaef3186e5e`, the public CLI and
registered runtime compiled the two-loop witness and printed
`8`, `7`, `6`, `6`, `7`, and `8`. The same CLI with the three
pinned upstream JARs exited 1 at line 2, column 18 with
`Slicing requires a Sequential, Sequence or Empty receiver`.
It published no output. The source, disassembly, diagnostics and
registered class-load log are under
`%TEMP%/fenix-inclusive-span-baseline-021f4323d9d4497ba01baa25384fa09d`.

Both runtimes now use the linked range slice admission and lowering.
The upstream path requires two Integer bounds and a directly
constructed Integer span. It evaluates the receiver and then both
bounds in order, boxes the bounds with upstream Integer, and
dispatches to the real Range span slot. The existing Iterable path
consumes the returned Sequential. The registered path passes
primitive bounds to its existing slot. The dedicated registered
bracket-lowering branch is removed. Registered bound forms and
explicit range methods still use their slots. The registered
range templates, allocation records, Iterable and Sequence
companions, and materialization builders still have live consumers.

Stock JDK 25 compiled and ran the emitted Java. The canonical
application contains just `Program.class` and prints the same six
lines as the baseline. Its two virtual instructions are
`Range.span(Integer,Integer):Sequential`. Both loops call the
pinned Sequential iterator. The factory, Range, Span, concrete
`Span$1anonymous_0_` cursor, Sequential, and Integer all loaded from
the pinned language JAR. A stock run with marked operands printed
`9`, `5`, `1`, and `3` once each before printing `8`, `7`, and
`6`. It also clipped `[-2..1]` to `9` and `8`. The disjoint
slice `[6..9]` loaded upstream `empty_` and produced no items
between markers `100` and `101`.

All eight classfiles from the registered CLI matched the base.
The Program class has SHA-256
`d5b31e49b2ee815deecb5a60ce3a6bf7b3d7a1f5160f5a0bc83f67eb6e494ef7`.
Its registered launch again printed the same six lines. Both
positioned open-ended refusals, the measured slice refusal and
refusals for Character, a counted producer, a saved range and a
named span call match their base diagnostics. All seven exited
1 without publishing an application.

Run this from the project root after staging the compiler with
`:cli:prepareCompiler` and provisioning the pinned bootstrap JARs.

~~~powershell
$proof = Join-Path $env:TEMP ('fenix-inclusive-slice-' + [guid]::NewGuid().ToString('N'))
$classes = New-Item -ItemType Directory "$proof/classes"
$source = "$proof/run.ceylon"
@'
shared void run() {
    for (item in (9..5)[1..3]) { print(item); }
    for (item in (9..5)[3..1]) { print(item); }
}
'@ | Set-Content -Encoding utf8NoBOM $source
$lib = $env:FENIX_BOOTSTRAP_LIB
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$proof/app" --language-runtime $language --java-dependency $common --java-dependency $model $source
$emitted = Get-ChildItem "$proof/app/src" -Recurse -Filter *.java | ForEach-Object FullName
javac --release 25 -proc:none -cp $runtime -d $classes.FullName @emitted
jar --create --file "$proof/application.jar" -C $classes.FullName .
$program = 'org.eclipse.ceylon.fenix.generated.Program'
javap -c -p -cp "$proof/application.jar" $program
java '-Xlog:class+load=info:file=build/upstream-inclusive-class-load.log' -cp "$proof/application.jar;$runtime" $program
~~~

The candidate's canonical and effect transcripts, class inventory,
bytecode, class-load paths and all seven refusal streams are under
`%TEMP%/fenix-upstream-inclusive-span-candidate-1`.

The frozen clean suite passed all 696 cases in 552.982 seconds.
The wrapper decreased by 54.091 seconds against the accepted
measured-subscript run. The expanded case grew by 0.839 seconds.
No timing threshold triggered. The milestone awaits independent review.
[Clean validation and runtime growth](development-feedback.md#2026-11-30-upstream-inclusive-integer-span-slices)

### Inclusive Integer span slice review round 1 and repair

The reviewer reproduced the pinned runtime's canonical and mixed
launches. The review returned **CHANGES REQUIRED** after private
sequence slots on the linked slice reached javac. The slice's
checked Ceylon type is Sequential. Its lowered upstream carrier
supports the linked Iterable route, whose methods have a different
ABI from the compiler's private sequence. A `.size` read and a
nested bracket each generated a private JVM method call and returned
internal exit 3. Scalar brackets, explicit `getFromFirst`, explicit
`span`, and `rest` showed the same problem. The review witnesses are
under `%TEMP%/fenix-inclusive-independent-fa0f19cd88ba4338b5b1ef3ab6657014`.

The repair checks the physical carrier before private member,
bracket and sequence-guard dispatch. A follow-up mixed probe
showed that an `is [Integer+]` guard could silently compare the
linked value with the private sequence class. The `nonempty` guard
uses the same private representation. Direct slice producers in all
eight positions restore the base slicing diagnostic at the slice site
and exit 1 before publication. The existing grouped refusal check
covers them in one compile. Direct loops, checked Iterable arguments, exact
Iterable locals and returns, the explicit cursor, Object rendering,
and a nested scalar index in a bound still use their existing
upstream paths. The eight located refusals and successful controls
were replayed against the staged compiler. The comparison logs
are under `%TEMP%/fenix-upstream-inclusive-span-candidate-2-final`.

The final candidate reproduced the canonical and effect stock-JDK
launches, the seven adjacent refusals, and the baseline bytes of
all eight registered classes. Clean validation passed all 696
cases in 547.515 seconds with no growth threshold triggered.
[Candidate 2 timing and identity](development-feedback.md#inclusive-slice-round-1-review-and-candidate-2)

### Inclusive Integer span slice round 2 approval and closure

Independent review approved the candidate with manifest
`d7d6fe9a13d9629b33cbf5bf4697559bd9aebdd8dc2378a1093b807f6080ada0`.
The reviewer reproduced all eight repaired and seven adjacent
refusals, with source positions and exit 1. Postfix `nonempty` and
the `is Empty` guard on a slice also kept the base refusal, and
the additional switch probe kept the existing selector diagnostic.
The mixed guard probe ran the retained private measure and printed
`9` and `-8`. Typed Iterable transport, the explicit cursor,
rendering, and mixed private and upstream consumers still ran.

The independently compiled stock JDK application printed the six
canonical slice values. Its exact language JAR origins include the
concrete Span cursor. All eight registered classfile hashes matched
the base. Fresh independent artifacts are under
`%TEMP%/fenix-inclusive-independent-r2-33cc41145ff34173bf61e49a81fef38c`.

Review accepted the 547.5154983-second clean run for all 696 cases.
No growth threshold triggered. The 1,258 staged computation inputs
matched the approved manifest, with no additions or deletions.
The approved milestone closed with a local commit.

## 2026-11-30 bootstrap progress review

At `68c1e988`, the public Fenix CLI compiled the existing `demo::runGeneral`
fixture. On JDK 25 its one `show` function handled Integer and Character
ranges, both empty inputs, and two traversals of the same user-defined
`Steps` object. Each traversal opened a fresh cursor and produced 7 and 11.
The formatter migration removed `CharacterSpanRuntimeProduct`. The retained
Float slices still need the upstream cursor adapter and its isolated loader.

The next three probes all iterate over the inclusive slice `[1..3]` and print
each element. Use the [public CLI procedure](../usage/jvm-execution.md#run-the-upstream-range-application)
with the import-free demo module and a fresh output directory for each run.

| Receiver supplied to the loop | Fenix compile and run | Upstream 1.3.4 comparison |
| --- | --- | --- |
| Direct `(9..5)[1..3]` | Exit 0, printed 8, 7, 6 | Fenix control |
| Local `value r = 9..5;` followed by `r[1..3]` | Compile exit 1, unsupported JVM scalar type `Range<Integer>` | Exit 0, printed 8, 7, 6 |
| `dump(Range<Integer> r)` called as `dump(9..5)`, slicing `r[1..3]` | Compile exit 1, same diagnostic | Exit 0, printed 8, 7, 6 |

The [floor-stop report](../../PLAN.md#next-milestone--pass-an-upstream-range-through-an-application)
combines these uses with a function return and two different inputs. Fenix
exited 1 with the same diagnostic at 1:1, 3:18 and 10:22. The upstream
compiler built the identical source offline and its application ran on JDK 25,
printing 8, 7, 6, 6, 7, 8 on separate lines. The earlier [bootstrap
procedure](#2026-11-29-upstream-134-bootstrap) gives the upstream compile
and launch commands. These were focused CLI probes. The latest recorded full
suite at this baseline passed 696 cases in 547.515 seconds.

## 2026-11-30 upstream Integer range transport

The floor-stop report from the plan is captured unchanged in the public CLI
fixtures. The candidate lowers checked application `Range<Integer>` to the
upstream JVM Range carrier. The span factory produces that carrier directly.
The ordinary function result, local and parameter keep the same reference.
`LinkedPublicRanges.slice` recognizes the checked bounds, and the actual
lowered receiver determines whether to use the upstream slot or the retained
private sequence path. The upstream case boxes its two Integer bounds, calls
`Range.span(Integer,Integer):Sequential` once in `reportStops`, and consumes
the result through the linked Iterable and Iterator. The native Range also
uses ordinary checked widening into supported upstream Iterable types.

| Public CLI program | Base `68c1e988` | Candidate on stock JDK 25 |
| --- | --- | --- |
| Existing `demo::runGeneral` | Compile and launch exit 0 | Compile and launch exit 0, same 14 lines and two fresh cursors |
| Direct descending expression | Compile and launch exit 0, `8 7 6` | Compile and launch exit 0, `8 7 6` |
| Saved descending local | Compile exit 1, unsupported `Range<Integer>` scalar type | Compile and launch exit 0, `8 7 6` |
| Descending function parameter | Compile exit 1, same diagnostic | Compile and launch exit 0, `8 7 6` |
| Unchanged floor-stop report | Compile exit 1 at 1:1, 3:18 and 10:22 | Compile and launch exit 0, `8 7 6 6 7 8` |

The direct-operator eligibility check and the casts from a generic Iterable to
Range at indexing and slicing are removed. Integer Range factory results now
have the upstream Range carrier at construction. Character factory results
keep the upstream Character Range carrier used by the formatter source-library
interface. Iteration explicitly widens these carriers where it calls Iterable.
The private sequence-dispatch guard no longer needs a direct-span exception.
Scalar indexing uses the same checked receiver and actual-carrier distinction
as slicing. The mixed control printed `4 4 8 7 6`: its guarded Measure supplied
`.first` and the private scalar index, then the transported native range
supplied the inclusive slice. The native `.first` probe in an application also
using private Measure exits 1 at the member expression. The saved-slice
`.size` probe exits 1 with the existing slicing refusal. The existing grouped
test retains the eight slice-result operation and guard refusals.

| Retained code | Live caller |
| --- | --- |
| `LinkedRuntimeMeasures` | `indexedMeasure` in the upstream CLI indexing fixture uses the pinned factory and narrows its Sequential result with a Range type test before scalar indexing. |
| `IntegerSpanLowering`, `IntegerMeasureLowering` and private sequence indexing | The mixed control reads both a private guarded Measure endpoint and a subscript. The standalone `range-tuple-batch-exit` fixture also exercises bounded private range views without the bootstrap runtime. |
| `LinkedPublicRanges`, `PublicRangeProduct` and `PublicRangeSources` | `IterableCompanionProduct` allocates the registered Range, Span and Measure bodies and their factories. The registered Maps CLI case compiles `IndexRangeCalls.ceylon` and `ordinary-index-ranges.ceylon` against them, with registered indexes, slices and materialization. |
| `UpstreamSpans` and its cursor adapter | `FloatFormatHelpersRuntimeProduct` emits a call to `UpstreamSpans.characters` for the checked Float helper. The retained Float slice and mixed Float runtime use that helper and adapt the upstream cursor to their respective iteration ABI. |

Reproduce the floor-stop report from the project root with the provisioned
bootstrap runtime and `:cli:prepareCompiler` completed.

~~~powershell
$lib = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib'
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
$fixture = 'cli/src/test/resources/programs/upstream-range/floor-stop'
$proof = Join-Path $env:TEMP ('fenix-floor-stop-' + [guid]::NewGuid().ToString('N'))
$classes = New-Item -ItemType Directory "$proof/classes"
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $fixture --entry demo::run --out "$proof/app" --language-runtime $language --java-dependency $common --java-dependency $model "$fixture/demo/module.ceylon" "$fixture/demo/run.ceylon"
$emitted = Get-ChildItem "$proof/app/src" -Recurse -Filter *.java | ForEach-Object FullName
javac --release 25 -proc:none -cp $runtime -d $classes.FullName @emitted
jar --create --file "$proof/app.jar" -C $classes.FullName .
$program = 'org.eclipse.ceylon.fenix.generated.Program'
javap -c -p -cp "$proof/app.jar" $program
java -cp "$proof/app.jar;$runtime" $program
~~~

The application JAR contains only `Program.class`. The emitted Java and
bytecode show the return, local and parameter as upstream Range references,
one upstream `span_.span` factory call, one virtual `Range.span` call and a
shared loop with `iterator`, `next`, the upstream `finished` singleton and
`print`. Base and candidate commands, source, classes, outputs and diagnostics
are under `%TEMP%/fenix-upstream-range-transport-candidate-1`.

### Transport review round 1 and repair

Round 1 returned **CHANGES REQUIRED**. An existing guarded private Measure
could pass its nonempty case into a typed helper and receive it back through
a typed result. Candidate 1 switched those helper signatures to the pinned
Range too. The baseline helper and passthrough probes compiled and each
printed `4`. Candidate 1 refused both. The private guarded slice and six
adjacent unsupported forms kept their baseline behavior.

Candidate 2 preserves the private carrier at helper parameters and returns
recorded by the existing checked range-use proof. Resolved references and
function results still have to provide the applicable private carrier before
private Range operations. A mixed regression uses two chained private
helpers, an endpoint read from a private function result and a scalar
subscript before calling two ordinary native Range relays and slicing the
result. It prints `4 4 5 8 7 6` and its generated Java contains both
carriers. The unchanged floor-stop fixture continues to exercise only the
pinned Range. The repair and exact reproduction transcripts are under
`%TEMP%/fenix-upstream-range-transport-candidate-2`.
[Validation and timing](development-feedback.md#2026-11-30-upstream-integer-range-transport)

### Transport review round 2 and repair

Round 2 returned **CHANGES REQUIRED**. The baseline accepts an uncalled
typed helper that reads its Range parameter's endpoint when another part
of the application already needs private Measure. Candidate 2 assigned
the uncalled helper an upstream signature and refused the endpoint. The
review witness uses both private Measure and a native inclusive span.

Candidate 3 uses the same range-use proof for exact Range parameters of
unreferenced top-level helpers when the application already needs the
private product. The proof collects their private use and call sites.
It retains a tentative signature only while every call site is covered
by the selected uses or the signature has an independently proved private
producer. This retains the baseline helper and relays shared by uncalled
helpers. A relay to a helper with a native caller keeps its native path.
The tests retain the live private relay, upstream relay, and refusal
coverage. The round 2 review witness and the reordered relay witness are
under `%TEMP%/fenix-upstream-range-transport-candidate-3`.

### Transport review round 3 and repair

Round 3 returned **CHANGES REQUIRED**. An unentered recursive helper can
have caller references that all originate within its own group. The base
compiled the helper's endpoint read alongside private Measure and native
inclusive slicing. It printed `4 8 7 6`. Candidate 3 refused the helper's
endpoint because the helper had a recursive reference.

Candidate 4 uses the same proof to try the legacy carrier for exact Range
formals once an application already requires the private Range product.
Selection requires evidence for every affected formal at its callers
and every alternate return site for a selected result. An explicit
native call argument or native return keeps dependent signatures on the
upstream path. The proof bounds repeated visits to the same recursive
argument edge and handles result cycles. The regression exercises
unentered self and mutual recursion, including a recursive Range return.
It also calls a native recursive Range helper and checks a source helper
whose alternate return constructs an upstream span. The floor-stop
report and both existing private helper probes remain part of validation.
Evidence is under `%TEMP%/fenix-upstream-range-transport-candidate-4`.

On the frozen compiler, the unchanged floor-stop report, all three
review probes and the earlier Iterable example compiled through the
public CLI. Their emitted Java compiled independently with stock
JDK 25, and each packaged application ran with the three pinned
bootstrap JARs. They printed the outputs in the comparison above.
The mixed helper, recursive and widening controls ran as expected,
and the adjacent unsupported forms passed their positioned refusal
checks. The offline clean suite passed all 697 cases in 588.506 seconds.
The timing investigation replayed the unchanged stream failure,
Callable packaging and frontend diagnostics cases with the accepted
and frozen artifacts. The reported full-run increases did not recur.
[Clean validation and matched timing](development-feedback.md#candidate-4-runtime-growth-review)

### Transport review round 4 and repair

Round 4 returned **CHANGES REQUIRED**. The base compiled an unentered
helper with a private Range parameter and an `Integer[]` result. One
branch returns a private slice and the other returns the empty sequence.
The running program printed `4 5 6 8 7 6`. Candidate 4 applied the
alternate-result agreement rule to the derived Sequential result, which
already had one JVM carrier. The additional rule vetoed private
selection and the helper's endpoint was refused.

Candidate 5 applies the agreement checks only to exact
`Range<Integer>` declarations, where the choice changes the JVM
signature. The existing bounded-use analysis still follows the derived
`Integer[]` through local storage, helper arguments and returns.
The mixed regression now includes a derived local passed to a
Sequential helper with an alternate empty argument and result. Its
ordinary native Range helper still covers an alternate return
constructing a native span. The exact review witness compiles and
prints `4 5 6 8 7 6` on JDK 25 with the three pinned upstream JARs.
Focused and manual evidence is under
`%TEMP%/fenix-upstream-range-transport-candidate-5`.

The final frozen compiler passed the unchanged floor-stop report,
three descending probes and existing Iterable regression. The
public CLI emitted Java which was compiled with stock JDK 25 and
run in packaged applications using the three pinned upstream JARs.
The before and after comparison above matches the final run, including
the route's single upstream Range return, local and parameter and its
shared inclusive slice and iterator calls. The frozen clean check
passed all 697 cases in 570.031 seconds. The final matched JVM replay
and the unchanged CLI timing controls supply the growth review
evidence for independent review.
[Clean validation and runtime growth](development-feedback.md#candidate-5-runtime-growth-review)

### Range transport round 5 approval and closure

Independent round 5 approved candidate 5 at manifest SHA-256
`a98c721a83f9211b9b969962e9a9248e78346d991bc0f158f061a827b09fdb0f`.
The reviewer reproduced the packaged floor-stop output and the private
Sequential and recursive controls. The review accepted the 697 fresh
tests, the 570.0314177-second clean wrapper, and the matched runtime
growth evidence. Its independent artifacts are in
`%TEMP%/fenix-floor-stop-independent-round-5-0bb839f14f7f4f42a3b8657f32344e73`.
The closure verifies the staged and committed computation inputs against
the approved manifest, including both fixture additions.
[Clean validation and timing](development-feedback.md#candidate-5-completion)

### Proposed label printer

The next application proposed for separate approval prints the
characters of the String parameter in the label printer in the plan.
The baseline and the final staged public CLI both refuse the iterator
source at `run.ceylon:2:20` with `Traversal requires an exact admitted
Iterable source`. The final re-probe exited 1 without publishing an
application. It used the three pinned bootstrap JARs and the unchanged
import-free module. The source, command arguments and final diagnostic
are recorded in
`%TEMP%/fenix-upstream-range-transport-candidate-5/next-label-probe`
and the probe source directory referenced by its arguments.
[Proposed scope](../../PLAN.md#proposed-next-milestone--print-a-label-one-character-per-line)

### Checked String traversal investigation

On 2026-11-30, the staged public CLI at `b63c985e` ran two independent
`demo::run` probes with Temurin 25.0.4.1 and the pinned language,
common and model JARs. Direct traversal of a `String label` parameter
failed at `run.ceylon:2:20` with `Traversal requires an exact admitted
Iterable source`. Calling `characters(label)` with a declared
`{Character*}` parameter failed at `4:33` with `Unsupported value
carrier for scalar consumption: STRING -> Reference[binding=ceylon.language.Iterable,
arguments=[]]`. Both commands exited 1. Source snapshots, CLI arguments
and streams are under
`%TEMP%/fenix-string-character-baseline-efcb2b03-7365-44e8-b95f-24b0564b414a/{direct,ordinary}`.
To replay a probe, copy its `run.ceylon` into the source path named in its
`args.json` and pass that argument array to `java` from the project root.

The checked declaration chain is `String → SearchableList<Character> →
List<Character> → Collection<Character> → Iterable<Character,Null>`.
The JVM lowering carries a scalar String as `java.lang.String` and a
public iterable parameter as `ceylon.language.Iterable`. On the pinned
JAR, `javap -c -classpath $language 'ceylon.language.String$StringIterator'`
shows `codePointAt`, advancement by `Character.charCount`, boxed Ceylon
Character values and the upstream finished singleton. The boxed String
provides the ordinary instance iterator. `ScalarLowering.runtimeObject`
already emits `ceylon.language.String.instance(java.lang.String)`.

`ScalarLowering.linkedRuntimeTraversal` builds the checked iterator loop
and unboxes its element. The older Float-parser/StringBuilder fork in the
same for-statement lowering repeats binding, loop, else and exhaustion
handling. Its live probes are `withFloatParserInputs.ceylon:22` (String)
and `withStringBuilder.ceylon:29` (StringBuilder). The slice products
provide a boxed String implementing Iterable and a StringBuilder with its
own instance iterator. Retain the existing program behavior while sharing
the loop. In call lowering, inspect both `checkDirectArgument` and
`consumeArguments` where the existing Empty boundary runs before scalar
consumption. Keep the checked applied formal and actual associated with
the JVM adaptation.

## 2026-11-30 upstream String traversal

The ordinary CLI application in `cli/src/test/resources/programs/upstream-string`
compiles with the three pinned 1.3.4-SNAPSHOT JARs, and its emitted Java
compiles with stock Temurin 25.0.4.1. The packaged application exits 0.
Each `direct` and `iterable` marker is followed by five lines for `Fenix`,
zero for the empty label and three for `A😀B`. The supplementary character
occupies one line in each path.
[Public CLI, javac, packaging and launch commands](../usage/jvm-execution.md#traverse-a-string-as-an-iterable-of-character)

The direct helper boxes its Java String parameter with
`ceylon.language.String.instance` and opens an Iterable iterator. The
ordinary call boxes the same Java String carrier at the checked argument
boundary, using the checked String type and its subtyping relationship to
the applied Iterable formal. The formal retains its Iterable carrier.
Both loop bodies obtain their elements through `Iterator.next`, stop on
`finished_.get_()`, and unbox Character values. A JDK class-load log confirms
`String`, `String$StringIterator`, `Character` and `finished_` come from the
pinned upstream language JAR. The packaged application contains only the
generated `Program.class`.

The shared argument adaptation covers direct, constructor and ordinary
member checks. A separate CLI probe constructed `LabelPrinter(label)`
with a `{Character*}` constructor parameter and called `printer.show(label)`
with a second `{Character*}` parameter. Both printed `A`, `😀`, `B`, with
exit 0. Named/positional direct calls share `checkDirectArgument`.

The duplicate loop construction for Character traversal is removed.
`withStringBuilder.ceylon:29` uses the existing StringBuilder's instance
iterator and the shared loop. `withFloatParserInputs.ceylon:22` retains
the verified `String.iterator(java.lang.String)` entry point for the
scalar carrier and uses the same loop after opening the cursor. The
dedicated Float parser emitter still calls that same static entry point in
the generated `parseFloatInternal_` body. The Float CLI suite verifies
both uses of the static slot in bytecode. No checker or `ceylon.language`
source changed.

The application stdout, emitted Java, class-load log, argument array,
and constructor/member probe are under
`%TEMP%/fenix-upstream-string-candidate-1`.

### String traversal independent review, round 1

The reviewer reused the frozen clean results and independently checked
the input manifest. A variation in which `printBoth` saved its String
parameter to `String savedLabel` compiled through the public CLI. Stock
JDK 25 compiled and packaged the emitted Java and ran both paths with the
same exact output for all three labels and exit 0. The reviewer checked
the emitted calls and the loaded runtime classes. Independent packaged
launches also reproduced the floor-stop sequence `8 7 6 6 7 8` and the
existing range, Empty and source-defined Iterable sequence
`1 2 3 a b c 100 101 1 7 11 2 7 11`, each item on its own line.

**CHANGES REQUIRED.** The sole review finding is the clean timing gate.
The frozen suite passed twice but both runs exceeded 630 seconds. The
review asks for a sustained idle preflight and one instrumented clean
attempt if conditions improve. The application and range probes,
command arguments, emitted Java and streams are under
`%TEMP%/fenix-upstream-string-independent-round-1-401071b220a646e2b4abf2dfc2604d0d`.
[Timing evidence](development-feedback.md#2026-11-30-upstream-string-traversal)

The requested clean attempt passed all 698 tests in 667.997 seconds
after a quiet two-minute preflight. The timing finding remains open.
The implementation and reviewer input manifest stayed unchanged.
[Instrumented attempt](development-feedback.md#instrumented-clean-attempt-after-round-1)

### String traversal isolated checkout timing experiment

The same frozen inputs completed the clean gate in **625.168 seconds**
on the same machine from a source replica on `E:` outside the active
editor workspace. All 698 tests passed. The reviewer can compare the
before, after and original checkout manifests, which verify the exact
compiler and fixture inputs used for this result. The earlier
open-checkout run's timing finding is ready for independent review.
[Isolated validation and measured controls](development-feedback.md#isolated-checkout-clean-completion)

### String traversal round 2 review checkpoint

Independent round 2 returned **CHANGES REQUIRED** on timing. The reviewer
regenerated the frozen manifest and counted all 698 passing tests in the
instrumented run. Round 1 functional verification still applies. The quiet
preflight and telemetry did not produce a passing time or establish an
in-scope fix. The milestone is open on the working tree at baseline
`b63c985e`, pending a different validation window or a separately approved
suite-runtime investigation.

### String traversal round 3 approval and closure

On 2026-11-30 the retained independent reviewer returned **APPROVED**
with no findings. The reviewer confirmed the original and isolated
checkout manifests, all 1,262 frozen computation paths, the three pinned
bootstrap JARs and all 698 fresh tests. The open-checkout timing finding
closed on the same-machine, byte-identical run in 625.1675884 seconds,
4.832 seconds under the 630-second limit. The reviewer accepted the
matched runtime evidence. The saved String, supplementary character,
floor-stop and source-defined Iterable witnesses from round 1 still
apply to this candidate.

The user authorized local closure after approval. The working tree and
staged code, build and fixture bytes were reconciled with approved
manifest `07bc6d0a20667ef14c6465d8fb4d907f6ca01891d378834bae67200eadc703b3`.
The manifest includes the two new source fixture paths and no deletions.
The unrelated draft specifications were left untouched.
[Approved clean run and timing comparison](development-feedback.md#isolated-checkout-clean-completion)

## 2026-11-30 upstream command-line word counter

The ninth bootstrap milestone starts at `0a19c7d5`. It uses the same three
local 1.3.4-SNAPSHOT JARs from upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Independent investigation
verified the reference program and the argument contract against the
upstream `Util.storeArgs` and `process_.get_().getArguments()` ABI. The
checked `process.arguments` member is declared in the bootstrap sources.
The JVM backend now handles that resolved declaration on the actual
language object. The checker and language sources required no changes.

The generated entry point for an application that reads the member invokes
`Util.storeArgs(args)` before entering Ceylon. The lowered read uses the
runtime singleton and getter. In candidates 1 and 2, the backend used
`Sequential<? extends ceylon.language.String>`. The same carrier flows
through ordinary locals, parameters and results, and the loop uses the
existing Iterator, Finished and boxed-read operations. The upstream
getter and runtime handle converting the supplied Java arguments into
the runtime sequence of Strings. Application entry points that do not
read the member retain their existing startup and runtime dependencies.

Selecting the upstream String sequence type in the initial candidates bypassed private sequence
selection for `String[]` and `Sequential<String>`. The initial backend
iteration accepted the helper but emitted unused private array, iterator
and sequence owners alongside the upstream value. The focused packaging
assertion caught these owners. After the selection fix, both new JARs
contain only `Program.class`. Private sequence selection remains live for
the standalone fixed-tuple and sequence-view applications. The specialized
Float parser String cursor and StringBuilder iterator from the preceding
milestone retain their established callers.

The public CLI compiled the unchanged word counter once. Stock
`javac --release 25 -proc:none` and `jar --create` compiled and packaged the
emitted Java. Each launch used the same generated `Program`, application
JAR and pinned three-JAR runtime classpath. No arguments, one empty
argument and the three arguments `"  one  two"`, `"A😀B"` and
`"three<TAB>four"` printed a single line, respectively `0`, `0` and
`5`, with exit 0. The third argument contained an actual tab. A separate
program saved the argument sequence, returned it from a helper and passed
it to a second helper. Its four argument lines were `[]`,
`[  alpha  beta]`, `[😀]` and `[c<TAB>d]` in that order, with exit 0.
Emitted Java shows the upstream carrier in both signatures and the
value passed unchanged through the calls. Six focused CLI cases passed,
including both new artifacts, the existing String, range/Iterable and
range transport applications, and a standalone distribution control.

The reproduced commands, launch arguments and results are in
`E:/fenix-validation/word-counter-candidate-1-20261130/evidence/manual.ps1`
and `manual-stock.log`. That directory also contains the emitted Java and
JARs, `focused.xml` and candidate manifest `expected-inputs.json`.
[CLI procedure](../usage/jvm-execution.md#count-words-in-command-line-arguments)

The first clean suite passed all 700 tests in 631.912 seconds. A second
candidate keeps the word counter's packaging assertions and checks helper
transport through the in-process CLI and a real generated Java launch.
Candidate 2 passed all 700 tests in 628.074 seconds and is ready for
independent review. Its compiler bytes, source fixtures and independently
packaged outputs match the behavior above. The review inputs and the
reproduced stock-tool launches are in
`E:/fenix-validation/word-counter-candidate-2-20261130/evidence`.
[Validation and timing](development-feedback.md#word-counter-candidate-2)

### Word counter review round 1 and sequence compatibility fix

The independent reviewer returned changes required. Selecting the upstream
carrier for every checked `String[]` changed the representation of existing
values. An unchanged empty sequence assignment was rejected at the local
boundary. Passing a String tuple to an iterating or indexing helper also
failed. The same programs on the accepted label-printer baseline exited 0
and printed `0`, `up` and `down`, or `up` respectively.

The revised backend retains the existing private carrier selection for
checked sequence declarations. A direct loop over `process.arguments`
uses upstream Iterator, Finished and element unboxing as before. When the
value flows into ordinary sequence operations, the compiler converts the
runtime getter result at the read. The conversion reads each boxed String
once into the existing private ArraySequence backing and reuses the
private empty singleton for empty input. Private sequence operations
and String literals can then share the same helper with process arguments.
The stock word counter requires no generated private sequence types.

The integrated helper probe now includes an empty sequence assignment,
String tuple iteration and indexed String tuple lookup. The same
iterating helper receives both a literal and arguments forwarded through
a saved local and a return value. The probe checks no-argument and mixed
argument launches. This directly covers the review regressions and the
interaction between the two value producers.

The six focused CLI cases passed. The separate review witnesses compiled
through the public CLI and exited 0 with baseline outputs. The two
stock-compiled applications passed their output checks. The unchanged
word counter's generated Java matched candidate 2 at SHA-256
`568a12ba6e76c7f001f607756bfe2de10fd23eda9e23145908b93255dc77341e`.
Candidate 3 evidence is in
`E:/fenix-validation/word-counter-candidate-3-20261130/evidence`.
The relevant files are `reviewer-witnesses.log`, `manual-stock.log` and
`focused.xml`. The two PowerShell scripts in that directory reproduce the
manual results.

The revised candidate passed the complete clean suite with all 700 tests,
finishing in 629.139 seconds.
[Validation and timing](development-feedback.md#word-counter-candidate-3)

### Word counter round 2 approval and closure

On 2026-11-30 the retained independent reviewer returned **APPROVED**
with no findings for frozen candidate
`4062abcc9ff0dfcc74e269f78c3c33b7bf86e9f7021b80ac0d4d5643c90bfa00`.
The reviewer reconciled the replica and original inputs, confirmed the
700 fresh test results and accepted the runtime growth comparison.
Independent stock CLI, javac, jar and JVM runs reproduced the reference
outputs and accepted an additional whitespace and Unicode launch that
printed `4`. The independent sequence probe verified literal and empty
sequences, size and indexed reads, and argument order and boundaries
through both direct iteration and the private sequence carrier. It
included consecutive empty arguments, embedded quotes and a trailing
backslash. The packaged label-printer control retained its output.

The user authorized local closure after approval. The working tree and
index matched the approved 1,266 computation paths, including four added
fixtures and zero deletions. The three pinned archives matched the
validated hashes. The two unrelated untracked draft specifications
retained their previous bytes. The next milestone remains a separate
decision.

The independent commands and outputs are in
`E:/fenix-validation/word-counter-candidate-3-20261130/evidence/reviewer/review.log`.
The closure manifests are in the parent evidence directory.
[Approved clean run and timing](development-feedback.md#word-counter-candidate-3)

## 2026-11-30 ballot tally baseline

Reviewed `b96259db`. Recompiled the word-counter fixture with the public Fenix
CLI and packaged its classes once with stock `jar`. Two JDK 25 launches of that
artifact with the three supplied runtime JARs printed `0` for no arguments
and `5` for four arguments (`blue  sky`, the empty string, `snow<TAB>day`
with a literal tab, and `🙂`). Both exited 0.
[Word-counter commands](../usage/jvm-execution.md#count-words-in-command-line-arguments)

The [next application](../../PLAN.md#next-milestone--tally-command-line-ballots-with-the-upstream-library)
uses the original language library's `Iterable.frequencies()`. Using the
same Fenix command with its demo sources exited 1 at 1:1, 3:13 and 10:12
with `Unsupported JVM scalar type: Map<String,Integer>`. These diagnostics
establish the first visible blocker. Later emission and linkage remain untested
in Fenix.

The upstream compiler built the identical source offline using the
[1.3.4 bootstrap setup](#2026-11-29-upstream-134-bootstrap). On JDK 25,
`java -cp "<demo-1.car>;<language.jar>;<common.jar>;<model.jar>" demo.run_`
exited 0 for each of the three argument sets in the plan. The empty launch
printed nothing. The second printed `red=2` and `blue=1`. The third printed
`=2`, `🙂=1` and `two words=2`. Acceptance compares complete output lines
with multiplicity and permits different iteration orders. This review used
focused program runs. The 700-test, 629.139-second full-suite result is the
preceding milestone's recorded validation.

## 2026-12-01 upstream ballot tally

The compiler matches the checked refinement of `Iterable.frequencies()` for
the application result `Map<String,Integer>`. It emits the zero-argument
upstream interface call and carries both generic component types across the
tally return and report parameter. The common upstream Iterator and
Finished traversal handles the returned Map. The checked Entry getter
results drive String and Integer unboxing.

The existing private String iterable carrier still accepts tuples, the empty
value and arguments passed through ordinary helpers. At the upstream
method call, a lazy view boxes strings as the private iterator yields them.
Direct calls on `process.arguments` can use its upstream sequence. At a
private helper boundary the argument conversion from the word counter
remains in use. The JVM collection-use proof accepts the checked upstream
call as a terminal read so a literal can pass through that helper. The
language sources, typechecker and runtime JARs were unchanged.

The public CLI compiled the approved fixture once, followed by stock
`javac --release 25 -proc:none` and `jar --create`. The table lists complete
stdout from launches of that same application JAR with the three pinned
upstream JARs. The check compares sorted lines and preserves multiplicity.

| Arguments | Stdout in observed order | Exit |
| --- | --- | --- |
| No arguments | No lines | 0 |
| `"red" "blue" "red"` | `red=2`, `blue=1` | 0 |
| `"two words" "" "two words" "🙂" ""` | `=2`, `🙂=1`, `two words=2` | 0 |

Stock `javap` showed `ceylon/language/Iterable.frequencies:()Lceylon/language/Map;`,
`ceylon/language/Map.iterator:()Lceylon/language/Iterator;` and the upstream
`Entry.getKey` and `Entry.getItem` calls. An additional program passes both a
saved inferred result from a literal and a saved explicitly typed result from
process arguments to the reporter. The literal produced `literal=2`. The
saved result and a direct frequencies call each produced the three expected
argument counts, and the empty literal produced no output. The launch exited
0. [CLI commands](../usage/jvm-execution.md#tally-command-line-ballots)

The final focused CLI run passed the packaged tally, saved-result and literal
regression, word counter and argument-boundary witness. The earlier broader
checkpoint passed seven CLI cases and 39 JVM Entry and loop cases. The
word counter and argument-boundary programs still checked the same
observable results. The argument-boundary test dropped assertions on the
private conversion source and class layout. The tally test checks the
upstream method owners in the stock classfile as well as output and exit
status.

The frozen candidate has 1,268 computation paths, including three added
paths, in `expected-inputs.json` with SHA-256
`71ea5addb607492d7cf8807775d1dc5bb69f3adc36dd43dd74aa8ff7641ee29c`.
The manifest, stock commands, compiler output, launches, disassembly and
focused reports are under
`E:/fenix-validation/ballot-tally-candidate-1-20261201/evidence`.
See `manual.ps1`, `manual-stock-fixed.log` and `final-focus-fixed.xml`.

The frozen candidate completed clean offline validation in 558.134 seconds
with all 683 tests passing. The original checkout matches the inputs in the
clean run. [Validation and runtime growth review](development-feedback.md#2026-12-01-upstream-ballot-tally)

### Ballot tally round 1 approval and closure

On 2026-12-01 the independent reviewer returned **APPROVED** for the frozen
candidate with manifest SHA-256
`71ea5addb607492d7cf8807775d1dc5bb69f3adc36dd43dd74aa8ff7641ee29c`.
The reviewer reconciled all 1,268 computation paths, the isolated replica
and the three pinned runtime JARs. The approved candidate passed 683 fresh
tests in 558.134 seconds. The timing review accepted both previously
explained batch-start case increases.

The reviewer reproduced all three launches with a single stock-packaged
JAR and confirmed upstream class origins. An independent probe forwarded
saved maps, read strongly typed entry components and used the count in
arithmetic. It verified empty input, repeated literals, spaces and Unicode.
The review reproduced the word counter and argument-boundary witness and
checked that the wider `Map<Integer,Integer>` example retained its
unsupported diagnostic.

The user authorized local closure after approval. The working tree and
index matched the reviewed computation inputs, with three additions and
zero deletions. The closure included the plan, baseline, usage and
development records. The two untracked draft specifications retained
their original bytes.

The independent verdict, commands and outputs are in
`E:/fenix-validation/ballot-tally-candidate-1-20261201/review-round-1`.
The closure manifests are in the sibling `evidence` directory.
[Approved clean run and timing](development-feedback.md#2026-12-01-upstream-ballot-tally)

## 2026-12-01 ballot tally investigation

At `4cca4a32`, the checker accepted the unchanged application. A visitor
on its checked tree found the original `Iterable.frequencies` declaration
on `{String*}` and the applied result `Map<String,Integer>`. The map's
Iterable supertype supplied `String->Integer` to the loop. The resolved
`Entry.key` and `Entry.item` getters had types `String` and `Integer`.
The checked type of `process.arguments` was `String[]`. The public CLI
reproduced the three unsupported Map diagnostics at 1:1, 3:13 and 10:12.

Stock JDK 25 `javap` on the pinned language JAR showed that `frequencies()`
takes no arguments and returns a covariant Map of boxed keys and Integers.
A Java probe compiled with `javac --release 25 -proc:none -Xlint:all`
accepted the upstream argument sequence as an `Iterable<? extends
ceylon.language.String,?>`. It passed the saved map to a second method,
then used the map's iterator and Entry getters. The three specified launches
against the pinned JARs produced the expected lines. This probe establishes
the JVM signature and runtime behavior; Fenix emission remained open.

An additional baseline Ceylon helper with a `{String*}` formal iterated
over both a two-String tuple and an empty tuple. Public CLI compilation and
launch against the pinned JARs succeeded and printed `left` and `right`.
This supplies a regression witness for the existing private Iterable path
alongside the word counter and its argument-boundary program. Probe sources
and checker output are in
`E:/fenix-validation/ballot-investigation-4cca4a32`.

## 2026-12-01 upstream character histogram

The compiler checks the refinement of `Iterable.frequencies()` together with
its applied result. Its receiver element must match the key of
`Map<Key,Integer>`, with String, Character and Integer using the same result
and traversal lowering. Helpers and saved values retain the concrete boxed
key and count in the emitted Java Map signature. The original Ceylon
implementation performs counting. The reporter consumes the upstream
iterator, compares its result with the upstream Finished value and reads
the upstream Entry getters.

The Character and Integer cases use the existing upstream iterable
argument transport for a boxed String and an integer range, respectively.
The String case retains the lazy private-to-upstream Iterable view for
tuple and literal ballots and accepts the already-upstream argument
sequence directly. The collection-use check recognizes the checked call as
a terminal receiver read. Character interpolation uses the runtime's
`Character.toString(int)` so supplementary code points remain single keys
when printed.

The focused CLI run passed eight cases, including the packaged histogram,
the Integer witness, the ballot and saved-literal programs, String
iteration, the word counter, argument boundaries, and a located rejection
of Map lookup. The packaged histogram case passes one module through the
public CLI, stock `javac --release 25 -proc:none` and stock `jar --create`,
then launches that same artifact against the three pinned runtime JARs.
It checks the applied Map signatures and the upstream invocation owners
in the stock classfile. The Integer witness uses both entry fields in
arithmetic after passing the range, frequency map and entries through
their checked types.

| Histogram arguments | Complete stdout, in any order | Exit |
| --- | --- | --- |
| No arguments | No lines | 0 |
| `""` | No lines | 0 |
| `"A🙂A🙂" ""` | `A=2`, `🙂=2` | 0 |

The Integer witness prints exactly `31`, `41`, and `51` in any order and
exits 0. Both comparisons preserve multiplicity.
[CLI commands](../usage/jvm-execution.md#count-characters-in-command-line-arguments)

The standalone stock JDK 25 run reproduced the three launches and the
Integer witness. Its disassembly shows the reporter's upstream
`Map.iterator`, `Entry.getKey`, and `Entry.getItem` calls and the lowering
helper's upstream `Iterable.frequencies` call. The public CLI exited 1
for Map lookup at line 3, column 11 with an unsupported JVM scalar
expression diagnostic. See `manual.ps1` and `manual-stock.log` in the
candidate evidence.

The candidate based on `1c6c715d` has 1,270 computation paths, including two
new fixture files, and three pinned JARs. The manifest SHA-256 is
`b55585c2080123fac850128e3b96f0e1ce7f7c22187801ca95331ea18556fe72`. The
manifest, replica verification and focused JUnit XML are under
`E:/fenix-validation/character-histogram-candidate-1-20261201/evidence`.

The sibling-free replica passed all 686 clean offline tests in 648.109
seconds. The completion limit is 630 seconds. The runtime growth finding
remains open before independent approval.
[Validation and timing](development-feedback.md#2026-12-01-upstream-character-histogram)

### Histogram candidate 2

The candidate retains the same compiler implementation and fixture programs.
The only computation path changed since candidate 1 is
`cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java`.
The harness reuses its immutable compiler distribution and preserves
private copies for five mutation and standalone isolation cases.
Thirteen focused cases passed, including every case with a private copy
and all eight frequency and argument regressions.

The digest of the 1,270-path and three-JAR manifest is
`bdf7267b845c4f328d7e38d436e90272709b6c60204a0cf9489ee199a0b8355c`.
The replica and focused evidence are under
`E:/fenix-validation/character-histogram-candidate-2-20261201`.
[Matched timing and staging measurements](development-feedback.md#matched-cli-timing-and-immutable-staging)

The candidate 2 clean run passed all 686 tests and matched the pre-run
manifest. Its 632.102-second wrapper exceeded the 630-second budget.
[Candidate 2 timing](development-feedback.md#character-histogram-candidate-2-completion)

### Histogram candidate 3

The compiler implementation and fixture programs are identical to the
first two candidates. The CLI test harness retains finite worker
recycling with up to eight builder commands and 24 stock JDK tool
commands per worker. The malformed archive setup avoids recompression.
The same real subprocesses, output assertions and isolated test
artifacts remain in use. Sixteen focused cases passed, including
the histogram, independent Integer witness, ballot regression,
positive fixture builds, malformed archive diagnostics and private
compiler staging.

The digest of the 1,270-path and three-JAR manifest is
`60308048110318a21d403aa17e38916cb28a0054275bd41063ca1071fa0aa6a4`.
The replica and focused evidence are under
`E:/fenix-validation/character-histogram-candidate-3-20261201`.
[Fixture setup timing probes](development-feedback.md#fixture-worker-and-archive-timing-probe)

The candidate 3 clean suite passed all 686 tests in 604.423 seconds.
The clean wrapper and the matched control results are ready for
independent review. The previous stock-tool replay applies to the
same production compiler and fixture hashes.
[Candidate 3 validation](development-feedback.md#character-histogram-candidate-3-completion)

### Histogram round 1 approval and closure

On 2026-12-01 the independent reviewer returned **APPROVED** for the
1,270-path computation manifest with SHA-256
`60308048110318a21d403aa17e38916cb28a0054275bd41063ca1071fa0aa6a4`.
The sibling-free clean run passed 686 fresh tests in 604.423 seconds.

The reviewer reproduced the three stock JDK 25 launches from one
packaged histogram and independently checked duplicate rows across
arguments, composed and combining characters, and the checked Entry
types. A separate packaged program verified direct String frequencies,
saved typed maps, descending Integer ranges and literal ballots.
`Map<Object,Integer>` produced a located rejection with exit 1.

The timing finding is closed. The reviewer reconciled the wrapper and
case timings with the alternating CLI replay, widespread slowdown in
unchanged tasks against the ballot run, and the measured fixture setup
savings. The evidence supports run-to-run variation and the bounded
cost of the added coverage. The approved candidate used the same
computation inputs in the checkout, index and clean replica. The
two untracked spec drafts retained their original bytes.
[Independent verdict](<E:/fenix-validation/character-histogram-candidate-3-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#character-histogram-candidate-3-completion)

## 2026-12-01 upstream frequency-map lookup

The [ballot lookup application](../../cli/src/test/resources/programs/upstream-ballot-lookup/demo/run.ceylon)
saves the upstream frequency map and calls a typed `votesFor` function
returning `Integer?` from an indexed read. The JVM lowering recognizes a
read-only single subscript on the supported checked Map carriers or an
ordinary explicit invocation of the checked `Map.get` declaration. Both
use the existing linked Map dispatch and Integer result adaptation. Keys
cross as upstream Ceylon values through the `Object` slot.

With no private sequence ABI selected, an upstream application carries
`Integer?` as the nullable upstream Integer box. The first focused run
exposed the private box dependency during stock `javac`. Changing all
upstream applications to the public box then failed the existing mixed
range case. Its erased sequence getters return the private numeric box.
The final change retains that existing optional representation when the
private sequence ABI is active and adapts upstream results at their read
boundary. The existing sequence and range index lowering still selects its
own receiver and member.

The [documented stock JDK 25 procedure](../usage/jvm-execution.md#look-up-selected-ballot-counts)
compiled the public CLI fixture and packaged one JAR. All three launches
exited 0 with empty stderr and these exact stdout lines in order.

| Arguments | First line | Second line |
| --- | ---: | ---: |
| No arguments | 0 | 0 |
| `yes no yes undecided` | 2 | 1 |
| `yes`, an empty string, `🙂` | 1 | 0 |

Stock `javap -c -p` showed `ceylon.language.String.instance`, interface
dispatch to `ceylon.language.Map.get(Object)`, and `Integer.longValue()`
after a null check. The frequency bridge calls
`ceylon.language.Iterable.frequencies()` on the upstream value.

The focused command below passed 11 upstream CLI cases. The Integer helper
uses `get` on `Map<Integer,Integer>` with an `Object` key. The hit at `4`
contributes `1` to an arithmetic result of `11`, and `6` and `"4"` both
produce the miss fallback `-1`. The executable case also keeps the existing
Integer entry traversal and tests indexed hit and miss. The Character case
checks a supplementary key and both lookup forms. The fallback prints
only for the two misses. The existing literal-ballot witness also checks
explicit String `get` for a present and an absent key.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.upstream*' --offline --console=plain --max-workers=4
~~~

A separate public CLI probe combined indexed private measured-range reads
with both Map read forms and `Object` key helpers. Launched with
`yes no yes` against the pinned JARs, it exited 0 with empty stderr and
printed `5`, `-1`, `2`, `0`, `11`, `-1`. The emitted Java and bytecode
show the private range and optional box carriers alongside the two upstream
`Map.get(Object)` dispatches and numeric conversions.

The focused reports, stock-tool script, three launch receipts, both
bytecode listings, and mixed application source are in
`E:/fenix-validation/frequency-map-lookup-candidate-1-20261201/evidence`.

### Frequency-map lookup candidate handoff

The clean confirmation on the same frozen inputs passed all 687 cases in
539.488 seconds, with 90.512 seconds of budget headroom. The first run's
649.215 seconds remains in the record along with the alternating CLI
replay and unchanged-test comparisons. The candidate is ready for
independent review of the implementation, execution and timing evidence.
[Clean confirmation and runtime growth review](development-feedback.md#frequency-map-lookup-same-input-clean-confirmation)

### Frequency-map lookup round 1 approval and closure

On 2026-12-01 the independent reviewer returned **APPROVED** for the
1,272-path computation manifest with SHA-256
`e6eb64c742152c4146ea847b70cf828c49540ba1324057be1d679f169d423a9a`.
The reviewer reproduced all three stock JDK 25 launches from one package.
A separate packaged probe verified private range indexing, optional local
narrowing, named Map `get`, indexed reads with a computed `Integer|String`
key, receiver-before-key evaluation, and one fallback for each miss.

The timing finding is closed. Both sibling-free runs passed 687 tests.
The 539.488-second confirmation satisfies the 630-second budget. The
matched CLI replay, broad same-input timing variation and bounded lookup
case times account for the first run's 649.215 seconds. The reviewed
computation inputs matched the working tree, index and clean replicas.
Both untracked spec drafts retained their original hashes.
[Independent verdict](<E:/fenix-validation/frequency-map-lookup-candidate-1-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#frequency-map-lookup-round-1-timing-approval)

## 2026-12-01 upstream Iterable excerpts

The [Character application](../../cli/src/test/resources/programs/upstream-character-excerpt/demo/run.ceylon)
passes each command-line String to a `{Character*}` helper. The helper
chains `skip(offset).take(limit)`, returns the result to a local, and passes
that value to a typed display helper. Both calls dispatch to the checked
upstream Iterable slots when the receiver uses the upstream representation.
The linked carrier uses the checked result type to recover the Character
or Integer element during traversal. The existing private sequence calls
continue through their selected source methods and view lowering.

### Stock JDK 25 application

The CLI integration case compiled the Ceylon fixture with the public Fenix
CLI, then compiled the emitted Java with `javac --release 25 -proc:none`
and built one package with the JDK `jar` tool. All three launches used that
package and the three pinned upstream JARs. Each returned 0 with empty stderr.

| Arguments | Exact stdout lines in order |
| --- | --- |
| No arguments | Empty |
| One empty string | Empty |
| `A🙂BC`, an empty string, `xy` | `🙂`, `B`, `y` |

`javap -s` on the pinned language JAR shows `skip(long)` and `take(long)`,
each with descriptor `(J)Lceylon/language/Iterable;`. Both Character and
Integer classfile checks find one `invokeinterface` instruction per slot
with that descriptor and the owner `ceylon/language/Iterable`.
[CLI procedure](../usage/jvm-execution.md#display-excerpts-from-command-line-arguments)

### Integer witness and private sequences

The [range fixture](../../cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
reuses `Steps` and `StepsIterator`. Its typed `page` result is saved before
printing `ready`. Two traversals print `1`, `21`, `2`, `21`. The cursor
opens twice and the second element contributes `11 + 10` on each pass.
The zero-length page requests no source cursor before `done`. The witness
runs in the existing packaged range test alongside its sequence coverage.

The following focused CLI rerun passed all three cases in 30.087 seconds.
The 24 `SequenceCompilerTest` cases passed in the preceding focused run.
The CLI rerun updated the bytecode assertion to account for the added
Integer traversal while continuing to require the original shared loop.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.upstreamCharacterExcerptSlicesEachArgumentByCodePoint' --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*CompileCommandTest.upstreamIntegerRangeSurvivesReturnLocalAndParameter' --offline --console=plain --max-workers=4
~~~

The focused logs, JUnit XML and pinned signature inspection are in
`E:/fenix-validation/character-excerpt-candidate-1-20261201/evidence`.
The standalone stock-tool replay against the clean compiler produced the
same three results. Its exact commands, streams, artifact and bytecode
are in `E:/fenix-validation/character-excerpt-candidate-1-20261201/stock-excerpt`.

### Iterable excerpt candidate handoff

The frozen candidate at `31decd1b` has 1,274 computation paths and three
pinned JARs. The manifest SHA-256 is
`0755b89dd2573abc134f9e888dfbe33a6153f6e4b38800593418b1d274a9505a`.
The same-input clean confirmation passed all 688 cases in 627.850 seconds
and left 2.150 seconds of budget headroom. The first 643.592-second run
and the matched timing investigation remain in the record. The candidate
is ready for independent review of the implementation, execution and
timing evidence.
[Clean confirmation and runtime growth review](development-feedback.md#iterable-excerpt-same-input-clean-confirmation)

### Iterable excerpt round 1 approval and closure

On 2026-12-01 the independent reviewer returned **APPROVED** for the
1,274-path candidate with manifest SHA-256
`0755b89dd2573abc134f9e888dfbe33a6153f6e4b38800593418b1d274a9505a`.
The reviewer reproduced all three Character launches and the standalone
Integer witness with stock JDK 25. Additional packaged probes exercised
private `Integer[]` slicing alongside upstream slicing, unrelated source
functions with the same names, receiver and named bound evaluation exactly
once in order, and traversal with a negative or past-end skip.

The reviewer closed the timing finding using both clean runs, the matched
CLI replay, and the unchanged case timings. The confirmation passed all
688 tests in 627.850 seconds. The reviewed computation inputs matched the
working checkout and staged files. Both untracked spec drafts retained
their original hashes.
[Independent verdict](<E:/fenix-validation/character-excerpt-clean-retry-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#iterable-excerpt-round-1-timing-approval)

## 2026-12-01 upstream Iterable predicate counts

The [Character application](../../cli/src/test/resources/programs/upstream-character-count/demo/run.ceylon)
passes a String through a `{Character*}` helper. Its top-level
`nonblank` function tests the upstream `Character.whitespace` property.
The [Integer witness](../../cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
stores the bound method `above.test` and passes it through a
`Boolean(Integer)` helper parameter. The predicate prints `3`, `4`
and `5` as it receives them. The two counts print `2` and `0`.
The combined packaged range case runs the witness alongside the
previous traversal, slice and scalar coverage.

Lowering identifies the checked upstream `Iterable.count` slot and
verifies that the unary Boolean callable's input matches the checked
Character or Integer element. The existing callable conversion preserves
the local callable and captures it in an upstream `AbstractCallable`.
The existing closure bridge unboxes the Character or Integer argument and
boxes the Boolean result. The linked call receives a reifiable
`Iterable<?, ?>` view of the receiver. The first focused run exposed
an unchecked raw-receiver call in the emitted Java. The reifiable view
allows stock `javac` to compile the Character application without that
warning while preserving checked dispatch and receiver evaluation order.

The following focused rerun passed all three cases in 29.452 seconds.
The Character case compiled through the public CLI and packaged its stock
JDK 25 classes once. Its three launches exited 0 with empty stderr.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.upstreamCharacterCountUsesTheCheckedPredicateForEachArgument' --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*CompileCommandTest.upstreamCharacterExcerptSlicesEachArgumentByCodePoint' --offline --console=plain --max-workers=4
~~~

| Arguments | Exact stdout lines in order |
| --- | --- |
| No arguments | Empty |
| One empty string | `0` |
| `A🙂 B`, an empty string, `x` followed by a tab and `y`, two spaces | `3`, `0`, `2`, `0` |

Both classfile checks find `invokeinterface` on
`ceylon/language/Iterable.count(Lceylon/language/Callable;)J` and confirm
the respective `Character.intValue()` or `Integer.longValue()`
unboxing and `Boolean.instance(boolean)` boxing in the native callable.
[CLI procedure](../usage/jvm-execution.md#count-non-whitespace-characters-in-command-line-arguments)

A standalone replay used the clean compiler and ran stock `javac`,
`jar`, `java` and `javap` against the three pinned upstream JARs.
The same Character package passed its three launches. The extracted
Integer witness ran alone and printed `3`, `4`, `5`, `2`, `0`
with exit 0 and empty stderr. Both listings show the same checked
`Iterable.count` invocation and the matching primitive bridge. The
reports, package bytes and command receipts are under `stock-count` and
`stock-integer` in
`E:/fenix-validation/iterable-count-candidate-1-20261201`.

### Iterable predicate count candidate handoff

The 1,276-path computation manifest and three pinned JARs have SHA-256
`6f9d48d812129bdc3f2f849b91862cdb534b0b7c77033d1b4c5bfc803002f54f`.
The sibling-free clean run passed 689 fresh tests in 601.160 seconds
and left 28.840 seconds of budget headroom. It was faster than the
preceding and batch-start runs. A matched CLI replay covered both
cases that screened against the batch start and the unchanged packaged
excerpt control. The working tree and the replica matched the frozen
inputs. Both untracked draft specs retained their original hashes.
The candidate is ready for independent review.
[Clean run and runtime growth review](development-feedback.md#2026-12-01-upstream-iterable-predicate-count-candidate-1)

### Iterable predicate count round 1 dispatch correction

The independent reviewer returned **CHANGES REQUIRED** for candidate 1.
A direct call to a source `actual count` reached the inherited JVM
implementation, as did a call through a `{Integer*}` helper. The
reproducers printed the iterator and predicate traces in place of
the source override's `30`, `42`.
[Round 1 verdict](<E:/fenix-validation/iterable-count-candidate-1-20261201/review-round-1/verdict.md>)

The direct call now uses the existing source-member path. A source
refinement on a linked upstream Iterable class emits a JVM
`count(Callable<? extends Boolean>)` override calling the ordinary
source body. The reverse callable conversion retains the supplied
upstream predicate and adapts it to the private scalar calling convention.
Typed helper dispatch therefore reaches the source body and lets that body
decide whether to invoke the predicate.

The existing packaged range case now covers direct and typed calls
that print `30`, `42` without opening a cursor or invoking the predicate.
A third typed call prints `30`, `9`, `42` to show the override can
invoke the predicate with its own argument. It retains the inherited range,
bound method, slicing and zero-length witness. The same three focused CLI
cases passed in 28.681 seconds.

The same Character package passed its three stock launches and the
standalone Integer witness retained `3`, `4`, `5`, `2`, `0`.
Both exact Integer reproducers from review round 1 were compiled through
the public CLI, recompiled and packaged with stock JDK 25, then printed
`30`, `42` with exit 0 and empty stderr. The standalone stock
replay includes the emitted numeric support in the Integer override
application JAR. A Character override replay invoked a supplied
predicate on `🙂` through both paths and printed `actual`, `🙂`, `1`
twice, with no cursor trace. The classfiles show the native
`count(Callable)` override and an upstream `invokeinterface` at the
typed helper call. The direct repro uses the existing local method.
Stock receipts, packages and listings are under `stock-count` and
`stock-overrides-replay` in
`E:/fenix-validation/iterable-count-candidate-2-20261201`.

### Iterable predicate count round 2 candidate handoff

Candidate 2 retains 1,276 computation inputs and three pinned JARs.
The SHA-256 manifest is
`7df55db562f3a26d93bdbd4b55666e27defe9c5070d8d62a3e1608d35617ee2c`.
The 629.849-second clean confirmation passed all 689 fresh tests,
with 0.151 seconds below budget. The first 634.850-second run and the
matched CLI replay are retained for independent timing review.
The replica and working checkout matched the frozen inputs. Both
untracked draft specs retained their original hashes.
[Clean confirmation and runtime growth review](development-feedback.md#predicate-count-override-same-input-clean-confirmation)

### Iterable predicate count round 2 approval and closure

On 2026-12-01 the independent reviewer returned **APPROVED** for the
1,276-input candidate with manifest SHA-256
`7df55db562f3a26d93bdbd4b55666e27defe9c5070d8d62a3e1608d35617ee2c`.
The reviewer confirmed the original stock launches and both Integer
reproducers. A separate stock Character inheritance probe verified that
direct and typed calls dispatch to the correct base or subclass
override, including calls to the predicate supplied by the caller.

The reviewer closed the timing finding after checking the first
634.850-second run, the 629.8494947-second confirmation and the matched
replay. The confirmation passed all 689 fresh tests and met the
630-second budget. The approved computation inputs matched the working
tree and Git index. Both untracked draft specs retained their recorded
hashes.
[Independent verdict](<E:/fenix-validation/iterable-count-candidate-2-20261201/review-round-2/verdict.md>)
[Approved timing and coverage](development-feedback.md#predicate-count-override-round-2-timing-approval)
## 2026-12-01 upstream Iterable filter

The Character application is a standalone `demo "1"` module. Its
`visible()` helper returns `letters.filter(nonblank)`. The entry point
saves the result and passes it to a typed `display()` helper. The same
artifact prints no lines for no arguments or for `"" "  "`. It prints
`A`, `🙂`, `B`, `x` and `y` in order for `"A🙂 B" "" "x<TAB>y" "  "`,
where the third argument contains a literal tab.

The compiler lowers checked Character and Integer applications to the
upstream `Iterable.filter(Callable)` slot, using the same callable
conversion as `count` and the same result carrier as `skip` and `take`.
The helper result and local retain their checked element types. The
stock classfile has an `invokeinterface` call to the upstream slot, a
checked element unbox in the consuming code, and a callable adapter that
unboxes the input and boxes the Boolean result. The upstream implementation
owns construction and traversal of the lazy view.

The existing packaged range test also executes the inherited Integer view
and a source refinement. The inherited case prints `ready`, then two
copies of `2`, `3`, `4`, `14`, then `done`. Traversing the zero-length
view after `ready` contributes no lines. Both the direct and typed helper
paths to the source override print `override`, `9`, `40`, `41`, with no
source cursor trace. The directly resolved source call retains its declared
result type. The JVM override for a call through the typed helper adapts
the upstream callable back to the source method's calling convention.

The Character filter, Character count regression and expanded packaged range
test passed in a 26.939-second focused wrapper. The underlying JUnit cases
took 4.299, 4.155 and 15.711 seconds, respectively.

The sibling-free replica also compiled the Character application and
standalone Integer witness through `cli/compile.java`. JDK 25 `javac`
and `jar` produced one package per fixture. Each launch used that package
and the three pinned upstream JARs, with exit 0 and empty stderr.
Stock `javac` issued the usual unchecked-operation note for the
Integer source override's Java Iterable return bridge. `javap`
confirmed the callable ABI, the typed element conversion, and the
override on the generated source class.
[Commands and output](<E:/fenix-validation/iterable-filter-candidate-1-20261201/stock-filter/commands.json>)
[Clean validation and runtime growth review](development-feedback.md#2026-12-01-upstream-iterable-filter-candidate-1)

### Iterable filter candidate 2 handoff

The final candidate keeps the lowering and Ceylon fixtures from
candidate 1. Its stock JDK tool worker recompiles the upstream
application fixtures with isolated outputs and explicit pinned
dependencies. The matched replay passed all 36 case executions.
The final stock-tool replay repeated the three Character launches
and the Integer launch successfully from the sibling-free checkout.

The clean wrapper passed all 690 freshly executed tests in 627.0202496
seconds, 2.9797504 seconds below budget. The manifest covers 1,278
computation paths and three pinned JARs with SHA-256
`6803ad51571cbe9a2fac7e7f87240f22030ef481266743c2857f2937c1bb49c6`.
The original checkout, staged replica, pre-run replica and post-run
replica all match it. Both untracked draft specs retained the hashes
recorded before validation.
[Final stock-tool replay](<E:/fenix-validation/iterable-filter-candidate-2-clean-20261201/stock-filter/commands.json>)
[Timing and candidate manifest](development-feedback.md#filter-candidate-2-clean-confirmation)

### Iterable filter round 1 approval and closure

The independent reviewer approved candidate 2 on 2026-12-01. The
review verified the frozen inputs and stock-tool replays, and ran a
separate Character probe covering named predicate arguments and
virtual dispatch to a source subclass override. All 690 tests passed
in 627.0202496 seconds. The reviewer closed the timing finding after
checking the measured stock tool startup savings, the passing clean
run and the previously reviewed batch-start growth.
[Independent verdict](<E:/fenix-validation/iterable-filter-candidate-2-clean-20261201/review-round-1/verdict.md>)

## 2026-12-01 upstream Iterable map

The [Character application](../../cli/src/test/resources/programs/upstream-character-map/demo/run.ceylon)
uses the public CLI and a standalone `demo "1"` module. The inferred
`letters.map(codePoint)` result crosses a typed helper boundary and is
saved and traversed as `{Integer*}`. The [Integer witnesses](../../cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
use explicit `map<Character>` and a saved bound method. The mapper
prints each input and converts it to `A` or `B` using the captured
threshold. Saving the view and consuming `take(0)` leave the mapper
uncalled. A later traversal starts at the first input again.

The checked receiver is the upstream Iterable slot with a possibly
empty input. The checker supplies the applied Result type, which selects
the JVM descriptor and the mapper adapter. This reuses the native
`AbstractCallable` bridge with Character or Integer unboxing and boxing.
The linked runtime creates and traverses the lazy view. The Ceylon
typechecker retains the corresponding element type through the result,
local, helper parameter and loop. The source `actual map<Result>`
emits a JVM entry with the upstream erased callable ABI. Its body reads
the original callable and applies it to its own Integer argument. Direct
and typed helper calls both reach the source override through the
upstream interface. Only the two cross-scalar applications are in scope.

The focused Character map, packaged range, Character count and
Character filter cases passed in 32.645 seconds. The command was:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.upstreamCharacterMapDisplaysArgumentCodePoints' --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*CompileCommandTest.upstreamCharacterFilterDisplaysOnlyVisibleCodePoints' --tests '*CompileCommandTest.upstreamCharacterCountUsesTheCheckedPredicateForEachArgument' --offline --console=plain --max-workers=4
~~~

Both standalone cases compiled through `cli/compile.java` in the
sibling-free checkout. Stock JDK 25 `javac` and `jar` produced one
package per fixture. Each launch used its package and the three pinned
upstream JARs, with exit 0 and empty stderr. Stock `javac` emitted
the unchecked-operation note for the generated Integer application's
erased override boundary.

| Application and inputs | Exact stdout lines in order |
| --- | --- |
| Character, no arguments | Empty |
| Character, one empty argument | Empty |
| Character, `A🙂`, empty argument, `x` followed by a literal tab and `y` | `65`, `128578`, `120`, `9`, `121` |
| Integer laziness and repeat traversal | `ready`, `1`, `A`, `again`, `1`, `A`, `2`, `B`, `3`, `B`, `done` |
| Integer direct and typed helper override | `override`, `90`, `override`, `90` |

Stock `javap` confirmed `invokeinterface` on
`ceylon.language.Iterable.map(TypeDescriptor, Callable): Iterable`,
with the Integer descriptor for the Character mapper and the Character
descriptor for the Integer mapper. The classfiles also show the checked
consumer unboxing, callable input unboxing and result boxing, and the
source override on the generated Integer producer class.
[Commands and output](<E:/fenix-validation/iterable-map-candidate-1-20261201/stock-map/commands.json>)
[CLI procedure](../usage/jvm-execution.md#display-unicode-code-point-numbers-from-command-line-arguments)

### Iterable map candidate 1 handoff

The candidate is based on `8e01b02a`. Its 1,281 computation paths and
three pinned JARs have manifest SHA-256
`1188699981f36d78be7ba4c43967b31d373eb5c66f5ebb467edf2f0f5d8da377`.
The original checkout, staged replica, pre-run replica and post-run
replica match it. The first clean run passed 691 tests in 644.291
seconds. The timing finding remains open.
[Clean validation and runtime growth review](development-feedback.md#2026-12-01-upstream-iterable-map-candidate-1)

### Iterable map candidate 3 handoff

The final candidate keeps the lowering and Ceylon fixtures from
candidate 1. Its existing startup cache now serves the nine packaged
upstream cases and additional range and formatter compiler launches.
Each compiler launch still uses the public Java source script in a
fresh process. The stock JDK packaging checks and isolated program
launches retain their original inputs and assertions.
The standalone stock-tool replay repeated the three Character launches
and the Integer launch successfully from the sibling-free checkout.

The clean wrapper passed all 691 fresh tests in 612.4956033 seconds,
17.5043967 seconds below budget. The manifest covers 1,281 computation
paths and three pinned JARs with SHA-256
`f72bf98667d69abd97e752a8aac562b7175c758b81668d7f1ba50cca9d91868d`.
The original checkout, staged replica, pre-run replica and post-run
replica all match it. Both untracked draft specs retained the hashes
recorded before validation. Independent review is pending.
[Final stock-tool replay](<E:/fenix-validation/iterable-map-candidate-3-20261201/stock-map/commands.json>)
[Timing and candidate manifest](development-feedback.md#map-candidate-3-clean-confirmation)

### Iterable map round 1 source inheritance correction

The independent reviewer returned **CHANGES REQUIRED** for candidate
3. Direct calls on subclass-typed receivers and a subclass value
passed to an Iterable helper failed JVM lowering. The review accepted
the clean suite and timing evidence for that candidate.
[Independent verdict](<E:/fenix-validation/iterable-map-candidate-3-20261201/review-round-1/verdict.md>)

The compiler now follows admitted source superclasses to the verified
upstream iteration base when checking JVM transport. Source refinements
use the same base lookup. Object emission still selects the native
base only on its direct owner, which preserves the source subclass's
JVM superclass. The checked map call keeps its existing element,
result and absence checks before dispatching to the upstream interface.

The existing packaged range fixture keeps the two base-class calls
and adds three paths through subclass-typed receivers. The direct
override prints `child`, `91`. The direct call on an inheriting
subclass prints `override`, `90`. Passing the overriding subclass
directly through the typed helper prints `child`, `91`. All three
return an empty iterable without an iterator trace. The classfile
assertion counts each upstream map call and its reified result descriptor,
including multiple applications from the same function.

The packaged range and the standalone Character map, count and filter
cases all passed in a 30.239-second focused wrapper. Candidate 4 uses
manifest SHA-256
`f946fa6c70f3bbbf3c4a0edfba518f3aa7b494524685510f3da8b18c7c4e12b1`.
[Focused run](<E:/fenix-validation/iterable-map-candidate-4-20261201/evidence/focused.log>)

The final stock-tool replay repeated the three Character launches
and the expanded standalone Integer launch. Stock `javap` found
four Integer-receiver map call sites with the Character result
descriptor and one Character-receiver call site with the Integer
result descriptor. The source and inherited actuals produced the
same output as in the integrated case. All launches exited 0 with
empty stderr.

The four independent round 1 reproducers also compiled through the
public CLI and were packaged and run with stock JDK 25 on the three
pinned upstream JARs. The minimal Integer override printed `child`,
`91`. The Character direct override and named helper printed `31`,
`128578`, and the direct inherited Character call printed `30`,
`81`. None printed an iterator trace. Stock javac emitted the
unchecked-operation note for the generated source overrides.
[Stock application replay](<E:/fenix-validation/iterable-map-candidate-4-20261201/stock-map/commands.json>)
[Stock review reproducer replay](<E:/fenix-validation/iterable-map-candidate-4-20261201/stock-review-reproducers/commands.json>)

### Iterable map candidate 4 handoff

The frozen candidate differs from the round 1 candidate in the
lowerer, the shared CLI test and its range fixture. The 1,281-path
input manifest and three pinned JARs match the original checkout,
staged replica and before and after reports. Both unrelated untracked
draft specs retain their original SHA-256 values.

The clean wrapper passed all 691 fresh tests in 612.505808 seconds,
17.494192 seconds below budget and 0.010205 seconds above candidate 3.
The expanded case added 0.151 seconds while retaining all existing
witnesses. The candidate is ready for independent round 2 review.
[Timing and candidate manifest](development-feedback.md#map-candidate-4-clean-confirmation)

### Iterable map round 2 approval and closure

The independent reviewer approved candidate 4 on 2026-12-01 at
manifest SHA-256
`f946fa6c70f3bbbf3c4a0edfba518f3aa7b494524685510f3da8b18c7c4e12b1`.
The reviewer reran the four round 1 reproducers with stock JDK 25
and verified direct and named-helper calls on a grandchild, including
a cursor subclass crossing the checked Iterator boundary. The original
stock packages retained the expected output, lazy callback evaluation,
virtual dispatch and reified result descriptors.

The reviewer accepted the clean result of **691 passes in 612.505808
seconds** and closed the timing finding on the matched startup-cache
measurements, the fresh run and the comparison with the batch start.
The approved computation inputs matched the working tree and the
staged commit. Both untracked draft specs retained their recorded
hashes.
[Independent verdict](<E:/fenix-validation/iterable-map-candidate-4-20261201/review-round-2/verdict.md>)
[Approved timing and coverage](development-feedback.md#map-candidate-4-round-2-timing-approval)

## 2026-12-01 upstream Iterable fold

The [Character application](../../cli/src/test/resources/programs/upstream-character-fold/demo/run.ceylon)
uses the one-list upstream `fold(initial, accumulating)` on a typed
`{Character*}` helper. Its top-level function computes
`partial * 31 + letter.integer`. One package exits 0 for each of the
three launches. Zero arguments produce empty stdout, one empty argument
prints `1`, and `AB`, `BA`, `🙂` and an empty argument print `3042`,
`3072`, `128609` and `1` on separate lines.

The [range fixture](../../cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
passes a saved bound `Character(Character,Integer)` method through a
typed helper. The range and zero-length view print `1`, `2`, `3`,
`🙂` and `Z`. The subclass inherits a source `actual fold<Result>`.
The subclass-typed call and the typed helper call each print
`override`, `9` and `🙂`. The iterator tripwire stays silent. Named arguments
written with `accumulating` first print `receiver`, `accumulating`,
`initial`, `2` and `🙂`.

The upstream slot erases to `Iterable.fold(TypeDescriptor,Object,Callable):Object`.
The caller supplies the reified accumulator type and boxed seed. A native
Callable adapter unboxes the partial result first and the element second,
and boxes the next accumulator. The source refinement keeps its checked
method type parameter in the body and exposes the same erased slot.
Receiver transport follows the source superclass to its verified upstream
base. The lowerer captures the receiver and arguments once in written
order before assembling the upstream invocation in formal order.
The checked caller admits the Character/Integer and Integer/Character
element/accumulator pairings. A checker-valid Integer/Integer call receives
the upstream fold lowering diagnostic in the existing grouped refusals.

### Focused fold validation

The focused CLI run passed the packaged checksum and expanded range
cases, plus the neighboring Character map, count and filter cases.
The classfile assertions found the exact `invokeinterface` descriptor
and reified accumulator type at one Character and three Integer call
sites. Output assertions include the preserved range, count, filter
and map behavior.
[Focused wrapper](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/focused-final.log>)
[Focused JUnit XML](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/focused-cli.xml>)

### Stock JDK fold replay

The public CLI compiled both applications in the source-only replica.
Stock JDK 25 `javac` and `jar` compiled and packaged each once. Every
launch exited 0 with the fixture's exact output and empty stderr.
The Integer app's generic bridge produced the stock javac unchecked
operations note during compilation.

Stock `javap` confirmed the pinned `Iterable.fold` interface descriptor
and the `Iterable$impl` body, which initializes its partial result from
the boxed seed and calls `Callable.$call$(partial, element)`. The emitted
applications contain one Integer-accumulator and three Character-accumulator
interface calls. The adapters unbox their two parameters in the upstream
order and box their results. The Integer app exposes the erased override
slot, and both inherited calls reach it without an iterator trace.
[Commands and streams](<E:/fenix-validation/iterable-fold-candidate-1-20261201/stock-replay/commands.json>)
[Disassemblies](<E:/fenix-validation/iterable-fold-candidate-1-20261201/stock-replay>)

### Iterable fold candidate 1 handoff

The candidate is based on `ad027cd7`. The 1,284-path computation manifest
and three pinned JARs matched the source-only replica before and after
the clean run and the working tree after it. Both untracked draft specs
retain their original SHA-256 values.

The frozen clean wrapper passed all 692 tests in 619.250 seconds,
10.750 seconds below budget and 6.744 seconds above accepted M16.
The new case was below the median of nine packaging peers, and the
expanded range case added 0.298 seconds over M16. Independent review
can reuse the matching completion evidence.
[Clean validation and runtime growth review](development-feedback.md#2026-12-01-upstream-iterable-fold-candidate-1)
[Frozen inputs](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/expected-inputs.json>)

### Iterable fold round 1 approval and closure

The independent reviewer approved candidate 1 on 2026-12-01. The
reviewer replayed both packaged applications and separately exercised
both fold pairs with visible receiver and argument effects. A grandchild
of a Character iterable inherited the nearer source override. Direct,
typed-helper and reordered named calls reached that override, and the
iterator tripwire stayed silent.

Closure verified all 1,284 approved computation paths and the three
pinned JARs against the round 1 manifest, including the three added
inputs. Both draft specs retained their recorded hashes and remained
untracked. The 692 fresh passes and runtime growth review support
closure within the two admitted fold pairings.
[Independent verdict](<E:/fenix-validation/iterable-fold-candidate-1-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#fold-candidate-1-round-1-timing-approval)

## 2026-12-01 upstream Iterable map and fold composition

The [UTF-8 byte counter](../../cli/src/test/resources/programs/upstream-utf8-byte-length/demo/run.ceylon)
maps each argument's Characters to code points, maps the Integers to UTF-8
widths, and folds the widths from zero. The [range fixture](../../cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
marks Character whitespace with an underscore, passes the mapped view to
a separate `{Character*}` helper, and folds from `'!'` by retaining the
larger code point. It also folds two ranges through a `{Integer*}` helper
whose decimal accumulation distinguishes ascending and descending order.
The packaged witness prints `!`, `_`, `🙂`, `123` and `321` on separate
lines after the previous range output.

The lowerer derives the element and result carriers independently from
the checked receiver and invocation. The existing upstream Callable
adapters handle all four Character/Integer combinations in each slot.
Map still requires an exact unary callable, and fold requires the exact
seed type and an exact callable ordered as partial result then element.
The calls retain the result descriptor, upstream boxing and virtual
dispatch. Fold snapshots the receiver and arguments in written order
before assembling the formal argument list. The grouped refusals keep
the direct nonempty range case with a diagnostic about receiver
eligibility. Direct nonempty transport and general source generic
helpers are outside this milestone's supported boundary.

The focused CLI run passed the packaged range, Character map, Character
fold and UTF-8 byte count cases. The bytecode assertions check the linked
`Iterable` interface descriptors and the class token supplied to each
reified result descriptor. Existing cross-type tests, lazy repeated
traversal, source actuals and their inherited dispatch remain in those
fixtures. The UTF-8 case uses the existing public CLI/package helper and
shared stock Java tool worker. It builds one JAR and launches it twice.
[Focused wrapper](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/focused-final.log>)
[Focused JUnit XML](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/focused-cli.xml>)

### Stock JDK composition replay

The public CLI compiled the UTF-8 module and the isolated same-type
witness in a source-only replica. Stock JDK 25 `javac` and `jar`
packaged each application once. Stock Java launched the applications
against the three pinned upstream JARs. The UTF-8 application exited 0
with empty stderr in both launches, printing no lines for zero arguments
and `0`, `1`, `2`, `3`, `4`, `10` for an empty argument, `A`, `é`,
`€`, `🙂` and `Aé€🙂`. The same-type witness exited 0 with empty stderr
and printed `!`, `_`, `🙂` for an empty argument, `A B` and `🙂é`,
then `123` and `321` for the two ordered Integer folds.

Stock `javap` found two Integer-result map sites and one Integer-accumulator
fold site in the UTF-8 package. It found one Character-result map site and
one fold site of each accumulator type in the same-type witness. Both
packages use `invokeinterface` on the pinned
`Iterable.map(TypeDescriptor,Callable):Iterable` and
`Iterable.fold(TypeDescriptor,Object,Callable):Object` descriptors.
The adapters unbox the checked input carriers and box the checked result,
including both arguments to each same-type fold adapter.
[Stock replay commands and streams](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/stock-replay/commands.json>)
[Stock disassemblies](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/stock-replay>)

### Iterable map and fold composition candidate 1 handoff

Candidate 1 is based on `c5702dd3`. Its 1,286 computation inputs and
three pinned JARs match the SHA-256 manifest
`083cd0423edc985e96bd69c1c036c14e7fed9409c5b35e6fadf3a50f3168ba21`.
The source-only replica matched before and after the clean run. The two
untracked draft specs retained their recorded hashes in the working tree.

The frozen clean run passed all 693 tests in 618.132 seconds, 11.868
seconds below budget. The expanded range case took 0.357 seconds less
than in the accepted M17 run, and the new 3.802-second UTF-8 case was
1.069 seconds above the packaging peer median. The batch comparison's
range signal remains within the previously reviewed cumulative coverage
increase. The candidate is ready for independent review.
[Clean validation and runtime growth review](development-feedback.md#2026-12-01-upstream-iterable-map-and-fold-composition-candidate-1)
[Frozen inputs](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/expected-inputs.json>)

### Iterable map and fold composition round 1 approval and closure

The independent reviewer approved candidate 1 on 2026-12-01 at
manifest SHA-256
`083cd0423edc985e96bd69c1c036c14e7fed9409c5b35e6fadf3a50f3168ba21`.
The reviewer replayed the packages, checked the UTF-8 width boundaries
through U+10FFFF, and observed same-type lazy traversal, callback and
seed evaluation order, and dispatch to nearer source overrides.
The reviewer also checked that the public CLI refuses a direct
nonempty range fold and wider callback parameter types.

Closure matched the 1,286 computation inputs and three pinned JARs
against the approved manifest. The computation path inventory includes
the two added UTF-8 application files and has no deletions. The two
draft specs remain untracked and retain their recorded hashes.
[Independent verdict](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#map-and-fold-composition-candidate-1-round-1-timing-approval)

## 2026-12-01 nonempty upstream Iterable map and fold

The [squares application](../../cli/src/test/resources/programs/upstream-nonempty-map-fold/demo/run.ceylon)
maps each Integer range to a saved `{Integer+}` view. The report helper
reads the first square and folds the view from zero. The same source
handles ascending, descending and singleton ranges.

Lowering admits checked `Iterable<Element,Absent>` applications with
`Absent` equal to `Null` or `Nothing` for the upstream map and fold
calls. Map checks the same absent argument on the receiver and result,
and preserves the separate element descriptor of the result. The public
Iterable continues to dispatch to the upstream implementations. The
nonempty `first` read invokes the erased upstream getter and unboxes
the result using the checker-proven element type. Fold uses the existing
seed and callback checks and evaluates the receiver and arguments in
written order.

The focused `*CompileCommandTest.upstream*` run passed 18 tests.
The squares case checks the upstream `map`, `getFirst` and `fold`
interface calls and launches the public CLI package once. The compile
refusal checks that the frontend locates the attempted assignment of
an `{Integer*}` map result to `{Integer+}`. The existing packaged range
case maps a nonempty Character range to a saved `{Integer+}` and
passes it to a typed fold helper. It prints `294` and `90` for
`'c'..'a'` and `'Z'..'Z'`, followed by `6` for the direct
`(1..3).fold(0, sum)`. The possibly empty fixtures still exercise
empty input, callback laziness and source override dispatch.
[Focused JUnit XML](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence/focused-cli.xml>)

### Stock JDK nonempty Iterable replay

The public CLI compiled the exact squares module and a standalone
extraction of the nonempty range witness. Stock JDK 25 `javac` and
`jar` packaged them. Java launched each JAR with the three pinned
upstream JARs. The launches exited 0 with empty stderr. The squares
module printed `4`, `29`, `16`, `29`, `9` and `9` on separate
lines. The range witness printed `294`, `90` and `6` on separate lines.
The possibly empty map assignment exited 1 with a located frontend
error and produced no application.

Stock `javap` found `invokeinterface` calls to `Iterable.map`,
`Iterable.getFirst` and `Iterable.fold` in the squares package. The
range witness calls `Iterable.map` once and `Iterable.fold` twice.
The class load logs locate `Iterable`, `Iterable$impl`, `Span`,
`Integer` and `print_` in the pinned language JAR.
[Stock replay commands and streams](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/stock-replay/commands.json>)
[Disassemblies and class load logs](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/stock-replay>)

### Nonempty Iterable candidate 1 handoff

Candidate 1 is based on `7a9a7c74`. The 1,288 computation inputs and
three pinned upstream JARs match manifest SHA-256
`b356d2cf22430cab1009989a324c171429500ebaca5236725c99c1dd7020f8ef`.
The source-only replica matched the manifest before and after the
clean run. The working tree matched before and after the run. Both
untracked draft specs retained their recorded SHA-256 values.

The frozen clean run passed 694 tests in 546.908 seconds, 83.092
seconds below budget. The expanded range case took 0.466 seconds
less than M18. The new squares test took 3.270 seconds, 0.599
seconds above its packaging peer median. The range case's comparison
with batch start remains within the cumulative cost reviewed for M18.
Candidate 1 is ready for independent review.
[Clean validation and runtime growth review](development-feedback.md#2026-12-01-nonempty-upstream-iterable-candidate-1)
[Frozen inputs](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence/expected-inputs.json>)

### Nonempty Iterable round 1 approval and closure

The independent reviewer approved candidate 1 on 2026-12-01 at
manifest SHA-256
`b356d2cf22430cab1009989a324c171429500ebaca5236725c99c1dd7020f8ef`.
Both stock JDK launches passed with `-Xverify:all` and only
`java.base` available. A bound-mapper probe observed lazy traversal,
a single mapper invocation for `first`, argument evaluation in
written order for named `fold`, and fresh traversal after widening.
The source inheritance probe confirmed dispatch to nearer map and
fold overrides through direct and typed helper calls.

Closure matched the 1,288 computation inputs and three pinned JARs
against the approved manifest. The computation path inventory includes
the two squares module files and has no deletions. The two draft specs
retain their recorded hashes and remain untracked.
[Independent verdict](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#nonempty-iterable-candidate-1-round-1-timing-approval)

## 2026-12-01 generic first on upstream nonempty Iterable

The [module](../../cli/src/test/resources/programs/upstream-generic-first/demo/run.ceylon)
calls `beginning<Element>({Element+} items)` through an inferred generic
`relay` with an Integer range and applies `beginning<Character>` to a
lazy mapped Character range. The mapper prints the character when
`getFirst` consumes it.

Lowering recognizes the exact checked `Iterable<Element,Nothing>`
carrier when the open element is declared by a top-level helper with
a required parameter of that type. The JVM parameter is the public
Iterable and the element travels erased through the body. The caller
recovers the checked scalar from its upstream Ceylon box at a concrete
application. The body of `beginning` invokes
`ceylon.language.Iterable.getFirst()Ljava/lang/Object;`.
Both applications invoke that same physical helper.

The [range witnesses](../../cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
select the first Integer stream and the second Character stream from
two distinct nonempty inputs. The selected stream passes through a
generic return and local before another helper reads its first item.
The same package also passes a concrete Integer and Character across an
erased element parameter and result. The public CLI checks a located
frontend error for a possibly empty generic input and located backend
refusals for the open `map` and `fold` callbacks and a String application.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.upstreamNonemptyFirstUsesOneGenericBodyForIntegerAndCharacter' --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --offline --console=plain --max-workers=4
~~~

Both focused package cases passed on the frozen inputs. The generic
reference and callable test families also passed during implementation.
[Focused CLI results](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence/focused-cli.xml>)

### Stock JDK generic first replay

The public CLI compiled the exact `demo "1"` module and a standalone
extraction of the choice witness. Stock JDK 25 `javac` and `jar`
packaged the emitted Java. Both launches used the application JAR and
the three pinned runtime JARs, exited 0 and wrote empty stderr.
The canonical launch printed `4000000002`, `🙂` and `128578`.
The choice launcher printed `4000000010`, `128578`, `4000000012`
and `128578`, with each value on its own line.

Stock `javap` found one `invokeinterface` instruction to
`Iterable.getFirst` in the canonical package. Its containing method
has descriptor `(Lceylon/language/Iterable;)Ljava/lang/Object;`.
Two `invokestatic` instructions target that method. The canonical
package calls upstream `Iterable.map` once. The class-load logs record
the language JAR as the source of `Iterable`, `Iterable$impl`, `Span`,
`Integer`, `Character` and `print_`.

The possibly empty witness failed at the call on line 2. The CLI
exited 1 with empty stdout and left the requested output absent.
[Stock replay commands and streams](<E:/fenix-validation/generic-first-candidate-1-20261201/stock-replay/commands.json>)
[Disassemblies and class-load logs](<E:/fenix-validation/generic-first-candidate-1-20261201/stock-replay>)

### Generic first candidate 1 handoff

Candidate 1 is based on `018f6a66`. Its 1,290 computation inputs and
three pinned JARs match manifest SHA-256
`7d738bf1118674c0847531efbf080de68ffaea538fabc5ae602575172e062826`.
The source-only replica matched before and after the clean run. The same
inputs matched in the working tree at staging and after the run. Both
untracked draft specs retained their recorded hashes.

All 695 tests passed in 547.407 seconds, 82.593 seconds below budget.
The run took 0.499 seconds longer than M19. The expanded range case
took 0.165 seconds longer than M19 and remains within the cumulative
cost reviewed in M17 and M18. The 4.442-second canonical package was
1.716 seconds above its packaging peer median. The candidate is ready
for independent review.
[Clean validation and runtime growth review](development-feedback.md#2026-12-01-generic-first-candidate-1)
[Frozen inputs](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence/expected-inputs.json>)

### Generic first round 1 approval and closure

The independent reviewer approved candidate 1 on 2026-12-01 at
manifest SHA-256
`7d738bf1118674c0847531efbf080de68ffaea538fabc5ae602575172e062826`.
The reviewer reproduced the canonical output with JDK 25 using
`-Xverify:all` and `java.base`. Additional packages verified alternate
branch choices, lazy consumption of only the selected mapped view,
coexistence with source-reference generics, and independent
substitution of two element parameters. The reviewer confirmed
located errors for a possibly empty input and a function reference
to the direct-call helper.

Closure matched the 1,290 computation inputs and three pinned JARs
against the approved manifest. The computation path inventory adds
the two canonical module files and has no deletions. The two draft
specs retain their recorded hashes and remain untracked.
[Independent verdict](<E:/fenix-validation/generic-first-candidate-1-20261201/review-round-1/verdict.md>)
[Approved timing and coverage](development-feedback.md#generic-first-candidate-1-round-1-timing-approval)

## 2026-12-01 Bootstrap M21 reified Iterable calls

### Original call traces

The [range squares witness](../../cli/src/test/resources/programs/upstream-nonempty-map-fold/demo/run.ceylon)
provides a concrete call to each declaration. The checker resolves
`values.map(square)` in `squares` to upstream `Iterable.map<Result>`.
The applied receiver supplies `Element=Integer` and `Absent=Nothing`.
The checked method application supplies `Result=Integer`, so the
formal `collecting` has type `Integer(Integer)` and the result is
`{Integer+}`. The former `upstreamMapCall` reconstructed the callback
signature from the receiver and result, built an Integer descriptor
and spelled the JVM method name directly. The emitted interface call
was `Iterable.map(TypeDescriptor,Callable):Iterable`.

The checker resolves `values.fold(0, add)` in `report` to upstream
`Iterable.fold<Result>` on the same applied receiver. Its checked
formals are `initial: Integer` and
`accumulating: Integer(Integer,Integer)`. The former
`upstreamFoldCall` validated that shape independently, staged the
receiver and arguments, boxed the seed and built the Integer
descriptor. The emitted interface call was
`Iterable.fold(TypeDescriptor,Object,Callable):Object`, followed by
an Integer unbox. Both paths could use the checker's applied
reference, but the upstream archive preparation exposed only a
binary-name index. Its member slots were unavailable to lowering.

### Shared application and refinement lowering

`LanguageRuntime` now reads the upstream `Iterable.class` from the
same bytes it authenticates and stages. `ReifiedIterableMembers`
matches the checked canonical root declaration to the public virtual
slot by checking its erased descriptor against the classfile. The
supported convention has one method type parameter and required
parameters with erased value or exact fixed-arity Callable slots.
The checked result denotes the method type parameter or an Iterable
over it. The compiler reads formal types from the applied reference
and the reified type from its method type argument. The same callable
adapter, public boxes and erased-result conversion serve both
applications. Named expressions are staged after the receiver in
written order and loaded into the invocation in formal order.
The same binding supplies the entry points for source refinements;
ordinary interface dispatch selects the actual body at runtime.

The implementation deletes `upstreamMapCall`, `upstreamFoldCall`,
their dispatch branches and method-specific source refinement and
callback adapters, including `LinkedUpstreamMap.java` and
`LinkedUpstreamFold.java`. Open generic reified arguments remain
outside the supported Character/Integer transport.

- `IterableMapRuntimeProduct` is still used by `LanguageLibraryBuilder`
  to produce the source-built Iterable projection. `LinkedIterable`
  still links its checked `collect` body, which calls inherited
  `map`. `SingletonMapRuntimeProduct` and `EmptySequenceRuntimeProduct`
  still supply the source-built Singleton and Empty refinements.
  `SelectedSequenceRuntimeProduct` records the projected map slot
  for selected sequence and collect bodies. `IterableLoopsProduct`
  and `IterableCompanionProduct` verify and package this family's
  lazy mapped cursor and native forwarding calls.
- In the source-built scalar path, the `originalMap` branches still
  serve Entry stream and paired stream callers. The replacement
  body still invokes map with its checked symbolic callback result.
  `CheckedNestedIterableBody` lowers the map invocation in
  `flatMap`, and `CheckedMappedItemsBody` links the invocation
  in the mapped Map cursor. `MapItemsRuntimeProduct` and
  `KeyViewsRuntimeProduct` still serve mapped items and key view
  cursors in their respective source-built products.
- `IterableAccumulatorProduct` still emits and verifies Fold, Scan
  and Max for the source-built Iterable companion and native Array,
  String and Tuple forwards. `LinkedIterableAccumulators` still
  connects checked source-built callers to that product's verified
  boundary. Upstream applications use the reified virtual path.
  `CheckedAccumulatorSignature` is used by `CheckedStreamBody`
  when lowering the source-built accumulator implementation.

### Third method on the public CLI

The expanded squares package calls the upstream `Iterable.scan`
declaration with named `accumulating` and `initial` arguments, in
that written order. The result is checked as `{Integer+}` on a
possibly empty receiver. The public CLI compiles it with the fixed
candidate and three pinned upstream JARs. Stock JDK 25 `javac` and
`jar` build the package from the emitted Java. Stock `javap`
finds one `invokeinterface` to
`ceylon/language/Iterable.scan:(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;Lceylon/language/Callable;)Lceylon/language/Iterable;`.
The packaged test also checks the Integer TypeDescriptor at that
invocation.

The verified launch uses `--limit-modules java.base -Xverify:all`,
exits 0 and writes empty stderr. After the squares report, it prints
`10` for the empty input and `10`, `11`, `13`, `16` for the
nonempty input, one number per line. The unchanged M20 compiler
refuses this same named call at its generic named-call boundary.
[Stock JDK commands and streams](<E:/fenix-validation/reified-iterable-candidate-1-20261201/stock-replay/commands.json>)
[Disassembly](<E:/fenix-validation/reified-iterable-candidate-1-20261201/stock-replay/Program.javap.txt>)

The six focused CLI cases passed, covering lazy map iteration, empty
and nonempty fold, callback and seed evaluation, direct and inherited
source overrides, the nonempty type boundary and the third method.
[Focused JUnit results](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/focused-cli.xml>)

### Reified Iterable candidate 1 handoff

Candidate 1 is based on `6933d281`. Its 1,289 computation inputs and
three pinned JARs match manifest SHA-256
`4d19dc78f91db968b78548d3802ff3c84bc12d7487db4bf2c3342db79594806c`.
The source-only replica matched before and after the clean run. The
working tree matched after the run. Both draft specs retain their
recorded hashes and remain untracked.

The candidate passed all 695 tests in 568.698 seconds, 61.302 seconds
below budget. The clean wrapper grew 21.291 seconds against M20.
The matched timing replay measured a 0.129-second median wrapper
increase and a 0.063-second median improvement in the expanded
package. The replay preserved real applications and stock launch
coverage and supports run-to-run variation as the explanation for
the wrapper finding. Implementation and evidence are ready for
independent review.
[Clean result and timing investigation](development-feedback.md#2026-12-01-bootstrap-m21-reified-iterable-candidate-1)
[Frozen inputs](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/expected-inputs.json>)

### Reified Iterable round 1 corrections

#### Empty return from a source override

The first review found that an actual map returning `[]` emitted
eight extra classes for private sequence support. Stream selection
visits returns before source owners and JVM bases are registered.
Candidate 2 classifies the return using the checked actual method,
its receiver element and result types, and the authenticated root
slot. The resolved source owner and upstream base still govern
bridge emission. The expanded squares package checks that the
override returns an empty view and emits no private sequence
interface. The isolated review witness prints `25` and emits 13
classes with M20 and candidate 2. Candidate 1 emitted 21 classes.

#### Listed Entry map with the upstream runtime

The review also found that the new dispatcher intercepted the
private listed Entry projection. Candidate 2 takes the public
reified path after establishing the admitted checked element and
public receiver carrier. Other receivers reach the existing
lowering. An open generic nonempty receiver still receives the
located diagnostic. The new packaged listed Entry witness prints
`one` and `two` with the pinned runtime and stock JDK 25.

The stock replay also verifies the canonical `scan` invocation and
its empty and nonempty output on candidate 2. Bootstrap JAR signatures
on the source override produce the stock javac unchecked-operation
note. The test allows that exact diagnostic from the CLI or stock
compilation and requires clean stderr from the shipped program.
[Round 1 empty override reproduction](<E:/fenix-validation/reified-iterable-candidate-1-20261201/review-round-1/empty-map-override.txt>)
[Round 1 listed Entry reproduction](<E:/fenix-validation/reified-iterable-candidate-1-20261201/review-round-1/listed-entry-map.txt>)
[Candidate 2 stock JDK commands and streams](<E:/fenix-validation/reified-iterable-candidate-2-20261201/stock-replay/commands.json>)
[Candidate 2 scan disassembly](<E:/fenix-validation/reified-iterable-candidate-2-20261201/stock-replay/Program.javap.txt>)
[Candidate 2 focused regression results](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/focused-cli.xml>)

### Reified Iterable candidate 2 handoff

Candidate 2 is based on `6933d281`. Its 1,291 computation inputs and
three pinned JARs match manifest SHA-256
`306f5d103af060a8e73f55cf5d9d295f26508b6715b1e65c7f7ab78adfd1b88d`.
The source-only replica matched before and after the clean run. The
working tree matched after the run. Both draft specs retained the
recorded hashes.

The candidate passed all 696 tests in 552.095 seconds, 77.905 seconds
below budget. The wrapper took 4.688 seconds longer than accepted M20.
The expanded squares package added 0.159 seconds and the listed Entry
case finished within its peer median. The batch comparison's range
case remains within its previously reviewed cost. The compiler fixes,
stock JDK results and timing evidence are ready for independent review.
[Clean result and timing comparison](development-feedback.md#2026-12-01-bootstrap-m21-reified-iterable-candidate-2)
[Frozen inputs](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/expected-inputs.json>)

### Reified Iterable candidate 2 round 2 approval

The independent reviewer approved candidate 2 on 2026-12-01 at
manifest SHA-256
`306f5d103af060a8e73f55cf5d9d295f26508b6715b1e65c7f7ab78adfd1b88d`.
The reviewer replayed both round 1 regression witnesses through the public
CLI and stock JDK 25. The source override printed `25` and emitted
13 classes, and the listed Entry projection printed `one` and `two`.
The reviewer confirmed the canonical `scan` output and the reified
`Iterable.scan` interface invocation, and accepted the clean suite
and runtime-growth evidence for the frozen inputs.

[Independent stock JDK commands and streams](<E:/fenix-validation/reified-iterable-candidate-2-20261201/review-round-2/stock-replay/commands.json>)
[Independent class counts](<E:/fenix-validation/reified-iterable-candidate-2-20261201/review-round-2/stock-replay/class-counts.json>)
[Independent disassembly](<E:/fenix-validation/reified-iterable-candidate-2-20261201/review-round-2/stock-replay/Program.javap.txt>)
[Approved timing and coverage](development-feedback.md#reified-iterable-candidate-2-round-2-timing-approval)

### 2026-12-02 Bootstrap M21 closure

The user authorized closure of approved candidate 2. The working tree
and staged computation inputs matched the approved manifest's 1,291
file hashes, three pinned archives, three additions and two deletions.
The commit includes the approved compiler and test changes and the
milestone records. Both unrelated draft specs retain their recorded
hashes and remain untracked.

Closure uses the approved clean offline run of 696 tests in 552.095
seconds and the round 2 stock JDK 25 replay. The accepted sources,
build and fixtures match the staged inputs byte for byte.
[Approved clean run and growth comparison](development-feedback.md#2026-12-01-bootstrap-m21-reified-iterable-candidate-2)
[Working tree verification](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/closure-working.json>)
[Staged input verification](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/closure-staged.json>)

## 2026-12-02 bootstrap M22 packaged nullable Iterable calls

### Path before migration

At M21 closure (`d5393e2`), the standalone compiler scanned all application units before lowering the two-parameter projection helper. A positional Singleton argument enabled its public signature. The scan collected source classes supplied to the same parameter, iterator refinements, and immutable callbacks whose reads it could account for at those call sites. Removing the Singleton caller could therefore change the JVM signature of the helper and the lowering of its body.

Both runtime paths expose a public `Iterable.map(TypeDescriptor, Callable): Iterable` JVM slot. M21 resolves a checked member or refinement against the authenticated upstream classfile and gets callback types and the descriptor argument from the applied declaration. The Fenix-built runtime uses an eager Singleton override with a covariant bridge and a lazy default whose cursor calls the callback on pull. Its optional Integer crosses the erased unary Callable boundary as a runtime Integer or Java null. The cursor signals exhaustion separately with Finished.

### Remaining runtime products and lowering dependencies

| Family | Concrete caller or behavior | Retirement prerequisite |
| --- | --- | --- |
| `IterableMapRuntimeProduct`, `SingletonMapRuntimeProduct`, `EmptySequenceRuntimeProduct` | Runtime construction emits the lazy mapped iterable and cursor, the eager Singleton override from `SingletonRuntimeProduct`, and the Empty override returning its receiver. | Compile the checked comprehension and refinements, including captured callback, element/absence descriptors and covariant bridge. |
| `SelectedSequenceRuntimeProduct`, `IterableLoopsProduct`, `IterableCompanionProduct` | The collect default maps then materializes. Runtime construction authenticates the mapped classes and supplies native Array, String and Tuple forwards. | Compile the dependent checked bodies and derive the owner bindings and companion forwards. |
| `LinkedIterable`, `LinkedIterator` | In source-library mode, `Consumer.projectLazy`, `Consumer.pullLazy` and `LazyInput.transformed` pass and return the public interfaces. `LazyInput.iterator` returns the separately compiled `NullableCursor`. | Share declaration-based carrier, refinement and class binding with the source-library emitter, including nullable elements and private stream boundaries. |
| `LinkedSingleton`, `LinkedCallable`, `CallableRuntimeProduct` | `Consumer.projectOptional` dispatches to the covariant eager override. The fixed-unary producer and consumer transport captured callbacks using the public Callable and AbstractCallable classes. | Derive constructor, method, closure and descriptor bindings for both the standalone and source-library calling conventions. |
| `LinkedIterableAccumulators`, `IterableAccumulatorProduct` | `AccumulatorCalls` and the ordinary accumulators package exercise source-built fold/scan, native receivers and nullable accumulators. | Generalize seed and result transport, accumulator callback boxing and native forwards. |
| `CheckedNestedIterableBody`, `CheckedMappedItemsBody`, `MapItemsRuntimeProduct`, `KeyViewsRuntimeProduct` | Flat-map and collection view bodies contain their own nested calls to map. Listed Entry and paired projections also use private stream lowering. | Compile nested collection bodies and their callback shapes while preserving the distinct listed representation. |

Within `ScalarLowering`, the remaining `linkedMapCallback` caller is `linkedSingletonMap`, which must preserve the eager override's covariant Singleton return. `LinkedSingleton.projection` also supplies the expected callback type for the source-built inherited `collect` path. Retiring these uses requires applying the declaration-based binding to concrete covariant results and to the checked collect implementation. The private listed Entry and paired projections continue to use their existing stream representation.

### Compiler changes

The compiler resolves a checked reified Iterable member against the
public methods of the selected authenticated runtime classfile. Both
the Fenix-built and upstream runtime use this lookup and the same
checked argument ordering and descriptor lowering. The upstream
generic override bridge remains active. The Fenix-built runtime uses
its fixed unary Callable boundary, including the nullable Integer
input, and the checked public Iterable result. Direct Singleton calls
still use their concrete covariant result and the eager refinement.

The standalone nullable Iterable and Iterator representations derive
from checked declaration or refinement types. The source Iterator
uses the public virtual `next` slot and converts only the Integer
payload at the boxing boundary while retaining null and Finished.
The compiler no longer scans the call graph, Singleton arguments or
callback reads to choose a helper's function signature.

The existing mixed eager and lazy test continues to verify that both
calls load the same captured callback. The source-only program is
compiled in a separate public CLI invocation and verified by a stock
JDK 25 launch. Its helper takes public Iterable and Callable and invokes
`ceylon.language.Iterable.map` with `INVOKEINTERFACE`. Its source cursor
produces null before Finished, and the launch prints two zero counts
before first pull, followed by `null element`, `99`, `1`, `true` and
`1`. A bound iterator reference still receives a direct-call diagnostic.
Independent source-library callers now resolve map against the same
classfile-backed member binding.

### Candidate 1 Float transport regression

The first full run exposed an overbroad declaration rule in
`boxed.ceylon` on the complete Float runtime. The method
`{Integer?*} widen({Integer?+} input) => input;` takes a supported
private listed stream, but candidate 1 classified the return as
public because its result type was possibly empty and nullable.
The CLI reported a carrier mismatch at line 6 and a traversal
diagnostic at line 18. The Float and Byte cases sharing that fixture
exposed the same error. Candidate 2 selects the projected convention
from a checked nullable Iterable input and an eligible nullable
Callable formal. A checked public producer can supply the receiver
through its declaration. Once a local or parameter has an assigned
JVM binding, member lowering uses that carrier. The private widening
and identity helpers retain their existing transport.

A separately compiled application passes a nullable private listed
stream to a public helper through a lazy adapter. Each public
iterator wraps a fresh private cursor, forwards null and Finished
distinctly, and boxes the present integer payload. The launch
verifies the private relay's output `0` and `8`, a zero callback
count until pull, the mapped outputs `99` and `8`, and a final count
of two. The source-only application has exactly one call to its
projection helper, supplies the source-defined iterable and also
pulls a non-null result directly from the source cursor class.


### Listed producer and cursor transport

Independent round 2 found a previously supported source producer whose
`iterator()` returned a private listed cursor. M21 compiled it and
the stock JDK printed `0` and `8`. Candidate 3 rejected both its
cursor return and traversal. Candidate 4 uses the same lazy cursor
adapter at a checked Iterable refinement return and opens the
public Integer or nullable Integer iterator in the existing runtime
loop lowering. The separate boundary fixture retains both this
source producer and the private listed relay. Both now print `0` and
`8` before the projected helper's laziness, null and Finished checks.
[Stock JDK output and disassembly](<E:/fenix-validation/bootstrap-m22-candidate-4-20261202/evidence>)

### Preserving both JVM interfaces on source producers

Round 3 confirmed a second M21 private path. Passing the listed
producer to a legacy private Iterable parameter had accepted
that source object and printed `0` and `8`. Candidate 4 dropped
the object's private interface, so the same call failed carrier
checking. Candidate 5 emits both implemented interfaces when both
are present in the compilation. The original source object crosses
the private formal without a wrapper. Its distinctly named private
iterator slot delegates to its public iterator and adapts the cursor.
Runtime-only mapped values and private listed values use the same
boundary conversion in the opposite directions.

The boundary fixture now forwards the producer through an argument,
local, member and return before private traversal. It then maps a
private listed stream, pulls it on the public side and traverses the
same mapped view through a private helper. Both paths preserve null
and Finished, and reopening the mapped view increases the callback
count from two to four. The stock disassembly shows the source
producer implementing both public and private Iterable interfaces.
[Stock JDK output and dual-interface disassembly](<E:/fenix-validation/bootstrap-m22-candidate-5-20261202/evidence/stock>)

The final candidate also applies the carrier conversion to
expression-bodied method returns and defers private slot lookup
until its protocol is registered. The independent cursor-only
replay compiles without a private Iterable and prints `41`, `-1`
and `true`. The round 3 producer-helper replay also passes.
[Independent exact stock replays](<E:/fenix-validation/bootstrap-m22-candidate-5-20261202/review-round-4>)
[Final candidate stock CLI and JVM probes](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence>)

### Candidate 6 implementation handoff

The sibling-free replica matched before and after the clean
run at manifest SHA-256
`ffadff71986fd7b16141258e0e38f8f9619575a0e0b3dc2d9d8266bfe67d6c60`.
All 696 offline tests passed in 624.375 seconds. The stock run
verifies the one-caller source-only helper, and the classfile
assertion identifies its public Iterable and Callable parameters
and the reified `Iterable.map` interface call. The private
boundary program verifies the reciprocal ABI paths. The matched
M21 and candidate 6 focused replays pass with no increase in
the expanded mixed integration case.
[Clean result and timing investigation](development-feedback.md#candidate-6-clean-run-and-growth-review)
[Frozen candidate](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/expected-inputs.json>)

### Preserving selected private members on dual receivers

Round 5 found that the public Iterable member guard intercepted
a selected private inherited property. M21 compiled the review
case and printed `2` and `1`. Candidate 6 refused the property
access. The correction lets any selected private member reach
ordinary checked lowering when its source receiver has that
private interface. Public direct map and iterator calls still
use their linked declarations. A bound private reference
requests its private slot during selection, and a bound source
iterator uses the private refinement binding. The diagnostics
for bound map and iterator references apply to a formal whose
declared representation is public.

Matched stock JDK 25 launches agree with M21 on inherited
size, empty, first, last and count. The separately compiled
boundary witness also exercises both legacy bound references
on its source producer. Each prints `0` and `8`.
[Round 5 reproduction](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/review-round-5>)
[Inherited and bound member probes](<E:/fenix-validation/bootstrap-m22-candidate-7-20261202/evidence>)
[Final candidate stock CLI output](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence>)

### Candidate 8 implementation handoff

The sibling-free replica and working tree matched the final
manifest SHA-256
`6578bdf81827254253068e1f0e6817805843b0e18532d3afa0a19953157c49f4`.
All 696 clean offline tests passed in 617.487 seconds, 12.513
seconds below budget. The focused case and stock replay preserve
the default properties, bound references, private round trips
and one-caller public `Iterable.map` bytecode witness. Compared
with candidate 6, the clean wrapper used 6.888 fewer seconds
and the expanded case used 1.353 fewer seconds. The implementation
is ready for independent final review.
[Clean result and timing comparison](development-feedback.md#candidate-8-clean-run-and-growth-review)
[Frozen candidate](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/expected-inputs.json>)

### Candidate 8 independent approval

On 2026-12-02 independent review approved candidate 8 after replaying the source-only and private compatibility witnesses and checking the final classfile, suite and timing evidence. The coordinator recomputed the workspace manifest at handoff. Its 1,292 computation paths and three pinned JARs match the pre-run and post-run SHA-256 `6578bdf81827254253068e1f0e6817805843b0e18532d3afa0a19953157c49f4`. All 696 tests passed in 617.487 seconds. The reviewer closed the growth finding. The candidate is available in the working tree.
[Matched workspace manifest](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/workspace-handoff.json>) · [Timed completion and growth review](development-feedback.md#candidate-8-clean-run-and-growth-review)

### 2026-12-02 Bootstrap M22 closure

The user authorized closure and commit of approved candidate 8.
The workspace and staged implementation matched all 1,292 file
hashes, three pinned JARs, two additions and one deletion in the
reviewed manifest. Both draft specs retained their recorded
hashes and remain untracked.

Closure uses the approved clean offline run of 696 tests in
617.487 seconds and the stock JDK 25 review. The clean replica
validated the sibling-free build, and the final review accepted
the runtime growth evidence.
[Approved clean run and growth comparison](development-feedback.md#candidate-8-clean-run-and-growth-review)
[Independent approval](#candidate-8-independent-approval)
[Workspace verification](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/closure-working.json>)
[Staged input verification](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/closure-staged.json>)

## 2026-12-02 Bootstrap M23 checked map implementations

### Checked lowering and JVM bindings

The producer selection goes through `CheckedProducerSyntax.from`,
which also supplies the private producer lowering in
`ScalarLowering.comprehension`. The public cursor path in
`CheckedPredicateBody` checks the generator element and the yielded
type separately. It lowers the checked receiver, iterator acquisition,
pull, Finished lookup and terminal expression with the existing
public runtime binding operations. Callback calls resolve the checked
parameter declaration, so nested calls retain their operand and
evaluation order. The JVM emitter uses the resulting expressions
inside the existing reified mapped view and cursor layout. It
constructs each cursor only when requested and latches exhaustion
when the source produces canonical Finished.

The same expression lowering handles the Singleton and Empty
specifiers. Singleton reads its checked captured element, dispatches
the bound Callable and constructs the checked generic owner with
the passed result descriptor. The class declaration provides the
covariant bridge when it implements the public Iterable. The
`--singleton-map` product exposes the standalone method before
that interface is present. Empty's checked Iterable supertype has
Nothing as element, so its public slot adapts its own receiver to
the erased Iterable result.

The registered companion keeps the authenticated receiver-explicit
entry and its existing native forwarding checks. The map method
and the receiver-explicit body are emitted together, so companion
publication no longer relocates map Java text by searching for
a method header. Sequence and loop products retain their mapped
class marker and existing absence forwarding. The float nonempty
profiles route the receiver's absence descriptor through the mapped
view. All three specifiers are resolved within their source unit's
own checked declaration graph.

`IterableMapRuntimeProduct` retains the public interface layout,
artifact inventory and separation between runtime profiles.
`SingletonMapRuntimeProduct` retains its bindings record and
generic ABI verification. Both builders still authenticate the
published archive. Empty's other checked members continue through
`EmptySequenceRuntimeProduct`.

### Focused runtime and source evidence

The existing packaged map case passed with the separate source-only
caller, eager Singleton, lazy mapped cursor, throwing callbacks,
Empty, registered native forwards and the checked body fixture.
The independently checked Pipeline uses the same callback declarations
in two methods. Changing `second(first(item))` to `second(item)`
changes the stock JVM trace and output from 42 to 40. The cursors
are ready before the first callback. A separate probe renames the
formal callbacks to `source` and `exhausted`, exercising aliases
for names used by the JVM transport, and produces the same trace.

The direct `--singleton-map`, `--iterable-map`, `--string`,
`--float-stream-extrema` and `--complete-float-owner` builds
passed authentication. The iterable-map, string and complete-float
archives also match the earlier archives byte for byte. The original
library sources, pinned metadata and JVM classfile fingerprints
are retained.
[Focused packaged map result](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/focused-mixed-map.xml>)
[Checked source and stock trace](<E:/fenix-validation/bootstrap-m23-body-probe-20261202>)
[Callback naming probe](<E:/fenix-validation/bootstrap-m23-collision-probe-20261202>)
[Runtime build and archive comparison](<E:/fenix-validation/bootstrap-m23-build-probes-20261202/archive-comparison.json>)

### Candidate 1 implementation handoff

The sibling-free clean run passed all 696 tests in 572.971 seconds,
57.029 seconds below budget. The frozen manifest matches the
replica before and after the run and the workspace after it.
Both prior clean runs had longer wrapper times. The matched range
and packaged squares replay found no incremental cost from M23.
The candidate is ready for independent review.
[Clean and focused timing evidence](development-feedback.md#2026-12-02-bootstrap-m23-checked-map-bodies)
[Candidate input manifest](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/expected-inputs.json>)

### M23 independent approval

Independent review approved candidate 1 in round 1 on 2026-12-02. The workspace and the frozen replica before and after the clean run matched SHA-256 `0e3e5ed4d9e3beb8ee23e91d86de1d4c4abf4afece719566ddb4f6fcc95fa032` over the manifest of 1,295 computation paths and three pinned JARs. The reviewer verified checked-body execution, runtime-profile authentication, registered native forwarding and all 696 fresh tests. A matched range and squares replay resolved the inherited timing signal.
[Workspace manifest](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/workspace-handoff.json>) · [Timed completion](development-feedback.md#2026-12-02-bootstrap-m23-checked-map-bodies)

## 2026-12-02 Bootstrap M23 closure

Closed Bootstrap M23 after independent round 1 approved candidate 1
and the user authorized closure. The closure inventory matched the
reviewed computation snapshot on base `088a5871` with 1,295 paths
and three pinned JARs. The manifest SHA-256 is
`0e3e5ed4d9e3beb8ee23e91d86de1d4c4abf4afece719566ddb4f6fcc95fa032`.
The sibling-free clean suite passed all 696 tests in 572.971 seconds,
57.029 seconds below budget. The matched range replay resolved the
timing signal without changing coverage.
[Independent approval](#m23-independent-approval) · [Validation and timing](development-feedback.md#2026-12-02-bootstrap-m23-checked-map-bodies) · [Closure workspace manifest](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/closure-workspace.json>) · [Staged manifest](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/closure-staged.json>)


## 2026-12-02 Bootstrap M24 baseline dependency and witness inventory

This inventory uses the committed tree at `6fa6c4d6`, the M23 closure. All 78 production `*Product.java` and 46 production `Linked*.java` files are in the [JVM backend package](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/). Each appears once in the nine groups below. This is source inspection. The last execution evidence for this tree is [the M23 clean run and timing review](development-feedback.md#2026-12-02-bootstrap-m23-checked-map-bodies), which reports 696 passing tests in 572.971 seconds. No M24 candidate was run for this inventory.

### Production dependencies

The counts below are distinct inventoried Java types directly named by each baseline source, including signatures, constants and static imports. They show which callers must be examined when removing helpers. A reference to a constant or nested type does not imply execution of a product body.

| Production source | Product types referenced | Linked types referenced | Dependency |
| --- | ---: | ---: | --- |
| LanguageLibraryBuilder | 70 | 1 | Builds/stages each selected runtime and publishes its archive |
| LanguageRuntime | 69 | 6 | Loads and authenticates runtime entries and available bindings |
| ScalarLowering | 26 | 46 | Resolves checked application declarations and their argument/result carriers |
| SourceLibrarySymbols | 9 | 42 | Transports checked signatures across independently compiled libraries |
| JavaEmitter | 7 | 16 | Emits representation conversions, classes, callbacks and calls |
| LanguageSelectionReport | 17 | 0 | Attributes staged output to the selection |
| NativeSourceInventory | 12 | 0 | Declares pinned native source inputs |
| NativeNumbers | 8 | 0 | Selects numeric native bodies and their call boundaries |
| SourceLibraryCompiler | 0 | 6 | Builds separately compiled interfaces and their ABI |

To reproduce the inventory and inspect the individual production callers, run the following in PowerShell at the repo root. The final search identifies `IntegerFormatRuntimeProduct.emit` as a production client of the checked Iterable follow emitter. Change the name to inspect another class.

~~~powershell
$baseline = '6fa6c4d6'
$production = git ls-tree -r --name-only $baseline | Where-Object { $_ -match '/src/main/java/' }
($production | Where-Object { $_ -match '/[^/]*Product\.java$' }).Count
($production | Where-Object { $_ -match '/Linked[^/]*\.java$' }).Count
git grep -n -w IterableFollowRuntimeProduct $baseline -- ':(glob)**/src/main/java/**/*.java'
~~~

[CompileCommandTest](../../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java) launches the public compiler and packaged programs, invokes classfile checks and compiles the Java observers named below. The source-built fixtures are in [language-slice](../../cli/src/test/resources/programs/language-slice/). The [upstream program fixtures](../../cli/src/test/resources/programs/) run against a separately supplied runtime. The [builder tests](../../jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/LanguageLibraryBuilderTest.java) also cover allocation conflicts, companion routes and publication failures. Test names and observers below identify where each behavior is established.

#### Public callables, iteration and map refinements

**Runtime construction and verification** — `CallableRuntimeProduct`, `SingletonRuntimeProduct`, `SingletonMapRuntimeProduct`, `IterableMapRuntimeProduct`, `EmptySequenceRuntimeProduct`, `EmptyOrSingletonRuntimeProduct`, `EveryPairRuntimeProduct`, `TupleRuntimeProduct`, `CallableSequenceProduct`.

**Linked calls and carriers** — `LinkedCallable`, `LinkedIterable`, `LinkedIterator`, `LinkedRuntimeIteration`, `LinkedSingleton`, `LinkedEmptySequence`, `LinkedEmptyOrSingleton`, `LinkedPairs`, `LinkedTuple`, `LinkedArgumentSequences`.

These products build the public Callable, Iterable, Iterator, Singleton, Empty and Tuple surfaces. SourceLibraryCompiler and SourceLibrarySymbols publish separately compiled signatures. ScalarLowering and JavaEmitter adapt captured callbacks, boxing, result bridges, leading reified arguments and fixed/variadic slots. ReifiedIterableMembers authenticates the virtual map/fold/scan descriptor. The standalone Singleton profile publishes map before it implements Iterable.

The independently compiled Callable, EveryPair, Empty, Tuple and optional Singleton cases in CompileCommandTest check capture, null as data, terminal Finished identity and cross-artifact ownership. invokesOriginalMapsAcrossIndependentLibraries checks eager/lazy dispatch and public bytecode. PipelineObserver and CheckedPipelineFixture observe 42 versus 40 after changing the checked specifier. The upstream range, UTF-8 byte length, nonempty-map-fold and listed-entry programs exercise the upstream/private calling boundaries.

#### Iterable defaults, views and native forwards

**Runtime construction and verification** — `IterableLoopsProduct`, `IterableAccumulatorProduct`, `IterableViewProduct`, `IterablePredicateProduct`, `IterableNestedProduct`, `IterableTableProduct`, `IterableEnumerationProduct`, `IterableMaterializationProduct`, `IterableCompanionProduct`, `IterableFollowRuntimeProduct`, `PrimitiveIterableRuntimeProduct`.

**Linked calls and carriers** — `LinkedIterableLoops`, `LinkedIterableAccumulators`, `LinkedIterableViews`, `LinkedIterablePredicates`, `LinkedIterableNested`, `LinkedIterableTables`, `LinkedIterableMaterialization`, `LinkedIterableCardinality`.

The defaults share receiver-explicit companion bodies, checked source allocation and native array/string forwards. CheckedPredicateBody, CheckedNestedIterableBody, CheckedIterableTableBody and NativeIterableViews consume these definitions. ScalarLowering and SourceLibrarySymbols use recognizers for concrete receiver and argument carriers. JavaEmitter also consumes callback shapes. Retiring a companion requires preserving virtual overrides, lazy cursor state and descriptor forwarding at both public entries.

The registered language-slice application and its Java observers use concrete and interface receivers. The packaged upstream excerpt, predicate count/filter, Character map and Character fold cases observe code-point order, effects, laziness or seed/result as appropriate. WrapperIterableObserver and IterableCollectObserver exercise materialization in the separate selected runtime. A successful upstream run covers an upstream implementation, while a registered run exercises the Fenix-built owner.

#### Maps, entries and list membership

**Runtime construction and verification** — `InternalMapRuntimeProduct`, `KeyViewsRuntimeProduct`, `MapItemsRuntimeProduct`, `SummaryRuntimeProduct`, `EntryTupleMetamodelProduct`, `CorrespondenceCompanionProduct`, `ListPrefixRuntimeProduct`, `SearchableListRuntimeProduct`, `SearchableListRangesProduct`.

**Linked calls and carriers** — `LinkedMapRuntime`, `LinkedKeyViews`, `LinkedMapItems`, `LinkedSummary`, `LinkedCorrespondenceCompanion`, `LinkedSearchableList`.

InternalMap and Summary depend on map/entry carriers and native iterators. MapItemsSources and CheckedMappedItemsBody supply nested item bodies and list helpers. EntryTupleMetamodelProduct also supplies boxing/type information to other families. SearchableList ranges, correspondence and List prefixes depend on the receiver, reified key/item types and authenticated classfile slots. ScalarLowering and SourceLibrarySymbols consume the surviving shapes.

The packaged ballot tally, lookup, frequency-map and histogram examples exercise upstream key lookup, fallback, typed entries and order. The registered combined program, TextListObserver, verifyGeneratedMapContracts and verifyRegisteredTypeMetamodel exercise the Fenix-built map/list routes and bridges. The upstream map programs alone give no evidence of how the registered bodies were generated.

#### Array storage, sequences and ranges

**Runtime construction and verification** — `PrimitiveArrayRuntimeProduct`, `SelectedArrayRuntimeProduct`, `SelectedSequenceRuntimeProduct`, `SelectedScalarRuntimeProduct`, `SelectedSpanRuntimeProduct`, `PublicRangeProduct`.

**Linked calls and carriers** — `LinkedArraySequenceSlices`, `LinkedPublicRanges`, `LinkedRuntimeMeasures`.

The builder stages pinned primitive/native arrays and selected source methods. LanguageSelectionReport and LanguageRuntime verify the selected artifact. VariadicSequenceSlices and RegisteredMeasureTraversal depend on checked sequence and integer measure behavior. ScalarLowering, SourceLibraryCompiler and SourceLibrarySymbols consume the bounded public sequence ABI alongside private listed sequences.

NullableArrayObserver, PrimitiveArrayObserver, ArraySequenceSliceObserver and SequenceSpanObserver check storage and slicing in the mixed artifact. The packaged upstream-range case traverses public ranges and checks terminal and private traversal boundaries. Source repeatability, element reification and real dispatch matter when replacing the selected profiles.

#### String, Character, Category and formatting text

**Runtime construction and verification** — `CategoryRuntimeProduct`, `CharacterRuntimeProduct`, `StringRuntimeProduct`, `StringBuilderRuntimeProduct`.

**Linked calls and carriers** — `LinkedCharacter`, `LinkedString`, `LinkedStringBuilder`, `LinkedFormatText`.

The String and Character native counterparts require checked interfaces and public scalar boxing. CategoryRuntimeProduct contributes both interface defaults and native call evidence. NominalModelBindings consumes Character constants, and UpstreamFrequencies uses LinkedString. The Float formatter also consumes text/builder operations through ScalarLowering and SourceLibrarySymbols.

linksNativeStringToSelectedCategoryAndRelocatedCallers exercises Category callbacks, separate Java observation and the selected artifact. linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols and invokesLinkedNativeStringThroughCheckedCalls exercise boxed Character and String slots. Float formatter/builder observers cover the text path used by formatting.

#### Checked static calls, integer and numeric protocols

**Runtime construction and verification** — `CheckedEmissionRuntimeProduct`, `CheckedNumericRuntimeProduct`, `CheckedOrderingRuntimeProduct`, `AdditiveRuntimeProduct`, `BinaryRuntimeProduct`, `NumberRuntimeProduct`, `ByteRuntimeProduct`, `IntegerCompleteRuntimeProduct`, `IntegerParserRuntimeProduct`, `IntegerFormatRuntimeProduct`, `MixedFloatRuntimeProduct`.

**Linked calls and carriers** — `LinkedNumericProtocols`.

CheckedRuntimeAllocation reserves emitted owners. CheckedStaticBindings authenticates checked top-level targets and generic signatures. CheckedOrderingRuntimeProduct.Slot is imported by unrelated collection bodies, native forwarding checks and allocation code. NativeNumbers, LanguageLibraryBuilder, JavaEmitter and ScalarLowering consume these numeric families. Splitting the shared slot representation alone leaves the implementations and specialized call branches in place.

CheckedEmissionObserver, CheckedOrderingObserver, CheckedNumericObserver, CompleteIntegerObserver and IntegerParserObserver inspect or execute the mixed runtime. Independent Additive, Binary, Byte and Number tests exercise defaults, bridges and private/public carrier boundaries. The mixed integer parser case checks the offending Unicode input and formatting output. MixedFloatObserver exercises the co-selected complete Float owner.

#### Float arithmetic, collections and parser/formatter

**Runtime construction and verification** — `FloatAggregateRuntimeProduct`, `FloatArrayRuntimeProduct`, `FloatCompleteRuntimeProduct`, `FloatDirectRuntimeProduct`, `FloatExtremaRuntimeProduct`, `FloatFormatHelpersRuntimeProduct`, `FloatIndexedRuntimeProduct`, `FloatNativeAggregateRuntimeProduct`, `FloatNativeExtremaRuntimeProduct`, `FloatPairRuntimeProduct`, `FloatParseRuntimeProduct`, `FloatParserRuntimeProduct`, `FloatProtocolRuntimeProduct`.

**Linked calls and carriers** — `LinkedFloatAbsence`, `LinkedFloatAggregates`, `LinkedFloatArray`, `LinkedFloatCallables`, `LinkedFloatFormat`, `LinkedFloatIndex`, `LinkedFloatParseResult`, `LinkedFloatStreams`.

NativeNumbers, LanguageLibraryBuilder and LanguageRuntime stage and authenticate the native owner and Ceylon-derived functions. ScalarLowering, JavaEmitter and SourceLibrarySymbols handle doubles, boxed Float, Float|Absent, source iterable/iterator, fixed callables and array transport. Aggregate/extrema products distinguish the checked traversal body from the native static forward and its primitive calling convention.

transportsFloatThroughIndependentlyCompiledSingletonConsumers exercises the complete profile, independently compiled producers/consumers and the stock JVM. Its verifyFloat* helpers inspect array access, NaN/extrema/aggregate routes, parse result, descriptor and callable slots. The formatter upstream observer exercises caller-source compatibility with a different runtime. Evidence of a general numeric ABI would also require an independently selected application of the same calling convention.

#### Descriptors, registration and metamodel

**Runtime construction and verification** — `BinaryDescriptorProduct`, `RuntimeModelProduct`, `NominalDescriptorProduct`, `NominalRuntimeProduct`, `TypeMetamodelProduct`, `TypeParameterMapsProduct`, `DeclarationContainersProduct`, `OpenNominalProduct`, `AppliedClassProduct`, `AppliedInterfaceProduct`.

**Linked calls and carriers** — `LinkedTypeParameterMaps`, `LinkedDeclarationContainers`, `LinkedOpenNominal`, `LinkedAppliedClass`, `LinkedAppliedInterface`.

LanguageLibraryBuilder, LanguageRuntime and NativeSourceInventory establish artifact ownership and registered native sources. AppliedInterfaceSources and MapItemsSources also use the declaration container surface. The linked recognizers in ScalarLowering and SourceLibrarySymbols require registered declarations, open/applied model types and argument maps. Descriptor ownership and defining-loader identity survive independent class loading.

RegisteredLanguageObserver, RegisteredModelObserver and TypeMetamodelObserver run against the registered archive or expanded form. The tests exercise type literals, selected open/applied declarations, registration failures and changed/missing entries. NominalRuntimeObserver checks the separate descriptor profile. These observations establish selected runtime/model behavior, with no claim of arbitrary reflective or metamodel support.

#### JVM runtime objects, exceptions, environment and serialization

**Runtime construction and verification** — `RuntimeObjectProduct`, `NativeThrowableProduct`, `OperatingSystemRuntimeProduct`, `SerializationHelpersRuntimeProduct`, `ContextualRuntimeProduct`.

**Linked calls and carriers** — `LinkedNativeThrowables`.

LanguageLibraryBuilder stages native objects and throwable counterparts. NativeSourceInventory, ContextualBodyEmitter, NativeNumbers and ScalarLowering have specific dependencies. Replacing construction or member calls must preserve original JVM storage and exception identity, Java-backed resources and authenticated relocation.

RuntimeObjectsObserver checks live JVM environment and object storage. OperatingSystemObserver, ContextualObserver and SerializationHelpersObserver check the selected interfaces, resources and Java-backed collections. The resource protocols and typed catches run with explicit owners and check cleanup and throwable identity.


### Shared capabilities and retirement evidence

1. **Resolve a checked declaration to a JVM call.** The checker already supplies the refined declaration, receiver type, substituted parameters and result. `ReifiedIterableMembers.resolve` derives a descriptor for the public virtual call and looks it up in the authenticated interface. It currently requires one unconstrained method type parameter and a callback returning it. `CheckedStaticBindings` already verifies independently checked top-level calls against binding records and generic signatures. Generalizing these paths to other arities, default bridges, value accessors, primitive/boxed carrier choices and companion entries would remove repeated member-name switches. Apply the same decision to application lowering and independent source-library export/import. A third, independently named method plus classfile and execution evidence establishes that a convention works beyond the incumbent names.
2. **Compile checked bodies and their state.** `CheckedProducerSyntax`, `CheckedPredicateBody` and `CheckedStreamBody` already lower parts of projections, predicates and loops. Products still select particular methods, result kinds, cursor types and native routes. Compile iteration, captured locals, predicates, early return, narrowing, nested producers and virtual callbacks from source syntax. Exercise an independently checked body variation with observable effects, along with empty/nonempty inputs, null elements, short-circuiting and eager overrides. The M23 Pipeline witness establishes source sensitivity for the checked map expression. An independently changed fold, searchable-list operation or Float parser still needs its own evidence.
3. **Construct and verify each selected artifact from shared facts.** Distinguish the typed method body, public interface, covariant bridge, receiver-explicit entry and native source forwarding. Register the emitted slots/owners and source attribution once per selected artifact. Independently validate bytecode, original pins and registered loader ownership where a wrong owner could produce the same output. `IterableMapRuntimeProduct` and `SingletonMapRuntimeProduct` still have concrete archive and binding clients after M23. Removing these names alone gives no new body coverage. Standalone and expanded profiles can publish different methods on the same nominal owner.
4. **Preserve native behavior while generalizing the caller.** A verified Java counterpart can remain the implementation of a native declaration. Select its slot from declaration identity and actual classfile data. Test against the Fenix-built artifact and against upstream only when both support the call. For signed/unsigned scalars, nullable boxing, Throwable identity and defining-loader identity, retain a cross-artifact witness for the distinction that actually matters.

A promising first cut is the shared Iterable default/loop/callback convention. Six methods in `IterableLoopsProduct` already feed checked syntax to `CheckedStreamBody.lowerDefault`. The builder still supplies method-specific result/descriptor selection, and `LinkedIterableLoops` reads a closed method list and authenticates its named slots. A replacement needs the source-selected JVM result and callback calling convention, checked/default and receiver-explicit entry points, and the original native forwards. The existing packaged predicate-count and mapped-override cases can exercise callback order and virtual dispatch. A separately named or independently varied body provides the missing proof of generality. This is a dependency observation, with the full inventory available for other retirement choices.

### M24 CLI witness ledger

The CLI harness no longer invokes a retired builder profile.
Historical linked programs that require Fenix-owned bindings consume a copy of the archive built by
`LanguageLibraryBuilder.build(Path)`. That archive owns native `className`
and its metadata. Other former profile owners and the generated
registered launcher are absent from this archive. The packaged stream
fixtures use all three authenticated upstream JARs as explicit runtime
and Java dependencies. The mixed witnesses run their classfile and source
provenance checks against application files and the actual runtime archive,
without reading the retired selected-build receipt. Their runtime oracles,
package or class ownership checks, and separately compiled source and Java inputs remain in
[CompileCommandTest](../../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java).

The following rows describe the expected results and the candidate
capabilities each witness depends on. They are source inspection at
handoff. A missing capability in this table does not establish a
first failing assertion. An early compilation or linkage failure can
leave the later assertions in the same row unexecuted.

| CLI test or compound witness | Preserved execution oracle | Candidate dependency to investigate for a failure |
| --- | --- | --- |
| `invokesOriginalExtremaWithSeparateJavaConsumer` | `smallest`, `largest`, with right-hand override, observed comparison order, original thrown instance and owner checked by the Java consumer | Public Comparable/Comparison and original extrema functions |
| `linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders` | The 15-line language-slice output, unlinked `finished / true / 8`, and the same Finished instance across separately loaded programs | Linked Finished and `finished_`, embedded scalar owners, authenticated native className |
| `linksBoxedFloatWithoutDuplicatingItsRuntimeOwner` | `boxed.out` in normal and registered execution, Float nominal type and native numeric equality in BoxedFloatObserver | Public boxed Float and reified descriptors, independent of embedded Byte and registered launch |
| `transportsFloatThroughIndependentlyCompiledSingletonConsumers` | `float-singleton` output files for boxing, aggregates, extrema, direct and checked Float calls, callable and stream capture, reified absence, Array, formatter, StringBuilder, Float parser and parse result, native aggregate and extrema. FloatSingletonObserver and FloatWitness retain payload, descriptor, failure and Finished checks | Independent producer and consumer ABI for Float, Singleton, Iterator and Callable, public array and number bindings, native formatter/parser/builder and registered launch |
| `transportsByteThroughIndependentlyCompiledSingletonConsumers` | `boxed.out`, `byte.out` and `numeric.out` through classes, packaged runtime and the Java observer, plus bounded numeric protocol dispatch and executable Float replay combinations | Public Byte and Float with checked number protocols, Singleton/callable ABI and registered launch |
| `linksOriginalAdditiveDefaultsAcrossIndependentArtifacts` | Java-verified default dispatch, side-effect order and the matching result from an overridden producer across artifacts | Original Summable and Invertible defaults, common numeric/bridge ABI |
| `linksOriginalBinaryDefaultsAcrossIndependentArtifacts` | Java-verified default and explicit shifts and bridge behavior, including the native Byte result | Original Binary declaration defaults and independent native Byte bridge |
| `linksOriginalByteOwnerAndPreservesPrivateScalarCarriers` | `boxed.out` and `boxed-byte/edges.out` in linked and embedded forms, plus native Byte verification across all 256 carriers | External Byte owner alongside private scalar carriers, and registered launch |
| `linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses` | `boxed.out`, with external Integer className boxing and embedded Float/Byte provenance while private array/stream carriers stay application-owned | Public Integer plus embedded Float and Byte split, authenticated className |
| `linksBoxedComparisonAcrossProcessesAndApplicationLoaders` | Comparison oracle plus six true lines and sorted 1, 2, 3. Separately loaded apps share the runtime comparison instance | Public Comparison cases, Comparable resolution, ordering call and callback bridges |
| `linksCheckedComparableAcrossProcessesAndApplicationLoaders` | Checked extrema and comparable output with shared comparison owners, refinement and defining-loader assertions | Public checked Comparable defaults and original ordering calls |
| `linkedAssertedRankingRunsInClassesAndJars` | The `ordering/asserted-ranking.txt` oracle under both linked and embedded launch | Public ordering comparisons with semantically embedded assertions |
| `linkedComparisonBatchExitRunsInClassesAndJars` | Portable comparison output plus `comparison/linked-batch-exit.txt` in linked class directories, ordinary JARs and executable JARs | Comparison reversal and className on linked Comparison cases |
| `streamProjectionFixedTupleAndChainRunInClassesAndJars`, `sequenceViewsRangesAndJoinsRunInClassesAndJars`, `collectionCompositionBatchExitRunsInClassesAndJars` | The exact fixture traces for batch exit, fixed tuple, chaining, views, ranges, joining and collection composition in embedded and upstream-linked launches | Private producer and sequence lowering within an application using the complete upstream archive |
| `lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars`, `lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars`, `lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars` | Exact callback, null, failure and unwind traces and original Iterable/Entry source positions in embedded and linked outputs | Private lazy map callbacks, checked Entry construction and source mapping in programs with upstream dependencies |
| `sequenceTupleAndCallArgumentsRunInClassesAndExecutableJars`, `pairedStreamBatchExitRunsInClassesAndExecutableJars`, `entryRecordStageExitRunsInClassesAndExecutableJars`, `originalEntryProducersRunInClassesAndExecutableJars` | Direct call arguments, sequence and tuple cleanup, paired stream pull/callback order and original checked Entry/source mappings under classes and executable JARs | Private producer lowering, original source positions and correct upstream Integer/Finished ownership in a packaged application |
| `orderedBooleanAssertionsCutOffEffectsAndKeepTheOriginalError`, `mixedAssertionReportsEachFailureAndSkipsTheRemainingConditions` | Failed assertions report the exact conditions, stop later side effects and preserve original error and source claims | Explicit boxed Integer/Finished linkage where the witness needs those owners, plus ordinary assertion lowering |
| `typedOverflowCatchRunsWithEmbeddedAndLinkedOwners`, `exactAssertionErrorCatchRunsWithEmbeddedAndLinkedOwners` | Located overflow catch and ordered cleanup, plus exact `message / true / done` for the asserted throwable with linked and embedded owners | Public throwable identity and ABI when controls are linked |
| `originalNothingGetterRunsInEmbeddedClassesAndOrderingLinkedJar` | `ok / cleanup / false` in embedded classes and linked JAR | Checked Nothing getter, public ordering hookup and matching throwable owners |
| `resourceProtocolsKeepThrowableIdentityWithEmbeddedAndExplicitOwners`, `r3ResourceWitnessRunsInFiveFormsWithVerifiedOwners` | Exact protocol traces with side-effect order, suppressed failures and throwable identity across class and JAR launches | Original resource types and throwable ABI with explicit runtime ownership |
| `linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava` | Language-slice JVM leaves output and JvmLeafObserver `true / true` | Original selected JVM leaves, native forwarding and authenticated owners in independently compiled Java |
| `linksSelectedContextualAndRunsRelocatedJavaObserver` | `contextual`, with relocated Java consumer, nested context and resource behavior | Original checked Contextual body and runtime types |
| `linksNativeStringToSelectedCategoryAndRelocatedCallers` | CategoryObserver boolean trace for `containsEvery` and `containsAny`; NullableArrayObserver, PrimitiveArrayObserver, IterableCollectObserver, ArraySequenceSliceObserver, SequenceSpanObserver and BooleanStreamObserver verify null/data storage, live arrays, collection and sequence/slice traversal; WrapperIterableObserver and OperatingSystemObserver check wrapper and live environment; CheckedOrderingObserver, CheckedNumericObserver, MixedFloatObserver, CompleteIntegerObserver and IntegerParserObserver check native owners and checked operations. Integer parser output includes `128`, the exact unexpected-character message for 😀, and numeric format boundaries | Public String/Category bindings, native scalar and array carriers, checked Iterable/Sequence methods, environment objects, checked/static ordering and numeric bindings and relocated caller ABI |
| Same Category test, separate serialization JAR | SerializationHelpersObserver checks reference helpers, checked emission, native helpers, generic interfaces, annotation protocols and metadata, including original relocated owners | Serialization reference lifecycle, native/checked owners and shared interface/annotation metadata |
| `linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors` | `invalid / null` and NominalRuntimeObserver `nominal`, with case, native iterator and descriptor identity | Public Boolean cases, nominal descriptors and native iterator interface/helpers |
| `linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols` | Unicode code point 128512 and other exact scalar output, plus CharacterObserver `128512 null finished finished` | Public Character boxing, Iterator dispatch and generic Ordinal/Enumerable protocols |
| `sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable` | Empty size, null, canonical identity and stable Finished across outputs, independent Java and mixed source callers | Public Empty/Sequential, native Callable, Iterator and cross-artifact identity |
| `linksNativeOneElementTupleAcrossIndependentLibraries` | One-element and optional Tuple observers, covariant source consumers, null/empty/Finished identity and single operand evaluations | Reified Tuple, Sequence and `emptyOrSingleton` public carriers |
| `linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences` | Original Singleton box identity, null/bounds/Empty, independent cursors and mixed public/private sequence output | Checked Singleton body, original interface refinements, source boundary and private sequence coexistence |
| `retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts` | Original box and nullable nominal descriptor, null then Finished, eager branch evaluation and private sequence trace | Reified union descriptor and original Singleton/public cursor ABI |
| `invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries` | `42 through native Callable`, shared capture cells, isolated factories, original failure identity and forwarding | Public Callable fixed unary ABI and independent closure/callback linkage |
| `invokesLinkedNativeStringThroughCheckedCalls` | Exact Unicode construction, index/overflow and pad effect order. StringObserver checks native String, List, Character, Singleton and canonical traversal | Native String constructor/checked members and public iterable-to-text ABI |
| `invokesOriginalEveryPairAcrossIndependentLibraries` | Java observer verifies binary descriptors, pull order, null as data and thrown-object identity, plus three true lines from the packaged application | Original everyPair implementation, binary Callable and iterable adapters |
| `invokesOriginalMapsAcrossIndependentLibraries` | Exact original eager/lazy fixture trace, owner and slot checks, callback identity and boxing observed by SingletonMapObserver | Independent source ABI, eager Singleton and virtual Iterable dispatch, original absence descriptors |
| Same map test, `verifyPackagedListPrefix` | `combined.out` from normal and registered JAR/directory launches. TextListObserver, RegisteredLanguageObserver and RegisteredModelObserver retain native text, List prefix, paired pull order and model/loader observations | Registered launch, source-backed List prefix and bound methods, common map/callback carriers, registration storage and defining owners |
| Same map test, `verifyRegisteredTypeMetamodel` | Exact Nothing, type/metamodel, maps/entries, nullable and virtual-slot traces under registered JAR and expanded runtime. TypeMetamodelObserver verifies registered original Nothing and checked slots | Registered launch and descriptor/model ABI across independently compiled declaration/map/iterable libraries |
| `linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment` | Environment-specific JVM values on application launches and RuntimeObjectsObserver `linked` | Original runtime singleton storage and current environment access through authenticated owners |
| `linksIndependentIteratorLibrariesAndJavaProducer` | `42 / null / finished / finished` with producer, application, separately compiled consumer and native Java observer | Public Iterator, element descriptors and original Finished owner |
| `topLevelFirstAccessAcrossFilesAndDefiningLoaders`, `ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership` | Exact per-loader initialization/failure traces and original identity across racing or recursive accesses | Existing first-access runtime with explicit Finished, boxed Integer or throwable ownership when the probe requires them |

#### Independent candidate witness execution

- `checkedPipelinePreservesNestedAndDirectCallbackTraces` was replayed
  with stock JDK 25 `javac` and a JVM using `-Xverify:all` and the three
  pinned upstream JARs. It printed `cursors ready`, `first 20`,
  `second 21`, `42`, `second 20`, `40`. The Java observer checks
  the loaded Iterable owner and repeated exhaustion.
- `checkedOriginalMapBodyRunsBesideUpstreamRefinements` was replayed
  with the same JDK and artifacts. The checker verified the pinned
  Iterable source and the candidate body compiler emitted its original
  map comprehension. The Java observer checked delayed null boxing,
  callback count, independent cursors and sticky exhaustion. It
  independently verified Singleton's eager override and Empty's
  canonical result through the real upstream classes. The owner
  checks distinguish generated application helper classes from
  upstream Iterable, Singleton, Empty and Finished owners.
- These two replays compiled the candidate `JavaEmitter.java`,
  `ScalarIr.java`, and `UpstreamIteration.java` into a temporary directory
  against the available compiler/typechecker dependencies, then generated
  and compiled the Java fixture classes. They do not establish that the
  whole candidate distribution compiles.
- The first candidate CLI feedback run passed these two checked-body
  observers and `nativeClassNameArchiveLinksThroughPublicCliWithVerifiedOwner`.
  The className witness proved the pinned native source digest, recorded a
  classfile call to `className_`, and loaded the implementation from the
  separately built native archive. It printed `ceylon.language.null_`.
- That same run reached application lowering in
  `upstreamMapUsesTheOriginalDefaultForSourceReceivers` and
  `upstreamMapKeepsPublicAndPrivateStreamBoundaries`. Both failed during
  conversion from a private source iterable carrier to the external
  `ceylon.language.Iterable` carrier. Their expected nullable source-only
  trace, virtual map invocation and private/public boundary trace
  therefore remain unobserved on those inputs.
- Follow-up focused JUnit runs used the staged first candidate compiler
  and separately recompiled CLI tests. The 13-case run took 58.548 s
  and passed the independent source/owner witnesses, ordered and mixed
  assertion effects, typed overflow and exact assertion catches, the
  Nothing getter, five-form resource execution, and ordinary object first
  access. After correcting the expected Throwable constructor and
  defining-loader differences with the pinned upstream artifact, the
  resource protocol and top-level first-access witnesses also passed
  in the 16.563 s three-case run. The third, negative archive witness
  reached the binary-collision probe. The supplied upstream class bytes
  carried Ceylon metadata and were refused before collision checking.
  The revised collision fixture declares the same binary name in an
  ordinary dependency class to reach the intended check. The single-case
  replay passed in 4.803 s, including the archive mutations, collision
  diagnostic and unsupported className arguments.

### M24 JVM tuple and sequence witnesses

The [tuple](../../jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/TupleCompilerTest.java)
and [sequence](../../jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/SequenceCompilerTest.java)
probes obtain the emitted size, empty query, terminal measure, span and
append slots by inspecting the classfiles through Java reflection. The
tuple conversion probe matches the emitted method to its checked
`Sequence.ceylon:84` source location and verifies that the interface method
has a default body. A slot lookup fails with its expected owner and
operation when the signature is absent or ambiguous. The Ceylon inputs,
observable traces, identity assertions, and source-mapping assertions
remain in the suite.

Stock JDK 25 `javac` compiled all JVM test Java sources with the candidate
archives from `cli/build/parser/lib` and the provisioned JUnit dependencies.
A focused direct JUnit Launcher run on those artifacts used the following
12 method selectors. It took 16.180 s, exited 1, and ran every selected
test with zero skips. Each failed at its Ceylon compilation assertion.
Their expected runtime and reflection oracles were therefore unexecuted.

| Test | Expected runtime or provenance witness | First Ceylon operation to lose coverage |
| --- | --- | --- |
| `TupleCompilerTest#tupleSplitUsesOriginalPairOrderAndPreservesPhysicalHalves` | Physical prefix/suffix identities and original split order, including overflow before publication | `xs.slice(cut)` in the wide and exact tuple helpers |
| `TupleCompilerTest#openTupleMeasureDispatchesAtAndAcrossThePrefixBoundary` | Original boundary dispatch, size and measure order, terminal failure identity | Bracket measurement and direct `xs.measure` |
| `TupleCompilerTest#openTupleSpansDispatchToTheTerminalAndReverseAfterCrossing` | Original virtual span arguments, reversal after crossing, precise identities and no extra terminal demand | Inclusive bracket span, direct span and directional slices |
| `TupleCompilerTest#tupleReversalUsesOriginalViewAndDefersTerminalReads` | Identity on reversal restoration and delayed terminal demand and failure | Fixed-tuple `reversed` |
| `TupleCompilerTest#fixedTupleSpreadRetainsPhysicalSequenceAndNativeFailureTiming` | Retained physical tail, exact construction/open/pull sequence and original failures | Range terminal slicing, callable masks and tuple operations around spread |
| `TupleCompilerTest#nativeTupleAppendCopiesOrDelegatesThroughTheCheckedSlot` | Defensively copied or shared prefix as appropriate, ordered terminal append or copying, null and Finished identity, size-bound failures | Fixed and widened tuple `append` |
| `TupleCompilerTest#tupleConversionUsesCheckedOwnerAndNativeCopyRules` | Checked Sequence and ArraySequence source mappings, zero-copy native backing where permitted, ordered pulls and failure on empty conversion | Sequence `reversed`, `tuple()` and `rest` in the mixed input |
| `TupleCompilerTest#closedTupleMeasurePreservesNativeWraparoundAndTerminalEffects` | Native Tuple source mapping, wraparound, copy and empty identity, ordered terminal measure and thrown-object identity | Closed bracket measurement and direct `measure` |
| `TupleCompilerTest#closedTupleDirectionalSpansPreserveTypedSuffixAndGuardOrder` | Precise directional suffix/prefix types, canonical empties and guarded terminal reads | Closed directional bracket or method forms |
| `TupleCompilerTest#closedTupleInclusiveSpansPreserveNativeCopyAndFailureOrder` | Native inclusive span source mapping, fresh backing and original size-check/failure ordering | Closed inclusive bracket and direct span |
| `SequenceCompilerTest#joinedSplitPreservesSeamAndRedispatchesThroughTheOriginalDefault` | Original delegated split, shared seam halves and left-only size demand with failure propagation | Split returning a tuple and the joined append producing its receiver |
| `SequenceCompilerTest#sequencePairsPreservePositionsAndOwnersThroughHelpers` | Retained pair positions, nullable owner identity and left-to-right argument effects | Checked split/pair helpers mixed with original sequence operations |

### M24 candidate 1 regression index

The sibling-free clean run of `5f68b58c7900641586c8671e931768afa85e5921`
completed all three test tasks. The wrapper exited 1 in 329.527 seconds.
The [regression index](<E:/fenix-validation/bootstrap-m24-candidate-1-20261202/evidence/regression-index.md>)
groups all 155 failed cases by capability and gives the observed diagnostic,
baseline behavior or fixture oracle, and a Gradle selector for each.
The [case and class comparison](<E:/fenix-validation/bootstrap-m24-candidate-1-20261202/evidence/regression-index.json>)
contains exact test IDs, complete failure text, and the SHA-256 of every
input XML. The [comparison script](<E:/fenix-validation/bootstrap-m24-candidate-1-20261202/evidence/compare-regressions.py>)
used the archived M23 and frozen M24 reports without supplemental XML.
[Wrapper timing and command](<E:/fenix-validation/bootstrap-m24-candidate-1-20261202/evidence/completion.json>)

| Project | M23 cases | M24 cases | Passed | Failed | Skipped |
| --- | ---: | ---: | ---: | ---: | ---: |
| CLI | 115 | 120 | 73 | 47 | 0 |
| JVM | 407 | 408 | 300 | 108 | 0 |
| Typechecker | 174 | 174 | 174 | 0 | 0 |
| Total | 696 | 702 | 547 | 155 | 0 |

All three absent M23 IDs match the frozen source diff. The two
`LanguageLibraryBuilderTest` cases `rejectsUnverifiedComparisonRuntimeBeforeEmission`
and `rejectsUnverifiedOrderingRuntimeBeforeEmission` tested malformed archives
and class collisions for retired packaging profiles. The native-archive
replacement `rejectsModifiedNativeBindingsBeforeEmission` passed, including
modified, missing, extra and duplicate entries and a dependency collision.
The real comparison and ordering program witnesses remain executable tests.
The CLI renamed `rejectsBoxedSliceChangesCollisionsAndUnsupportedArguments`
to `rejectsUpstreamArchiveChangesCollisionsAndUnsupportedArguments`.
The renamed case reached its Ceylon argument checks after the mutation and
collision probes. It failed when a batch application compiled where the
fixture expected a located rejection. There are no unaccounted absent IDs.

Of the 155 failures, 152 retain exact M23 IDs. The other three are the
renamed archive guard and the split source-only and private/public map
reproducers. The public native `className`, checked Pipeline 42/40 and
checked original Iterable.map witnesses all passed. Both split map
applications stopped in lowering at qualified member expressions, leaving
their packaged execution and class-origin assertions unreached.

### M24 candidate 2 comparison

The clean run at `f7b3eafc46bd4df9b00bda0ce4b701c3d8c783a9` exited 1
in 321.038 seconds. All 702 cases ran with 553 passes, 149 failures, and
zero skips. CLI had 46 failures, JVM had 103, and typechecker retained all
174 baseline IDs with no failures. The same two profile authentication
cases are absent, with a passing native archive replacement. The renamed
upstream archive guard now passes. No case is unaccounted for.

Nine cases recovered compared with candidate 1. Three previously passing
cases failed. The packaged upstream ballot tally reached a carrier
conversion error passing `Sequential<String>` to a checked helper.
The grouped generic and recursive-protocol rejection tests did not
produce a located diagnostic for their `noop` and `increasingKey` import
probes, respectively.

The [candidate 2 regression index](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/regression-index.md>)
and [case and class comparison](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/regression-index.json>)
record the selectors, exact JUnit report identities, and changed outcomes.
[Wrapper timing and command](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/completion.json>)

### M24 frozen candidate and retired tooling

Candidate `5f68b58c` removes the 78 Product and 46 Linked production files present at `6fa6c4d6`. No original language-library Ceylon source changed. The builder retains one native archive and the application linker accepts the pinned upstream distribution as explicit local input. The M23 builder accepted the following historical profiles. Each flag and the registered launcher are retired tooling. The behavioral losses from their former implementations are tracked independently in the witness ledger.

- `--additive-protocols`, `--binary-protocol`, `--boxed-byte`, `--boxed-comparison`, `--boxed-float`, `--boxed-integer`, `--boxed-ordering`, `--byte-singleton`.
- `--character`, `--complete-float-owner`, `--empty-or-singleton`, `--empty-sequence`, `--every-pair`, `--fixed-unary-callable`, `--float-aggregates`, `--float-array`.
- `--float-array-operations`, `--float-direct`, `--float-format`, `--float-format-helpers`, `--float-indexed`, `--float-native-aggregates`, `--float-native-extrema`, `--float-pair-extrema`.
- `--float-parse`, `--float-parse-result`, `--float-parser-inputs`, `--float-protocols`, `--float-singleton`, `--float-stream-extrema`, `--iterable-map`, `--iterator`.
- `--jvm-leaves`, `--list-prefix`, `--module-descriptors`, `--nominal-descriptors`, `--number-protocols`, `--one-element-tuple`, `--optional-singleton`, `--runtime-objects`.
- `--selected-contextual`, `--selected-jvm-leaves`, `--selected-string-contains-every`, `--singleton`, `--singleton-map`, `--string`, `--string-builder`.

The final focused run exercised upstream public Iterable dispatch, the checked projection fixture and native className. A separate verified JVM launch against the upstream JAR printed `ceylon.language.null_`. The no-runtime probe rejected className at line 1, column 27, exited 1 and published no file. Stock JDK 25 numeric probes produced identical 14-line traces with embedded and authenticated upstream scalar owners, including bound subtraction, both Byte.set arities and the checked Float predicate bodies. The independently emitted Iterable.map body was exercised through a test-side compiler fixture. The production library builder does not publish that body or the Singleton and Empty refinements.

### Candidate 1 independent review and direct sequence reproducer

The reviewer rebuilt all JVM backend Java sources from `5f68b58c` with stock JDK 25. On the packaged upstream fixture, disassembly showed two virtual `Iterable.map` calls and calls to `getFirst`, `fold` and `scan`. The verified launch printed `4/29/16/29/9/9/10/10/11/13/16/25` on separate lines. Class-load tracing located `Iterable$impl` in the pinned upstream JAR. The checked map fixture emitted calls to `Iterator.next` and `Callable.$call$` and used the authentic Finished sentinel. Separately, disassembly and class-loading verified that the native className call ran the Fenix-built archive. The independently built map fixture does not establish a publicly exported Fenix-built Iterable, Singleton or Empty implementation.

The reviewer requested changes. The compiler still generated Java implementing native Array.sequence by cloning an array. It also injected a private parameter and recognized individual AST sites for the ordinary Iterable.sequence body. A public CLI program compiled and ran the first through the generated clone. The direct original Iterable default instead reached javac with a missing generated method on a private producer.

Save this input as `sequence.ceylon` and compile with the public CLI and no explicit language runtime. The M23 compiler produced an executable that printed `1` and `2` under `java -Xverify:all --limit-modules java.base`. Candidate 1 exited 3 in generated javac and did not publish the output. This is a proposed regression in ordinary Iterable body compilation and receiver dispatch. The existing `SequenceCompilerTest` compound programs retain the same success expectation.

~~~ceylon
shared void run() {
    value primary = {1, 2}.sequence();
    for (item in primary) { print(item); }
}
~~~

### M24 candidate 3 regression index

The sibling-free clean run of `1c37cdaeecf564539dc5675af6e73800cde7c7b7`
executed all 702 cases, with 554 passes, 148 failures, and zero skips.
The wrapper exited 1 in 316.173 seconds. The upstream ballot tally
passed after the shared carrier fix and was the sole changed test outcome
since candidate 2. Run individual selectors below from the repository
root with JDK 25 and the pinned upstream archives provisioned. Baseline
source line numbers refer to the files at `6fa6c4d6`.

[Wrapper timing and command](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence/completion.json>) · [Exact case IDs, diagnostics and XML hashes](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence/regression-index.json>) · [Comparison script](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence/compare-regressions.py>)

The baseline is the M23 closure at `6fa6c4d6`. The candidate is 1c37cdae.
Failure diagnostics below are the first reported message or located Ceylon diagnostic. The JSON comparison keeps full report paths, hashes,
case IDs and JUnit failure text. A method selector includes all of its parameter variations.
For display-name-only cases where the report has no method frame, the selector reruns the class.

| Project | Baseline cases | Candidate cases | Passed | Failed or errored | Skipped | Evidence |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| cli | 115 | 120 | 75 | 45 | 0 | Complete |
| jvm | 407 | 408 | 305 | 103 | 0 | Complete |
| typechecker | 174 | 174 | 174 | 0 | 0 | Complete |

#### Status changes since the prior candidate

| Case | Prior | Candidate |
| --- | --- | --- |
| `cli CompileCommandTest#upstreamBallotTallyPassesFrequencyMapBetweenCheckedHelpers()` | `failure` | `passed` |

All 148 failing method selectors match declarations at the frozen candidate revision.

#### Failed or skipped cases by capability

**Comparison and ordering dispatch (1 case)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#linksCheckedComparableAcrossProcessesAndApplicationLoaders()` | 33 test.ceylon 35 18 — ==&gt; expected: &lt;false&gt; but was: &lt;true&gt; (CompileCommandTest.java:3867) | Checked extrema and comparable output with shared comparison owners, refinement and defining-loader assertions. Baseline source line 3779. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksCheckedComparableAcrossProcessesAndApplicationLoaders' --offline --console=plain --max-workers=4` |

**Independent library signatures and authenticated owner calls (13 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries()` | fixed-unary-callable/producer/Producer.ceylon:1:26: error: Source library types require admitted source references, String or String? | `42 through native Callable`, shared capture cells, isolated factories, original failure identity and forwarding. Baseline source line 7360. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#invokesOriginalEveryPairAcrossIndependentLibraries()` | every-pair/producer/Producer.ceylon:2:51: error: Source library types require admitted source references, String or String? | Java observer verifies binary descriptors, pull order, null as data and thrown-object identity, plus three true lines from the packaged application. Baseline source line 7566. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.invokesOriginalEveryPairAcrossIndependentLibraries' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#invokesOriginalExtremaWithSeparateJavaConsumer()` | ExtremaConsumer.java:1: error: cannot find symbol | `smallest`, `largest`, with right-hand override, observed comparison order, original thrown instance and owner checked by the Java consumer. Baseline source line 1211. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.invokesOriginalExtremaWithSeparateJavaConsumer' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#invokesOriginalMapsAcrossIndependentLibraries()` | singleton-map/producer/Producer.ceylon:1:23: error: Source library types require admitted source references, String or String? | Exact original eager/lazy fixture trace, owner and slot checks, callback identity and boxing observed by SingletonMapObserver. Baseline source line 7651. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava()` | test.ceylon:5:40: error: identityHash requires an explicit language runtime JAR | Language-slice JVM leaves output and JvmLeafObserver `true / true`. Baseline source line 4806. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksBoxedComparisonAcrossProcessesAndApplicationLoaders()` | test.ceylon:67:24: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Comparison oracle plus six true lines and sorted 1, 2, 3. Separately loaded apps share the runtime comparison instance. Baseline source line 3683. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksBoxedComparisonAcrossProcessesAndApplicationLoaders' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols()` | character/producer/Producer.ceylon:1:1: error: Source library types require admitted source references, String or String? | Unicode code point 128512 and other exact scalar output, plus CharacterObserver `128512 null finished finished`. Baseline source line 6765. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksIndependentIteratorLibrariesAndJavaProducer()` | sources/producer/Exhausted.ceylon:1:1: error: Source library types require admitted source references, String or String? | `42 / null / finished / finished` with producer, application, separately compiled consumer and native Java observer. Baseline source line 8946. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksNativeOneElementTupleAcrossIndependentLibraries()` | one-element-tuple/producer/OptionalProducer.ceylon:2:5: error: Source library state and getters require immutable declarations | One-element and optional Tuple observers, covariant source consumers, null/empty/Finished identity and single operand evaluations. Baseline source line 6996. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences()` | singleton/consumer/Consumer.ceylon:2:25: error: Source library types require admitted source references, String or String? | Original Singleton box identity, null/bounds/Empty, independent cursors and mixed public/private sequence output. Baseline source line 7150. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts()` | optional-singleton/producer/Producer.ceylon:2:37: error: Source library types require admitted source references, String or String? | Original box and nullable nominal descriptor, null then Finished, eager branch evaluation and private sequence trace. Baseline source line 7270. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable()` | empty-sequence/producer/Producer.ceylon:2:5: error: Source library types require admitted source references, String or String? | Empty size, null, canonical identity and stable Finished across outputs, independent Java and mixed source callers. Baseline source line 6884. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#transportsByteThroughIndependentlyCompiledSingletonConsumers()` | byte-singleton/byteproducer/Producer.ceylon:2:32: error: Source library types require admitted source references, String or String? | `boxed.out`, `byte.out` and `numeric.out` through classes, packaged runtime and the Java observer, plus bounded numeric protocol dispatch and executable Float replay combinations. Baseline source line 2045. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4` |

**Iterable and collection members, callback lowering, and iteration (50 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#collectionCompositionBatchExitRunsInClassesAndJars()` | test.ceylon:1:59: error: Unsupported JVM scalar expression: QualifiedMemberExpression | The exact fixture traces for batch exit, fixed tuple, chaining, views, ranges, joining and collection composition in embedded and upstream-linked launches. Baseline source line 4193. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#isolatedSourceStreamsClassesJarAndTransactionalFailures()` | test.ceylon:45:11: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Isolated source streams classes JAR and transactional failures. Baseline source line 9107. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars()` | test.ceylon:8:21: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Exact callback, null, failure and unwind traces and original Iterable/Entry source positions in embedded and linked outputs. Baseline source line 4205. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars()` | test.ceylon:8:21: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Exact callback, null, failure and unwind traces and original Iterable/Entry source positions in embedded and linked outputs. Baseline source line 4213. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars()` | test.ceylon:14:20: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Exact callback, null, failure and unwind traces and original Iterable/Entry source positions in embedded and linked outputs. Baseline source line 4197. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#originalEntryProducersRunInClassesAndExecutableJars()` | test.ceylon:4:53: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Direct call arguments, sequence and tuple cleanup, paired stream pull/callback order and original checked Entry/source mappings under classes and executable JARs. Baseline source line 4243. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.originalEntryProducersRunInClassesAndExecutableJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#pairedStreamBatchExitRunsInClassesAndExecutableJars()` | test.ceylon:4:11: error: Generic arguments require non-null admitted source references | Direct call arguments, sequence and tuple cleanup, paired stream pull/callback order and original checked Entry/source mappings under classes and executable JARs. Baseline source line 4230. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.pairedStreamBatchExitRunsInClassesAndExecutableJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#upstreamMapKeepsPublicAndPrivateStreamBoundaries()` | privateBoundary.ceylon:4:12: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Preserve the complete private/public fixture trace, including nullable callback data, Finished identity, and index/projection results across both carrier directions. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.upstreamMapKeepsPublicAndPrivateStreamBoundaries' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#upstreamMapUsesTheOriginalDefaultForSourceReceivers()` | sourceOnly.ceylon:2:12: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Run the virtual upstream map on a source receiver and print `0\n0\nnull element\n99\n1\ntrue\n1\n8`. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.upstreamMapUsesTheOriginalDefaultForSourceReceivers' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#upstreamRuntimePreservesPrivateListedEntryMap()` | sources/demo/run.ceylon:3:22: error: An Entry stream requires ordinary traversal, direct iteration, an immutable local or a direct typed helper | Successful verified JVM launch with output `one\ntwo\n`. Baseline source line 763. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.upstreamRuntimePreservesPrivateListedEntryMap' --offline --console=plain --max-workers=4` |
| `EntryStreamCompilerTest#originalMapProjectsEntriesLazilyThroughIndependentCursors()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Original map projects entries lazily through independent cursors. Verifies the original source locations. Baseline source line 380. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.EntryStreamCompilerTest.originalMapProjectsEntriesLazilyThroughIndependentCursors' --offline --console=plain --max-workers=4` |
| `EntryStreamCompilerTest#projectedStreamPairKeepsTwoIndependentLazyViewsAndCheckedPositions()` | unzip.ceylon:47:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Projected stream pair keeps two independent lazy views and checked positions. Verifies the original source locations. Baseline source line 439. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.EntryStreamCompilerTest.projectedStreamPairKeepsTwoIndependentLazyViewsAndCheckedPositions' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#eachPairExecutesTheOriginalEffectBodyAndStopsOnFailure()` | pairs.ceylon:197:10: error: Stream elements require an exact admitted scalar or concrete source reference | Each pair executes the original effect body and stops on failure. Verifies the original source locations. Baseline source line 721. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.eachPairExecutesTheOriginalEffectBodyAndStopsOnFailure' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#eachPairRequiresExactIntegerStreamsAndAnEffectCallback()` | test.ceylon:1:14: error: Generic arguments require non-null admitted source references | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 759. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.eachPairRequiresExactIntegerStreamsAndAnEffectCallback' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#findPairRequiresApprovedInputsAndDirectPredicates()` | test.ceylon:1:14: error: Generic arguments require non-null admitted source references | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 531. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.findPairRequiresApprovedInputsAndDirectPredicates' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#foldPairsRequiresExactIntegerAccumulatorAndCallback()` | test.ceylon:1:19: error: Generic arguments require non-null admitted source references | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 711. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.foldPairsRequiresExactIntegerAccumulatorAndCallback' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#foldPairsThreadsItsOriginalIntegerAccumulatorInOrder()` | pairs.ceylon:172:6: error: Stream elements require an exact admitted scalar or concrete source reference | Fold pairs threads its original integer accumulator in order. Verifies the original source locations. Baseline source line 669. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.foldPairsThreadsItsOriginalIntegerAccumulatorInOrder' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#forPairBindsInOrderAndUsesOrdinaryLoopControl()` | test.ceylon:22:22: error: Unsupported JVM scalar expression: QualifiedMemberExpression | For pair binds in order and uses ordinary loop control. Baseline source line 142. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.forPairBindsInOrderAndUsesOrdinaryLoopControl' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#indexedDispatchRunsTheOriginalEmptyAndSingletonOwners()` | test.ceylon:1:26: error: Imported declaration is outside JVM scalar scope | Indexed dispatch runs the original empty and singleton owners. Also checked located rejections and unpublished outputs. Baseline source line 81. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.indexedDispatchRunsTheOriginalEmptyAndSingletonOwners' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#iterableIndexedKeepsIndependentCountersAndOriginalPullOrder()` | test.ceylon:43:12: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Iterable indexed keeps independent counters and original pull order. Verifies the original source locations. Baseline source line 12. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.iterableIndexedKeepsIndependentCountersAndOriginalPullOrder' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#iterableIndexedRequiresTheAdmittedDefaultAndExactElement()` | test.ceylon:4:5: error: Refinement of inherited runtime members is unsupported | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 55. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.iterableIndexedRequiresTheAdmittedDefaultAndExactElement' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#iterablePairedRequiresControlledElementsOwnersAndTraversal()` | test.ceylon:1:30: error: Stream elements require an exact admitted scalar or concrete source reference | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 236. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.iterablePairedRequiresControlledElementsOwnersAndTraversal' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#iterablePairedSeedsEachCursorAndReusesItsOriginalStateTransition()` | test.ceylon:44:53: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Iterable paired seeds each cursor and reuses its original state transition. Verifies the original source locations. Baseline source line 203. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.iterablePairedSeedsEachCursorAndReusesItsOriginalStateTransition' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#mapPairsReplaysTheOriginalLazyBodyWithIndependentCursors()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Map pairs replays the original lazy body with independent cursors. Verifies the original source locations. Baseline source line 578. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.mapPairsReplaysTheOriginalLazyBodyWithIndependentCursors' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#mapPairsRequiresTheAdmittedScalarAndAbsenceApplication()` | test.ceylon:1:33: error: Unsupported JVM scalar type: Object | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 624. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.mapPairsRequiresTheAdmittedScalarAndAbsenceApplication' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#mapPairsTransportsCheckedAbsenceWithoutOpeningEitherInput()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Map pairs transports checked absence without opening either input. Baseline source line 546. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.mapPairsTransportsCheckedAbsenceWithoutOpeningEitherInput' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#nullablePairedInputsKeepTheirExactSignaturesAndTreatNullAsData()` | nullable-pairs.ceylon:30:11: error: Generic arguments require non-null admitted source references | Nullable paired inputs keep their exact signatures and treat null as data. Baseline source line 634. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.nullablePairedInputsKeepTheirExactSignaturesAndTreatNullAsData' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#originalMapProjectsFixedPairsLazilyThroughIndependentCursors()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Original map projects fixed pairs lazily through independent cursors. Verifies the original source locations. Baseline source line 366. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.originalMapProjectsFixedPairsLazilyThroughIndependentCursors' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#originalUnzipPairsReplaysColumnsIndependentlyWithCheckedAbsence()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Original unzip pairs replays columns independently with checked absence. Verifies the original source locations. Baseline source line 441. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.originalUnzipPairsReplaysColumnsIndependentlyWithCheckedAbsence' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#pairedPredicatesExecuteOriginalBodiesAndStopOnDecision()` | pairs.ceylon:111:6: error: Stream elements require an exact admitted scalar or concrete source reference | Paired predicates execute original bodies and stop on decision. Verifies the original source locations. Baseline source line 772. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.pairedPredicatesExecuteOriginalBodiesAndStopOnDecision' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#pairedPredicatesKeepExactIntegerAndCallbackBoundaries()` | test.ceylon:1:18: error: Generic arguments require non-null admitted source references | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 795. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.pairedPredicatesKeepExactIntegerAndCallbackBoundaries' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#zipEntriesUsesOriginalMapPairsAndOrderedShortestInputTraversal()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Zip entries uses original map pairs and ordered shortest input traversal. Verifies the original source locations. Baseline source line 282. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.zipEntriesUsesOriginalMapPairsAndOrderedShortestInputTraversal' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#zipPairsAdmitsOnlyTheVerifiedTupleCallbackAndOrderedDomains()` | test.ceylon:1:14: error: Generic arguments require non-null admitted source references | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 323. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.zipPairsAdmitsOnlyTheVerifiedTupleCallbackAndOrderedDomains' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#zipPairsUsesOriginalMapPairsForFreshTypedPairsAndReplay()` | pairs.ceylon:10:1: error: Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members | Zip pairs uses original map pairs for fresh typed pairs and replay. Verifies the original source locations. Baseline source line 248. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.zipPairsUsesOriginalMapPairsForFreshTypedPairsAndReplay' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#chainCardinalityDispatchesOnEachOperand()` | test.ceylon:3:58: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `left empty\nfalse\nleft size\n2\nleft empty\nfalse\nleft size\nright size\n4\nexhausted empty…`. Baseline source line 1619. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.chainCardinalityDispatchesOnEachOperand' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#chainExecutesOriginalCursorAndEmptyRefinement()` | test.ceylon:18:52: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `left\nright\nconstructed\nleft\nL\n1\nreplay\nleft\nL\n1…`. Baseline source line 1478. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.chainExecutesOriginalCursorAndEmptyRefinement' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#chainPredicatesDispatchAndForwardOneCallback()` | test.ceylon:3:5: error: Refinement of inherited runtime members is unsupported | Expected output `ordinary\nleft any\n-1\n2\ntrue\nany left\nleft any\n-1\n2\ntrue…`. Baseline source line 1736. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.chainPredicatesDispatchAndForwardOneCallback' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#chainSearchesDispatchInTheirOriginalDirection()` | test.ceylon:3:5: error: Refinement of inherited runtime members is unsupported | Expected output `ordinary\nleft find\n1\n2\n2\nfirst left\nleft find\n1\n1\nfirst right…`. Baseline source line 1877. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.chainSearchesDispatchInTheirOriginalDirection' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#chainUseProofRejectsUnsupportedApplicationsAndEscapes()` | test.ceylon:1:47: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 2024. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.chainUseProofRejectsUnsupportedApplicationsAndEscapes' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop()` | test.ceylon:96:19: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `true\nfalse\ntrue\n`. Baseline source line 974. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#foldEffectsEmptyIdentityAndRetainedTransport()` | test.ceylon:14:11: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"receiver\ninitial\nfactory\niterator\nnext\ncallback\nnext\ncallback\nnext\ncallback\nnext\n14\nreceiver\ninitial\nfactory\niterator\nnext\n20\nreceiver\ninitial\nfactory\niterator\nnext\ncallback\nnext\n19\nreceiver\nfactory\niterator\nnext\ncallback\nnext\n19\nfactory\niterator\nnext\ncallback\nnext\n19\n"`. Baseline source line 742. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.foldEffectsEmptyIdentityAndRetainedTransport' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#m32OnlyProgramsDoNotSelectFold()` | test.ceylon:5:25: error: Unsupported JVM scalar expression: QualifiedMemberExpression | M32 only programs do not select fold. Baseline source line 765. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.m32OnlyProgramsDoNotSelectFold' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#nullableReferenceResultsNarrowStoreCaptureAndRetain()` | test.ceylon:15:54: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"false\n2\n2\nnull\ntrue\ncaptured null\ntrue\nreceiver\nstored null\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\nfalse\n"`. Baseline source line 808. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.nullableReferenceResultsNarrowStoreCaptureAndRetain' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#numericPayloadBitsAndVirtualOverrides()` | test.ceylon:18:5: error: Refinement of inherited runtime members is unsupported | Matched the run oracle `"9007199254740993\n9007199254740994\n-0.0\ntrue\nNaN\nfalse\n255\nfalse\n41\n41\ntrue\nfalse\ntrue\nmarked\n41\nmarked\ntrue\nmarked\ntrue\nfalse\ntrue\nfalse\nfalse\n9007199254740993\n1\n255\ntrue\ntrue\ntrue\n"`. Baseline source line 860. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.numericPayloadBitsAndVirtualOverrides' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#ordinaryGenericMembersAndAlphaRenamedOverrides()` | test.ceylon:26:5: error: Refinement of inherited runtime members is unsupported | Matched the run oracle `"receiver\n5\n2\nv3\n42\n43\nvalue3\n8\n11\ninline\n"`. Baseline source line 694. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.ordinaryGenericMembersAndAlphaRenamedOverrides' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#originalAlgorithmsAndDefaultsExecuteWithOriginalMaps()` | test.ceylon:45:11: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `true\n`. Baseline source line 405. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#originalFoldExecutes()` | test.ceylon:10:8: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `6\nseed123\n16\n17\n3\n`. Baseline source line 778. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.originalFoldExecutes' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#originalSelectDemandsBothVirtualDelegates()` | select.ceylon:7:23: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `1\n3\n2\nsaved\n2\n3\n2\n`. Baseline source line 1333. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.originalSelectDemandsBothVirtualDelegates' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#retainedStreamArgumentsKeepExactLogicalApplications()` | test.ceylon:6:43: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"true\ntrue\ntrue\ntrue\n"`. Baseline source line 957. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.retainedStreamArgumentsKeepExactLogicalApplications' --offline --console=plain --max-workers=4` |
| `StreamCompilerTest#traceShortCircuitLoopElseAndNestedTransfers()` | test.ceylon:13:11: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"source\niterator\nnext\nnext\ntrue\nsource\niterator\nnext\nfalse\nsource\niterator\nnext\ncallback\nnext\ncallback\ntrue\nsource\niterator\nnext\ncallback\nfalse\nsource\niterator\nnext\nempty else\nsource\niterator\nnext\nnext\ntrue\nnext\ncontinued else\nsource\niterator\nnext\nsource\niterator\nnext\nnext\nsource\niterator\nnext\nsource\niterator\nnext\nfalse\n"`. Baseline source line 838. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.StreamCompilerTest.traceShortCircuitLoopElseAndNestedTransfers' --offline --console=plain --max-workers=4` |

**Located rejection for individual source declarations (2 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `GenericReferenceCompilerTest#projectedAndGenericReferenceRejectionsAreLocatedBeforeEmission()` | No located diagnostic for reject23.ceylon in the grouped rejection | Reported an unsupported diagnostic for each grouped source, including the noop import in reject23.ceylon, before emission or publication. Baseline source line 342. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.projectedAndGenericReferenceRejectionsAreLocatedBeforeEmission' --offline --console=plain --max-workers=4` |
| `GenericReferenceCompilerTest#recursiveProtocolsRejectOutsideDomainBeforeEmission()` | No located diagnostic for bad15/bad.ceylon in the grouped rejection | Reported an unsupported diagnostic for each probe's own source, including the increasingKey import in bad15/bad.ceylon, before emission or publication. Baseline source line 552. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission' --offline --console=plain --max-workers=4` |

**Native String and Character dispatch and boxing (2 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#invokesLinkedNativeStringThroughCheckedCalls()` | run.ceylon:9:1: error: Unsupported JVM scalar type: Character | Exact Unicode construction, index/overflow and pad effect order. StringObserver checks native String, List, Character, Singleton and canonical traversal. Baseline source line 7470. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.invokesLinkedNativeStringThroughCheckedCalls' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksNativeStringToSelectedCategoryAndRelocatedCallers()` | sources/producer/CompleteIntegerCalls.ceylon:2:35: error: Source library types require admitted source references, String or String? | CategoryObserver boolean trace for `containsEvery` and `containsAny`; NullableArrayObserver, PrimitiveArrayObserver, IterableCollectObserver, ArraySequenceSliceObserver, SequenceSpanObserver and BooleanStreamObserver verify null/data storage, live arrays, collection and sequence/slice traversal; WrapperIterableObserver and OperatingSystemObserver check wrapper and live environment; CheckedOrderingObserver, CheckedNumericObserver, MixedFloatObserver, CompleteIntegerObserver and IntegerParserObserver check native owners and checked operations. Integer parser output includes `128`, the exact unexpected-character message for 😀, and numeric format boundaries. Baseline source line 5074. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --offline --console=plain --max-workers=4` |

**Native archive ownership, className boxing, and pre-emission collision checks (3 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#linkedComparisonBatchExitRunsInClassesAndJars()` | linked-names.ceylon:5:21: error: No public boxed representation for Comparison | Portable comparison output plus `comparison/linked-batch-exit.txt` in linked class directories, ordinary JARs and executable JARs. Baseline source line 3998. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linkedComparisonBatchExitRunsInClassesAndJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders()` | test.ceylon:22:22: error: No public boxed representation for Finished | The 15-line language-slice output, unlinked `finished / true / 8`, and the same Finished instance across separately loaded programs. Baseline source line 1337. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders' --offline --console=plain --max-workers=4` |
| `ConditionalExpressionCompilerTest#everyCanonicalBinaryCollisionStopsBeforeEmission()` | Expected org.eclipse.ceylon.fenix.interop.DependencyInputException to be thrown, but nothing was thrown. | Every canonical binary collision stops before emission. Baseline source line 419. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.ConditionalExpressionCompilerTest.everyCanonicalBinaryCollisionStopsBeforeEmission' --offline --console=plain --max-workers=4` |

**Public and private value-carrier interoperability (1 case)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#upstreamArgumentsKeepBoundariesAndOrderThroughCheckedHelpers()` | sources/demo/run.ceylon:16:5: error: Unsupported value carrier for scalar consumption: Reference[binding=$sequential, arguments=[]] -&gt; Reference[binding=ceylon.language.Sequential, arguments=[Reference[binding=ceylon.language.String, arguments=[]]]] | Successful verified JVM launch with output `0\n[up]\n[down]\nup\n`. Baseline source line 666. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.upstreamArgumentsKeepBoundariesAndOrderThroughCheckedHelpers' --offline --console=plain --max-workers=4` |

**Public numeric and native scalar owners and default arguments (11 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#linksBoxedFloatWithoutDuplicatingItsRuntimeOwner()` | boxed.ceylon:9:21: error: No public boxed representation for Integer | `boxed.out` in normal and registered execution, Float nominal type and native numeric equality in BoxedFloatObserver. Baseline source line 1494. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses()` | test.ceylon:9:21: error: No public boxed representation for Integer | `boxed.out`, with external Integer className boxing and embedded Float/Byte provenance while private array/stream carriers stay application-owned. Baseline source line 3598. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksOriginalAdditiveDefaultsAcrossIndependentArtifacts()` | additive-protocols/witness/Step.ceylon:1:1: error: Source library types require admitted source references, String or String? | Java-verified default dispatch, side-effect order and the matching result from an overridden producer across artifacts. Baseline source line 2530. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksOriginalAdditiveDefaultsAcrossIndependentArtifacts' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksOriginalBinaryDefaultsAcrossIndependentArtifacts()` | binary-protocol/witness/Bit.ceylon:1:1: error: Source library types require admitted source references, String or String? | Java-verified default and explicit shifts and bridge behavior, including the native Byte result. Baseline source line 2625. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksOriginalBinaryDefaultsAcrossIndependentArtifacts' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksOriginalByteOwnerAndPreservesPrivateScalarCarriers()` | expected: &lt;true&gt; but was: &lt;false&gt; (CompileCommandTest.java:2764) | `boxed.out` and `boxed-byte/edges.out` in linked and embedded forms, plus native Byte verification across all 256 carriers. Baseline source line 2725. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksOriginalByteOwnerAndPreservesPrivateScalarCarriers' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#transportsFloatThroughIndependentlyCompiledSingletonConsumers()` | float-singleton/producer/ArrayProducer.ceylon:2:35: error: Source library types require admitted source references, String or String? | `float-singleton` output files for boxing, aggregates, extrema, direct and checked Float calls, callable and stream capture, reified absence, Array, formatter, StringBuilder, Float parser and parse result, native aggregate and extrema. FloatSingletonObserver and FloatWitness retain payload, descriptor, failure and Finished checks. Baseline source line 1540. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4` |
| `GenericReferenceCompilerTest#binaryRetainedDefaultsAndNativeViewsExecute()` | test.ceylon:4:13: error: Function references require checked argument parameters | Matched the run oracle `"receiver\nretained\n255\n127\n3\n0\n2\n1\n7\ntrue\n8.0\n8.0\n1\n1\n-9223372036854775808\n"`. Baseline source line 55. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.binaryRetainedDefaultsAndNativeViewsExecute' --offline --console=plain --max-workers=4` |
| `GenericReferenceCompilerTest#integralBodiesRenderOnlyTheirErrorPathAndKeepOrigins()` | negative.ceylon:37:39: error: Defaulted and sequenced parameters are unsupported | Integral bodies render only their error path and keep origins. Baseline source line 99. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.integralBodiesRenderOnlyTheirErrorPathAndKeepOrigins' --offline --console=plain --max-workers=4` |
| `GenericReferenceCompilerTest#numericalProtocolsAcceptanceExecutes()` | test.ceylon:37:39: error: Defaulted and sequenced parameters are unsupported | Numerical protocols acceptance executes. Baseline source line 51. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.numericalProtocolsAcceptanceExecutes' --offline --console=plain --max-workers=4` |
| `GenericReferenceCompilerTest#sourceBinaryDefaultSlotsAndEnumerableOverridesExecute()` | test.ceylon:10:39: error: Defaulted and sequenced parameters are unsupported | Matched the run oracle `"source receiver\ntrue\n7\nfalse\n1\nfalse\n2\nfalse\n1\n-4\n7\n2\n2\n6\n1\n1\ntrue\n2\n99\ntrue\ntrue\nneighbour\n0\n1\n1\n-1\n42\n"`. Baseline source line 139. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.sourceBinaryDefaultSlotsAndEnumerableOverridesExecute' --offline --console=plain --max-workers=4` |
| `JvmCompilerTest#protocolDemandOmitsDocumentationEdgesAndNativeInputs()` | test.ceylon:5:118: error: Defaulted and sequenced parameters are unsupported | Protocol demand omits documentation edges and native inputs. Baseline source line 36. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.JvmCompilerTest.protocolDemandOmitsDocumentationEdgesAndNativeInputs' --offline --console=plain --max-workers=4` |

**Range and Empty transport, slicing, and cursor dispatch (15 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#upstreamIntegerRangeSurvivesReturnLocalAndParameter()` | sources/demo/mixed-range.ceylon:36:9: error: Unsupported value carrier for scalar consumption: Reference[binding=ceylon.language.Iterable, arguments=[]] -&gt; Reference[binding=$sequential, arguments=[]] | Expected output `8\n7\n6\n6\n7\n8\n`. Baseline source line 528. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.upstreamIntegerRangeSurvivesReturnLocalAndParameter' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#upstreamRangesShareOneCheckedLoopInThePackagedApplication()` | sources/demo/indexing.ceylon:4:22: error: Stored measure values require supported JVM range and Empty transport | Expected output `1\n2\n3\na\nb\nc\n`. Baseline source line 296. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerMeasureEmptyGuardsPreserveTheCheckedRangeComplement()` | test.ceylon:1:1: error: Unsupported JVM scalar type: Range&lt;Integer&gt; | Expected output `3\n4\n3\n4\n3\n3\n8\n7\n8\n7\n8\n8\nempty\nempty again\nempty\nempty again\n`. Baseline source line 300. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerMeasureEmptyGuardsPreserveTheCheckedRangeComplement' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerMeasureTraversalWrapsButDemandedLastChecksNeighbour()` | test.ceylon:3:23: error: Stored measure values require supported JVM range and Empty transport | Integer measure traversal wraps but demanded last checks neighbour. Baseline source line 265. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerMeasureTraversalWrapsButDemandedLastChecksNeighbour' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerMeasuresRejectWideningAndUnsupportedUses()` | test.ceylon:1:58: error: Stored measure values require supported JVM range and Empty transport | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 332. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerMeasuresRejectWideningAndUnsupportedUses' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerRangeBackedViewsRequireBoundedConsumers()` | test.ceylon:1:35: error: Stored range values require the authenticated upstream language runtime | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 486. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerRangeBackedViewsRequireBoundedConsumers' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerRangeCollectionOperationsDispatchAndPreserveViewOwners()` | test.ceylon:2:17: error: Unsupported JVM scalar type: Range&lt;Integer&gt; | Integer range collection operations dispatch and preserve view owners. Baseline source line 351. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerRangeCollectionOperationsDispatchAndPreserveViewOwners' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerRangeDerivedSliceMethodsMatchBracketSyntax()` | test.ceylon:2:38: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Integer range derived slice methods match bracket syntax. Baseline source line 458. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerRangeDerivedSliceMethodsMatchBracketSyntax' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerRangeFailuresReachTheOriginalDemandedOperation()` | test.ceylon:1:112: error: Stored range values require the authenticated upstream language runtime | Integer range failures reach the original demanded operation. Baseline source line 430. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerRangeFailuresReachTheOriginalDemandedOperation' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerRangeSlicesKeepOriginalClippingAndSignedBoundaries()` | test.ceylon:5:21: error: Unsupported JVM scalar type: Range&lt;Integer&gt; | Integer range slices keep original clipping and signed boundaries. Baseline source line 392. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerRangeSlicesKeepOriginalClippingAndSignedBoundaries' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#integerSpansRejectWideningAndUnsupportedUses()` | test.ceylon:1:55: error: Stored range values require the authenticated upstream language runtime | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 193. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.integerSpansRejectWideningAndUnsupportedUses' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#savedIntegerMeasuresKeepOriginalCasesAndIndependentCursors()` | test.ceylon:2:1: error: Unsupported JVM scalar type: Range&lt;Integer&gt; | Saved integer measures keep original cases and independent cursors. Baseline source line 205. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.savedIntegerMeasuresKeepOriginalCasesAndIndependentCursors' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#savedIntegerSpansKeepEndpointsAndReplayOriginalCursors()` | test.ceylon:3:1: error: Unsupported JVM scalar type: Range&lt;Integer&gt; | Saved integer spans keep endpoints and replay original cursors. Baseline source line 111. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.savedIntegerSpansKeepEndpointsAndReplayOriginalCursors' --offline --console=plain --max-workers=4` |
| `LoopCompilerTest#savedSpansUseNativeOffsetOnlyOnPull()` | test.ceylon:6:20: error: Stored range values require the authenticated upstream language runtime | Saved spans use native offset only on pull. Baseline source line 158. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.LoopCompilerTest.savedSpansUseNativeOffsetOnlyOnPull' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication()` | test.ceylon:1:51: error: Stored measure values require supported JVM range and Empty transport | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1414. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication' --offline --console=plain --max-workers=4` |

**Registration, nominal metadata, and native runtime objects (3 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment()` | environment.ceylon:8:13: error: Unsupported JVM scalar type: runtime | Environment-specific JVM values on application launches and RuntimeObjectsObserver `linked`. Baseline source line 8774. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors()` | boolean.ceylon:1:26: error: Imported declaration is outside JVM scalar scope | `invalid / null` and NominalRuntimeObserver `nominal`, with case, native iterator and descriptor identity. Baseline source line 6702. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#linksSelectedContextualAndRunsRelocatedJavaObserver()` | ContextualObserver.java:1: error: cannot find symbol | `contextual`, with relocated Java consumer, nested context and resource behavior. Baseline source line 4984. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linksSelectedContextualAndRunsRelocatedJavaObserver' --offline --console=plain --max-workers=4` |

**Throwable, resource, and first-access ownership (1 case)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#linkedAssertedRankingRunsInClassesAndJars()` | 11 test.ceylon 5 1 — ==&gt; expected: &lt;false&gt; but was: &lt;true&gt; (CompileCommandTest.java:3984) | The `ordering/asserted-ranking.txt` oracle under both linked and embedded launch. Baseline source line 3939. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.linkedAssertedRankingRunsInClassesAndJars' --offline --console=plain --max-workers=4` |

**Tuple and sequence owners, materialization, and slice operations (41 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#sequenceTupleAndCallArgumentsRunInClassesAndExecutableJars()` | test.ceylon:1:50: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Direct call arguments, sequence and tuple cleanup, paired stream pull/callback order and original checked Entry/source mappings under classes and executable JARs. Baseline source line 4225. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.sequenceTupleAndCallArgumentsRunInClassesAndExecutableJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#sequenceViewsRangesAndJoinsRunInClassesAndJars()` | test.ceylon:11:20: error: Unsupported JVM scalar expression: QualifiedMemberExpression | The exact fixture traces for batch exit, fixed tuple, chaining, views, ranges, joining and collection composition in embedded and upstream-linked launches. Baseline source line 4176. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.sequenceViewsRangesAndJoinsRunInClassesAndJars' --offline --console=plain --max-workers=4` |
| `CompileCommandTest#streamProjectionFixedTupleAndChainRunInClassesAndJars()` | test.ceylon:18:24: error: Unsupported JVM scalar expression: QualifiedMemberExpression | The exact fixture traces for batch exit, fixed tuple, chaining, views, ranges, joining and collection composition in embedded and upstream-linked launches. Baseline source line 4172. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.streamProjectionFixedTupleAndChainRunInClassesAndJars' --offline --console=plain --max-workers=4` |
| `PairedStreamCompilerTest#findPairExecutesOriginalSearchAndStopsAtMatchOrExhaustion()` | pairs.ceylon:64:1: error: Optional fixed Tuple transport requires [String,Integer | Find pair executes original search and stops at match or exhaustion. Verifies the original source locations. Baseline source line 511. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.PairedStreamCompilerTest.findPairExecutesOriginalSearchAndStopsAtMatchOrExhaustion' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#arrayCollectRejectsWrongCallbacksAndUnverifiedReceiversBeforePublication()` | test.ceylon:3:5: error: Refinement of inherited runtime members is unsupported | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1838. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.arrayCollectRejectsWrongCallbacksAndUnverifiedReceiversBeforePublication' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#bracketMeasureDemandsLastIndexAndSizeWithoutDirectCalls()` | measure.ceylon:2:20: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `4\n7\n`. Baseline source line 1374. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.bracketMeasureDemandsLastIndexAndSizeWithoutDirectCalls' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#collectMaterializesOriginalSequenceViewsThroughTypedHelpers()` | view-collect.ceylon:3:20: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `receiver\nbound\nfactory\n0\n7\nnull\n4\n0\nsaved\nnull…`. Baseline source line 1720. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.collectMaterializesOriginalSequenceViewsThroughTypedHelpers' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#collectOnlyDemandsTheOriginalListAndCursorBodies()` | collect.ceylon:3:23: error: Array supports empty, size and iterator() | Expected output `4\n7\nreturned\n`. Baseline source line 1688. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.collectOnlyDemandsTheOriginalListAndCursorBodies' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedDirectionalSlicesPreserveCutoverAndVirtualSpan()` | test.ceylon:1:65: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `prefix receiver\nto\nprefix\n1\n2\nsuffix receiver\nfrom\nsuffix\n3\n4…`. Baseline source line 604. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedDirectionalSlicesPreserveCutoverAndVirtualSpan' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedSequenceProofRejectsUnknownOwnersAndOperations()` | test.ceylon:1:48: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1257. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedSequenceProofRejectsUnknownOwnersAndOperations' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedSequenceRetainsOperandsAndExecutesOriginalReads()` | test.ceylon:1:64: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `left\nright\n4\n1\n4\n-9\n2\n3\n-9\n1…`. Baseline source line 14. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedSequenceRetainsOperandsAndExecutesOriginalReads' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedSequenceSpanRetainsSeamsAndExecutesOriginalFallback()` | test.ceylon:1:58: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `index\nfrom\nto\ndirect\nfrom\nto\n2\n2\n2\n3…`. Baseline source line 382. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedSequenceSpanRetainsSeamsAndExecutesOriginalFallback' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls()` | test.ceylon:1:59: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `receiver\nfrom\nto\n2\n2\n3\n-1\n2\n3\n2…`. Baseline source line 159. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedSplitPreservesSeamAndRedispatchesThroughTheOriginalDefault()` | test.ceylon:1:52: error: Fixed Tuple callable signatures require direct typed helpers | Original delegated split, shared seam halves and left-only size demand with failure propagation. Baseline source line 812. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedSplitPreservesSeamAndRedispatchesThroughTheOriginalDefault' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#joinedSplitProofRejectsMutableEscapesFromEitherPosition()` | test.ceylon:1:52: error: Fixed Tuple callable signatures require direct typed helpers | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 943. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.joinedSplitProofRejectsMutableEscapesFromEitherPosition' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#ordinarySequenceSplitExecutesOriginalBodiesInOrder()` | test.ceylon:1:50: error: Fixed Tuple callable signatures require direct typed helpers | Expected output `receiver\ncut\n1\n2\n3\n4\n4\n4\n2\n-1…`. Baseline source line 964. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.ordinarySequenceSplitExecutesOriginalBodiesInOrder' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#originalViewSortPreservesStableTiesAndOwnerAfterFailure()` | test.ceylon:10:24: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"the actual Sequence owner has nonnullable elements"`. Baseline source line 1587. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.originalViewSortPreservesStableTiesAndOwnerAfterFailure' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#positionQueriesDemandTheirOriginalDelegates()` | position.ceylon:2:21: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Position queries demand their original delegates. Baseline source line 1391. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.positionQueriesDemandTheirOriginalDelegates' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#reverseSlicesWorkWithoutSubsequenceProducers()` | reverse-slices.ceylon:1:56: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `2\n5\n2\n2\n5\n2\n2\n0\n5\n2\n2\n0\n2\n2\n5\n0\n`. Baseline source line 1564. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.reverseSlicesWorkWithoutSubsequenceProducers' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#sequenceCollectDemandsItsOriginalOverrideAndAssertedDelegate()` | collect.ceylon:2:37: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `4\n7\n2\n5\n2\n4\n7\n2\n0\nreturned\n`. Baseline source line 1862. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.sequenceCollectDemandsItsOriginalOverrideAndAssertedDelegate' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#sequencePairsPreservePositionsAndOwnersThroughHelpers()` | test.ceylon:3:39: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Retained pair positions, nullable owner identity and left-to-right argument effects. Baseline source line 1107. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.sequencePairsPreservePositionsAndOwnersThroughHelpers' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#sequencePairsRejectUnprovedUsesAndJoinedPositionEscapes()` | test.ceylon:5:56: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1227. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.sequencePairsRejectUnprovedUsesAndJoinedPositionEscapes' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#sliceRejectionsAreLocatedAndPublishNoApplication()` | test.ceylon:1:35: error: Slicing requires a Sequential, Sequence or Empty receiver | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1324. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.sliceRejectionsAreLocatedAndPublishNoApplication' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#tailCollectDemandsSequenceGetElementWithoutReversal()` | tail-collect.ceylon:3:18: error: Unsupported JVM scalar type: &lt;Integer\|null&gt;[ | Expected output `null\n5\n`. Baseline source line 1799. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.tailCollectDemandsSequenceGetElementWithoutReversal' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#unsupportedReverseUsesPublishNoApplication()` | test.ceylon:1:30: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1538. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.unsupportedReverseUsesPublishNoApplication' --offline --console=plain --max-workers=4` |
| `SequenceCompilerTest#unsupportedSubsequenceUsesPublishNoApplication()` | test.ceylon:2:32: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 1485. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.SequenceCompilerTest.unsupportedSubsequenceUsesPublishNoApplication' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#closedTupleDirectionalSpansPreserveTypedSuffixAndGuardOrder()` | test.ceylon:3:63: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Precise directional suffix/prefix types, canonical empties and guarded terminal reads. Baseline source line 1551. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.closedTupleDirectionalSpansPreserveTypedSuffixAndGuardOrder' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#closedTupleInclusiveSpansPreserveNativeCopyAndFailureOrder()` | test.ceylon:4:79: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Native inclusive span source mapping, fresh backing and original size-check/failure ordering. Baseline source line 1669. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.closedTupleInclusiveSpansPreserveNativeCopyAndFailureOrder' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#closedTupleMeasurePreservesNativeWraparoundAndTerminalEffects()` | test.ceylon:4:82: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Native Tuple source mapping, wraparound, copy and empty identity, ordered terminal measure and thrown-object identity. Baseline source line 1418. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.closedTupleMeasurePreservesNativeWraparoundAndTerminalEffects' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#fixedTupleSpreadRetainsPhysicalSequenceAndNativeFailureTiming()` | test.ceylon:4:25: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Retained physical tail, exact construction/open/pull sequence and original failures. Baseline source line 834. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.fixedTupleSpreadRetainsPhysicalSequenceAndNativeFailureTiming' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#fixedTupleTraversalOnlyDemandsSlotsAndCanonicalSentinels()` | test.ceylon:2:38: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `9\nnull\n4\n`. Baseline source line 1352. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.fixedTupleTraversalOnlyDemandsSlotsAndCanonicalSentinels' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#nativeTupleAppendCopiesOrDelegatesThroughTheCheckedSlot()` | test.ceylon:1:88: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Defensively copied or shared prefix as appropriate, ordered terminal append or copying, null and Finished identity, size-bound failures. Baseline source line 936. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.nativeTupleAppendCopiesOrDelegatesThroughTheCheckedSlot' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#openTupleMeasureDispatchesAtAndAcrossThePrefixBoundary()` | test.ceylon:1:22: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Original boundary dispatch, size and measure order, terminal failure identity. Baseline source line 311. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.openTupleMeasureDispatchesAtAndAcrossThePrefixBoundary' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#openTupleMeasureUsesJoinCreatedByNativeAppend()` | test.ceylon:2:26: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"1\n2\n3\n"`. Baseline source line 448. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.openTupleMeasureUsesJoinCreatedByNativeAppend' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#openTupleSpanFollowsJoinCreatedByNativeAppend()` | test.ceylon:2:26: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Matched the run oracle `"3\n2\n1\n"`. Baseline source line 621. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.openTupleSpanFollowsJoinCreatedByNativeAppend' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#openTupleSpansDispatchToTheTerminalAndReverseAfterCrossing()` | test.ceylon:1:22: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Original virtual span arguments, reversal after crossing, precise identities and no extra terminal demand. Baseline source line 458. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.openTupleSpansDispatchToTheTerminalAndReverseAfterCrossing' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#tupleConversionOnlyDemandAndBoundedUses()` | test.ceylon:1:39: error: Unsupported JVM scalar type: [Integer+ | Tuple conversion only demand and bounded uses. Also checked located rejections and unpublished outputs. Baseline source line 1331. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.tupleConversionOnlyDemandAndBoundedUses' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#tupleConversionUsesCheckedOwnerAndNativeCopyRules()` | test.ceylon:4:48: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Checked Sequence and ArraySequence source mappings, zero-copy native backing where permitted, ordered pulls and failure on empty conversion. Baseline source line 1170. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.tupleConversionUsesCheckedOwnerAndNativeCopyRules' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#tupleLetEvaluatesOnceAndBindsCheckedPositionsWithoutReadingHalves()` | test.ceylon:3:12: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Expected output `rhs\n0\n1\n2\n3\n4\n5\n8\ntag\n-1…`. Baseline source line 14. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.tupleLetEvaluatesOnceAndBindsCheckedPositionsWithoutReadingHalves' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#tupleReversalUsesOriginalViewAndDefersTerminalReads()` | test.ceylon:2:56: error: A fixed Tuple requires a supported read, traversal, or direct typed helper | Identity on reversal restoration and delayed terminal demand and failure. Baseline source line 631. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.tupleReversalUsesOriginalViewAndDefersTerminalReads' --offline --console=plain --max-workers=4` |
| `TupleCompilerTest#tupleSplitUsesOriginalPairOrderAndPreservesPhysicalHalves()` | test.ceylon:1:22: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Physical prefix/suffix identities and original split order, including overflow before publication. Baseline source line 128. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.TupleCompilerTest.tupleSplitUsesOriginalPairOrderAndPreservesPhysicalHalves' --offline --console=plain --max-workers=4` |

**Variadic arguments, callable transport, and defaulting (5 cases)**

| Case | Candidate diagnostic | Original expected result | Gradle selector |
| --- | --- | --- | --- |
| `CompileCommandTest#isolatedComparableUnitAndRejectedPublication()` | test.ceylon:224:39: error: Defaulted and sequenced parameters are unsupported | Matched the fixture's located rejection diagnostics and kept rejected applications unpublished. Baseline source line 9777. | `.\gradlew.bat :cli:test --tests 'org.eclipse.ceylon.fenix.cli.CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain --max-workers=4` |
| `CallableCompilerTest#listedNonemptyVariadicKeepsTypedFirstAndReplaysSavedValues()` | test.ceylon:3:38: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `7\nfixed\nsingle\nbody\n2\n2\n2\n14\nfixed\nfirst…`. Baseline source line 231. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.CallableCompilerTest.listedNonemptyVariadicKeepsTypedFirstAndReplaysSavedValues' --offline --console=plain --max-workers=4` |
| `CallableCompilerTest#listedVariadicUsesEmptyTailWithoutANonemptyCall()` | test.ceylon:2:44: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Listed variadic uses empty tail without a nonempty call. Baseline source line 197. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.CallableCompilerTest.listedVariadicUsesEmptyTailWithoutANonemptyCall' --offline --console=plain --max-workers=4` |
| `CallableCompilerTest#variadicSpreadForwardsSavedTailsAndKeepsArgumentOrder()` | test.ceylon:15:23: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Expected output `fixed empty\nempty\nbody\n10\nbody\n2\n2\n24\nbody\n3…`. Baseline source line 288. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.CallableCompilerTest.variadicSpreadForwardsSavedTailsAndKeepsArgumentOrder' --offline --console=plain --max-workers=4` |
| `CallableCompilerTest#variadicSpreadRejectsOtherOperandAndTargetShapes()` | bad.ceylon:1:68: error: Unsupported JVM scalar expression: QualifiedMemberExpression | Variadic spread rejects other operand and target shapes. Baseline source line 352. | `.\gradlew.bat :jvm:test --tests 'org.eclipse.ceylon.fenix.jvm.CallableCompilerTest.variadicSpreadRejectsOtherOperandAndTargetShapes' --offline --console=plain --max-workers=4` |

#### Absent, renamed, and added case IDs

- Retired packaging case `jvm LanguageLibraryBuilderTest#rejectsUnverifiedComparisonRuntimeBeforeEmission(Path)`. Comparison profile entry-set and profile-specific publication check. Native class-entry rejection remains in rejectsModifiedNativeBindingsBeforeEmission. The comparison execution witnesses remain in CompileCommandTest. Candidate replacement status is **passed**.
- Retired packaging case `jvm LanguageLibraryBuilderTest#rejectsUnverifiedOrderingRuntimeBeforeEmission(Path)`. Ordering profile entry-set and profile-specific publication check. Native class-entry rejection remains in rejectsModifiedNativeBindingsBeforeEmission. The ordering execution witnesses remain in CompileCommandTest. Candidate replacement status is **passed**.
- Renamed coverage `cli CompileCommandTest#rejectsBoxedSliceChangesCollisionsAndUnsupportedArguments()` is exercised by `rejectsUpstreamArchiveChangesCollisionsAndUnsupportedArguments()` (**passed**).
- Added case `cli CompileCommandTest#checkedOriginalMapBodyRunsBesideUpstreamRefinements()` (**passed**).
- Added case `cli CompileCommandTest#checkedPipelinePreservesNestedAndDirectCallbackTraces()` (**passed**).
- Added case `cli CompileCommandTest#nativeClassNameArchiveLinksThroughPublicCliWithVerifiedOwner()` (**passed**).
- Added case `cli CompileCommandTest#rejectsUpstreamArchiveChangesCollisionsAndUnsupportedArguments()` (**passed**).
- Added case `cli CompileCommandTest#upstreamMapKeepsPublicAndPrivateStreamBoundaries()` (**failure**).
- Added case `cli CompileCommandTest#upstreamMapUsesTheOriginalDefaultForSourceReceivers()` (**failure**).
- Added case `jvm LanguageLibraryBuilderTest#checkedSourceGraphRetainsRefinementsAndOperators(Path)` (**passed**).
- Added case `jvm LanguageLibraryBuilderTest#executesThePinnedNativeBodyFromTheBuiltArchive(Path)` (**passed**).
- Added case `jvm LanguageLibraryBuilderTest#rejectsModifiedNativeBindingsBeforeEmission(Path)` (**passed**).

Complete projects contain 2 retired packaging cases, 1 renamed case, and 0 unaccounted absent cases. 0 baseline IDs lack complete candidate evidence.

#### Class totals

| Project | Test class | M23 cases | M24 cases | M24 failed or errored | M24 skipped |
| --- | --- | ---: | ---: | ---: | ---: |
| cli | `CompileCommandTest` | 90 | 95 | 45 | 0 |
| cli | `JavaDependencyCommandTest` | 2 | 2 | 0 | 0 |
| cli | `ParseCommandTest` | 9 | 9 | 0 | 0 |
| cli | `TypecheckCommandTest` | 11 | 11 | 0 | 0 |
| cli | `TypecheckReportsTest` | 3 | 3 | 0 | 0 |
| jvm | `CallableCompilerTest` | 29 | 29 | 4 | 0 |
| jvm | `CompilerPhaseTest` | 3 | 3 | 0 | 0 |
| jvm | `ConditionalExpressionCompilerTest` | 17 | 17 | 1 | 0 |
| jvm | `EntryStreamCompilerTest` | 15 | 15 | 2 | 0 |
| jvm | `GenericCallableCompilerTest` | 15 | 15 | 0 | 0 |
| jvm | `GenericReferenceCompilerTest` | 45 | 45 | 6 | 0 |
| jvm | `InstanceStateCompilerTest` | 14 | 14 | 0 | 0 |
| jvm | `InterfaceChainCompilerTest` | 6 | 6 | 0 | 0 |
| jvm | `InterfaceImplementationCompilerTest` | 8 | 8 | 0 | 0 |
| jvm | `InterfacePropertyCompilerTest` | 7 | 7 | 0 | 0 |
| jvm | `JavaInteropCompilerTest` | 23 | 23 | 0 | 0 |
| jvm | `JvmCompilerTest` | 37 | 37 | 1 | 0 |
| jvm | `LanguageLibraryBuilderTest` | 6 | 7 | 0 | 0 |
| jvm | `LoopCompilerTest` | 24 | 24 | 12 | 0 |
| jvm | `NullableTextCompilerTest` | 7 | 7 | 0 | 0 |
| jvm | `OriginalAndOrCompilerTest` | 2 | 2 | 0 | 0 |
| jvm | `OriginalNotCompilerTest` | 4 | 4 | 0 | 0 |
| jvm | `OutputPublicationTest` | 8 | 8 | 0 | 0 |
| jvm | `PairedStreamCompilerTest` | 32 | 32 | 23 | 0 |
| jvm | `ReferenceObjectCompilerTest` | 30 | 30 | 0 | 0 |
| jvm | `SequenceCompilerTest` | 24 | 24 | 23 | 0 |
| jvm | `StreamCompilerTest` | 21 | 21 | 16 | 0 |
| jvm | `TextPredicateCompilerTest` | 4 | 4 | 0 | 0 |
| jvm | `TupleCompilerTest` | 26 | 26 | 15 | 0 |
| typechecker | `ParserTest` | 27 | 27 | 0 | 0 |
| typechecker | `BootstrapTest` | 7 | 7 | 0 | 0 |
| typechecker | `OriginalAndOrTest` | 3 | 3 | 0 | 0 |
| typechecker | `OriginalNotTest` | 2 | 2 | 0 | 0 |
| typechecker | `SourceNamesTest` | 1 | 1 | 0 | 0 |
| typechecker | `StreamProtocolTest` | 55 | 55 | 0 | 0 |
| typechecker | `TypecheckerTest` | 10 | 10 | 0 | 0 |
| typechecker | `VerifiedLanguageDescriptorsTest` | 2 | 2 | 0 | 0 |
| typechecker | `VerifiedLanguageSourceSetTest` | 3 | 3 | 0 | 0 |
| typechecker | `JavaCheckingTest` | 5 | 5 | 0 | 0 |
| typechecker | `JavaInputsTest` | 8 | 8 | 0 | 0 |
| typechecker | `JavaMetadataTest` | 3 | 3 | 0 | 0 |
| typechecker | `JavaPolicyTest` | 48 | 48 | 0 | 0 |

### M24 final independent review and merge decision

The independent reviewer approved the bulk retirement criterion on frozen `1c37cdae`. The two earlier review rounds removed remaining Range and sequence implementations, detached ordinary member admission from method-name inventories, and identified the public/private carrier regression in the packaged ballot tally. On the final candidate the reviewer exercised the ballot fixture with empty, repeated and Unicode inputs, inspected the emitted virtual call and confirmed upstream owner origins. A separately typed String-Iterable identity relay preserved spaces, empty arguments and emoji across the same public carrier. Original native className and the test-side checked map body also passed. No remaining live ordinary-operation helper or moved name selector was identified in the reviewed backend.

**Merge recommendation: hold.** The clean suite leaves 148 active failures out of 702, with no skips. All 1,960 frozen inputs and the three pinned runtime JARs matched before and after the sibling-free run. The reviewer accepted the timing analysis and required changes for merge readiness. The branch remains unmerged. [Final regression index](#m24-candidate-3-regression-index) · [Runtime growth review](development-feedback.md#2026-12-02-bootstrap-m24-bulk-retirement)

### 2026-12-02 M24 checked private Iterable defaults

The first recovery increment selected checked private Iterable defaults before
inherited default-argument dispatch. Six independent stream cases used bodies
that the scalar backend could already lower, including `size` and its checked
call to `count`, the `any` and `every` loops, generic `fold` and saved callables.
The runner-up, inherited default arguments and retained callable arities,
had six diagnostics around `Binary.set`, with repeated coverage of the same
numeric protocol or compound witnesses. The initial expectations included
restoring the six stream cases while preserving the packaged upstream calls
and the existing sequence and tuple diagnostics.

The compiler selects the checked refinement slot of a private receiver, then
walks the original checked body to discover its member dependencies. It skips
annotations. Ordinary body lowering and virtual dispatch still handle each
selected declaration. Source class ancestry and the same checked base criteria
used by upstream iteration lowering determine whether a source class uses the
private owner. Calls selected for authenticated public result slots keep that
route, including calls whose receivers require a bridge from a private literal.
The String bridge forwards existing Ceylon String boxes and the Finished
singleton and boxes Java Strings once.

The stock JDK witness checks `size` dispatch to a source `count` override and
the independent `longerThan` loop with early exit and exhaustion. It verifies
three original declaration locations in `Iterable.ceylon`. The packaged ballot
case also executes `{"a", "a"}.frequencies()` and checks the value `2`. Candidate
3 compiled that literal call, but executing it tried to cast an already-boxed
Ceylon String to a Java String. The first recovery draft incorrectly tried to
lower its original body privately. Matching the application call route during
demand selection removed the compiler regression, and forwarding the existing
box addresses the separate execution bug in the same path.

The preserved `originalFoldExecutes` and `m32OnlyProgramsDoNotSelectFold`
assertions expect 5 and 6 default bodies, respectively. Their samples now reach
those assertions with 1 and 2 bodies. The old policy eagerly selected `empty`,
`any`, `every` and `each`. The fold sample still checks its complete execution
oracle before failing the body count. The sparse selection leaves both gates
open pending a decision about their coverage of the former private layout.

`upstreamMapUsesTheOriginalDefaultForSourceReceivers` now reaches conversion
from private `Iterable<Integer?>` to the authenticated public result. The
mixed public/private witness also exposes missing checked first/last getter
transport and the reverse conversion into a private exact stream. Both remain
open with their original assertions.

The second frozen tree `487a09c5b36e4c9ab5f19f977227e2bfa66849cc`
passed 561 of 703 cases in the sibling-free clean run. Candidate 3 passed
554 of 702. Six previously failing JVM cases now pass, the new private
dispatch witness passes, and every candidate 3 passing case still passes.

| Recovered `StreamCompilerTest` case | Preserved execution |
| --- | --- |
| `foldEffectsEmptyIdentityAndRetainedTransport` | Callback and receiver order, empty identity and retained fold |
| `nullableReferenceResultsNarrowStoreCaptureAndRetain` | Null payloads, narrowing, storage and capture |
| `numericPayloadBitsAndVirtualOverrides` | Exact numeric payloads, private cursor transport and virtual default dispatch |
| `ordinaryGenericMembersAndAlphaRenamedOverrides` | Checked generic applications and source overrides |
| `retainedStreamArgumentsKeepExactLogicalApplications` | Exact checked stream and callable arguments |
| `traceShortCircuitLoopElseAndNestedTransfers` | Predicate order, short-circuiting, loop `else` and nested control transfers |

The reviewer also supplied a public `frequencies()` call directly on a
comprehension over an empty private source with a user-defined element.
The frozen public CLI compiled it using the three pinned JARs. `javap`
showed `invokeinterface` of `ceylon.language.Iterable.frequencies`, and
the stock JDK verified the classes, exited zero and printed `0`.
[Probe source, compiler transcript and launch result](<E:/fenix-validation/bootstrap-m24-private-defaults-round-2-20261202/evidence>)

The 142 failing cases include both body-count gates and the unresolved
carrier, collection, sequence, tuple, range, defaults, independent-library
and native runtime families. The 78 Product and 46 Linked production files
remain deleted relative to M23. All tracked Ceylon sources and the existing
test assertions are preserved. [All 142 current reproducers](<E:/fenix-validation/bootstrap-m24-private-defaults-round-2-20261202/evidence/regression-index.md>) · [Clean suite and timing comparisons](development-feedback.md#checked-private-iterable-defaults-recovery)

#### Independent approval of the private default recovery

The independent reviewer approved the second frozen tree. Review verified
the six recovered cases, public CLI call ownership, raw and boxed String
transport, Finished identity, and the timing comparison. The validated
compiler and test inputs matched the working tree before closure. This
approval closes the private default recovery. The remaining 142 failures
keep M24 open and the branch on hold.

### 2026-12-02 M24 inherited defaults and bound callable arities

The next recovery started from `fa14e118`. The frozen index showed six
failures led by defaulted parameter or retained callable diagnostics.
Most use the original `Binary.set` declaration or source implementations
of its slot. A larger group of roughly 34 sequence diagnostics still
depends on several distinct capabilities, including representation, native
copying and checked slice bodies. Inherited defaults were selected first
because the existing positional defaults, written-argument ordering and
finite callable lowering provided a shared path that could recover the
six cases without reintroducing a retired builder.

The compiler emits each original default expression with its formal or
overridable method. A call maps its selected parameter to the root slot by
position. It evaluates the receiver once, evaluates explicit arguments in
written order, evaluates omitted defaults in formal order using the earlier
values, then invokes the method virtually. Retained methods capture the
receiver once and use the exact finite arities of the checked callable.
Native numeric references use their existing authenticated slots for the
same checked arities.

The public CLI witness independently exercises a source interface with
three finite arities, two defaults that depend on earlier arguments, a
refinement with renamed parameters, a named call written out of formal
order, and an omitted-argument call on the concrete refinement. It runs
alongside the two authenticated Byte arities against the upstream JARs.
The preserved Binary witnesses independently run the original default
and `clear` delegation, observe the source override, and check original
source mappings. The first implementation tried to place a private boxed
Integer in an erased slot whose existing implementation expects Java
boxing. Reusing the protocol's primitive carrier preserved the existing
dispatch and the test that requires no unrelated numeric boxes.

The final focused run passed the six previously failing cases, the new
CLI witness, and both selected top-level default controls. Existing
rejections of defaulted constructors and nonvirtual member declarations
remain covered. [Focused wrapper and XML](<E:/fenix-validation/bootstrap-m24-inherited-defaults-20261202/evidence/focused-round-2>)

Frozen tree `c715e90e3fa97e33b7e1f80483b9531cae53b1c8` recovered all six
prior failures in the clean suite. It also exposed four preserved tests
that require rejection of the new valid inherited default calls.

| Recovered case | Scope |
| --- | --- |
| `GenericReferenceCompilerTest.binaryRetainedDefaultsAndNativeViewsExecute` | Bound Binary and native scalar callables |
| `GenericReferenceCompilerTest.integralBodiesRenderOnlyTheirErrorPathAndKeepOrigins` | Original integral behavior and source origins |
| `GenericReferenceCompilerTest.numericalProtocolsAcceptanceExecutes` | Original numeric protocols and dispatch |
| `GenericReferenceCompilerTest.sourceBinaryDefaultSlotsAndEnumerableOverridesExecute` | Private source override, retained arities and explicit bypass |
| `JvmCompilerTest.protocolDemandOmitsDocumentationEdgesAndNativeInputs` | Original Binary slots and source positions without unrelated boxes |
| `CompileCommandTest.isolatedComparableUnitAndRejectedPublication` | Isolated CLI source execution and existing publication rejections |

The conflicting cases are `ReferenceObjectCompilerTest.omittedDefaultFormalInterfaceArgumentIsUnsupported`,
`InterfaceImplementationCompilerTest.defaultedInheritedTargetsDiagnoseBothReceiverKinds`,
`CompileCommandTest.omittedDefaultFormalInterfaceArgumentIsExitOne`, and
`CompileCommandTest.omittedDefaultInheritedImplementationIsExitOne`.
The frozen standalone CLI compiled the same formal declaration in both
source orders and stock Java verified and printed `x` for each. The same
inherited implementation produced `x` through both interface and concrete
receivers. Each compile and launch exited zero. All four original
assertions and all tracked Ceylon sources remain intact. [Exact case reports](<E:/fenix-validation/bootstrap-m24-inherited-defaults-20261202/evidence/regression-index.md>) · [Replay results](<E:/fenix-validation/bootstrap-m24-inherited-defaults-20261202/evidence/legacy-assertion-replay.json>)

#### Independent approval of inherited defaults

The independent reviewer approved the checked inherited defaults and
finite bound callable arities. The approved compiler and test inputs
matched the frozen tree before closure. Review accepted the matched
timing evidence, the source and native dispatch witnesses, and the
replay of the four preserved rejection assertions. The branch remains on
hold with 140 reported failures.

### 2026-12-02 M24 nullable Iterable, Iterator and Callable transport

This recovery started from inherited-default closure `e217879f` and its
140 reported failures. The two retained mixed map programs were the
strongest shared target because they failed on the same public and
private carrier boundaries. Contextual public Sequential construction and
the original collection bodies remained the next larger group. The
separate lazy map case needs its original body source mapping in both
embedded and linked outputs.

Public parameter carriers follow the checked declaration's nullable
Integer Iterable and compatible scalar Callable parameters. A helper
keeps that calling convention when its body delegates, returns the
receiver, or uses private operations. It initializes private logical
parameter bindings before executing its body. Authenticated upstream
slots can read the original public receiver. The bridge opens a cursor on
demand, keeps null distinct from the Finished singleton, and retains the
actual receiver when it returns through a compatible carrier. Checked
source refinements and forwarded read slots preserve virtual dispatch.
The original open element getter uses the producer's checked absence
type when executing its assertion.

The preserved source-receiver map witness verifies the exact public
Iterable and Callable parameters, its authenticated virtual `map` slot
and the upstream implementation owner. The mixed private/public witness
passes its original complete execution trace. The independent fold
witness checks the same JVM signature for a direct helper and its relay,
the actual refined fold and element getters, a private nullable cursor,
and the restored receiver after a round trip through the public carrier.
The retained relay call also crosses the checked function-value boundary.
The witness includes a listed nullable producer, private `each`, a
filtered comprehension, constructor and property traversal, an indirect
call, a captured lambda result, and a call that omits an inherited default.

Independent review found that an early iterator-only adapter discarded
source refinements, a global guard rejected a plain producer when an
unrelated override existed, and a reverse wrapper discarded the private
source after a round trip. The verified stock JDK replays now preserve
the getter and fold overrides, accept the unrelated source declaration,
and stop at the original open, pull or callback exception. Private
logical bindings also preserve the outputs of the six private-context
probes. [Twelve exact review probes](<E:/fenix-validation/bootstrap-m24-nullable-iteration-round-3-20261202/evidence/reviewer-probes/summary.json>)

Frozen validation reports 138 remaining failures. The two existing
map tests are the only status changes since `e217879f`. The unchanged
lazy map test still requires execution at original `Iterable.ceylon:409`
in both linked and embedded applications. [All current reproducers](<E:/fenix-validation/bootstrap-m24-nullable-iteration-round-3-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#nullable-iterable-iterator-and-callable-transport)

#### Independent approval of nullable stream transport

The independent reviewer approved frozen tree
`131193cd22e51a34c8ef7f781da962b5929c287e` in round 3. The compiler and
test blobs in the closure match that frozen tree. The twelve review
sources also passed with the frozen CLI and stock JDK verification.
The branch remains on hold with 138 reported failures.

### 2026-12-02 M24 checked Iterable materialization

The next recovery starts from `61b0a1a5`. Of the 138 remaining failures,
48 involve Iterable materialization, including 34 that first diagnose
the original body or its application. The best isolated existing case
for recovering an entire test is `variadicSpreadForwardsSavedTailsAndKeepsArgumentOrder`.
It materializes a listed stream once, then forwards and replays its saved
sequence. Several other cases also need independent Tuple, collection,
range or callable support. Contextual public Sequential literals are the
runner-up because they address one standalone CLI case directly.

The predicted executable path starts at the checked Iterable default,
reuses the existing Array constructor to drain a single cursor, checks
the original absent-type assertion for an empty result, and invokes the
original ArraySequence initializer and iterator refinement for nonempty
storage. The first independent controls are listed materialization and a
source producer that yields a nullable value before finishing. Empty
identity, nonempty assertion provenance, one acquisition and independent
sequence replay distinguish the original checked path from a substituted
collection routine.

#### Packaging expectations found by source inspection

`CompileCommandTest.copyRuntimeFixture` at lines 52–59 builds one
`language.jar` and copies its bytes to each requested location.
`linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders` at
line 1430 requires the application's `ceylon/language/Integer.class`.
Lines 1456–1457 require all classes in the supplied archive to be absent
from both the application directory and its JAR. The relocated observer
used by `linksIndependentIteratorLibrariesAndJavaProducer` at lines
8864–8912 requires `Integer`, `Iterator`, `Finished` and `finished_` to
load from that same archive. The first expectation checks sentinel
identity across loaders. The second checks `42`, null, and two Finished
results from independent callers. Their ownership assertions impose
conflicting requirements on the same runtime archive. [Shared fixtures and assertions](../../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java) · [Relocated observer](../../cli/src/test/resources/programs/language-slice/iteration/IterationObserver.java)

`linkedComparisonBatchExitRunsInClassesAndJars` requires successful
`className(smaller.reversed)` and external Comparison ownership at
lines 4104–4119. Lines 4139–4153 copy those same bytes under two other
names, require an embedded Comparison source map and expect that same
expression to be rejected. The compiler authenticates capabilities from
archive contents. The assertions require different behavior from
byte-identical inputs. Both sets of assertions remain in the suite.
[Comparison archive and source assertions](../../cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java)

#### Checked initializer and cursor recovery

Demand from selected checked bodies follows the actual Array and
ArraySequence constructor targets. The original Iterable default
materializes by opening one cursor and copying each item through the
native Array boundary. A completed empty traversal runs the original
absence assertion and returns the canonical value. The original
ArraySequence class uses the common checked class and initializer
lowering, delegates indexed access and traversal to its Array, and
reuses the backing across independently opened cursors. The same class
lowering initializes an ordinary source class with its parameter field
declared in the body and its own assertion.

The focused wrapper passed all six selected cases in 19.746 seconds.
Their coverage includes the preserved saved-tail variadic test and the
new original materialization witness. The new witness checks the
original source-map entries, canonical empty and existing Sequence
identity, nullable and definite projections with identical present
payloads, virtual dispatch, independent replay and original assertion
failures. The stock CLI source-origin probe used both an ordinary name
and the exact internal ArraySequence resource name as a user display
path. Both compiled and printed `1` and `2` with JVM verification.
[Focused results and stock CLI proof](<E:/fenix-validation/bootstrap-m24-checked-materialization-20261202>)

The follow-up selected the native Array indexed read from the checked
Array declaration at each use. The focused JDK replay printed `3`,
`5`, `-1`, and `-1` for the two in-bounds indices, a negative index and
the maximum Integer index. Embedded and pinned-runtime applications
both verified. The final focused wrapper passed nine tests, including
all four recovered variadic cases and the earlier upstream map and
fold controls. The verified original execution here belongs to the
application-embedded implementation. Publishing the full checked
collection bodies through a Fenix-built public archive remains open.
[Final focused results](<E:/fenix-validation/bootstrap-m24-checked-materialization-round-2-20261202/focused>)

Frozen validation reports four recovered variadic cases and 134
remaining failures. The same compiler verified eight standalone stock
Java program launches, the ordinary and colliding source-name launches,
and an executable JAR containing the embedded original default.
The false nonempty program stopped after one open and its first pull
with the original assertion message. Both projected streams yielded
`7`. Their checked element metadata remained nullable and definite,
respectively. [Current reproducers](<E:/fenix-validation/bootstrap-m24-checked-materialization-round-2-20261202/evidence/regression-index.md>) · [Stock CLI and executable evidence](<E:/fenix-validation/bootstrap-m24-checked-materialization-round-2-20261202/evidence/stock-probes>) · [Clean suite](development-feedback.md#checked-iterable-materialization)

#### Independent approval of checked materialization

Independent review approved frozen tree
`b60ca063e708a982861a5c4f5966cd816971e07d`. The closure's compiler and
test blobs match the reviewed tree. The original implementation,
constructor assertion, source positions and checked element metadata
passed the focused and frozen probes. The branch remains on hold with
134 reported failures.

### 2026-12-02 M24 applied generic function calls

This recovery starts from `2f84c889`. All 48 prior failures that
mentioned `Iterable.ceylon:281` now reach later checks. The strongest
shared recovery is direct invocation of generic functions whose
stream and callback types depend on their checked type arguments.
The first predicted recoveries are paired predicate short circuit,
the typed fold accumulator and effect-only paired callbacks. The
nullable heterogeneous case also depends on retaining multiple checked
signatures with different element nullability. List position queries
are the runner-up because the nearest preserved case also requires
original List delegates and native indexed access.

The existing paired functions already contain the required cursor
order, short circuit and callback logic. The predicted compiler change
is to lower that checked code under the invocation's concrete applied
types and reuse an existing body when those applications match. An
independent source function with changed names and a forwarding or
recursive call will exercise the same capability. Earlier rejection
messages that name individual paired operations remain in the suite.

A direct checked call combines the target's formal substitution with
its enclosing application. The compiler retains a single body for each
resolved signature and discovers transitive applications while lowering
that body. The caller evaluates named operands in written order before
passing them in parameter order. Recursive calls with equal applications
reuse the existing body. Nullable widening can reach a stable signature.
Unbounded expansion through nested nominal type arguments yields a
located diagnostic before publication.

Ten focused cases passed in 24.154 seconds. The four complete paired
witnesses exercised the original predicate, accumulator and effect-only
bodies, source positions and five distinct heterogeneous callback
signatures. The independent source witness exercised named argument
order, inferred and explicit calls, forwarding, recursive reuse,
nullable widening and an expanding type diagnostic. Stock CLI launches
under `java.base` and `-Xverify:all` printed the same trace with an
embedded runtime and with the pinned upstream JARs.
[Focused and stock CLI evidence](<E:/fenix-validation/bootstrap-m24-applied-generic-functions-20261202>)

The first frozen comparison also recovered original `findPair` search
and exhaustion. The retained unzip rejection exposed a diagnostic
location gap. An unsupported original body reported its failure in the
library source, while the existing grouped test expects a diagnostic
at each rejected caller. The follow-up reports both the checked body
failure and its invocation sites, including typed calls through a
generic relay. No paired assertion changed. The corrected focused run
passed 13 tests, including the preserved grouped rejection. A second
focused run checked the final maintained transitive diagnostic fixture
and the grouped rejection. [Final focused evidence](<E:/fenix-validation/bootstrap-m24-applied-generic-functions-round-2-20261202/focused>)

#### Independent approval of applied generic calls

Independent review approved frozen tree
`4ef620995b50d35e4dbf6d34ad9a84f49d9c78b1`. The closure's compiler and
test blobs match the reviewed tree. Five preserved paired cases recover
and every prior passing case still passes. The reviewed stock probes
verified nominal growth rejection, recursive and forwarded applications,
named argument order, executable packaging, and embedded and pinned
runtime execution. The branch remains on hold with 129 reported failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-applied-generic-functions-round-2-20261202/evidence/regression-index.md>) · [Stock probes](<E:/fenix-validation/bootstrap-m24-applied-generic-functions-round-2-20261202/evidence/stock-probes>) · [Clean suite](development-feedback.md#applied-generic-function-calls)

### 2026-12-02 M24 inherited List position queries

This recovery starts from `796bbfc5`. The strongest bounded target in
the 129 remaining cases is `positionQueriesDemandTheirOriginalDelegates`.
It compiles two independent applications to distinguish an existing null
element from an absent position and to verify the original backwards
lookup of `9`. Broader stream and CLI witnesses also require additional
sequence operations such as slicing. Stored Span and Measure values are
the runner-up because they also depend on generic superclass support
and escaping anonymous cursor bodies.

The predicted path follows each checked query declaration and resolves
its virtual requirements against the executable sequence owners. The
correspondence key is Integer after List inheritance. The size and last
index requirements resolve through the concrete owners. The backwards
lookup reaches the checked Array read, while the position membership
query needs no indexed read. An independent retained receiver will
exercise binding, virtual dispatch, evaluation order and null data.

The compiler derives each admitted slot from the checked List member
and its refinement. It resolves the receiver's concrete requirements
before lowering the checked bodies. The private ArraySequence owner
supplies its original size, iterator and indexed delegates. An exact
Empty read selects only Empty's body even with an unrelated materialized
sequence in the same application. A definitely nonempty receiver uses
the nonempty interface and can reach Sequence's original last index.
The existing fixed Tuple emits a cardinality implementation when the
private interface requires that method.

The preserved delegate witness now passes both independent compiles.
Its source maps retain `List.ceylon:126` and `List.ceylon:100` in their
respective programs and `ArraySequence.ceylon:35` in both. The reverse
lookup also maps the native delegate to `Array.ceylon:95`. The membership
program omits that indexed delegate. An independent user source override
and retained references verify one receiver evaluation per reference,
then operands in written order, null membership, absent positions,
extreme indexes, and an unrelated same-named source method.

Review found that a private materialized sequence can retain upstream
scalar boxes when pinned libraries are present. Direct and retained
calls now share a result conversion that checks the actual box and
preserves null and source references. The packaged CLI witness combines
public String traversal with private Integer, String and Boolean
position results and a heterogeneous nullable union. Independent
probes also verified Float and Byte unions. The pinned String bracket
read on `process.arguments` alone produced the same backend failure on
the approved predecessor and the initial List candidate. The packaged
control uses public size and iteration, which both compile and execute.

Further review exercised an inherited forward lookup on exact Empty.
That checked List body calls the Empty indexed refinement. The compiler
now records the receiver surfaces of each resolved checked body. The
same inherited body can serve both exact receiver surfaces. A separate
actual override still owns its receiver's method. The witness verifies
both combinations with an unrelated ArraySequence and fixed Tuple in
the respective programs. An exact Empty forward lookup maps to
`List.ceylon:82` and `Empty.ceylon:32` without reaching `Array.ceylon:95`.

#### Independent approval of inherited List position queries

Independent round 4 review approved frozen tree
`6f7059f94af3a190195836658b7197d733bd75ae`. The closure's compiler and
test blobs match the reviewed tree. The candidate recovered the
preserved position-query case and passed both added regressions. All
earlier passing cases still pass. The branch remains on hold with 128
reported failures. [Current reproducers](<E:/fenix-validation/bootstrap-m24-list-position-queries-round-4-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#inherited-list-position-queries)

### 2026-12-02 M24 checked local and anonymous objects

This recovery starts from `e1d7cc81`. Of the 128 remaining cases, the
strongest shared target is the original lazy `mapPairs` implementation.
Two preserved cases exercise separate checked absence applications and
the retained producer's open, pull, mapping and failure order. Public
contextual Sequential construction is the runner-up with one directly
affected CLI case.

The paired implementation's closed `Absent` type arguments first need
to pass the existing applied function path. The original local iterable
and its nested cursor should then lower through ordinary checked object
state and methods. Each construction needs stable captured inputs and
fresh fields. The original body controls the two acquisitions, short
circuit and later pulls after exhaustion. An independent source example
will exercise both a named local object per declaration execution and
an escaping anonymous expression with mutable state and nested captures.

Named local definitions and anonymous expressions now use the same
checked state, method and initialization lowering as other objects.
Each evaluated construction allocates its own state. The constructor
stores resolved captures before it evaluates the source initializer
in order. References to the local name from within its body resolve to
the current instance. Nested bodies read captured enclosing instances
for private state, getters and virtual calls, including from lambdas.
Only executable interface obligations and transitively used member
bodies need emission for the private class.

Both preserved paired cases pass. Four checked absence applications
retain distinct generated owners and keep construction separate from
opening inputs. The original source replays independent cursors,
short-circuits the paired pulls, and preserves later pulls and the
original staged failures. Source positions for acquisitions, cursor
guards, mapper invocation and Finished still come from `pairs.ceylon`.
The independent source test verifies lexical self identity, capture
through two enclosing objects, mutable cursor state and an initializer
failure before its following eager field initializer.

The pinned-runtime packaged witness uses the checked private Iterable
override's Iterator result carrier. The existing public boundary then
adapts its new cursor lazily, preserving independent opens and Finished.
Pinned original `mapPairs` still diagnoses its return boundary. That
case additionally needs to preserve the concrete payload boxing
convention when reversing a public cursor view inside an original
library body.

The early syntax pass still rejects a named object declared directly
inside a class or interface body. The follow-up restores the two
preserved presemantic diagnostics for that shape. Two other preserved
cases expect local block syntax to fail. The callable barrier test
contains an untaken lambda branch with `object bad {}`. The corrupt
bootstrap test expects `object box {}` inside `run` to fail before the
deliberately damaged bootstrap is read. That local declaration now
reaches bootstrap initialization and the CLI returns the corruption
diagnostic. The unrelated generic/opaque cases still reject. Independent
corruption probes retained the syntax refusal for direct object members
and verified the expected missing, changed bootstrap and changed native
resource errors without publishing an application. Both tests retain
their original assertions.

#### Independent approval of checked local and anonymous objects

Independent round 3 review approved frozen tree
`216362ead1657b27a0bc2b32f5747ea0be6ebc5a`. The closure's compiler and
test blobs match the reviewed tree. It recovered both original paired
cases and passed both added tests. The two differing
rejection expectations account for the only prior cases that stopped
passing. The branch remains on hold with 128 reported failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-local-objects-round-3-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#checked-local-and-anonymous-objects)

### 2026-12-02 M24 fixed Tuple callable transport

This recovery starts from `6c51fabc`. Of the 128 remaining cases, the
strongest target is original `zipPairs` through the already executable
original `mapPairs` body. The next missing boundary is the callback's
closed ordered Tuple result. Its cursor consumer must receive the fresh
pair from each invocation and distinguish cursor exhaustion. Contextual
public Sequential literals are the runner-up with one direct CLI case.

The predicted change retains checked positional types through callable
parameters, results, lexical captures and indirect invocations. It can
reuse the existing fixed Tuple representation and cursor protocol.
Independent callbacks with different position order and nullability
will verify that an erased carrier does not lose the checked types.
The original Entry constructor reference presents a different boundary
and stays in the regression ledger while its requirements are traced.

A closed fixed Tuple callable retains the ordered logical types of its
positions. Existing dedicated Tuple construction provides its JVM
carrier. The checked use scan admits callable returns, positional
indirect arguments and captures for that fixed shape. Tuple cursor
returns use the same checked payload proof in application code and in
the applied original library body. The caller marshals a checked
argument to the applied parameter carrier before capturing it for a
named call. The same conversion boxes an Integer supplied to an
applied optional Integer parameter.

The original `zipPairs` witness executes the source callback at
`zip.ceylon:56` from the retained `mapPairs` cursor at `pairs.ceylon:50`.
It verifies independent opens, fresh Tuple identity per pull, ordered
effects and the shared Finished instance. An
independent fixture verifies four ordered callable signatures and
executes mutable local pair cursors through an indirectly invoked
callback. It also checks a retained Tuple argument, a nullable
position and a fallback supplied to an applied optional parameter.

#### Independent approval of fixed Tuple callable transport

Independent round 1 review approved frozen tree
`74ce81bcd46c1de11bda2b5a16e5ddcfa476e248`. The closure's compiler and
test blobs match the reviewed tree. It recovered the original `zipPairs`
case and passed the added independent fixture. All
earlier passing cases still pass. The branch remains on hold with 127
reported failures. [Current reproducers](<E:/fenix-validation/bootstrap-m24-tuple-callables-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#fixed-tuple-callable-transport)

#### Contextual checked constructor references

At 127 reported failures, the original `zipEntries` case is the leading
candidate. It reports eight refusals on Entry callable signatures in
the checked `mapPairs` body, then six dependent diagnostics. The
predicted gain is one existing test, with original
`zip.ceylon:32` and `pairs.ceylon:50` execution, fresh allocation per
pull and independent replay. An application-defined generic class
passed to a separately named typed helper will check the same
constructor value path. Existing rejections of constructor expressions
without an expected callable type serve as controls. Public Sequential
literals are the runner-up with one independent CLI case, whose first
blocked statement assigns `[]` to an explicit public String sequence.

Constructor arguments use the checked class application and exact
expected callable type. The existing closure path gives each invocation
the constructor's required operands in declaration order and converts
them to the same carriers as direct construction. The original Entry
constructor uses the existing checked private owner. An applied function
binds the closed callback signature before a nested cursor captures it.

Independent round 1 review approved frozen tree
`6a4cee33dd56623420e8c17d6fdbcaf0dd377a0e`. The maintained
`zipEntries` case now executes the original `zip.ceylon` body through
the original `mapPairs` cursor. It observes distinct Entry objects on
separate pulls, stable carrier identity and ordered independent replay.
The added generic constructor witness and existing constructor callback
controls pass. All earlier passing cases still pass, and the branch
remains on hold with 126 reported failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-contextual-constructors-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#contextual-constructor-references)

#### Contextual public Sequential literals and indexing

At 126 reported failures, the leading candidate is
`upstreamArgumentsKeepBoundariesAndOrderThroughCheckedHelpers`. Its
first failing statement initializes an explicitly typed `String[]`
with `[]`. The two later listed arguments and public indexed read use
the same checked sequence boundary. The predicted gain is one existing
CLI case, plus independent coverage of empty identity, source order,
nullable indexed results and mixed carriers. The runner-up is original
Iterable projection over pair streams. That route still needs executable
receiver and nonempty transport through its checked interfaces.

A checked String sequence boundary lowers empty syntax to the runtime's
Empty singleton and listed syntax to its Tuple factory. The compiler
authenticates both factories and the String boxing method in the pinned
classfiles. The private Tuple use proof recognizes these materializations
at the same checked boundaries. Bracket reads on the public sequence
invoke the authenticated List slot with a long index and unbox present
String data. The process argument path supplies its existing public
object to the same helpers.

Independent round 2 review approved frozen tree
`8f3ace9bff56b6c93a4b03a60d878efbfd42249e`. The maintained argument
boundary case now passes. The added packaged test verifies the runtime
Empty identity, the unchanged public argument object through a relay,
ordered element evaluation and a private Tuple in the same application.
Every earlier passing case still passes. The branch remains on hold
with 125 reported failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-public-sequential-round-2-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#contextual-public-sequential-literals-and-indexing)

#### Stored Integer spans from checked generic classes

At 125 reported failures, two independent saved-span cases give the
strongest bounded target. One loses the checked `Range<Integer>`
carrier at a function boundary. The other rejects the operator before
the original cursor can perform its first native offset check. The
prediction is that the checked factory and applied class hierarchy can
recover both cases while a standalone literal range loop keeps its
existing scalar lowering. An unrelated generic parent and child will
exercise the same inheritance machinery. The runner-up is original
Iterable projection over pair streams.

The checked operator calls the original `span` declaration with the
type argument from its frontend Range type. The same application
worklist lowers the named factory. The closed Range and Span class
bodies use the normal constructor and superclass path, including
eager field initialization. Checked native refinements resolve to
the substituted Integer receiver. The original anonymous Iterator
captures its enclosing instance and performs the native offset
test on pull.

The same class application worklist specializes an unrelated generic
hierarchy at Integer and Float. The same hierarchy also runs its
erased String and source-reference applications. A stored span and
an indexed private sequence can share the Iterable interface. The
partially selected span hierarchy exposes its checked Iterable
surface while the private sequence owns its indexed slots.

Three preserved rejection checks overlap the expanded capability.
The previously passing singleton and object group expects a generic
child with an applied generic superclass to be refused. An exhaustive
individual replay finds that arm executable and the other 19 arms
still report their expected located diagnostics. The CLI abstract
superclass test still executes its original successful program. Its
second compile now accepts a concrete child of `Parent<Integer>`,
which the prior assertion expects to fail. The already-failing
integer span rejection group includes mutable storage, retention of a
factory function and binding of a cursor factory. Each now runs
successfully when exercised. The other four arms still diagnose
unsupported transport or member use. The original assertions remain.

The first frozen candidate exposed the Iterable materializer for a
stored span. Independent review traced the inherited checked
`Sequence.sequence()` body, which returns its receiver. The
materializer instead pulled the cursor and overflowed before a
wide-span caller could proceed. The corrected candidate checks the
effective refinement on each available concrete applied receiver
before selecting a dispatch path. The current representation
supports the actual Span endpoint and iterator refinements. A use
that needs the inherited Sequence identity body receives a located
diagnostic in both direct and retained forms.

Independent round 2 review approved frozen tree
`630b4eb092b464830303b8594d93317dc356e1b8`. Both maintained saved
Span programs pass, including original-source maps and the native
first-pull overflow. The two added cases pass. The only two earlier
passing cases that fail do so at preserved assertions for the old
generic inheritance boundary. The branch remains on hold with
125 reported failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-stored-span-round-2-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#stored-integer-span-compilation)

#### Checked Measure construction and range unions

At 125 reported failures, two Measure cases are the leading
candidate. One verifies wrapping cursor traversal and the delayed
checked neighbour failure. The other verifies the Range complement
after Empty guards. The larger saved-measure case also tests empty
identity and independent replay, and includes a preserved assertion
about the former generated return type name. The predicted gain is
two complete cases. Original Iterable projection over pair streams
is the runner-up with one expected complete case.

The embedded implementation specializes the checked `measure` factory
and the original Measure and Range declarations. The factory evaluates
both arguments in written order and returns canonical Empty for
nonpositive size before constructing Measure. Its original cursor
keeps per-instance count and current value, advances through the
checked Integer successor slot, and retains Finished after exhaustion.
The checked `last` refinement calls native `neighbour` only when read.
Source-level positive and negative Empty guards and the checked
complement work across both original range implementations. The
carrier proof uses exact checked superclass applications and the
original private iteration slot. An unrelated applied source
hierarchy verifies the same nominal union narrowing and virtual
overriding with both Empty branches.

The maintained saved-Measure test reaches its exact stdout and then
fails at its preserved reflective lookup for the historical
`$integerRangeOrEmpty` carrier. A separate packaged observer verifies
that zero and negative lengths return the existing Empty singleton
and positive lengths allocate separate objects in the original range
hierarchy. The remaining grouped Measure rejection test preserves
three historical assertions that overlap with executable mutable
storage, saved factory references and saved iterator references. The
other ten inputs still report located diagnostics and publish no
application. Direct and retained `sequence()` uses that would need the
unrepresented inherited Sequence identity body also report located
diagnostics.

The first frozen run restored both target IDs. Its same-status
comparison found an exception in the old Span rejection batch.
The checked body reached an erased receiver inside a numeric shortcut
and attempted to select a native slot without the corresponding
primitive carrier. The corrected lowering requires the exact checked
numeric receiver carrier before lowering direct or retained methods
and getters. The old Span use still reports a source diagnostic.

Independent round 2 review approved frozen tree
`c5856a037970ca26f611540c0f2364da62d2d402`. Two preserved Measure
cases recover and both added controls pass. The only diagnostic
category change among the remaining failures is the saved-Measure
reflection assertion after its successful execution. Review also
replayed the full seven-arm Span rejection group and verified the
corrected compiler reports located diagnostics for the rejected arms.
All tracked Ceylon source and the public language API are preserved.
The branch remains on hold with 123 failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-stored-measure-round-2-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#stored-integer-measure-compilation)

#### Checked adjacent Iterable pairs

At 123 reported failures, the leading candidate is the original
adjacent-pair Iterable getter. Two maintained JVM cases independently
exercise acquisition and repeated cursor pulls, and ordinary
destructuring with loop control. Both stop at the open fixed Tuple
positions in the checked Iterable declaration. The CLI paired stream
batch also needs correct ownership under the pinned runtime and has
other feature checks, so it remains a conditional candidate. The
runner-up is original Iterable projection over fixed-pair streams.

The compiler lowers the original Iterable getter and its local
iterator shortcut. A checked open Tuple records its ordered element
positions and reads nullability from the actual source stream
application. The cursor constructor captures the underlying iterator
and seeds its stored view. Ordered guards capture both values
separately, and the second pull runs only when the stored value is
present. The original source controls whether a later pull after
Finished can still yield another pair. The checked Empty override
returns the canonical singleton. Cardinality and emptiness demand
the corresponding virtual reads without opening the iterator.

The separate generic duplicate helper executes an ordinary source
shortcut with a local cursor and a different two-position producer.
The linked witness uses the authenticated public virtual Iterable
read and List index slots for upstream values. Named loop elements,
retained cursors and checked indexing keep the public Tuple carrier.
Private nullable pairs continue through the embedded owner and
normalize the actual stored scalar boxes at their checked read
boundary. The complete historical paired CLI fixture runs in
embedded classes and executable JARs. Its pinned version still
diagnoses private producer transport in the checked applied generic
`mapPairs` and `zipPairs` bodies. A source-owned getter refinement
compiles in embedded mode. Its linked declaration still receives a
located inherited-runtime refinement diagnostic.

Four of five tests in the preserved grouped rejection now describe
genuine supported programs. Independent fixtures execute String
pairs, paired cardinality, exact Empty identity, and a distinct
source override selected through an Iterable-typed receiver. The
standalone Singleton case still reports a located diagnostic and
publishes nothing. The grouped rejection stays unchanged.

The preserved already-failing zipPairs rejection also expects
Integer/String positions in that order to be refused. The generalized
checked positions now execute a two-pair example as `1/a/2/b`.
Its remaining unsupported argument forms still produce located
diagnostics.

Independent review approved frozen tree
`5c5d60274ad8d1cc78155db89b15fc43a9458988`. Both tracked adjacent-pair
cases recover. Three maintained controls pass, and no earlier pass
fails. Stock probes verify the original source maps, exact Empty
identity, reified Tuple positions and linked runtime ownership.
The branch remains on hold with 121 failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-adjacent-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#checked-adjacent-iterable-pairs)

#### Checked chained Iterable methods

At 121 reported failures, the leading candidate is checked virtual
methods with multiple type arguments and their own constructor
dependencies. The original chain cursor and cardinality programs
exercise acquisition order, the Empty refinement, and independent
virtual reads. These two programs are the first target. The original
predicate and search programs also verify callback identity and
short-circuit order, and require additional forwarding checks. The
smaller alternative is original Iterable projection over fixed-pair
streams, with one expected complete case.

The application compiler substitutes both checked method arguments and
uses the actual virtual receiver. It selects the original constructor
and cursor members from their checked declarations, while the local
object captures the receiver and operand lazily. The cursor acquires
the left input first and defers the right until the original body
requests it. A failed right acquisition leaves the original state
available for a later retry. The checked Empty refinement returns
the original right operand. The chained cardinality and predicate
bodies forward to the actual operands. The callback keeps its identity
through both sides of the same original count call.

The private JVM method carries the checked element and absence
metadata for the applied method parameters. The local object captures
these values without reading either operand's properties at construction.
Its metadata access combines the captures with the receiver's marker.
This preserves the original materialization assertion for a false
nonempty claim, and the original ArraySequence retains checked
nullability even if the observed values are all nonnull. An unrelated
generic factory and an independently named virtual method with
alpha-renamed parameters verify direct open element forwarding,
checked absence and the typed call surface.

The original Ceylon cardinality fixture and source maps execute. Its
historical Java proxy accepts only a one-JVM-argument method and
rejects the reified private slot before dispatch. The assertion stays
unchanged. A separate observer checks the actual slot, verifies that
the right reference arrives unchanged, and exercises canonical Empty
identity, no effects at construction, short-circuit emptiness and
virtual size dispatch. There is no Ceylon API change.

The first frozen candidate exposed raw callbacks that were assigned
separate physical identities and a lost application diagnostic on
stored Span traversal. The corrected compiler interns equivalent
callback views and admits a checked open absence only where the new
method parameter or intersection is represented. The second freeze
caught six checker tests that accessed the retired verifier through
an inferred Java type. The original source-shape checks now run as
test code over the same authenticated trees, and the original source
files and checksums remain in the compiler. Checker assertions retain
the original source identities and historical inventory. The compiler
archive omits the test verifier.

Two preserved rejection groups now contain supported programs. The
comprehension group admits literal size and an unguarded comprehension
over a checked nonempty source. Their stock executions print `2`
and `built/4/5`. The two-parameter virtual interface in the second
group executes `7/word`. Independent batch replay preserved all
seven unsupported comprehension shapes, ten of twelve comprehension
domain diagnostics, and 91 of 92 view diagnostics. All three rejection
batches remain unpublished. The historical assertions stay in place.

Ten of the twenty arms in the already-failing chaining rejection
group now execute, including String and nullable Integer streams,
first, bound predicates, retained chaining and cardinality. The
other ten report located diagnostics and publish no application.
Directional chained search still requires the checked ArraySequence
refinement and the original native Array reverse search. A trial
showed that using the ordinary Iterable default instead changes
callback order, so the unsupported refinement remains a located
diagnostic.

Independent round 3 review approved frozen tree
`487fbe4a4bc7d5210c72e39534473ad2a07fde1c`. It restores the original
cursor and Empty case and the predicate and callback case. Three
maintained controls pass. The cardinality and chaining admission
cases are the only two failures whose diagnostic class changed from
the adjacent-pair tree. Their different assertions are described
above. Other changed diagnostic messages remain located or preserve
their prior failure class. The branch remains on hold with 121
failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-chain-round-3-20261202/evidence/regression-index.md>) / [Clean suite](development-feedback.md#checked-chained-iterable-methods)


#### Checked linked producer transport

Across 121 remaining failures, the paired-stream CLI batch is the
first complete candidate for checked carrier transport. Its embedded
executions already work. Under the pinned runtime, an application
String producer cannot satisfy a nonempty public argument and an
applied original producer cannot return its local private Iterable
through the public result carrier. Earlier probes also found that
unwrapping a public adapter can expose a genuine runtime Integer
box to a private cursor consumer that expects its own carrier.

The planned change matches the checked element and absence
applications against the required JVM carrier and the actual
producer. It exercises exact pinned owner and Finished identity,
virtual refinements, lazy cursor state and an independently named
generic producer. The smaller alternative is original Iterable
projection over fixed-pair streams, with one full projected case
and a historical rejection assertion to preserve.


The compiler now chooses the public or private bridge from the
checked boundary and JVM receiver. The same bridge lowers linked
application producers and local objects returned by applied checked
functions. It replaces the dedicated String bridge. A nonempty
String producer passes the authenticated String and Nothing
descriptors to the real runtime BaseIterable. The original
mapPairs and zip bodies and source locations are unchanged.

Each cursor owns its original producer state. The public cursor
uses genuine runtime scalar boxes. A private cursor reached through
the public view pulls through the checked conversion, because the
underlying private slot may itself have emitted a runtime box.
Both directions preserve null data and the pinned Finished
singleton. A public String pull checks the authenticated String
carrier before returning the private text representation.

The first focused run compiled the linked paired batch and
reproduced a cast between the two Integer boxes in the original
ordered cursor body. Correcting the reverse cursor boundary restored
the full case. A representative earlier failure was also isolated
against the previous tree. A private nullable `each` call with a
listed source and a materializer elsewhere in the program consumed
a public Integer where its callback expected a private optional box.
The corrected producer respects the selected private optional
carrier. The same stock probe now prints `-1/7`.

An independent checked generic producer replays empty and Unicode
strings and passes nullable data through a separate private consumer.
The stock Java observer verifies the original pin owns both public
interfaces, the nonempty reified descriptor is Nothing, String
values use the original box, independent cursors both start at the
first item, and exhaustion returns the pinned singleton on every
pull.


The first frozen run restored the paired-stream case but broke
the existing ballot program's fixed-Tuple argument. The common
boundary now accepts the same checked private Tuple widening as
other Iterable consumers. The original ballot source and stdout
match and its three real upstream frequencies calls remain in
the generated bytecode. Independent relocated runs verify the
complete original paired batch in embedded and pinned classes
and executable JARs. Both artifacts retain the original checked
source locations and the pinned artifact obtains its public
protocols and scalar classes from the explicitly provided archive.


Independent round 2 review approved frozen tree
`e709d66e20a082c3c3babba15b48c4e7dde964b0`. One old CLI case
recovers, the new generic producer case passes, and all prior
passes are preserved. No remaining failure changes diagnostic
category. The branch remains on hold with 120 failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-linked-producers-round-2-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#checked-linked-producer-transport)


#### Checked private collection projection

Across 120 remaining failures, the leading shared candidate is the
original Iterable projection when its receiver carries a checked
fixed Tuple or Entry. The original fixed-pair JVM case and the
separate linked listed-Entry CLI case both reach a bounded-use
diagnostic and the nonempty default gate. The original map body
already compiles for admitted scalar payloads. This increment
will match the checked callable application and private receiver
before using the existing open comprehension, with original
override dispatch and absence retained. The linked Entry case
also needs the checked getter's contextual callable carrier.
The original unzip case remains contingent on a checked callable
return containing two differently parameterized stream columns.
The runner-up is a separate application and source-library
ownership recovery for an original runtime interface.


The compiler recognizes a direct checked projection through its
refined declaration, applied unary callback and private receiver.
The same ordinary virtual call serves original and user-defined
refinements. Both fixed Tuple and listed Entry payloads retain
their checked callable types. A contextual Entry member reference
uses the existing checked receiver access and shared closure
construction.

The original Iterable comprehension is emitted once at line 409
with an open absence result. It captures the actual callback and
receiver once, needs no initial pull, and opens an independent
cursor on each traversal. Checked absence comes from the actual
receiver. The result's nullable marker comes from the checked
callback application, including when a source override adapts
the physical callback or returns its own listed producer with a
nonnull value of a nullable type. An independent `Recipe.show`
implementation exercises the same typed arguments and marker,
and an actual user projection verifies dispatch through an
Iterable-typed receiver.

The checked Empty refinement returns its own singleton through
direct, relayed and conditional receivers. A shared physical
bridge recovers the authentic canonical Empty at both public
and private boundaries using the emitted private singleton and
verified public singleton accessor. Source construction has no
new operand query. A false nonempty receiver still triggers the
original materialization assertion on first traversal. The
pinned default receives the same descriptor in the corresponding
stock JVM probe. Scoped generated annotations cover the original
public BaseIterable's erased Java declarations when a public
view is required.

The fixed-pair rejection keeps all eleven original assertions.
Eight inputs now have executable checked behavior, including
a canonical Empty projection, a retained callable passed to a
direct projection, and a checked out-of-bounds Tuple read
returning null. Three inputs still locate a rejection. The Entry
map group keeps its eleven assertions, with one now-executable
typed lambda over an admitted listed Entry producer. The other
ten publish no application. The original Entry member-reference
and projected-pair negative controls retain their located
diagnostics and publication behavior.

The indexed Entry compound remains blocked on the original
indexed cursor's open Entry type and checked switch binding.
Original unzip still requires a general checked applied return
containing two differently typed stream positions.


Independent review approved frozen tree
`feadbf7252dea1d57ce2587b36145d5d36860e7b`. Both original target
cases recovered and the maintained independent test passed. The two
preserved assertion overlaps account for the only lost passes. No
remaining failure changes diagnostic category. The branch remains
on hold with 120 failures.
[Current reproducers](<E:/fenix-validation/bootstrap-m24-private-projection-20261202/evidence/regression-index.md>) · [Clean suite](development-feedback.md#checked-private-collection-projection)

### M24 demand recovery for checked selectors and nominal stream values

The next candidate starts at `dd810a1f` with 120 failing cases. The
first prediction is that a checked binding selector with a single
singleton case and its residual can compile the original cursor step
at `Iterable.ceylon:1262–1264`. Applying the declaration's result
type also has to preserve the nested key and item of its generic
nominal element, independent of the receiver's exact absence type.
`iterableIndexedKeepsIndependentCountersAndOriginalPullOrder` is the
first whole-case target. Exact Empty and Singleton owners,
independent Entry callbacks, and packaged runs may require other
checked dependencies. A structural tuple of two separately applied
stream results is the next ranked alternative and has no immediate
bearing on the cursor step.

The checked selector binds its evaluated value once. A named singleton
uses identity, and the checked complement supplies the residual binding
inside the else arm. Original Iterable uses it at lines 1262–1264 to
retain null data, increment only after a successful pull, and leave the
counter unchanged on a failed or Finished pull. A later pull still
executes the original cursor step. The new maintained case also runs
an ordinary Parcel-returning getter and a switch statement, then uses a
differently named helper from a virtual Iterable override.

Private Entry values keep one JVM owner through the open receiver and
its closed applications. Checked key and item arguments retain their
logical callable signatures despite the shared storage. A stored
primitive read distinguishes the private and pinned box representations.
The original stored member remains a typed member read on the supplied
receiver, including in an adapted callable, and Entry.pair carries the
checked positional nullability. Tests continue to assert both the typed
read and its original field binding.

The compiler selects the checked Empty and Singleton refinements and
the real Singleton cursor. Singleton comes from its existing source
pin and uses ordinary applied class selection. The old production
Indexed body and owner shape checkers were removed. The test-only
Indexed checker preserves source provenance and the previous AST
assertions. No original Ceylon source or runtime public API changed.

The preserved Singleton owner test reaches its final historical refusal
matcher after its positive output, original source maps and three
canonical Empty identity assertions pass. The separate widened
Singleton projection remains unsupported at its actual checked
Singleton refinement, with a different diagnostic from the preserved
matcher. The public native indexed getter and applied Tuple results
containing separately typed stream columns remain bounded gaps.

The first freeze `44a625527d8bcdafbace19d9af5c8e23b48ad3f3`
ran 727 tests in 436.429 seconds, with 611 passes and 116 failures.
Review of its changed diagnostics found a widened Range would select the
default Iterable materializer and overflow at the native offset, even
though the original Sequence refinement returns the receiver. A stock
identity observer also found a fresh value from a widened Singleton.
The corrected widening path checks the actual class and each
potentially applicable checked slot, keeping the previous Range boundary.
Both rejected programs are now covered alongside the preserved locator
and independent original default and concrete owner cases.

The matching corrected freeze `01e9550d35fda4f1b62e00aea39be05dbc25b888` recovered
`iterableIndexedKeepsIndependentCountersAndOriginalPullOrder`,
`originalMapProjectsEntriesLazilyThroughIndependentCursors`,
`lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars`
and `lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars`.
The two additional cases verify ordinary bound selectors and guard
against wrong dispatch on widened partial owners.

The existing rejection batch for source-defined indexed refinements
now reaches its own emission hook. The two preserved sources use the
actual computed and eager getters, return canonical Empty, and print
the complete trace without opening the default iterator. The five
separate shape and materialization refusals remain located. The
older Entry map refusal batch gains executable checked nullable
callback applications. Its original assertions remain intact.
[Corrected comparison and regression index](<E:/fenix-validation/bootstrap-m24-indexed-round-2-20261202/evidence>)

Independent round 2 review approved `01e9550d35fda4f1b62e00aea39be05dbc25b888`.
The reviewer replayed checked virtual dispatch, the widened Range and
Singleton refusals, linked native Finished and the original source
locations from the relocated compiler. Both existing CLI callback
programs ran as classes and executable JARs with their embedded and
pinned runtimes. The branch remains on hold with the preserved
assertions and remaining cases recorded.
[Independent stock evidence](<E:/fenix-validation/bootstrap-m24-indexed-round-2-20261202/evidence/independent-stock>)

### M24 demand recovery for applied Tuple results and stream consumers

This batch starts at `bc4e2b9e` with 116 failures. The strongest
predictions are the existing original unzipPairs and projected Entry
stream JVM cases, plus the combined Entry-producer CLI case. Their
first shared gaps are a closed applied result that carries multiple
checked stream positions, the checked argument proof for direct
generic calls, and transport of the extracted positions to ordinary
consumers. The packaged witness also places an indexed Singleton
beside independently mapped Entry and Tuple streams. Selection of
actual class bodies therefore needs its own receiver-application
evidence. The public Comparison and first-class owner inventory is a
separate export and consumer problem.

The closed applied call now preserves the checked result and parameter
types throughout nested member invocations. Each aggregate stream
position keeps its own element and absence types through construction,
direct return, indexing and local destructuring. The ordinary fixed
Tuple calling path also passes independently named swapped scalar
applications with nullable positions. Checked direct arguments let
the projected streams reach an ordinary generic consumer. Singleton
actual bodies follow receiver applications and the compiler leaves
unrelated Tuple and Entry projection slots on their actual receivers.

Independent replay found an erased callback retained by a linked column
received a raw pinned String on a late pull. Checked stream callback
adaptation now reads the authenticated box, preserving raw Java text,
null data and Finished. Independent named calls preserve written
argument order. The original producers remain lazy and cursor replay
retains separate source and callback observations.

Both original unzip JVM tests and the combined packaged Entry producer
test recovered. Existing grouped Tuple and Entry refusal assertions
are unchanged. Four cases in each group now execute. The other cases
retain located diagnostics and no publication. The separately
compiled source-library ABI still refuses the wider published
source signature and remains a separate capability.

Independent review approved `cae76b07194238642dff9483fae04e120856c87a`.
The original CLI package runs, independent callback columns, two
unchanged refusal groups, and the stock consumer of the authentic
upstream runtime were independently exercised. The branch remains on
hold.
[Comparison and independent evidence](<E:/fenix-validation/bootstrap-m24-aggregates-20261202/evidence>)

### M24 demand recovery for public ordering declarations

The starting point is `20f2d627` with 115 failures. The published
ordering cohort targets the preserved standalone Java extrema case
and the linked asserted-ranking Ceylon case. A separate cross-loader
Comparable test also requires its exact boxed numeric and original
sealed-owner behavior. The application and independently compiled
consumer need the same actual archive owners and descriptors. The
older filename-sensitive comparison profile remains a distinct
assertion conflict. Stored public Measure and broader published
collection types are independent alternatives.

Two stock builds of the first restored ordering archive produced
the same checksum. Stock Java verified the checked base hierarchy,
case state and reversal, canonical values within each defining
loader, and generic extrema with the observed evaluation order.
The preserved raw Java source compiles without warnings and keeps
override, tie and exception identity behavior.

The shared public writer emits abstract checked classes, case
constructors, interface members and generic function holders.
An application resolves checked declarations against the exact
public slots of the authenticated Fenix archive. The ordering
cohort uses the original Comparison and Comparable declarations
and the two original extrema bodies. The independently named
source and Java examples verify that the same writer handles
unrelated generic holders, inherited case fields and virtual
refinements. Linked applications retain the case and comparison
identities of the archive's defining loader.

The three preserved tests passed for the first time in M24.
The focused cohort passed seven of nine. The linked Comparison
batch now reaches missing public Finished. Its incompatible
same-archive expectations remain recorded above. The boxed
Comparison case still reaches the unsupported original sort
intersection and callback signature. The original Ceylon source,
public API and maintained assertions are unchanged.

The independent reviewer approved `0c91249d8288f068d38aad4498bf0737e8009a74`.
The complete suite recorded 619 passes and 112 failures. The
review compared runtime entry digests, archive repacking and
mutation rejection, actual owner descriptors, external Java
and Ceylon calls, and separate runtime and application loaders.
The branch remains on hold.
[Independent replay](<E:/fenix-validation/bootstrap-m24-ordering-consumer-20261202/independent review>) · [Frozen evidence](<E:/fenix-validation/bootstrap-m24-public-ordering-20261202/evidence>)


### M24 demand recovery for independently consumed self protocols

The starting point is `dba04078` with 112 failures. The maintained
additive and Binary tests compile Ceylon implementations separately
from the library and execute an independent Java consumer. The
comparison work supplies the existing public writer and authenticated
slot index. The stronger collection-export alternative also needs
native element boxing and a published cursor contract. JVM leaf
publication has its own metadata and observer requirements.

The native Byte declaration supplies the checked self-protocol
ancestry. Candidate interfaces emit through the shared public writer.
The archive includes Summable, Invertible, Binary and Ordinal. The
original Enumerable default still requires the unpublished native
Integer owner, so Enumerable remains outside the archive. The
original Byte owner itself and the imported source files are unchanged.

The new source example uses aliases, executes a named Binary call
with explicitly reversed argument order, invokes a different Ordinal
getter, and dispatches a typed actual default from a distinct Ceylon
implementation and an independently compiled Java implementation.
Early stock review exposed a typed Java override that fell through
to the original default when its public generic parameter was erased
in Java source. Preserving the checked generic signature keeps
Object erasure at the JVM boundary and lets both implementations
supply the bridge.

The two preserved independent-artifact tests and the new alias test
pass. Original default bodies stay on checked companion paths.
An omitted argument calls the virtual provider and then the full
method. An exception from the provider or negation preserves identity
and suppresses the later call. Archive fingerprints cover the exact
compiled interfaces, companions and original source provenance.
Two independent builds had SHA-256
`a98cd897f59087267fb11d8d26a2c68a1306061fefa588ca7022dd43796c8088`.
The relocated observer verified the real bodies and archive ownership.

Independent review approved `cc5cadc7e95a19654ce36687ecfd318edb167931`.
The clean suite recorded 622 passes and 110 failures with no prior
pass losses. All original Ceylon units and assertions are preserved.
The branch remains on hold.
[Frozen evidence](<E:/fenix-validation/bootstrap-m24-public-self-protocols-20261202/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-self-protocol-consumer-20261202/independent review/frozen-cc5cadc7 relocated self protocols>)


### M24 demand recovery for Finished and checked JVM platform declarations

The starting point is `e839a76b` with 110 failures. The maintained
Finished cross-process case and the independently compiled JVM-leaf
observer are two distinct whole targets. The actual boxed Integer
owner and the old filename-sensitive comparison outcomes remain
outside this increment. A public Iterator contract would also
require verified payload transport and a separate consumer ABI.

The shared public writer emits the original checked Finished base
and object. Applications link transitive Comparison demand to the
same authenticated archive. Published JVM implementations use
ordinary expression, block and return lowering with Java platform
symbols bound by their checked declarations. The historic checker
shape verification remains available to its tests and is separate
from the production selection of checked native JVM implementations.

Stock Java observes identityHash's single real platform invocation
and widening, the positive infinity bits, canonical cursor
exhaustion and defining-loader identity. The public source map names
`identityHash.ceylon:22:19` and `infinity.ceylon:29:19`. The archive
records real entry bytes and checked platform symbols. Authentication
continues to compare entries against independent pinned fingerprints.

The first review found that a semantically valid Boolean could reach
the upstream identity hash as a Java Boolean box. The corrected
boundary applies authenticated upstream boxing before the call. The
Fenix archive accepts already-proven Identifiable object references
and diagnoses a Boolean that requires an unavailable public box.
The new witness verifies both Boolean identities against the original
upstream instance and checks that every hash call uses that instance
factory. It also checks the located refusal with the sparse archive.

The first full review also found that the located Float and Byte
refusals had lost their existing diagnostic prefix. The corrected
messages preserve the Integer-specific box requirement and the
other missing-box diagnostics. Both historical and new assertions
remain in the suite.

Independent review approved `8b052e50a9711365a32d2a2efaf9716a846f8b7a`.
The two maintained cases recovered and both new cases passed. The
separate stock observer verified the real original JVM member calls,
object equality avoidance, source positions and identity across
loaders. The bootstrap check continues to reject alias and Java
binding lookalikes. The branch remains on hold.
[Frozen evidence](<E:/fenix-validation/bootstrap-m24-platform-finished-round-3-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-finished-platform-20261203/independent review>)

### M24 demand recovery for checked range positions and slices

The initial ranking predicted one complete maintained case,
`integerRangeSlicesKeepOriginalClippingAndSignedBoundaries`.
The other range compounds require further sequence operations or the original
native Array storage and slice implementations. The embedded Object array
represents a different storage boundary from the pinned Array Java owner.

Integer Range applications select the checked Ranged refinement for bracket
syntax and the checked positional slot for an indexed read. The compiler
executes the original Span and Measure bodies with closed element arguments
and native arithmetic. Reachable sequence defaults follow the checked member
and lexical dependencies. This includes the original nested reverse class,
its captured receiver and cursor, and the original nonvirtual super call.
The source-owned runtime bound comes from the authenticated lazy getter's
static JDK field. Other original runtime object state remains separate.

The exact clipping test and the added Measure-only test pass. The latter
replays the original reverse cursor with no separate Span in the application,
checks operand order and canonical Empty, and observes the original failing
Measure constructor. Independent probes verify signed key evaluation once,
unclipped native neighbour failure, delayed extreme reverse overflow,
and reverse receiver identity. A mixed Singleton retains its own
checked indexed refinement.

The preserved rejection group
`assertionRequiresScalarBooleanConditionsAndLiteralDescription`
contains an optional Integer exists assertion. That form now lowers through
the same checked binding used by the original Span bodies. The old rejection
assertion remains active. The already-failing range exception compound
now executes its first three cases and reaches the fourth case's output
assertion. Both the pinned runtime and this compiler report
`Assertion failed: must be nonempty` with the original condition values.
The historical assertion expects the description without that prefix.
The isolated fifth case still diagnoses the original sorting intersection
and callback signatures before publication. Its native Array dependencies
are separate from the range bodies.

Round 1 also exposed a wrong virtual dispatch through a helper receiving
a widened slice. The returned Iterable default value could not provide the
checked Sequential result. Round 2 requires a physically represented
sequence result at that boundary and reports the missing refinement
before publication. The historical helper and a separate active traversal
both exercise this rejection. Mutable slice storage and compatible typed
Iterable widening still execute and replay the real range.

The second frozen round exposed two earlier successes that the first
refinement proof excluded. Both use the checked Empty override and its
covariant result. The corrected proof recognizes the exact Empty receiver
through widening casts and typed storage and requires the actual checked
implementation to be selected. The maintained indexed and adjacent-pair
programs pass in the focused replay alongside the missing-refinement refusal.

Independent review approved the matching third frozen tree
`3f77e2ba9e8fc9a9f3cb7cef5e60ef7e6ea6b5c3`. The branch remains on hold.
[Round 1 evidence](<E:/fenix-validation/bootstrap-m24-range-round-1-20261203/evidence>) · [Approved round 3 evidence](<E:/fenix-validation/bootstrap-m24-range-round-3-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-range-positions-20261203/independent review>)

### M24 demand recovery for checked runtime and system objects

The initial ranking predicted one complete maintained CLI case,
`linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment`.
It exercises storage, linked ownership, live JVM reads, a separate Java
consumer and transactional rejection of modified inputs.

The public library writer uses the authenticated checked JVM definitions
and merged header properties. The checked initializer specifier controls
whether a property stores a field or executes its getter body at each read.
The three eager properties follow the original constructor order. A checked
constant Integer power can be written into a standalone library initializer
without requiring a numeric owner. Application emission still uses the
verified native operation. The existing pinned AssertionError adaptation
and checked InitializationError constructor supply first-access failure
semantics. The archive records the adaptation's actual source path and
digest alongside the upstream source pins.

Application aliases bind to the authenticated static owner getter and
verified virtual property signatures. The original host getters reach JDK
clocks, default timezone, locale, charset and VM version. The timezone
offset uses the checked integer-to-long JVM conversion. A transitive
checked Span size call uses the published runtime bound when the archive
supplies it. The external Ceylon and Java consumers also match the result
from an executable JAR and preserve one singleton per defining loader.

Initial focused checks caught two compatibility issues. Native Boolean
cases need their existing scalar carrier before authenticated boxing, and
an application literal power must retain its established native Integer
owner. The corrected nominal singleton proof uses the authenticated index
of actual decoded classes. The optional constant annotation belongs to
library emission. The shared entry index uses its descriptive header so
the maintained consumer can verify every listed entry.

The shared runtime fixture builds one archive and copies those bytes for
each test. The maintained runtime-object case checks disjoint application
and archive class entries, and its Java observer loads the public
InitializationError from that archive. Three earlier tests expect the
same archive to lack one or both error classes.

- `exactAssertionErrorCatchRunsWithEmbeddedAndLinkedOwners` checks for
  an application-owned AssertionError when the Fenix archive is present.
- `topLevelFirstAccessAcrossFilesAndDefiningLoaders` checks for that
  duplicate class and selects the application loader as its expected
  error owner.
- `ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership`
  checks for both error classes in the application and expects both
  defining loaders to be the application loader.

These ownership assertions remain active. The archive-backed catch and
first-access paths use the authenticated classes available in their
parent loader. Embedded applications still emit their own required
owners.

Independent review approved the matching frozen tree
`8636cf0e5ec7bc197ecffcef344574c538edf77a`. The complete control traces
match across embedded, Fenix-linked, and pinned upstream execution.
Both linked modes define the error classes in the runtime loader. The
checker and JVM statuses remain unchanged, and the branch stays on hold.
[Approved frozen evidence](<E:/fenix-validation/bootstrap-m24-runtime-objects-round-1-20261203/evidence>)

### M24 demand recovery for public Iterator and emptyIterator

The new archive publishes the checked Iterator formal and the canonical
emptyIterator from the original Empty source. An authenticated checked
top-level value and its real classfile getter supply aliases to singletons.
The independent source library writer uses the actual checked anonymous
class model for the satisfied interface. The archive collects emitted
language source positions in `library-source-map.tsv`.

A separate Java producer and a mutable private-state Ceylon producer both
cross the public Iterator ABI into an independently compiled consumer.
The consumer's checked Finished guard reads once and distinguishes null,
empty text and the real sentinel. An original nonempty payload and a
failure object cross without replacement. The canonical
`Iterator<Nothing>` safely widens to the checked nullable text application
without allocation. A separate narrower String result exercises the
compiler's reference covariance proof and javac's erased return bridge.
No Ceylon source or public language declaration was changed.

The initial ranking predicted no complete prior boxed Integer iterator
case. That fixture still requires the original boxed Integer owner and
contains a historical narrower-result refusal. The new test passes. The
six raw message differences among already-red tests leave the failure
classes unchanged. Private initializer lowering advances a few legacy
producer cases to their subsequent unsupported source types. Independent
replay found equivalent located transactional refusals in the remaining
producer and consumer commands and identical sorted diagnostic multisets
in both JVM rejection groups.

Independent review approved the exact frozen tree
`7c8d39bf1ef1626793983f45dde9f494cfafc0bc`. It verified the separate
classfile owners, nullable payload and throwable identity, canonical
singleton behavior across loading boundaries, and source and archive
authentication. The branch remains on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-public-iteration-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-public-iteration-20261203/independent review>)

### M24 demand recovery for public Category and Iterable reads

The compiler follows the authenticated Iterable declaration to its
Category parent and publishes the checked formals and the executable
readonly property bodies. The checked first body has a real runtime
absence test, the original last body invokes first virtually and then
opens its own cursor, and empty distinguishes a present null element
from the actual Finished singleton. The emitter resolves iterator pulls
through the same checked public member slot used by direct calls.
The first absence assertion runs with the archived language error owner.

Independently compiled readers use authenticated public virtual slots.
Source-producer metadata retains distinct logical Null and Nothing
arguments across the physical Java Void projection. Ceylon and Java
actuals preserve precise reference returns and erased bridges. The
compiler checks concrete source classes against the runtime's actual
abstract slots and emits a located diagnostic if an inherited checked
default still awaits publication. The original source declarations and
all historical test assertions remain active.

Independent review approved the identical frozen tree
`b7bad19d2b5aff3e9f97ebd287d6bf9438f68158`. The two earlier red
Singleton test groups produced identical located refusals when their
producer and consumer commands ran independently. Their preserved
compound tests reported the first failing artifact in different order.
The other two raw report updates contain identical sorted negative
diagnostic multiset counts. No previously measured test changed status
or failure class. The new combined probe passes and the branch stays
on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-public-iterable-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-public-iterable-20261203/independent review>)

### M24 demand recovery for public Category membership defaults

Publication now checks ordinary interface methods with a checked
Iterable input. Both original Category membership bodies lower through
the shared traversal path. The public writer preserves the typed
Iterable input and recovers the generic element at the true virtual
membership call. The authenticated classfile interface slot links a
separately compiled Ceylon reader to an independent Java actual.

The stock Java observer checks both decisive-element stops, canonical
exhaustion and original callback failure identity. Existing Iterable and
Iterator ownership checks still pass. The independent reviewer approved
the matching frozen tree `c2bc045f95b6eeb39c3aa98c54e3d3b1a298de42`.
Individual replay confirmed equivalent transactional failures across
three already-red compound CLI reports and equivalent multisets across
three already-red JVM reports. Historical assertions remain active.

Separately, a prototype ran the checked Iterable.map body, its genuine
producer and original membership callbacks with authenticated pinned
native dependencies. The release archive still awaits its own Callable
dependency and producer closure. The branch remains on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-category-membership-round-1-20261203/evidence>) · [Independent replay and exploratory source probes](<E:/fenix-validation/bootstrap-m24-public-iterable-20261203/independent review>)

### M24 demand recovery for native Callable and sequence contracts

The archive builds the byte-pinned native Callable Java interface against
the compiler's emitted checked sequence contracts. Independent javap
comparison verified all 15 native slots including the four Sequential
suffix overloads. Checked bounds and direct parents determine the
nominal dependency inventory. The archive records the original Ceylon
parent applications and the Java inheritance projection. Sequential's
physical List parent already supplies the nominal Ranged interface,
while the checked Ranged application remains recorded.

The original Sequence.empty body and the checked nonempty marker
preserve the no-pull result. List.first invokes its original positional
slot. Collection.empty and List.last explicitly retain their specific
abstract physical slots while their bodies await publication. They
avoid falling through to a different Iterable default. An unresolved
Tuple result remains a bounded signature dependency. Native Java
callers and a separately compiled Ceylon library use the authentic
reference-only unary slot with nullable payload and throwable identity.
The current compiler does not yet publish authored closures here.

Independent review approved matching tree
`79bc052aef9f4dcc42efd67401a8799a4f9f20e8`. The maintained linkage test
passes. Separate replay classified six raw already-red differences as
bootstrap stack locations, equivalent or later located library
refusals, Java name resolution advancing past Callable, and one
unordered diagnostic print. Existing test assertions remain active.
The original Ceylon sources remain intact, and the branch stays on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-native-callable-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-public-callable-20261203/independent review>)

### M24 demand recovery for native Boolean and public Iterable projection

The archive builds the original native Boolean, true and false classes
alongside the checked ParseException subclass. Verified public Boolean
boxing uses those case singletons at the object boundary and scalars
still evaluate with the existing Boolean carrier.

The archive also executes the original Iterable map, contains, any and
every bodies. The projection cursor maps to Iterable.ceylon at 409:37
and invokes the real native Callable slot. Independent observers
verified fresh cursors, nullable data, repoll after Finished, deferred
callback effects, virtual `any` dispatch and throwable identity.
Separately compiled Ceylon closures capture typed references and use the
same native Callable interface as supplied stock Java implementations.
The source-callable slice covers fixed unary reference inputs,
reference or Boolean results and expression-bodied closures. Canonical
Empty, Singleton's own map and general callable argument sequences
remain pending. Stock Java Boolean.parse verifies the native parsing
branch. The separate Ceylon parse helper and its historical exact
archive inventory assertion remain pending.

Independent review approved matching tree
`1b9db46278a2b3c2df5009e683c6f1fc554ea5cf`. The maintained witness
passed. Four preserved expectations account for the pass-to-fail
transitions. The sparse Boolean identity fixture expects the now
authenticated Boolean object to be absent. The grouped boxed name
fixture expects `className(true)` to fail. The Iterable witness
expects its concrete class without an actual contains to be rejected.
The overflow fixture expects an application-local Exception class even
with the authenticated ParseException parent present. Independent
replay ran these effects and the unaffected arms, including the pinned
runtime variants. Six raw already-red differences reflect stack line
numbers, test order, the previously blocked producer now passing while
its consumer stays located, and Java name resolution finding only the
new nominal TypeDescriptor dependencies. Existing assertions remain
active and the branch stays on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-public-map-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-public-boolean-20261203/independent review>)

### M24 demand recovery for public List positions and private stream descriptors

The archive compiles the original List positional and cardinality
defaults and the actual Sequence.lastIndex body. The compiler follows
checked virtual refinements to the physical JVM slots, including Java
Long for the applied Correspondence key and the nullable positional
getter. A separate Ceylon library verified bracket and named access,
receiver and index evaluation order, nullable reference identity,
signed boundaries and thrown failures. Both artifact consumers use the
verified archive without duplicate runtime owners.

Embedded generic stream calls retain hidden descriptors when an open
receiver can reach an absence or materialization observer. When every
observer uses an independently closed listed receiver, an unused
descriptor does not add a parameter to the virtual slot. The preserved
chain cardinality test now invokes that slot through its one-argument
Java proxy, retains canonical Empty's identity, and repeats the
original virtual size and emptiness effects. Separate retained,
conditional and indirect materialization controls still observe the
actual nullable and nonempty descriptors.

Independent review approved matching tree
`cde9b62e0ab84e89d86e644272716be6681035db`. One old test recovered,
the new CLI test passed and no prior passes regressed. Five raw
already-red differences reflect equivalent unordered diagnostics,
producer-versus-consumer assertion order and one located public
generic argument refusal that advances through the authenticated
List surface. Existing assertions remain active. The branch stays
on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-public-position-liveness-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-public-sequences-20261203/independent review>)

### M24 demand recovery for native base iterators and import diagnostics

The archive authenticates the Java superclass and constructor edge of
each retained native iterator against the checked base class in
`ceylon.language.impl/bases.ceylon`. The two original native Java
subclasses run unchanged under the stock JDK. Their observer crosses a
separately compiled Ceylon consumer, preserves null and canonical
Finished, observes signed index wrap and retries the same index after
the supplied element reader throws. The compiler emits the checked
parent's generic and descriptor bindings through the shared class writer.

The closed descriptor projection preserves union membership and class
identity. Independent round one found that bare byte-defining loaders
could make unrelated classes appear to share a code source without an
archive location. The correction requires a matching defining loader
and actual archive location before consulting logical type-arity
metadata. Independently authored classes otherwise use their physical
generic arity. The old fixed-unary callable consumer's exact rejection
of two logical descriptor arguments remains intact. Its result already
fails earlier at the Integer callable boundary.

Transitive failures in selected original library bodies now retain the
original diagnostic and add the location of each affected checked
import. Two original rejection tests recover. The stock alias probe
locates the failed variadic body at the import and original definition.
A separately selected identity in the same original source still runs.

Independent review approved frozen tree `297c5832557084ce158f0fbb56944695b38bbb23`. All prior passes
held and one new cross-artifact witness passed. Six already-red raw
changes reflect equivalent unordered diagnostics, differing first
assertions over producer and consumer results, and the original
Contextual observer resolving additional authentic dependencies. The
branch stays on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-native-base-descriptors-round-2-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-base-iterator-20261203/independent review>)

### M24 demand recovery for directional search and slice literals

The checked chain default forwards the same callback to its virtual
operands in their original order and preserves Empty identity. When a
selected actual ArraySequence delegate searches its backing storage,
the compiler authenticates the unchanged native Array.java resource,
selects the complete body by its checked declaration and predicate
contract, and supplies the existing private object-array read and size
bindings. Each native statement maps to its original source. Both
original directional loops preserve early exit, null filtering and
callback failures. The separately authored named callback proves
receiver and callback construction order and no subsequent search
effects after the callback throws. Embedded, Fenix-linked and pinned
classes and JARs pass stock JDK verification. The physical Array
owner stays private. Retained native predicates, a statically broad
Sequence receiver and contravariant nominal callback carriers remain
located outside this slice.

Written slice bounds now use the same integer literal width validator
when an unsupported receiver would otherwise hide their diagnostics.
The exact signed decimal and hexadecimal overflows locate and publish
nothing. An immediate negative minimum and a parenthesized positive
overflow retain distinct diagnostics. Existing range evaluation is
unchanged.

Independent review approved frozen tree `0e148f2f88561b140283c3598198a957fa085bcf`. Two existing
tests recovered and the new native witness passed. No prior test
status or diagnostic classification regressed. Reviewed raw changes
reflect unordered diagnostics, actor ordering and removal of the prior
coalescing refusal. The branch stays on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-directional-array-search-slice-width-round-1-20261203/evidence>)

### M24 demand recovery for eager sequence defaults

The private checked Iterable defaults materialize their actual filter
or map result by virtual dispatch. The generic projection forwards its
own checked result parameter and the selected sequence carrier retains
nullable and nonempty runtime witnesses. A source refinement can
override filter, sequence or map and still receive the actual callback.
Stock probes verify separate argument and callback effects, repeated
traversal, failure suppression and canonical Empty.

A checked receiver-origin proof traces written bindings, including
named and positional arguments, conditionals, constructor storage and
recursive forwarding. An unrelated size-only helper in the same
application accepts materialized sequences. If the projection may need
an unrepresented ArraySequence or Tuple refinement, the compiler
reports the source location. Opaque callable and virtual sources can
still require proof. The constructor field model joins checked values
by their declaration and does not specialize individual instances.

The maintained select fixture now runs its exact stdout and original
virtual bodies. Its preserved assertion expects the old positional
hidden Boolean argument on sequence. The current checked slot reads
the materialized receiver's nullability marker and takes zero
arguments. The new witness proves the observable virtual behavior
and location-based rejection of a missing projection refinement.
One also-preserved rejection arm expects a valid nonempty filter
operation to fail. The original ArraySequence/List collect override
and public eager projection crossings remain distinct pending work.

Independent review approved frozen tree `f8d255bf652f43bf02199b8ed6f18b8931dcfb4c`. All prior
passes held. The old select test moves from a located diagnostic to
its preserved operand assertion. Other residual diagnostics keep
their existing classifications. The branch stays on hold.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-eager-sequence-defaults-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-materializing-defaults-20261203/independent review>)

### M24 demand recovery for native Array slices

Authenticated checked Array declarations select complete native span,
spanFrom, spanTo and measure bodies. Their parsed Java bindings use the
compiler's private object-array ownership. Checked ArraySequence and
Empty refinements share a dedicated virtual surface. Signed extrema,
reverse views, retained length checks, canonical Empty, copy isolation
and the native exception identity were verified in original and
independently authored receivers.

The first candidate exposed a missing root when distinct checked
Sequence and Sequential declarations selected one virtual slot. The
second chose the admitted rooted slot and preserved the original
transactional source diagnostics. The final candidate decodes raw
scalar storage through the common typed sequence boundary. This covers
pinned runtime boxes in loops, lookups and first/last reads.

The maintained bracket-measure witness now passes. Two new witnesses
cover native arrays, checked sequence refinements and linked execution.
The historical rejection group still asserts refusal for six Array
cases that now execute with their original results. Its remaining 31
cases have identical located diagnostics and publish no artifact.
The mixed Range and materialized ArraySequence carrier limitation
remains source-located and predates these changes.

Independent review approved frozen tree `3813ac0561e38b698361ec82b8ff577f4d3c40be`. All 36 focused
stock classes/JAR pairs passed across embedded, Fenix and pinned
runtime inputs. Native body tampering and missing bindings were
rejected before publication. No same-red diagnostic classifier changed.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-native-array-slices-round-3-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-native-slice-evidence-20261203/independent review>)

### M24 demand recovery for native Array ordering

A checked two-operand Comparison callback and the admitted receiver
carrier identify the native ordering slots. Full native Array bodies
supply in-place sorting, shallow copy, and checked storage mutation.
The checked ArraySequence refinement invokes actual Array behavior.
The active callable slot receives the genuine comparison values.
Independent stock probes verify stable order, ordinary and nullable
nominal identity, same callback failure, original partial mutation
for in-place sorting, preserved input for copy-sort and canonical Empty.

Authenticated upstream classfile slots supply public Comparison and
its cases, including the native Integer comparator descriptor, rendering
refinement and canonical cases. Fenix and embedded executions use their
actual owners. Compiled application JARs keep runtime-owned classes
outside the application. Numeric decoding occurs after cursor termination
checks. Reused checked lambda syntax does not capture its own parameters.

Independent review approved frozen tree `637f638095ada6e18f5915cd9b21971ea6813d57`. The maintained
cross-loader Comparison fixture and both new tests pass. No old pass
was lost and no same-status diagnostic classifier changed. Two old
rejection arms now exercise legal native Array ordering. Their other
19 arms and their assertions are unchanged. Retained native method
values and unrepresented iterator/view defaults remain bounded by
source-located diagnostics.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-native-array-ordering-round-1-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-native-order-evidence-20261203/independent review>)

### M24 demand recovery for indexed List copy and projection

The private Array constructor dynamically selects the actual
Array subtype copy, the sized List copy, or the ordinary Iterable
path. The authenticated native List and Array code uses the Object[]
storage branch. Tests observe size before cursor acquisition, exactly
the declared number of pulls, overflow before allocation or callback,
shallow identity and independent storage. A value passed through a
widened private stream retains the selected physical owner and behavior.

Retained Range ordering captures its receiver once and invokes the
original Sequence, List-copy and native comparison dependencies later.
The historic compound Range failure test still stops at the preserved
short AssertionError text expectation for Measure. A separate maintained
test runs the original oversized fifth operation and proves that it
throws before acquiring a cursor or invoking a comparator.

Array and ArraySequence projection runs through the checked List
iterator and indexed access, or the actual Empty or ordinary Iterable
refinement as appropriate. Closed nullable result descriptors survive
eager callback evaluation and traversal. The two historic collector
fixtures reached the preserved private IR assertions after expected
stdout. Prior negative cases for Array copy, an ordinary generic
stream contract and a source-written projection refinement now
execute. The remaining receiver and typechecking arms retain their
located diagnostics. Broader Range and Sequence-view composition
still needs dedicated lowering and receiver proofs.

Independent review approved frozen tree `0c9db4d5b4ee44650636fad8316c69be5861c90c`. No previous pass
was lost and no same-status case acquired an internal failure. The first
freeze was superseded after stock review exposed dynamic Array copies
falling into the List branch. The second executes the native Array
branch before the List branch and verifies the unchanged runtime pins.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-indexed-list-projection-round-2-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-native-list-copy-evidence-20261203/independent review>)

### M24 checked member classes and Reverse

A checked member-class initializer evaluates the enclosing instance
once before the supplied arguments and retains it in the new object.
Named arguments retain written evaluation order and reach their
checked constructor parameters. Integer and String applications of
an independently authored generic enclosing class exercise distinct
physical carriers. Separate allocations keep their own enclosing
instance, values and virtual reads.

The original Sequence Reverse implementation is admitted for
authenticated private materializations and canonical Empty through
checked receiver flow. It retains the actual sequence and original
reversal involution. Tests cover two live enclosing instances,
distinct cursors, repeated Finished, the native Array endpoint bodies,
checked signed positions, and direct, bracket and retained spans.
Previously admitted stored Range dispatch stays on its checked
refinements. Sequence Subsequence, trimming and mixed virtual slot
sets require further selected-body support. Qualified member-class
types at independently declared helper boundaries are still located.

The first freeze widened the existing List projection proof and
selected native endpoint refinements beyond the new scope. It also
intercepted an unimplemented sibling view. Four prior tests failed.
The second freeze restored the original List proof and scoped
endpoint and view-body demand. Independent review approved frozen
tree `c2011722b92940d2df0facd5dce15bc2d02297b2`. Both new tests passed, with all prior statuses intact.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-checked-reverse-views-round-2-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-checked-views-evidence-20261203/independent review>)

### M24 checked Subsequence and trimming

The checked Subsequence initializer captures its actual enclosing
sequence and uses the original clipping and signed Integer static
methods. The first cursor opens and discards the original prefix
through Iterable.take and skip. Tests observe separate physical
enclosing references, eager and deferred effects, exact thrown
objects, repeated Finished, and checked nullable markers even when
observed elements happen to be present.

The checked Sequential trimming defaults invoke the declared List
super body. The original signed range factories handle computed loop
bounds, and List uses virtual indexed reads and the checked sequence
refinements. An independent retained predicate and a native List
projection in the same application keep their evaluation order.
The stock linked callback adapts both authenticated public Integer
boxes and the private scalar representation at the checked boundary.

The first freeze exposed a wider projection calling an unrepresented
Sequence override and a pinned scalar callback failure. The later
origin checks retain those projection uses as located refusals until
the corresponding Sequence body can be selected. The final freeze also
restores the original diagnostic for unrelated positional predicates
and verifies trimming with native indexed List projection in one
application. Previously supported stored Range clipping remains active.
Independent review approved frozen tree `ef53d885f40aa848b64322a434ccb3d8c37f59ba`.
[Frozen validation](<E:/fenix-validation/bootstrap-m24-checked-subsequence-trim-round-3-20261203/evidence>) · [Independent replay](<E:/fenix-validation/bootstrap-m24-subsequence-evidence-20261203/independent review>)

### M24 mixed Range and Sequence projection

On 2026-12-03, the compiler placed checked Range and materialized
ArraySequence values on the same virtual positional contract only when
the application proved the receivers. Exact mixed views execute the
original List.get, Sequence and Range refinements, signed bounds,
reverse, trim and ordering where admitted. Same-object sequence
refinements execute checked original bodies for proven nonempty
and Empty receivers. The source-owned Range widening and ordinary
sequence visits no longer demand unrelated Iterable implementations.

The original Sequence.collect traverses via checked positional
getElement reads, invokes the caller's callback and constructs an
ArraySequence through the genuine local List and selected native Array
copy. The local List retains its original lastIndex refinement and its
eager size initialization. Ordinary ArraySequence still takes its
own actual List path. Embedded and pinned stock probes separately
verified nullable result metadata, repeatability, exact callback and
index-failure order and zero enclosing iterator acquisitions. Unsafe
unrepresented receiver combinations remain located before publication.
True-upstream Range result composition remains outside these bounds.

Four full unchanged historical test IDs recovered. Two historical
negative assertions remain active and now conflict with supported
behavior. The first rejects the original checked exceptLast view of
a widened slice, which now returns the expected Subsequence. The
second rejects direct full-width Range.sequence(), which now returns
the same Range without an eager pull or offset calculation. The
retained-only form remains located in isolation. The existing mixed
Span/ArraySequence reads and cursor trace passed separately. The
already-red Range group now executes its direct sequence, widened
exceptLast and retained span arms, while the independent original
retained-sort arm again executes the proven inherited default.

The first freeze exposed a real regression in native Range sort
selection. The replacement proves numeric positional operands
independently of the retained checked ordering slot and composes
both paths without changing any historical assertion. An initial run
of the replacement froze tree `3a581e65d2b8cb062120967e95d911c91771bef2` but was invalidated by host
native-memory allocation failures in a Gradle test process and the
CLI stock JVM. The clean retry used identical checked inputs after
freeing host commit capacity.

[Exact Range, projection, identity and rejection observations](<E:/fenix-validation/bootstrap-m24-range-collect-evidence-20261203/independent review>)
[Final freeze and integrated XML](<E:/fenix-validation/bootstrap-m24-mixed-range-sequence-projection-round-2-retry-20261203/evidence>)

### M24 checked joins, split and pair positions

On 2026-12-03, the JVM backend selected the original checked Sequence
and Empty composition methods and lowered the original generic
JoinedSequence class. Closed applications retain their source operands,
execute the original fallback and seam shortcuts, preserve canonical
Empty and open independent original ChainedIterator cursors. The
checked split binds both positions in order and keeps the original
source objects at the seam. The typed positional proof accepts the
checked leading property of a sequence-valued pair and exact indexed
positions. The directly supported calls preserve named operand order
and propagate original source and callback failures.

Independent stock Java and Ceylon comparisons against the pinned
runtime verified observed virtual sizes and reads, exact borrowed
operand and Empty identities, nullable data, nested joins, separate
cursors and failure/retry behavior before and after the right cursor is
acquired. Both embedded and genuine upstream-linked applications ran
individual checked traces. The old sequence-pair consumer test passed
in full. The old joined directional test reached its retained generated
owner-name assertion after passing its original output. No historical
assertion changed. The old tuple-let group now admits its first arm
through the real JoinedSequence and checked split. A separately
activated mutable reassignment preserved both arrays of values and
the two original halves. The other six exact rejection arms stayed
located without publication.

The compound staged CLI still reaches the older mixed Range and
Sequence dispatch limit in this freeze. First-class split callables and
arbitrary public Tuple operations also remain outside the checked
subset. The two already-red Tuple composition cases remain located
at the first unrepresented checked owner dependency. Original Ceylon
sources and authenticated archive inputs are unchanged.

[Independent stock evidence](<E:/fenix-validation/bootstrap-m24-joined-split-evidence-20261203/independent review>)
[Final freeze and integrated XML](<E:/fenix-validation/bootstrap-m24-checked-join-split-round-1-20261203/evidence>)

### M24 recovery test audit

On 2026-12-03, this process review compared the archived JUnit reports for frozen tree `88b0ff3b` with the test assertions and earlier independent replays. The wrapper had exited 1 in 471.014 seconds. CLI passed 102/140, JVM passed 377/444 and the typechecker passed 174/174, with zero skips. The last five documented clean runs through that freeze consumed about 40 minutes of wrapper time. The review reused those runs. [Frozen regression index](<E:/fenix-validation/bootstrap-m24-checked-join-split-round-1-20261203/evidence/regression-index.md>) · [Timed runs](development-feedback.md#checked-indexed-list-copy-and-projection)

Of the 105 failed IDs, 34 JVM and five CLI first reported a missing expected diagnostic, unexpected emission or success where exit 1 was expected. This identifies cases to investigate. Execution and the remaining assertions in each group determine whether a refusal is obsolete. In the CLI, 25 of 38 stopped at required compilation or linkage before the positive observation. Ten CLI first messages cited the source-library type restriction. Fourteen JVM first messages cited the fixed-Tuple use restriction. Shared messages identify candidates for a common fix. Each affected program still needs its own outcome verified.

| Reviewed case | Coverage to keep and change |
| --- | --- |
| `StreamCompilerTest.originalFoldExecutes` | All five expected output lines passed before the assertion requiring five emitted Iterable defaults observed one. Retain the output. Where unused emission matters, check the specific unwanted dependency. The neighboring size-only sample also hard-codes an obsolete count. |
| `TupleCompilerTest.tupleLetKeepsOwnerEscapesAndOtherPatternsOutsideTheSubset` | Replay established the split values and identities for the first case. Give that case a positive execution assertion. The six remaining cases produced located diagnostics, including a semantic arity error. |
| `SequenceCompilerTest.joinedDirectionalSlicesPreserveCutoverAndVirtualSpan` | The output and several identity assertions passed before a lookup for the private name `$reverse` failed. Replace that lookup with observable seam, identity and demand-order checks. Exercise the later checks that it prevented from running. |
| `CompileCommandTest.invokesOriginalEveryPairAcrossIndependentLibraries` | Producer compilation failed before the consumer could exercise the binary callback, pull order, null and failure identity. Keep the independent consumer and check its runtime inputs when isolating the shared type boundary. |
| Mixed CLI runtime fixtures | Retain exact catches, defining-loader identity, corrupt-input failures and cross-artifact ownership. Correct fixtures that assume application-owned error classes, invoke the retired registered launcher or run a second unrelated check against a still-corrupt bootstrap. Check source attribution against the artifact that owns the body. |

During the plan update, the archived run for tree `3f99aded` showed 654/758 passing in 416.474 seconds, exit 1. The compound Range/Sequence CLI case recovered. Commit `47761a9f` includes an additional CLI test absent from that freeze. The audit counts above remain specific to `88b0ff3b`. [Later regression index](<E:/fenix-validation/bootstrap-m24-pinned-range-compound-round-1-20261203/evidence/regression-index.md>) · [Completion receipt](<E:/fenix-validation/bootstrap-m24-pinned-range-compound-round-1-20261203/evidence/completion.json>)

### First-version runtime and resource removal

On 2026-12-03 the user removed the smaller Fenix-built language archive and the entire JVM Fenix resource tree from first-version scope. Source inspection at `47761a9f` identified 169 tracked files under `jvm/src/main/resources/org/eclipse/ceylon/fenix/`, including 143 Java files. Of the 169, 148 are under `jvm/library` and 21 under `jvm/numeric`. Reproduce the inventory with `git ls-files jvm/src/main/resources/org/eclipse/ceylon/fenix`. The table records inspected dependencies. Execution against a resource-free candidate is pending.

| Consumer | Effect on the cutover |
| --- | --- |
| `LanguageLibraryBuilder`, `LanguageRuntime.prepare`, `SourceLibraryCompiler` | Remove the builder and its slice-specific content pins and verification branch. Preserve upstream archive authentication, matching common/model inputs, collision detection and ordinary source-library JAR publication. The latter currently calls `LanguageLibraryBuilder.packageClasses`. |
| `compileNumericAbi`, `NativeNumbers`, `ScalarLowering`, `JavaEmitter` | Gradle compiles the resource Java into three packaged numeric classfile descriptors. Lowering reads them for embedded numeric bindings. Generated boxes refer to Fenix's resource-supplied ByteValue and NumericValue interfaces. Application and library compilation also stage numeric or throwable source in selected paths. Use the actual runtime's descriptors, boxes and errors. |
| `NativeArraySource`, `ScalarLowering`, `JavaEmitter` | Lowering reads the bundled native Array source and the emitter adapts selected method bodies to its own array storage. Some applications also stage the bundled Util source. The upstream path needs real receivers and verified calls for these operations, including cases currently mixing private and public representations. |
| `PublishedProtocols` and CLI fixtures | The source-library protocol resolver restricts its unary Callable slot and native Boolean box paths to a non-upstream runtime. Verify the actual upstream signatures and calling conventions. The CLI test class contains 47 direct call statements to `copyRuntimeFixture`, which builds the smaller archive. A passing test may also need migration. Existing `stageUpstreamRuntime` fixtures exercise the three explicit JARs. |

The checker loads its own pinned Ceylon bootstrap sources outside the named JVM directory. Its compile-time view of declarations and the ordinary source-library compiler are separate responsibilities. Earlier runtime-product and source-compilation demonstrations remain historical evidence. Running against the three historical JARs demonstrates Fenix caller interoperability. [Existing upstream application and independent-library commands](../usage/jvm-execution.md#run-the-upstream-range-application)


### 2026-12-03 M24 smaller language archive retirement

The implementation removes the standalone builder, slice content verification,
its direct fixture construction and the remaining uses of the registered
launcher in maintained CLI tests. The compiler snapshots the same pinned
historical language JAR it verifies and requires the matching common and model
JARs as explicit Java dependencies. Its class collision checks still cover
every binary in the language archive. Ordinary `--library` output uses the
same sorted, zero-timestamp JAR packaging and transactional publication.
Library provenance reports the InitializationError source only when that
class is emitted by the library.

The migrated application checks values and effects in a class directory and
JAR and checks the defining runtime loader, a pristine second compilation,
an altered-archive rejection and disjoint runtime and application class
entries. The independent Callable producer, consumer and Java observer check
nullable text identity, exact Boolean boxes and results, call slots, owner
paths, callback order and exception identity. Additive, Binary and named
self-protocol tests exercise the historical runtime's verified erased slots
and companion defaults, including virtual source refinements and the
default-argument provider. The named ordering test retains written evaluation
order. First-access and typed failure tests observe the authentic error
owners when linked. A private cursor keeps host String payloads, and a
source-library reader transports both host String and the supplied runtime's
boxed String across the public Iterator slot without perturbing null or
Finished.

The resource tree and its generated numeric ABI are still present for the
second increment. Existing archived descriptions of the former runtime
products remain tied to their original revisions. Current quick-start
instructions use the pinned JARs, and current library instructions use the
independently compiled Callable example.

[Matching clean-run evidence](development-feedback.md#m24-smaller-language-archive-retirement)


#### Remaining mixed fixture work

Round 1 source inspection identified fixture work independently of compiler
diagnostics. These branches must reach their retained observations on the
historical artifacts before marking coverage migrated.

| Fixture path | Finding and follow-up |
| --- | --- |
| Numeric replay in `CompileCommandTest` | `compileNumericReplay` passes the language JAR without common and model. Build all compiler and observer classpaths from the same three paths. Remove `copyReplayLauncher` and the registered program and entry-index receipts. Keep independently compiled argument values, caller effects, exact runtime owners, transactional collision and one corrupted-class probe. |
| Nominal Boolean and cursor test | Observer javac still receives the language JAR alone and the parent test expects the slice's entry count and three receipts. Supply the support JARs. Keep real parse outcomes, canonical singleton and descriptor observations, and check archive rejection by the whole-archive diagnostic. The original Ceylon fixture currently stops at the checked ParseException boundary. |
| Contextual and mixed native String tests | Relocate all three specimen JARs with their applications. Private contextual, category and source-map receipts describe generated classes from retired profiles. Preserve ordinary Java observer values, class owner, exact failure identity and cursor order. Source compilation in the larger test currently stops before the observers. |
| Float archive refusals | Mutating old binding records can no longer probe separate checked capabilities. Use an actual JVM owner mutation for each retained publication boundary and the authenticated historical diagnostic. Keep the error that escapes before ordinary publication and the independent producer and consumer. |
| List prefix, public map and nominal Iterator callers | Some tests stop at checked receiver or source-library type admission before they reach their later observers. Retain the Ceylon sources and meaningful observations. Rebase bytecode or observer assumptions on authentic reified descriptors and runtime owner names as each path starts to compile. |

The old archive receipt and incomplete classpath failures above are fixture
defects. The historical runtime's reified Iterable.map invocation, source
List positions and public nominal Integer and Character transports require
compiler work. The original positive witnesses remain available to reproduce
those boundaries.


The frozen full run confirmed the two regressions in public List positions
and reified Iterable.map at `Locator.ceylon:1:1` and `Cycle.ceylon:3:16`.
The original Comparable trace and the historical Comparison case-owner
checks pass. Source-defined classes in that witness still use a private
checked Comparable representation. The old reflection assertion required
the retired archive's public Comparable owner on the source class. Its
authentic historical counterpart needs checked Comparable companion
linkage before it can make the same public ownership assertion.

The run also confirmed the linked private String cursor, named ordering,
independent public String Iterator and native base iterator observations,
both source-library companion defaults, and the original source first-access
and exact assertion/overflow ownership. The ordinary source-library tests
all ran under their new test class name. [Full results](development-feedback.md#m24-smaller-language-archive-retirement)


#### Independent review round 1 and follow-up implementation

Round 1 found that the first Callable witness exercised host Strings at both
sides of the erased slot. A stock Singleton passed a boxed language String
into a Fenix closure, and a stock AbstractCallable required the boxed value
from a Fenix consumer. Both probes initially failed with ClassCastException.
The closure now unboxes its checked arguments inside the erased slot and
boxes its result. The consumer boxes and unboxes at the same boundary.
The maintained observer uses separately compiled Fenix artifacts and stock
Singleton and AbstractCallable receivers. It checks null, text identity,
Boolean output, callback count and the original thrown instance.

The public List and reified Iterable.map witnesses are restored. Public
List position slots use ceylon.language.Integer for boxed indexes and the
nonempty Sequence result. Lowering unboxes checked public String reads
and evaluates the receiver before the index. The observer verifies signed
positions, a virtual override and both failure cutoffs. The original source
Iterable.map fixture binds the authenticated descriptor-bearing slot and
derives the descriptor from the checked String or String? result. The
historical Iterable Java signature represents the absent Null parameter as
Object while the actual reified argument remains the language Null type.
The observers exercise stock BaseIterable and Array receivers, independent
cursors, lazy pull order, typed callback results, failure identity and exact
artifact ownership.

The existing Comparable effect and Comparison owner witness passes. A
separately executable public Comparable ownership and loader test still
fails at the expected return owner. Its source class implements the private
checked Comparable representation. The independent stock Java extrema
witness also remains live and exercises the authentic Comparable companion.

The fixture changes remove registered numeric launcher use, archive index
and profile receipts, and nominal archive-size checks. Surviving compiler
and Java callers use the three explicit pinned artifacts, including the
relocated Contextual observer. The latter uses the stock `Using$new$` JVM
initializer. The nominal Java observer passes before its Ceylon application
reports the existing ParseException admission gap. The rebuilt compiler
also drops the unused checked publication result, the runtime publication
mode, and the dead library emitter branches specific to the old builder.

The final focused batch ran ten CLI cases and the five ordinary JVM source
library cases. All JVM cases and eight CLI cases passed. The two failing
CLI cases reported the Comparable public-owner and ParseException
admission gaps above.

#### Rounds 3 and 4

A source-defined application Iterator returning text now boxes a host String
when its checked return crosses the historical `Iterator.next()` slot. A
recursive or forwarding implementation can return a previously boxed String
through the same slot. The lowering evaluates the returned expression once,
then supplies the runtime box, data null or the original Finished singleton.
The application test checks the direct and recursive pull traces and repeated
exhaustion. The embedded run was a focused development check.

The source-library producer and reader use `Iterator<ceylon.language.String>`
in Java. The historical Iterable defaults consumed the actual Fenix producer's
erased next results in a separate Java process. The Fenix reader accepted a Java
producer yielding the stock String box, null and Finished. Independent callers
verified exact exception identity and read counts. Ordinary constructor and
method String values still use `java.lang.String` at direct non-erased entry
points. The frozen Round 4 run exposed an adjacent Java observer that still
declares `AbstractIterator<java.lang.String>`. Its source-library reader now
requires the historical String carrier.

The relocated serialization and metadata observer runs before the category
producer's separate admission failures. Independent stock runs also exercised
the native portions of the Category/Iterable, Boolean stream, Integer parser,
Integer formatting and follow, nullable Array snapshot, Sequence span, collect,
primitive wrapper, Empty/Callable and Tuple witnesses. Their full cross-artifact
observers still depend on successful compilation of the specific producer and
consumer sources. The Float and Byte singleton transports, Character cursor,
optional Singleton, closure and everyPair witnesses still stop at source-library
type admission. Public Iterable still stops at checked refinement admission.
The native String application stops at BaseTypeExpression. Those first
diagnostics leave their subsequent source-dependent observations pending.

A separate Java probe reproduced a defect in the pinned Float implementation.
For the plain Iterable yielding 4, −3, 8 and 2, the historical `Float.min`
returned 8. The Array route returned −3. Both summed to 11, produced −192
and reported a maximum of 8. The historical generic minimum branch invokes
`Math.max`. The maintained minimum expectation still exposes the defect.

[Stock-only probes](<E:/fenix-validation/bootstrap-m24-smaller-runtime-retirement-round-4-20261203/stock-only>)
[Independent cursor producer and reader](<E:/fenix-validation/bootstrap-m24-smaller-runtime-retirement-round-4-20261203/stock-cursor>)
[Integrated results](development-feedback.md#m24-smaller-language-archive-retirement)

#### Round 5

The Java base-iterator observer now passes genuine `ceylon.language.String`
boxes across the reader compiled by Fenix. It checks signed index wrapping,
retry order, fault identity, data null, String identity and repeated Finished.
The source-defined application iterator retains the linked direct and recursive
checks. The separately compiled library test uses the same historical runtime
as the application.

The stock Java Float observer independently checks plain-Iterable sum, product
and maximum, and historical Array extrema. The mixed source-dependent observer
retains the expected plain minimum and signed zero after its other observations.
The native Character checks also run with the stock Enumerable companion.
Full source-dependent observations remain gated by the earlier admission
failures.

Seven focused CLI cases passed. The frozen sibling-free run completed in
553.302 seconds and passed 663 of 760 tests. The base-iterator observer recovered.
The remaining 97 failures include the separate public Comparable linkage
assertion and the source admission and pre-existing JVM suite failures.
[Final frozen run and focused XML](<E:/fenix-validation/bootstrap-m24-smaller-runtime-retirement-round-5-20261203/evidence>)

#### Round 5 approval and closure

Independent review approved the smaller-archive retirement on 2026-12-03.
The reviewed Round 5 manifest
`cd5e5801b03ca588e6b69a99d2a60991da090ca94b28340cb32ba8258b0081eb`
covers 1,351 non-Markdown inputs. They matched the reviewed snapshot and the
staged index, and the explicit historical language, common and model JAR
digests matched before and after the run. The branch records the approved
increment locally and remains unmerged.

The clean wrapper exited 1 in 553.3015594 seconds. It reported 663 passes,
97 failures and zero skips. The remaining suite failures and removal of the
JVM resource tree belong to the still-open M24 work. [Completion evidence](development-feedback.md#m24-smaller-language-archive-retirement)

### 2026-12-03 M24 JVM resource retirement

The second increment starts from the approved smaller archive retirement
`0d1da5c3`. It removes the complete JVM resource root, including 148 library
resources, 21 numeric resources and its empty directories. Gradle no longer
generates the Integer, Float and Byte ABI metadata classfiles from that tree.
The source-checking bootstrap and retained import notices stay in the compiler.

Generated applications and ordinary source libraries link language errors
and first-access initialization failures to the supplied historical language
JAR. Application code still owns its initialization state and transaction.
The language JAR supplies numeric boxes and numerical protocol implementations.
Fenix implements source-defined refinements with the historical JVM slots and
delegates inherited defaults through the supplied companions. Direct smallest
and largest calls reuse the historical runtime's reified entry points.

The unchanged mixed Numeric, Integral, Binary and Scalable fixture produced
the 23-line historical trace, including signed bounds and the order of the
factor, receiver and scale effects. Its classfile calls the historical
Integral, Exponentiable, Binary and Scalable slots. Its output contains only
the generated application and source-defined classes. The unchanged Comparable
fixture matched its trace. Across independent application loaders the same
historical Comparable interface and companion handle the applications'
distinct source classes.

Array construction, indexed reads, copying, predicates, slicing and sorting
use the historical Array and List operations. Generated adapters supply the
checked element descriptor and bridge private source iterators and callbacks
to the runtime interfaces. Focused class-directory and JAR runs exercised
the signed slice bounds, snapshot isolation, stable sorting, the same
callback failure object and a range size overflow before the first comparison.
The README range example and the independently built Callable producer,
consumer and Java observer also ran against the pinned classpath.

#### JVM resource retirement Round 1 frozen evidence

The sibling-free snapshot contains 1,181 non-Markdown inputs under manifest
SHA-256 `0c9b94f5ae2f998338b741ddc84937c08a7c5f5f04502bf1e921bedf1005ce0d`.
The clean staged compiler contains none of the 169 retired resource paths,
the three generated numeric ABI paths or the 166 retired non-license payload
digests. The supplied language, common and model JARs remain separate. The
checker bootstrap and the compiler are present in the stage.

The timed wrapper exited 1 in 536.366 seconds with 610 passes, 150 failures
and zero skips. Round 1 is open for independent review. The case-by-case
comparison records 56 previously passing cases that now fail, including
old copied-body and private-layout assertions to migrate and genuine
lowering failures. Confirmed defects include authentic Boolean values
reaching a host unbox in streams, a rejected print of a concretely reified
callback result, a prepared-checker diagnostic crash on a cyclic source
interface and remaining public/private range and Iterable transport gaps.
[Runtime and complete test comparison](development-feedback.md#m24-jvm-resource-retirement)

#### JVM resource retirement Round 2 corrections

The round addressed the prior-green failures and exercised surviving
assertions after each first blocker. Stream crossings now unbox historical
Boolean values while preserving compiler-owned carriers where needed.
Authenticated Iterable slots handle retained reified calls, virtual
sequence refinements and the checked public/private stream boundaries.
The checked range and sequential transports retain index clipping,
reflection-visible error ownership, receiver order and lazy cursor behavior.

The prepared checker path now reports cyclic inheritance with explicit
runtime inputs. Reified callback results retain their checked print
operation, and genuinely open generic stringification still receives a
located refusal. Unit tests that instrument the checker use the same
prepared-input entry point as the ordinary compiler.

Application and source-library callers supply the historical JARs wherever
their generated code needs them. Moved assertions check observable source behavior,
historical class owners and original failure identity. Former refusal
inputs verified to execute correctly now exercise their accepted behavior.

The frozen snapshot matched 1,181 input hashes under manifest SHA-256
`9d363bad7a1ac8b781d001cb397647f1ebea8bf749060c2ffddadd59d725201f`.
All 56 cases that newly failed in Round 1 passed, with 668 passes, 92
failures and no skips in 469.385 seconds. The 92 cases also failed in the
approved smaller archive baseline. [Timing, JUnit XML and artifact checks](development-feedback.md#jvm-resource-retirement-round-2)

Independent Round 2 required changes. The saved Measure case reached Java
emission and exposed a new first blocker. Its narrowed historical `Empty`
receiver was assigned a call to a private Fenix iterator slot. The original
saved Measure trace and canonical Empty identity were still blocked there.
Several already failing range, stream and diagnostic fixtures also reached
assertions that still described the retired implementation.

#### Reassessment against the historical runtime

The full `everyPair` producer still fails admission of its `Character?`
stream element. A separate direct native-String case compiles with both the
approved smaller archive and resource retirement Round 2. Both execute the
same failing cast from the historical String iterator to a private generated
iterator. The fixed Tuple value and tag at literal indices execute and print
`7` and `tag`. The typed suffix and open-tail reversal still get located
refusals. These are candidates for the next recovery decision. The replay
evidence also keeps fixed unary source-library Callable admission, Sequence
composition and independently compiled source-library interoperation visible.
[Frozen independent replay evidence](<E:/fenix-validation/bootstrap-m24-jvm-resource-retirement-round-2-20261203/evidence/reassessment>)

#### JVM resource retirement Round 3 corrections

The lowered loop recognizes a value with the historical `Empty` carrier as
an authentic Iterable receiver. The loop invokes `Iterable.iterator()` and
`Iterator.next()`, preserving ordinary exhaustion and the loop `else`
branch. A statically absent element keeps its bottom type in that loop.

The reviewer's minimal `replay(3:0)` prints `finished`. The unmodified saved
Measure source reproduces all 28 lines, including zero and negative lengths,
independent traversals and the distinct sequence and range cases. A separate
Java observer confirms the factory returns the same historical `empty_`
instance for zero and negative lengths and receives the historical
`finished_` from its cursor. A source-defined method that returns a
`Range<Integer>|[]` replays the empty and nonempty paths and catches an
abrupt endpoint in the original order.

An independent replay also reached two historical slice failures behind earlier
test blockers. A checked element read on a public Sequential now calls the
verified List slot. A same-element nonempty guard on a public Sequential tests
the historical Sequence interface. Both original witnesses execute, and the
extended replay observes receiver and bound order, the present indexed value,
absence, and both outcomes of the nonempty test.

The original packaged Range fixture reached its separate FormatterInputs
source-library compilation after its application trace and Java iteration
observer passed. The same standalone source-library compile fails with the
same located import and type diagnostics on the approved smaller archive and
resource retirement Round 2. That admission gap still blocks the Java observer
of the formatter's public signatures.

The frozen snapshot matched 1,181 input hashes under manifest SHA-256
`f899fee695bd4edc36d5ca92ac1591e0d490c2c1d9e8ef85cf4fd8db142d00a1`.
The 585.741-second wrapper ran 760 tests with 681 passes, 79 failures and
zero skips. It recovered 13 previously failing cases and all previously
passing cases still pass. Independent Round 3 required migration of Array
rejection fixtures whose exact inputs now compile and run.
[Timing, XML, artifact checks and full replay evidence](development-feedback.md#jvm-resource-retirement-round-3)

#### JVM resource retirement Round 4 corrections

The Array fixture now executes the six verified slice forms, direct ordering,
in-place mutation, constructor snapshot, nullable widening and the checked
Iterable and index boundaries. It checks values, endpoint evaluation order
and genuine Array member descriptors. Focused rejection cases still exercise
unsupported bound operations, receivers and callbacks. The source-defined
`collect` test now observes its actual override. The audited Stream and
assertion tests execute their verified positive cases and retain genuine
diagnostic and publication checks.

A retained `iterator` on a checked `Range<Integer>|[]` now calls the same
historical interface as a direct invocation. The original stored Measure
reference compiles, and its consumed form prints `1`. Its extended witness
evaluates the receiver once, opens two independent cursors and observes
historical exhaustion for both a consumed Measure and a zero-length Measure.
The member call remains `ceylon.language.Iterable.iterator()`.

#### JVM resource retirement Round 4 approval and closure

Independent review approved the completed resource retirement on 2026-12-03.
The reviewer ran the packaged Array and Measure applications against the
three historical JARs. Both matched their 19-line oracles. The inherited
cursor method retains the historical Iterable owner. The approved
smaller-archive retirement remains recorded in `0d1da5c3`.

The reviewed Round 4 manifest
`ae15d3b7a5d2f8544fc8b40b72808aa6b41fb0c38265165389fb8617be7e5916`
identifies 1,181 non-Markdown inputs. The 565.287286-second clean wrapper
exited 1 with 688 passes, 73 failures and zero skips. Six existing cases
recovered and the new Array check passed. The staged compiler excludes all
169 retired paths, the three generated numeric metadata entries and the 166
retired non-license payload digests. Both retirements are approved for the
local branch. M24 remains open for recovery and the branch remains unmerged.
[Final wrapper, test comparison and artifact evidence](development-feedback.md#jvm-resource-retirement-round-4)

The final staged baseline repeated the diagnostic probes with the explicit
historical pins. The direct String `everyPair` program compiles with exit 0.
Its JVM run exits 1 with the same cast from the historical
`String$StringIterator` to a generated cursor seen on the smaller archive
baseline. The full producer still stops at source-library admission of its
`Character?` stream element, before the independent callback observer.

The fixed Tuple literal index control compiles and runs with exit 0, printing
`7` and `tag`. The typed suffix and open-tail reversal compile with exit 1
at 1:63 and 1:56, respectively, and publish no application. Closed and open
Tuple slice operations, joined Sequence reads and split results remain
recovery candidates. The case comparisons retain separate Iterable reified
member and refinement gaps, opaque owner checks and mixed rejection fixtures.

The Java-only Float probe compiled and exited 0 with the three supplied JARs.
The plain Iterable minimum is 8 and the Array minimum is −3. Both produce
sum 11, product −192 and maximum 8. The maintained Float source-library
observer still expects the mathematical minimum and remains blocked by
its earlier admission checks. FormatterInputs and fixed unary Callable
likewise leave their later Java observer assertions blocked by admission.
The 73 failures count test cases, and the per-case evidence records each
first reached blocker.
[Final baseline probes](<E:/fenix-validation/bootstrap-m24-jvm-resource-retirement-round-4-20261203/evidence/reassessment/final-replay.log>)
