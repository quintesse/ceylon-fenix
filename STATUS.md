# Status

Updated: 2026-12-06 · Branch: `main`

## Current goal

Task 14 is complete: both language JARs have identical suite outcomes
(4,588 assertions / 0 failures, 19/19 JUnit tests; blocked groups remain blocked).
Task 15a–c are complete: all three runtime JARs are built from Fenix sources;
local getter/setter metamodel discovery works with Java-expressible links.
Next: record proposals, update docs and run final checks sequentially.

## Numbers

- Headline **name-matched JarAbi: 983**, unchanged; 150 local classes matched,
  61 renamed. Raw **1,925** includes local/anonymous name churn, not API;
  retained for diagnostic accounting. Separate class-version differences: 881.
- Ceylon model: **0 differences**, pinned self and candidate, **5,898 declarations /
  61,252 properties**; 81 explicit existing unknown properties on both sides.
- Fresh language JAR: **20.475s**, 230 original Ceylon / 163 native Java inputs.
  JAR/model/ABI/full language-suite comparison: **2m37.116s**.
- Language suite, both JARs: **4,588 counted assertions / 0 failures**, plus
  successful Java interop and serialization entries, **19/19 JUnit tests**.
  Default **4,323/0**, annotations **250/0**, resmod **15/0**. Serialization's
  original four entry tests use builtin assertions and count **0/0**.
  **0 outcome differences**. Metamodel and jvm are still blocked, not passes.
- All seven old labels (`module 1`–`module 6`, `import.annotated<Doc>`) were
  **Fenix compiler bugs**, fixed by filtering checker-only metadata dependencies
  and preserving explicit import order. No upstream failure exclusions.
- Original missing metadata remains accounted: 45 callable properties match,
  20 proven artifacts; local behavior metadata and dependency mismatches **0**.
  Java API inventory and raw accounting remain in language-bootstrap.md.
- Final pinned `test`: **841 reported tests**, zero failed/skipped; **6m10.797s**.
  JVM 521 and CLI 142 reran; unchanged frontend 178 were up-to-date.
- Final pinned corpus: **1,845 / 2,050 passed** (+5), **1,827 compiled /
  236 ran**; all **1,837 locked** green, no regressions; **205** failures remain.
  Wall **11m58.223s**, runner **11m57.155s** (over ten minutes). The two initial
  regressions (CtorThrow throw-mask scope, Bug1824 speculative type diagnostic)
  are corrected; failed report and focused passing rerun are retained.
- Final pinned CLI programs: **125/125**, **4m59.376s** wall / **4m58.271s**
  runner. Required `test`, corpus, CLI checks ran sequentially and are green.
- Retained earlier comparative consumer baseline (not rerun against candidate
  in this follow-up): corpus **1,840 / 1,842 of 2,050**, compiled **1,821 / 1,823**,
  ran **234 each**, **1,837 locked** green; SDK **7/7**, CLI **125/125 each**.
  ErasureCasting/Bug1154 are the two candidate compile improvements: useful
  generic signatures match original .src expectations; the pin's conflicting
  Ranged ancestry triggers structural erasure, not a binary-name shortcut.

## Open decisions

Runtime metamodel registration is follow-up work; see
[dependencies.md](docs/design/dependencies.md) for self-describing modules,
registration of modules present on the module path/classpath and the embedding API.
Tests needing registration remain blocked. No registration implementation in Task 15.

Approved Task 15 decisions: no post-javac local annotation repair; emit only the
Java-expressible link and make a small native metamodel adaptation, or retain a
known limitation. Build common/model from source; JDK facts come from the JDK,
with only legacy pre-9 aliases retained (dependencies.md).

