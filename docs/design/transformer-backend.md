# Transformer backend: porting `compiler-java` to Java source output

Status: adopted 2026-12-03; Phase 2 completed 2026-12-04; Phase 4 bootstrap
completed 2026-12-06. The transformer is the sole JVM backend on `main`.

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
     statement when evaluation order allows, otherwise emit a private helper
     method with explicit local arguments. Task 4's chosen strategy is below.
   - Other trees the fork's attribution or flow analysis tolerated but stock
     javac rejects (definite assignment, unreachable code, method size limits)
     surface as javac errors on the corpus. Fix them in the lowering pass or
     the printer, not ad hoc in transformers.
5. **Model inputs.** Fenix builds the `ceylon.language` model by typechecking
   the pinned language sources. Satisfy what `AbstractTransformer` needs from
   `CeylonModelLoader` and `TypeFactory` from that setup. Task 6 round 2 ported
   `AbstractModelLoader` with detached mirrors over the JDK 25 ClassFile API,
   including Java members, Ceylon metadata and explicit local dependencies.
   Task 4's header-only JDK projection remains a tested prototype.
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

The CLI execution manifest, `cli/src/test/resources/programs/manifest.tsv`,
records independent programs and their existing output oracles. Run this ordinary
acceptance suite with `:cli:cliPrograms --offline`; failures fail the task.

## Phases

1. **Skeleton.** Shim, printer, ported codegen compiling in the Fenix build,
   `LetExpr` lowering. Exit: a hello-world `run()` compiles with the new backend
   and runs against the pinned runtime JARs.
2. **Core language.** The corpus runner, then the `expression`, `statement`
   and `structure` folders. Switch `CeylonJvmCompiler` to the new backend once
   it passes every CLI manifest entry that the old backend passes (exceptions need
   a one-line justification in `STATUS.md`). Then delete
   `ScalarLowering`, `ScalarIr`, `JavaEmitter` and the tests that only exercise
   them.
3. **Breadth.** Java interop, separate compilation, the remaining corpus folders.
   - Model-loader infrastructure was brought forward into Task 6 round 2:
     `AbstractModelLoader`, Java members and Ceylon metadata now use detached
     JDK 25 ClassFile mirrors and explicit dependency inputs. Continue broadening
     interop and separate-compilation behavior; serialization and runtime
     metamodel integration remain unfinished.
4. **Language module.** Compile `ceylon.language` from its original sources
   with the same backend and replace the pinned runtime JAR.

## Language bootstrap

Tasks 12–14 built and compared the language module from **230 original Ceylon
files** (205 emitted after 25 native swaps) and **163 native Java files**. The
original `.ceylon` sources and language tests remain byte-identical to revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Task 14 is complete: both language
JARs gave 4,588 assertions / 0 failures plus 19/19 JUnit tests, with identical
blocked groups and matching consumer suites.

Task 15 makes the source-built language/common/model JARs the default. Run
`:jvm:runtime` or `:cli:prepareCompiler`; all consumer suites build them as
prerequisites. Outputs are under `jvm/build/runtime/lib`. Common/model use
separate source sets in `model`, preserving their complete runtime interfaces
without putting the reflection implementation on the compiler's classpath.
Runtime JDK facts come from system/boot module descriptors; compiler facts come
from stock javac's public `javax.lang.model` API for its `--release 25` target.
Only the legacy pre-9 module aliases remain fixed.

Local setter wrappers keep their Java-expressible getter class literal. The
native runtime model loader recovers the inverse link from the actual nest's
`@Setter` back-references. The unchanged original local metamodel checks pass.
The post-javac step still changes only debug/synthetic metadata. Module-import
carriers use Java-legal names with matching built-runtime lookup. The approved
Float.min Iterable correction uses Math.min (intentional historical-runtime deviation).

[Bootstrap evidence and comparison tools](language-bootstrap.md) record the
ABI/model inventories and historical measurements. Pinned JARs are used only
when explicitly selected for a comparison; no build reads the sibling checkout.
Runtime module registration is follow-up work following [dependencies.md](dependencies.md).

## Self-describing output

Task 17 ports `MavenPomUtil` and the `Java9Util` module mapping. Declared modules
carry deterministic Maven metadata and a javac-compiled `module-info.class`.
`NamedModuleCompilation` orders source modules by dependencies, compiling each
with stock javac's module path and version support. Ceylon imports become Java
requires directives using artifact descriptors' real module names; shared and
optional map to transitive and static. Shared packages are exported and all user
packages have qualified opens to `ceylon.language` and `org.eclipse.ceylon.model`.
Handwritten Java sources are exposed through public javac `Elements`/`TypeMirror`
adapters before Ceylon checking, then compiled alongside the generated Java in
the module's single javac invocation. Missing javac types that name checked
Ceylon declarations resolve to the original source models; other errors remain
errors. Same-module binary Java helper directories remain patch inputs. Default source batches
remain unnamed; multi-module batches publish individual named JARs alongside
the classpath aggregate. All three source-built runtime JARs are named modules.
Compiler loader/common sources now belong to `model`, removing the project split
packages without renaming imported types. No classfile repair is required for
module correctness. See [dependencies.md](dependencies.md) for coordinate rules
and [jvm-execution.md](../usage/jvm-execution.md) for launch commands.

