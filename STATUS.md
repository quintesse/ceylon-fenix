# Status

Updated: 2026-12-06 · Branch: `main`

## Current goal

Task 14 follow-up stops at the local getter/setter metadata decision below.
Default and serialization now execute; all seven baseline failures are fixed.
The whole-suite comparison remains incomplete: metamodel compilation and the
jvm runtime group are blocked. Keep pinned defaults; Task 15 is not authorized.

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

**Local getter/setter metamodel links: approval boundary.** After fixing the
invariant-intersection receiver, metamodel reaches javac: three local getter
annotations forward-reference their setters (`Locals_OuterLocalClass` once,
`locals_metamodelEquality_` twice). Each pair has mutual class-valued links:
`@Attribute(setterClass=Setter.class)` / `@Setter(getterClass=Getter.class)`.
Reordering cannot express both links in one Java local scope. Dropping either
would change the pinned metamodel's variable/setter discovery. Under AGENTS.md
and transformer-backend.md "Keep the post-javac step optional", choose:

- Permit a narrowly scoped post-javac annotation-link repair, preserving the
  existing legacy local class layout. The generated Java could compile with
  the forward link withheld, then receive that link after javac. Metamodel
  correctness would depend on that step; no such repair is implemented.
- Keep source-only correctness and investigate a generated local holder whose
  member getter/setter classes may mutually refer. This needs a proven capture
  and LocalDeclarations-path adaptation compatible with the pinned metamodel;
  it is not established by the current port. No source/runtime API change is
  authorized. Metamodel also retains a separate generic projection error in
  method-local bug711 (two specialized InterfaceA subinterfaces).

**Runtime metamodel / explicit classpath (design only).** Ordinary mains do not
register modules. Legacy Main.setup resets the runtime module manager, registers
language/common/model/application, then traverses dependency identities. The
minimal replacement is a validated local module-identity → JAR/directory graph,
Ceylon edges from descriptors and explicit Java identities/edges, one shared
runtime loader, a local ArtifactResult/inventory adapter, and calls to
Metamodel.loadModule. Reject conflicting identities/missing required inputs;
leave absent optional inputs absent. No repository, resolver or remote lookup.
Options: (1) opt-in CLI metamodel launcher, (2) reusable explicit embedding API
with optional CLI integration later. Choose the surface and initialization/reset
ownership before implementation. The existing suite-only adapter stays unchanged.

Registration alone does **not** solve the current jvm blocker: a probe of the
pinned model on JDK **25.0.4.1** reports **JDKUtils.jdk=JDK7**, no module mapping
for `java.util.function`, although UnaryOperator exists. Its package inventory
cannot resolve modern ArrayList APIs while formatting bug200's failed type
assertion. A separate compatible JDK 25 runtime/common/model mapping adaptation
is needed; keep the affected group blocked. No module registration, runtime
adaptation or java.version spoofing was implemented.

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

- 2026-12-06: Task 14 follow-up: default/serialization execute, 4,588/0 and 19/19 each; seven Fenix metadata failures fixed; name-matched ABI 983/model 0; test 841, corpus 1,845/2,050 (all 1,837 locked), CLI 125/125 green; stopped at cyclic local getter/setter annotation decision.
- 2026-12-06: Task 14 baseline 265/7 each; callable/module metadata restored; full comparative corpus/SDK/CLI green.
- 2026-12-05: Task 13 approved; Task 12 ABI/bootstrap oracle and Tasks 10–11 consumer breadth completed.
