# M20 planning evidence — reference identity

## 2026-11-16 · Decision at closed M19

Started from clean `63b260e1b6aef30418d36ddd1d458cfa255bf00d` on Windows, Temurin 25.0.4.1+1. Reused the [M19 closure](milestone-19-string-transport.md#1910-milestone-closure-2026-11-15) and [reviewed consolidation run](development-feedback.md#2026-11-16-performance-round-closure). The M19 shortlist identified both the true `Identifiable` domain and `===` as blockers for `identical`. The question here was whether an application that already constructs its own objects needs a native runtime to satisfy either dependency. The proposed caller and alternatives appear in [spec 020](../../specs/020-reference-identity.md).

### Baseline CLI probes

From the Fenix root, `.\gradlew.bat :cli:prepareCompiler --offline --console=plain` exited 0 (14 tasks up to date, Gradle reported 768 ms). Each row used its own UTF-8 source, the staged compiler and a fresh destination. The table gives checker/compile exits and the first relevant diagnostic. Successful checks reported one source file. Every failed compilation left stdout empty and its destination absent. No proposed program ran, and no suite or archival gate was invoked.

| Input | Typecheck | Compile | Observation |
| --- | ---: | ---: | --- |
| `library`, proposed caller | 0 | 1 | 9:11, unsupported JVM scalar type `Identifiable`. The call with two disjoint concrete argument types also passed semantic checking. |
| `operator`, supplied `same` function | 0 | 1 | 2:49, unsupported JVM scalar syntax `IdenticalOp`. |
| `param`, same parameter type, constant body | 0 | 1 | 2:16 at the parameter and 3:27 at its call, unsupported JVM scalar type `Identifiable`. Enabling the syntax alone would leave this blocker. |
| `disjoint`, direct operator on `Ticket()` and `Stamp()` | 1 | — | 3:27, the checker reports an empty intersection. In the original function both operands have static type `Identifiable`. |
| `text`, library call on two strings | 1 | — | 1:37 and 1:42, String is not assignable to the two parameters. A JVM reference representation supplies no Ceylon identity proof. |
| `truth`, library call on two Boolean values | 0 | 1 | 1:27, unsupported `Identifiable`. This is a frontend-valid control outside the proposed source-object domain. |
| `finished`, typed `end` and getter | 0 | 1 | 1:1, unsupported `Finished` result. 2:27, unsupported qualified member expression. |
| `identity`, genuine generic function on String | 0 | 1 | 1:27, “Only local scalar reads are supported”. M19's text carrier alone did not select the declaration. |

**Reproduction.** Save the three Ceylon blocks from spec 020 as `library.ceylon`, `finished.ceylon` and `identity.ceylon` in a fresh directory under `build`. The other inputs were:

~~~ceylon
// operator.ceylon
class Ticket() {}
Boolean same(Identifiable x, Identifiable y) => x === y;
shared void run() {
    value t = Ticket();
    print(same(t, t));
    print(same(t, Ticket()));
}

// param.ceylon
class Ticket() {}
Boolean accept(Identifiable x) => true;
shared void run() { print(accept(Ticket())); }

// disjoint.ceylon
class Ticket() {}
class Stamp() {}
shared void run() { print(Ticket() === Stamp()); }

// text.ceylon
shared void run() { print(identical("A", "A")); }

// truth.ceylon
shared void run() { print(identical(true, true)); }
~~~

Omit the filename comments and separating blank lines. Set `$probeDir` to the directory containing the eight files. The observed run used `build/m20-plan-421ec2c1a6cd4307a9f7124968a3d481`.

~~~powershell
foreach ($id in 'library','operator','param','disjoint','text','finished','identity','truth') {
    $src = Join-Path $probeDir "$id.ceylon"
    java -cp 'cli/build/parser/lib/*' cli/typecheck.java $src
    if ($LASTEXITCODE -eq 0) {
        java -cp 'cli/build/parser/lib/*' cli/compile.java --out "$probeDir/$id-app" --entry run $src
    }
}
~~~

### Original source and execution dependencies

Compared bytes from `git -C ../ceylon-eclipse show 060c4fa:language/src/ceylon/language/identical.ceylon`, the Fenix bootstrap resource and the same entry inside the staged `typechecker-0.1.0.jar` (Python `subprocess.check_output`, `Path.read_bytes`, `ZipFile.read`). All three were identical, length **863**, SHA-256 **`b9404ebd2173c464d2589a8ac13ce097c65c916a13ce0c1888c6affd21757519`**. Upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, blob `745f9e1ba949f69b99a466525717ebf9023f56ad`. Only source inspection and the byte comparison used the sibling. The CLI and model probe used the staged Fenix JARs.

Inspected the staged compiler's actual checked tree with a disposable same-package Java reader. `javac -proc:none -cp 'cli/build/parser/lib/*' -d "$probeDir/inspect-classes" "$probeDir/Inspect.java"` and `java -cp "$probeDir/inspect-classes;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.Inspect` exited 0. To repeat, put the following in `Inspect.main` in package `org.eclipse.ceylon.compiler.typechecker.semantic` with imports for `org.eclipse.ceylon.compiler.typechecker.tree.Tree` and `Visitor`. The observed values were one declaration, every identity/type check true, operator line 20 and one `FunctionLiteral` with the exact target.

~~~java
var bootstrap = LanguageBootstrap.load();
var unit = bootstrap.units().stream().filter(u -> u.sourceName().endsWith("/identical.ceylon"))
        .findFirst().orElseThrow();
var tree = unit.compilationUnit();
var model = tree.getUnit();
var method = (Tree.MethodDeclaration) tree.getDeclarations().getFirst();
var op = (Tree.IdenticalOp) method.getSpecifierExpression().getExpression().getTerm();
var parameters = method.getParameterLists().getFirst().getParameters();
System.out.println(tree.getDeclarations().size());
System.out.println(method.getDeclarationModel() == model.getLanguageModuleDeclaration("identical"));
System.out.println(method.getDeclarationModel().isShared());
System.out.println(parameters.stream().allMatch(p -> p.getParameterModel().getType().isExactly(model.getIdentifiableType())));
System.out.println(((Tree.BaseMemberExpression) op.getLeftTerm()).getDeclaration() == parameters.get(0).getParameterModel().getModel());
System.out.println(((Tree.BaseMemberExpression) op.getRightTerm()).getDeclaration() == parameters.get(1).getParameterModel().getModel());
System.out.println(op.getToken().getLine());
method.getAnnotationList().visit(new Visitor() {
    @Override public void visit(Tree.MetaLiteral n) {
        System.out.println(n.getNodeType() + " " + (n.getDeclaration() == model.getLanguageModuleDeclaration("identityHash")));
        super.visit(n);
    }
});
~~~

The compiler and original sources explain why this closure is bounded.

- Original `Basic.ceylon` gives the default source class its `Identifiable` supertype. The original `Identifiable.equals` and `hash` bodies have further dependencies, including narrowing and `identityHash`. Neither is invoked by the expression `x===y`. `ExpressionVisitor.visitIdentityOperator` checks both operands against the invocation's Identifiable type, verifies that their intersection is inhabited, and sets a Boolean result. The reuse report traces the broader classification problem for arbitrary and native values. [Frontend](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/analyzer/ExpressionVisitor.java) · [Reuse report §4](../../specs/language-library-reuse-report.md#4-compilerlibrary-contract-and-fenix-gaps)
- `LanguageBootstrap.read` hashes the bytes passed to the parser. `VerifiedLanguageFunction.verified` checks a sole shared method against its exact package member. The probes establish that this file already has that shape. The existing metadata rule is specific to the three predicates. It must recognize the checked function literal in this owner's annotation without admitting metamodel expressions in user code. [Bootstrap](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java) · [Verified handle](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java)
- `ScalarLowering` has a positive syntax list, selects original methods by declaration identity, and uses `scalar`, `consume` and `boundary` on typed calls. Its `ancestry` deliberately follows only admitted source interfaces. Introduce a checked crossing at the proposed parameter boundary. Adding Identifiable to all erased slots would also expose scalar text or other objects. `ExpressionRegions` already sequences ordinary operands, and the emitter already creates real per-instance Java objects. JVM reference comparison suffices for the proposed domain. Source inspection and checker results establish feasibility. Production emission and execution are future acceptance evidence. [Lowering](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java) · [Sequencing](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ExpressionRegions.java) · [Emitter](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java)

## 2026-11-16 · Implementation authorization

The user accepted spec 020 for implementation and requested a handoff. Approval covers the original `identical.ceylon` on admitted source-class instances, the shared `===` lowering and the checked Identifiable parameter with its private JVM Object carrier. The observations above describe the planning baseline. Production execution and independent review are pending. [Accepted spec](../../specs/020-reference-identity.md) · [Implementor handoff](../../specs/020-reference-identity-implementation-handoff.md)

## 2026-11-16 · Implementation candidate for independent review

Implemented spec 020 on `63b260e1b6aef30418d36ddd1d458cfa255bf00d`, preserving
the pre-existing planning/approval files and the accepted source contract.
[Review handoff](../../specs/020-reference-identity-review-handoff.md).
Independent review, closure and commit remain pending.

### Operation and checked boundaries

The first executed checkpoint was
`.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.sourceIdentityAndProvenParameterForwarding' --offline --console=plain`.
It passed before adding the fourth source pin: `same(t,t)` printed `true`,
forwarding a proven parameter with a fresh instance printed `false`, and direct
identity printed `left`, `right`, `true` in order. ScalarLowering uses one identity
operation for user and original bodies. A distinct logical Identifiable kind is
admitted only for required, direct, non-generic, single-list top-level parameters.
The private Object carrier accepts source-class instances satisfying the current
language module's Identifiable declaration or already proven parameters. Both
frontend subtype proof and physical carrier admission guard direct call crossings.
Result/storage/member/generic/callable positions retain their existing rejection.

The reference-object family separately requires located semantic errors for
String identity/library calls and direct `Ticket() === Stamp()`. The ordinary
library call `identical(Ticket(), Stamp())` executes and prints `false`.
`identical(true,true)` remains frontend-valid and receives a located unsupported
carrier diagnostic at the user call before emission/publication. Eight additional
out-of-scope parameter/position controls also reject before emission.

### Unchanged original and attribution

No original `.ceylon` or native implementation source was changed or imported.
The fourth selected implementation was already bundled for semantic bootstrap.
Its original path is `language/src/ceylon/language/identical.ceylon` at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`, blob
`745f9e1ba949f69b99a466525717ebf9023f56ad` (planning attribution above).
The 863 parser-input bytes have SHA-256
`b9404ebd2173c464d2589a8ac13ce097c65c916a13ce0c1888c6affd21757519`.
Its copyright/license header, docs, annotations, public signature and body remain
unchanged. Existing bootstrap provenance and licenses continue to apply.

LanguageBootstrap's existing byte verification now includes this fourth pin.
VerifiedLanguageFunction binds the sole shared method and both operand reads to
its fresh checked parameter models. Ordinary and prepared checker tests also
verify the checked descriptive identityHash target; it is not an executable hash
call. Metadata permissions for Comparisons and see are local to this verified
owner; the old predicates retain Functions/since permissions at their own sites.
Selection still follows resolved declaration identity and named imports/aliases.
No use emits no originals; user homonyms remain distinct. All four pins fail
closed for missing, documentation-changed, body-changed and swapped resources.

The execution/attribution test follows the user call into exactly one original
IR method, verifies both original parameter reads and the identity expression's
line 20, then checks a generated source-map anchor on the Java comparison line.
`javap -c -p` confirms a call with `(Object,Object)boolean` descriptor and an
`if_acmp*` reference comparison in that method. No intrinsic replaces the original
method. Complete unchanged executed original files/bodies now total **four** in
their bounded admitted domains (not, and, or, identical); broader library/runtime
closure is not claimed.

### Focused feedback

The affected JVM family command selected ReferenceObjectCompilerTest,
OriginalAndOrCompilerTest and TextPredicateCompilerTest: 24 tests, initially one
attribution assertion failed. It exposed the missing identity expression map
anchor, which was added. Earlier selection feedback exposed verified-doc DocLink
nodes; permission is now confined to verified documentation sites. Pin corruption
feedback was corrected to mutate the fourth file's actual documentation text.
The final attribution test and real CLI packaged test then passed together:

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.originalIdentityAliasHomonymAndComparisonAttribution' :cli:test --tests '*CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar' --offline --console=plain
~~~

Both checker-route and fourth-pin corruption tests passed in the focused
OriginalAndOrTest run. Final unfiltered evidence follows below and supersedes
filtered results as completion evidence. No tests were disabled.

### Standalone exact spec caller, observed output and call trace

After clean validation, `python build/m20-validation/probe.py` compiled the exact
first Ceylon block in spec 020 through the staged source-launch CLI. The probe
contains assertions on status and both streams; it retains each command and its
actual stdout/stderr in `build/m20-validation/probes.json` and named text files.
The source, class directory, generated Java/map, executable JAR and javap output
are retained beside it. Reproduce the principal commands from the Fenix root:

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m20-validation/acceptance --entry run build/m20-validation/acceptance.ceylon
java -cp build/m20-validation/acceptance/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m20-validation/acceptance.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m20-validation/acceptance/classes .
java -jar build/m20-validation/acceptance.jar
jdeps --print-module-deps build/m20-validation/acceptance/classes
javap -c -p -l -classpath build/m20-validation/acceptance/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Compilation, packaging, both launches, jdeps and javap exited 0 with empty stderr.
Both class-directory and JAR stdout were exactly:

~~~text
left
right
true
false
false
~~~

jdeps printed exactly `java.base`. Generated `Program.java` line 21 calls `$b2`
with the two `mark` calls; lines 22 and 23 call the same method for fresh Ticket
and disjoint Stamp. The sole `$b2(Object,Object)` implementation returns the
comparison on generated line 26, with map row:

~~~text
26 org/eclipse/ceylon/fenix/bootstrap/ceylon/language/identical.ceylon 20 20
~~~

(The real map is tab-delimited.) `$b1` bytecode offsets 25, 44 and 61 invoke
`$b2:(Ljava/lang/Object;Ljava/lang/Object;)Z`. Inside `$b2`, offsets 7/8 load the
two original parameters and offset 9 is `if_acmpne`, returning true/false at 17.
Thus all three calls execute the original line 20 comparison.

The standalone disjoint direct-operator control exited 1, stdout empty, no output
directory, with `disjoint.ceylon:1:58: error: values of disjoint types are never
identical: 'Ticket' has empty intersection with 'Stamp'`. The Boolean library
control likewise exited 1 with no output and `boolean.ceylon:1:25: error:
Identifiable requires an admitted non-null source instance or proven parameter`.
The located String semantic controls are in the maintained reference-object test.

### Frozen validation inputs and independence

`build/m20-validation/inputs.json` records SHA-256 for all **617** non-document
versioned/unignored inputs, including production/test/build/fixture sources and
archival scripts; no code/build/fixture input changed after freezing.
`jars.json` records the five freshly staged local compiler JARs. Working-tree,
HEAD and staged-JAR identical source bytes compare equal at the approved hash.
No validation command reads the sibling checkout. Build file inspection found no
sibling source/artifact paths; clean offline regeneration, bootstrap resources
loaded from staged JARs and isolated distribution launches establish independent
operation without Ceylon repositories or a prebuilt legacy distribution. No
OS-level filesystem-read trace or network-denial test is claimed.

### Final validation and review status

Clean offline regeneration/check/staging exited **0 in 481.0844402 seconds**,
26 tasks executed. The fresh, unfiltered required command
`.\gradlew.bat test --rerun --offline --no-build-cache --console=plain` exited
**0 in 445.4337808 seconds**, strictly below 600 s. It freshly executed **308**
tests: 106 typechecker, 165 JVM, 37 CLI; zero failures, errors or skips. All three
participating test tasks executed (nineteen prerequisite tasks remained up to
date; model had no tests). Post-run checks found no changed frozen input or staged
JAR. Detailed environment, commands, timing, totals, coverage delta and report
paths are in [development feedback](development-feedback.md#2026-11-16-m20-reference-identity-candidate).

The candidate is ready for independent review via the
[review handoff](../../specs/020-reference-identity-review-handoff.md). Only
project documentation was updated after the frozen run. No independent review,
closure or commit is claimed. Wider Identifiable positions, primitive boxing,
native runtime integration and Finished/iteration remain separate decisions.

## Independent review 2026-11-16

**P2 — Identifiable parameters bypass scalar stringification admission.**
`ScalarLowering.scalarValue` rejects source references but overlooks the new
`Identity.IDENTIFIABLE` kind. Both print and string templates call this helper.
The following source compiled and ran with exit 0 on the staged JDK 25 compiler.

~~~ceylon
class Ticket() {}
void show(Identifiable x) { print(x); print("value: ``x``"); }
shared void run() { show(Ticket()); }
~~~

~~~powershell
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/m20-review/display --entry run build/m20-review/display.ceylon
java -cp build/m20-review/display/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The first line printed `org.eclipse.ceylon.fenix.generated.Program$$t0@1dbd16a6`.
The second printed the same value prefixed with `value: `. The suffix is
run-dependent. Both operations require a located backend rejection before
publication. Restrict the shared stringification check to the supported scalar
kinds and exercise each rejection independently in the reference-object family.

Reviewed original selection, byte pin and parameter bindings on both checker
routes, owner-specific metadata, operator and call lowering, operand sequencing,
and packaged-program assertions. The archived generated caller invokes the same
method three times. Its comparison maps to original line 20 and compiles to
`if_acmpne`. A separate review probe passed a concrete Ticket result from a
generic function to both a user identity function and the original. It compiled
and printed `true` for the alias and `false` for the fresh instance
(`build/m20-review/forward.ceylon`, same compile and launch commands with
`forward` in place of `display`).

The [feedback record](development-feedback.md#2026-11-16-m20-review-and-single-run-validation)
records the verified clean-run evidence. M20 remains open for the P2 fix.

## 2026-11-16 M20 P2 stringification fix

`ScalarLowering.scalarValue` now admits exactly `Kind.INTEGER`, `Kind.BOOLEAN`
and `Kind.STRING` for print and string template operands. Both callers still
check nullability first. The diagnostic describes unsupported stringification
and retains the lowercase wording matched by the existing generic-reference and
instance-state tests.

`ReferenceObjectCompilerTest.identitySemanticAndCarrierBoundariesFailBeforeEmission`
compiles `print(x)` and a string template interpolating `x` as separate programs.
Each uses a top-level `show(Identifiable x)` invoked with `Ticket()`. Each
requires an `UNSUPPORTED` diagnostic with the source name, statement line,
a positive column and the stringification message. The existing helper verifies
that neither compilation reaches emission or publishes artifacts.

The focused test passed, then the single timed clean offline check and staging
passed **308 tests in 483.2065379 s**, exit **0**, with all three test tasks
freshly executed and zero failures, errors or skips. Scalar output, reference
comparison, parameter forwarding, the original `identical` and real CLI class
and JAR launches passed. Commands, environment, report paths and counts are in
the [feedback record](development-feedback.md#2026-11-16-m20-p2-stringification-fix).
M20 is ready for independent verification of the P2 fix.

## 2026-11-16 Independent verification of the P2 fix

No actionable findings remain from this review. The shared scalarValue check
admits Integer, Boolean and String. Both callers retain their preceding null
checks. The two regression inputs compile separately, and the rejection helper
fails if either reaches emission or publication and checks absent artifacts.

Reused the single clean completion run after verifying all 617 manifest hashes,
identical before/after manifests and no additional unignored non-document inputs.
Recounted current XML reports at 106 typechecker, 165 JVM and 37 CLI tests, with
zero failures/errors/skips. The recorded wrapper duration is 483.2065379 seconds.
The staged CLI, JVM and typechecker JARs match their build JARs, and their class
entries match the compiled class directories.

Executed the print and interpolation reproductions independently through the
staged source-launchable CLI. Both exited 1 with empty stdout, an unsupported
stringification diagnostic and no output directory. Locations were line 3,
column 5 for print and line 3, column 21 for interpolation. Reproducible command
arrays and captured results are in ignored build/m20-p2-review/results.json.
The command shape is:

~~~powershell
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/m20-p2-review/print-output --entry run build/m20-p2-review/print.ceylon
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/m20-p2-review/template-output --entry run build/m20-p2-review/template.ceylon
~~~

Review reused the 308-test completion evidence and added only these two focused
CLI probes. The P2 finding is resolved. Milestone closure and commit are pending.

## 2026-11-16 Milestone closure

The user authorized closure and commit after independent verification resolved
the stringification finding. M20 is closed within accepted spec 020. The fourth
complete unchanged original file, identical.ceylon, executes on the admitted
source-instance domain alongside user reference identity and proven parameter
forwarding. Broader identity domains and runtime integration remain open.

Closure reuses the verified single clean run of 308 tests in 483.2065379 seconds,
with zero failures, errors or skips, and the two independent CLI rejection probes.
The commit includes the implementation, focused regression coverage, provenance
and review records, and the clarified single-run completion workflow.
M21 planning is the next action.