## Risks

- The historical runtime may expect initialization the legacy launcher
  performed (module and metamodel registration). The M24 work on the previous
  backend already links these JARs. Check its launcher first.
- Transformers may lean on javac `Symbol` and `Type` objects in places, not
  just on trees. These need targeted rewrites.
- `LetExpr` lowering must preserve evaluation order. Lambda lowering
  constrains captured variables to be effectively final; hoisting or helper
  methods avoid that.

## Runtime launch

Task 3 (2026-12-04): use the generated entry wrapper's ordinary Java main:
```java
public static void main(String[] args) {
    org.eclipse.ceylon.compiler.java.Util.storeArgs(args);
    example.run_.run();
}
```
Launch `example.run_` with application classes plus the source-built 1.3.4 language,
common and model JARs on the classpath. No repository or module launcher is needed
for Task 4's four programs. `HistoricalRuntimeLaunchTest` compiles the hand-written
`jvm/src/test/resources/runtime-launch/run_.java` with stock in-process javac and
runs fresh JVMs with exactly that classpath, checking the built archive inventory,
hello-world output and `process.arguments` (empty and one argument).

Legacy paths below are relative to `../ceylon-eclipse`.
Evidence: legacy `codegen/ClassTransformer.makeMainForFunction/makeMainMethod`
(also retained in Fenix, lines 5882–5916) and legacy test
`misc/helloworld/helloworld.src` emit precisely storeArgs + the entry call.
Fenix `LanguageRuntime.prepare` checks output integrity and stages binaries. Generated
owner calls follow the historical ABI directly; neither step initializes modules.
Legacy `language/runtime/.../java/Util.java:69,1024` preloads rethrow_ and stores
args; it does not register modules. TypeDescriptor.klass:1190 constructs descriptors;
its toType path uses the metamodel. Merely carrying reified descriptors needs no
launcher registration. Reflection/metamodel operations need separate work:
legacy `java-main/src/.../runtime/Main.setup:1060–1083` resets the metamodel and
registers language/common/model and the application through registerInMetamodel;
that path uses repository APIs beyond these three JARs. Do not copy it for Task 4.

D2 trace (Fenix paths under `jvm/src/main/java/org/eclipse/ceylon/compiler/java/`;
AT/ET/CT/ST mean codegen Abstract/Expression/Class/StatementTransformer):
AT's constructor loads no platform declarations: supply checked Modules and a
TypeFactory bound to the checked package. Core language/annotation declarations,
including print/Anything/Object/Basic/String/Integer and arithmetic supertypes,
come from the existing checked language graph, not runtime classfile loading.

| Task 4 program | Reached models / paths | Missing D2 input |
| --- | --- | --- |
| hello-world run | ET.transformInvocation; AT.makeJavaType/boxing; language print/String/Anything | none |
| arithmetic + template | ET.transform(SumOp etc.) uses Unit's Summable/Numeric/etc.; transformStringExpression:1855 names java.lang.StringBuilder directly, without a model lookup | none |
| ordinary class + initialized attribute + method | CT.transform:367 → TypeFactory.getJavaIoSerializable → Strategy.introduceJavaIoSerializable:454 | java.io.Serializable; missing java.io package, or ser.getType() for a Basic subclass, dereferences null |
| for (i in 1..3) | ST.transform(ForStatement):1875 → isJavaIterable:2049 → AT.javacJavaTypeDeclaration:1406 → loader.getJDKBaseModule/getDeclaration; checked Range/Integer models | java.lang.Iterable, **before** spanOpIteration selects the Integer range optimization |

AT.isJavaStringExactly:2663, isJavaCharSequence:2271 and isJavaClass:2281 query
Unit/TypeFactory's Java String/CharSequence/Class declarations but tolerate null;
named syms types alone never request checked Java declarations. Getter models are
only requested by AT.getGetterInterfaceType:5896 → javacCeylonTypeToProducedType
→ loader.getType(languageModule, runtime package); its unboxed String case also
loads java.lang.String through javacJavaTypeToProducedType. CT:3511 gates this on
Decl.isIndirect (transient attribute without initializer); an ordinary field
does not reach it. CeylonTransformer:532/630 also uses it for late-bound/local
getter wrappers. CT.serialization:1561 returns unless isSerializable;
the ordinary class does not reach Ceylon serialization. TypeFactory's
getReferenceType/getDeconstructorType have no codegen callers currently.
LanguageBootstrap.PACKAGES omits serialization; TrustedPlatformModel projects
selected APIs, not Iterable/Serializable. Task 4 supplies the generic header
projection described below; no Getter/serialization model expansion is needed here.

