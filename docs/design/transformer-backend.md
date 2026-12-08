# JVM transformer backend

Fenix ports the legacy compiler-java code generator to readable Java and
in-process stock javac. It preserves the historical 1.3.4 JVM calling convention
on JDK 25. Applications, libraries, the command and language bootstrap share it.

## Pipeline

CeylonJvmCompiler checks explicit sources, registers source declarations with
the model loader, and runs preparation visitors in legacy CeylonEnter order.
Batch barriers between capture, annotations, boxing, native selection, definite
assignment and interface preparation matter. Visitor exceptions and diagnostics
prevent publication of recovery stubs as programs.

The ported transformers retain original packages and declaration rules. They
build Fenix-owned syntax trees in org.eclipse.ceylon.fenix.javatree: TreeMaker,
lists, names and flags, without emulating javac attribution. Port existing
transformer logic when extending support; do not key lowerings on library names
or program shapes. Tree copies preserve source positions and checked result hints.

Normalization precedes printing, with one Java file per top-level owner.
IsolatedJavac compiles generated and handwritten Java together, without processors
or ambient dependencies. Named modules compile once each in dependency order.
OutputPublication exposes classes/JARs after success and input revalidation.

## Models and explicit dependencies

ClassFileModelInputs connects the legacy AbstractModelLoader/LazyPackage
machinery to detached JDK ClassFile mirrors. Dependency classes never execute.
Checked language/source declarations keep their identities; registered source
owners take precedence over earlier binary owners. Consumer compilation reads
annotation constructors, erasure flags and companion presence from the actual
source-built language archive.

JDK declarations use this full model-loading path too. The retired header-only
JdkModelProjection had no production constructor/Context registration; only its
three isolated tests instantiated it. Removing it and its optional loader branch
leaves no alternate header model. The sequential test, corpus, CLI, language and
SDK checks verify the supported consumer paths without that fallback.

Handwritten Java models come from public javac Elements/Types before Ceylon
checking. Unresolved Java types naming checked Ceylon declarations resolve to
those source models; other errors remain diagnostics. Mutual Java/Ceylon
references require no intermediate classfile publication.

Compile-time JDK packages/exports come from javac's target-platform model;
runtime inventories come from system/boot-layer descriptors. Only pre-9 aliases
are fixed. Artifact identities, visibility, Maven/JPMS output and registration
follow [dependencies.md](dependencies.md). The build reads no sibling checkout.

## LetExpr lowering

Java has no expression containing arbitrary statements. LetExprLowering hoists
definitions only along the first evaluated expression of an enclosing statement,
including parentheses, casts and left operands. Branches, later operands, call
arguments, field initializers and repeated loop tests retain their evaluation
site through private helpers.

Helpers receive referenced locals explicitly, retain method type parameters,
throws declarations and instance access, and use checked Java result syntax.
Helper-written bindings share single-element array cells throughout their scope;
read-only captures remain arguments. Generic cells allocate an erased component
with a checked cast. Each evaluation gets independent syntax and fresh
compiler-only bindings. Observable metadata-bearing local names are preserved.

Helpers using method-local types stay in declaration-only local helper classes.
Declarations remain in lexical scope; allocations and effects remain at the
original expression. This avoids lambda capture-finality restrictions and
preserves writes before exceptions, shadowing, short circuiting and loop order.
Missing helper type information produces an explicit diagnostic.

## Stock Java normalization and generics

The legacy fork relaxed bounds, conflicting inherited instantiations and erased
conversions. JavaGenericLowering replaces these concessions structurally, using
public Elements/Types and checked local nominal ancestry.

- Emit a nominal application raw when concrete/projected wildcard arguments
  violate substituted capture-converted upper bounds. Erase a type-parameter
  bound whose ancestry contains incompatible instantiations of one interface.
- When a method bound needs erasure, erase its entire Java signature to an
  overriding subsignature (JLS 8.4.2); body variables use erased bounds.
  Preserve nonconflicting parameterized signatures.
- Keep Ceylon types, metadata, reified descriptors and runtime casts intact.
  Normalize before helper extraction so helpers use the same Java types.
- Retain declaration-level erased call results until the existing caller cast
  and unboxing. Use an intermediate Object cast for checked nominal conversions
  rejected only by Java's disjoint generic-instantiation rules.
- Select generic invocation receivers from declaration/reference ownership:
  this, outer-this, companion, wrapper or static owner. The printer never guesses
  ownership from a method name.

Explicit long/double operand casts preserve Ceylon arithmetic width. Discarded
values evaluate once; discarded conditionals become branches. Throwable helpers
rethrow the original instance while preserving signatures and catch/finally order.
Naming consistently applies legacy keyword quoting. Oversized constants and
captures are split/grouped within JVM limits.

Bootstrap minimally erases Java-inexpressible inherited signatures: redundant
Ranged parents, bottom-type refinement returns and a native ClassModel getter.
The Ranged self-bound uses a legal variance projection. These preserve Ceylon
models; [language-bootstrap.md](language-bootstrap.md) defines metadata-first
erasure and model-level equivalence.

## Keep the post-javac step optional

JavaPrinter maps Java lines to Ceylon lines from retained positions, including
nested/local/anonymous owners and extracted helpers. CeylonDebugInfo uses the
JDK ClassFile API to translate SourceFile and line tables. Explicit native and
handwritten Java retain Java debug tables. Compiler-only plumbing receives
synthetic flags; declarations and reflection-visible members keep required flags.

Generated Java must continue to produce working programs with stock javac alone,
losing only Ceylon debug locations and optional synthetic markers. A change that
makes post-javac processing necessary for correctness needs a user decision:
record the need and the plain-Java alternative under Open decisions in STATUS.
Do not silently rewrite bytecode, members or runtime-dependent attributes.
A future transpile mode could emit line maps for a public javac plugin.

## Runtime, validation and limits

Generated mains store process arguments with Util.storeArgs and invoke the entry.
Applications need their classes, explicit dependencies and source-built language,
common and model JARs. Lazy local graph discovery or host registration supplies
the metamodel, as specified by the dependency design.

The imported [corpus](../../jvm/src/test/resources/legacy-corpus/README.md)
measures compile, diagnostic and original runtime outcomes. Reference .src files
contain fork-only syntax and are inspected rather than compared verbatim.
Must-pass cases may never regress. The CLI manifest is an independent behavior
suite; language and SDK sources exercise real consumers. Current counts belong
in [STATUS.md](../../STATUS.md), commands in [development.md](../development.md).

Every compilation owns fresh checked language graphs, ASTs and javac sessions.
Preparation mutates companions, boxing, erasure and lazy caches. Model sharing
needs a separate isolation design, complete outcome/generated-source equality
(including module descriptors), and shuffled-order validation. Worker processes
may be reused; semantic models are not shared.

Known limits include remaining corpus failures, first-class generic function/
type-constructor values rejected by the inherited JVM frontend, and runtime
discovery restricted to the boot layer with one version per module.