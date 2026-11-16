# M24 investigation — comparison operators on source classes

## 2026-11-16 Proposal awaiting approval

Baseline `62192a13e6650146da8441b27e63a5b2fe83ba58`, initially clean. M23 closed after round 2 with twelve original bodies in seven complete unchanged files. Its clean 328-test run took 581.3234559 s, leaving 18.6765441 s of the 600 s budget. This investigation used the staged M23 compiler for focused checks and a named-call execution control. [M23 closure](milestone-23-comparable.md#2026-11-16-milestone-closure) · [M24 proposal](../../specs/024-comparison-operators.md) · [Implementor handoff](../../specs/024-comparison-operators-implementation-handoff.md).

| Candidate and observable outcome | Requirements, relative cost and follow-on |
| --- | --- |
| **Exact source-reference operators**. `(viewed(low) <=> high).reversed.string` gives larger. An override of `smallerThan` is observable through `<`. | Smallest coherent continuation of M23's ordering protocol. Bind five existing syntax nodes to the real virtual members using checked operand types and the existing argument adaptation. Reuses Comparable's four original defaults and Comparison case objects, with zero new bodies or files. Provides the operator needed inside later ordering algorithms. |
| **Original smallest and largest**. For source ranks low/high, `smallest(low,high)===low` and `largest(low,high)===high` must both be true. | Two new executable bodies in two complete files, with meaningful tie/identity and non-reflexivity behavior. Both require `given Element satisfies Comparable<Element>`, value inequality `x!=x`, short-circuiting, open-parameter ordering and reference-valued conditional results. Direct probes isolate three additional current rejections. The returned object and equality effects prevent folding the non-reflexivity branch away. Scalar instantiations would add further representation work. Larger than the proposed operator prerequisite. |
| **Original increasing/decreasing**. A generic natural-order comparator returns smaller or larger for the same pair, depending on direction. | Constrained generic dispatch and `<=>` suffice for the two simple functions, but each sits in a four-function unit. Whole-unit execution also needs curried projection functions and Entry key/item access. Selecting only two declarations expands the trusted-source selection policy. Opens sort callbacks, without yet executing sort or Iterable. |
| **Native Integer three-way comparison**. `(1 <=> 2).string` gives smaller with no user class. | A narrow long comparison could return the canonical cases using existing representations. The original Java implementation references its own generated singleton accessors, a different calling convention from M22's private per-application holders. A compiler intrinsic would demonstrate an operator, with zero new original bodies; executing the native unit requires real linkage/packaging decisions. This alternative helps primitive-only callers and leaves user-defined order and overrides untouched. |
| **Original Iterator over String**. A user Once can yield A, finished, finished. | Finished already executes. Iterator is a covariant interface with a formal `Element|Finished next()`; implementation and consumption need union transport, narrowing after one evaluation, a disjoint element-domain rule and the verified whole unit. This would add one declaration-only unit and zero original algorithm bodies, and prepare explicit iteration. General Iterable/stream loops and null/Finished overlap would need further work. |

The original pair and the native route offer different immediate results. Source-reference operators reuse the working original protocol without taking on equality, source selection, native calling conventions or iterator representation in the same milestone.

### Dispatch evidence from pinned source

Inspected the sibling checkout at `060c4faecbcf0f334565832354683b4bb1d31e2c`. Its language spec table under `equalitycomparison` uses `lhs.compare(rhs)` for the three-way operator, compares the result to smaller/larger for the strict forms, and negates the opposite case for the inclusive forms. The table gives the value definitions and does not discuss side effects of a refining predicate in those rows. In the original JVM compiler the non-scalar transformation calls the named method selected for the operator. The JS generator also emits the corresponding predicate call for non-native operands. Both routes support the proposal's particular dispatch decision by source inspection. Neither legacy compiler was executed. [Language spec](https://github.com/eclipse-archived/ceylon/blob/060c4faecbcf0f334565832354683b4bb1d31e2c/typechecker/en/modules/expressions.xml) · [JVM operator mapping](https://github.com/eclipse-archived/ceylon/blob/060c4faecbcf0f334565832354683b4bb1d31e2c/compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/Operators.java) · [JVM call construction](https://github.com/eclipse-archived/ceylon/blob/060c4faecbcf0f334565832354683b4bb1d31e2c/compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java) · [JS operator lowering](https://github.com/eclipse-archived/ceylon/blob/060c4faecbcf0f334565832354683b4bb1d31e2c/compiler-js/src/main/java/org/eclipse/ceylon/compiler/js/Operators.java).

The M23 typechecker already checks the left supertype against the language's Comparable declaration, checks assignability of the right operand to its applied argument, and types the result as Comparison or Boolean. The JVM scalar lowerer separately rejects CompareOp in its syntax pass and restricts relational BinaryExpr to Integer. Its named protocol call already performs checked input adaptation and emits a virtual MemberCall, for which expression sequencing places the receiver first. Read the original bodies and declarations in the bundled bootstrap resources (`Comparable`, `Comparison`, `smallest`, `largest`, `byIncreasing`, `byDecreasing`, `Integer`, `Iterator`) and the original Java `language/runtime/ceylon/language/Integer.java`. Inspection of upstream source for this investigation is independent of staged Fenix execution.

### Executed baseline

Windows, Temurin 25.0.4.1+1-LTS, Gradle wrapper 9.2.1. From the repository root:

~~~powershell
git rev-parse HEAD
git status --short
git -C ../ceylon-eclipse rev-parse HEAD
java -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
~~~

Staging exited 0 with all 14 actionable tasks up-to-date. For each named fixture below, the source checker and compiler were invoked separately with a fresh output path. The artifacts and captured streams are local under ignored `build/m24-investigation-62192a1/`. Use a fresh directory or suffix when replaying a successful compile.

~~~powershell
$p = 'build/m24-investigation-62192a1'
$id = 'operators'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/$id.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/$id-out" "$p/$id.ceylon"
# Successful named-call control
java -cp "$p/named-out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$p/named.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$p/named-out/classes" .
java -jar "$p/named.jar"
jdeps --print-module-deps "$p/named.jar"
~~~

| Fixture | Source check / compile exit | Observed M23 result |
| --- | --- | --- |
| operators | 0 / 1 | Exact proposed caller, first rejected at 16:12, CompareOp. |
| named | 0 / 0 | Class-directory and JAR launches both exited 0 with empty runtime stderr and identical 13-line stdout (the oracle in the spec). Creating the JAR and running jdeps succeeded; dependencies were java.base. |
| relations | 0 / 1 | Exact interface receiver and concrete right operand, 9:45, binary operands must have the same scalar type. |
| extrema | 0 / 1 | First call at 9:60, only local scalar reads supported. The deeper algorithm requirements come from the original two files and the next three independent probes. |
| bound | 0 / 1 | 1:1, constrained generic top-level function outside the admitted shape. |
| equality | 0 / 1 | 9:26, unsupported scalar operator operands for reference inequality. |
| select | 0 / 1 | 9:41, conditional branches require matching primitive or text carriers. |
| native / string | 0 / 1 each | Integer three-way CompareOp at 1:26; String relational operands at 1:25. |
| within | 0 / 1 | Distinct WithinOp at 9:25. |
| iterator | 0 / 1 | UnionType at 1:86 and IsCondition at 1:203. |
| wrong / look | 1 / 1 each | Wrong-class right operand at 9:41 (Other is not assignable to Rank); a structurally similar Order protocol at 3:26 (Item is not a subtype of Comparable). |
| scalar | 0 / 0 | Class launch exited 0, printed true / false / true / false; no Comparable or Comparison resource row in source-map.tsv. |

All twelve rejected compile attempts left their destination absent. Fourteen probes were checked and compiled in total. No operator program on the proposed reference domain ran on M23; the executable oracle comes from its named calls. No implementation, full suite timing or M24 validation is claimed.

### Recreating the fixtures

`operators` is the exact [specification caller](../../specs/024-comparison-operators.md#executable-example). For `named`, leave its declarations unchanged and translate its six operator occurrences to their virtual calls per the spec table, preserving operands and evaluation order. In particular the first becomes `print((viewed(mark("left",1)).compare(mark("right",2))).reversed.string);`. For `relations`, `extrema`, `equality`, `select`, `wrong` and `within`, prepend exactly the first eight lines of the spec caller (the Rank class) to the corresponding snippet. All other snippets stand alone. Headings beginning with # delimit files and are omitted from the source.

~~~text
# relations
Boolean test(Comparable<Rank> x, Rank y) => x < y; shared void run() {}

# extrema
shared void run(){ value a=Rank(1); value b=Rank(2); print(smallest(a,b)===a); print(largest(a,b)===b); }

# bound
T first<T>(T x,T y) given T satisfies Comparable<T> => x; shared void run() {}

# equality
Boolean reflex(Rank x)=> x!=x; shared void run(){}

# select
Rank pick(Boolean b, Rank x, Rank y) => if (b) then x else y; shared void run(){}

# native
shared void run(){print((1 <=> 2).string);}

# wrong
class Other(){} shared void run(){print(Rank(1) < Other());}

# string
shared void run(){print("A" < "B");}

# iterator
class Once() satisfies Iterator<String> { variable Boolean first=true; shared actual String|Finished next(){ if(first){first=false;return "A";} return finished; }} shared void run(){value it=Once(); if(is String x=it.next()){print(x);} }

# within
shared void run(){print(Rank(1)<=Rank(2)<Rank(3));}

# look
interface Order<in T> given T satisfies Order<T> { shared formal Comparison compare(T other); }
class Item() satisfies Order<Item> { shared actual Comparison compare(Item other) => equal; }
shared void run(){ print(Item() < Item()); }

# scalar
shared void run(){print(1<2);print(2>2);print(1<=1);print(1>=2);}
~~~

## 2026-11-17 Approved implementation and validation checkpoint

The user approved spec 024 on 2026-11-16, including the original backends' named
virtual dispatch policy, and requested implementation, validation and independent
review under milestone-workflow defaults. Baseline is closed M23,
`62192a13e6650146da8441b27e63a5b2fe83ba58`. Current phase: implementation
validation, before independent review round 1. No staging, commit or closure.

ScalarLowering admits CompareOp syntax and binds all five operator nodes to the
invocation-owned original Comparable declaration. It verifies the particular
concrete direct self-application, exact receiver view and exact right operand
before adapting the input to Object. The original root slot becomes a normal
MemberCall carrying the caller location. Existing expression regions and Java
emission retain evaluation order, laziness and virtual refinement dispatch.
Integer relational lowering retains its scalar path. No original-library file,
API, native implementation, dependency or public ABI changed; the M23 count stays
seven complete unchanged original files and twelve executable bodies.

GenericReferenceCompilerTest adds a single compiled operator application with
twelve truth cells, three singleton identities, alias/interface views,
receiver/argument trace, four printing predicate overrides, false-AND and true-OR
skipped effects. Original Comparable lines 98/104/110/116 remain mapped.
Superseded operator negatives become positives; unused String relations, Integer
three-way, WithinOp, wrong-class operands and lookalike protocols remain rejected.
The standalone Integer-relations selection control omits both original units.
The existing CLI comparable fixture retains named-call output and appends the
exact spec's thirteen-line contiguous oracle, sharing class/JAR, java.base and
publication checks.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --offline --console=plain
~~~

Passed exit 0, wrapper reported 47 seconds, 12 tests, zero failures/errors/skips;
XML test time 36.076 seconds. Log: build/m24-focused-jvm.log. Environment:
Windows, JDK 25, Gradle 9.2.1. Initial sandbox execution failed on the existing
Gradle wrapper lock; the escalated rerun passed. CLI escalation calls were
interrupted while pending; coordinator owns remaining validation.

Code/build/tests/fixtures frozen: 628 non-Markdown inputs, SHA-256
`eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89`,
in build/m24-validation/inputs-before.json. Read-only helper:
`python build/m24-manifest.py freeze` (or after/all). Completion and independent
review remain pending.

## 2026-11-17 M24 clean completion

The final frozen M24 candidate passed the single clean offline completion:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Coordinator timed wrapper invocation through exit: **516.5960156 seconds**,
exit 0, all 26 actionable tasks executed. Windows ESPERANZA, Temurin
25.0.4.1+1-LTS, JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, Gradle wrapper 9.2.1.
This regenerated and compiled outputs, freshly executed all participating tests,
ran the real CLI and packaged applications, and staged the compiler. Totals:
**329 tests** (CLI39/JVM183/typechecker107), zero failures, errors or skips;
83.4039844 seconds below the strict 600-second budget.

The preceding focused CLI command
`.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain`
passed exit 0, wrapper 8s, command wall 8.7836s, one case, test time 6.565s,
zero failures/errors/skips. Class-directory and executable-JAR outputs include
the unchanged named-call block followed by the exact 13-line operator oracle;
java.base and publication checks pass through the maintained test.

Both completion manifests match all 628 non-Markdown inputs, SHA-256
`eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89`.
There are no non-Markdown additions or deletions. Compared with final M23 XML,
all 328 testcase identities remain, with exactly one new combined operator case.
The prior operator rejection expectations were intentionally promoted to
positive coverage and independent unsupported controls retained; no unrelated
coverage was removed. Evidence under build/m24-validation/: completion.log,
completion.json, inputs-before.json, inputs-after.json, counts.json,
test-identifiers.json, test-identifier-delta.json and per-module copied XML.
The read-only manifest script is build/m24-manifest.py; final all-file inventory
is candidate-files.json, generated after documentation. No original library/API,
native code or production dependency changed; compiler/build inputs contain no
new sibling-checkout access. Current phase: ready for independent review round 1,
without closure, staging or commit.

## 2026-11-17 Independent review round 1

**APPROVED in round 1. M24 is awaiting user closure.** The reviewer checked the
working tree against closed M23 `62192a13e6650146da8441b27e63a5b2fe83ba58`.
Independent path enumeration and byte hashing matched all 758 reviewed paths
in `build/m24-validation/candidate-files.json` (SHA-256
`0c34ba1d81311481ef09cc7a83a6bd0ec0df7bda667dd2807e27d0a8d1820927`).
Both completion manifests matched the same 628 non-Markdown inputs (SHA-256
`eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89`).
The all-file inventory predates these review notes.

Inspection traced the verified interface identity, direct self-application and
exact operand checks, erased argument boundary, and all five virtual slot
bindings. The original library sources and native/build dependencies match
M23. The reviewer reused the matching 516.5960156-second clean run, checked the
26 executed tasks and recounted all archived XML results. CLI 39, JVM 183 and
typechecker 107 passed with zero failures, errors or skips. The XML retains all
328 prior test identities and adds the operator execution case. The existing
CLI test executes both class-directory and executable-JAR outputs and checks
dependencies and failed publication.

An independent probe placed a scalar conditional with a printing branch inside
the right operand's constructor helper and repeated the relation under skipped
`&&` and `||`. From the root, with the probe in
`$p = 'build/m24-validation/independent-round-1'` and a fresh output directory:

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/probe-out" "$p/probe.ceylon"
java -cp "$p/probe-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Compilation and execution both exited 0. Output in line order was
`left, branch, right, compare, true, false, true`. Generated Java line 107
evaluated the receiver before the branch, and line 116 invoked the virtual
predicate. Its source-map rows identify probe line 11. The predicate body
at generated line 30 maps to original Comparable line 104.

## 2026-11-17 Milestone closure

The user accepted independent round-1 approval and explicitly authorized
"Close and commit M24 using milestone-workflow defaults." M24 is closed within
[spec 024](../../specs/024-comparison-operators.md), including the original
backends' named virtual predicate dispatch. No review findings remain.

Before recording closure, enumeration and byte hashing matched all 758 paths
in the reviewer's post-verdict inventory, SHA-256
`efc3e56e14e6d8429578a6269a81ccc991d068477952403024d899747dccd111`.
The original reviewed inventory was also verified unchanged as evidence,
SHA-256 `0c34ba1d81311481ef09cc7a83a6bd0ec0df7bda667dd2807e27d0a8d1820927`.
All 628 non-Markdown inputs match both completion manifests, SHA-256
`eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89`.
The inventory has four Markdown additions and no deletions relative to M23;
closure changes only authorized milestone documentation. Baseline HEAD and the
empty index were verified before closure. Evidence: ignored
build/m24-validation/closure-verification.json and the retained inventories.

The matching [clean validation](development-feedback.md#2026-11-17-m24-clean-completion)
passed 329 tests in 516.5960156 seconds, exit 0, zero failures/errors/skips,
with all 26 actionable tasks executed. The [independent review](#2026-11-17-independent-review-round-1)
reused that evidence and verified its own sequencing/source-map probe.
No suite rerun is required for unchanged reviewed implementation inputs.

The five binary operators now execute in the exact original Comparable<K>
source-class domain. Three-way comparison returns the canonical object;
relations preserve virtual overrides, one left-before-right evaluation and lazy
Boolean regions. Seven complete unchanged original files and twelve bodies
remain the execution count. Native scalar protocols, broader variance,
constrained algorithms, equality and library ABI remain outside this milestone.