D3: the legacy codegen could emit Apply(typeargs, Ident(m), args); it did not
always select a receiver. Fork Attr.visitIdent:3197 resolved the method symbol
from scope/argument/type-argument types; Lower.access:1134 qualified outer accesses;
Gen.visitIdent:2295 used STATIC for the owner, otherwise loaded this. Pretty's
visitApply:862 could print the non-source form `<T>m()`. Fenix must qualify earlier.
At ET.transformInvocation:4250/4289 (CallBuilder.invoke:4366),
Invocation retains primaryDeclaration and the MemberOrTypeExpression target
Reference (qualifying type/type arguments), plus scope, static/toplevel/member
flags and Naming's wrapper/companion/outer-this rules (see Invocation.makeThis).
Default delegates CT:4899/5087 retain overloaded.getModel(), parameter owner,
DaoBody/modifiers and Strategy.defaultParameterMethodOwner; generic setters
ET.makeAssignment:6792 retain decl, lhs and target qualifying type.
Task 6 round 3 selects the model-derived instance receiver (this, Outer.this, $this or
existing companion/wrapper instance) or static Java owner/wrapper, then emit
receiver.<T>m(). Invocation primaries carry the receiver into CallBuilder's syntax;
default delegates use their declaration/modifiers and setters their target Reference.
Existing qualifiers and this/super constructor calls are preserved; TreeTools and
the printer do not guess ownership from method text. All 39 former D3 cases advance;
26 pass immediately. Compile/run coverage checks top-level, instance, outer-instance,
private-interface and default-delegate dispatch.

## Phase 1 pipeline and LetExpr lowering

The pipeline now lives in `CeylonJvmCompiler`, the single public JVM compiler
API. Applications, entryless source libraries and the CLI all use it. The
experimental `TransformerJvmCompiler` entry point, scalar backend and its
admission gates have been removed.
It registers checked Modules/TypeFactory, then runs the preparation passes in
legacy `CeylonEnter` order, with the original batch barriers: forced capture and
per-declaration reference capture; EE/unsupported/annotation declarations; boxing
and small declarations/annotation models; native checks/boxing/small/deferred/
definite assignment/type-parameter capture/interface processing. Visitors fail
explicitly on internal exceptions. AST diagnostics and CeylonLog errors prevent
publishing recovery stubs as successful programs. Native language headers are
accepted only when their generated owner exists in the authenticated runtime.
The ordinary transformer-generated mains store arguments and invoke the entry.
Each top-level Java class gets its own source file, is lowered and printed, then
compiled in-process by stock javac and published with `OutputPublication`.

Chosen **LetExpr strategy: conservative statement hoisting plus private helpers**.
The syntax pass hoists definitions before the enclosing statement only along its
first evaluated expression (including parentheses, casts and left operands).
It leaves conditional branches, later operands, invocation arguments, field
initializers and repeated loop tests at their evaluation site by replacing the
LetExpr with a private static/instance helper call. Helpers receive referenced
locals as ordinary parameters, carry method type parameters and declared throws,
and retain `this`/field access. No lambdas or capture-finality restrictions.
Definitions are lowered recursively and source positions on retained nodes survive.
Compile/run tests check mutable-local updates when hoisted, argument order,
short-circuit/conditional branches, changing loop locals, instance fields,
generics and checked exceptions. The four acceptance programs themselves currently
produce no LetExpr; the pass is verified independently with actual stock javac.

Task 6 round 3 supplies checked Java result syntax on LetExpr (retained by tree
copies), plus assignment/conditional/array inference. Helper-written local and
parameter bindings use shared single-element arrays; read-only captures stay
ordinary parameters. All reads and writes in the binding's scope share the cell,
including repeated loop tests and writes before exceptions. Generic array cells
allocate the erased component and preserve the source type through a cast.
Each LetExpr evaluation gets an independent syntax copy and fresh variable and
compiler-only local-class bindings, so hoisting preserves shadowing and repeated
named-argument definitions. Metadata-bearing local classes retain their observable
binary names. TreeCopier retains positions and checked result hints.

**D4 remains active** where neither checked nor enclosing syntax supplies a helper
signature, including types local to an enclosing method. These fail explicitly;
broader statement normalization remains necessary. Helpers never move conditional
or repeated evaluations and do not use lambda capture.

## Ceylon stack trace locations (Task 8)

The legacy fork gave javac Ceylon positions directly. Stock javac sees Java
positions, so Fenix translates its debug metadata after compilation. The original
source line map and basename are retained for each generated top-level owner.
Tree copies retain `pos`; extracted LetExpr methods and replacement calls restore
the LetExpr position after recursive body lowering changes the maker cursor.

