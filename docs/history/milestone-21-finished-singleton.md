# M21 investigation — Finished and stateless source singletons

## 2026-11-16 Investigation and proposed scope

Planning started with a clean working tree at
`7571332fe4098bd38a26bf856eb042e0749e88a5`. Read AGENTS, PLAN, spec 020,
the complete relevant M20 implementation/review/P2-fix/closure record and its
handoff, the development-feedback guide, M19 §19.1 and the linked M16 source
investigation. Read the sibling architectural map and actual original sources.
M20's independently verified baseline remains **308 tests in 483.207 seconds**;
it was not rerun as planning evidence.

**Recommendation, awaiting approval:** execute the whole original Finished unit
with reusable bounded stateless source singletons, empty enumerated bases and
explicit checked string refinements. [Proposed spec](../../specs/021-finished-singleton.md)
· [Pending implementor handoff](../../specs/021-finished-singleton-implementation-handoff.md)

M20 already supplies identity and checked Identifiable forwarding. This removes
one dependency identified in M19, but it supplies neither singleton allocation
nor class ancestry nor the string getter. New probes below establish those
remaining boundaries. No compiler implementation, library adaptation, build
change or milestone closure was performed in this planning assignment.

### Concrete candidates and source dependencies

All original paths below are relative to `language/src/ceylon/language/` at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Costs are qualitative assessments of
the current implementation seams, not measured implementation schedules. Counts
are prospective gains within a stated execution domain, not claims of full API
or native runtime closure.

| Candidate | Executable caller and expected observation | Missing capabilities, cost and decisions | New original bodies / complete unchanged files; follow-on |
| --- | --- | --- | --- |
| **Finished, recommended** | `Finished end() => finished;` then `print(end().string); print(end()===end()); print(identical(end(),end()));` gives `finished`, `true`, `true`. Separate source callers must agree on the same value. | Moderate cross-layer work: trust a class/object unit, bind value and anonymous class, bounded empty abstract ancestry, singleton first-access owner, shortcut refinement and typed Object.string dispatch. M20 identity is reusable. No native body is called by its getter. Application-private/per-loader ownership needs approval. | **1 getter / 1 file**. Adds the genuine sentinel and object/refinement machinery. Iterator unions/narrowing and algorithm bodies remain separate. |
| **Select identity from functions.ceylon** | `print(identity<String>("A"));` gives `A`; `identical(identity<Ticket>(t),t)` gives true. Supplied `carry<T>` with the same executable shape already runs. | Smallest change: retain/hash/check the whole file but select one exact declaration and its metadata. Define sibling selection and source provenance explicitly; current trust is sole-method and lower inventories entire selected units. No new carrier/body operation on the M19 domain. Noop's sequenced signature remains unsupported. | **1 body / 0 files**. Opens a useful per-declaration selection path for larger originals. Lower user-language gain than Finished. Selecting a sibling must not mark it executable or bypass diagnostics in supplied user units. |
| **Whole functions.ceylon, including noop** | `String mark(){ print("argument"); return "A"; }` then `noop(mark()); print("done");` gives `argument`, `done`, and identity gives `A`. | Larger than identity alone: evaluate arguments once in order and preserve `Anything*`'s sequenced calling convention, including empty calls and admitted heterogeneous/null domains. Need a sequence/value representation and a boxing/domain policy if scalar actuals are admitted. An empty body does not authorize eliding argument effects. An empty-call-only subset is possible but a weak execution target. | **2 bodies / 1 file**, counting the empty noop body honestly. Would begin variadics/Anything transport. Not bundled into source-selection-only work. |
| **Comparison, strongest nearby whole-file alternative** | `Comparison reverse(Comparison c)=>c.reversed;` then print `reverse(smaller).string`, `reverse(larger).string`, `identical(reverse(equal),equal)` gives `larger`, `smaller`, `true`. | Larger than Finished: three real singletons, abstract base constructor parameter `shared actual String string`, super-argument sequencing/storage, formal class reference getter/refinement, `this` and cross-object getter reads. M14 state and M13 reference getters help, but current class emitter has no superclass path or abstract-class member contract. Its reversed getters do not themselves require cyclic initialization. | **3 reversed getter bodies / 1 file**, plus its parameter-backed string property and initializers. Much more useful enum operations, next step toward Comparable, but no generic compare operators or Comparable execution by itself. Prefer proving empty-base/singleton/root-slot machinery before adding super-state and class formals. |
| **Constrained generic addition: plus + Summable** | `print(plus<String>("A","B"));` should print `AB`. A source `Word` satisfying the genuine `Summable<Word>` with a real `plus` method would exercise generic dispatch rather than a String-only shortcut. | Medium/large different boundary: F-bounded `given`, self case `of Other`, real interface/member selection, generic operator dispatch and parameter/result adaptation. String's existing JVM carrier needs a deliberate operation bridge if used; this does not imply its full native implementation is available. A supplied add with the same bound fails TypeConstraintList before these later obligations. | **1 plus body / 1 plus file**, potentially the complete **declaration-only Summable file** as a separate count (zero executable bodies). Useful reusable algebraic operators, but more than adding a pin or enabling String concatenation at a known call site. |
| **Genuine Iterator on String** | Supplied `Once` returns `"A"`, then `finished`, then `finished`; type-narrowed caller prints `A`, `finished`, `finished`. | Finished plus `String|Finished`, narrowing and snapshots, actual `Iterator<out Element>` dispatch. Decide element domain and preserve null-as-data and overlap with Finished before broader admission. Do not replace the sentinel with null. | **1 Finished getter / 1 Finished file** plus a **declaration-only Iterator file**, zero original next bodies. User Once is not an original stream algorithm. Deferred until sentinel ownership is proven. |

