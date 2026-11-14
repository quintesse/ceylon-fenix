# M16 planning probes: generic callbacks and required currying

2026-11-14. **Historical planning probes; M16 is accepted but not implemented.**
See [authorization §16.2](../../../docs/history/milestone-16-generic-callables.md#162-user-acceptance-and-implementor-handoff-2026-11-14).
Preserve this baseline when adding separate production acceptance. All Ceylon
fixtures and the Java prototype here are synthetic. Original source inspection
is a separate read-only operation. See [investigation](../../016-generic-callables-investigation.md),
[proposal](../../016-generic-callables.md) and [history](../../../docs/history/milestone-16-generic-callables.md).

## Reproduce from ceylon-fenix

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :cli:prepareCompiler --offline --console=plain
# Only this inspection command reads the reference checkout; it runs no compiler.
python specs/experiments/016-generic-callables/inspect_sources.py --legacy ../ceylon-eclipse --output build/investigation-016-sources/source-evidence.json
python specs/experiments/016-generic-callables/run.py --jdk $env:JAVA_HOME
```

The source inspector pins upstream HEAD, compares 35 full git blobs with checkout
bytes and compares existing bootstrap resources where present. The checked-in
[source manifest](source-manifest.json) records this investigation's result. It
does not import those files, emit them, rebuild the historical semantic graph or
measure a native class closure.

The runner makes a unique ignored `build/investigation-016/<timestamp-id>/`,
copies five staged compiler JARs, CLI, candidate and the unmodified M14
BaselineProbe.java, and records hashes and commands with stdout/stderr/elapsed
time. Its 300-second child limit is a planning-runner bound, not an acceptance
performance allowance. There are no parallel suites, shared semantic models,
production hooks installed globally, source/library rewrites or runtime inputs.

It verifies these separate evidence categories:

1. All 15 synthetic cases parse; 14 pass independent semantic checking. The wrong
   callback argument intentionally fails with the original frontend diagnostic.
2. All 30 mixed API batches reject before emission/publication; 24 reach the
   checker, six reject at syntax. Two argv orders do not permute actual traversal
   because validateSources sorts. Future implementation acceptance adds physical
   filename/declaration/package permutations.
3. Candidate CLI exits 1 with located typed admission errors, empty stdout and no
   output/staging. This is not M16 execution.
4. The **unchanged closed M15** canonical fixture executes through Fenix as
   classes and JAR with its 31-line oracle and java.base dependency set.
5. The **handwritten** RepresentationProbe compiles with an empty classpath,
   runs the proposed 21-line oracle and verifies retained object identity.
   javap shows final captured fields and Object/reference/primitive signatures;
   jdeps reports java.base. Some incidental stages use Java lambdas; this is
   neither generated Fenix code nor a complete adapter/lowering correctness test.

Fresh home/scrubbed Java overrides, explicit copied inputs and command checks
exclude sibling paths from compiler arguments. These are input audits, not
OS-enforced filesystem/network denial. Full regression/clean build gates are
not run by this planning script. Failure stops the run; no partial result is a
passing summary. Preserve this baseline script when adding production acceptance.

## Proposed future canonical Fenix execution

The following compile currently fails. Only run subsequent commands after a
future approved implementation produces exit 0; compare both runs to
[candidate.expected.txt](candidate.expected.txt), including the final newline:

```powershell
$s16 = 'specs/experiments/016-generic-callables/candidate'
$o16 = Join-Path 'build' ('m16-canonical-' + [guid]::NewGuid().ToString('N'))
& "$env:JAVA_HOME/bin/java.exe" -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $s16 --out $o16 --entry app::run "$s16/data/Records.ceylon" "$s16/flow/combinators.ceylon" "$s16/app/run.ceylon"
if ($LASTEXITCODE -ne 0) { throw 'M16 compilation failed; do not execute artifacts' }
& "$env:JAVA_HOME/bin/java.exe" -cp "$o16/classes" org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$o16.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$o16/classes" .
& "$env:JAVA_HOME/bin/java.exe" -jar "$o16.jar"
```

These commands are a future oracle contract. The passing Java prototype and
M15 control must never be substituted for M16 Fenix acceptance or unchanged
library execution. See spec 016 for the full positive/negative and regression
requirements and the accepted runnable implementation checkpoints.

## Separate production acceptance

The planning material above retains its historical meaning. M16 now has actual
Fenix lowering and a separate production runner; see
[implementation evidence](../../../docs/history/milestone-16-generic-callables.md#163-production-implementation-and-validation-2026-11-14).
From the project root after staging the local compiler:

```powershell
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME
```

Default execution covers the canonical class/JAR oracle, generic and curried
controls, typed recursive adapters, capture/identity/failure retention, logical
and semantic negatives, six API barrier/permutation batches per family, physical
CLI permutations and every inventoried binary collision in classes/JAR inputs.
It copies the five compiler JARs and CLI, scrubs Java overrides, uses a fresh home,
records hashes/commands/exits/timings and runs commands sequentially. Four API
fragments run sequentially under their existing 600-second process bounds.
No new runtime input, deadline override or copied source tree is needed.

`--smoke` runs only execution controls and reports SMOKE_ONLY with
`complete_acceptance: false`; it is incremental feedback, never full acceptance.
Use [the review handoff](../../016-generic-callables-review-handoff.md) for the
spec-to-test map and subsequent independent review. String predicates stay parked;
newly demonstrated complete unchanged original-library execution closures: zero.