`JavaPrinter.print(tree, lineMap)` returns Java text and an immutable Java-line to
Ceylon-line map. Recursive printing wraps positioned statements, declarations and
expressions in temporary position boundaries. A final scan removes the boundaries,
counts output newlines and resolves nested positions using a stack. Unpositioned
synthetic syntax inherits its nearest positioned ancestor. When a boundary changes
the source line within an occupied Java line, the printer inserts a newline between
tokens: multiline calls and nested expressions cannot collapse onto one javac line.
Ordinary syntax-only printing retains its existing output. All nested, local and
anonymous classes share their containing generated Java file's map.

Before class-directory publication or library JAR packaging, `CeylonDebugInfo`
parses every emitted class with the JDK 25 ClassFile API. Its package plus original
`SourceFile` selects the map, including owners whose names contain `$`; no binary
name splitting or dependency rewriting is involved. A class transform replaces
`SourceFile` with the original `.ceylon` basename. A method-body `CodeTransform`
replaces each `LineNumber` pseudo-instruction at its existing bytecode location;
the API writes the resulting `LineNumberTable`. Other code and metadata pass
through. Unknown locations and source lines beyond the JVM's unsigned-short limit
use line zero rather than exposing generated Java line numbers. Missing source
maps fail before publication. The unused `JavaPositionsRetriever` stub and global
collector were deleted; D1 is closed.

`CeylonStackTraceTest` launches fresh JVMs from both classes and a library JAR,
checking nested top-level calls, class methods, anonymous callables and extracted
LetExpr helpers, including multiline argument definitions and identical source
basenames in different packages. It also compiles the emitted Java without the
rewrite to show the same exception before and after debug translation:

```text
Before: at trace.fail_.fail(fail_.java:7)
        at trace.top_.top(top_.java:9)
After:  at trace.fail_.fail(Crash.ceylon:2)
        at trace.top_.top(Crash.ceylon:5)
```

## Keep the post-javac step optional (nice-to-have)

The ClassFile step after javac (Task 8 line numbers and `SourceFile`, Task 8b
synthetic flags) currently changes only debug metadata. The generated `.java`
files are therefore plain Java that a stock javac in an ordinary Gradle or Maven
build could compile into a working program (a possible future "transpile only"
mode writing to `generated-sources`), losing only Ceylon line numbers and
synthetic flags.

This is not a requirement, but keep it true where it costs nothing. If a change
would make the post-javac step necessary for correctness, such as rewriting
bytecode, adding or removing members, changing flags or attributes the runtime
or Java callers depend on, or emitting anything javac cannot express, do not make
it silently: record it under "Open decisions" in STATUS.md with the alternative
that stays in plain Java source, and ask the user.

If a transpile mode is wanted later, the preferred route is to write the line map
next to the generated sources and apply it with a small javac plugin
(`com.sun.source.util.Plugin`, enabled with `-Xplugin:`), so the build stays an
ordinary javac compile.

## D2: binary and JDK models

Task 6 round 2 supersedes the header-only installation in TransformerJvmCompiler:
ClassFileModelInputs installs the original AbstractModelLoader and LazyPackage/
LazyModule model machinery before checking source declarations. Detached mirrors
use JDK 25 ClassFile data from explicit dependency inputs, the authenticated runtime
snapshot, and the running JDK. AnnotationLoader preserves compiled annotation
constructors. No dependency classes execute. Source and binary siblings share a
package; existing checked language declarations retain their source identity.
SourceDeclarationVisitor registers explicit source owners before binary lookup,
as the legacy loader did; emitted sources replace corresponding earlier binaries
on the local classpath. Ordinary Java JAR module identities/versions come from
their module metadata or automatic-module descriptors, without repository lookup.
The standalone JdkModelProjection below remains as the tested Task 4 prototype.

D2 is closed as an installed-loader infrastructure task: the round 2 corpus has
no remaining D2 first failure. The D2 diagnostic label still exists for an
unavailable checked model, and the retained header-only prototype still rejects
member requests. This does not imply serialization or runtime metamodel support.

The Task 4 prototype, `JdkModelProjection`, owns and closes an isolated stock
javac task. It exposes
public `Elements`/`Types`, with empty source, class, module and processor paths.
Qualified-name lookups project java.base declarations into checked Ceylon models,
registering the module, package, ExternalUnit and Java class/interface kind.
The application imports the projected java.base module so Unit/TypeFactory package
queries use the same headers; CeylonModelLoader delegates Java lookups to it.
The existing checked language graph is preserved.

There is no type allowlist or per-type adapter. Cached headers and type parameters
are registered before recursive bounds/supertypes are traversed. Declared generic
arguments, enclosing types and wildcard site variance are preserved; Java's root
is bridged to Ceylon Object. Tests cover Iterable/Serializable plus ArrayList,
recursive Enum bounds, Map.Entry and Class's wildcard supertype. Optional package
probes for absent synthetic array names return null; explicit unavailable
projection requests fail. Java methods/fields are deliberately unavailable:
member lookups/enumeration throw `UnsupportedOperationException("Fenix: D2 ...")`.
Those restrictions apply to the retained prototype. The installed model loader
supports Java members and explicit dependency modules; serialization, compiler
Getter models and runtime metamodel integration still need further work.

