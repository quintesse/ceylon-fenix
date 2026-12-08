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

# Phase 5: packaging and a usable `ceylon` command

Goal: a user can compile and run Ceylon modules with an installed `ceylon`
command, producing JARs that run with plain `java` (classpath or module path),
support the metamodel, and carry the metadata build tools need. Build-tool
plugins (Fenix publishing, Gradle, Maven) follow later and are not yet tasks.
The agreed design is [dependencies.md](dependencies.md); read it for every
Phase 5 task.

Prerequisite: the two approved Task 15 follow-ups (Java-legal import carriers
with runtime lookup; the `Float.min` fix) are done.

Same rules as earlier phases. Each task ends with `test`, `:jvm:corpus`,
`:cli:cliPrograms`, the language suite and the SDK builds green (run
sequentially), STATUS.md updated and a commit.

## Task 16: One kind of dependency

1. Implement the matching rule from dependencies.md ("One kind of
   dependency"): for every explicit input artifact, read its identities (Ceylon
   `module_` metadata, `META-INF/maven/**/pom.properties`, `module-info` /
   `Automatic-Module-Name` / file-name-derived name) and match each import
   against any of them. A legacy `maven:` prefix is accepted and ignored.
2. Audit and remove the `maven:`-specific paths in the module manager, model
   loader and Fenix's input handling, so the same artifact behaves the same
   whichever way it is named.
3. Transitive visibility for artifacts without Ceylon metadata: implement the
   default proposed in dependencies.md (only directly imported artifacts are
   visible; pom dependencies count as non-shared; Java `requires transitive`
   is honored). If corpus cases depend on the legacy auto-export behavior,
   record them under Open decisions rather than changing the default.
4. Tests: the same JAR imported by Ceylon name and by coordinates; a Java JAR
   with `module-info`; plain JARs with and without a pom; a transitive
   visibility case each way. Corpus, SDK and language suite must not regress.

## Task 17: Self-describing output

1. Write `META-INF/maven/<group>/<artifact>/pom.xml` and `pom.properties` into
   every compiled module JAR (port legacy `MavenPomUtil`), using declared
   coordinates or the default rule (`ModuleUtil.getMavenCoordinates`). Settle
   the legacy artifactId inconsistency noted in dependencies.md and record it.
2. Generate a `module-info` for every Ceylon module (port legacy
   `--generate-module-info`) per the mapping table in dependencies.md,
   including the qualified `opens` the runtime's reflection needs (determine
   them by running the metamodel tests on the module path).
3. Compile with javac's module support where module output is produced (module
   path instead of one flat classpath).
4. Make `ceylon.language`, common and model named Java modules. Fix the known
   split package first (`org.eclipse.ceylon.model.loader` classes in `jvm`
   while `model` has the same package).
5. Classpath mode must keep working: the same JARs run with `java -cp`.
6. Exit: the SDK modules and a sample application (with a Java library
   dependency and a dependency on another Ceylon module) run both with
   `java -cp ...` and with `java -p ... -m <module>/<main class>`.

## Task 18: Runtime module registration

1. The runtime discovers the Ceylon modules that are present and registers them
   with the metamodel, without a launcher or repository: on the module path
   from the boot layer's module descriptors, on the classpath from `module_`
   metadata. Registration is lazy (first metamodel use) or at startup,
   whichever the legacy metamodel code accommodates more simply. Use legacy
   `Main.setup` / `registerInMetamodel` as the reference for what must be
   established.
2. An embedding API underneath lets a host register a module graph
   explicitly; discovery uses it.
3. Exit: the language suite's metamodel and JVM groups and the registration-
   dependent corpus cases run (report their results); nothing else regresses.
4. Stretch: compile `ceylon.test` from the SDK (copied with provenance) and
   run the own test suite of at least `ceylon.collection` with it. Record the
   results.

## Task 19: The `ceylon` command and distribution

The command is named `ceylon` (decided; a clash with a legacy Ceylon
installation is acceptable).

1. Port the legacy tool framework (`ceylon-eclipse/cli/src/org/eclipse/ceylon/common/tool`,
   86 files, plus the `bin/ceylon` and `ceylon.bat` launch scripts) so
   subcommands, `ceylon help <tool>` and option parsing behave as before.
   Remove repository-related options and plumbing (`--rep`, `--offline`, CMR).
