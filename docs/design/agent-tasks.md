# Transformer backend: agent task list

Work through these tasks in order, one task per agent session unless a task is
small. Each task ends with a commit and an updated `STATUS.md`. Read
`AGENTS.md`, `STATUS.md` and [transformer-backend.md](transformer-backend.md)
before starting any task.

Rules that apply to every task:

- **Port, don't reinvent.** The legacy code generator in
  `../ceylon-eclipse/compiler-java/src/org/eclipse/ceylon/compiler/java/codegen`
  is the reference for every Ceylon → Java decision. When a construct fails,
  find how the legacy transformer handles it and port that. Do not add
  special-case lowerings keyed on declaration names, program shapes or
  specific library methods.
- **Keep ported files close to the original.** Same package, same class and
  method names, original license headers. Change imports, delete code for
  out-of-scope infrastructure (CMR, `.car`, OSGi, JS backend, javac-fork
  plumbing), and adapt the few places that need javac internals. Each
  adaptation gets a short `// Fenix:` comment. No refactoring or renaming.
- **Do not modify `ScalarLowering`, `ScalarIr` or `JavaEmitter`.** The old
  backend stays untouched until task 7 deletes it.
- **Stop and report** instead of guessing when a task needs a decision listed
  as "ask the user" in `AGENTS.md`, or when you have been stuck on the same
  problem for a long time. Write the problem under "Open decisions" in
  `STATUS.md` with the concrete options, commit what works, and stop.
- **Report honestly** at the end: what you ran, the actual results, what is
  still failing.

---

## Task 1: Java tree shim and printer

Goal: a Fenix-owned replacement for the parts of javac's tree API that the
legacy codegen uses, plus a printer that emits compilable Java source.

1. Inventory the javac API the codegen uses: every `org.eclipse.ceylon.langtools.*`
   import in `codegen/*.java`, every `make().X(...)` factory (46 of them), every
   `syms().x` member, and every use of javac `Symbol`, `Type`, `Flags`,
   `TypeTag`, `Name`, `Names`, `List`, `ListBuffer`, `Position`, `Context`.
   Record the result as a compact table in `docs/design/javac-surface.md`
   (API, use count, how the shim covers it). Keep it under 150 lines.
2. Implement the shim in `jvm/src/main/java/org/eclipse/ceylon/fenix/javatree/`:
   node classes matching the `JCTree` subclasses used, a `TreeMaker` with the
   same factory signatures, `List`/`ListBuffer`, `Name`/`Names`, `Flags`,
   `TypeTag`, and a `Symtab` replacement whose members return type expressions
   (for example `syms().objectType` → a tree naming `java.lang.Object`).
   Mirror javac's shapes so the ported code needs only import changes. Include
   a `LetExpr` node; task 4 lowers it.
3. Implement `JavaPrinter`: shim tree → Java source text. Correct
   precedence and parentheses, literals and escapes, generics, arrays, casts,
   anonymous classes, labels, switch, try/catch/finally. It must throw a clear
   error if it meets a `LetExpr` (those must be lowered first).
4. Tests in `jvm/src/test`: build trees with the shim's `TreeMaker`, print
   them, compile the output with the existing in-process javac
   (`IsolatedJavac`), and run it where meaningful. Cover every factory used by
   the codegen.

Done when: every factory in the inventory exists, the printer tests pass, and
the full suite is no worse than before.

## Task 2: Import the codegen

Goal: the 80 legacy codegen files compile inside the Fenix `jvm` module
against the shim.

1. Copy `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/**` into
   `jvm/src/main/java/org/eclipse/ceylon/compiler/java/codegen/`, unchanged at
   first. Note the legacy revision from `IMPORTS.md`.
2. Switch the javac imports to the shim. Then resolve the remaining compile
   errors:
   - Missing `loader`, `util` or `tools` classes (`CeylonModelLoader`,
     `TypeFactory`, `SourceDeclarationVisitor`, `Util`, `CeylonLog`,
     `CeyloncFileManager`, `CeylonPhasedUnit`): import the class if it is
     small and self-contained; otherwise replace only the members the codegen
     actually calls with a minimal Fenix equivalent. Mark each with `// Fenix:`.
   - Code paths only for out-of-scope infrastructure: delete them.
   - Uses of javac `Symbol` or `Type` objects (not trees): adapt locally and
     list each place in `docs/design/javac-surface.md`.
3. Add one line per imported file or file group to `IMPORTS.md`.
4. Check whether the codegen needs anything the Fenix typechecker setup does
   not produce (phased units, module manager, the `ceylon.language` model).
   Record findings in `STATUS.md`.

Done when: `.\gradlew.bat :jvm:compileJava --offline` succeeds with all
codegen files present and the full suite is no worse than before. Nothing has
to run yet.

## Task 3: Find out what the historical runtime needs