Before codegen, checked language interfaces receive the same binary-companion
presence flag as legacy `AbstractModelLoader.setupCompanionClass`: an absent
authenticated `$impl` owner means no companion field or delegate is emitted.
The source declarations and their Ceylon types retain their identity.
After source declaration preparation, matched runtime methods/getters supply the
legacy binary-loader erasure and untrusted-result flags. Source-compilation
widening flags must not override the ABI of an already compiled language method
(notably scalar element results inside spread references).

All four Task 4 programs compile and run in fresh JVMs with only their classes
and the three pinned runtime JARs: hello world; arithmetic plus string template;
class with constructor/initialized attributes and a method; inclusive range loop.
Task 6 round 3 implements the D3 receiver selection described above;
no D3 first failure remains.

## Explicit source modules

The frontend runs the original ModuleVisitor's two descriptor phases around
package-to-module binding. The longest source module root owns each package;
package descriptors control visibility. Module imports currently resolve against
supplied sources, compiled Ceylon module descriptors in explicit binary inputs,
and the running JDK. Missing inputs produce
`unavailable module: <name>` at the import; no repository lookup is performed.
Legacy JDK 7/8 module aliases map to current module names. User units target JVM
native declarations; the original declaration, refinement and missing-native
visitors select implementations and report missing bodies. Language headers
retain the pinned-runtime authentication performed before codegen.

Task 9's corpus APIs use caller-supplied Java module identities alongside explicit
local classpath roots. Quoted and split Maven imports share one in-memory module
identity. The compiler does not resolve coordinates. Gradle's separate
`corpusInputs` configuration pins the original descriptor versions; run
`:jvm:provisionCorpusInputs` once, then `:jvm:corpus --offline`. These libraries
never enter the normal test or application classpath. The runner scopes them to
each source module's imports and uses `prerequisites.tsv` for the legacy harness's
ordered, separately compiled prerequisite modules. The runner restores omitted
JVM-native module descriptors and their package descriptors only when the imports
are available from those explicit inputs, earlier stages or the running JDK.
Expectations in `cases.tsv` are unchanged.

Incremental stages retain their separate original outputs. Explicit input views
omit older duplicate classfiles when later stages replace them, matching the
legacy harness's incremental module publication (including module descriptors).
Earlier declarations that were not replaced remain available. Successive outputs
of one named module are merged into one cumulative classpath view, including Maven
identity metadata; partial JPMS descriptors are omitted from this replay view.
Supplied API JARs are not combined or filtered by these views.
`source-context.tsv` records companion sources used by package annotations and
the legacy harness's overridden source roots, with their original test locations.

Approved Task 15 follow-up (2026-12-07): module-import annotation carriers use
`ModuleUtil.importAnnotationFieldName` in both compiler and built runtime. Dotted
names without literal dollars retain the historical dot-to-dollar spelling;
punctuation, literal dollars and single-segment names use `$fenix$import$` plus
four hexadecimal digits per original UTF-16 code unit. Escaping literal dollars
also escapes reserved-prefix-shaped identities and prevents collisions with dotted
names. Carrier identities match the published canonical import names, including
artifact and JDK aliases; aliases share the frontend's first ModuleImport annotation
list. `ImportImpl` prefers the encoded name, with historical-name fallback for old
binaries. Dependency metadata is unchanged. The metamodel tests exercise both
class directories and separately compiled libraries. Stock javac alone produces
working carriers; no correctness-dependent classfile processing is needed.

## Stock Java source normalization

Interface superclass slots are internal tree metadata; only the implementing list
is printed as source superinterfaces, as in the legacy Pretty visitor.
Discarded values still evaluate exactly once (including exceptions); discarded
conditionals become branches so void calls remain valid statement expressions.

Private static blank fields written in both initializer success and recovery paths
lose Java `final`; Ceylon immutability and the original publication order remain.

Checked language source declarations receive the legacy boxing preparation before
application passes; scalar value types retain their pinned runtime `@ValueType` meaning.

Ceylon exceptions are unchecked: generated body handlers rethrow the original
throwable via a generic helper, preserving signatures and catch/finally order.
Compiler-only helpers on metadata-bearing owners carry runtime `@Ignore`;
annotation-free owners retain the legacy annotation-suppression policy.

Package declarations, generated binary keys and entry names use the legacy keyword
quoting rules consistently with the transformer's qualified type/member references.

A `super` used as a value denotes the same instance as `this` (legacy Gen/Items);
receiver and constructor positions retain `super` and its nonvirtual dispatch.

