# First JVM language-library batch

M40 and M41 closed on 2026-11-19 after independent round-1 approval of each
milestone. The user authorized the batch and its local commits. Baseline is closed M39 at
`f271fa69cf9afeb52ab2f6d7f5eb47fe94900ef5`.

## Batch outcome

Build a separately usable JDK 25 JAR from the original Ceylon declaration of
`Finished` and a complete original native Java implementation of `className`.
Run a separately compiled Ceylon consumer that uses this JAR for both the
native call and the same sentinel used to terminate iteration. This is a
bounded language-library slice. The long-term target remains a complete
independent source build of the original library and its resources, with the
original Ceylon-facing API and behavior.

## Why this slice

M39 can execute selected source bodies and stage native numerical excerpts
inside an application compile. The application compiler emits a private
`Program` and publishes application outputs. Application typechecking reserves
`ceylon.language` and rejects user native declarations. A separate library
artifact therefore exercises compiler ownership, source selection, native
linkage, local artifact consumption and runtime identity together.

Nonempty streams could extend useful source-level behavior. Materialization
through the original `Iterable.sequence()` also requires `Array`,
`ArraySequence`, an empty tuple and an assertion over the absence parameter.
That route exposes a larger collection dependency closure and leaves separate
library ownership untested. The native `Boolean` route brings native singleton,
descriptor and exception dependencies. `className_.java` has a smaller
static closure and makes the generated object's JVM ownership observable.

A planning probe used the already staged JDK 25 CLI with
`shared void run() { print(className(null)); }` in a temporary source file.
Compilation exited 1 with a located `Unsupported JVM scalar type: Anything`
diagnostic and produced no application directory. The staged compiler was
used as found. The probe did not rebuild it or rerun M39's suite. M39's
recorded result was 384 fresh tests in 520.8596117 seconds. The M35
clean run took 576.2206576 seconds, leaving about 24 seconds against the
600-second limit for that historical run. Neither result measures the
proposed changes.

Two more staged CLI probes exited 1 without publishing output. A listed
`{Integer+}` stream reached `Executable Iterable requires Absent=Null`.
Calling `sequence()` on a listed `{Integer*}` stream reached
`Unsupported JVM scalar type: [Integer+]`.

In a separate probe with explicit isolated class, source and module paths
and annotation processing disabled, JDK 25 javac compiled the four original
metadata sources (`Ceylon`, `Method`, `Name`, `TypeInfo`). Compiling the
complete original `className_.java` then failed only on the missing
`SharedAnnotation$annotation$` and `NativeAnnotation$annotation$` types.
The production annotation projection and mixed slice still need execution
evidence.

## M40 — Build and run the mixed-source library slice

### Checkpoint: emit the reusable Finished classes

- Reuse the current verified original `Finished.ceylon` unit and checked
  getter body. Add a trusted library build path with explicit pinned inputs
  and generate stable class ownership for `ceylon.language.Finished` and its
  singleton. Keep the normal application package and native checks.
- A separately compiled Java consumer calls the generated singleton getter
  twice, observes the same instance in one class loader, and prints
  `finished` through the generated implementation of the original getter.
  Test that two consumers sharing the same defining loader see the same
  sentinel. Verify the expected classes and source provenance in the JAR.
- Check that invalid or mismatched trusted inputs fail before publication.
  Existing applications must still execute with the current embedded
  sentinel when built without the new library input.

Start with `VerifiedFinishedUnit`, `CeylonTypechecker`, `ScalarLowering`,
`JavaEmitter` and `CeylonJvmCompiler`. Reuse real checking, lowering, javac
and output publication where compatible with distinct application and
library entry points.

### Acceptance: co-build the original native className with generated code

- Compile the full pinned `className_.java` with the generated `Finished`
  classes and actual dependencies. Verify the original `className.ceylon`
  native declaration and its binding. Check the four upstream Java metadata
  types and the two annotation projections required by this native source.
  Derive those projections from the real checked declarations. Verify their
  signatures, retention and metadata requirements before locking the
  manifest. Record the omitted annotation and metamodel capabilities.
- In a separate JVM, a Java consumer passes the generated singleton and Java
  null to the original native method. It must receive
  `ceylon.language.finished_` and `ceylon.language.null_`, respectively.
  Verify the native file byte-for-byte and report the JVM names and signatures
  that this slice relies on.
