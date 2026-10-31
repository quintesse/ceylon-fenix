# 008: bounded String predicates for streaming text filters

Status: **PROPOSED — NOT APPROVED; planning and investigation only.**
No production implementation is authorized by this document. Baseline verified
2026-10-31: clean `eead4df16886933145a3a30ea751d3a5eaef7850`.
This candidate is now **parked pending the comprehensive language-library reuse
investigation** requested by the user. See the
[new investigation brief](language-library-reuse-investigation.md). The evidence
and original proposal below remain preserved; they do not fix the next milestone.
Milestones 1–7 remain closed after independent review; PLAN §6.3/§7.5 supersede
historical pending statements in older handoffs. Preserve newer work on resumption.

## Candidate comparison and recommendation

The current boundary can read nullable lines, do scalar calculations, call
explicit Java utilities, and loop with transfers. It cannot inspect text beyond
whole-string equality, concatenate a nullable default expression, or use runtime
values as `for` endpoints. These gaps have different costs:

| Candidate and blocked program | User benefit | Implementation cost / prerequisites | Semantic risk |
| --- | --- | --- | --- |
| **String predicates: streaming log filter (recommended)** | Select meaningful records in Ceylon by prefix, substring and suffix; Java handles I/O alone. Today every such predicate must be delegated to a custom Java method. | Small backend addition: exact member identity admission, one property and three direct calls, Boolean IR operations and JDK String emission. Reuses M6 reads/snapshots and M7 transfers. No new model, runtime or dependency. | Low within exact non-null String receivers/arguments. Real formals are broader than the admitted carriers; unchecked-null propagation, receiver evaluation and neighboring member syntax need explicit tests. |
| Dynamic Integer loop bounds: process externally selected record IDs | Natural `for (id in first..last)` after reading runtime configuration; currently requires a hand-written while/cursor algorithm. | Modest snapshot/direction/update lowering, but a substantial prerequisite: decide how a runtime span is guaranteed to remain within M7's bound. General proof requires additional analysis; a runtime rejection requires an approved failure contract. | High at distance >= 2^63: legacy optimized and generic paths disagree on offset overflow. A Java arithmetic exception, an assertion, clipping, wrapping or silently admitting all spans would each make an unapproved choice. |
| Nullable String default operator: configuration fallback chain | `readPrimary() else readBackup() else "default"` replaces helper functions/if-exists for config values and report labels. | Small frontend admission change, medium expression-emission change: single left snapshot and lazy right branch at arbitrary expression positions. Current emitter emits expressions as strings; statement preambles must not escape short circuiting, call order or loop tests. | Language behavior is clearer than dynamic overflow, but nominal String results with unchecked null need separate runtime-state propagation. Eager helper arguments or duplicating the left expression would be wrong. |

Recommend the first candidate. It adds a useful operation that is currently
unavailable without moving application decisions into Java. The other two have
existing while/if-exists workarounds. Do not bundle fallback expressions or
dynamic ranges into this milestone. This proposal does not rank all future
features or settle collections, Ceylon libraries or the permanent backend.

## Concrete application

The complete proposed application is
[candidate.ceylon](experiments/008-text-predicates/candidate.ceylon), with an
ordinary caller-supplied [Lines.java](experiments/008-text-predicates/fixture/demo/Lines.java).
It reads until null or STOP, skips blank/comment lines, and selects disk errors
that are not marked for retry:

```ceylon
while (exists line = Lines.next()) {
    if (line == "STOP") { break; }
    if (line.empty || line.startsWith("#")) { continue; }
    if (line.startsWith("ERROR ") && line.contains("disk") && !line.endsWith(" [retry]")) {
        Lines.write(line);
        selected = selected + 1;
    }
}
```