Goal: know exactly how a legacy-generated program is launched against the
three pinned runtime JARs, before wiring the pipeline.

1. Read how the old backend currently launches programs against the pinned
   runtime (`LanguageRuntime`, `RuntimeTopLevels`, the generated `Program`
   class) and how the legacy compiler's generated `run_` classes and the legacy
   launcher initialize the runtime (module and metamodel registration, `Util`,
   `TypeDescriptor`).
2. Write a short section "Runtime launch" in `transformer-backend.md` stating
   the minimal launcher the new backend will generate.

Done when: the section exists and a hand-written Java class, written in the
style of the legacy `.src` files for a hello-world `run()`, compiles and runs
against the pinned JARs in a test.

## Task 4: End-to-end hello world

Goal: Ceylon source → Fenix typechecker → ported codegen → shim tree →
`LetExpr` lowering → printer → javac → runnable classes.

1. Add `TransformerJvmCompiler` in `org.eclipse.ceylon.fenix.jvm`, alongside
   `CeylonJvmCompiler` and not replacing it. It runs the codegen pre-passes
   in the same order as the legacy `CeylonTransformer`, then the transformers,
   then lowering, printing, javac and the existing `OutputPublication`.
2. Implement `LetExpr` lowering as one pass over the shim tree. Preserve
   evaluation order. Prefer hoisting the statements in front of the enclosing
   statement; where that would change evaluation order, use a private helper
   method. Avoid lambdas where captured variables would need to be effectively
   final. Record the chosen strategy in `transformer-backend.md` and remove it
   from "Open decisions" in `STATUS.md`.
3. Tests: hello world, a function with arithmetic and string templates, a
   class with an attribute and a method, and a `for` loop over a range. Each
   one compiles through `TransformerJvmCompiler` and runs against the pinned
   JARs with the expected output.

Done when: those four programs run. This completes Phase 1; update `STATUS.md`.

## Task 5: Legacy corpus runner

Goal: one number that measures progress.

1. Copy `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/` test
   inputs (`.ceylon` files and the `.src` reference files) into
   `jvm/src/test/resources/legacy-corpus/`, excluding infrastructure-only
   folders (`cmr`, `cargeneration`, `bc`, `compat`, `fordebug` and any other
   folder that tests repositories, packaging or the javac fork itself).
   Keep their license headers. Record the import in `IMPORTS.md`.
2. Read the legacy test classes (`ExpressionTests`, `StatementTests`,
   `StructureTests` and so on, plus `CompilerTests`) to learn, for each case,
   which files are compiled together, whether the case expects errors, and
   whether and how it is run. Encode that in a data file (for example one
   line per case) rather than porting the JUnit classes.
3. Add `LegacyCorpusTest`. For each case: compile with `TransformerJvmCompiler`;
   for run cases, execute and check the result; for error cases, check that
   compilation fails at the expected lines. Print a per-folder summary
   (cases, compiled, ran, passed). Cases listed in
   `jvm/src/test/resources/legacy-corpus/must-pass.txt` fail the build if they
   fail; all others only count.
4. Put the summary table in `STATUS.md`.

Done when: the runner runs the whole corpus, prints the summary, and the
build stays green.

## Task 6: Grow the pass rate (repeat this task)

Pick the folder from `STATUS.md` with the most failing cases among
`expression`, `statement`, `structure` first, later the others.

1. Run the corpus for that folder and group failures by root cause (missing
   shim feature, printer bug, `LetExpr` lowering, javac rejects the output,
   missing runtime piece, codegen adaptation bug).
2. Fix the largest groups first, at the root: shim, printer, lowering or the
   adapted codegen. Compare against the legacy `.src` file to see what the
   output should look like.
3. Add newly passing cases to `must-pass.txt`.
4. Update the summary in `STATUS.md`. Commit after each root-cause fix.

Stop the session when the pass count stops moving or after a reasonable
amount of work; the next session repeats this task.

## Task 7: Switch over

The approved switch uses `pre-switch` as the rollback point and two committed
steps. Do not retain an old failure baseline by reverting work.

### 7a: Switch and delete

Fold the transformer into the single public `CeylonJvmCompiler` API, including
source libraries and CLI routing. Delete scalar lowering, IR, emitter, admission
and their exclusive infrastructure. Migrate the approved historical ABI observers
and monomorphic float references. Run `test`, list every failure in STATUS with
its first cause and category (backend bug, obsolete internal/rejection assertion,
or decision), then commit. This branch commit may be red.

### 7b: Reach green

Fix backend bugs generically, keep program execution checks, and delete obsolete
private-layout/admission tests. Record changes by category. Commit root-cause
fixes. Keep the CLI manifest as an ordinary acceptance suite, rewrite user usage
and README with verified commands, and run full `test`, corpus must-pass and CLI
acceptance. Record final numbers/timings and complete Phase 2 in STATUS.