The other inspected small-body routes do not improve the bounded choice:
`largest("A","B")` would print `B`, but its real `x!=x || y>x` body needs
Comparable/equality dispatch, a constrained generic domain, reference conditional
results and Comparison; Float's non-reflexive behavior must not be simplified
away. Potential gain is one body/file, at higher cost than the singleton step.
`if (exists b=parseBoolean("true")) { print(b); }` could print true; an equivalent
`"bad"` call's else branch should print `invalid`. The whole file
has both public and private bodies, requiring Boolean optional/ParseException
unions, switch, generalized condition lists, type narrowing and exception
construction. It could gain two bodies/one file, not merely a selected constant
branch. With `String decorate(String x)=>x+"!";` and
`String repeat(String x)=>x+x;`, `print(compose(decorate,repeat)("A"));` should
print `AA!` and could gain one compose body/one file, but its actual body calls
`flatten` and spreads a constrained Args tuple. With
`String join(String x,String y)=>x+y;`, both `curry(join)("A")("B")` and
`uncurry(curry(join))("A","B")` should yield `AB`. The curry file could gain
two bodies/one file; it also calls unflatten and constructs Tuple. These need
a matched tuple/Callable/native convention or faithful replacements of those
capabilities, not just M16's required-list currying. Their native dependency
trace in [M16 §3](../../specs/016-generic-callables-investigation.md#3-verified-upstream-bodies-and-dependency-roles)
remains relevant; no new native closure is claimed. No fresh CLI probes were
run for these last four candidates; this paragraph is source inspection.

### Fresh baseline probes

Used Windows PowerShell from the Fenix root, Temurin **25.0.4.1+1**, staged local
JARs and fresh output destinations under ignored build output. Command:

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/021-finished/investigate.py --inspect-sources
~~~

Staging exited 0, all 14 tasks up-to-date (Gradle reported 866 ms). The
[planning runner](../../specs/experiments/021-finished/investigate.py) records
30 sequential diagnostic/inspection child commands, **67.112 seconds summed
child time**, in `build/m21-plan-0268f67517/commands.json` and `summary.json`.
This is not a wrapper-through-exit suite measurement. Its optional 12 Git blob
reads are separate source inspection, outside that command/time count.
All case sources and complete diagnostics are reproducible from the script.

| Probe | Check / compile | Fresh observation |
| --- | --- | --- |
| finished | 0 / 1 | Unsupported Finished result at 1:1 and 2:1; qualified getter at 4:11. |
| supplied singleton/base | 0 / 1 | CaseTypes at 1:22 and ObjectDefinition at 2:1 fail syntax admission. |
| supplied shortcut string class | 0 / 1 | 1:17, “Only eager variable assignment is supported”. Shortcut getter is routed as a statement. |
| explicit actual string class | 0 / 1 | 1:17, “Refinement of inherited runtime members is unsupported”. Merely rewriting a shortcut would not solve dispatch. |
| original identity | 0 / 1 | 1:27, unsupported nonlocal read. |
| supplied identity-shaped carry | 0 / 0 | Actual class-directory launch exited 0, empty stderr, exact `A\ntrue\n`. Uses M19 String transport and original M20 identical; it does **not** execute original identity. |
| noop(mark()) | 0 / 1 | 2:21, callable requires a finite required positional signature. The expected argument/done trace did not execute. |
| Comparison | 0 / 1 | 1:1 unsupported Comparison; 3:11 qualified getter. |
| original plus | 0 / 1 | 1:27 unsupported nonlocal read. |
| supplied constrained add | 0 / 1 | 2:9 TypeConstraintList. This separates selection from the body/signature prerequisites. |
| supplied Iterator<String> | 0 / 1 | 3:19 UnionType; IsCondition at 10:9, 11:9, 12:9. |
| print(finished) | 0 / 1 | 1:27 unsupported finished type. Post-implementation this must still reject at stringification, not start using Java object text. |
| Finished() | 1 / not run | 1:33 abstract-class construction errors from the frontend. |

All 11 failed compilations had empty stdout and absent output destinations.
Twelve of thirteen sources passed checking; only the supplied carry control
compiled and ran. The proposed Finished/Comparison/plus/Iterator observations
remain acceptance goals, not measured executions. No prototype compiler overlay
was built and no full Gradle test suite or archival gate was invoked.

The command shape for each case was:

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java <case.ceylon>
java -cp 'cli/build/parser/lib/*' cli/compile.java --out <fresh-output> --entry run <case.ceylon>
# Only after successful compilation:
java -cp <fresh-output>/classes org.eclipse.ceylon.fenix.generated.Program
~~~

### Checked model observations and remaining implementation risk

The runner compiles and executes the read-only, same-package
[Inspect.java](../../specs/experiments/021-finished/Inspect.java) against the
staged compiler; it calls the real LanguageBootstrap. Observed:

- Finished has two declarations with exact language-package member identities.
  Its abstract base has the singleton's type as its sole case and extends Basic.
  The object's Value type is its anonymous Class; that Class extends the exact
  Finished model and is a subtype of the fresh Identifiable type.
- The two `see` literals target the actual Iterator interface. The line-21
  expression is a StringLiteral in a **refining SpecifierStatement**, whose
  synthesized declaration is `finished.string` and refined declaration is
  `Object.string`. This body has no identityHash/className/iterator call.
- functions has exactly identity MethodDeclaration and noop MethodDefinition.
  Comparison has one abstract class and three objects, all identifiable. Its
  line-25/31/37 shortcut getters refine Comparison.reversed and use This or
  BaseMemberExpression. These are real bodies, not enum-name metadata.

A focused extension to Inspect then checked direct, result-typed and inferred
Finished reads. Recompiled/executed successfully (javac 0.780 s; Java 3.921 s;
both exit 0) with:

~~~powershell
javac -proc:none -cp 'cli/build/parser/lib/*' -d build/m21-plan-0268f67517/inspect-classes specs/experiments/021-finished/Inspect.java
java -cp 'build/m21-plan-0268f67517/inspect-classes;cli/build/parser/lib/*' org.eclipse.ceylon.compiler.typechecker.semantic.Inspect
~~~

`finished.string` had receiver type `finished` and target `finished.string`.
Both `end().string` and `value inferred=finished; inferred.string` had receiver
type `Finished` and target **Object.string**. The final checked-in reader includes
this extension; rerunning the runner will include it in model.txt. The original
30-command run's model.txt predates that small extension.

Two further typecheck-only source-launch probes passed with exit 0 and empty
stderr: the exact two-case Signal caller in spec 021 (2.775 s), and this transport
caller (2.754 s). Command shape is the typecheck command above; the recorded files
are `signal.ceylon`, `transport.ceylon` and `supplement.json` in the same output
directory. These confirm frontend legality, not proposed backend support:

~~~ceylon
T carry<T>(T x) => x;
class Box<T>(shared T item) {}
Finished end() => finished;
shared void run() {
    value saved = Box<Finished>(carry<Finished>(end()));
    print(saved.item.string);
    print(not<Finished>((Finished x) => x === finished)(finished));
}
~~~

The future expected stdout is `finished\nfalse\n`.

This is why the spec requires a proven dispatch family on the receiver rather
than a blanket runtime-member permission. The original Object.string default
calls className and Integer.format(hash); it cannot serve as a fallback. An
abstract private base slot backed by every admitted case's own implementation
is a plausible representation, but production emission remains to be proved.

The local pinned language specification explains the model behavior:
`typechecker/en/modules/declarations.xml`, object declarations, describes the
distinct value/class, final anonymous class and widening of inferred types to
its supertypes; `execution.xml#toplevelinitialization` specifies first access,
module lifetime and InitializationError for cycles. These files were read from
the reference checkout only. A lazy JVM holder is suitable for the proposed
empty initialization subset; it is not a solution to general cyclic Ceylon
initialization. This source inspection motivates the explicit ownership decision.

### Compiler dependency trace

| Existing implementation | Consequence for proposed work |
| --- | --- |
| LanguageBootstrap.read; VerifiedLanguageFunction; TypecheckResult | Hash actual parser bytes; capabilities are fresh and internally constructed. Sole-method descriptor and unit inventory cannot simply accept a two-declaration class/object file. Preserve existing guarantees with a typed whole-unit capability. |
| ScalarLowering.lower and syntax gate | ObjectDefinition/CaseTypes are absent; only class/interface declarations enter the reference inventory. Selection currently scans function uses/imports and appends entire units. Add exact type/value selection, not name-based special lowering. |
| objectType / signatureCompatible / statement | Abstract/extends/cases and runtime-member refinements reject; SpecifierStatement goes to assignment. Reuse actual checked refinement metadata. |
| parents / ancestry / consume / identityValue | Parent traversal currently records satisfied interfaces only. Add admitted superclass edges; use the existing checked Identifiable subtype proof. Anonymous class remains distinct from its value and inferred base. |
| ScalarIr.ObjectType / ExpressionRegions / JavaEmitter | Current objects are interfaces or final constructed classes, without superclass/singleton-owner fields. Update reconstruction and emission coherently. Ordinary per-instance allocation is already real. |
| DeclarationVisitor / TypeVisitor / RefinementVisitor / ExpressionVisitor | Existing imported frontend constructs value/class and case relations, synthesizes shortcut Value refinements and checks identity. Reuse it; do not write placeholder semantic behavior or import the forked JVM compiler. |

M20's root stringification regression is relevant to any new reference kind.
Explicit getters can execute while print/template operands remain scalar-only.
No runtime ancestry is traversed as executable code merely because a subtype
proof uses Basic/Identifiable.

### Preservation and independence

The optional source-inspection pass compared upstream Git blob, sibling working
bytes, Fenix bootstrap bytes and staged typechecker-JAR entry for **12 files**:
Finished, functions, Comparison, Summable, plus, Iterator, parseBoolean, compose,
curry, largest, Basic and Identifiable. All four copies matched for every file.
The reproducible results are retained in the
[source manifest](../../specs/experiments/021-finished/source-manifest.json).

| Leading file | Bytes | SHA-256 |
| --- | ---: | --- |
| Finished.ceylon | 885 | `23aeb048eb7e58296ef9a49cd8f81966a363ef0d7aa0946ea6824440e1acc68e` |
| functions.ceylon | 740 | `539c100994574a4f54809584ee4ac6e3e0b99a6179c7467c9a2432d227e28c7c` |
| Comparison.ceylon | 1287 | `45b9f3b7875263e5cfef0ecf7c6f540c00a98d82e80dc1557a6cb1aaa9b4ea12` |

Only manual source inspection and the explicit optional Git/byte comparisons
read the sibling. Staging, CLI checking/compilation, the Java model reader and the
executed application use local Fenix sources/JARs/classes. There were no new
runtime inputs, dependency downloads, native adaptations or original-source
edits. No OS filesystem-read trace/network denial is claimed. Production build
paths remain unchanged; M20's clean independent distribution evidence still
applies to that unchanged implementation.

### Decision and validation status

Identity-only selection is the fallback if the user prefers the smallest change
and accepts zero new whole files. Comparison is the next stronger whole-file
candidate if super-state/formal-class getters are explicitly added to scope.
The recommendation chooses Finished's real sentinel and shared object machinery
without those additional class semantics, variadics or iterator unions.

The proposed two-case user checkpoint ensures the new mechanism is reusable;
Finished remains the only new selected library unit. Approval must cover private
application/loader ownership and explicit string dispatch on proven refinements.
Cross-application common ownership, effectful/cyclic initialization, general
inheritance, individual-body library selection and Iterator element semantics
remain unresolved. Public library APIs and implementation bytes are unchanged.

Planning uses focused probes only. Future implementation must extend the existing
suite, freeze inputs and use one timed clean offline check/staging command under
600 seconds. [Feedback record](development-feedback.md#2026-11-16-m21-planning-probes)
keeps the planning measurements separate from the 308-test completed baseline.
The spec and handoff are **proposed**, not accepted, implemented or independently
reviewed. The next action is the user's scope decision.

## 2026-11-16 Planning-document verification

`git -c core.whitespace=cr-at-eol diff --check` passed. A focused Python check
resolved local file targets in all seven affected Markdown documents, checked
fence pairing, parsed the planning runner and validated the twelve source-manifest
records. No missing file target or syntax error was found. Git status contains
only PLAN/history/spec/probe artifacts; compiler, library, build and maintained
test sources remain unchanged. These checks validate the planning deliverables,
not proposed M21 execution or implementation completion.

## 2026-11-16 Implementation and review authorization

The user accepted spec 021 for implementation, including its bounded source
singletons, empty enumerated bases, explicit string refinements, unchanged
Finished unit and private per-application/per-loader ownership. The user requested
a Sol Medium implementor followed by an Astra Medium reviewer. Review must either
approve the implementation or provide concrete Sol Medium fix instructions; fixes
return to review. At most three review rounds are authorized before stopping for
user assistance if findings remain. No commit or milestone closure is implied.

Earlier proposal-status statements above preserve the investigation history.
The accepted spec and implementor handoff now govern implementation.

## 2026-11-16 Implementation candidate

The bounded source checkpoint compiled and printed `stop\ngo\ntrue\nfalse\ntrue\n`
from the exact two-case Signal input. The compiler inventories the singleton's
value and anonymous class separately. A checked case edge supplies an ordinary
JVM superclass. A checked shortcut or explicit String implementation supplies
a virtual slot on its concrete receiver, and the enumerated base gets an
abstract slot only when all cases implement it. The existing state path supports
a shared actual String constructor parameter on an ordinary class. The
scalar-only print/template check remains in force.

The Finished unit now executes through the same lowering. The checker verifies
its parser bytes and attaches both declarations only as a whole-unit
capability. Resolved uses and named imports select that unit by declaration
identity. Fresh ordinary and prepared models, source-name impersonation,
distinct user homonyms, unused definitions and partial case coverage have
focused tests. Missing, changed and swapped Finished resources fail bootstrap.

The single clean offline check and staging passed **315 tests in
437.2614607 seconds**, wrapper exit **0**. All 618 input hashes match before
and after. The [development feedback record](development-feedback.md#2026-11-16-m21-clean-completion-validation)
has commands, environment and coverage totals. The full test task executed
the relocated distribution fixture with all 28 M19/M20/M21 output lines,
including the original getter, from classes and from an executable JAR.

The separate exact oracle used copies of the five staged JARs and
`cli/compile.java` with the working directory
`build/m21-validation/oracle/`. Commands from that directory:

~~~powershell
java -cp 'lib/*' compile.java --entry run --out application oracle.ceylon
java -cp application/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file application.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C application/classes .
java -jar application.jar
jdeps --print-module-deps application.jar
~~~

Both launches exited 0 with empty stderr and exactly `finished\ntrue\ntrue\n`
(normalized line endings). The executable JAR requires `java.base`. The
archived javap listing shows `Program$$t1.$instance` reading its holder's
`$value` and the holder allocating exactly one `Program$$t1`, the final
subclass of the abstract `Program$$t0`. The caller uses `invokevirtual` on the
abstract base slot. The generated return at line 13 maps to original
`Finished.ceylon:21:15`. The dedicated test verifies concurrent first access
from separate generated callers in a fresh loader and repeat access after
initialization. Both independent compilations and their loaders have distinct
instances.

The pinned upstream Git blob, Fenix bootstrap resource and fresh staged JAR
entry match exactly at 885 bytes and SHA-256
`23aeb048eb7e58296ef9a49cd8f81966a363ef0d7aa0946ea6824440e1acc68e`.
No library API, library source, native code or runtime dependency changed.
The production Gradle and Java paths contain no sibling checkout reference.
The isolated compiler and applications used only local staged/JDK inputs.
Only the separate explicit Git byte comparison read the sibling; no OS access
trace or network-denial test was performed. The retained logs, bytecode, source
map, pin evidence and CLI command arrays are under `build/m21-validation/`.

The implemented total is **five executable original bodies and five complete
unchanged files** within admitted domains. The
[independent review handoff](../../specs/021-finished-singleton-review-handoff.md)
lists seams and probe targets. Independent review and milestone closure are
pending.


## 2026-11-16 Independent review round 1

**APPROVED / NO ACTIONABLE FINDINGS** within accepted spec 021. Reviewed the
candidate against baseline `7571332`; no production or test changes were made
by review. Milestone closure and commit remain separate, pending actions.

Verified all 618 frozen input hashes and byte-identical before/after manifests
(SHA-256 `5A4FC95673595640C1FB9647A758AFA3464C844299608424BB27A186C7699F0D`).
The only unignored non-Markdown files outside that manifest are the three M21
planning investigation artifacts under `specs/experiments/021-finished/`, not
build inputs. Recounted current XML reports: CLI 37, JVM 171, typechecker 107;
315 total, zero failures/errors/skips. The clean log records all 26 tasks
executed and timing records exit 0 in 437.2614607 seconds. Staged project JARs
match their build JARs, and their class entries match compiled class directories.
Reused this matching completion evidence; no full suite was rerun.

Inspected fresh checked capability creation on ordinary/prepared routes,
whole-unit selection by declaration identity, aliases/type uses, homonyms,
source-label escaping, metadata owner locality and missing/changed/swapped byte
rejection. Public result construction cannot attach the capability. Original
function capabilities retain their existing verification. Compared the pinned
upstream Git blob, bootstrap resource and staged resource: all 885 bytes match
SHA-256 `23aeb048eb7e58296ef9a49cd8f81966a363ef0d7aa0946ea6824440e1acc68e`.
No original library resource changed from baseline; attribution is retained.

Traced the checked base, anonymous class, singleton value and Object.string
refinement through IR to the private abstract base, final case, private
constructor/accessor and separate lazy holder. The exact oracle has one instance
allocation path and virtual base-slot dispatch to original line 21's mapped
expression. Existing integrated evidence covers concurrent first access from
two callers, repeated access and independent compilations/loaders, alias reads,
ordered effects, short-circuiting, generic storage/original callable transport,
class/JAR execution and java.base-only jdeps. Reviewed full declaration admission
and pre-emission/publication guards, scalar-only print/templates, partial-case
string rejection, dependency binary collisions and existing M20 regressions.

Executed eight additional focused staged-CLI compilations from the Fenix root
on the same JDK 25, sequentially. Five successful programs ran with exit 0 and
empty stderr: direct string access on the refined case of a partially refined
base (`stop`), generic constructed-class string refinement (`box`), singleton
own-member/string navigation plus scalar property (`stop`, `3`), identity for
an enumeration without string refinements (`true`), and repeated shortcut getter
calls preserving effects (`effect`, `result`, `effect`, `result`). Three unused
unsupported declarations independently exited 1 with located diagnostics, empty
stdout and no output directory: generic singleton member, reference-valued
singleton getter, and non-string shortcut refinement. These probes add evidence,
not maintained test count or a new validation gate.

Sources, exact command arrays, streams and verification summary are retained in
`build/m21-review-r1/`. Reproduce a case using this command shape, with a fresh
output destination:

~~~powershell
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/m21-review-r1/partial-direct-repeat --entry run build/m21-review-r1/partial-direct.ceylon
java -cp build/m21-review-r1/partial-direct-repeat/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Build/source inspection shows no new runtime or sibling-checkout dependency.
Only explicit provenance verification reads the sibling Git blob; no OS access
monitor or network-denial claim is made. No accepted semantic/ownership boundary
needs widening, and no Sol fix round is requested.

## 2026-11-16 Milestone closure

The user authorized closure and commit after Astra Medium approved the Sol Medium
implementation in review round 1 with no actionable findings. M21 is closed
within accepted spec 021: bounded stateless singleton cases, empty enumerated
bases, explicit checked string refinements and the whole unchanged Finished
unit. Five original bodies/files execute within their admitted domains.

Closure reuses the independently verified single clean offline completion run:
315 tests in 437.2614607 seconds, exit 0, zero failures/errors/skips, 618 unchanged
frozen inputs, plus eight focused reviewer probes. Original source bytes, mapped
getter execution, singleton ownership and standalone class/JAR evidence are
recorded above. No new full suite is needed for the subsequent documentation-only
README and typechecking-guide changes; both documented typechecker examples ran
successfully. The commit includes implementation, tests, provenance, planning and
review evidence, and the requested documentation improvements.

General initialization, common ownership across separately compiled applications,
individual-body selection and Iterator semantics remain separate design decisions.
No further implementation milestone is authorized by this closure.