**Proposed module-import annotation carriers (approval required).**
`CeylonTransformer.transformModuleDescriptor` currently omits fields whose names
contain `:`/`-`; native `ImportImpl.getField()` only replaces `.` with `$`.
Propose a shared, injective Java-legal encoding for those identities (reserved
`$fenix$import$` prefix plus fixed-width hexadecimal UTF-16, escaping existing
prefix-shaped names too), with runtime lookup trying the legacy field first and
then the encoded field. Keep import identity/version/dependency metadata unchanged.
This would make previously missing annotations observable. Not implemented;
confirm before changing runtime behavior. Test names with punctuation, literal
`$`, encoding-prefix collisions and separately compiled modules when approved.

**Proposed Float.min correction (approval required).** Native `Float.min` uses
`Math.min` for arrays/lists but `Math.max` for the general-Iterable accumulation.
For a non-List stream of `3.0, 1.0, 2.0`, it returns `3.0`; propose changing that
one accumulation call to `Math.min` so it returns `1.0`. Keep the `.ceylon` API
and sources byte-identical; retain existing empty/NaN propagation and signed-zero
handling, with behavioral checks across all three paths. This changes historical
observable behavior and is not implemented. No broader floating-point cleanup.

Approved metadata-first erasure remains in force; never synthesize a payload
from UnknownType. First-class generic function/type-constructor extension in
three original checkNotJvm tests remains deferred and does not block this work.

## Known limitations

- Metamodel is compilation-blocked on the four errors above; jvm is runtime-
  blocked on the JDK package inventory. Its underlying ArrayList assertion is
  not classified as an upstream failure. Whole language-suite coverage is pending.
- Illegal Java module-import carrier names are still omitted by approved policy;
  their metamodel annotations remain unavailable. This was **not** the cause of
  the seven fixed labels: their `check` import carrier is legal and present.
- Historical general-Iterable Float.min uses Math.max; the maintained acceptance
  oracle uses the List path. Changing observable behavior needs approval.
- Ordinary programs still use pinned language/common/model JARs. Native edits
  remain eight Generated imports and one metadata-backed raw getType return;
  original Ceylon sources and all 185 suite inputs remain byte-identical.
- Seven copied SDK modules are built: collection, buffer, file, io, math, numeric,
  interop.java; SDK tests/other modules and unavailable old prerequisites remain
  outside the selected scope. Historical cause triage remains under build/task10.

## Reports and next checks

Evidence and commands: docs/design/language-bootstrap.md. Latest suite reports:
`jvm/build/language-suite`; follow-up model/ABI, logs and timings:
`build/task14/followup-*`. Binary conflict and JDK probes are retained under
`build/task14`.

## Recent

- 2026-12-06: Task 15d investigated ImportImpl/carrier emission and Float.min native branches; concrete proposals recorded under Open decisions, no observable language behavior changed.

- 2026-12-06: Task 15c original local metamodel checks pass (7.542s); no post-javac repair. Full metamodel group now has only bug711 generic-inheritance error (18.718s); focused command 1m.

- 2026-12-06: Task 15b builds common/model from copied sources; no pinned default inputs remain. JDK packages/exports use system descriptors at runtime and public javac model at compile time. Support build 7s; launch tests 50s; platform tests/JVM probe 37s. JVM now exposes bug200 ArrayList assertion (not a pass).

- 2026-12-06: Task 15a switches consumer defaults and language suite to built language; focused launch/ABI/CLI tests green (39s, bootstrap 28.246s); common/model remain pinned until step b.

- 2026-12-06: Task 14 marked complete by user; Task 15 authorized with source-built common/model and source-only local getter/setter links.

- 2026-12-06: Task 14 follow-up: default/serialization execute, 4,588/0 and 19/19 each; seven Fenix metadata failures fixed; name-matched ABI 983/model 0; test 841, corpus 1,845/2,050 (all 1,837 locked), CLI 125/125 green; stopped at cyclic local getter/setter annotation decision.
- 2026-12-06: Task 14 baseline 265/7 each; callable/module metadata restored; full comparative corpus/SDK/CLI green.
- 2026-12-05: Task 13 approved; Task 12 ABI/bootstrap oracle and Tasks 10–11 consumer breadth completed.
