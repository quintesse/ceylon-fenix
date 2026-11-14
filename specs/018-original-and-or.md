# M18 — execute original `ceylon.language::and` and `or`

**Closed after independent review, 2026-11-15**, within the bounded scope below.
See [closure §18.7](../docs/history/milestone-18-original-and-or.md#187-milestone-closure-2026-11-15).

**Accepted for implementation, 2026-11-14.** Baseline `aae397f` closes M17. A caller should be able to retain the conjunction or disjunction of two predicates and apply it repeatedly, with observable short-circuit behavior. The target is **two additional complete unchanged files and two exercised bodies** on M16's admitted domain. See the [authorization](../docs/history/milestone-18-original-and-or.md#182-implementation-authorization-2026-11-14) and [implementor handoff](018-original-and-or-implementation-handoff.md).

## Source and behavioral contract

Use the two complete compiler resources already in the [language bootstrap](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language). Upstream is Eclipse Ceylon `060c4faecbcf0f334565832354683b4bb1d31e2c`, relative to `language/src/ceylon/language/`. Both bodies are on line 19. Preserve original bytes, public declarations, documentation, copyright headers, Apache-2.0 license and applicable notices. Record their additional executable role in [IMPORTS.md](../IMPORTS.md) during implementation.

| Complete file | Bytes | SHA-256 | Checked body |
| --- | ---: | --- | --- |
| `and.ceylon` | 784 | `75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee` | `p(val) && q(val)` |
| `or.ceylon` | 782 | `42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6` | `p(val) \|\| q(val)` |

Each original declares `shared Boolean`, `<in Value>`, first list `(Boolean(Value) p, Boolean(Value) q)` and second list `(Value val)`. Retain that unrestricted source contract. Executable actuals follow [spec 016 §2](016-generic-callables.md#2-exact-accepted-admission), including inferred/explicit non-null supplied source references, recursively admitted applications and eligible forwarded type variables. Require exact substituted logical callback agreement for **both** parameters. Boolean is a fixed result leaf.

1. Evaluate the first list left to right, once. Even a right predicate that will always be skipped has its factory evaluated. Retain both callback values independently for that stage. Defer the body until second application.
2. Evaluate the stage argument once. Call `p` once with that very reference. For `and`, call `q` only after `p` returns true. For `or`, call `q` only after `p` returns false. When taken, `q` receives the same reference and supplies the result. Reusing or interleaving stages preserves their captures.
3. Propagate abrupt completion at the point it occurs. A throwing left factory prevents the right factory. A throwing argument prevents either callback. A throwing left callback prevents the right callback. A skipped right callback has no effects and cannot throw.

## Accepted compiler changes

- Extend the single pin in [LanguageBootstrap](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java) and the [checked handle](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java) to a fixed set of exactly three descriptors, including the existing M17 pin. Verify the bytes fed to the parser for **each** on every bootstrap load, including when unused. Bind one complete unit and its sole shared method to the fresh language package member by object identity. Missing, duplicate, malformed, swapped or hash-mismatched resources fail bootstrap. Keep the existing 200-unit semantic input and both checker routes. Return user units separately. Public result construction confers no handles.
- In [ScalarLowering](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java), collect exact declarations from resolved uses and explicit named imports, including aliases, across the whole user batch. Register each selected unit once, in stable order, before lowering any calls. Support all eight subsets of the three candidates. A named import selects its own body even if unused. Scope, shadowing, wildcard admission, reserved packages, validation of unused/untaken code and user-only entry selection retain their existing semantics. Duplicate uses and distinct type instantiations share the same implementation. No transitive discovery of other library bodies.
- Associate metadata sites with their **own** verified method and unit. Check the entire selected syntax tree. At each new method admit only the existing anonymous doc, resolved `tagged("Functions")`, `since("1.1.0")`, `shared`, and the two literal anonymous docs on the first-list parameters. M17 retains its single documented parameter. The final `val` has no doc. Keep ordinary frontend checks and `shared` visibility. Omit descriptive metadata from the private runtime output only. Preserve ASTs through lowering. Keep ordinary user annotations on all sites subject to the usual rules.
- Traverse each real specifier through `functionStage`, capture, ordinary indirect calls, `AndOp`/`OrOp`, [expression regions](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ExpressionRegions.java) and the Java emitter. No predicate intrinsic, AST rewrite, per-type specialization, Java substitute or separately supplied runtime. Use the current unit when mapping each body. Disambiguate user display paths colliding with **any** pinned origin, even when that body is unselected. Include all generated helpers in collision admission before publication.

**Scope boundary.** The other 197 semantic units gain no body-selection capability. Scalar, nullable, Java and callable generic actuals, wider callable variance, generic function values, reification, reflective annotation metadata, native execution, reusable runtime ABI, automatic module lookup, and Finished/iteration remain open. The String-predicate proposal stays parked. No library source or public API edits, new dependency or packaging decision.

## Canonical application

[One ordinary user file](experiments/018-original-and-or/candidate/app/run.ceylon) supplies `app::run`. It applies implicit `and<Sample>` and aliased, inferred `either=or`. Each receives two effectful factories. It retains both stages and alternates them on the four possible pairs of Boolean flags. [Exact stdout, 26 lines including the final newline](experiments/018-original-and-or/candidate.expected.txt).

The first six lines are `select L`, `select R`, `and ready`, `select L`, `select R`, `or ready`. For FF and FT only disjunction prints a right-callback marker. For TF and TT only conjunction prints one. The eight printed results in invocation order are false, false, false, true, false, true, true, true. Compare the entire interleaved oracle with platform newlines normalized. Require exit 0 and empty stderr for both class-directory and executable-JAR launches, via both public compile API and source-launch CLI. Canonical application dependency closure is `java.base`.

Proposed checkpoint smoke, from the Fenix root with staged compiler JARs and a fresh output path:

```powershell
$src18 = 'specs/experiments/018-original-and-or/candidate'
$out18 = Join-Path 'build' ('m18-smoke-' + [guid]::NewGuid())
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $src18 --entry app::run --out $out18 "$src18/app/run.ceylon"
java -cp "$out18/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out18/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out18/classes" .
java -jar "$out18/app.jar"
jdeps --print-module-deps "$out18/app.jar"
```

## Runnable implementation checkpoints

| Checkpoint | Deliverable and observable exit condition |
| --- | --- |
| 1. Verify the three inputs | Stage offline. Fresh frontend tests inspect actual parser-byte pins, one unit/method/package identity per descriptor, canonical implicit/alias targets, distinct handles on a second invocation, both checker routes and altered/swapped/missing resources. Public results constructed from user units alone grant no trust. Preserve M17 executable selection initially. Run its canonical smoke and the candidate frontend check. The genuine pair still has the recorded CLI rejection here. |
| 2. Execute selected bodies | Implement selection, per-unit metadata admission and ordinary lowering. Run the canonical program from classes with the exact oracle, inspect each body map, and execute separate and-only, or-only, import-only, no-use and mixed-with-not cases. Check same-named user functions, skipped callbacks and ordinary parameter docs. Run focused JVM tests and the M12/M16 neighboring logical-expression and generic-callable regressions. |
| 3. Prove the public boundary | Execute both public routes and both launch forms, with the independent captures, throw traces, corruption, isolation, negative and publication cases below. Produce a coverage ledger and actual source/class/helper inventory. Freeze the candidate, run final gates, then submit for independent review. |

## Acceptance and regression mapping

| Boundary | Production assertions required |
| --- | --- |
| Origin and selection | Prove the hash on the parsed bytes and repository/staged equality per descriptor. Repeat with changed documentation, parseable operator/body mutation, swapped pair and missing file in disposable compiler copies, including unused pins and same-path dependency resources. Require bootstrap failure (CLI 3), zero publication. Compare package member, checked method and actual use/import identity on both ordinary and prepared Java-dependency routes. Check all subsets via maps and factory inventory, aliases and duplicate selection. Import-only selection is emission evidence, not execution credit. |
| Impersonation and complete batch | Mixed genuine and user `and`/`or` with observably different bodies, aliased homonyms, forged display paths and exact original bytes in ordinary packages. Reserved package/subpackage fails at input validation. Recheck docs on `p` and `q` in user copies, user tagged/since, wildcard bringing unsupported members, and unrelated bootstrap calls. Permute filenames, packages, input and declaration order with correct user entry, including dormant or invalid declarations. Require classified, located diagnostics, no emitter/publication on ordinary rejection and unchanged preexisting outputs. |
| Semantics | Canonical trace plus distinct callback pairs retained and interleaved, two concrete actuals sharing one body per predicate, a generic forwarder, and composition with genuine `not`. Prove argument and callback reference identity via observable instance state, single evaluation of an effectful argument, both factories eager and each callback conditional as specified. Test both slots independently for wrong arity/type/result (preserve original semantic diagnostics), frontend-valid inexact projected callbacks, scalar/String/nullable actuals and unsupported generic function values (located backend rejections). |
| Abrupt completion and provenance | For each operator test a throwing left callback, skipped throwing right callback, and taken throwing right callback. Also test throwing factory/argument ordering. Use an explicit local Java helper when needed. Check exit, exact trace prefix, no later marker and mapped stage frame. Follow the user call through the private factory and captured stage to two indirect Boolean callback invocations using generated Java, `javap -p -c -l`, actual conditional jump over the second invocation and original map anchors. Both calls are on original line 19. A JVM line can cover both sites: distinguish left/right with callback markers, bytecode and source columns. Check AST operator and bindings to `p`, `q` and the same `val` after lowering. Never hard-code generated names or count a map by itself as execution. |
| Artifacts and isolation | Report actual generated binary set and hashes per canonical application. Collide each generated binary with explicit directory and JAR inputs. Preserve Java-dependency recheck, processor/classpath isolation and all-or-nothing publication. Stage compiler jars, launcher and user inputs alone, clean Java environment, explicit paths, offline compilation and bare application launches. Record the two new executed file hashes, zero adaptations if achieved, and M17 separately. |

**The M17 gate has four expectations whose outcome changes.** In [the M17 runner](experiments/017-original-not/production.py), `and`, `or`, `and-untaken` and `or-untaken` are reference-valid partial applications in unused functions. Each currently requires six rejected API layouts and one CLI rejection. The approved migration preserves coverage as follows.

- Preserve baseline mode and its historical evidence. Add an explicit M18-compatible mode (proposed `--m18-contract`) to the complete M17 gate. Preserve every other M17 assertion, including canonical not, throws, maps, impersonation, no-use, import-only, corruption, collisions and all 26 unaffected negative families (156 API layouts and 26 CLI negatives). Adapt proof accessors if the internal handle representation changes.
- Under the new contract run the four **same** inputs in the same 24 API layouts and four CLI batches as successes. Assert correct user entry/output, the selected predicate's original factory/map, and no dormant callback execution. Restore the former batch-rejection coverage one-for-one with the four corresponding unused/untaken `and<Integer>`/`or<Integer>` cases with **exact Integer callbacks**: typecheck, reach the generic-domain guard, diagnose the offending file, emit/publish nothing, preserve earlier products. Keep the unrelated unselected-library negatives. Record stable IDs and old-to-new results; historical closed-M17 counts are baseline evidence.

Follow the [development feedback guide](../docs/usage/development-feedback.md). Incremental edits use the affected `:typechecker:test` or `:jvm:test --tests ...` without clean. At checkpoints stage with `:cli:prepareCompiler`, run the applicable smoke, `OriginalNotTest`, `OriginalNotCompilerTest`, `GenericCallableCompilerTest` and `ConditionalExpressionCompilerTest` as affected. Run the JVM suite for broad lowering changes. Smoke/filtered runs are incomplete acceptance.

At the frozen production candidate, from the root with JDK 25 and provisioned dependencies, run **one suite at a time**. Commands for the new runner/mode below are proposed implementation deliverables:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
python specs/experiments/018-original-and-or/production.py --jdk $env:JAVA_HOME
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --m18-contract
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME
```

Then run the guide's full M6–M15 inventory including M11's mapped `acceptance.py` and M14's `untaken.py`, followed by `verify-jvm.ps1 -SkipBuild` and `verify-java-interop.ps1` with the specified JDK. Stop on each failed gate. Check fresh ordinary JUnit XML, failures/errors/skips, frozen input and staged hashes, output maps, launch classpaths, durations and interruptions. Diagnose stalls before retrying. Independent review reruns changed-area tests and the canonical program, checks the four migrated families and adds its own mixed-origin or callback-order probe. Closure follows review and a separate decision.