---

# Phase 3: breadth and usability

Same rules as above. Each task ends with `test`, `:jvm:corpus` and the CLI
acceptance suite green, STATUS.md updated and a commit.

## Task 8: Ceylon line numbers in stack traces (D1)

Goal: exceptions thrown by compiled Ceylon code report `.ceylon` files and lines.

1. Make `JavaPrinter` track the output line of every printed statement and
   expression that carries a source `pos`, producing a map from Java line to
   Ceylon line (per generated class).
2. After javac, rewrite each method's `LineNumberTable` with the JDK 25
   ClassFile API using that map, and set `SourceFile` to the `.ceylon` file name.
   (Legacy javac-fork output pointed at Ceylon lines directly; match that.)
3. Port what is still useful from `JavaPositionsRetriever` or delete it; remove D1
   from the Deferred list.
4. Tests: a program that throws from a nested call prints a stack trace with the
   expected `.ceylon` file and line numbers, for a toplevel function, a class
   method, a lambda/callable and a LetExpr helper.

## Task 8b: Debuggability

Goal: a standard JVM debugger attached to a Fenix-compiled program shows Ceylon
locals and steps through Ceylon code without landing in generated plumbing.

1. Local variables: `IsolatedJavac` currently passes no `-g` option, so javac
   emits only source and line tables. Pass `-g` (source, lines, vars) and keep
   the Task 8 LineNumberTable rewrite working with it.
2. Variable names: check that Ceylon locals and parameters keep recognizable
   names in the local variable table (suffixes such as `$1` are fine). Do not
   rename generated code for this beyond what the legacy Naming rules do.
3. Synthetic helpers: in the same post-javac ClassFile transform as Task 8, mark
   generated plumbing as synthetic (`ACC_SYNTHETIC`): LetExpr helper methods and
   other compiler-generated helpers that have no Ceylon source counterpart.
   Do not mark methods that implement Ceylon declarations, bridges that Java
   callers use by name, or anything the historical runtime or metamodel looks
   up reflectively, and verify that the corpus and CLI suites stay green.
4. Tests: inspect compiled classes with the ClassFile API and assert (a) a local
   variable table with the expected Ceylon local names for a function and a
   method, (b) the synthetic flag on a LetExpr helper and its absence on the
   ordinary methods. Optionally, one end-to-end test with JDI (`jdk.jdi`) that
   launches a program, stops at a breakpoint set by class and Ceylon line, and
   reads a local by name.

Out of scope: IDE plugins or a debug adapter, custom value renderers, and JSR-45
`SourceDebugExtension` (only needed if one class ever mixes lines from several
source files).

## Task 9: Corpus inputs and runner gaps

Goal: corpus failures caused by missing inputs, not by the compiler, disappear.

1. Provision the Java/Maven APIs the corpus imports (javax.inject,
   validation-api, ws.rs-api, persistence-api, cdi-api, hibernate-jpa, etc.) as
   explicit Gradle test dependencies with pinned versions, and pass them to the
   corpus runner as explicit inputs. This is build-time resolution, which
   AGENTS.md allows; the compiler itself still does no lookup.
2. Where a corpus case depends on another corpus module, compile that module
   first and supply its output, as the legacy harness did.
3. Restore the omitted `native("jvm")` module descriptors where their imports
   are now available.
4. Report the corpus before/after and the remaining "unavailable module" list
   (Ceylon SDK modules will remain; see Task 11).

## Task 10: Grow the pass rate (repeat)

Same as Task 6, on the remaining failure causes in `summary.md`, largest generic
cause first. Prioritize `interop`, `structure`, `expression` and `statement`.

## Task 11: Compile selected Ceylon SDK modules

Goal: real-world validation beyond the test corpus. The SDK is an ordinary
consumer of `ceylon.language` (typechecked from the pinned sources, executed
against the pinned runtime JARs), so this does not require compiling the
language module itself. The SDK sources are in `../ceylon-sdk`; like
`../ceylon-eclipse`, the build must not read them. Copy what a test needs into
the Fenix test tree with provenance in `IMPORTS.md`, or point a manually run
command at the checkout and record it.

1. Check that the SDK checkout matches version 1.3.4 (module descriptors and the
   `ceylon.language` import version). If not, stop and record it under Open
   decisions.
2. Compile `ceylon.collection` from source with Fenix as a library JAR. Record
   pass/fail and the first failure causes; fix them generically as in Task 6.
3. Then a few other mostly pure-Ceylon modules, for example `ceylon.json` and
   `ceylon.buffer`, each with its SDK dependencies supplied as explicit inputs
   (outputs of the previous step).
4. Exercise each compiled module with small Fenix-owned programs in the CLI
   acceptance style (e.g. build and query a HashMap, sort a list, parse and
   print JSON), added to the CLI manifest.

