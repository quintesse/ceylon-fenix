# R4 target and ordering-runtime inventory

On 2026-11-24 the JDK 25 builder at Fenix `c39a473be843d998e00d465a6668869b2ad251e5`
reproduced the ordering JAR with SHA-256
`65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b`.
It contains **25 classes and five resources**. The pinned JVM language target has
**230 Ceylon source units, 162 runtime Java candidates after the IDE exclusion,
one maintained wrapper template**, and a support closure that still needs to be
determined. The current product packages an independent slice. The pinned source
revision is `060c4faecbcf0f334565832354683b4bb1d31e2c`, version
`ceylon.language/1.3.4-SNAPSHOT`. [R4 exit contract](../../specs/language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)

## Files, declarations and outputs

| Table | Coverage | Reading the evidence |
| --- | --- | --- |
| [Pinned inputs](r4-inventory/sources.tsv) | All 726 paths in the investigation envelope. SHA-256, selection role, native replacement or generator link, corresponding Fenix source copies and attributable ordering-JAR entries per path. | A dash in the output column means this product has no attributed class or resource for that input. The input role distinguishes target omissions, open support choices and deliberate infrastructure exclusions. Local source paths identify whole-file copies and the identified staged adaptations. Application-only inlining or specialization is documented in [IMPORTS](../../IMPORTS.md). |
| [Declaration index](r4-inventory/declarations.tsv) | 395 top-level Ceylon declaration occurrences across all 230 parsed units, and 917 Java type declaration sites across the 475 Java source files in the comparison envelope. | Ceylon rows give the identifier line, AST kind and direct native annotation. Common declarations can contain backend-specific members. Headers, JVM and JS branches may repeat an identifier. Java rows include named, nested, local and anonymous syntax. The enclosing source name and line locate a site. Class emission, compiler-generated bridges, annotation/descriptor layouts and reachable code require a separate check. |
| [Observed product](r4-inventory/product.tsv) | Each of the 30 actual JAR paths, size, SHA-256, origin and associated source paths, including the entry manifest's own digest. | 29 payload hashes in the entry manifest and 21 input hashes in the source manifest reconciled. The overall JAR digest matched M170. Earlier execution and symbolic reachability are recorded in the [M170 class audit](r3-executable-closure.md). |

## Source selection and package coverage