2. Subcommands:
   - `ceylon compile`: sources to module JARs (with pom and `module-info`),
     options `--source`, `--out`, `--encoding`, plus `--classpath`/`-cp` and
     `--module-path`/`-p` for explicit dependencies;
   - `ceylon run`: runs a module's `run()` (or `--run <function>`) with the
     shipped runtime and the given paths, on the module path by default and on
     the classpath with an option;
   - `ceylon describe`: parses module descriptors without typechecking and
     prints modules, versions, coordinates and imports (`shared`, `optional`,
     backend, Ceylon name vs `"group:artifact"`) as text or JSON. The same data
     is available as a small public Java API for future build-tool plugins.
   The command never downloads anything.
   Also port the legacy embedding API from `ceylon-eclipse/tool-provider`
   (`CeylonToolProvider`, `Compiler`, `CompilerOptions`, `CompilationListener`)
   as the public Java API for compiling, adapted to explicit inputs; the
   subcommands and future build-tool plugins use it rather than internals.
3. Distribution: a Gradle task builds a zip/tar with `bin/ceylon`,
   `bin/ceylon.bat` and `lib/` (compiler, `ceylon.language`, common, model and
   their dependencies). The shipped runtime is used automatically; users never
   list it.
4. Tests: run the unpacked distribution in a temporary directory: compile and
   run a hello-world module, a module with a Java library dependency, and a
   two-module application; `ceylon describe` output; `ceylon help compile`.
   Copy the legacy sample projects (`ceylon-eclipse/dist/samples`: helloworld,
   interop-java, with-module, no-module; skip `plugin` unless it still applies)
   with provenance and build and run each one through the distribution. Use the
   legacy script tests (`compiler-java/test/src/org/eclipse/ceylon/itest`) as a
   reference for what to cover. Convert the CLI acceptance suite to use the
   distribution where practical.
5. Update README quick start and usage docs to the `ceylon` command; the
   `java ... cli/compile.java` scripts may remain as developer tools.

## Task 20: More `ceylon` tools

Port the legacy tools that still make sense without a module repository, as
`ceylon` subcommands in the Task 19 framework. Each gets tests that run it
through the distribution and a short section in the usage docs.

1. `ceylon doc`: port `ceylon-eclipse/compiler-java/src/org/eclipse/ceylon/ceylondoc`
   (31 files, HTML API docs from Ceylon doc annotations) with explicit inputs
   instead of repository lookup. Generate the API docs of `ceylon.language` and
   the compiled SDK modules as an acceptance check.
2. `ceylon fat-jar`: one runnable JAR containing a module, its dependencies and
   the runtime (`tools/src/org/eclipse/ceylon/tools/fatjar`). Must run with
   `java -jar`, including metamodel use.
3. `ceylon new`: project scaffolding (`tools/.../new_` plus the templates in
   `dist/templates`: hello-world, java-interop, module, simple). Each generated
   project must compile and run with the distribution.
4. `ceylon bash-completion`: shell completion (`tools/.../bashcompletion`).
5. `ceylon version`: show or update module versions across a project's
   descriptors (`tools/.../version`), including the versions of imports
   between the project's own modules.

Not ported (obsolete given the agreed design): repository tools (`info`,
`browse`, `copy`, `classpath`, `importjar`), `assemble`, `war`, `p2`, the Ant
tasks and plugin, `bootstrap`, `moduleloading`.

## Task 21: Mixed Ceylon/Java source projects

Legacy `ceylon compile` accepted `.java` files next to `.ceylon` files and
compiled them together, with references in both directions. Fenix currently
compiles Java sources before Ceylon, so Java cannot reference Ceylon sources in
the same compilation.

1. Give the typechecker models of the Java sources in the compilation, through
   javac's public `javax.lang.model` API (as already done for JDK classes),
   so Ceylon code can use Java source declarations without compiling them first.
2. Compile the generated Java and the handwritten Java in one javac invocation,
   as the language bootstrap already does, so Java can reference Ceylon
   declarations and mutual references work.
3. Use the legacy `compiler-java` tests involving mixed sources (interop tests
   with Java source files) as a reference; reuse matching corpus cases.
4. Tests: Ceylon calling Java source, Java calling Ceylon source, a mutual
   reference cycle, and a mixed project built through the `ceylon` distribution.

## Task 22: POSIX verification of the distribution

Run the unpacked tar distribution on Linux (WSL on the development machine is
fine): `bin/ceylon` launches, `help`, compile/run/describe on the four sample
projects and the Task 20 tools. Fix script or path issues found. If practical,
add this as a repeatable test task that runs when a Linux environment is
available; record how it was run in the usage docs.

