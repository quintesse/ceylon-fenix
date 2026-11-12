# M12 planning experiments: conditional expressions

Planning-only, against unchanged M11 Fenix 379c76e. These files are synthetic
fixtures/harnesses and a **handwritten Java prototype**, not production lowering.
The [specification](../../012-conditional-expressions.md) was accepted for
implementation on 2026-11-12. These remain baseline investigation artifacts;
production implementation/results must be recorded separately.

Run from the ceylon-fenix root with local JDK 25:

    $env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
    .\gradlew.bat :cli:prepareCompiler --offline --console=plain
    python specs/experiments/012-conditional-expressions/run.py --jdk $env:JAVA_HOME

The first run explicitly acquires seven original Ceylon files, language/LICENSE
and dist/NOTICE from pinned Git blobs at upstream
060c4faecbcf0f334565832354683b4bb1d31e2c. It preserves bytes, headers, paths and
SHA-256 values; no source is copied into production. The snapshot is reference
material, not a closed executable library. No native source is adapted.

To repeat with **no sibling acquisition**, use an existing snapshot:

    python specs/experiments/012-conditional-expressions/run.py --jdk $env:JAVA_HOME --snapshot build/investigation-012/20261112-093830-b6eb2895/pinned

Each run creates a fresh ignored build/investigation-012 timestamp/UUID directory.
It copies the five staged compiler JARs and compile launcher, records hashes,
clears ambient Java option/classpath variables and uses explicit command inputs.
The Java probe and prototype compile with release 25, no annotation processing,
empty source/module paths, and separate classpaths. Application execution runs
from a fresh directory. No compiler/runtime invocation names the sibling path.
This is input isolation, not OS-enforced filesystem/network denial.

## Contents and measurements

- AdmissionProbe.java measures parser, original syntax and independent semantic
  checking separately, then invokes the unchanged compiler with fail-fast emitter
  and publication hooks. It reports whether the compiler actually called its
  checker. It never treats separate checking as a later phase after syntax rejection.
- run.py supplies sixteen cases: candidate; generics; instance initialization;
  passive diamond; scalar if; paired then/else; exists expression; text default;
  nonoptional default warning; exists else-view; standalone text then; two semantic
  errors; and excluded optional numeric, multiple-condition and reference-result forms.
- candidate/ contains the canonical two-file proposed Ceylon application.
  candidate.expected.txt is the exact 26-line future execution oracle.
- ConditionalPrototype.java implements that observable behavior by hand with
  Java branches/local snapshots. It is not emitted by Fenix, not a translated
  original library body and not a substitute for production acceptance.

The runner also parses the seven originals and runs original-syntax admission,
without claiming semantic checking/native selection or execution for them.
It compiles/runs the **unchanged M11** canonical application as actual Fenix
execution evidence and compares M11's separate 25-line oracle.

## Observed results

Final expanded run: build/investigation-012/20261112-094754-45cfdd54.
See [dated history](../../../docs/history/milestone-12-conditional-expressions.md)
for initial attempts and the earlier 14-case runs.

| Boundary | Observed |
| --- | --- |
| Parser | All 16 synthetic cases and all 7 original snapshots accepted |
| Original syntax | 14 synthetic cases rejected, including candidate/operators/generics; initialization and diamond accepted. All 7 original snapshots rejected |
| Independent semantics | 14 synthetic cases accepted; optional then RHS and non-Boolean condition rejected. Nonoptional text default emits warning; exists else-view checks as String? |
| Compiler typed admission | Initialization and diamond rejected; other 14 never reach compiler checking/lowering |
| Emission/publication | All 16 rejection probes avoid hooks, artifacts and output; candidate CLI exits 1 in both operand orders |
| Actual Fenix execution | M11 application prints exact 25-line oracle; **no M12 or original library execution** |
| Handwritten representation | Java class/JAR forms print exact 26-line oracle; jdeps java.base |

commands.json records argv/cwd/expected/observed exit; per-command stdout/stderr,
summary.json, pinned-sha256.json, compiler-sha256.json and inputs-sha256.json retain
evidence. Passing counts are baseline boundary/prototype checks, not M12 acceptance.
Do not alter this baseline harness to report future support as historical evidence;
add a distinct production runner after approval/implementation.

## Production M12 acceptance (separate evidence)

`production.py` and `ProductionAdmission.java` exercise the implemented compiler,
using copied compiler/source inputs and fresh output paths. They do not reuse the
handwritten prototype as an oracle or alter the baseline assertions above.
Run after staging the production compiler:

```powershell
python specs/experiments/012-conditional-expressions/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

The exact two canonical sources are compiled through Fenix. Class-directory and
executable-JAR execution must match `candidate.expected.txt` byte-for-byte after
platform-newline normalization, including its final newline. The runner inspects
all three expected binaries with javap, checks class/JAR inventory and java.base
with jdeps, verifies exact source-map coordinates, and permutes real declarations,
members and source filenames. Carrier/context, snapshot/default/physical-null,
laziness/loop and eight abrupt-completion controls use actual Fenix applications.

Twenty-seven semantically valid excluded families have declaration-only,
use-before/use-after and separate mixed-batch variants in both operand orders.
Seven semantic-error families and four explicit-Java physical-null exclusions
have separate API and CLI evidence. The API probe independently measures parser,
original syntax and frontend checking, then enforces fail-fast emitter/publication
barriers. A frontend-accepted void arm is a typed exclusion (Anything carrier),
not a semantic-error claim. The production runner retains exact diagnostics and
stable unresolved-name code checks. No baseline rejection evidence is relabeled.

Each production run writes copied hashes, `commands.json`, admission boundary
reports and a final `summary.json` under ignored
`build/acceptance-conditional-expressions/`. Failed development runs remain
separate. See [implementation evidence](../../../docs/history/milestone-12-conditional-expressions.md#123-implementation-and-validation-2026-11-12)
and the [review handoff](../../012-conditional-expressions-review-handoff.md) for
observed final gates and review instructions. M12 is closed after independent
review; see history §12.7 for authorization. Baseline `run.py` intentionally expects M11 rejection and must be replayed
with M11 binaries if needed; it is not a passing M12 production gate.
