# M12 investigation: the next library-compatibility prerequisite

Status: **INVESTIGATION COMPLETE; SPEC 012 ACCEPTED FOR IMPLEMENTATION**. 2026-11-12.
Read the [accepted spec](012-conditional-expressions.md),
[experiments](experiments/012-conditional-expressions/README.md) and
[dated evidence](../docs/history/milestone-12-conditional-expressions.md).

The user subsequently accepted the proposal on 2026-11-12; history §12.2 records
authorization. Recommendation and pending-decision wording below preserves the
investigation as conducted; it is superseded by that acceptance. Baseline
rejection/prototype observations remain historical, not implementation evidence.

## Baseline and recommendation

Fenix HEAD is 379c76e, the M11 closure commit. Initial worktree inspection was clean;
no later work was found. M1–M11 remain closed. Read AGENTS, PLAN, the reuse report
R1–R5, spec 011 and M11 history including review §11.4 and closure §11.5.
The sibling overview and original sources were read as reference material only.
Its HEAD remains 060c4faecbcf0f334565832354683b4bb1d31e2c; its untracked
PROJECT_OVERVIEW.md was left untouched.

Recommend **bounded lazy scalar/text conditional expressions**, a first increment
of R3(a): if/then/else, immediately paired then/else, standalone text then, and
nullable-text else, including one positive text exists condition. Add explicit
branch-local expression sequencing in the private IR. Keep reference-valued
conditionals, optional numeric carriers, multiple conditions, generics,
initialization and library packaging outside this milestone.

R1 has a bounded application implementation. M9–M11 cover part of R2(a), but do
not complete R2: initialization, generic substitution, variance/bridges and
reusable library output remain. This R3(a) slice does not depend on those missing
features. It develops executable **body forms** alongside the declaration and
dispatch work. R4 still owns native semantic inputs and mixed-library generation;
R5 still owns full runtime behavior. No roadmap stage is declared complete.

The milestone demonstrates prerequisites, with **zero newly demonstrated complete
unchanged original library implementation closures**. It changes neither language
semantics nor library APIs. Scope and internal sequencing are material decisions;
this is not a permanent runtime ABI choice.

## Concrete candidates and dependency traces

Upstream paths below are under language/src/ceylon/language at the pinned revision.
Future execution claims are dependency analysis, not observed library execution.

| Candidate | Useful behavior and original declarations/bodies | Remaining complete-closure blockers | Work, representation and exclusions |
| --- | --- | --- | --- |
| **A: lazy scalar/text expressions** | Branching in returned values, computed getters, arguments and conditions. Collection.string uses a then/else expression; Singleton.count uses a predicate then 1 else 0; its getFromFirst/contains/find use conditional expressions; emptyOrSingleton is an exists-conditional body; Entry.coalesced is another | Collection needs generic Iterable, commaList iteration/stringification and further bodies. Singleton needs generic Sequence/List, element storage, callable parameters, object iterators, Finished, unions and tuples. emptyOrSingleton needs type parameters/intersection narrowing and real Tuple/Empty closure. Entry needs generic state, tuples, entry construction and type tests. Many of these conditions/results exceed the text slice | Three existing AST forms, physical-carrier joins, scoped exists capture, branch-local temporaries and ordered composition. No runtime imports. Exclude reference results, optional Integer/Boolean, safe navigation, multi-condition lists, callable/sequence bodies and new exception syntax |
| B: reference-only generic Holder/Box dispatch (R2b) | Reusable containers and generic calls. Entry stores/returns key/item; Singleton stores element and returns it from getFromFirst/reduce; impl/bases.ceylon connects generic classes to Iterable/Iterator/List | Entry's full bodies need tuples, narrowing, equality/hash and annotations. Singleton needs the capabilities above. BaseIterator's empty body still requires real Iterator/Finished, abstract superclass support, library layout and native consumers; it is not an independent runtime closure | Type substitution in IR instead of bare Reference(binding), reference state/getters, erased reference carriers, variance/refinement bridges and a deliberate non-reified application boundary. Scalar actuals require genuine boxing later; no fake descriptors. Superclasses, reification and native binding remain separate |
| C: class initialization and mutable instance state (R2a/c split) | Stateful objects and ordered initialization. ChainedIterator initializes iter=first.iterator() and more=true, then changes both in next(). Singleton's anonymous iterator initializes and changes done. Comparison illustrates the adjacent singleton-lifetime problem | ChainedIterator also needs generics, reference state, iterable calls, union results and Finished tests. Singleton needs anonymous object/outer lifetime and collection closure. Comparison additionally needs abstract sealed superclass, top-level singletons and cross-object references | Ordered constructor regions, state beyond required scalar constructor properties, mutable access/assignment, partial-construction rules. A scalar-only instance-state subset could be bounded; singleton/top-level once-only initialization must remain separate |
| D: multiple interface parents/diamonds | Overlapping protocols and inherited implementation selection. List combines Correspondence, Collection and Ranged; Collection reaches Iterable. M11's disjoint-ancestor condition independently blocks this shape | Generic substitution/self types, covariant returns/bridges, body syntax, sequence/iterator runtime and helper layout remain; complete List is not unlocked by relaxing graph admission | Validated DAG/effective-body rules, competing refinements and explicit resolutions; choose re-abstraction deliberately. Java defaults may need forwarders for Ceylon-legal cases. Keep generics/state/native calls separate |

