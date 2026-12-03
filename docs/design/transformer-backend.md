# Transformer backend: porting `compiler-java` to Java source output

Status: adopted 2026-12-03. Replaces the allowlist backend (`ScalarLowering`)
on branch `transformer-backend`.

## Why

The previous backend admitted Ceylon constructs one program shape at a time
(spec 003's "positive allowlist"). Every new library body needed new special
lowering paths, so progress did not compound. `ScalarLowering.java` grew to
14K lines and the runtime strategy changed twice.

The legacy backend already solved Ceylon → JVM translation: boxing, erasure,
reified generics, Callable arities, defaulted parameters, Tuple layout, the
`ceylon.language` calling convention. Its transformers do not emit bytecode.
They build **javac syntax trees** through `TreeMaker` (`make().X(...)`).
If those calls produce a tree of our own and print it as Java, the forked
javac becomes unnecessary.

## Size of the job

- `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen`: 80 files,
  about 51K lines. The largest are `ExpressionTransformer` (8.4K),
  `AbstractTransformer` (6.3K), `ClassTransformer` (6.1K) and
  `StatementTransformer` (5.7K).
- Javac tree surface used: 46 distinct `TreeMaker` factories. The most used are
  `Literal`, `Apply`, `Type`, `Binary`, `Assign`, `Exec`, `TypeCast`, `Return`,
  `Block`, `Modifiers`, plus `JCTree` node classes, `List`, `ListBuffer`,
  `Name`/`Names`, `Flags`, `TypeTag`, `Position`, and about 305 `syms()`
  references to javac's built-in types.
- Coupling outside codegen is small: `loader.CeylonModelLoader`,
  `loader.TypeFactory`, `loader.SourceDeclarationVisitor`, `util.Util`, and a
  few `tools.*` classes (`CeylonLog`, `CeyloncFileManager`, `CeylonPhasedUnit`).

## Approach

1. **Java tree shim.** Implement the subset of javac's tree API the
   transformers use: node classes, `TreeMaker` with the same factory signatures,
   `List`/`ListBuffer`, `Name`/`Names`, `Flags`, `TypeTag`, and a `syms()`
   replacement that returns type expressions for the named built-in types.
   Mirror the original shapes so the ported transformers change mostly in
   their imports. Put the shim in a Fenix-owned package under `jvm`.
2. **Java printer.** Print shim trees as compilable Java source. Feed it to the
   existing in-process javac (`IsolatedJavac`) and output publication.
3. **Port codegen wholesale.** Copy the codegen files with their original
   package (`org.eclipse.ceylon.compiler.java.codegen`) and headers, then
   adapt them. Remove code for out-of-scope infrastructure (CMR, `.car`, OSGi,
   JS, javac-fork plumbing) rather than stubbing it. Port the few loader and
   util dependencies, or replace them with Fenix equivalents.
4. **Lower the constructs only the fork accepted.**
   - `LetExpr` is an expression containing statements (about 60 uses, 28 of
     them in `ExpressionTransformer`). Java has no equivalent. Handle it in one
     pass over the shim tree: hoist the statements before the enclosing
     statement when evaluation order allows, otherwise emit a lambda or a
     private helper method. Choose and record the strategy during the port.
   - Other trees the fork's attribution or flow analysis tolerated but stock
     javac rejects (definite assignment, unreachable code, method size limits)
     surface as javac errors on the corpus. Fix them in the lowering pass or
     the printer, not ad hoc in transformers.
5. **Model inputs.** Fenix builds the `ceylon.language` model by typechecking
   the pinned language sources. Satisfy what `AbstractTransformer` needs from
   `CeylonModelLoader` and `TypeFactory` from that setup. A classfile-based
   model loader (`model` module `AbstractModelLoader` plus a JDK 25 ClassFile
   API mirror) is needed later, for separately compiled libraries.
6. **Pipeline.** Fenix parser and typechecker → codegen's pre-passes
   (boxing, definite assignment, local types and so on, as `CeylonTransformer`
   runs them) → transformers → shim tree → `LetExpr` lowering → printer →
   javac → classes/JAR. The program launcher and output publication stay.

## Progress measure: the legacy test corpus

`compiler-java/test/src/org/eclipse/ceylon/compiler/java/test` has 2,689
`.ceylon` test files. 1,622 `.src` files hold the expected Java output
(compared by `CompilerTests.compareWithJavaSource`), and many tests compile and
run programs. Copy the corpus into the Fenix test tree (excluding the `cmr`,
`cargeneration` and other infrastructure-only folders) and add a runner that:

- compiles each case through the Fenix backend and reports compile errors;
- runs the cases that the legacy suite ran and checks the result;
- uses the `.src` files as reference only. They are javac's pretty-printed
  internal trees and include non-Java forms such as `LetExpr`, so exact
  comparison is not a goal;
- reports counts per folder without failing the build, and fails only for
  cases on an explicit "must pass" list that grows as areas are completed.

The 29 Fenix CLI programs under `cli/src/test/resources/programs` remain
end-to-end acceptance tests.

## Phases

1. **Skeleton.** Shim, printer, ported codegen compiling in the Fenix build,
   `LetExpr` lowering. Exit: a hello-world `run()` compiles with the new backend
   and runs against the pinned runtime JARs.
2. **Core language.** The corpus runner, then the `expression`, `statement`
   and `structure` folders. Switch `CeylonJvmCompiler` to the new backend once
   it passes at least as many CLI program tests as the old one. Then delete
   `ScalarLowering`, `ScalarIr`, `JavaEmitter` and the tests that only exercise
   them.
3. **Breadth.** Java interop, separate compilation (classfile model loader),
   the remaining corpus folders.
4. **Language module.** Compile `ceylon.language` from its original sources
   with the same backend and replace the pinned runtime JAR.

## Risks

- The historical runtime may expect initialization the legacy launcher
  performed (module and metamodel registration). The M24 work on the previous
  backend already links these JARs. Check its launcher first.
- Transformers may lean on javac `Symbol` and `Type` objects in places, not
  just on trees. These need targeted rewrites.
- `LetExpr` lowering must preserve evaluation order. Lambda lowering
  constrains captured variables to be effectively final; hoisting or helper
  methods avoid that.
