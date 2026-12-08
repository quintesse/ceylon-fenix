# Building the language runtime

The runtime is built from copied sources without historical binaries, forked
javac, repositories or sibling checkouts. Original packages/licenses remain;
provenance and individual native edits are in [IMPORTS.md](../../IMPORTS.md).

## Inputs and build

:jvm:languageJar checks all 230 original Ceylon files under language/src.
The original 25 native swaps select 205 Ceylon files for emission. The 163 native
Java inputs under language/runtime include eight tracked primitive-array
wrappers; no external template generation is needed. The swap manifest lives
with the language sources.

The language Gradle subproject owns these inputs. It exports the 200-file
bootstrap selection from bootstrap-sources.txt plus eight supplemental sources
to typechecker resources, keeping all 209 historical resource paths and bytes.
Its test export supplies the same canonical Ceylon/native inputs to frontend,
JVM and CLI tests; native hashes include the approved Float.min adaptation. No checked-in bootstrap or
test copies remain. The compiler stays in :jvm to avoid a dependency cycle.

Bootstrap binds the full checked language module, including impl/serialization,
and all selected native Java packages. Native models come from public javac
Elements/Types before dependent Ceylon bodies are checked. Source declarations
supply bootstrap owners instead of the consumer path's built-language binary.
The genuine source graph and Nothing/singleton identities are retained.

Preparation keeps legacy pass order and compact bootstrap annotations through an
invocation-local Context shared by all transformers. Generated and native Java
compile together in one fresh stock javac invocation: UTF-8, release 25, debug
information and no processors. Native Java keeps its debug tables. Publication
writes an ordinary JAR with an internal SHA-256 entry inventory, checked by
consumers.

:jvm:runtime stages language, common and model in jvm/build/runtime/lib.
Common uses model/src/common; one model/src/main compilation feeds compiler and
runtime model artifacts. The three runtime JARs have disjoint packages and Java
module descriptors. Assemble, distribution and consumer suites build them.

## Metadata-first erasure

Stock Java cannot express every hierarchy accepted by the legacy fork.
Generated signatures follow the structural rules in
[transformer-backend.md](transformer-backend.md#stock-java-normalization-and-generics).
Native edits must be minimal and preserve the language API/source models.

Ceylon annotations take precedence when present, but @Ceylon alone does not
disable Java-signature fallbacks. Compiler and reflection loaders use generic
interfaces when SatisfiedTypes is absent, the Java superclass when
Class.extendsType is absent/empty, and member types when TypeInfo is absent.
Java bounds also contribute hasNonErasedBounds even with type metadata.

Before erasing a fallback signature, obtain the exact resolved Ceylon payload
from an unmodified build, add missing metadata, and compare complete models.
Never synthesize metadata from UnknownType or substitute an ABI waiver for
model equivalence. Preserve ancestry, bounds, existing annotations and bodies
unless a separately approved change requires it.
ClassInitializerConstructor.getType is the native instance: a raw ClassModel
return preserves its original loaded type with explicit TypeInfo.

Java-visible erasures include redundant Ranged parents and bottom-type returns;
the Ranged self-bound uses a variance projection. Javac bridge generation,
nestmate access, anonymous flags and local names may also vary between builds.
None excuses unexplained Ceylon model or public calling-convention changes.

## Metadata and runtime adaptations

Bootstrap anonymous function declaration annotations live on named local
Callable subclasses with original constructor arguments/allocation sites.
This mode is bootstrap-only; ordinary callable names retain LocalDeclarations
compatibility. Local helper declarations stay in lexical scope.

A local getter cannot refer forward to its setter class in Java annotations.
The setter retains its getter class literal. RuntimeModelLoader matches exact
getter classes in the actual Java nest to recover the inverse link, without
binary-name inference or post-javac repair.

Import annotation carriers use the shared injective ModuleUtil encoding.
Historical dotted names remain where unambiguous. Punctuation, literal dollars
and reserved-prefix-shaped identities use fixed-width UTF-16 hex encoding.
Published canonical identities select carriers. Runtime lookup prefers the new
encoding and falls back to historical fields.

Primitive-array wrappers use javax.annotation.processing.Generated.
The approved Float.min Iterable correction uses Math.min, including negative
zero. Original Ceylon sources and the Ceylon-facing API remain preserved.
JDK inventories and local graph registration follow
[dependencies.md](dependencies.md).

## Comparing language builds

Non-shipped JarAbi and ModelAbi tools accept two explicit local JARs.
JarAbi inventories Java classes, public/protected members, descriptors,
signatures, flags and Ceylon annotations through the JDK ClassFile API without
classloading. Its raw differences are diagnostics, not automatic waivers.

ModelAbi loads each archive independently through ClassFile mirrors and the real
model loader, without checked language-source models or borrowing owners from
the other archive. It traverses declarations and actual loader caches, including
local model scopes. Physical descriptors and archive order do not identify
Ceylon declarations.

Inventories cover types, ancestry, getters/setters, overloads, functional
parameters, type-parameter variance/bounds/defaults and hasNonErasedBounds.
Coverage distinguishes loaded models from ignored helpers/descriptors.
Unknown properties stay explicit in separate reports. Unexpected traversal
failures exit 2, differences exit 1, equivalence exits 0.

Commands/report locations are in [development.md](../development.md).
The language suite verifies original inputs and runs supported groups against
the source-built runtime plus original Java tests. Selected SDK builds and
collection's unchanged tests provide independent consumer coverage.
Remaining corpus/SDK scope and the unavailable wrapping-test prerequisite are
tracked in [STATUS.md](../../STATUS.md).