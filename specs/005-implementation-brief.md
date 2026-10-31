# Clean-chat implementation brief: proposed Milestone 5

This is a self-contained handoff for Ceylon Fenix, a revival and modernization of Ceylon. **The investigation did not authorize production implementation.** A subsequent user instruction to implement the specified scope provides that authorization; do not request it again if it has already been given. If the requested outcome is broader, resolve that scope before implementation.

Work from `E:\ProjectsOther\ceylon\ceylon-fenix`. Do not commit, publish, delegate or create/contact other chats unless the user explicitly requests it. The legacy sibling `../ceylon-eclipse/` is read-only reference, never a production build/runtime input.

## Read and establish the baseline

Read AGENTS.md, PLAN.md (especially 4.7 and 5), README.md, IMPORTS.md, specs 002/003/004, [005-java-text-effects.md](005-java-text-effects.md) and [005 experiment notes](experiments/005-java-text-effects/README.md). Verify current `git rev-parse HEAD` and `git status --short`; do not assume the investigation hash is still current or discard user changes.

Investigation started at clean Fenix `c406172f2633b87bdf45f38402817e551c06889a`; inspected legacy revision was `060c4faecbcf0f334565832354683b4bb1d31e2c`. Milestones 1–4 are closed. PLAN 4.7 overrides historical review-pending records: independent M4 acceptance passed 168 tests, zero failures/errors/skips, and 115 copied-distribution processes on Windows/JDK 25. Publication fix review is separately closed under PLAN 3.13. Do not reopen those milestones without a concrete regression.

Current system parses and checks explicit source batches, bootstraps from 200 embedded original language sources, compiles a bounded scalar subset through generated Java and standard javac, and calls exact long/boolean static methods on admitted Java utilities from explicit local directories/JARs. Applications use ordinary class directories/JARs and separate runtime dependencies. They are not reusable Ceylon libraries.

## Proposed work to implement if authorized

Deliver **String arguments and void results for the existing explicit Java utility-call boundary**. Example: Ceylon `Reports.store("report.txt", "total: ``6*7``")` calls a user-supplied ordinary Java `public static void store(String path, String text)` façade, with explicit compile/runtime dependency roots, and writes the UTF-8 report only when the application runs.

Use spec 005 as the authoritative exact contract:

- Parameters: exact long/boolean/java.lang.String. Results: exact long/boolean/void. String results remain excluded, even unused or discarded.
- Retain all existing owner, whole accessible surface, naming, use, overload/inheritance/throws and explicit-input restrictions. No constructors, instance methods, fields/properties, Java callable values, JDK imports, nullable execution, boxed runtime, named modules, JPMS or compiled Ceylon libraries.
- New String-bearing surface is unannotated-only: reject the specified owner/package/method/parameter/type-use annotation locations using raw visible/invisible annotation presence, including absent annotation classes. Existing primitive-only policy remains unchanged. This proposed gate was **not** implemented in the experiment.
- Map unannotated String parameters to the real bootstrap **String?**, preserving underlying Java String on fresh owned types. Ordinary checker may accept null/optional actuals; scalar compiler rejects their execution. Do not change the formal to non-null just to ease codegen.
- Map void to real Anything plus `declaredVoid=true`; executable calls only in expression statements and admitted declared-void expression bodies. No dummy value/result. Retain source-only frontend typing and distinguish semantic errors from backend unsupported use.
- Pass existing non-null Java String carriers directly; no boxing, conversion or normalization. Preserve argument order/single evaluation, short circuiting and JVM exception propagation.

Material scope decisions requiring agreement are the façade-oriented outcome, deferral of results, unannotated-only restriction and checker/compiler null boundary. Constructor/instance/JDK access is not needed by this outcome. Broadening it requires revising the spec, not silently enabling features in the prototype.

## Implementation path