## Stock Java generic compatibility

The fork did **not** erase these cases in the transformers. Legacy
`langtools/.../comp/Check.java:1278` skips `not.within.bounds` and lines 2639–2643
skip conflicting inherited arguments for Ceylon. Stock javac cannot accept the
same generic signatures against the unchanged 1.3.4 runtime.

`JavaGenericLowering` projects explicit binary inputs and the authenticated
runtime snapshot through stock javac's public `Elements`/`Types` API. A nominal
application whose concrete or projected wildcard argument violates a substituted,
capture-converted upper bound is emitted raw. A type-parameter bound whose
nominal ancestry contains incompatible instantiations of the same interface is
also emitted raw. These are structural checks on types, with no declaration-name
or program-shape exceptions. Unresolved source types are left to ordinary codegen
and javac diagnostics.

If a method bound needs erasure, its entire Java signature becomes the erased
subsignature (JLS 8.4.2), so it still overrides an unchanged generic binary method.
Body type-variable uses take their erased bounds. Checked Ceylon types, metadata,
reified descriptors and runtime casts retain the language contract. Ordinary
nonconflicting parameterized signatures remain parameterized. This normalization
runs before LetExpr extraction so generated helpers use the same Java types.

The legacy `EXPR_WIDEN_PRIM` operand conversion also emits explicit `long`/`double`
casts when the checked Ceylon scalar has no narrower underlying type. This keeps
Java int-returning native methods (such as `hashCode`) at Ceylon Integer arithmetic
width before multiplication and other operators; small/coerced Java targets keep
their existing conversion rules.

Named-argument LetExprs can be built after `CallBuilder.build`. Its ordinary call
nodes now preserve checked result syntax too; normal-call primitive results come
from the checked invocation node/declaration, since `Invocation.unboxed` is only
populated for explicit boxing paths. Helper extraction consumes these hints.

Reference casts pass through `java.lang.Object` before the intended target cast.
The fork's `Types.isConvertible` (lines 298–303) admitted erased nominal
conversions; Java's disjoint generic-instantiation checks can otherwise reject a
valid checked conversion (for example Sequential<Integer> to Empty). The
intermediate Object cast preserves evaluation order, object identity, and the
original runtime target check. Primitive casts keep their numeric conversion.

Declaration-level union erasure remains part of the call result syntax: a Ceylon
instantiation may narrow `Absent|Value` to Integer while the Java method still
returns Object. Helper extraction retains Object until the caller's existing
Ceylon erasure cast/unboxing. The original Bug973 guards this boundary.

Stock-source boundary fixes preserve qualified outer `this` without type
arguments; type-only cases of expression selectors need no narrowing binding.
A self-captured local object's cell precedes its class declaration with an Object
carrier and checked reads; allocation follows the class declaration. Constructor
argument helpers are static, and nested while loops restore their own continue
target inside optimized range loops. Primitive anonymous-class captures exceeding
the classfile constructor limit are grouped into immutable arrays. Oversized
String constants are assembled from modified-UTF-8-sized chunks. Invalid Ceylon
literals return located codegen diagnostics rather than internal exceptions.

## Corpus runtime profiling (2026-12-07)

Task 19 is outside this work. The baseline uses fresh checked language graphs and
ASTs for every compilation stage, eight workers, 768 MiB worker heaps and a
64-case worker lifetime. On this 16-core/32-thread Ryzen 5950X (Temurin
25.0.4.1), the fresh full profile passed **1,865/2,050**, with **1,835 compiled /
236 run**: runner **646.274 s**, command **729 s**, including runtime/SDK rebuilds.
The preceding Task 18 acceptance measured 861.371 s runner / 936.298 s command;
use the fresh measurement for the optimization comparison, not that older wall time.

The representative selection takes the first, middle and last case of each
folder (37 distinct cases; compile, expected-error, execution and staged cases).
It measured 35.110 s runner, 33/37 passes, with 34 compiled / 8 run. These are
unchanged manifest expectations; the four failures remain failures.

The opt-in JFR `CompilerPhase` events now cover dependency/runtime input loading,
backend preparation, transformation, Java normalization/emission, javac,
classfile postprocessing and staging/publication I/O. `case.execute` encloses
normal case work and `runtime.process` includes runtime JVM startup/waiting.
Nanosecond totals are saved per case in `timings.tsv`; recordings remain beside
them. `worker-overhead-ms.txt` measures dispatch, startup after spawn and polling
outside `execute`; the very short ProcessBuilder spawn call is outside that timer.
The result duration additionally includes JFR start/stop, report I/O and cleanup.
These are wall durations summed across concurrent workers, not CPU seconds.