# Later phases (not yet tasks)

- **Decision pending: binary namespace (`com.redhat.ceylon` vs `org.eclipse.ceylon`).**
  Published Ceylon releases (1.3.3 and earlier, e.g. `org.ceylon-lang` on Maven
  Central) and third-party Ceylon libraries use `com.redhat.ceylon` package names
  in their class files, including the metadata annotations
  (`com.redhat.ceylon.compiler.java.metadata.Ceylon`) and every runtime class
  compiled code calls. The Eclipse import (first commit 2017-12-07) renamed
  everything to `org.eclipse.ceylon` with no compatibility code, and no Eclipse
  Ceylon release is known to have been published. So Fenix currently cannot
  read or run any published Ceylon binary. The user leans towards going back to
  the original `com.redhat.ceylon` names for everything that appears in compiled
  output, so published artifacts just work. Points to settle then:
  - scope: only binary-visible names (the runtime support packages in
    `ceylon.language`, metadata annotations, and whatever runtime/model names
    compiled code or the runtime loader references) or the whole codebase;
  - Java module names chosen in Task 17 (`org.eclipse.ceylon.model`, `.common`);
  - Java-level ABI differences between Fenix output and 1.3.3 binaries
    (signatures, bridges, naming) and whether old binaries run unchanged;
  - the `ceylon.language` version those binaries import (1.3.3) versus Fenix's,
    i.e. the version-mismatch question in dependencies.md;
  - any naming or trademark considerations in using `com.redhat` names.

  Findings from the 2026-12-08 discussion:
  - Runtime types that appear in `ceylon.language`'s own public signatures fix
    the binary format. `TypeDescriptor` is a parameter of practically every
    generic constructor and method (e.g. `Array(TypeDescriptor $reifiedElement, ...)`;
    356 references in the native Java alone), and JVM method calls bind to the
    exact parameter types. Delegating copies under the old package names
    therefore work only for static utility methods, not for such types: old
    code calling `ceylon.language` would hit `NoSuchMethodError`. There can be
    only one name for these types.
  - Realistic options:
    1. `com.redhat.ceylon` names for the binary-visible runtime: published
       binaries load and link unchanged (remaining Java-level ABI differences
       to be tested); permanently tied to Red Hat's namespace.
    2. Neutral names chosen once, plus relocation of old JARs
       (`com/redhat/ceylon/...` → new names in their class files, as Maven
       Shade/jarjar do): automatic in the Gradle plugin via an artifact
       transform, and a `ceylon` subcommand for one-off conversion. Published
       originals are not used unchanged.
  - Neutral naming caveat: avoid `ceylon.*` package names (the namespace of
    Ceylon modules; `ceylon.runtime` was a legacy module name). A
    language-owned domain name such as `org.ceylonlang.runtime` /
    `org.ceylonlang.metadata` (after ceylon-lang.org, historical Maven group
    `org.ceylon-lang`) avoids clashes.
  - Reading both annotation namespaces is easy, but cannot be gated by the
    binary version: Red Hat 1.3.x and Eclipse 1.3.4 both write major 8. With
    option 2, relocated JARs carry the new names and need no special reading.
  This must be decided **before Fenix publishes any artifacts**, since every
  published artifact fixes the namespace in its class files. Until then, keep
  the binary-visible names as they are and do not add new binary-visible
  `org.eclipse.ceylon` names beyond what is needed. (A check of reading
  Eclipse-era 1.3.4-SNAPSHOT binaries was considered and dropped: such
  binaries exist only as local builds.)
- **Fenix publishing and build-tool plugins**: publish Fenix's own artifacts,
  then a Gradle plugin and a Maven plugin, per dependencies.md. Waits for the
  user's decisions on Fenix's coordinates and version and on how many Ceylon
  modules a Gradle project holds.
- **JavaScript backend (Node)**: port `ceylon-eclipse/compiler-js` and
  `language/runtime-js`. The JS compiler works from the typechecker AST and
  never depended on the forked javac. Needs its own design for packaging and
  loading JS modules without a module repository (npm).
- **Installation channels**: e.g. SDKMAN, using `ceylon-eclipse/dist/sdkman.sh`
  as a reference for how Ceylon was published there.
- **Editor support**: a language server on the typechecker. The formatter
  (`ceylon format`) and `ceylon-ide-common` (completion, quick fixes) live in
  separate legacy repositories and are candidates to port then.
