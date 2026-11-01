# M10 reproducible investigation probes

**These historical investigation probes record M9 baseline rejection.**
The `run.py` runner remains separate from M10 production acceptance.
See [spec 010](../../010-interface-properties.md),
[investigation](../../010-interface-properties-investigation.md) and
[dated history](../../../docs/history/milestone-10-interface-properties.md).

## Production M10 acceptance

`production.py` is separate from the historical rejection probes. After staging
the current compiler with `:cli:prepareCompiler`, run:

```powershell
python specs/experiments/010-interface-properties/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

It copies the five staged JARs and exact four-file candidate to a fresh ignored
evidence directory, checks both source operand orders, the tracked oracle in
class directories and JARs, binary inventory, Java defaults, source maps,
`java.base` dependency, interface and class declaration order permutations, changing reads
through an explicit local utility, seven failing read paths with explicit local
Effects, and located CLI rejection of excluded declaration shapes without
output publication. Thirteen property-adjacent negative families run as
declaration-only, separate unused-read, preceding-use and following-use batches
in both source orders. The separate
`ProductionAdmission.java` checks those batches through fail-fast emitter and
publication hooks. Twelve frontend semantic-error families run in both orders.
The historical `run.py` deliberately retains its M9 baseline expectations; use
it only with M9 binaries, not as an M10 acceptance check.

Run from `E:/ProjectsOther/ceylon/ceylon-fenix` with JDK 25 and Python 3:

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/010-interface-properties/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

The optional --jdk defaults to JAVA_HOME/PATH. Each run creates a unique ignored
`build/investigation-010/<UTC timestamp>-<random>/`, preserving prior/failed runs.
It copies and hashes the five staged compiler JARs, copies the source-launch CLI
and candidate sources, generates synthetic cases, and logs exact commands, working
directories, expected/observed exits and stdout/stderr. Pinned-source comparisons
are separate read-only Git commands. All generated sources/classes/JARs/logs live
under build; none becomes a production dependency or source input.

| Probe | What it asserts |
| --- | --- |
| PropertyProbe + candidate | Real frontend success in both operand orders, lazy Value flags, interface-root/inherited identity, distinct exact class actuals, unrelated same-spelled identities; located current backend rejection with fail-fast emission/publication hooks |
| 26 generated frontend cases | Fourteen valid shapes including future excluded neighbors and twelve frontend semantic errors; same backend hook checks. A probe exit 0 verifies the expected outcome, not successful compilation |
| Five declaration/use families | Constant computed getter, block, nullable, reference and hierarchy; before/after unused caller in one file, plus mixed valid-entry/use/declaration files in both operand orders. Twenty API and twenty CLI rejected batches |
| Throwing sources + Effects.java | Four frontend-valid programs (read, pair, inherited method, throwing receiver) with an explicitly supplied local utility; four current API and CLI rejections. The class files are supplied only through existing JavaDependencyInputs/--java-dependency |
| DefaultGetterPrototype.java | Handwritten ordinary-Java representation of the candidate, matching the exact 29-line oracle in directory/JAR JVMs; same-instance assertion and four abrupt-completion runs. This is not Fenix output |
| javap / jdeps | Inspect default getters/virtual calls and java.base-only dependency closure of the handwritten JAR; no source-map or production-isolation claim |

CLI rejection requires exit 1, empty success stdout, located errors, no destination
or staging and no internal-failure text. API checks require located expected
diagnostic origin, empty artifacts and hooks never reached. Frontend-invalid
fixtures must have semantic errors; semantically valid backend exclusions cannot
substitute parser/lexer/semantic failure. Block/tuple exclusions may stop the
compiler at original-syntax admission even though the separate frontend probe
checks them successfully.

The copied compiler's input paths contain no sibling checkout. The runner reads
legacy HEAD/status and compares Collection, Iterable, Enumerable, Ordinal,
Resource, DeclarationVisitor and RefinementVisitor to pinned revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, recording normalized equality and both
actual byte hashes. No original library body is compiled, extracted or rewritten.
This input/source audit is not an OS-enforced filesystem/network trace.

The canonical source's future execution oracle is candidate.expected.txt.
throwing/run.ceylon is the direct-read variant; run.py generates three other
variants without modifying that tracked input. In each handwritten failure run,
stdout is exactly `FAIL` plus newline, runtime exit is 1, and stderr identifies
IllegalStateException: getter-failed. Later effects cannot occur. The future
production matrix additionally requires changing getter results, snapshots,
throwing default bodies/overrides, source maps and dependency-isolation regressions
as specified in spec 010; those are not claimed by this baseline investigation.

## Recorded run (2026-11-01)

The corrected full runner passed **95 logged commands plus seven pinned blob
comparisons**, including **52 API rejections and 26 CLI rejections**, at
`build/investigation-010/20261101-085301-7d57993b/` on Windows/Temurin 25.0.4.1.
All six handwritten execution processes matched the positive/failure oracles.
The earlier partial run and corrected dependency-option error are preserved in
the linked history; they are not counted as a successful full run. Production
source/build behavior was unchanged and M10 was proposed, awaiting approval at
the time of that run. Subsequent user approval is recorded in history §10.2.