| Non-overlapping phase | Full summed seconds | % of case.execute |
| --- | ---: | ---: |
| Language bootstrap/check | 2,659.510 | 53.31 |
| User frontend (frontend.total minus bootstrap.total) | 147.485 | 2.96 |
| Backend preparation | 423.528 | 8.49 |
| Ceylon-to-Java tree transformation | 23.309 | 0.47 |
| Java normalization/printing/model projection | 249.230 | 5.00 |
| javac (also Java fixtures) | 323.162 | 6.48 |
| Dependency preparation | 244.694 | 4.90 |
| Language JAR read/authentication/inflation | 208.875 | 4.19 |
| Classfile debug/synthetic postprocessing | 3.062 | 0.06 |
| Runtime processes | 133.211 | 2.67 |
| Source staging and publication | 22.186 | 0.44 |
| Other (including dependency rechecks, harness input/output and cleanup) | 550.654 | 11.04 |
| Total case.execute | 4,988.906 | 100 |

Additional, nested bootstrap costs: analysis 2,414.973 s, parsing 113.163 s,
resource reading/authentication 82.985 s. The representative language share is
51.85%; the earlier approximately 74% measurement was not reproduced in this
fresh baseline. Summed JFR/report/cleanup overhead is 90.120 s, and dispatch /
startup-after-spawn / polling adds 54.128 s. Low-level OS file/cache/antivirus time
is not separately inferred from these wall timers.

Direct sharing remains unsafe: `prepareCodegen()` sets companion flags;
`prepareLanguageBoxing()` and `prepareLanguageAbi()` mutate boxing, erasure,
untrusted-result and annotation state. Language packages also acquire binary
owners, and source models/Types/Units have mutable lazy caches. A safe copy must
include these identities and AST-backed verified capabilities, not just Module
or its packages. No checked graph, AST, javac task or file manager is reused by
this work. JDK module/package/export facts are already immutable process caches;
dependency validation still repeatedly constructs their package-name union.

Reproduce the phase profile using `:jvm:corpus --offline -Pcorpus.profile=true`;
add `-Pcorpus.cpuProfile=true` for 10 ms JFR execution samples. Select cases with
`-Pcorpus.selection=<file>` and use a separate `-Pcorpus.output=<directory>` for
each run (these paths are relative to the jvm project). Worker JVM arguments,
worker count and recycle limit are independently configurable with
`corpus.workerJvmArgs`, `corpus.workers` and `corpus.workerCases`. A blank
workerJvmArgs value selects stock JVM defaults. `corpus.shuffle=<long seed>`
reorders cases before dispatch. `run.properties` records settings for new runs.

`:jvm:compareCorpus --offline -Pcorpus.before=<directory>
-Pcorpus.after=<directory> -Pcorpus.comparison=<report>` compares complete manifest
ID sets, each compiled/ran/passed outcome and first cause, and SHA-256 of every
observer-retained generated Java file at its relative stage/owner path, including
JPMS descriptors retained before success publication or failure cleanup. It fails
on any difference and writes the Java inventory next to the report. Comparison
paths are relative to the repository root. Timing, JFR and staging paths do not
participate in equality. Evidence is under `build/corpus-runtime`.

Worker experiments (runner seconds, phase profiling enabled; the 37-case reruns
also collect execution samples):

| Worker JVM / pool | 37 cases | 240 cases |
| --- | ---: | ---: |
| Stock ergonomics / 8 | 34.379 | not rerun |
| ActiveProcessorCount=2, G1 / 8 | 23.797 | 80.195 |
| ActiveProcessorCount=2, Serial / 8 | 23.418 | not rerun |
| ActiveProcessorCount=2, Parallel / 8 | 22.355 | 77.570 |
| ActiveProcessorCount=2, Serial / 12 | 25.021 | not rerun |
| ActiveProcessorCount=2, Serial / 16 | 29.288 | not rerun |
| ActiveProcessorCount=2, Parallel / 12 | not rerun | 81.366 |
| ActiveProcessorCount=2, Parallel / 16 | not rerun | 82.977 |

The 240-case selection combines every tenth manifest entry with the 37-case
selection, allowing each worker to warm across more cases. Eight workers with a
reported processor count of two and Parallel GC are the selected full-run
configuration. Stock workers selected **15 JIT compiler threads / 23 parallel GC
threads each**; a two-processor JVM selects two of each. The processor setting
controls JVM ergonomics, not OS affinity. During these JVM-setting trials, the
pool, heap limit and 64-case recycle limit remained as before. No javac/file-manager reuse or semantic-model cache was
adopted. This optimization is confined to the full corpus task; normal test,
CLI, language and SDK compiler JVM settings retain their existing behavior.

Full JVM-setting proof with the original 64-case limit: **554.972 s runner /
589.545 s command**, versus the fresh baseline's 646.274 / approximately 729 s.
All 1,865 passes, 1,835 compiled cases and 236 executions are retained. The
comparison reports **zero differences** in all 2,050 outcomes/first causes and
6,470 owner Java files (`optimized-isolation.txt`). Language bootstrap remains the
largest phase, 2,330.160 / 4,287.318 summed execute seconds (**54.35%**).

