# M7 production acceptance and preserved investigation

Run from `ceylon-fenix` with provisioned dependencies and JDK 25:

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-loops.ps1 -JdkHome $env:JAVA_HOME
```

The wrapper stages the production compiler and runs `run.py --jdk <home>`.
The runner copies the five compiler JARs and source launchers into an isolated
evidence directory, builds the ordinary Records utility, and checks/compiles/runs
the exact approved example using directory and ordinary JAR dependencies. Each
application has its own working directory. Exact stdout/report bytes, no compile
effects, missing runtime roots, bytecode targets, source maps, application-only
JAR packaging and located/no-publication rejection are asserted. Commands and
logs stay under ignored `build/acceptance-loops/<run>/`. No sibling checkout or
disposable investigation output is needed.

`Probe.java`, `DetailProbe.java` and `HandControl.java` preserve the original
planning sources from `build/experiments/007-investigation/16d3248d`. They are
investigation tools, not production implementations. Probe's baseline compiler
results change after M7; DetailProbe checks the frontend and compares 980 small
standalone Java loops against BigInteger, without proving production emission.
The original 17 + 11 frontend cases and command/control logs were inspected
during implementation; historical observations are recorded in PLAN §7.2.

To reproduce these sources without legacy inputs, choose a fresh output path:

```powershell
$trial = 'build/experiments/007-probes-local'
New-Item -ItemType Directory -Force $trial | Out-Null
& "$env:JAVA_HOME/bin/java.exe" -cp 'cli/build/parser/lib/*' specs/experiments/007-bounded-loops/DetailProbe.java $trial
& "$env:JAVA_HOME/bin/java.exe" -cp 'cli/build/parser/lib/*' specs/experiments/007-bounded-loops/Probe.java $trial
```

HandControl requires separately compiling Records and adding that directory to
javac/runtime classpaths. It demonstrates only hand-written Java feasibility.
The production acceptance runner never uses HandControl or a shadow backend.
Windows/JDK 25 is the exercised environment; no other-platform or OS-enforced
network/filesystem isolation claim follows from these tests.

Production implementation acceptance passed **35 processes** on Windows/Temurin
25.0.4.1+1: `build/acceptance-loops/20261031-200427-3337dc3d/`.
Log: `build/m7-loops-acceptance-2.log`. The initial run incorrectly expected the
else continue on line 14; corrected the assertion to actual source line 13 and
reran the complete runner. The generated source map required no correction.
See PLAN §7.4 for the full 200-test clean regression and existing acceptance.
Independent review and closure remain pending.
