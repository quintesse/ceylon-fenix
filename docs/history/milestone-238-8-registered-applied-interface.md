# M238.8 registered applied interface and Generic

## 2026-11-28 implementation

Base `111c142e643477cbc86822b708e8ca314834237b`.
[Specification](../../specs/r4-registered-applied-interface.md)

The registered model installs the checked Iterator interface and its
covariant Element parameter, and the anonymous class of the original
emptyIterator value. The object recipe authenticates its separate
physical JVM owner and its semantic `Iterator<Nothing>` satisfied type.
The predecessor nominal class and initializer records keep their shape.
The interface and anonymous-object recipes use their own artifact record.

The ordinary type literal passes the registered semantic Type to the
original InterfaceImpl. The native descriptor fallback takes the actual
emptyIterator class through the registered semantic anonymous class.
The specialized reverse owner lookup recovers the Iterator application
and its recursive Nothing descriptor. The real semantic operations
supply the subtype, exact and algebra results. Each installed graph
owns its declaration wrappers, lock and type argument keys.

The source builder uses the checked faces and covariant JVM methods for
Declared, Model, ClassOrInterface, InterfaceModel, Interface and
InterfaceDeclaration. It compiles the complete pinned InterfaceImpl,
projects the original parent and declaration spans, and records omitted
member operations individually. The native maps publish together under
the graph lock. The native list helpers consume their live checked Items
and retain the same Type and variance Tuple objects. Tuple delegates
ordered nullable structural equality and the rolling hash to List.
[Native source inputs](../../IMPORTS.md#m2388-registered-applied-interface-and-generic)

The ordinary lowering binds emptyIterator to the registered native
getter for application and separate-library inputs. The checked bootstrap
Empty body retains its private stream carrier. This boundary matters
when an existing application brings the private sequence candidate
into the same compilation.

The syntax preflight admits the literal form only when the already verified
runtime provides the applied-interface profile. Checked lowering resolves
the exact Iterator declaration. Earlier profiles keep the original
pre-semantic syntax refusal.

## 2026-11-28 focused validation

The final focused run passed in 1m33s. It exercised the existing
registered linkage and selected String cases, the JVM singleton
syntax refusals, and whole-batch preflight rejection before semantics.

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.unsupportedSingletonShapesAndObjectOperationsFailBeforeEmission' --tests '*JvmCompilerTest.originalSyntaxRejectionCollectsWholeBatchWithoutSemantics' :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --offline --no-build-cache --console=plain --max-workers=4
~~~

The registered case runs ordinary and independently compiled Ceylon
and a typed Java observer under strict verification. It checks both
registration forms, exact covariant getter invocations, both argument
maps and lists, structural wrapper and nullable Tuple equality,
Type relation and algebra results, the canonical exhausted iterator
result, negative Character membership, and loader-local identity.
It retains the earlier 46-line mixed and 53-line typed outputs and
the registration snapshot and tamper checks. The model observer
also verifies the two added source units by identity.

## 2026-11-28 clean validation and runtime growth

Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks ran
freshly. The timed wrapper exited 0 in 632.6773133 seconds, with CLI
last. All 694 previous IDs passed, with 99 CLI, 421 JVM and 174
typechecker cases and no failures, errors or skips. The batch override
covers the 2.6773133 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The before and after manifests contain 1,141 inputs and match SHA-256
`083ffc326686aba8f117e68a9c07f6b151fc3cac5698a8b6e73bc3200f255663`.
See `build/m238-8/completion` for the command, wrapper, task timeline,
source digests and XML reports. Compared with M236.11 round two, wrapper
time rose 0.436060 seconds. The registered case changed from 75.773 to
75.745 seconds and the selected linkage case from 26.111 to 25.948.
Unchanged case groups had median deltas of +0.012 seconds for CLI,
-0.0095 for JVM and -0.001 for typechecker. No immediate screen fired.

Against the M229 batch start, wrapper time grew 63.4855314 seconds
(11.154%). The previously expanded registered and selected cases add
42.652 and 12.127 summed seconds, and both cross the cumulative screen.
The compile command test class accounts for 581.091 seconds of the
632.677-second wrapper, surrounded by an 18.907-second start and
32.679-second tail. Cases and projects overlap. The per-case times,
unchanged peers and critical path are in `build/m238-8/growth.log`
and `build/m238-8/critical-path.log`.

Three alternating matched pairs rebuilt both exact registered profiles
and the byte-identical selected control. The sum of phase medians
changed from 44.879382 to 44.961435 seconds (+0.082052). The registered
source build added 0.079484 seconds, the separate Ceylon caller
0.092597 and typed Java compilation 0.025883. The strict two-loader
witness added 0.013981 seconds. Selected source building took
0.048294 fewer seconds. The added coverage uses the existing process,
packaging and registration boundaries. The measured incremental cost
is small beside the inherited M229 cumulative change. No coverage was
removed. See `build/m238-8/matched phases/comparisons.json`.

## 2026-11-28 source-only products and strict replay

Two independent exports of 270 exact sources built identical runtime
JARs with isolated standard javac. The artifact SHA-256 is
`30e196e354724018d255dbd11322af1cc6e07265a5576429685d4197de7baf1c`.
The 65,780-byte index authenticates 542 payloads including 461 classes
and has SHA-256
`70a04fd93a23fe2d12a41bb5795313acaf3cc45c59631f65e2681e6e989ae7f4`.
The native loader recipe has two rows and the applied-interface
allocation record has 72 rows, including 23 individually deferred
members. ClassFile inspection confirmed that 445 earlier classfiles
are byte-identical and every public or protected descriptor and
staticness in the seven changed predecessors is preserved. The older
nominal class, initializer and key-view evidence remains intact.

The independent replay compared all archive and expanded entries,
compiled the real ordinary application and separate Ceylon library,
and compiled a typed Java observer. Under `--limit-modules java.base
-Xverify:all`, the relocated JAR and expanded runtime both passed the
mixed and typed launches and the isolated loader observer. Archived
M236.11 and a freshly compiled prior caller also passed against both
old forms. A changed or missing satisfied-type binding, substituted
InterfaceImpl bytes, a changed original Java input and using the wrong
runtime fingerprint were rejected. Legacy interface literals and a
different applied Iterator type remain outside admission. Independent
javac produced identical bytes from the complete original InterfaceImpl
source, and the source export matched the pinned upstream Git blobs.

The scripts, actual command results, artifact delta and member
disassembly are in `build/m238-8/repro.py` and `build/m238-8/repro/`.

## 2026-11-28 round 2 repairs

Independent round one found asymmetric Tuple equality against other
published List classes, rejection of the admitted null membership call
by the native nominal resolver, and an unlinked Generic receiver when a
separate Ceylon body called its getters directly on Interface.

The selected runtime places the checked List bridges on Array,
ArraySequence, Sublist, Reverse, Subsequence and Empty. Singleton uses
its original one-element equality and hash refinement. Tuple retains
its original native delegation and String retains both its own
implementation and the List exception. The registered source builder
verifies each concrete owner and the live equality and hash calls.
Existing nominal recipes keep their fields, with Singleton's class
fingerprint refreshed for the structural members.

The checked graph confirms that Null cannot satisfy the admitted
Iterator application. Registered membership can return false before
asking the nominal resolver for a Null descriptor. Native Generic is
an emitted runtime reference when inherited methods are called on the
Interface. The ordinary and separate paths also use the inferred
Iterator descriptor for self-union and share the existing inherited
declaration bindings for package lookup and parameter queries.

The final focused JVM and CLI run passed four cases in 1m32s. It
checks reciprocal equality and hashes on the seven restored List
owners, nullable elements, the String exception, null membership
through all three routes, inferred self-union and direct declaration
queries. Both direct and upcast calls reach the actual Generic slots.

The refrozen clean offline command ran all 28 tasks on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. It exited 0 in 642.7891725
seconds, with CLI last. All 694 previous cases passed (99 CLI, 421 JVM
and 174 typechecker), with no failures, errors or skips. The batch
override covers 12.7891725 seconds over the cap. The 1,141 frozen
inputs match SHA-256
`f10ac8bf671e460efc25f2cb99c95af79f59a0b882247d7fd1bd1869ebdcd74a`.
Eleven inputs changed from round one. See the wrapper, reports and
exact input delta in `build/m238-8/round-2/completion`.

Round two adds 10.1118592 wrapper seconds versus round one and
10.5479192 versus approved M236.11. Registration was 78.093 seconds
versus 75.745 and 75.773. The selected control took 26.149 seconds
versus 25.948 and 26.111. None of these differences crosses the
immediate screen. Compared with round one, the remaining CompileCommand
cases took 6.613 more summed seconds, and the median unchanged CLI
case grew 0.025 seconds. The cumulative M229 wrapper change is
+73.5973906 seconds with 45.000 and 12.328 added summed seconds in
the historically expanded registered and selected tests. Both cases
still cross the cumulative threshold. See
`build/m238-8/round-2/completion/timing.json` and
`build/m238-8/round-2/critical-path.log`.

Three alternating matched pairs built both exact registered products
and the unchanged selected control. Sum of phase medians grew from
44.558786 to 44.755259 seconds (+0.196473). Explicit source building
grew 0.225029 seconds, separate Ceylon compilation 0.002744 and the
strict two-loader witness 0.025457. Typed javac fell 0.069965 seconds.
The selected control build changed +0.014565 seconds. The matched
run keeps all coverage and locates the marginal cost in source staging
and the existing witness. See
`build/m238-8/round-2/matched phases/comparisons.json`.

The two round-two source exports reproduced the same 542-payload,
461-class artifact at SHA-256
`5180ddbf4bba00aeaa69c010f2e560824e7d7f9834cff30705b2c3992ecdd0df`.
The 65,780-byte index is
`675e943de63b8c7ab1c82f93bf28df662ef9dbfd20d3ffa96365065a6d5bea0a`.
The checked interface ledger grew from 72 to 121 rows for the seven
List providers and their real call audits. The two registered type
recipes are byte-identical to round one. Of 452 M236.11 predecessor
classfiles, 430 remain byte-identical and all public and protected
descriptors and staticness of the 22 recompiled classes are retained.
Eight classes with shifted source metadata have identical disassembled
members and instructions to round one. Both strict registration forms,
archived and newly compiled predecessor callers, mutation refusals,
exact whole native InterfaceImpl and independent ABI checks passed.
See `build/m238-8/round-2/repro/commands.json` and the artifact deltas
in that directory.

## 2026-11-28 independent review round 2

**APPROVED.** The independent reviewer verified all 1,141 frozen
inputs, the 694 fresh passes in 642.7891725 seconds and the matched
phase increase of 0.196473 seconds. Both source-only builds reproduced
542 indexed payloads and 461 classes. The reviewer independently
recompiled the whole original InterfaceImpl and checked predecessor
admission and ABI. Eleven strict replays confirmed direct Generic
dispatch, null and semantic subtyping, structural wrappers and
reciprocal List equality and hashes.

## 2026-11-28 closure

The working files and staged index matched the approved manifest
SHA-256 `f10ac8bf671e460efc25f2cb99c95af79f59a0b882247d7fd1bd1869ebdcd74a`
at base `111c142e643477cbc86822b708e8ca314834237b`. M238.8 closes the
registered applied Iterator interface and its real Generic views.
The cap excess is recorded under the batch override. M238.9 takes
the true applied Class branch next. The M236, M237 and M238 envelopes
and whole-library R4.2 remain open.