Scope as executed (2026-12): `ceylon.collection`, `ceylon.buffer`, `ceylon.file`,
`ceylon.io`, `ceylon.math`, `ceylon.numeric` and `ceylon.interop.java`, including
`native("jvm")` modules whose only Java dependencies are JDK modules. Their JARs
are explicit corpus inputs. Out of scope: modules needing third-party Java
libraries, the SDK's own test suites (`ceylon.test` needs metamodel registration
the launcher does not perform) and the rest of the SDK. Those are separate decisions.

# Phase 4: compile `ceylon.language` from source

Goal: Fenix builds the `ceylon.language` runtime JAR itself from the pinned
original sources, and generated programs run against it instead of the pinned
1.3.4 binary. Historically the module was built in one compilation of the 230
`.ceylon` files in `language/src` plus the 163 Java files in `language/runtime`,
with the natively implemented `.ceylon` files (about 25, e.g. `Array`, `Boolean`,
`Byte`, `Callable`) swapped for their Java counterparts, and the compiler run with
`-Xbootstrapceylon` (see `language/build.xml`, target `ceylon.language.java`).
Fenix already compiles generated Java in-process, so the generated sources and
the native Java sources can go through one javac invocation.

Same rules as earlier phases. Each task ends with `test`, `:jvm:corpus` and
`:cli:cliPrograms` green (run sequentially), STATUS.md updated and a commit.
Original `.ceylon` sources stay byte-for-byte; native Java changes are minimal,
marked `// Fenix:` and recorded in IMPORTS.md.

## Task 12: Bootstrap investigation and ABI baseline

1. Record exactly how the legacy build compiled the language module: the source
   sets, the full native swap list from `language/build.xml`, compiler options,
   and everything `-Xbootstrapceylon` changes (grep `BOOTSTRAPCEYLON` and
   `isBootstrap` in compiler-java: AbstractTransformer, CeylonModelLoader,
   LanguageCompiler, CeylonEnter). State what the Fenix equivalent of each is.
2. Check that the language sources Fenix typechecks today are the same pinned
   revision the runtime Java sources come from.
3. Build an ABI comparison tool (JDK 25 ClassFile API): for two JARs, list
   classes, public/protected members with descriptors and generic signatures,
   flags, and the Ceylon metadata annotations, and report differences. Run it
   pinned JAR vs itself (zero differences) as a sanity check.
4. Survey the 163 runtime Java files for APIs removed or restricted in JDK 25
   (e.g. `sun.misc`, finalization, security manager) and list the needed
   adaptations without making them.
5. Write a short "Language bootstrap" section in transformer-backend.md.

## Task 13: Build the language JAR

1. Copy the language sources (`language/src`, `language/runtime`) into the Fenix
   tree with provenance, applying the native swap list.
2. Add a Gradle task that compiles them with Fenix in bootstrap mode, generated
   Java and native Java in one javac invocation, into a `ceylon.language` JAR.
   Normal builds must not read the sibling checkout.
3. Fix failures generically, as in Task 6. Apply the minimal JDK 25 adaptations
   from Task 12.
4. Progress measure: the ABI comparison against the pinned JAR. Record the
   difference count by kind in STATUS.md. Differences that follow from deliberate
   Fenix choices (e.g. the module-import carrier policy) are listed and justified;
   everything else is a bug to fix.

## Task 14: Run the language test suite (complete 2026-12-06)

1. Copy the language's own test suite (`language/test`, plus `test-jvm` where it
   applies; it uses its own `check` helpers, not `ceylon.test`) into the Fenix
   tree with provenance.
2. Compile and run it with Fenix twice: against the pinned language JAR
   (baseline) and against the Fenix-built JAR. Report assertions and failures
   for both; every difference between the two runs is a bug in the Fenix-built
   JAR, unless it is a known upstream bug.
3. Run the corpus, CLI programs and SDK modules against the Fenix-built JAR as
   well, without switching the default yet, and report the comparison.

## Task 15: Switch to the Fenix-built language module (complete 2026-12-06)

1. Make the Fenix-built `ceylon.language` JAR the default runtime for compiling
   and running programs, the corpus, the CLI programs and the SDK modules.
2. Approved 2026-12-06: build `common` and `model` from Fenix sources too. Use
   the JDK itself for module/package/export data (dependencies.md); no pinned
   binary remains in a default path.
3. Revisit the known limitations that depended on the binary runtime: the
   module-import annotation carriers (Java-legal mangled lookup in the runtime's
   `ImportImpl`) and the `Float.min` behavior of the historical runtime. Changing
   observable `ceylon.language` behavior requires user confirmation (AGENTS.md).
4. Update the README, usage docs and STATUS.md. Runtime metamodel registration
   (needed for `ceylon.test` and reflection-heavy programs) is the follow-up.