All four can preserve library APIs and explicit-local dependency policy. A changes
private expression lowering; B makes a larger generic representation/bridge choice;
C introduces object lifetime/state architecture; D changes dispatch architecture.
None requires adapting original library bodies.

A has the smallest coherent carrier/runtime footprint. Its cross-cutting sequencing
cost means a one-line ternary emitter is insufficient. B has greater declaration
reach but needs more representation decisions. C is a strong alternative if
stateful applications take priority. D is useful, but is not compelled by M11 and
would continue graph expansion without removing body/state barriers.

R0 helper imports and the parked String proposal were not reopened: neither removes
these prerequisites. Full R4/R5 work is too broad for this milestone. The reuse
report's failed mixed Java closure remains evidence against a drop-in runtime shortcut.

## Relevant source findings

Fenix anchors identify symbols rather than unstable line ranges.

| Source | Finding / consequence |
| --- | --- |
| typechecker/src/main/antlr/Ceylon.g and src/main/tree/Ceylon.nodes | IfExpression, ThenOp and DefaultOp already exist. IfExpression has expression-bearing IfClause/ElseClause. No grammar migration/generated-source edit is necessary |
| analyzer/ExpressionVisitor.java: visit(IfExpression), visitThenOperator, visitDefaultOperator/checkOptional | If produces branch union. Then requires Boolean and nonoptional RHS, producing an optional result. Else produces definite-LHS union RHS; nonoptional LHS receives a redundant-narrowing warning, not an error. Preserve the checker |
| Pinned typechecker/en/modules/expressions.xml: ifexpressions and conditionals | Confirms mandatory else and null-producing/null-selecting operator definitions |
| model/.../Unit.java: getDefiniteType/getOptionalType; Type | Semantic union/intersection support already exists. Semantic type alone cannot certify physical non-nullness of unchecked Java text |
| semantic/LanguageBootstrap.java: load/bind | Fresh declarations from 200 bundled resources in ANY mode; not executable library linkage or proof of JVM-native body checking |
| jvm/.../ScalarLowering.java: originalSyntax | All three nodes fail before the compiler's checker today. Multiple conditions and negated exists are separately excluded |
| ScalarLowering: expr/scalar/consume/capture/view | No conditional lowering; existing primitive/text carriers and text capture are starting points. Expression narrowing must preserve lexical declaration identities and scope |
| ScalarIr: Expr/Statement/Capture; JavaEmitter: expression/statements | Expressions emit strings; statement exists has dedicated snapshot storage. Effectful defaulting needs one snapshot, motivating ordered expression regions and nested branches |
| ScalarLowering: objectType/stateScalar/signatureCompatible | Generics, reference state/getters and initialization remain independent restrictions; do not relax them while admitting body expressions |
| CeylonJvmCompiler.compile | Syntax, fresh semantic checking, typed admission, diagnostic barrier, isolated javac and publication are distinct; retain whole-batch rejection and inventory checks |

The probe reports an if-expression Boolean result as true|false. Use canonical
type identity/equivalence to normalize the Boolean carrier; this does not admit
a general union runtime. The probe also sees ThenOp=Integer? inside DefaultOp=Integer:
paired lowering must recognize the complete pattern before demanding an
unsupported optional numeric carrier for the intermediate node.

## Executed findings and limits

The [runner](experiments/012-conditional-expressions/run.py) stages copied compiler
JARs and pinned upstream blobs under ignored build output. The completed run
logged 15 commands and 16 baseline cases (the initial runs had 14):

- All 16 parse. Fourteen independently pass semantic checking; two have expected
  semantic errors (non-Boolean condition and optional then RHS).
- Fourteen fail original syntax, so the compiler's checker is not called. Separate
  semantic success must not be described as a later phase of that compilation.
  Initialization and passive diamond pass syntax/checking and fail typed admission.
  All sixteen avoid emitter/publication and produce no application artifacts.
  Nonoptional text defaulting retains a frontend warning; the exists else-view
  control checks successfully with String? result.
- The proposed two-file application independently typechecks; both CLI operand
  orders reject before emission, exit 1, empty stdout and no output directory.
  Reversing operands alone is not a traversal-order permutation test.
- Seven unchanged upstream snapshots parse and fail original-syntax admission.
  No new full semantic/native-body/backend/execution claim is made for them.
- A handwritten Java control matches the 26-line oracle in class-directory and
  executable-JAR forms; jdeps reports java.base. This is **not Fenix execution**.
- The copied M11 canonical application actually compiles and runs through Fenix,
  matching its separate 25-line oracle. This is a focused regression/control.

Offline compiler staging passed, all tasks up-to-date; no clean/full regression
suite was rerun for planning. No original library implementation was newly executed.
Snapshot hashes/licenses, explicit inputs and the snapshot-replay mode separate
acquisition from compilation. Source/argv audits support independence, not
OS-enforced filesystem or network denial. Attempts and replay evidence live in history.

## Decisions needed

Approve or revise A's exact scalar/text boundary and single positive text condition;
approve private branch-local sequencing with existing carriers and no runtime input;
accept prerequisite-only success with zero complete original closures. Planning
authorization is not implementation approval.

Generics/bridges/reification, reference and optional-numeric conditionals, wider
graphs, initialization, library layout/metadata and native binding remain later
decisions. No library API change is requested; any future change still needs the
separate explicit confirmation required by AGENTS.
