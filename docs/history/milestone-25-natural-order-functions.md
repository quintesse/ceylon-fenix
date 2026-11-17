# M25 investigation — original increasing and decreasing

## 2026-11-17 Proposal awaiting approval

Closed M24 baseline `0da129293906faab7149522be0b78e12b3cec4e0`, initially clean. M24 executes all five binary comparison operators on the exact source-class domain and has seven complete unchanged executable original files and twelve bodies. Its clean offline completion ran 329 tests in 516.5960156 seconds, with 83.4039844 seconds of margin. That measurement belongs to M24. [M24 closure](milestone-24-comparison-operators.md#2026-11-17-milestone-closure) · [M25 proposal and acceptance caller](../../specs/025-natural-order-functions.md) · [Implementation handoff after approval](../../specs/025-natural-order-functions-implementation-handoff.md).

| Candidate and observable result | Dependencies and cost from closed M24 | Preservation gain and follow-on |
| --- | --- | --- |
| **Direct original increasing/decreasing**. `increasing(low,high)===smaller`, `decreasing(low,high)===larger`; the two calls have different receivers. | Moderate. One exact recursive function bound, open-parameter three-way dispatch and closed source-class calls. Verify entire resources but select one declaration in each. Existing erasure, virtual input slot and comparison result suffice physically. | Two more original bodies in two partially executable intact files. Establishes the bound used in both extrema. Concrete wrappers can supply ordinary callback sites. |
| **Whole original smallest/largest**. Return the chosen input object, including the first on ordinary ties. | Larger. Both files contain one function and avoid partial-unit selection. Both use the same recursive function bound, but also require `x!=x`, lazy `||`, open-parameter relational operators and reference conditional results. Skipping the self-test or substituting identity silently changes the algorithm for a value with a non-reflexive equality refinement. | Two bodies in two more *complete* files. Highest immediate complete-file gain, at the cost of several independent language features. Extends ordering into element-valued selection. |
| **Both complete byIncreasing/byDecreasing files**. Apply a projected key callback in the intended direction, or compare keys/items of actual entries. | Larger. Beyond the two plain functions, the curried ones call a user projection twice on different arguments, with two type parameters. The Key/Item functions each require an applied Entry and property dispatch. The actual Entry unit has a tuple-valued getter, optional/intersection results and equality with narrowing. A stand-in for Entry would obscure that dependency. | Up to eight bodies in two complete files if their real execution dependencies are supplied. Opens richer comparators. Sorting or iterating a stream still requires other units. |
| **Chained comparison**. `Rank(1)<=Rank(2)<Rank(3)` returns true. | Smaller. M24 supplies the binary predicates. The distinct `WithinOp` needs sequencing of a shared middle operand, both bound kinds, and agreement on observable evaluation/laziness. | Zero new original bodies. Extends ordering syntax without advancing constrained function execution. |
| **Iterator<String>**. An explicit Once iterator can return A and then finished repeatedly. | Larger change to types and control flow. M21 supplies the canonical sentinel. Iterator's covariant formal result is `Element\|Finished`; a caller needs to transport and distinguish both alternatives after a single evaluation. General streams add element-domain and iteration questions. | One declaration-only unit, zero new original algorithm bodies. Enables explicit iteration and progress toward the library-reuse roadmap's Iterable work. |

The [library-reuse roadmap](../../specs/language-library-reuse-report.md#8-staged-roadmap-with-explicit-gates) favors executing unchanged source as the compiler gains missing capabilities. The proposed pair reaches two new bodies while keeping equality, Entry and variadic collection machinery outside the milestone. The earlier [M23](milestone-23-comparable.md#2026-11-16-investigation-and-proposal) and [M24 investigations](milestone-24-comparison-operators.md#2026-11-16-proposal-awaiting-approval) identified individual declaration selection and open ordering as separate choices. Approval would authorize their combination for this pair. A prerequisite-only alternative would run the same generic user declaration while deferring original owners. It has lower selection cost and adds zero original bodies.

## Source inspection and checked models

Inspected the bundled `byIncreasing`, `byDecreasing`, `smallest`, `largest`, `Entry`, `Comparable`, `Comparison` and `Iterator` sources, the existing verified bootstrap handles and backend paths named in the handoff. In M24, `VerifiedLanguageFunction.verified` requires a sole method in a file named for it. `ScalarLowering.lower` subsequently scans, inventories and lowers all top-level declarations of every selected unit. Merely relaxing the sole-method check would attempt to compile all six siblings. `function` rejects the function constraint list, and `comparisonOperator` needs a known concrete class or precise interface receiver. The ordinary generic call path can already carry an erased reference, but its generic argument check also admits String and open parameters. These represent separate proof obligations for M25.

The two new candidate resources are already bundled. Compared each resource against its original Git blob at revision `060c4faecbcf0f334565832354683b4bb1d31e2c` and the corresponding staged typechecker JAR entry. The three byte sequences matched for each:

| Original path under `language/src/ceylon/language/` | Bytes | SHA-256 |
| --- | ---: | --- |
| `byIncreasing.ceylon` | 2478 | `ef28d5c6c9b8cd553be10ef3114cb55fa41c1a276962d435ada56b4e786a675b` |
| `byDecreasing.ceylon` | 2476 | `08c194e38d1e6d902db393f02a36d658e1869b076f7b8c8fe56fdd588724dbd8` |

A read-only Java probe loaded the actual staged bootstrap. Each file has four method declarations, in the order projected comparator, plain function, key function and item function. The selected package member was the checked AST method's declaration by identity. In both models the sole bound's declaration was the original Comparable, its argument and both operand types were the function's own parameter, and the result declaration was the original Comparison. Each expression was `CompareOp@44:12`. The operands resolved to `x,y` for increasing and `y,x` for decreasing. Each selected owner's `see` annotation resolved to four function literals, the opposite plain function, its own projected sibling, `Iterable.max` and `Iterable.sort`. None is an executable call in the body.

## Executed baseline and reproduction

Windows, Temurin 25.0.4.1+1-LTS, Gradle wrapper 9.2.1. From the repository root, staging with `.\gradlew.bat :cli:prepareCompiler --offline --console=plain` exited 0 with all 14 actionable tasks up-to-date. These probes used staged Fenix JARs. The explicit provenance comparison read the sibling checkout separately. The harness, exact generated fixtures, model probe and captured outputs are retained locally under ignored `build/m25-investigation-0da1292/`.

For each fixture below the following calls ran separately. Use fresh output paths for reproduction. Copy the relevant Ceylon snippets from the spec or table. The Rank prefix is the exact eight-line class in the specification, without the import.

~~~powershell
$p = 'build/m25-investigation-0da1292'
$id = 'original'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/$id.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/$id-fresh" "$p/$id.ceylon"
# After a successful compile
java -cp "$p/$id-fresh/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Thirteen paired source checks and compile attempts ran. Twelve source checks succeeded. Both compiling controls ran with exit 0 and empty runtime stderr. Each of the eleven rejected compile attempts exited 1 with empty stdout and left its destination absent.

| Fixture | M24 observation |
| --- | --- |
| `original`, exact spec caller | Checked. Compile rejected the alias imports at 1:26 and 1:42, and the original function use at 12:11. No proposed original function ran. |
| `concrete`, replace the original import with ordinary concrete functions after Rank and mark, `Comparison asc(Rank x, Rank y) => x<=>y;` and `Comparison desc(Rank x, Rank y) => y<=>x;` and remove the explicit type argument from the desc call | Ran. Stdout lines were `left, right, 1, true, left, right, 2, true, 2, true`. This is the source of the proposed execution oracle. |
| `bound`, Rank + `Comparison direction<T>(T x,T y) given T satisfies Comparable<T> => x<=>y;` and a run that prints `direction(Rank(1),Rank(2)) === smaller` | Checked. Compile rejected the constrained function at 9:1. |
| `native`, `shared void run(){print(increasing("A","B").string);}` | Checked. Compile rejected the qualified expression at 1:25. The future need to exclude native String at a constrained call comes from the model/representation inspection. |
| `callback`, Rank + `Comparison applyTo(Comparison(Rank,Rank) f, Rank a, Rank b) => f(a,b);` with run printing `applyTo(decreasing<Rank>,Rank(1),Rank(2)).string` | Checked. Compile rejected the read at 10:34. The separate generic-function-reference guard is visible in `ScalarLowering.reference`. |
| `callbackctrl`, same callback but insert `Comparison down(Rank a, Rank b) => b<=>a;` before applyTo and pass `down` | Ran and printed `2` then `larger`. |
| `extrema`, Rank and a run with `value a=Rank(1);value b=Rank(2);print(smallest(a,b)===a);print(largest(a,b)===b);` | Checked. Compile rejected the original read at 9:57. |
| `equality`, Rank + `Boolean reflex(Rank x) => x!=x; shared void run() {}` | Checked. Unsupported scalar operator operands at 9:27. |
| `conditional`, Rank + `Rank pick(Boolean b, Rank x, Rank y) => if (b) then x else y; shared void run() {}` | Checked. Unsupported conditional carriers at 9:41. |
| `within`, Rank + `shared void run(){print(Rank(1)<=Rank(2)<Rank(3));}` | Checked. Unsupported WithinOp at 9:25. |
| `iterator`, the [M24 iterator fixture](milestone-24-comparison-operators.md#recreating-the-fixtures) | Checked. Unsupported UnionType at 1:86 and IsCondition at 1:203. |
| `sibling`, Rank + `Rank project(Rank r) => r; shared void run(){ print(byIncreasing<Rank,Rank>(project)(Rank(1),Rank(2)).string); }` | Checked. Compile rejected the read at 9:53. |
| `wrong`, Rank + `class Other() {} shared void run(){print(increasing<Rank>(Rank(1),Other()).string);}` | Source check and compile emitted the same frontend error at 9:67, Other is not assignable to Rank for parameter y. |

The following Python snippet reproduces the byte comparison from the repository root.

~~~python
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
from subprocess import check_output

for name in ("byIncreasing.ceylon", "byDecreasing.ceylon"):
    path = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + name
    resource = (Path("typechecker/src/main/resources") / path).read_bytes()
    with ZipFile(next(Path("cli/build/parser/lib").glob("typechecker-*.jar"))) as jar:
        packaged = jar.read(path)
    blob = "060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/" + name
    upstream = check_output(["git", "-C", "../ceylon-eclipse", "show", blob])
    print(name, len(resource), sha256(resource).hexdigest(), resource == packaged == upstream)
~~~

To repeat the model probe, put the following equivalent read-only source in `$p/OwnerProbe.java`, then run the two commands below. Its package gives it access to the package-private bootstrap loader.

~~~java
package org.eclipse.ceylon.compiler.typechecker.semantic;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
public class OwnerProbe {
    public static void main(String[] args) {
        var b = LanguageBootstrap.load();
        var pkg = b.module().getPackage("ceylon.language");
        for (var name : new String[]{"increasing", "decreasing"}) {
            var model = pkg.getDirectMember(name, null, false);
            for (var unit : b.units()) {
                var ds = unit.compilationUnit().getDeclarations();
                for (var d : ds) if (d.getDeclarationModel() == model) {
                    var m = (Tree.MethodDeclaration)d;
                    var f = m.getDeclarationModel();
                    var t = f.getTypeParameters().getFirst();
                    var bound = t.getSatisfiedTypes().getFirst();
                    var op = (Tree.CompareOp)m.getSpecifierExpression().getExpression().getTerm();
                    var l = (Tree.BaseMemberExpression)op.getLeftTerm();
                    var r = (Tree.BaseMemberExpression)op.getRightTerm();
                    System.out.println(ds.stream().map(x -> x.getDeclarationModel().getName()).toList());
                    System.out.println(bound.getDeclaration() == pkg.getDirectMember("Comparable", null, false)
                            && bound.getTypeArgumentList().getFirst().getDeclaration() == t
                            && l.getTypeModel().getDeclaration() == t && r.getTypeModel().getDeclaration() == t
                            && f.getType().getDeclaration() == pkg.getDirectMember("Comparison", null, false));
                    System.out.printf("%s@%d:%d %s %s%n", op.getNodeType(), op.getToken().getLine(),
                            op.getToken().getCharPositionInLine()+1, l.getDeclaration().getName(), r.getDeclaration().getName());
                    m.getAnnotationList().visit(new Visitor() {
                        @Override public void visit(Tree.FunctionLiteral n) {
                            System.out.println(n.getDeclaration().getQualifiedNameString());
                            super.visit(n);
                        }
                    });
                }
            }
        }
    }
}
~~~

~~~powershell
javac -cp 'cli/build/parser/lib/*' -d "$p" "$p/OwnerProbe.java"
java -cp "cli/build/parser/lib/*;$p" org.eclipse.ceylon.compiler.typechecker.semantic.OwnerProbe
~~~

No implementation, new full-suite timing or M25 execution is claimed. No production, test, fixture or original-library inputs changed during this investigation.

## 2026-11-17 Expanded approval and extrema handoff

The user approved both `increasing`/`decreasing` and `smallest`/`largest` for M25 and requested implementation and independent review under the milestone workflow defaults. This supersedes the narrower two-body proposal above. The [accepted contract](../../specs/025-natural-order-functions.md) and [implementor handoff](../../specs/025-natural-order-functions-implementation-handoff.md) cover all four original bodies. The execution domain remains exact direct self-comparable source classes. M24 remains the closed implementation baseline.

| Additional complete original file | Bytes | SHA-256 | Original expression |
| --- | ---: | --- | --- |
| `smallest.ceylon` | 1249 | `5a0472a43ae14a5e1b57bf20b9bbf1fb9a6746ef089a2a5dfd26afa73ea4d9cf` | Line 29, `if (x!=x || y<x) then y else x` |
| `largest.ceylon` | 1244 | `9d9eddf090f87ffd58720ca1b828238b71f56e51f867e6a1a705ac0ab2d3fdde` | Line 29, `if (x!=x || y>x) then y else x` |

The byte comparison above ran with these two additional basenames. Both bundled resources matched the same revision's Git blobs and their staged JAR entries. Source inspection of `Object.ceylon`, `Basic.ceylon` and `Identifiable.ceylon` found a formal Object equality method and inherited identity-based equality that a user class can refine. The checked frontend tests both equality operands against Object in `ExpressionVisitor.visitEqualityOperator`. In the pinned JVM backend, `ExpressionTransformer.transform(Tree.NotEqualOp)` negates the ordinary overridable equality operation. Current Fenix blocks unsupported runtime refinements in `ScalarLowering.signatureCompatible`. Implementing a bounded default to match inherited identity contributes zero original Identifiable/Basic implementation bodies.

On the same staged M24 compiler, the exact [extrema example](../../specs/025-natural-order-functions.md#extrema-example), saved at `$p/approved-extrema.ceylon`, checked with exit 0. Compile exited 1 with located errors at 3:5 (inherited runtime refinement) and 20:11 (original function read); no output was published. A separate concrete control, `$p/approved-extrema-control.ceylon`, compiled and ran with exit 0 and the exact eighteen-line expected output in the accepted contract. To recreate it, change `shared actual Boolean equals(Object that)` to `shared Boolean selfEqual(Score that)` and insert the two following user functions immediately before `run`. Keep the rest of the example unchanged.

~~~ceylon
Score smallest(Score x, Score y) {
    if (!x.selfEqual(x) || y<x) { return y; }
    return x;
}
Score largest(Score x, Score y) {
    if (!x.selfEqual(x) || y>x) { return y; }
    return x;
}
~~~

~~~powershell
$p = 'build/m25-investigation-0da1292'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/approved-extrema.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/approved-extrema-out" "$p/approved-extrema.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/approved-extrema-control-fresh" "$p/approved-extrema-control.ceylon"
java -cp "$p/approved-extrema-control-fresh/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The control demonstrates the required trace using concrete user functions. Execution of the original functions, implicit and explicit value equality, open generic operators and reference-valued conditionals remains implementation work. Completing all four would bring the total to sixteen original bodies, nine fully executable unchanged files and two further intact files with one executable owner each. No library source/API or native implementation adaptation was authorized or made.

## 2026-11-17 Implementation and final candidate

All four approved original bodies execute through ordinary AST lowering.
VerifiedLanguageFunction pins the complete resources and binds each checked
owner to the invocation's actual package member. It checks comparator operand
direction and every extrema self-test/order/branch parameter identity. The
selected-owner boundary is propagated through syntax, inventories and lowering;
unselected siblings remain intact checked models. Named import/use selects only
its own body plus Comparable/Comparison, with inert metadata and distinct
user/original source-map names.

ScalarLowering recognizes the approved finite generic signature independently
of its spelling. Its lexical variable retains logical identity through erasure;
only its own <=>, strict predicates, != and same-T conditionals acquire the new
admission. Closed calls require the particular exact concrete class directly
satisfying the genuine Comparable<K>. Original compare/predicate slots retain
virtual dispatch. A genuine Boolean equals(Object) refinement on such a class
uses the actual user body as a Java equals(Object) override. Implicit inherited
identity remains the fallback. The Object ABI parameter cannot be inspected or
transported. Ordinary expression regions preserve call order and lazy branches.
Each function has one body shared by different concrete actual classes.

Focused tests passed for OriginalAndOrTest, the GenericReferenceCompilerTest
family and the comparable CompileCommandTest case; later changed cases passed
for exact bound/owner selection, lazy branches, both strict overrides, the
non-reflexive equality implementation, wrappers/callbacks and independently
located unused rejection causes. The actual class/JAR fixture preserves its
old output and appends the exact ten-line comparator and eighteen-line extrema
oracles. Source maps retain both original comparator line-44 expressions and
both extrema line-29 expressions, alongside user origins.

The [final clean completion](development-feedback.md#2026-11-17-m25-clean-completion)
passed **331 tests** with zero failures/errors/skips in **540.5067201s**, exit 0,
all 26 actionable tasks executed. The earlier 486.9139729s failed run and its
fixture-selection assertion correction are recorded there and preserved as
failed evidence. Matching before/after 628-input manifest SHA-256:
`80a05d9b3413e855e16c6ad4c5b17013cefc63f92c6ca060b5d962863baa1aa8`.
Both new test identities are additions; all 329 M24 identities remain.
All four resources match their staged JAR bytes and pinned source hashes;
no original library source/API or native implementation was adapted. Four new
bodies yield sixteen total, nine fully executable unchanged files and two
intact files with one executable owner each. No new runtime dependency,
remote discovery or sibling input was introduced.

The [review handoff](../../specs/025-natural-order-functions-review-handoff.md)
identifies the final inputs/evidence and review seams. Final all-file inventory:
`build/m25-validation/candidate-files.json`, generated after this documentation.
Phase: ready for independent review round 1; no verdict, closure or commit is
claimed. Broader native ordering, equality, generic callable values and reference
conditionals remain outside the approved domain.

## 2026-11-17 Independent review round 1

**CHANGES REQUIRED** — one P2 finding. The reviewed all-file inventory (762
paths, SHA-256 80dbe420718e209041e9900d725ae2423e7fa2029863c98ae5091c9d11404863)
and both before/after inventories (628 inputs) independently matched the actual
checkout, with no missing or additional paths. Base is closed M24
0da129293906faab7149522be0b78e12b3cec4e0. Reused the matching exit-0 clean
result: 540.5067201s, 26 tasks, 331 tests, zero failures/errors/skips. Reviewed
the owner-based selection, AST and model pins, closed call proof, virtual
dispatch, lazy evaluation, packaging evidence and preserved runtime/source
boundaries. No full rerun was needed on these unchanged inputs.

**P2: scope the reference-result permission to the approved Boolean-condition
if expression.** In ScalarLowering.java:1241 the new branch of the shared
select helper receives an already-lowered Boolean and loses the distinction
between source constructs. With `String? maybe()=>null;`, use either of these
bodies for `T scoped<T>(T x,T y) given T satisfies Comparable<T>`:

- `=> (x!=x) then y else x;` (a defaulting expression).
- `=> if (exists s=maybe()) then y else x;` (an exists condition).

Using an ordinary concrete self-comparable R and a run function printing
`scoped(r,r)===r`, both staged CLI probes compiled with exit 0, published a
fresh destination and printed true. Spec 025 admits only the Boolean-condition
`if ... then ... else ...` expression for T results. The positive control
`=> if (x!=y) then y else x;` compiled and printed true. The ignored reproduction
sources are in `build/m25-validation/review1/`; use
`java --class-path "cli/build/parser/lib/*" cli/compile.java --out <fresh-dir> --entry run <probe.ceylon>`.
The mixed A/B call failed with frontend assignability diagnostics; Integer and
explicit open member access failed with located lowering diagnostics. Each
negative exited 1 without publishing.

Have the implementor carry the source condition proof into select (or check
the original node and its single Tree.BooleanCondition there) before granting
T results. Preserve preexisting scalar/text defaulting and exists behavior.
Add the two independent unused-source negatives to the existing rejection
family, retain the positive control and lazy branch tests, run affected cases,
then freeze and run the clean completion command on the corrected inputs.
Phase: awaiting implementation fix and independent round 2; no closure/commit.

## 2026-11-17 Round-1 P2 implementation fix and round-2 candidate

Addressed the sole finding by requiring the select node to be a real if
expression with a single Boolean condition before granting a lexical T result.
The restriction applies only to the new generic-reference arm. Existing
primitive/text defaulting and exists-conditioned expressions are unchanged.
Both reviewer reproductions are separate unused functions in the rejection
batch, each with its own required located unsupported diagnostic and no path
to emission/publication. Approved Boolean-if original/user bodies and lazy
reference branches still execute.

Focused generic/conditional feedback passed 12 tests (37s wrapper). The
[round-2 clean completion](development-feedback.md#2026-11-17-m25-round-1-p2-fix-clean-completion)
passed 331 tests, zero failures/errors/skips, exit 0, in 555.4494228s; all 26 tasks
executed freshly. Matching 628-input before/after SHA-256:
`7cdcd8d4954ee5ace90d0e7f57aa3c312241f6de8dbbcb8fcae8cc7d859e7905`.
The only non-document changes since the reviewed/tested round-1 candidate are
ScalarLowering.java and GenericReferenceCompilerTest.java. No testcase identity
was added or removed; the existing negative family gains the two independent
sources. Final evidence and all-file inventory are under
`build/m25-validation/round2/`; prior failure and round-1 results remain intact.
The current [review handoff](../../specs/025-natural-order-functions-review-handoff.md)
points to these corrected inputs. Ready for independent review round 2; no
approval, closure or commit is claimed. Original-source/body counts and all
library/API/native/dependency boundaries remain unchanged.

## 2026-11-17 Independent review round 2

**APPROVED. Phase is awaiting user closure.** The correction resolves the
round-1 P2. The carrier check now grants a lexical T result only to an actual
if expression with exactly one Boolean condition. The existing primitive and
text branches retain their earlier admission rules. The rejection family
checks each former reproduction in an unused source declaration.

The reviewer ran the three original conditional probes through the staged
CLI with fresh destinations under `build/m25-validation/round2/review/`.
Both the then/defaulting form and the exists-conditioned form exited 1, wrote
empty stdout, located the error at line 3, column 57, and left their destinations
absent. The Boolean-if control compiled and ran with exit 0, printed true
with a final newline, and had empty runtime stderr.

All 762 reviewed paths and bytes matched `round2/candidate-files.json`
under `build/m25-validation/`, SHA-256
`dde15de3038cc15bd43b1bf96f363adf19366623cb98bfee41859174e1d25ce8`.
Both 628-input validation inventories matched
`7cdcd8d4954ee5ace90d0e7f57aa3c312241f6de8dbbcb8fcae8cc7d859e7905`.
Only ScalarLowering.java and GenericReferenceCompilerTest.java changed among
the validated inputs since round 1. The matching clean run passed all 331
tests in 555.4494228 seconds, exit 0, with all 26 actionable tasks executed.
The full post-verdict checkout inventory for the closure comparison is
`build/m25-validation/round2/post-verdict-files.json`.

## 2026-11-17 Milestone closure

The user accepted the independent round-2 APPROVED verdict and explicitly
instructed "Close and commit". M25 is closed within
[spec 025](../../specs/025-natural-order-functions.md). The sole round-1 P2
conditional-admission finding was fixed and verified in round 2; no review
findings remain.

Before recording closure, independent path enumeration and byte hashing matched
all 762 paths in the approved post-verdict inventory, SHA-256
`4149355e14576c8c38ea2a7223d11901a62f6294baca641e5c04fb34199c1d93`.
No relevant tracked/untracked path was added, deleted or changed. The original
reviewed inventory is intact, SHA-256
`dde15de3038cc15bd43b1bf96f363adf19366623cb98bfee41859174e1d25ce8`.
All 628 non-Markdown inputs match both completion inventories, SHA-256
`7cdcd8d4954ee5ace90d0e7f57aa3c312241f6de8dbbcb8fcae8cc7d859e7905`.
Baseline HEAD `0da129293906faab7149522be0b78e12b3cec4e0` and the empty index
were verified. Evidence: ignored
`build/m25-validation/round2/closure-verification.json` and the retained inventories.
Closure changes only authorized milestone documentation. Staged implementation
inputs are compared against the same reviewed manifest before commit.

The matching [clean completion](development-feedback.md#2026-11-17-m25-round-1-p2-fix-clean-completion)
passed 331 tests in 555.4494228 seconds, exit 0, zero failures/errors/skips,
with all 26 actionable tasks executed freshly. The
[independent round-2 review](#2026-11-17-independent-review-round-2) reused that
matching result and independently confirmed both corrected rejections and the
Boolean-if positive through the staged CLI. No suite rerun is needed for these
unchanged reviewed inputs. Earlier failed-run and round-1 evidence is preserved.

The four additional unchanged original bodies bring execution to sixteen bodies,
nine fully executable unchanged files and two intact partial-file owners. The
bounded source-class domain preserves actual equality and strict predicate
implementations, argument order, lazy Boolean-if branches and exact selected
references. No original-library source/API, native implementation, dependency
policy, compiler-time discovery or sibling-checkout input changed. Broader native
ordering/equality, generic function values, general constraints and reference
conditionals, and a reusable library ABI remain outside this milestone.