The fixture returns empty, comment, INFO, retryable disk error, nonretryable disk
error, WARN, STOP, then throws if called again. Expected application stdout:
`selected: 1\nreads: 7\n` after platform newline normalization; exact UTF-8 report
bytes: `ERROR disk full\n`. The fixture is deterministic, not a new compiler I/O
API. A real façade may read a file and return null at EOF under the same existing
signature contract. Java continues to own resources and exceptions.

**Observed now:** the real frontend checks this source; M7 execution admission
rejects it at `line.empty` before emission. A hand-written Java control produces
the expected report. That control is feasibility evidence, not generated Ceylon
execution. See the [investigation record](experiments/008-text-predicates/README.md).

## Proposed admission contract

All earlier contracts remain except these four bounded native String uses:

| Source form | Required semantic and execution facts | Proposed result/lowering |
| --- | --- | --- |
| `text.empty` | Ordinary QualifiedMemberExpression/MemberOp; actual invocation-owned String.empty value declaration; exact genuine String receiver, runtime non-null | Boolean / `(receiver).isEmpty()` |
| `text.startsWith(part)` | Direct invocation of the actual String.startsWith declaration; one listed String argument | Boolean / `(receiver).startsWith(argument)` |
| `text.endsWith(part)` | Direct invocation of actual String.endsWith; same restrictions | Boolean / `(receiver).endsWith(argument)` |
| `text.contains(part)` | Direct invocation of actual String.contains; same restrictions | Boolean / `((receiver).indexOf(argument) >= 0)` |

Require a non-null runtime String receiver and, for calls, a non-null runtime
String actual argument. Resolve aliases through real models. Accept existing
admitted expressions (grouped values, literals, locals, required source parameters,
String-returning source calls, concatenations/templates and successful exists
bindings); do not narrow this to literals. Require genuine Boolean results.
Permit existing Boolean contexts, return/assignment/arguments, print/template
contexts, short circuits and invocation-result discard. Property reads alone do
not become expression statements. Grouped receivers are values, not callable
references; grouped callable primaries remain outside the direct-call contract.

Use identity against the invocation's canonical String members, never source
spelling, Java method names or formatted type strings as semantic proof. The
frontend formals **remain** List<Anything> for startsWith/endsWith and Object for
contains. They are not rewritten to String. Only actual String values are
executable in this specialization; no List or Object carrier, boxing, virtual
dispatch, general member mechanism or forged model is introduced. An imported
alias of String denotes the same type; a user declaration called String/contains
does not. Existing ordinary top-level and Java calls with these names keep their
own identities and behavior.

M6 remains authoritative for null: optional receivers normally fail frontend
member lookup; nominal Java String results may pass checking but still have
possible-null runtime state. Reject such receivers/arguments, including unchecked
copies, with located UNSUPPORTED requiring exists narrowing. A successful capture
is a snapshot and remains usable after its mutable source is assigned null.
Preserve synthetic else/GuardedVariable identities and do not re-read the source.
No implicit null checks, default values or null-to-text conversion.

Exclude all other String members (including size, indexing, slicing, trimming,
replacement and case conversion), Character/collection/Object actuals, `in`
syntax, named/spread/sequenced arguments, explicit type arguments, safe/spread
member operators, method references, generic/instance Java interop, new narrowing
forms, and fallback expressions. Existing String equality/concatenation remain.
Do not change M7 literal admission or `abs(last-first) <= Long.MAX_VALUE`.

## Semantics and evidence boundary

For admitted non-null Strings, these are case-sensitive, non-normalizing tests.
An empty pattern matches any String for all three methods; empty.empty is true.
No regex, locale, case folding or grapheme rules are added. The legacy JVM native
String branches use Java isEmpty, startsWith, endsWith and indexOf, respectively.
They do not need boxed Ceylon Strings once both actual carriers are known.

Preserve those JVM operations for all existing String carrier contents, including
supplementary characters, combining sequences, embedded controls and unpaired
UTF-16 surrogates arriving from Java. In particular, the legacy native operations
can match an isolated surrogate inside a surrogate pair. This is an explicit
compatibility choice for the existing JVM String carrier, not a claim about
graphemes or complete cross-backend Unicode conformance. Standalone probes compare
well-formed text to a code-point sequence oracle and separately demonstrate the
surrogate cases. No legacy runtime was built or executed.

