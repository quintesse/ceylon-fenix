# M14 production acceptance

Run from `ceylon-fenix` with JDK 25 after staging:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
python specs/experiments/014-instance-state/production.py --jdk $env:JAVA_HOME
python specs/experiments/014-instance-state/untaken.py --jdk $env:JAVA_HOME
```

`production.py` is separate from the historical investigation `run.py`.
It copies the five compiler JARs, CLI and unchanged canonical sources into a fresh
`build/acceptance-instance-state/<timestamp-id>/` directory. It records actual
commands, exits, stdout/stderr, input hashes, generated sources/maps, javap output
and a final summary. Only a directory containing a PASS summary is a completed run.
Partial/failed attempts retain their evidence and are not acceptance results.

The canonical exact 26-line oracle is checked in class-directory and executable-JAR
runs, with four binaries and java.base-only dependencies. The two earlier checkpoint
fixtures also execute. Additional synthetic programs cover carriers, exact generic
refinement, nested references, ordering, identity, persistent mutation, exists and
literal-range loops, locals, lazy regions and abrupt completion. Throwing Java code
is an explicit local dependency. `Retention.java` and `Identity.java` are handwritten
reflection **test harnesses of generated Fenix code**, not representation prototypes
or original-library implementations.

`ProductionAdmission.java` runs fail-fast emission/publication hooks for each
negative family in six arrangements: both argv orders, changed sorted filenames
and packages, and moving the entry declaration before the rejected declaration.
The mixed valid source remains present. Four separate JVM partitions divide the
case directories; each invocation remains sequential and every family still runs
all six arrangements. Baseline `run.py`, BaselineProbe and the
pinned source investigation are preserved as historical evidence; they should not
be used as post-M14 positive acceptance commands.

Fresh home, environment scrubbing, copied bytes, argv assertions and runtime
classpaths support isolation. They do not establish OS-enforced network/filesystem
denial. Full M1–M13 regression/publication gates are listed in the implementation
handoff and M14 history. No original library source is imported or executed here.

`untaken.py` is a supplemental compiler-admission gate using the preserved
`untaken-state.ceylon` negative fixture. It verifies both located P2 diagnostics
inside false initializer/member branches, six fail-fast API arrangements and two
CLI orders. It records four subprocesses and performs no application execution.
