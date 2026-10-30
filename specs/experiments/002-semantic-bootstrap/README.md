# Semantic bootstrap investigation

This directory is reproducible evidence for `../../002-typechecker.md`, not production implementation. It reads the pinned legacy source and the already built Milestone 1 JARs, copies a bounded set of Java sources into a new temporary directory, extracts the six real naming methods, compiles on JDK 25, and runs semantic visitors directly. It does not invoke a repository manager, old compiler launcher, custom javac, or language runtime.

From the Ceylon Fenix root, after building/staging Milestone 1:

```powershell
python specs/experiments/002-semantic-bootstrap/run.py --legacy ../ceylon-eclipse --fenix . --jdk "$env:JAVA_HOME"
python specs/experiments/002-semantic-bootstrap/run.py --legacy ../ceylon-eclipse --fenix . --jdk "$env:JAVA_HOME" --reverse
```

The paths are explicit. Python 3.10+ is needed only for this experiment, not for the production Gradle build. The tool prints its temporary output directory and retains `compile.log`, `probe.log`, copied Java sources, and their source inventory. It assumes the pre-Milestone-2 implementation; once production sources are imported, rerunning against a later checkout is not the same experiment.

Default selection: 200 source files, omitting `ceylon.language.impl`, `ceylon.language.serialization`, and every `module.ceylon`/`package.ceylon`. `bootstrap-sources.txt` records the exact selected paths relative to legacy `language/src`. The prototype reads sources from disk; the specified product must read copied resources from its own JAR.

`Probe.java` constructs the language module/package graph and real Units, then runs validation, literal/declaration processing, type resolution, refinement, expression/annotation analysis, and flow. It finishes the language bootstrap before creating the user graph. Expected user outcomes are asserted: valid examples have zero errors; `bad.ceylon` has exactly two expression/name errors; `flow.ceylon` has exactly two flow errors. It also asserts fundamental subtype relationships. `--reverse` reverses the user batch and tests the phase barriers. The driver is intentionally a small experiment with no production API, CLI, or recovery contract.

Observed on Windows/JDK 25.0.4.1+1, legacy revision `060c4faecbcf0f334565832354683b4bb1d31e2c`:

- 25 additional original Java files plus one extracted helper compile against existing model/frontend/ANTLR runtime JARs.
- Default and reversed batches reach `PROBE PASS`; the 200-file bootstrap has zero errors through every phase.
- `--exclude __none__` selects all 223 non-descriptor language sources and also passes.
- `--exclude impl` leaves 217 files and fails because serialization implementations need the internal package.
- `--exclude impl,serialization,meta` leaves 126 files and fails because language annotation types require metamodel declarations.

The bundled source selection retains native headers and backend implementations. Backend-neutral checking does not validate their JVM/JS implementations or provide an executable runtime. The probe deliberately disables the legacy type cache, and propagates visitor exceptions; the production API must additionally restore thread-local settings and isolate repeated invocations. Warning counts, malformed-source handling, CLI contracts, packaged-resource failure behavior, network denial, and cross-platform execution are implementation acceptance work, not established by this probe.