- Verify that a missing required input or mismatched native binding fails
  before publication. Use explicit Java inputs and JDK 25 javac, with
  provenance and license records for imported sources.

Start with the staged javac inputs in `CeylonJvmCompiler` and the pinned-source
verification pattern in `NativeNumbers`. Check the original annotation and
native sources against upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`.

## M41 — Consume the library through the public compiler

- Give the existing CLI an explicit local library-slice input. Resolve only
  the admitted library bindings and reject mismatched or conflicting inputs
  before publishing. Compile and run a Ceylon program that prints the native
  names for `finished` and null, and prints the original `finished.string`.
  Put the linked sentinel through stream exhaustion as well, checking
  identity and keeping null as data.
- Run a class-directory and packaged program in separate JDK 25 processes
  with the library supplied explicitly. Check that consumers use the
  separately built owners, including on the iteration path, by inspecting
  artifacts and by exercising sentinel identity. Use an explicit Java
  classpath and entry class for the packaged run. For an in-process
  identity check across two Fenix applications, put each generated
  `Program` in its own child loader and share the library's parent loader.
  Exercise the existing CLI behavior with the library input omitted.
- Check missing or incompatible library inputs and unsupported representations
  with located diagnostics where tied to a source call, nonzero status and no
  new output. For example, `className(0)` must remain outside the executable
  subset until it can return `ceylon.language.Integer` as required by the
  original contract.

Start with `CompileCommand`, `JavaDependencyInputs`, `JvmCompileOptions`,
the checked library binding, and the emitted Finished construction and
comparison paths. Keep the input local and explicit. The runtime contract for
this slice is limited to the owners, signatures and identity needed by the
examples. General native dispatch, complete metadata or metamodel, collections,
and full standalone library compilation remain later work.

## Validation and checkpoint

For each milestone, run affected cases in the existing JVM, typechecker and
CLI suites. Freeze the candidate, then run the one applicable timed offline
completion command from the development guide. Preserve the under-600-second
limit. Use a single fresh full suite, with clean regeneration where build or
distribution changes require it. Keep separate-JVM linkage and packaging checks
small and reuse existing test infrastructure. Record approvals and evidence in
the existing history records.

Verify final build and consumer execution from a relocated workspace or
distribution with explicit inputs and no sibling checkout. The library build
uses the staged compiler and pinned library sources. Consumer compilation
and execution use the resulting library JAR and JDK 25, with the compiler
supplied for compilation. Review the selected body, native provenance, artifact contents,
failure behavior and any measured cost before closing each milestone.

The batch ends after the independently reviewed M41 commit, or earlier if
trusted compilation, annotation projection or library linkage requires work
outside this scope. Reassess whether the next batch should expand the native
closure, address general library binding, or return to sequence prerequisites.
Use measured dependencies, review findings, and validation cost at that
checkpoint.

Approval covers the two bounded milestones, acceptance of their in-scope
specs after investigation, and local commits following independent review and
verified closure. It authorizes the limited JVM naming and binding needed by
this slice. Broader architecture or contract changes require a separate
decision.

## Closure and reflection checkpoint

M40 delivered the standalone mixed-source slice and its separate Java
consumer. Its clean check passed 387 fresh tests in 599.411425 seconds.
M41 linked the reviewed JAR from the public Ceylon compiler, preserved one
sentinel across two application class loaders, and kept null as data.
Its offline suite passed 388 fresh tests in 496.6562928 seconds. The two
timings use different commands. The M40 clean check came within one second
of the 600-second ceiling.
[M40 closure](../docs/history/milestone-40-mixed-language-library.md#2026-11-19-milestone-closure) ·
[M41 closure](../docs/history/milestone-41-linked-language-library.md#2026-11-19-milestone-closure)

The proposed next decision is whether to extend the slice to one more native
representation. Investigate what the actual boxed `ceylon.language.Integer`
would require to make original `className(0)` return
`ceylon.language.Integer` while preserving ordinary primitive arithmetic.
The current Integer artifact only provides static primitive operations.
Compare that dependency closure and validation cost with a bounded nonempty
stream prerequisite. Full `Iterable.sequence()` also needs Array, ArraySequence
and an empty tuple. General library linking carries a broader class ownership
and metadata contract, so defer it until a second slice exposes a concrete
binding requirement. This checkpoint proposes investigation for the next
decision. M40 and M41 exhaust the approved batch scope.
