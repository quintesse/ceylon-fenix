# M134 entryless source libraries and reference bridges

Closed on 2026-11-23 after independent round 2. The offline suite passed
592 fresh tests in 383.3113049 seconds.
[Review and closure](../docs/history/milestone-134-source-libraries-and-reference-bridges.md#2026-11-23-independent-review-round-2-and-closure)

The user authorized G after E and F. The baseline is closed
[M133](133-first-access-top-level-objects.md) at
`5222ea3f137bb7b2a6c619c78dab0727abcddb95`. The approved
[R2 roadmap](r2-closure-roadmap.md#later-milestones-and-dependencies)
requires callable library owners, a Java-source and classfile comparison
against an independently established ABI, and actual execution. The
repository fixture contributes zero newly executed original library files.
M132's compiler-owned language error is an existing runtime dependency.

## Invocation and output

Add a distinct production source-library entry point to the JVM compiler,
`CeylonJvmCompiler.compileLibrary(sources, options)`, with a new JAR path
and explicit Java inputs. Provide
`cli/compile.java --library --out <new.jar> --source-root <dir> <sources...>`.
Make `--library` and `--entry` mutually exclusive. G produces a standalone
JAR. In library mode reject `--language-runtime` as an unsupported option.
Preserve the application entry API, generated Program and directory result,
the original fixed-slice
LanguageLibraryBuilder commands and their runtime fingerprints. The library
mode explicitly consumes the supplied sources and needs no entry declaration.
It must also compile a differently named source batch of admitted shapes.
Fixture names, hashes and expected exports belong to tests.

Reuse source intake, fresh semantic models, diagnostic categories, expression
and initializer lowering, isolated JDK 25 javac and nonreplacing publication.
Map a successful library compilation to its JAR path. Give no main class in
the result. Compile all source units, including unused declarations. Package
the output as a single ordinary JAR in a staging transaction. Use the existing
sorted archive writing and no-replace publication paths. Include actual
classfiles, applicable runtime licenses and notices, and a provenance record of
library sources and emitted owners. Include emitted Java and per-unit source
maps under META-INF/ceylon-fenix for the structural comparison. The maps
identify the generated Java unit and line and the Ceylon input, line and
column. A failure cannot publish an incomplete JAR, replace a preexisting
file, or modify any explicit input.

## Source and representation

Admit the source structures needed by the witness. A top-level interface
may have implicitly bounded reference type parameters with declaration-site
variance and plain formal or default reference methods and read-only
getters. A concrete nongeneric class has one required positional initializer
and may satisfy one such closed source interface. Admit source-reference and
String parameters/state, expression getters, lexical initialization and
shared actual methods with reference results. An implicit-Basic ordinary
object and a stored top-level value use M132–M133 first access. Bodies cover
constructor calls, argument and field reads, instance dispatch, return,
source literals and print in the checked fixture. Admission must be
structural and report unavailable declaration, type or operation shapes at
source. General library lowering for arbitrary upstream modules, general
separately compiled Ceylon clients, reified descriptors, multiple inheritance,
method type parameters and exporting every app-mode capability stay open.

Capture the library symbol map from checked declaration identities before
discarding source-level types. Retain source package, visibility, type
variable owner and position, application, constructor parameter, separate
method/getter declarations and checked refinement root. Normalize admitted
bodies through the existing IR. Library emission needs declared Java type
variables and generic superinterfaces in addition to physical IR carriers.
For an actual that fixes the root's input as Label, use Label as the Java
parameter of the body. Javac then owns the erased forwarding adapter. Keep
the application's existing Object parameter and in-body cast. A handwritten
facade over Program's nested implementation cannot serve as the generic
interface definition or the source object identity.

Emit one source-qualified top-level Java owner per declaration. Classes and
interfaces retain the Ceylon type names and packages. Shared types, ordinary
constructors of shared concrete classes and shared members are public.
Private constructor state has no public accessor. Give nonshared top-level
declarations package visibility when admitted, and keep nonshared member
state or methods private. A public signature, including its type arguments
and inherited declarations, may only mention accessible types. Retain the
frontend's visibility diagnostics and check generated visibility before
javac. A normal method retains its source name. An immutable property x
becomes getX(). An object x becomes a final x_ with private constructor and
public static get_() when shared. A stored value x has its own final x_
with private constructor and static get_() returning its declared type.
The object owner itself has the source members. Each accessor owns its own
initialized cell in the defining library loader, shared across consumers
of that library definition. M132 failure/nullable semantics remain in
force, and use the same E/F cell generation for the initializer or object
constructor. Keep state private to the source owner and omit synthetic
support from its public surface. Reserve all names actually emitted.

### Names, narrowing and Java dependencies

For this bounded export, accept ordinary ASCII names distinguishable by
role: package segments begin with a lowercase letter, source types and type
parameters with an uppercase letter, and source members and value/object
names with a lowercase letter. The remainder consists of ASCII letters and
digits. Keep dollar and underscore spellings available to generated owners
and helpers. Require named packages and reject invalid/reserved Java
identifiers, including Java literals, underscore and restricted type names.
For a stable bounded mapping reject Java 25 contextual keywords throughout
the export name set. Reject unsupported spellings with a source diagnostic
instead of inventing a binary name. Check generated getter, method, inherited
slot and bridge signatures together. Distinct declarations collapsing to one
Java erased signature or generated binary/path require located rejection;
legitimate overrides of the same checked root remain admitted. Include
object/value holder names, generated helpers, inherited final methods such
as Object.getClass(), and case-insensitive source paths on Windows.

Keep `ceylon.language` reserved, disallow user emission in `java` and its
subpackages and protect actual JDK module packages and compiler/runtime
owners. Use canonical Java references for platform, runtime and checked
source types. Mangle locals/private implementation bindings independently
of public names to avoid capturing package prefixes. An existing
GeneratedJavaFileManager only accounts for one generated package. Compute
the union of prefix hazards across the emitted Java units, using each unit's
actual package and its referenced canonical types. Never suppress a real source type
or dependency required by an admitted operation. If generated names or
visible dependency types still make a canonical reference ambiguous, reject
the shape before javac. Apply the same treatment to generated language
error sources. A source symbol or dependency must never redirect a reference
to `java.lang.String`, `ceylon.language.AssertionError`, or a sibling
package's exported type.

Validate explicit dependency JARs/directories using
the existing input and collision policy, including source/binary package
conflicts and the exact emitted owner inventory. Ordinary Java imports
and utility calls are outside this first library body set. The representative library
needs no third-party classes. Produce the standalone first-access error
closure from already verified generated/native sources and include the
applicable license and provenance. Only the two previously verified language
error classes are required by the representative library beyond its
source owners, private first-access support and java.base. Reject a
dependency collision with either error owner. Do not copy unrelated
classes or compiler dependencies into the library. Retain the existing
E/F linked runtime modes for application compilation. Recheck
explicit dependencies before publication.

## Pinned comparison and observable behavior

The [fixture manifest](../cli/src/test/resources/programs/source-library/candidate-inputs.tsv)
pins the 11 files independently reviewed before G implementation. Each
length and hash matched after copying the approved bytes. Its SHA-256 is
`66e319521e53795be6df261d712b8980a2a7db97c3ca2858d5fb8f968eb26ad2`.
The [expected 13-row declaration/descriptor table](../cli/src/test/resources/programs/source-library/exports.tsv) is
`0aa29428da8d714373655112fbc9eebdf9b2a2bad1e40ab98fd451d30ab10f1c`
and the [expected stdout file](../cli/src/test/resources/programs/source-library/oracle.txt) is
`968f5dedfd873722e5f4946c64746028768adef97f0b011bc914c1a00bb27cdb`.
The library inputs are `ceylon/api/Port.ceylon` and `ceylon/impl/Channel.ceylon`.
The Ceylon caller and separately compiled Java consumer use the same library
sources and expected results. Handwritten Java reference declarations are a
comparison oracle only. Their minimal positive initialization demonstrates
the reference behavior on success; the real library must use E/F first access.

Compare generated Java declarations and JDK classfiles against the reviewed
data, including all five owners, package/public visibility, type parameters,
logical `Port<in I,out O>`, Java `Port<I,O>` and `Channel implements
Port<Label,Label>` signatures, all constructors, accessor ownership, method
and getter descriptors, and body-bearing default forward. Java JVM generic
signatures retain parameter names/application; Java has no equivalent
declaration-site variance marker. The reviewed logical map retains the
Ceylon variance. Check erased and concrete entries. Channel.send(Object)
has ACC_BRIDGE|ACC_SYNTHETIC and casts the input to impl.Label before
calling Channel.send(Label):Label. Channel.getItem():Object forwards to
its concrete Label getter. Port.forward(I) dispatches using the interface
send slot. The two shared owner accessors have the reviewed get_ descriptors.
Check for unexpected public members as well as missing members. Keep any
compiler-owned internal support out of the source export inventory.

Compare against Eclipse Ceylon revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, using the pinned paths and
blobs from [the investigation](../docs/history/r2-closure-investigation.md).
Paths below are relative to the upstream
`compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/structure/`.

| Upstream reference | Git blob | Compared contract |
| --- | --- | --- |
| klass/RefinementIntersectionComposition.src | `0c9714414f3c718ae94883fb723c200839c21763` | `RIC_Top<T>.getVal/get` and concrete reference outputs |
| klass/FunctionalParameterActual.src | `386f7c1fdeb1a6318df4118ec2a21785587c02c4` | `m(T):T` and concrete String input/result |
| concrete/Raw.src | `de78aa9814b6e21732eb123e7f34fd2e69a0ef48` | `RawIn<T,U>.m(T)` and contravariant helper receiver |
| toplevel/ToplevelAttributeShared.src | `557d24c4ee7370ee3b465f0d1cd6c5c42b326e8b` | shared value holder and accessor |
| toplevel/ToplevelObjectWithValueMember.src | `72f6b0dd3988fc5932ed2648d204a240c7b64d71` | constructor-owned stored state and remembered failure |
| toplevel/ToplevelObjectShared.src | `6bcb4c20eb82e1ca4b7c2c897c216082e3999411` | public shared object accessor |

Account explicitly for the historical
helper ABI, reification, annotations, generic inputs and Object-returning
void convention. No upstream checkout is a build or test dependency.

Run the Ceylon caller through ordinary application compilation and the JAR
through a separately compiled Java caller with only the returned library
on its program path. Both must match the exact 13 lines starting
`start, object-init, channel-init`, then identity observations and the
three actual send calls through default, concrete and interface views.
Two sibling consumers of one defining loader share the same initialized
library object and reference. A fresh defining loader initializes a distinct
instance. Verify a different, admitted input package/name or implementation
body to show normal source-driven compilation. Exercise located refusals for
an unsupported checked shape and a generated-signature collision, invalid
dependency inputs and preserved preexisting output. Stage and run on
JDK 25, freeze the inputs, time the applicable single offline completion
command, require less than 630 seconds, and obtain independent review before
R2 reassessment or local closure.

Before G, the staged frozen F compiler compiled the pinned three-file Ceylon
application and an isolated JVM with only the emitted class directory and
java.base returned all 13 oracle lines, empty stderr and status 0. All 11
reviewed input hashes matched. The independent Java reference previously
matched the same oracle. These checks establish the comparison inputs.
Production library compilation and cross-JAR execution remain G deliverables.

### Reproducing the reference comparison

From the project root with JDK 25, the following commands reproduce the
positive Ceylon and reference Java runs in a fresh output directory.

```powershell
$fixture = 'cli/src/test/resources/programs/source-library'
$probe = 'build/m134-reference'
New-Item -ItemType Directory -Path "$probe/reference-classes", "$probe/client-classes" | Out-Null
$javaFiles = (Get-ChildItem "$fixture/java" -Recurse -Filter '*.java').FullName
javac --release 25 -proc:none -d "$probe/reference-classes" @javaFiles
jar --create --file "$probe/reference.jar" --no-manifest -C "$probe/reference-classes" .
javac --release 25 -proc:none -cp "$probe/reference.jar" -d "$probe/client-classes" "$fixture/client/Consumer.java"
java --limit-modules java.base -cp "$probe/client-classes;$probe/reference.jar" Consumer
javap -p -s -v -cp "$probe/reference.jar" api.Port impl.Channel impl.Label impl.defaults_ impl.installed_
$inputs = @("$fixture/ceylon/client/run.ceylon", "$fixture/ceylon/impl/Channel.ceylon", "$fixture/ceylon/api/Port.ceylon")
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root "$fixture/ceylon" --out "$probe/app" --entry client::run @inputs
java --limit-modules java.base -cp "$probe/app/classes" org.eclipse.ceylon.fenix.generated.Program
```

The independent Java reference disassembly found both public synthetic
bridges (`0x1041`), the Label input cast and concrete forwarding target,
and the default method's interface invocation. The loader observer found
one initialized instance shared by two sibling consumer loaders and a fresh
instance from a second defining loader. These are reference observations;
repeat the consumer, disassembly and loader checks against the production
library JAR for acceptance.
