# Status

Updated: 2026-12-06 · Branch: `main`

## Current goal

Approved Task 13 checkpoint. Finish behavior-relevant ABI metadata, then run
Task 14 against pinned and Fenix-built language JARs. Do not wait for remaining
Java Signature differences. Task 15's default-runtime switch is not authorized.

1. Restored 45 local-declaration metadata properties and module dependency metadata.
2. Original 65 class-removed properties: 45 restored/matched, 20 proven artifacts.
3. Language suite copied/run twice: identical outcomes; shared failures remain.
4. Exercise corpus, CLI and SDK with the built JAR explicitly; retain pinned defaults.

## Numbers

- Language JAR builds: **20.679s**, 230 original Ceylon / 163 native Java inputs.
- Ceylon model: **0 differences**, pinned self and candidate, **5,898 declarations /
  61,252 properties**; 81 explicit existing unknown properties on both sides.
- Raw JarAbi **861 → 1,925** after named metadata carriers: class-added 348,
  class-changed 156, class-removed 368, method-added 727, method-changed 96,
  method-removed 230; no field differences. Model remains **0**.
- Current raw accounting: **37 justified**, **650 proven javac artifacts**, 1,238
  other properties including name churn. Separately 881 physical-name class versions.
- 150 local classes matched (61 renamed); diagnostic name-aligned ABI **983**.
  Current 368 class-removed properties: **306 matched / 20 artifacts / 42 unexplained**.
- Behavior metadata outstanding: local **0**, module dependencies **0**. All 45
  callable annotation properties match exactly by Ceylon source/declaration metadata.
- Carrier fix is bootstrap-only: Bug6840 exposed ordinary LocalDeclarations path
  breakage; focused candidate regression now passes. ABI **1,925**, model **0**
  after this scope correction; fresh full comparisons are in progress.
- Java-API quality afterwards: method Signature **91**, interleave Signature **4**,
  other method properties **7**. Detailed accounting/evidence/checkpoints:
  [language-bootstrap.md](docs/design/language-bootstrap.md).
- Erasure inventory: **16 sites + 1 variance projection** in
  [java-visible-erasures.md](docs/design/java-visible-erasures.md).
- Task 14: pinned and built each **265 counted assertions / 7 failures**, plus
  Java interop passed and **19/19 JUnit tests**. **0 outcome differences**; one
  proven concat trace artifact. **1m30s**; full details in language-bootstrap.md.
- Last full tests: **833 passed**, 7m53.342s; final **6 comparator tests** also passed
  after diagnostic coverage expansion (834 distinct tests across those runs).
- Corpus: **1,838/2,050**, compiled 1,820, ran 234; all **1,837 locked** green,
  no regressions; Bug1589 newly passes. **212** failures remain. 13m31.396s including
  SDK rebuilding; runner 12m21.172s (over ten minutes).
- CLI programs: **125/125**, no outcome changes; 6m19.192s including SDK rebuilding,
  runner 5m9.606s. Required full checks ran sequentially at the approved checkpoint.

## Open decisions

No new decision pending. Missing native metadata may be derived from the pinned
loaded model before minimal erasure. Never synthesize a payload from UnknownType.
Ceylon sources/API, loader fallback logic and optional debug-only post-javac policy
are preserved. No post-javac signature repair.

Deferred language extension: first-class generic function/type-constructor values
in testBug2198, testTypefnTypeConstructorsInDeclarations and testTypefnTypeFn1;
original JVM checkNotJvm restriction remains. This does not block current work.

## Known limitations

- Language suite: default, metamodel and serialization blocked at compilation;
  annotations has seven shared import-metadata failures; JVM metamodel cannot
  resolve UnaryOperator through java.base/7 on JDK 25. Partial execution only.
- Module-import carriers with illegal Java field names are omitted by the approved
  policy. Their annotations are unavailable to the runtime metamodel; revisit in
  Task 15 with a Java-legal lookup. Dependency metadata remains required.
- Historical general-Iterable Float.min uses Math.max; the maintained acceptance
  oracle uses the List path. Changing observable language behavior needs approval.
- Ordinary programs still use pinned language/common/model JARs. Native edits:
  eight Generated imports and one metadata-backed raw getType return, all marked
  `// Fenix:` and recorded in IMPORTS.md. All Ceylon sources remain byte-identical.
- Corpus failures: compiler/runner 94, unavailable inputs 35, deferred semantics 3,
  outside current scope 80. Historical per-case triage: build/task10/remaining-triage.tsv
  (Bug1589 now passes). Task 9 input investigations remain in git/build reports.
- Seven copied SDK modules are built: collection, buffer, file, io, math, numeric,
  interop.java; 175 Ceylon / 11 Java inputs unchanged. SDK tests and other modules
  remain outside the selected SDK scope.
- Missing old-version language/runtime/typechecker/CMR, JBoss/XNIO/JavaEE/Vert.x
  prerequisites and selected unavailable Maven APIs remain explicit corpus gaps;
  no substitute versions or remote compiler module lookup.

## Reports and next checks

Generated logs/artifacts belong under ignored build directories. Current reports:
`build/task13/{model-final,model-final-self,abi-audit}`,
`jvm/build/corpus/{summary.md,results.tsv}`, `cli/build/cli-programs/{summary.md,results.tsv}`.
Task 14 must report compilation failures separately from executed assertions, and
must compare both runtimes without changing expectations or copied test sources.
Run `test`, `:jvm:corpus`, `:cli:cliPrograms` sequentially before the final commit.

## Recent

- 2026-12-06: Restored callable/module metadata; model 0, raw ABI 1,925 with explicit rename accounting; focused metadata capture test green. Task 14 comparative measurements in progress.
- 2026-12-05: Task 13 checkpoint approved: model 0, raw ABI 861 (37 justified / 676 artifacts / 148 unexplained); full tests, corpus and CLI green.
- 2026-12-05: Task 12 ABI/bootstrap investigation complete; pinned self-check zero.
- 2026-12-05: Tasks 10–11 complete: corpus 1,815 → 1,837 locked; seven SDK modules and consumers approved.