The pinned `language/build.xml` contains 25 named Ceylon exclusions. Only **24**
match source files. Its `suppressedExceptions.ceylon` exclusion and adjoining
`suppressedExceptions_.java` inclusion both name absent files. At this revision
`Throwable.ceylon` declares the instance property `suppressed` and
`language/runtime/org/eclipse/ceylon/compiler/java/Util.java` defines the JVM
helper `suppressedExceptions`. The matched selection is **206 tracked Ceylon
units, including seven descriptors and 199 non-descriptor units**. This
corrects the 205/198 arithmetic in the October report. The 24 native-declaration
units retain source API/semantic significance. The build names 27 present Java
counterparts, including `true_`, `false_` and `arrayToTuple_` alongside their
main owners. Source rows retain each pairing from the XML. [Original source inventory and selection account](../../specs/language-library-reuse-report.md#1-baseline-exact-target-and-source-inventory)

| Package | Pinned Ceylon units, including descriptors | Byte-identical units in Fenix bootstrap | Attributable ordering JAR output |
| --- | ---: | ---: | --- |
| `ceylon.language` | 128 | 126 | Seven manifest Ceylon inputs and one additional declaration represented by a Java adaptation |
| `ceylon.language.meta` | 8 | 7 | None |
| `ceylon.language.meta.declaration` | 33 | 32 | None |
| `ceylon.language.meta.model` | 36 | 35 | None |
| `ceylon.language.serialization` | 18 | 0 | None |
| `ceylon.language.impl` (private) | 7 | 0 | None |
| **Total** | **230** | **200** | **8 original Ceylon paths with a measured projection, header or counterpart** |

The 30 missing bootstrap streams comprise six private implementations, 17
serialization implementations, six package descriptors and the module
descriptor. The original module declares the JVM-only `java.base "7"` import.
Reconstructing the module/package identities, annotations and visibility from
these inputs is a distinct output obligation. Native body selection also has
to operate within files. The parser found 44 explicit top-level native headers,
19 JVM implementations, 19 JS implementations and 313 other declaration
occurrences. This count does not classify nested member bodies or establish
successful JVM checking. [Source/bootstrap provenance](../../IMPORTS.md)

## Java, support and resources

| Input group | Pinned paths | Current ordering-JAR coverage and remaining responsibility |
| --- | ---: | --- |
| Native Java in the language packages | 27 | Whole `className_.java`, adapted `Integer.java`, `Exception.java` and `AssertionError.java`. The other 23 inputs have no attributed ordering entry. |
| Runtime helpers | 67 | None. Includes eight checked-in primitive-array wrappers traceable to the single `PrimitiveArray.java` template. Its filter sets are preserved in the [generator inventory](../../specs/experiments/language-library-reuse/inventory.json). Reproduce outputs from the maintained template with a documented JDK annotation adaptation. |
| Metamodel, reification/loader, serialization Java, collection wrappers | 52 + 4 + 2 + 10 | None. Implementations refer to generated language owners, the semantic model and explicit local registration. Resolve the cyclic source/Java closure and replace obsolete loading seams. |
| IDE launcher | 1 | Outside the JVM library target. The 163 runtime Java files together contain 327 type declaration sites including this launcher. |
| Metadata Java | 64 | Five complete unchanged annotation sources. Map remaining metadata to emitted annotations, native consumers and reflection requirements. |
| Remaining model and common | 148 + 39 Java, 6 + 2 resources | Compiler-side copies provide semantic and utility code. The ordering JAR contains none of these resources or model classes. The six JDK 7–9 package lists require a modern JDK information source. The two message bundles are candidate dependencies whose need follows their actual consumers. |
| Relocated classfile reader | 61 Java | Excluded legacy infrastructure. Use the JDK class-file API at the future reader seam. The class declaration index includes this comparison group for traceability. |
| License and notice material | Per component | The two packaged resources preserve the upstream language/model license bytes. The source table includes the other component licenses, build files and upstream notices from the investigation envelope. Extend attribution as inputs enter the product. |

The pinned `language/src`, `language/runtime` and `language/template` directories
contain only Ceylon and Java source files. There is no checked-in library
resource tree there. Module/package metadata and any Fenix registration data
need explicit output accounting when generated. The current three generated
resource entries are `library-sources.tsv`, `library-entries.tsv` and
`library-omissions.tsv`. The last records 11 bounded projection omissions,
including Java Object and String carriers, erased bounds, missing metamodel and
documentation annotations. It only describes this ordering product. Resource
and service discovery for user-supplied artifacts must be exercised through
local registration. [Integration seams](../../specs/language-library-reuse-report.md#concrete-loader-seams)

## What the 25 packaged classes establish

| Classes | Provenance and limit |
| ---: | --- |
| 14 | Projected from six unchanged Ceylon files. Finished and its singleton give two owners, Comparison and its cases/holders give seven, Comparable gives one, the extrema give two and `annotations.ceylon` gives two Java annotation projections. Their contracts, projected methods and omitted metadata are recorded separately. |
| 6 | Javac compiled six complete byte-identical Java sources. The native `className_` also uses the unchanged Ceylon header. The remaining five define the Ceylon, Ignore, Method, Name and TypeInfo metadata annotations. |
| 3 | Adapted upstream Java. Integer joins the bounded static helper to the pinned box excerpt, with selected native bodies and Fenix bridge signatures. Exception and AssertionError adapt boxed messages, rendering and JVM exception hierarchy. |
| 1 | The staged Java `OverflowException` represents the original **Ceylon** declaration's bounded subclass relationship. Its Java constructor/rendering adaptation receives no credit for compiling the Ceylon body. Both the unchanged Ceylon file in the bootstrap and the adapted Java counterpart appear on its source row. |
| 1 | Fenix-owned `NumericValue` supplies the private numeric bridge. |

The ordering product's 21 source-manifest rows cover seven Ceylon units, six
unchanged Java sources, two component licenses and six staged inputs under
`numeric/`. `Integer.box` retains the field and three executable members
with qualified metadata annotations. The method-level [native retention
ledger](../../jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric/retention.json)
covers selections across numeric products, including Float. Byte and Float
adaptations are present in compiler resources and omitted from this JAR.
Application-level Array, Tuple, sequence, resource and other execution
witnesses have independent provenance. [Native adaptation record](../../IMPORTS.md#m42-standalone-boxed-integer)
and [application execution audit](r3-exit-audit.md)

The final physical class/resource set remains open where generation or the
support closure is unresolved. For instance, a source annotation class and its
constructor can require multiple outputs, a native scalar header may use a
carrier and several Java files declare anonymous implementations. An inventory
of historical binary names would not settle these cases. At R4 exit the build
needs a declaration-to-product mapping that explains native replacements,
generated helpers, carriers and metadata, assigns every packaged class/resource
to its inputs and reconciles actual JAR entries with that expected set. Until
then the unmapped input rows retain these obligations. [Source and binary compatibility contract](../../AGENTS.md#source-reuse-and-boundaries)

## Reproduction

Run from the Fenix root with the baseline compiler staged and a read-only Git
reference containing the pinned upstream objects. Only the inventory comparison
reads that reference. This run used Windows and Temurin 25.0.4.1+1-LTS.
The direct builder invocation generated a fresh runtime using only the staged
compiler classpath. The inventory process parsed git-object bytes with the
staged Fenix parser and JDK syntax-tree API. It performed no semantic analysis
or test-suite invocation.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$audit = Join-Path build ('r4-inventory-' + [guid]::NewGuid().ToString('N'))
java --class-path 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-ordering "$audit/ordering.jar"
python docs/history/r4-inventory/audit.py --upstream ../ceylon-eclipse --jar "$audit/ordering.jar" --out "$audit/tables"
foreach ($table in 'sources.tsv','product.tsv','declarations.tsv') {
    git diff --no-index --ignore-cr-at-eol --exit-code --quiet -- "$audit/tables/$table" "docs/history/r4-inventory/$table"
    if ($LASTEXITCODE -ne 0) { throw "Inventory differs in $table" }
}
~~~

The inventory reported `726 pinned paths, 1312 source declarations, 30 product
entries, 21 verified product input hashes`. Repeating the audit reproduced
all three tables byte for byte.

## 2026-11-27 M235 selected mixed-build checkpoint

The selected export verifies 223 declaration units, 27 native Java
counterparts and seven descriptors. The M235 report inventories 2,198
declaration occurrences with checked branch and backend dispositions.
It marks 87 Ceylon implementation rows and 17 native-contract rows as
emitted. The report's native-contract binding rows belong to Array and
String. Other selected mixed-build support also appears in
`library-sources.tsv` and the per-family ledgers. A branch outside the
selection report's emission rows may already have an implementation in
such a ledger or in the separate M219 product.

| Original package | Ceylon rows outside this report's emission | Contract rows without this report's binding | Excluded backend rows |
| --- | ---: | ---: | ---: |
| `ceylon.language` | 1,041 | 427 | 109 |
| `ceylon.language.impl` | 33 | 4 | 0 |
| `ceylon.language.meta` | 2 | 8 | 0 |
| `ceylon.language.meta.declaration` | 172 | 0 | 0 |
| `ceylon.language.meta.model` | 182 | 0 | 0 |
| `ceylon.language.serialization` | 72 | 20 | 24 |
| **All rows** | **1,502** | **459** | **133** |

The report joins by original path and line. Its `[branches]` section
distinguishes common, JVM, header and excluded statements. Its
`[sources]` section identifies each native counterpart and declaring
Ceylon unit. The archived `library-sources.tsv`, output index and
operation ledgers use those same paths and record the separate mixed
support. Finish the join against the [original source inventory](r4-inventory/sources.tsv)
and [declaration sites](r4-inventory/declarations.tsv) as subsequent
checkpoints add output ownership. The branch denominator excludes
shortcut refinements, implicit JVM methods and generated metadata.

| Remaining work | Concrete source and support edges |
| --- | --- |
| Checked allocation and member emission | Existing package assignments span the language, private bases, serialization and metamodel. Allocate owner and member names from checked declarations. Carry header/backend identities, nested owners and shorthand refinements into output attribution. `impl/rethrow.ceylon` and `meta/declaration/Variance.ceylon` are small source-driven probes. The latter needs case holders, descriptor, inherited String slot and case metadata. |
| Native counterparts and generated wrappers | Reconcile all 27 selected source-to-Java pairs with retained executable members, dependencies, JVM descriptors and explicit omissions. Retain the distinct complete Float witness. M234 reproduced all eight wrapper sources but deferred the 24 helper classes and related view/factory members. Full wrapper compilation requires primitive-backed aliasing `Array.instance` overloads, the five named Ceylon-box views, BaseIterable behavior, boxing and original iteration protocols. |
| Remaining library bodies | Collection refinements, callable protocols, text operations and environment bodies still need linked checked emitters and owners. The selected BaseIterable and BaseIterator are available to NativeMap. BaseMap, BaseList, BaseSet, BaseCharacterList and BaseSequence remain open, along with the remaining process, language and other system/platform paths. |
| Mixed runtime and reflective support | Java reification, metamodel and serialization support depend on checked emitted declarations, companion and type metadata, local registration and modern classfile readers. Native `Util.rethrow` targets the generated `impl.rethrow_` holder, and `Metamodel` uses the Variance descriptor and singleton cases. NativeMap and NativeDeque provide real backing-collection behavior. DeserializationContextImpl, graph reconstruction and the mixed metamodel cycle remain open. |
| Complete product and replay | Reconcile generated module/package metadata, resource and license entries, and selected Java helpers against the inventory. Build the complete selected input graph with explicit local dependencies and standard javac. Replay scalar and combined callers after relocation and require repeatable class/resource accounting. |

The selected M235 product accounts for 118 classes and 33 resources.
Its seven new classes are the two serialization owners, four map
view/cursor classes and BaseIterable. The M234 full generated files also
remain available as separate build outputs. The complete-target
artifact and its reflection and graph behavior remain open.
[Selected product evidence](milestone-235-selected-serialization-helpers.md#2026-11-27-reproducible-selected-product)

## 2026-11-27 M236.1 checked emission checkpoint

The selected report retains 2,198 checked declaration occurrences.
Five top-level rows move from omitted to emitted within the CEYLON
disposition. All 104 earlier positive bindings, 459 unbound CONTRACT
rows, 133 excluded rows and 116 platform-use rows remain as recorded
at M235. Of the platform rows, 29 are emitted.

| Original checked source | Binding delta | Separate executable attribution |
| --- | --- | --- |
| `ceylon/language/impl/rethrow.ceylon` | One function holder at line 13 | Throw of the exact parameter at line 14 and a private JVM helper. The pinned Util member delegates to it. |
| `ceylon/language/meta/declaration/Variance.ceylon` | Interface at line 11 and case objects at lines 15, 20 and 25 | Three actual Object.string shorthand bodies at lines 16, 21 and 26, ordered case metadata, nominal descriptor and distinct canonical holder classes. |

The remaining Ceylon rows outside the selected report's emission number
1,497, including 32 in `ceylon.language.impl` and 168 in
`ceylon.language.meta.declaration`. The other package counts in the
[M235 inventory](#2026-11-27-m235-selected-mixed-build-checkpoint) carry
forward. The three shortcut rows are outside that denominator. The
remaining general checked shapes, metadata, native support and mixed
metamodel dependencies still require per-input reconciliation.
[M236.1 product](milestone-236-1-checked-emission-foundation.md#2026-11-27-reproducible-selected-product)

## 2026-11-27 M237.1 native source checkpoint

The selected runtime publishes a catalog of all 163 pinned runtime Java
inputs and the distinct 64 metadata candidates. It retains the trusted
frontend's 27 Java counterparts, including six linked whole owners, six
partial owners and 15 pending owners. Its 67 runtime helper entries
include the 14 new whole getter and box owners, eight template outputs
with selected outer owners, two existing whole owners, two existing
partial owners and 41 pending helpers. The catalog marks the IDE launcher
excluded. The four reification/loader inputs include one whole owner,
one partial owner and two pending owners. The metamodel, Java serialization
and Java collection wrapper groups remain pending.

The metadata catalog accounts for 15 existing owners and 49 pending
owners. The compiled helper input paths and class hashes appear in a
separate archive ledger. The new selected product contains 140 classes
and 36 resources. The 109 existing bound declaration rows, the three
checked shortcut rows and all 116 platform-use rows carry forward.
[Catalog and product](milestone-237-1-native-source-foundation.md#2026-11-27-reproducible-selected-product)

## 2026-11-27 M236.2 checked generic interface checkpoint

The 2,198-row selected branch inventory now binds 125 occurrences.
Exactly 16 previously omitted CEYLON rows are bound. Ten belong to the
three mutator owners in `Correspondence.ceylon` and six to
`meta/model/Gettable.ceylon`. These rows cover four complete
interfaces, six type parameters, one explicit constraint and five
formal methods. The original `Correspondence` declaration and its
default bodies remain individually tracked.

The applied-case and satisfaction edges are separate from declaration
counts. The checked Array parent and existing native setter are linked
to the same indexed interface slot. The existing Array.set CONTRACT
row, 257 source pins, 116 platform uses with 29 emitted, three shorthand
refinements and all previous per-family ledgers carry forward. The
remaining 1,481 omitted CEYLON rows include 1,031 in the base language
package and 176 in the model package.

The selected product now has 144 classes and 37 resources. The
remaining ordinary interface bodies, additional annotation shapes,
class and nested-body emission, and the real Gettable metamodel
implementors remain open.
[M236.2 evidence](milestone-236-2-checked-generic-interfaces.md)

## 2026-11-27 M237.2 complete native metadata definitions

All 64 model metadata definitions in the native catalog now have
linked whole owners. The original 15 selected metadata classes retain
their bytes. Admission adds 49 class entries from 48 new exact source
copies and one previously imported source. A separate ledger joins
metadata source and class hashes. The runtime candidate and helper
groups preserve their previous dispositions and 14 helper bindings.

The selected product accounts for 193 classes and 38 resources. Its
2,198 branch rows with 125 emitted, 116 platform uses with 29
emitted, three shorthand refinements and the native Array.set edge
match M236.2. General generated metadata emission, runtime class-file
reading and interpretation remain separate work.
[M237.2 evidence](milestone-237-2-native-metadata-foundation.md)

## 2026-11-27 M236.3 checked Boolean stream bodies

The selected build adds the original `any.ceylon`, `every.ceylon`
and `count.ceylon` method-definition bindings. The 2,198 branch
occurrences now include 128 emitted and 1,478 omitted CEYLON
occurrences. The three predicate-taking `Iterable` definitions
retain their earlier dispositions.

The separate checked stream-body ledger joins method, statement and
local sites to the verified source digests and native cursor and
scalar operations. The 257 source rows, 116 platform uses with 29
emitted, earlier shortcut and native/generic bindings, and all 64
metadata definitions carry forward. The selected product contains
196 classes and 39 resources. Broader loop and expression forms
and predicate-taking defaults remain open.
[M236.3 evidence](milestone-236-3-checked-boolean-stream-holders.md)

## 2026-11-27 M238.1 explicit runtime registration

The descriptor-bearing runtime and its exact expanded directory share
one compiler-pinned payload identity. The generated launcher publishes
verified module/package facts and snapshot bytes from one explicit
local artifact. Its runtime loader defines the classes. Each fresh
registration creates its own canonical singleton instances.

The mixed selected product still has no standalone language
descriptor record of its own. Real model ownership, dependency linking,
the reader that interprets declaration metadata, and the metamodel and
serialization cycles remain open.
[M238.1 evidence](milestone-238-1-explicit-runtime-registration.md)

## 2026-11-27 M237.3 Java-boxed primitive-array views

All eight verified outer wrappers now use their original static
`getArray` delegates and native `Array.instance` overloads. The
Java-boxed Array aliases a primitive carrier, while sequence and
native slice operations copy their storage. The new native view
ledger links wrapper and factory descriptors, the native branches
and the compiled ArrayType enum to their pinned input digests.

The 24 M234 deferred helper classes remain accounted for. The five
Ceylon-boxed views, named constructors and original iterable
companions remain open. The 2,198 declaration rows, 257 source rows
and prior platform and checked ledgers carry forward. The selected
product has 197 classes and 40 resources.
[M237.3 evidence](milestone-237-3-native-primitive-array-views.md)

## 2026-11-27 M238.2 registered semantic graph

The descriptor runtime includes 95 compiler-model owners built from
64 pinned sources and two separately attributed Fenix adapter classfiles.
Its authenticated index covers 208 payloads. The registered loader builds
one language module, a semantic JVM import, six declared packages and
seven descriptor units. Its binding ledger maps the registered String
owner to the real package graph. Earlier descriptor, derived Float and
descriptor-free selected artifacts retain their profiles. Declaration
model materialization, reified type conversion and dependency linking
remain open.
[M238.2 evidence](milestone-238-2-explicit-runtime-model-graph.md)

## 2026-11-27 M238.3 registered nominal type applications

The descriptor runtime now materializes two checked class headers
in the registered graph and applies the descriptors from actual
Character and Singleton<Character> instances. The graph keeps the
original module, package and descriptor units, adds two authenticated
declaration units and binds Singleton's actual covariant Element
parameter. The isolated compiler selects three original JVM
conversion methods by their owner and signature. The descriptor
product adds four nested JVM owners, two authenticated records and
a larger exact index. The M190 and M238.2 identities remain admitted.
General class/member loading, broader descriptor conversion and the
remaining metamodel and serialization work stay open.
[M238.3 evidence](milestone-238-3-registered-nominal-type-model.md)

## 2026-11-27 M237.4 Ceylon-boxed primitive-array views

The selected runtime supplies eight Java-boxed and five Ceylon-boxed
live factories over the original primitive carriers. Native
sequence and slice operations still copy their backing. The native
catalog includes whole Byte and partial Float and Integer. Three
checked scalar protocols and their real companion outputs are
included, alongside the original alias annotation projection.

The mixed product has 205 classes and 45 resources. The eight
complete wrapper texts and the 24 deferred wrapper entries are
preserved. The complete Float, earlier selected and registered
products retain their independently pinned profiles.
[M237.4 evidence](milestone-237-4-native-ceylon-boxed-array-views.md)

## 2026-11-27 M238.4 module and package descriptor classfiles

The `--module-descriptors` runtime adds seven checked holders for the
original module and six package sources. Three existing native metadata
definitions join this profile and two unchanged model mirror interfaces join
the isolated model inputs. The loader-local graph consumes classfile facts
and resolves each module/package model object to its own holder identity.
The previous descriptor, model-only, nominal, Float and selected String
products retain their admissions.
[M238.4 evidence](milestone-238-4-binary-runtime-descriptors.md)

## 2026-11-27 M236.4 checked annotation protocols

Five original Ceylon interfaces and one complete native Java interface join
the selected product. The five Ceylon units contribute 22 checked branch
rows. The native AnnotationBearing contract keeps its original initializer
and Java slots. Bounds, defaults, self cases and the hidden reified annotated
slot are attributed separately from the Java carrier adaptation.
[M236.4 evidence](milestone-236-4-checked-annotation-protocols.md)

## 2026-11-27 M237.5 complete primitive wrapper families

All 32 wrapper-family classfiles now have an explicit generated-source
and artifact binding. The original named guards, static copies, alias
factories and iterable overrides ship together. BaseIterable inherits
the selected operations from checked Iterable and Category and
materializes snapshots of native wrapper and NativeMap cursors.
[M237.5 evidence](milestone-237-5-full-primitive-wrapper-iterables.md)