1. Update physical signature kinds/descriptor invariants and `JavaSymbolReader`; add raw annotation facts/admission in existing preparation/reader paths. Prefer separate parameter/result kind enums as specified. Rebuild public record clients; no stable compiler-library binary ABI promised.
2. Extend `JavaInterop.attach` for optional String/declared void, preserving eager invocation-owned models, Basic superclass, declaration-identity bindings, import-stage use gate and post-analysis validation. Keep parser/bootstrap/imported analyzers intact.
3. Extend `ScalarLowering.call` with actual scalar carrier checks and void-context rejection. ScalarIr and JavaEmitter already support String/VOID representations and qualified static calls; change only necessary invariants/logic. Never accept returned String by bypassing its null semantics.
4. Add focused tests then copied-distribution acceptance; update README only with actual implemented/verified commands. Keep PLAN/spec status accurate, and hand off for separate independent review after implementation validation.

Preserve all name fixes: `$bN` bindings, exact generated Program preflight across every dependency entry, package-member owner lookup/DECLARED signature mirrors, and `GeneratedJavaFileManager` type-reference filtering. Register every new emitted type through `JavaEmitter.reference`. Retain explicit same roots/fingerprints, empty source/module/processor paths, release 25, `-proc:none`, `-implicit:none`, no classloading/annotation execution, and no source/ambient discovery.

Do not redesign OutputPublication or weaken its existing assertions. Keep staged nonreplacing publication, bounded final-move retry, no partial output on source failures and retained diagnostic staging only for internal javac failure. CLI/options remain unchanged; diagnostics/exits stay 0 success, 1 source/admission, 2 input/I/O/dependency format, 3 internal/bootstrap/backend.

## Evidence and traps

Reproduce the isolated investigation from Fenix:

```powershell
python specs/experiments/005-java-text-effects/run.py `
  --jdk 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final observed runner passed 26 process expectations at `build/experiments/005-java-text-effects/20261031-134802-0b1e0b61/`. It builds five **shadow classes under build only**, exercises real frontend/backend APIs, runs directory/JAR applications, writes a report and confirms descriptors/order/type identity/name collisions. Production and staged JARs remain unchanged. The baseline compiler rejects the candidate.

The second overlay deliberately demonstrates an **incorrect** returned-String implementation: genuine unchecked-null model flag, but no backend fence, so non-null String assignment lets Java null through and prints `null`. Legacy null checks are context-sensitive; forwarding to optional parameters and exists narrowing need different treatment. Do not copy this overlay into production.

Range source already checks as Range<Integer> but is excluded by backend admission; the range Java probe is standalone feasibility only. The library probe shows application functions are private, encounter-order names shift, and application classes cannot satisfy `import lib { twice }`. No library ABI or full language runtime was established. Original legacy mapping/codegen files and reusable-versus-infrastructure distinctions are tabulated in the experiment notes; no new legacy sources were copied.

## Verification and completion

Follow the full behavioral matrix in spec 005. At minimum cover both root formats, actual UTF-8 report effects, mixed/String/void signatures and model identity, positive void statement/expression body, discarded scalar results, null/optional backend rejection, void-value rejection before javac, String-result and annotated-surface exclusions, lookalike types, collision regressions, order/short circuit/throwing argument, runtime absence, and unchanged isolation/publication/error classifications.

Retain every baseline regression. Deliberately replace only superseded void-return/String-parameter exclusion cases with positive tests plus neighboring exclusions; do not disable tests or relax existing unrelated assertions. Run focused tests first, then clean offline `clean check :cli:prepareCompiler` and the expanded copied-distribution `scripts/verify-java-interop.ps1` with verified JDK 25. Record exact commands, counts, failures/fixes and limitations. Full baseline suites were not rerun during investigation; 26 experimental expectations do not replace them.

Done means the authorized bounded production API/CLI works, full regression and acceptance pass, docs state observed support and independent review remains clearly distinct. No permanent backend, reusable ABI, null-result semantics, network isolation or other-platform claim follows automatically.
