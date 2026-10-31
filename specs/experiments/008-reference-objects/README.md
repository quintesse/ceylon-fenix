# M8 reference-object acceptance

Run from the `ceylon-fenix` root with a provisioned JDK 25:

```powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' --offline --console=plain
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3
python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

`candidate.ceylon` is the specification's exact Label/Named example. The runner
copies the five compiler JARs and launch scripts, uses a separate working directory
and application JVM, checks exact output, nested binaries, source maps, java.base-only
dependencies, executable JAR packaging, cross-package aliases, two implementations,
computed getter effects, receiver-before-argument order, narrowed constructor state,
directory/JAR Java inputs, and rejection of mixed batches without publication.
Each invocation creates a new `build/acceptance-reference-objects/<id>` directory
with command JSON and individual process logs. It does not build or read the sibling
legacy checkout. It does not impose OS-level filesystem/network restrictions.

`ReferenceObjectCompilerTest` additionally exercises immutable independent instances,
required scalar/reference/void methods, recursion and loop transfers, ordinary `this`,
compatible direct multi-interface satisfaction, member and local shadowing,
constructor/method evaluation and failure order, short circuiting, nullable snapshots,
covariant bridge exclusions, unused excluded declarations, frontend errors,
exact nested-name collisions in both dependency formats and hostile type prefixes.
The older scalar syntax-gate tests now use object declarations (still excluded) and
generic classes/interfaces (still excluded), preserving their original assertions.

Implementation uses invocation-owned identity maps for source types and refinement
members. Scalar and source-reference carriers form a closed sealed set; the emitted
application contains private nested classes/interfaces, private final state, and
identity-named dispatch methods. The existing standard JavaCompiler file-manager,
isolation, staging and nonreplacing publication path handles the complete class set.
No runtime, semantic stubs, imported sources, ABI promises or Java instance access
are introduced. Full language/library source compatibility remains a final goal,
not a result of this milestone.

Development evidence and implementation command/results are recorded in PLAN §8.6.
M8 is closed after independent review; see PLAN §8.7. The follow-up independently
passed 16 object API tests, 9 CLI tests and 40 copied-distribution processes, plus
supplementary default-admission and dispatch probes. Review evidence is under
`build/acceptance-reference-objects/20261031-235747-6a702ce4/` and
`build/m8-review-followup/56e4a5b1/`. The corrected 219-test clean offline build
is implementor evidence inspected by the reviewer, not independently rerun.

Initial implementation Windows/JDK 25 results before the review correction:
213 clean offline tests, zero failures/errors/skips;
40 copied-distribution object processes; existing scalar acceptance passed;
190 Java-interop, 26 nullable-text and 35 loop acceptance processes passed.
The final object runner also checks valid syntax for named/value constructors,
setters, safe navigation, type tests, super access, serializable classes and
dynamic interfaces before asserting their located exclusions. Final evidence is
`build/acceptance-reference-objects/20261031-233559-2238e779/`. See PLAN for
intermediate compile/fixture corrections, earlier runs and the validation limits.
