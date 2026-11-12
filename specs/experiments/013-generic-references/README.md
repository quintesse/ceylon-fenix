# Post-M12 planning experiments

**Unapproved M13 candidate; investigation only.** No production changes or library
imports. The synthetic Ceylon candidate is not currently executable by Fenix.
See [proposal](../../013-generic-references.md),
[investigation](../../013-generic-references-investigation.md), and
[dated results](../../../docs/history/milestone-13-generic-references.md).

Run from `ceylon-fenix` using JDK 25:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/013-generic-references/run.py --jdk $env:JAVA_HOME
```

The runner creates a fresh ignored `build/investigation-013/<UTC-time>-<id>/`.
It copies five compiler JARs, the launcher, candidate and probe sources; saves
input hashes, exact argv/exits and separate stdout/stderr logs. It never accesses
the sibling checkout, legacy generated artifacts or a remote repository.
The Gradle staging step is separate; its success is not a clean/test gate.

- `candidate/` and `candidate.expected.txt`: three-file canonical proposed
  application and exact 12-line oracle. Parser and independent checker accept it;
  current compiler's original-syntax gate rejects it.
- `BoundaryProbe.java`: eight batches, parser/checker measurements and 16 API
  rejection runs, fail-fast emission/publication hooks, applied member-type
  inspection. Cases include closure/state alternatives, reference properties,
  scalar generic exclusions, unused/untaken generics and invalid invariance.
- `ErasedPrototype.java`: handwritten Java erasure/cast/result-bridge experiment.
  Matches the oracle and tests reference identity; javap checks the bridge.
  This is neither Fenix output nor a copied/reimplemented library algorithm.
- `run.py`: drives these checks, a located CLI rejection with no artifacts, and
  actual unchanged Fenix squares compilation/execution as an existing-feature
  control. Its future success after M13 implementation is not expected: preserve
  this baseline and add a separate production acceptance runner then.

No original library file is compiled by these experiments. Library relationships
in the investigation are source inspection against the pinned reference revision.
No generic Fenix execution, library closure, full regression gate or independent
review is claimed. Source/input/argv isolation is not OS-enforced access denial.