The separate worker-lifetime optimization raises the full task's bound from
**64 to 512 cases**. Each stage still calls the same fresh language loader and
creates its own checked graph, ASTs, transformer context and javac sessions.
Only process lifetime changes, amortizing JIT warm-up and immutable JDK inventory
initialization; the worker heap stays bounded at 768 MiB. The normal test smoke
worker retains its existing 64-case policy and stock JVM settings.

With phase profiling still enabled, the 512-case run measured **468.440 s runner /
477.908 s command**, versus 554.972 s runner with the 64-case limit (**15.59%**
additional reduction; **27.52%** below the fresh stock baseline). All 2,050
outcomes/first causes and 6,470 owner Java files are identical to the
64-case run (`warm-isolation.txt`). Language checking remains **1,985.048 /
3,636.580 summed execute seconds (54.59%)**. Its fresh rechecking is the largest
remaining cost. Runtime reduction is approved, with no second round for now. If
the full corpus exceeds roughly 12 minutes again, checked language-model reuse
is the next option to investigate, with the same full outcome/source equality
proofs and shuffled-order validation. Semantic-model sharing has not been
adopted. Complete equality runs additionally retain `module-info.java`, including
failed javac stages; their results below supersede the owner-only comparisons.

### Complete isolation and acceptance evidence

All three descriptor-aware ordered runs retain **6,470 owner sources + 1,236
JPMS descriptors = 7,706 Java files**, including descriptors from failed javac
stages. The complete comparison checks all **2,050** outcome/first-cause vectors
and every source byte by SHA-256. The JVM-setting comparison, worker-lifetime
comparison and final shuffled comparison each report **zero differences**.

| Complete run | Runner | Command wall | Profile | Worker policy |
| --- | ---: | ---: | --- | --- |
| Stock baseline | 628.358 s | 693.109 s | on | 8 workers, stock GC/JIT, 64 cases |
| JVM parallelism | 551.539 s | 561.041 s | on | 8 workers, CPU count 2 / Parallel GC, 64 cases |
| Longer lifetime | 470.159 s | 479.416 s | on | same JVM settings, 512 cases |
| Final shuffle | 505.048 s | 506.089 s | off | same 512-case policy, seed 20261207 |

The same-profile runner reductions are **12.23%**, then **14.76%**, or **25.18%**
combined. Command times include prerequisites (the new baseline rebuilt SDK
inputs); the runner is the controlled comparison. The final normal command is
**8m26.089s**, below the ten-minute target. Case-order/host variation means the
shuffled, unprofiled run need not be faster than the ordered profiled run.

The complete stock profile assigns **53.23%** to language checking, **8.34%** to
backend preparation, **6.43%** to javac, and **0.06%** to classfile processing.
After both changes, language checking is still **2,000.956 / 3,651.029 summed
execute seconds (54.81%)**, the largest remaining cost. Runtime JAR input work
is 178.956 s; dependency preparation 162.036 s; javac 229.513 s; preparation
297.083 s; Java normalization/printing/projection 154.456 s. Full nested phase
tables and per-case nanosecond timings are in the build reports.

All requested acceptance tasks passed sequentially, offline. The before column
is the recorded Task 18 acceptance, not a simultaneous benchmark. JVM settings
outside the full corpus task were unchanged; other-suite time differences are
not attributed to this optimization.

| Check | Task 18 wall | Current wall | Result |
| --- | ---: | ---: | --- |
| test | 560.488 s | 513.681 s | 864, zero failures/errors/skips |
| corpus | 936.298 s | 506.089 s | 1,865/2,050; 1,835 compiled / 236 ran; all 1,865 locks retained |
| CLI programs | 372.633 s | 301.640 s | 125/125 |
| language suite | 130.285 s | 76.035 s | 4,593 assertions / 0 failures; 118 metamodel tests; 19 Java tests; all eight groups pass |
| SDK forced builds | 75.015 s | 62.051 s | 7/7 |
| SDK collection | 27.919 s | 21.786 s | 364/364 independently on classpath and module path |

After descriptor capture was extended, the affected `test` task passed again in
**475.471 s**, rerunning all **541 JVM tests** and reusing the green **181 frontend /
142 CLI** results. The final shuffled corpus and its complete equality check
followed sequentially. There were no remaining failed verification commands.

Reports under `build/corpus-runtime`: `proof-{baseline,jvm,warm}/summary.md`,
`proof-{jvm,warm}-isolation.txt`, `proof-shuffle-isolation.txt` and their complete
Java SHA-256 inventories; `complete-proof-timings.tsv`, `final-timings.tsv`,
`complete-{test,corpus}.log`, and `final-{cli-programs,language-suite,sdk,sdk-collection}.log`.
The earlier phase samples and JFR execution-sample analysis remain beside them.
Task 19 had not started at the close of these profiling runs.
