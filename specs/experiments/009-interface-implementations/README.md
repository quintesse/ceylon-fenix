# M9 reproducible investigation probes

The investigation commands and expected rejections below describe the pre-M9
snapshot and remain historical. For the implemented backend use the separately
named [production acceptance](#production-m9-acceptance); the old runner is not a
current-production regression test.

**Spec 009 was approved for implementation on 2026-11-01. These probes do not
implement M9; implementation has not started.**
See [investigation](../../009-interface-implementations-investigation.md) and
[approved contract](../../009-interface-implementations.md).

Run from `E:/ProjectsOther/ceylon/ceylon-fenix` with JDK 25 and Python 3:

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/009-interface-implementations/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

`--jdk` may be omitted when JAVA_HOME or PATH selects the intended JDK. The
runner asserts the project working directory, creates a unique ignored
`build/investigation-009/<UTC timestamp>-<random>/`, copies the five staged
compiler JARs and records their SHA-256 hashes. It verifies legacy HEAD and
compares ten inspected source files to their pinned Git blobs without writing
to the sibling. Windows checkout line-ending expansion is normalized only for
the comparison; both actual hashes are retained. No legacy source is compiled
or imported by these probes.

All generated cases, outputs, classes, copied JARs and logs stay under build.
`commands.json` records exact arguments and expected/observed exit codes for
logged subprocesses; each command has stdout/stderr files. Ten additional
read-only `git show` comparisons populate `legacy-source-hashes.json`.
The runner fails immediately on unexpected exits or output. Files from failed
or earlier runs are retained. No network or filesystem sandbox is claimed.

## What each probe establishes

| Input/tool | Check and expected result |
| --- | --- |
| `ModelProbe.java` | Real current frontend, no replacement semantic model. Candidate succeeds in both source orders; 17 named cases assert 11 successes and 6 semantic rejections. Probe exit 0 means the expected result was observed, including expected source errors |
| `candidate/` | Four files with aliased/cross-package reference identities, two classes inheriting the same implementation, a third overriding it, and a same-spelled unrelated interface. Frontend accepts; current compiler rejects with exit 1 and no output |
| Generated paired negative `.ceylon` files | Five shapes (body, hierarchy, property, covariance, defaulted arguments), each with an unused calling function before/after declarations and a valid empty entry. All ten CLI compilations must exit 1, print located errors on stderr and publish nothing |
| `AdmissionProbe.java` | Same ten valid negative fixtures through existing compiler API hooks: require located UNSUPPORTED, empty artifacts and absent destination. Fail immediately if emission or publication occurs. No semantic/parser/lexer failure may substitute for the intended admission failure |
| `LoweringPrototype.java` | Handwritten Java default-method and explicit-receiver-helper implementations. Both must exactly match `candidate.expected.txt`; classpath and executable-JAR runs; Java reference identity assertions for self. This is **not compiler-generated acceptance** |
| `JavaSemantics.java` | Java shared-root most-specific diamond prints `left`; Java explicit unrelated-default resolution prints `class`, although the Ceylon counterpart is rejected; covariant reference call prints `true` |
| `javap-bridge` | Assert both Child-returning method and Parent-returning bridge exist. No bridge support is claimed for Fenix |

The helper alternative uses an explicit receiver and forwarding methods for the
primary Greeter example; the independent `Other` naming control uses a Java
default in both modes. These sketches compare the relevant dispatch strategy,
not two complete production emitters. They do not test production maps, isolation,
collision handling, failure publication or unchanged native sources.

## Recorded execution (2026-11-01 Europe/Madrid)

Fenix HEAD `2ba35bed7372be320938e598fe2108b10b6e8bab`, initially clean. Legacy
HEAD `060c4faecbcf0f334565832354683b4bb1d31e2c`; untracked overview preserved.
Windows, Temurin `25.0.4.1+1-LTS` (reported runtime `25.0.4.1`).

1. Initial `python specs/experiments/009-interface-implementations/run.py`
   passed 30 logged commands at
   `build/investigation-009/20261031-230821-96191397/`.
   This earlier version omitted paired CLI neighbors, pin hashes and the Java
   semantic comparison. Its evidence is preserved, not labeled as the final matrix.
2. `gradlew.bat :cli:prepareCompiler --offline --console=plain` exited 0 in
   829 ms: 14 tasks up-to-date. This stages current production artifacts;
   it is not a clean build or test-suite run.
3. Expanded `python specs/experiments/009-interface-implementations/run.py`
   passed **45 logged commands plus ten pinned-blob comparisons** at
   `build/investigation-009/20261031-230954-91e10f1e/`.
   Counts: 19 frontend probe JVMs, 11 rejected compiler CLI JVMs, five Java
   execution JVMs (four alternatives plus semantic control), three javac
   commands, one javap, one jar and five revision/status/version commands.
   All 11 compiler CLI processes exited 1 as expected; all other logged
   commands exited 0. Both alternatives printed the exact 21-line oracle in
   both packaging modes. The semantic control printed `left`, `class`, `true`.
4. Supplementary `AdmissionProbe.java` was then compiled and run against that
   same copied distribution and its ten paired fixtures, using the commands
   below. Both processes exited 0; all ten checks passed without reaching
   emission/publication. Logs are `supplement-javac-admission.log` and
   `supplement-api-admission.log` in the expanded evidence directory.

```powershell
$m9Evidence = 'build/investigation-009/20261031-230954-91e10f1e'
javac --release 25 -proc:none -cp "$m9Evidence/compiler-lib/*" -d "$m9Evidence/probe-classes" specs/experiments/009-interface-implementations/AdmissionProbe.java
java -cp "$m9Evidence/probe-classes;$m9Evidence/compiler-lib/*" org.eclipse.ceylon.fenix.jvm.AdmissionProbe $m9Evidence
```

The current runner integrates that supplement into its existing javac step and
adds one API probe JVM: a fresh full invocation is expected to report **46 logged
commands plus ten Git blob comparisons**. That integrated arrangement was not
rerun merely to duplicate the already executed constituent checks. UTC evidence
directory dates fall on October 31; the user's local execution date is November 1.

No unrelated regression suite, clean generation, legacy build, original library
execution or new Fenix execution capability was tested. Current backend rejection
is expected; no prototype source is injected into production. Compiler inputs are
only staged local JARs and explicit synthetic sources; legacy access occurs only
in the explicit provenance reads. This is not an OS-enforced access audit.

Final checks passed: `git -c core.whitespace=cr-at-eol diff --check`, Python AST
parsing of the runner, local documentation-link resolution, new-file whitespace,
recorded command counts, no staging artifacts and edit-scope verification.
Only PLAN.md and 13 new specification/experiment files are changed; the sibling
working-tree status remains unchanged.

## Reusing the evidence during implementation

Do not change the baseline runner to declare M9 implemented. Preserve this
investigation's expected rejections as historical evidence. Add separately named
production acceptance/tests after approval, using the canonical candidate and
oracle, new output directories, generated source maps and real compiler output.
The full positive/negative matrix is in spec 009; the 17 frontend cases also
include future neighbors that remain unsupported in the recommended milestone.

## Production M9 acceptance

Run after `gradlew.bat :cli:prepareCompiler --offline --console=plain`, from the
project root with JDK 25:

```powershell
python specs/experiments/009-interface-implementations/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

This runner copies the five compiler JARs/scripts and exact four-file candidate,
then compiles both source orders with explicit source root and `app::run`. Separate
class-directory and ordinary executable-JAR JVMs must match the tracked oracle.
It verifies all seven binaries, maps, default methods and java.base-only dependencies
in both packaging forms, using a fresh working directory and explicit JVM user home.

Forty-one negative families each have declaration/use, preceding/following caller
and mixed-file variants in both operand orders: **328 CLI batches**, plus **328 API
checks** in `ProductionAdmission.java`. Imports remain first and file-local.
Defaulted and supplied/omitted arguments, sequenced arities, hierarchies/diamonds,
properties, covariance/nullable signatures, generic/type/metamodel neighbors,
initialization/inheritance, callable/named/spread/local/private/state neighbors and
runtime imports are covered. Semantically valid exclusions require located
UNSUPPORTED; unsupported syntax retains the original gate. The Java import without
explicit inputs retains its established missing-package SEMANTIC category.
API hooks fail on emission/publication; CLI checks require exit 1, empty stdout,
no output/staging and no internal-failure text. No handwritten Java representation
is counted as production execution.

The complete runner passed **345 processes** at
`build/acceptance-interface-implementations/20261101-015529-059a8b15/`.
A final concrete-sequenced fixture correction passed **25 focused processes** at
`build/acceptance-interface-implementations/20261101-020251-f630bf71/`.
Use `--case <family>` only for an explicitly focused development run; omitting it
always runs the complete matrix. Three independent subprocess workers run CLI
negatives; commands and individual stdout/stderr logs are recorded in each fresh
evidence directory. Failed/partial evidence is retained.

JUnit's `InterfaceImplementationCompilerTest` separately exercises refinement/body
identity, actual-object identity, class overrides called from inherited bodies,
annotation aliases, empty/effectful void methods, scalar/reference transport,
recursion/loops, nullable snapshots/null paths, abrupt completion/getter reads,
short circuiting, hostile dependency prefixes, all nested binary collisions in
directory/JAR inputs, unused overridden bodies and precise defaulted-call locations.
The new CLI regression preserves inherited omitted-default exit/diagnostic behavior.

See [M9 history §9.4–9.5](../../../docs/history/milestone-09-interface-implementations.md#94-approved-implementation-and-focused-validation-2026-11-01)
for all commands, failed harness attempts, clean/regression evidence and limitations.
Implementation, validation and independent review are complete. M9 is closed;
see [closure §9.7](../../../docs/history/milestone-09-interface-implementations.md#97-milestone-closure-2026-11-01).
No unchanged library implementation or permanent ABI is claimed.