Evaluate receiver first, then the one argument, once each. Use direct Java
instance-call expressions (receiver parenthesized); indexOf similarly evaluates
each once. Do not pre-evaluate either under an untaken &&/|| branch. Earlier
exceptions prevent later effects; exceptions, errors, linkage and class
initialization failures propagate normally, without retries or wrapping. Runtime
String values cannot change their contents; if argument evaluation changes a
source variable, the already evaluated receiver value stays selected. New
temporary-expression infrastructure is not needed for these operations.

## Frontend/backend implementation sequence (after approval only)

1. Lock the contract in focused model/admission tests. Identify canonical String
   members from each checked unit; assert resolved member, receiver and result
   identities, ordinary MemberOp, direct positional invocation and bound formal
   identity. Inspect argument bindings rather than guessing from spelling. Test
   canonical aliases, same-spelled source/Java declarations, broad actuals,
   unchecked inputs and narrowed views. Leave the imported frontend/bootstrap
   unchanged; unexpected missing semantic data after success is internal failure.
2. In ScalarLowering, dispatch qualified calls by admitted target identity:
   preserve the existing Java-static route and add the three exact String calls.
   Add only String.empty to qualified value reads. Run existing expr/nonNull
   checks on receiver and argument separately, with operand locations. Preserve
   original-syntax gating (these AST node kinds are already listed) and complete
   typed-batch rejection before emission. Reject every neighboring use, including
   unused supplied functions. Do not turn all QualifiedMemberExpression nodes
   into executable members.
3. Add explicit closed Boolean predicate operations to ScalarIr and JavaEmitter
   (one operand for empty, receiver/argument for the others). No physical
   JavaStaticTarget: these are compiler intrinsics selected by language declaration
   identity, not user Java method exposure. Use deterministic generated names,
   existing String carrier registration, source locations and the existing
   canonical referenced-type registry for any emitted type. Emit direct calls as
   above, preserving expression grouping, short circuits and source maps. Verify
   source-only examples run with java.base alone.
4. Add the real CLI application acceptance using copied five-JAR compiler
   distributions, explicit dependency directory/JAR variants, separate runtime
   classpaths and application-only JAR packaging. Verify no façade initialization
   or I/O during checking/compilation, exact output, null termination, STOP early
   exit, failure propagation and source maps. Convert planning controls to
   production tests only when they actually exercise generated Ceylon code.
5. Run focused tests, then clean offline check/prepareCompiler and all existing
   interop/nullable/loop acceptance runners. Record actual counts, failures and
   limits in PLAN; only then update README's implemented commands. Keep independent
   review/closure separate. M7's 200 tests and 35 loop processes are historical
   evidence, not new results or target counts.

No grammar, tree generator, analyzer, Java model/reader, bootstrap, public API,
CLI options, dependency format, ABI, Gradle dependency or new subproject is
expected. Generated applications use java.base plus their explicitly provided
façades. Keep JDK 25, ordinary JavaCompiler tooling, explicit local dependency
validation/fingerprints, no discovery/download, empty source/module/processor
paths, disabled processors, generated-type isolation and safe nonreplacing
publication unchanged. No source import of JDK String APIs is added. No legacy
implementation code is to be copied; reference algorithms do not justify importing
the boxed runtime, metadata or old backend infrastructure.

## Diagnostics and focused acceptance matrix

Preserve semantic diagnostics for invalid member/arity/type/scope/flow uses.
Known unsupported execution forms use UNSUPPORTED / CLI 1 at the offending
member or argument, explaining the exact admitted String-only boundary. Null
diagnostics should retain M6's exists-narrowing guidance. Missing valid semantic
data or generated-javac rejection remains internal / 3, not a user error.
Existing literal CODEGEN errors and input / 2 policy are unchanged. Keep escaped
path, 1-based line/UTF-16-column, origin/sorting and output stream conventions.

