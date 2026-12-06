# Status

Updated: 2026-12-06 · Branch: `main`

## Current goal

Task 13 behavior metadata is restored; Task 14 has a comparative baseline.
Next: unblock the shared language-suite compilation failures, then reduce Java
API differences. Keep pinned consumer defaults; Task 15 is not authorized.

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
  Original 65 removed properties: **45 restored/matched + 20 proven artifacts**.
- Carrier fix is bootstrap-only: Bug6840 exposed ordinary LocalDeclarations path
  breakage; focused candidate regression now passes. ABI **1,925**, model **0**
  after this scope correction; full candidate corpus is green.
- Java-API quality afterwards: method Signature **91**, interleave Signature **4**,
  other method properties **7**. Detailed accounting/evidence/checkpoints:
  [language-bootstrap.md](docs/design/language-bootstrap.md).
- Erasure inventory: **16 sites + 1 variance projection** in
  [java-visible-erasures.md](docs/design/java-visible-erasures.md).
- Language suite: pinned and built each **265 counted assertions / 7 failures**, plus
  Java interop passed and **19/19 JUnit tests**. **0 outcome differences**; one
  proven concat trace artifact. Worker totals **42.853s / 42.369s**; combined
  JAR/model/ABI/suite **1m56.883s**; details in language-bootstrap.md.
- Full tests: **836 passed**, zero failed/skipped; **6m18.665s**. JVM 516 and CLI
  142 rerun; unchanged frontend 178 up-to-date.
- Corpus pinned/built: **1,840 / 1,842 of 2,050**, compiled **1,821 / 1,823**,
  ran **234 / 234**; all **1,837 locked** green, no regressions. **210 / 208**
  failures remain. Two candidate-only compile passes; no other outcome/cause changes.
- Corpus wall times **14m20.851s / 10m58.596s** (pinned includes SDK rebuilding);
  runners **13m14.939s / 10m57.563s**, both over ten minutes.
- SDK modules: **7/7** compile with each JAR; summed worker times **64.494s / 55.816s**.
- CLI pinned/built: **125/125 each**, **4m53.758s / 5m11.809s**; zero outcome changes.

## Open decisions

No new decision pending. Approved metadata-first erasure remains in force;
never synthesize a payload from UnknownType. No Ceylon API/source or loader
fallback changes, and no post-javac signature repair.

Deferred language extension: first-class generic function/type-constructor values
in testBug2198, testTypefnTypeConstructorsInDeclarations and testTypefnTypeFn1;
original JVM checkNotJvm restriction remains. This does not block current work.

## Known limitations

- Language suite: default, metamodel and serialization blocked at compilation;
  annotations has seven shared import-metadata failures; JVM metamodel cannot
  resolve UnaryOperator through java.base/7 on JDK 25. Partial execution only.
- Differential corpus/compiler quality: testErsErasureCasting and testBug1154
  compile only with the candidate; generated Java bounds/erasure differ. Retained
  for investigation, with no upstream-bug or artifact exclusion claimed.
- Module-import carriers with illegal Java field names are omitted by the approved
  policy. Their annotations are unavailable to the runtime metamodel; revisit in
  Task 15 with a Java-legal lookup. Dependency metadata remains required.
- Historical general-Iterable Float.min uses Math.max; the maintained acceptance
  oracle uses the List path. Changing observable language behavior needs approval.
- Ordinary programs still use pinned language/common/model JARs. Native edits:
  eight Generated imports and one metadata-backed raw getType return, all marked
  `// Fenix:` and recorded in IMPORTS.md. All Ceylon sources remain byte-identical.
- Historical corpus cause triage (94 compiler/runner, 35 inputs, 3 semantics,
  80 outside scope) is in build/task10/remaining-triage.tsv; current totals above
  have not been fully retriaged. Task 9 investigations remain in git/build reports.
- Seven copied SDK modules are built: collection, buffer, file, io, math, numeric,
  interop.java; 175 Ceylon / 11 Java inputs unchanged. SDK tests and other modules
  remain outside the selected SDK scope.
- Missing old-version language/runtime/typechecker/CMR, JBoss/XNIO/JavaEE/Vert.x
  prerequisites and selected unavailable Maven APIs remain explicit corpus gaps;
  no substitute versions or remote compiler module lookup.

## Reports and next checks

Generated reports: `build/task14/{final-model,final-audit,timings.tsv,*-differences.tsv}`,
`jvm/build/language-suite`, and normal/comparison corpus, CLI and SDK build directories.
Detailed evidence and reproducible commands: docs/design/language-bootstrap.md.
Required final `test`, corpus, CLI checks ran sequentially and are green.

## Recent

- 2026-12-06: Restored bootstrap callable/module metadata; model 0, raw ABI 1,925, original 65 removed properties accounted; Task 14 baseline 265/7 each, two corpus compile differences; SDK/CLI comparisons and sequential full checks green.
- 2026-12-05: Task 13 checkpoint approved: model 0, raw ABI 861 (37 justified / 676 artifacts / 148 unexplained); full tests, corpus and CLI green.
- 2026-12-05: Task 12 ABI/bootstrap investigation complete; pinned self-check zero.
- 2026-12-05: Tasks 10–11 complete: corpus 1,815 → 1,837 locked; seven SDK modules and consumers approved.
