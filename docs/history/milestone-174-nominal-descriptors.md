# M174 Boolean cases and reified iterator helpers

## 2026-11-24 implementation and focused validation

The [approved scope](../../specs/r4-nominal-descriptors-proposal.md) extends
M173 at `86c0e2a` with the original native Boolean cases and iterator helpers.
It uses a closed nominal descriptor with defining-class identity, checked
arity and immutable ordered type arguments. No original Ceylon source
was edited. Twelve native and metadata Java source files and
`ceylon.language.impl/bases.ceylon` are copied unchanged from the
[R4 inventory revision](r4-inventory.md). The bounded descriptor is new
Fenix code. [Source selection and adaptations](../../IMPORTS.md#m174-boolean-and-reified-iterator-helpers)

The compiler checks the original parse case switch and the nullable parser.
The runtime preserves both parser paths as separately callable bodies.
The native Boolean parse path keeps its original Ceylon assertion for Java
null input, and the Ceylon nullable parse path returns null for absent and
invalid text. The CLI consumer reaches both paths using the supplied
runtime JAR. The Java observer independently compiles with this JAR as its
only classpath input and runs with `java.base`. It checks Boolean case
identity, strings, hashes, Java serialization, the original assertions and
parse failure, generic and erased ABI, iterator argument forwarding,
reverse index order and canonical Finished on repeated exhaustion. It also
checks distinct class-loader identity, structural equality, argument
snapshotting and rejection of unsupported descriptor shapes.

The product contains 50 classes and 12 resources. The original 32 M173
class entries retain their fingerprints. The source, entry and omission
records extend M173 and add `nominal-bindings.tsv`. The build rejects
missing native inputs and modified Ceylon bodies before staging. The CLI
rejects a missing or tampered descriptor class and unsupported source union
reification before publishing application output.
[Commands and expected output](../usage/jvm-language-library.md#use-the-linked-boolean-cases-and-iterator-helpers)

The focused suite exited 0 in 54 seconds. It included bundled language
checking, mixed-library building, M171 JVM leaves, M172 cross-JAR Iterator,
M173 runtime objects and the new Boolean and descriptor consumers.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :jvm:test --tests '*LanguageLibraryBuilderTest' :cli:test --tests '*CompileCommandTest.linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors' --tests '*CompileCommandTest.linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment' --tests '*CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --offline --console=plain --parallel --max-workers=4
~~~

## 2026-11-24 first clean validation and packaging assertion

The first clean wrapper ran all 669 tests in 646.4009973 seconds and
exited 1. The single failure was the packaged inventory assertion. It
counted every `.ceylon` resource and expected 200 after adding the private
`bases.ceylon` product input. The revised assertion requires exactly
the 200 files listed in ordinary `sources.txt` and the separate private
source. This keeps the ordinary bootstrap selection checked explicitly.
The original wrapper and reports are under `build/m174/initial/`.
[Timing and test counts](development-feedback.md#m174-boolean-cases-and-reified-iterator-helpers)

## 2026-11-24 revised clean validation

The focused packaged-distribution, bootstrap, nominal builder and CLI
checks passed in 23 seconds. The clean offline wrapper exited 0 in
**556.4269148 seconds**. CLI, JVM and checker ran 86, 414 and 169 tests.
All 669 passed, including every M173 test identifier. The matching
660-input manifest SHA-256 is
`dac011581190f84ad7c9bbf9decf320558fb1e17fb7a24e17f051951991445d1`.
The manifest and its baseline delta, test reports, counts and wrapper
logs are under `build/m174/coordinator/`.

## 2026-11-24 isolated source replay

The replay copied 660 hash-verified build inputs into
`build/m174/coordinator/source-only/ceylon-fenix`. The source tree had no
sibling legacy checkout and used no existing distribution. Offline staging
executed all 15 tasks and reported 14 seconds.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

From a separate working directory, the builder reproduced the same JAR
from the staged isolated and original compiler roots. Its SHA-256 is
`30805319bd99239ca3c022f3706c111756618cecffd3fa6766f64f0e4aeb5db6`.
The 62 entries comprise 50 classes and 12 resources. All 32 M173 class
bytes match and the 45 source rows include 17 checked byte-identical
upstream inputs for this milestone. The entry record reconciles every
payload hash and size. `jdeps --list-deps` reports only `java.base`.

The relocated runtime executed the Ceylon consumer and the independent
Java observer with the outputs `invalid`, `null` and `nominal`.
Identical runtime bytes under the expected fixture filenames also ran the
M173 environment observer, the M172 independent producer and consumer
JARs, and the M171 JVM leaf example. Their outputs were `linked`,
`42 null finished finished` and `true true` respectively. An entryless
source library continued to use the shared initialization error.

The isolated compiler rejected changed and missing descriptor class
entries with exit 2 and diagnostics identifying the precise JAR entry.
Both output directories remained absent. The replay scripts, logs,
disassembly, source comparison, and artifact records are under
`build/m174/coordinator/`. The environment observer replay used the
fixture's required `relocated/environment.jar` path after its initial
run exposed the observer's filename assertion.

## 2026-11-24 independent review and closure

Round 1 identified the stale packaged-source count assertion. Round 2
**approved** the corrected 660-input candidate at manifest SHA-256
`dac011581190f84ad7c9bbf9decf320558fb1e17fb7a24e17f051951991445d1`.
The reviewer verified the exact packaged source inventory, all 669 fresh
passes in 556.4269148 seconds, and the matching isolated runtime replay.
Independent probes checked nested descriptor equality and hashing,
static nested owners, and rejection of local, anonymous, hidden and void
owners. A separate Ceylon consumer exercised single evaluation of both
parser arguments and forwarded a nullable Boolean result through a typed
function. The probes are under `build/m174/independent-review/`.

The approved manifest matches the worktree and staged build inputs.
M174 closes within the [approved bounded scope](../../specs/r4-nominal-descriptors-proposal.md).
The collection dependency cycle, subtype and metamodel support, trusted
source and descriptor processing, target and resource reconciliation,
and the full mixed-library rebuild and separately linked witnesses
remain open under the [R4 gate audit](r4-gate-audit.md).
