# 010: inherited computed interface properties

Status: **COMPLETED AND CLOSED** after independent review and explicit user
closure authorization on 2026-11-01. M1–M10 are completed and closed. This is a bounded continuation of roadmap
R2, not approval of all R2, a library ABI or library/runtime imports.
See the [investigation](010-interface-properties-investigation.md) and
[dated evidence](../docs/history/milestone-10-interface-properties.md).

## 1. Outcome and approved decisions

An interface computes `empty` from its formal `size`. Different concrete classes
provide size; another exactly overrides empty. Inherited methods and getters
observe that override through the original object, on concrete and interface
receivers. Every executed source read invokes its getter once, preserving effects,
ordering, short circuiting and abrupt completion.

The user approved these decisions together on 2026-11-01:

1. **Direct, expression-bodied shared scalar getters**, both Ceylon `default`
   and non-default implementations, with exact class actual refinements. Existing
   formal getters and M9 method behavior remain. No interface-parent edges,
   bridges, new state or initialization capability.
2. **Extend M9's ordinary Java defaults in the private application representation.**
   A getter is a zero-argument virtual function using the existing dispatch slot
   and explicit body kind. Helpers/forwarders would add selection, inventory and
   mapping work without solving a prerequisite for this direct-only scope.
   No permanent library calling convention is selected.
3. **Accept this as compiler progress, with zero newly demonstrated complete
   unchanged library implementation closures.** The application is synthetic;
   no library bodies are imported, pruned, extracted or rewritten.