The following are **proposed production acceptance**, not tests already passed:

| Example / behavior | Expected result |
| --- | --- |
| Complete candidate, both dependency formats, classes and application JAR | Check/compile 0; `selected: 1`, `reads: 7`; exact `ERROR disk full\n` report. No compile-time effects or copied compiler/dependency classes. |
| Alternate façade returns null immediately / after first selected line | `selected: 0`, `reads: 1`, no report / `selected: 1`, `reads: 2`, one line. Final null read occurs exactly once. |
| `"".empty`, `"x".empty`, `"abc".startsWith("a")`, `.endsWith("bc")`, `.contains("b")` | true, false, true, true, true. |
| `"".startsWith("")`, `"abc".endsWith("")`, `"abc".contains("")`, `"ab".contains("abc")` | true, true, true, false; same behavior from variables/source calls, not only constants. |
| `"ERROR".startsWith("error")`, `"é".contains("e\{#0301}")`, `"a😀b".contains("😀")` | false, false, true; controls/NUL/CRLF preserved. Test isolated surrogate inputs through a Java façade against the native-JVM operations above. |
| Receiver/argument calls append R/A to a trace | Exactly RA once; receiver throws => R only, argument throws => RA and no later statement; false && / true || skip the complete predicate. |
| Argument source helper changes Java fixture state | Predicate uses the receiver already returned; no receiver call duplication. Include nested calls and repeated Boolean-while tests. |
| Mutable String? capture, reassignment to null, predicate on capture | Original captured text is tested; no new read. GuardedVariable after rejecting else with break/continue/return preserves declaration identity. |
| Non-null source results, grouped receivers, aliases, predicates used as source arguments/results/templates or discarded calls | Exact values and side effects; same-spelled user/Java functions remain ordinary calls. Source-only app jdeps reports java.base. |
| `Lines.next().empty`, `"x".contains(Lines.next())`, unchecked local copies | Frontend may accept; compiler UNSUPPORTED / 1 with narrowing guidance; no implicit fence. Successful exists captures are positive controls. |
| String? receiver, wrong arity, missing member, null/wrong formal where semantically invalid | Existing source semantic error / 1. |
| `"x".contains(1)` / Character / List actual; startsWith tuple; safe call; `in`; callable reference; size | Source semantic error or located UNSUPPORTED / 1 as applicable; never broad Object/List execution or javac failure. Include separate cases so an early tuple syntax error cannot hide contains(1). |
| Valid entry plus unused unsupported declaration, both file orders; malformed plus unsupported batch | Whole-batch failure before emitter/javac/publication; retain syntax-before-semantics behavior. |
| Name captures (`java`, `String`, generated package helpers), source maps, dependency changes, hostile processors, ambient sources, existing destination/races | All current isolation/publication regressions remain; new predicate statements map to their Ceylon locations. Failures publish no app. |
| M7 exact MAX distance/adjacent extreme loops and dynamic/wider-span negatives | Existing behavior unchanged, including nearest-loop transfers and no enormous iteration tests. |

## Approval boundary and remaining uncertainties

Approval is requested for **these four String predicates only**, with exact
non-null String actuals despite broader frontend formals, the legacy JVM matching
semantics above, and the streaming filter as acceptance target. Approval would
expand executable scope; this planning task has not granted it.

Defer dynamic endpoints (including a new extreme-span runtime failure policy),
nullable default expressions, String size/indexing/transformations, generic
members, collections and additional Java access. Routine IR names and test
organization need no design approval. If implementation requires runtime/model
changes or cannot preserve these semantics, return with evidence before expanding
the contract. Real generated execution of the new predicates, complete hostile
name coverage and other-platform behavior remain unverified. Full legacy runtime
and formal cross-backend conformance are not established by the planning probes.
