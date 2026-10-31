# JVM language-library reuse: reproducible investigation

Planning experiments only. No production implementation or copied runtime is
installed in Fenix. See the [report](../../language-library-reuse-report.md) for
ABI/source anchors, the complete roadmap and approval decisions, and
[proposed M8](../../008-reference-objects.md) for the next executable scope.

## Inputs and provenance

Fenix baseline: `eead4df16886933145a3a30ea751d3a5eaef7850`.
Legacy input: `060c4faecbcf0f334565832354683b4bb1d31e2c`.
Environment: Windows, Python 3.14, Temurin `25.0.4.1+1-LTS`, Gradle 9.2.1.
Initial working-tree changes were preserved: PLAN, spec 008, its six probe files,
and the investigation brief. No root clean, production test suite, commit,
delegation or legacy build was run. Runtime/application processes are time-bounded.

`inventory.py` reads **pinned git objects**, not working/generated files, from an
explicitly provided input checkout. It copies 726 tracked inputs into a new
snapshot and records path/revision/SHA-256, group ownership, language, licensing,
generation data, build/runtime roles and native file exclusions. All original
source headers survive. Source packages and attribution remain unchanged except
the explicitly described extracted StringLeaf experiment. Relevant Apache and
GPL/ClassPath licenses and upstream NOTICE accompany the snapshot. No imported
code is stored as production source or hidden in a checked-in binary.

The snapshot acquisition envelope includes complete `language/src`, `runtime`,
`template`, model/common sources and the old classfile reader, plus build/license
references. It intentionally exceeds the proposed runtime closure. The reader's
GPLv2 plus Classpath Exception provenance differs from language/model/common;
its inclusion is a compile control, not an approved dependency. The one common
ModuleDescriptorReader proxy lacks a per-file license header; inventory records
that fact instead of fabricating one. Review its component provenance before any
new production import.

The final runner reads only the **explicit snapshot**, the three probe Java
sources, current Fenix staged compiler JARs/launcher and squares example, the
pinned Gradle wrapper/cache, and the supplied JDK. It does not open or search the
sibling checkout. A copied snapshot directory can be moved elsewhere; it is a
declared source input. No downloaded or preinstalled Ceylon distribution, seed
binary, repository or forked compiler is used. This is explicit-path isolation,
not an OS-enforced filesystem/network audit.

## Reproduction from the Fenix root

Use a fresh snapshot destination; acquisition refuses to overwrite an existing
one. The following is the executed acquisition command (later enrichment adds
group roles to the tracked inventory; source hashes are unchanged):

```powershell
python specs/experiments/language-library-reuse/inventory.py --legacy ../ceylon-eclipse --snapshot build/experiments/language-library-reuse/snapshot-060c4fa --inventory specs/experiments/language-library-reuse/inventory.json
```

This command deliberately reads the declared legacy source input once. On another
machine point `--legacy` to any checkout containing that exact commit. Do not
build it. To reproduce execution without that checkout, copy the snapshot with
its `inventory.json` and use that explicit path below.

The five existing compiler JARs were already staged. If needed, provision the
existing Fenix build dependencies and run the existing `:cli:prepareCompiler`
task; do not delete older evidence with a root clean. Then:

```powershell
python specs/experiments/language-library-reuse/run.py --snapshot build/experiments/language-library-reuse/snapshot-060c4fa --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

The runner creates a new timestamp/UUID directory every time. Every subprocess
has explicit arguments/cwd/timeout; it removes ambient CLASSPATH and Java option
overrides. The actual javac classpath is explicit, source/module/processor paths
are empty, release is 25, and annotation processing/implicit source compilation
are disabled. It never uses a failed javac directory as a runtime artifact.
Gradle operates only on a newly generated independent build under that run, with
the pinned Fenix wrapper, no external dependencies, `--offline --no-daemon`.

Final verified run:

`build/experiments/language-library-reuse/run-20261031-212053-e949044f/`

Runner exit **0**: **21 expected subprocess outcomes**, including **three
intentional javac exit-1 failures**. Library JVM-mode analysis exits 0 as a probe
process while reporting the asserted **157 semantic errors**; it is not a passed
JVM library typecheck. Eight user case checks pass with expected executable
rejection, and no output applications are published for those cases.

Evidence inside that directory:

| File | Contents |
| --- | --- |
| `results.json` | Every command, cwd, exit, elapsed time, stdout bytes in hex and stdout/stderr filenames |
| `*.args` | Exact javac options, explicit classpath and sorted source lists |
| `inputs.json` | Revision/snapshot/source counts and limitations |
| `artifacts.json` | Relative class/JAR paths, sizes and SHA-256 (including copied compiler inputs) |
| `generation.json` | All eight regenerated wrappers match checked-in text modulo newlines |
| `failures.json` | Error counts, distinct unresolved-symbol labels and missing-package labels |
| `*.stdout`, `*.stderr` | Exact process output, including full failed compilation diagnostics |
| `library-model-{any,jvm}/` | Per-source raw AST counts and semantic reference edges |
| `source/` | Exact disposable source copies, with the one recorded template adaptation |
| `gradle-foundation/` | Reproducible standalone Gradle build and JAR, not a production subproject |
| `scalar-app/` | Unchanged production-generated source/classes/source map |

After the run:

```powershell
python specs/experiments/language-library-reuse/analyze.py --run build/experiments/language-library-reuse/run-20261031-212053-e949044f --out specs/experiments/language-library-reuse
git -c core.whitespace=cr-at-eol diff --check
```

The analyzer has no third-party dependencies. Its Tarjan SCC traversal is
deterministic. It preserves the distinction between actual semantic references
and curated architecture edges; neither is advertised as a complete minimal
JVM-linkage graph.

## What actually ran

| Evidence class | Source/control | Result and limit |
| --- | --- | --- |
| Raw Java runtime calls | 64 metadata definitions + 14 unchanged Getter/VariableBox helpers; FoundationProbe | Captured counter reaches 42, null/reference transport and runtime TypeInfo annotation work; javac/Gradle pass; jdeps java.base. Does not implement Ceylon Callable |
| Raw Java source compilation | 312 model/common/old-reader Java sources | Pass; jdeps java.base,java.logging; not a working runtime metamodel |
| Raw Java runtime call | Actual compiled JDKUtils.jdk | Prints `host=25.0.4.1 legacy=JDK7`: incorrect modern-host classification reproduced |
| Extracted real implementation | String.getSize/getEmpty into `ceylon.language.StringLeaf` | Original bodies, signatures and header preserved; class renamed, rest omitted explicitly. Six empty/Unicode/combining/surrogate/NUL inputs and null failure pass. No boxed API or full String claim |
| Failed complete source | Entire unchanged String.java against foundation only | 749 errors, 50 distinct symbol labels; missing BaseCharacterList, BaseIterable/BaseIterator, TypeDescriptor, interfaces/helpers/annotations |
| Failed expanded closure | All 475 Java files; actual template outputs | 5,932 errors, 168 labels; generated Ceylon classes absent, plus obsolete javax.annotation.Generated |
| Failed modernized closure | Same closure after one template import change | 5,916 errors, 167 labels; Generated errors removed, real library cycle remains |
| Real Fenix frontend | LibraryModelProbe in experiment-only semantic package | 223 files ANY: 0 errors; JVM: 157 errors in 13 files needing genuine JDK models. Fresh graph per process, no fake types |
| Real Fenix frontend + unchanged backend | FrontendProbe's eight sources | String/Character/List; Singleton/empty iteration; emptyOrSingleton; class/interface/property; map lambda; exception; metamodel; generic Box all check. All compile attempts reject as expected without publishing |
| Unchanged production backend | Copied five-JAR compiler compiles existing squares | Separate process with generated classes + foundation JAR prints `sum of squares: 55\ntrue\n-2\n-1\n` after newline normalization; application jdeps java.base |

The full source attempts are the blocking raw-Java probes for String,
collection/iterator, callable/property and exception/metamodel boundaries. Their
next dependency is the actual generated Ceylon closure, not an empty stub. These
runtime operations were **not executed**. Ceylon-implemented emptyOrSingleton
cannot be emitted by the production scalar backend; no Java-only imitation was
counted as library execution. No historical binary or standalone lowering sketch
was executed. The scalar coexistence control uses the foundation JAR only, not
the complete runtime.

## Exact adaptations and intermediate failures

1. `run-20261031-205931-43a8fe56`: initial foundation, full-Java failures and scalar
   coexistence controls; later probes were not yet present.
2. `run-20261031-210118-b8863240`: model/common compile passed. Probe compilation
   failed because a javac argfile classpath wildcard was not expanded; no frontend
   result was claimed. The runner now enumerates the five JAR paths explicitly.
3. `run-20261031-210217-0f0e55e3`: frontend run stopped on the third fixture because
   the fixture referenced nonexistent `coalesce`; real checking correctly rejected
   it. Replaced that fixture with the actual `emptyOrSingleton` declaration.
   Full-library ANY/JVM model runs completed and exposed the 0/157 distinction.
4. `run-20261031-210349-5f2ffaa8`: all added probes completed, including isolated
   Gradle and extracted leaves, modern Generated import and eight user cases.
5. `run-20261031-211151-43a681c0`: verified license/notice packaging in both
   experimental foundation JARs. Source/runtime outcomes were unchanged.
6. `run-20261031-212053-e949044f`: final runner adds artifact hashing and explicit
   exit/output/count assertions; all 21 expected outcomes passed those assertions.

The only legacy implementation edits are **inside disposable run directories**:
regenerate eight wrapper sources from the actual template/filtersets; change the
template import from javax.annotation.Generated to javax.annotation.processing.Generated
for the second closure attempt; extract two whole String static methods into a
renamed leaf class. No bodies/signatures of copied runtime/model classes were
stubbed, simplified or silently removed to make the complete closure compile.
The helper foundation is deliberately an independent selection; it never claims
the omitted runtime exists. FoundationProbe/FrontendProbe/LibraryModelProbe,
inventory/run/analyze scripts and the probe Gradle build are new investigation code.

## Machine-readable deliverables

* [inventory.json](inventory.json): 726 source/resource/reference records in 21
  groups; generator inputs/filter data and native exclusions included. Status
  hints are lexical, not proof of native selection or source-level conformance.
* [semantic-graph.json](semantic-graph.json): 223 source nodes, 5,281 symbol edges,
  1,600 distinct directed file edges, 67 SCCs, largest 150. A node reference graph
  includes metadata/type dependencies; it is not an executable-call-only graph.
* [build-graph.json](build-graph.json): 18 groups / 29 source-anchored edges, with
  classifications and SCCs. Group edges overapproximate class-level reachability.
* [features.json](features.json): per-source parser AST histograms and file coverage.
  Counts include JS/native branches and signatures. Do not treat them as minimum
  JVM feature requirements or completed execution coverage.

Generated classes, JARs, logs and Python caches stay out of the source deliverables.
Only these scripts/probes, machine-readable investigation data, report/spec and
PLAN updates belong to the planning change. README/IMPORTS and prior evidence
remain unchanged. Full production tests, OS denial, other-platform execution and
full runtime initialization are expressly unexecuted.
