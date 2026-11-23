# M134 entryless source libraries and reference bridges

## 2026-11-23 pinned input and implementation

The independently reviewed [comparison inputs](../../specs/134-source-libraries-and-reference-bridges.md#pinned-comparison-and-observable-behavior)
contain two Ceylon library units, a Ceylon caller, a separately compiled
Java caller, Java reference declarations, an export table and the shared
stdout oracle. All eleven byte counts and SHA-256 hashes matched. The
fixture manifest SHA-256 is
`66e319521e53795be6df261d712b8980a2a7db97c3ca2858d5fb8f968eb26ad2`.

`CeylonJvmCompiler.compileLibrary` and the staged `--library` command publish
an entryless standalone JAR. Checked source declarations determine exported
names, packages, visibility and their logical type applications. Library
emission uses the existing lowered bodies and constructor/state operations.
The Java declaration for a concrete actual method retains its checked
parameter type, so javac emits the erased forwarding bridge. Each ordinary
object or stored value owns its first-access cell in its defining loader.
The archive includes generated Java, source maps, declaration metadata,
provenance and the runtime license.

The production fixture JAR contains eight classfiles. Its five public owners
are `api.Port`, `impl.Label`, `impl.Channel`, `impl.defaults_` and
`impl.installed_`. Its support owners are `impl.$FirstAccess`,
`ceylon.language.InitializationError` and `ceylon.language.AssertionError`.
The checked declaration map records `Port<in I,out O>` and the Java classfile
signature records `Port<I,O>` and `Channel implements Port<Label,Label>`.
The public method and accessor inventory matched all thirteen reviewed
descriptor rows. Both `Channel` bridges have `ACC_BRIDGE` and
`ACC_SYNTHETIC`. The erased `send(Object)` casts its input to `impl.Label`
and invokes `send(Label):Label`. The erased getter forwards to
`getItem():Label`. The default `Port.forward` invokes the interface
`send(Object):Object` slot.

Both the Ceylon source-batch caller and the Java caller compiled against
only the production JAR matched all thirteen stdout lines and left stderr
empty in isolated JVMs. Two sibling consumer loaders shared the library
definition, the object and its retained reference. A fresh defining loader
initialized its own object and value. An independently named library
exercised package visibility, private state, a successful null and a
remembered object/value cycle. Refusals covered invalid options and
dependencies, Java package-prefix capture, generated signature collisions
and unsupported source shapes. Existing outputs were preserved.

## 2026-11-23 upstream comparison

The upstream reference is Eclipse Ceylon revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The investigation records the
six pinned paths and Git blob identities.
[Pinned upstream references](r2-closure-investigation.md)

- `RIC_Top<T>.getVal/get` and `FunctionalParameterActual<T>.m(T)` establish
  the generic-to-concrete result and input comparisons. Fenix's typed actual
  uses an ordinary source reference and javac's erased input bridge.
- `RawIn<T,U>.m(T)` used a helper receiver with a contravariant wildcard,
  reified descriptors and default suppliers. Fenix places the forwarding
  body on the Java interface and records Ceylon declaration-site variance
  separately from Java's invariant type variables. The emitted library
  uses ordinary Java signatures. Reified descriptors and legacy metadata
  annotations remain outside this ABI. The historical convention can use
  an Object result for void, while an admitted Fenix void method uses
  JVM descriptor `V`. The compared reference methods have object results.
- `ToplevelAttributeShared` supplies the value-holder and public accessor
  comparison. `ToplevelObjectWithValueMember` supplies constructor-owned
  state and retained failure. `ToplevelObjectShared` supplies the public
  object accessor. Fenix's defining-loader cells track success and failure
  independently of the payload. The accessor returns the actual object
  owner and its getter reads that owner's stored field.

The comparison covers source declarations, JVM descriptors and behavior.
Legacy ABI compatibility remains outside the approved scope. The fixture
contributes zero newly executed original language-library files. The
first-access language-error dependency was already verified in M132.

## 2026-11-23 independent review round 1

The first frozen run exited 0 in 383.528625 seconds with 591 fresh passes.
The reviewer independently reproduced both oracles, the eight-class
inventory, bridge targets and loader ownership. Round 1 returned **changes
required** after a checked covariant `Source<Label>` result refining
`Source<Named>` reached javac and failed as an internal error. A related
checked constructor argument crossed the same invariant Java boundary and
also reached javac. The sources and first frozen results are archived
under `build/m134/` and `build/m134/round-1/`.

## 2026-11-23 independent review round 2 and closure

Admission now compares the checked applied view at refinement, positional
argument, result and initializer boundaries. It preserves ordinary concrete
covariant results and Java-compatible applied types. The staged refinement
and constructor probes now exit 1 with located diagnostics at line 7, column
5 and line 6, column 59 respectively, without publishing a JAR.

Independent round 2 **approved** the revised candidate. The reviewer
reproduced both diagnostics and checked a nested `Holder<Source<Label>>`
application. A separately compiled Java caller recovered the same Label
through the narrowed and inherited getters. A nested incompatible
constructor argument received a located refusal. Independent probes are in
`build/m134/review/round-2/`.

The qualifying suite exited 0 in 383.3113049 seconds with 592 fresh passes.
It retained all 587 M133 identifiers and added five. The pinned positive
library JAR matched round 1 byte-for-byte, with SHA-256
`082930b719ea78401e4774ca82119d88d37ce1f11b8388ee94dd87b598366ce3`.
The final JAR, callers, streams and disassembly are in
`build/m134/candidate-r2/`. M134 is closed within spec 134.
[Completion command, hashes and test results](development-feedback.md#2026-11-23-m134-entryless-source-libraries-and-reference-bridges)

## 2026-11-23 R2 reassessment

R2 is closed within the agreed representative boundaries. The closed batch
establishes ordinary source refinements and variance, closed generic-owner
dispatch, ordered superclass construction, defining-loader first access
and standalone reference-export JARs callable from separately compiled Java.
General inheritance and constructor forms, broader library ABI and separately
compiled Ceylon consumers, cross-thread initialization cycles, and execution
of the full original language library remain open. The fixed-pair snapshot
proposal remains deferred.
