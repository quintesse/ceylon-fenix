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