These decisions authorize implementation within this contract; routine details
do not require renewed approval. The explicit approval is recorded in
[history §10.2](../docs/history/milestone-10-interface-properties.md#102-user-approval-2026-11-01).
If a new prerequisite would expand this boundary, report concrete alternatives
and tradeoffs before implementing that expansion. Investigation found no such prerequisite.

## 2. Exact executable boundary

All M1–M9 admitted behavior remains, including formal-interface properties,
direct inherited methods, required arguments, nullable method transport and
ordinary source reference transport where already permitted.

| Area | M10 addition or preserved rule | Excluded |
| --- | --- | --- |
| Interface getter | Top-level non-generic interface, `shared T p => expression;`, with or without `default`; explicit T is Integer, Boolean or String | Block getter, eager `=`, setter, `variable`, `late`, native, private/local/inner member; reference or nullable property result |
| Formal getter | Existing `shared formal T p;` | A formal body is a frontend error, not a new executable form |
| Class actual | Existing expression-bodied class getter or shared immutable required constructor property, exactly implementing a formal or overriding a default | New eager body state, initializer statements, superclass, abstract class, shorthand refinement statements, generalized signature adaptation |
| Signature | Same existing non-null scalar kind after semantic checking, zero getter parameters; keep refinement identity and source implementation distinct | Covariant reference results, optional-result adaptation, boxing or bridges. No change to existing Boolean representation |
| Body | Existing admitted expressions, including calls to admitted functions, methods and explicit local Java utilities; reads of formals, inherited getters and this | New expression forms, closures, arbitrary runtime members, property callable references, `super`/outer receivers |
| Satisfaction | Class directly satisfies one or more admitted interfaces; disjoint members, existing formal-only cases and empty interfaces remain | Interface-parent edges, diamonds, re-abstraction, interface actual refinements, arbitrary same-name merging |
| Annotation aliases | Resolve shared/formal/default/actual through the existing frontend and language declaration identities | Spelling-based admission or allowing default on unrelated declarations |

Constructor-property overrides of default getters reuse M8's existing storage and
construction rules; they do not introduce interface storage or a new initialization
model. `default` marks overridability, not default arguments. Every M9 exclusion,
including defaulted/sequenced calls even with all arguments supplied, remains
unless this specification expressly changes it.

General generics/reification, interface hierarchies, mutable properties/setters,
reference-valued/nullable properties, block getters, stored interface state,
superclass inheritance and initialization are separate increments. No dependency,
subproject, runtime option, `.car`, CMR, JBoss Modules, compiler fork, implicit
artifact lookup, JPMS mapping or reusable binary metadata is added.

## 3. Identity, dispatch and evaluation contract

Register the complete source graph before lowering bodies or uses, as M9 does.
Use the frontend Value declaration and `getRefinedDeclaration()` identity for
dispatch families; never merge members solely by spelling. Preserve source owner,
implementation identity, root slot, result kind, body kind and location. A getter
with a constant expression is implemented, not abstract or stored state.

Reuse `ScalarIr.Function`: no getter-specific IR hierarchy is necessary. Formal
properties use ABSTRACT; default interface getters use OVERRIDABLE; non-default
interface getters and class actuals use IMPLEMENTED. Both interface implementation
kinds emit ordinary Java `default` zero-argument methods. The frontend must reject
illegal overriding of Ceylon non-default members before Java emission; Java alone
does not enforce that distinction.

An inherited body executes on the original object. Its lexical `this` type is
the declaring interface. Unqualified and explicit-this reads are virtual getter
calls; class overrides win inside inherited methods and other getters. No body
copying into implementors, receiver substitution, eager evaluation or memoization.
An inherited getter may call an inherited method which in turn reads an overridden
getter. Returning this through an M9 method preserves object identity.

Each evaluated source property occurrence produces one zero-argument call.
`item.size+item.size` performs two reads; `receiver().empty` evaluates receiver
once, then the getter once. Preserve left-to-right operands and method arguments,
short circuiting, and failure: an exception in receiver/getter/earlier operand
prevents later work. Repeated reads may return different values. An explicit
local snapshot evaluates its initializer once; subsequent local reads do not
rerun the getter. No purity assumption is permitted.

`stateScalar()` and exact signature validation remain authoritative. Admit all
members and bodies even without an implementor, with no caller, or when every
implementor overrides the body. A rejected declaration must not cause missing
bindings or internal errors at earlier/later uses. Preserve whole-batch admission
before emission and publication; do not prune unused unsupported members.

Reuse existing source-map granularity: generated getter declaration/return lines
map to their interface declaration/body source; generated statements containing
reads map to the caller's source, including separate packages and aliases. Check
specific 1-based source coordinates, not just the presence of a filename. Do not
claim expression-level runtime stack remapping beyond current source-map support.
No new binary is expected; continue inventorying every generated nested type and
registering referenced types before emission. Keep generated names isolated from
source spellings and hostile explicit Java dependency names.

## 4. Canonical future production acceptance

Use the exact four-file [candidate](experiments/010-interface-properties/candidate/)
and [29-line oracle](experiments/010-interface-properties/candidate.expected.txt):

- `api/Sized.ceylon`: formal size; default empty, doubled and caption; non-default
  occupied and throughMethod; inherited observed, describe and self methods.
- `impl/Items.ceylon`: Zero traces every size evaluation; Full uses an immutable
  constructor size; Special exactly overrides Boolean, Integer and String getters.
- `other/Sized.ceylon`: same-spelled unrelated interface/getter identity control.
- `app/run.ceylon`: aliases, concrete/interface references, inherited dispatch,
  receiver effects, repeat reads and short circuiting.

The exact future Fenix output must match the oracle. In particular zero.doubled
prints `read:zero` twice; repeated empty reads are separate; Special.observed and
view.observed each print `override:empty` once; occupied and throughMethod observe
the same override; no `read:special` occurs. The receiver marker precedes the
getter effect. Skipped Boolean branches cause no read.

Today the real frontend accepts the candidate and M9 rejects it. The handwritten
Java prototype is a representation control, not production acceptance. During
implementation add a **separately named production runner**; retain baseline probes
with their historical expected rejection.

Future production acceptance must:

1. Copy the staged compiler distribution and exact source files into a fresh
   evidence directory. Compile with explicit source root, `app::run` and new
   output paths in forward/reverse operand order. Also permute declaration/member
   order within files, retaining imports first. Compare behavior, not unstable
   allocated slot numbers or byte-identical Java text.
2. Run generated class directories and executable ordinary JARs in separate JVMs,
   including all generated nested classes, with a fresh working directory/home.
   Require exit 0 and the exact oracle after newline normalization. Require
   java.base-only dependencies without compiler JARs or a Ceylon installation.
3. Check IR: formal/implemented/overridable getter kinds, shared slot but distinct
   implementation identities for class refinements, lexical receiver types,
   fresh identities on repeated checks, and one `memberCall` per read. Inspect
   generated defaults, matching long/boolean/String descriptors and absence of
   bridge/helper/state inventions. Assert self returns the actual instance through
   a focused generated-artifact Java identity check.
4. Exercise constructor-property actual overriding a default, class computed
   actual overriding a default/formal, unused valid getters, multiple disjoint
   interfaces mixing methods/getters/formals, all three property types, aliased
   annotations and same-spelled declarations in different packages.
5. Use an explicit local Java utility whose successive reads trace and return
   different values. Two reads of one inherited getter must observe both values
   in order; a local snapshot must observe only one. Exercise arithmetic,
   concatenation, conditions, method arguments, and short circuiting using the
   existing expression boundary. Include effectful receiver construction and
   a second object read from an inherited body so receiver identity cannot be
   confused with lexical this.
6. Compile [throwing/run.ceylon](experiments/010-interface-properties/throwing/run.ceylon)
   with the locally compiled Effects utility as an explicit dependency. Run
   variants for direct/interface read, pair, inherited observe and throwing
   receiver. Require nonzero runtime exit, `FAIL` exactly once, the expected
   `IllegalStateException: getter-failed`, and no `LATER`/`AFTER`/later-argument
   output. Add a throwing computed default body and a throwing class default
   override, not only a throwing formal implementation. Skipped reads must not
   throw. No exception syntax or handling expansion is required.
7. Assert source-map coordinates for getter definitions/returns, class overrides
   and calling statements in separate files. Repeat generated binary collisions
   with directory/JAR dependencies and hostile `java`, `org`, String, Program and
   generated-looking names. Preserve dependency rechecks and isolated javac
   classpath/sourcepath/processor/module settings and nonreplacing publication.

## 5. Negative and semantic coverage

For each semantically valid excluded family, include declaration-only/unused
cases, reads in unused functions, and a mixed batch with a valid runnable entry.
Test uses preceding/following declarations, both source operand orders, concrete
and interface receivers where meaningful. Include an unsupported getter body
with no implementor and with all implementors overriding it.

| Neighbor | Required example/coverage |
| --- | --- |
| Interface graph | Empty parent edge, inherited getter through child, shared-root diamond, competing defaults and explicit resolution; no graph capability hidden in a scalar getter |
| Property shape | Interface and class block getters, nullable String/Integer/Boolean and reference results, mutable formals/actuals, setters, private getter, inferred unsupported shape, property callable use |
| Signatures | Legal covariant reference property refinement, nullable-to-non-null refinement; reject declaration and safe uses without bridges or accidental scalarization |
| Initialization | Interface eager `=`, class eager body value, initializer effects, late state, singleton, superclass, abstract class and super access |
| Generic/other syntax | Generic interface/getter receiver, type arguments, local/inner types, reified/type/metamodel operations, closure/tuple expression in unused or always-overridden getter |
| M9 neighbors | Defaulted/sequenced methods called from a getter with omitted and supplied arguments, callable methods, named/spread calls, runtime imports and broader Java loading |

Some examples are frontend-illegal or syntax-gated: record the actual boundary
instead of requiring a later pass to run. `shared Integer size=0` in an interface,
for example, must retain frontend rejection if semantic checking is reached.
For valid execution exclusions require located UNSUPPORTED, exit 1, no artifacts,
no emission or publication. For original-syntax exclusions require that gate's
located diagnostic and make no claim that frontend semantic analysis ran.

Test admitted-syntax semantic errors independently: missing formal implementation,
missing actual, wrong type, formal body, formal+default, bodyless nonformal
property, illegal non-default override (including annotation aliases), immutable
assignment, inaccessible member, invalid this, and unrelated same-spelled defaults
with/without an explicit class actual. Preserve original semantic diagnostics and
exit 1. Do not let a widened getter gate mask these checks or ask javac to resolve
source-language conflicts. Existing source/dependency input errors retain their
established categories.

API rejection tests install fail-fast emitter/publication hooks and require
empty artifact inventories. CLI tests require empty success stdout, located
file/line/column stderr, no destination or staging residue and no exit 3/internal
failure. Do not demand a use-site error for every already diagnosed declaration;
require clean rejection at every use ordering, and preserve existing precise
defaulted/sequenced invocation diagnostics before arity assertions.

## 6. Approved implementation sequence

1. Add dedicated production property tests, identity/body assertions and negative
   batches first. Classify which M8/M9 negatives become positives: the old
   `interface ... { shared String name => ...; }` rejection and M9 computed-getter
   families must move to real positive coverage, not be silently deleted. Keep
   historical investigation expectations separate.
2. Extend only attribute admission/lowering initially: choose annotation allowance
   by owner, preserve formal-without-body handling, accept only lazy expressions
   for implemented properties, and assign the existing correct BodyKind. Reuse
   exact scalar checks and virtual property operations. No new IR structure or
   emitter branch is expected; change one only if tests expose a concrete need.
3. Verify Zero/Full and class overrides, then getter-to-getter/method dispatch,
   aliases, order permutations, effect counts, changing results and exceptions.
   Inspect source maps, inventory and descriptors on real emitted artifacts.
4. Execute the separate copied-distribution production matrix, all rejection
   hooks, and relevant object/M9/CLI/dependency regression suites. Finish with
   clean offline check/prepareCompiler and existing scalar, Java interop,
   nullable-text, loops, reference-object and M9 production acceptances. Record
   executed counts and limitations; implementation and independent review remain
   separate steps.
5. Update implemented usage only after successful implementation validation.
   Record independent review before requesting milestone closure. No commit or
   closure is authorized by this implementation approval.

Deferred questions: interface effective-member selection/re-abstraction and
diamonds; generic/substituted getter signatures and bridges; block getters and
new property result kinds; initialization; the matched library/native-source ABI.
They need later decisions, not answers to implement the recommended direct scope.
