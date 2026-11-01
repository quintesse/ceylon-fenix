# 005: text arguments and effects through explicit Java utilities

Status: **closed after independent acceptance review** (2026-10-31). Independent validation passed 178 tests, 190 copied-distribution acceptance processes and 11 supplementary review processes; see PLAN 5.4. The user explicitly authorized implementation from the handoff. Milestones 1–4 remain closed; PLAN 4.7 governs Milestone 4 closure. Production baseline inspected: `c406172f2633b87bdf45f38402817e551c06889a`, initially clean. No production changes were made during the earlier investigation; the production implementation record follows below.

Read [AGENTS](../AGENTS.md), [PLAN](../PLAN.md), specs [002](002-typechecker.md), [003](003-jvm-scalar-execution.md), [004](004-java-interop.md), and the [investigation/evidence](experiments/005-java-text-effects/README.md). A [clean-chat brief](005-implementation-brief.md) accompanies this specification. The acceptance matrix defines the approved contract; executed production results are recorded below.

## Approved user-visible outcome

Extend the existing direct-static Java utility boundary with **exact `java.lang.String` parameters and `void` results**. Keep results otherwise exact `long`/`boolean`. Ceylon applications can pass computed text to caller-supplied Java façades for output, storage or text predicates/counts. Constructors, instance methods, user-visible JDK declarations and Java String results are separate work.

This materially expands what a scalar application can do: it can produce a report file and ask Java questions about text. It still requires a small Java façade for typical libraries; it does not make arbitrary existing Java libraries directly usable. The implementation request approved this deliberate façade-oriented tradeoff.

For example, a separately javac-built ordinary dependency defines:

```java
package demo;
public final class Reports {
    public static void store(String path, String text) {
        try { java.nio.file.Files.writeString(java.nio.file.Path.of(path), text); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
```

The proposed Ceylon source:

```ceylon
import demo { Reports }
shared void run() {
    Integer total = 6 * 7;
    Reports.store("report.txt", "total: ``total``");
}
```

After compilation with explicit `--java-dependency`, a separate JVM launch with the same dependency writes UTF-8 `total: 42` to `report.txt` relative to the application's working directory. Compilation performs no write requested by this source. The façade owns its I/O and exception contract; Fenix adds no filesystem API, downloader or runtime service.

## Exact surface

All spec 004 restrictions remain unless explicitly extended here. Whole-owner admission continues to examine every accessible nonconstructor member, including unused members.

| Area | Approved contract |
| --- | --- |
| Java owner | Same public final top-level nongeneric ordinary class, direct platform Object superclass, no interfaces; same package/owner/member naming restrictions. |
| Methods | Directly declared public static, nonnative, nonsynthetic/nonbridge; one required positional parameter list, no type parameters, varargs, overloads, throws clauses or bean/reserved names. |
| Parameters | Exact JVM `J`, `Z`, or **`Ljava/lang/String;`**. Arbitrary mixtures and zero parameters. No `void` parameter. |
| Results | Exact JVM `J`, `Z`, or **`V`**. String results are rejected even when discarded or never called. |
| Calls | Existing identity-bound direct qualified calls and owner import aliases. No owner values/types, construction, instance members, fields/properties, references to callables, safe/spread/member-reference operators, named/static/wildcard imports. |
| Executable String arguments | Existing non-null built-in Ceylon String expressions: literals, scalar templates/concatenation, source-function results, locals/parameters and aliases resolving to the admitted identity. No implicit conversion from Integer/Boolean, optional value, null or unrelated same-named type. Existing scalar syntax/type restrictions still apply. |
| Void contexts | Direct call expression statements and expression bodies of declared-void source functions, under existing scalar rules. No void-valued local, operand, condition, argument or value return in executable code. Existing long/boolean result-discard statements remain valid. |
| Annotations on new reference surface | Initially support **unannotated** String-bearing signatures only. For an imported owner with a String parameter anywhere in its admitted surface, reject annotations on that owner or its package descriptor, and on each String-bearing method or its parameters/type uses. This conservative boundary includes otherwise harmless annotations. Private implementation annotations and unrelated primitive-only method annotations do not acquire semantics. Existing all-primitive owners retain 004 behavior. |
| Platform visibility | String is an internal physical carrier mapped to the actual bootstrap String declaration; no `java.lang` package is installed for source imports. Object/String symbol inspection and generated JDK calls do not expose JDK APIs. |

The annotation boundary avoids interpreting annotations partially or ignoring an explicit nullability/default contract. Use raw classfile annotation presence, including runtime-invisible and type-use attributes, so absence of annotation implementation classes cannot make an annotated signature appear unannotated. Existing recognizable Ceylon metadata rejection still occurs first as input error 2. Supporting legacy-style nullable/non-null annotations, JSpecify/default scopes or arbitrary annotated reference signatures requires a separate decision and evidence. No new rule rejects a previously admitted primitive-only owner.

Still excluded: String results, boxed primitives, `Object`/`CharSequence`, arrays, collections, generics, overloads/inheritance, exceptions declared by Java signatures, Ceylon optional execution, Java constructors/instance access, selected JDK access, named Ceylon modules, JPMS inputs, compiled Ceylon libraries and stable ABI. Parsing and ordinary Ceylon-only checking remain broader than compilation.

## Semantic and runtime decisions

1. **Preserve the real model.** Resolve String as the release-25 platform `java.base/java.lang.String`, using symbol identity/module provenance, never simple name or printed type text. A `demo.String` parameter is unsupported. Keep package-member lookup of indexed owners and declared-mirror reference closure from PLAN 4.6. No `Elements`, mirrors, tasks or file objects escape the reader.
2. **Unannotated String parameter mapping is `String?`.** This follows legacy `AbstractModelLoader.setParameters/getUncheckedNullPolicy`. Use the fresh bootstrap String declaration and optional union; retain `underlyingType="java.lang.String"` on an invocation-owned type, without mutating a shared/cached type. Keep physical descriptor in identity bindings. Do not declare a fabricated Java String Ceylon class or model the parameter as non-null merely to simplify lowering.
3. **Checking and execution have distinct boundaries.** Ordinary `typecheck` may accept `TextOps.write(null)` and optional String arguments according to the real model. `compile` still rejects these as unsupported scalar execution. This mirrors the established checker/backend distinction, preserves language typing and prevents accidental nullable runtime support. No implicit boxing or null conversion is added.
4. **Java `void` uses `Anything` plus `declaredVoid=true`.** It is not `Nothing`, String, a dummy scalar or a runtime `null` result. Preserve Java/static provenance and genuine parameter/container identities. Source checking may accept an inferred Anything from a void invocation; executable admission must reject it, preferably with a specific void-value message. Do not change the imported frontend to prohibit legal source-only Ceylon.
5. **Representation remains Java String.** Supported non-null Ceylon String values already use `java.lang.String` in scalar IR/emission. Pass the same value, without Ceylon boxing, charset conversion, copying, normalization or `toString()`. Java code can observe UTF-16 while Ceylon String semantics remain those of its admitted operations. Passing a value does not add String indexing, iteration or Java String member access.
6. **Evaluation and failures remain ordinary calls.** Evaluate all arguments once in source order; short circuiting retains existing rules. No catch/wrap is generated for runtime exceptions, errors, or class initialization failure. A throwing argument prevents later argument evaluation and the invocation. Declared throws remain unsupported even if an exception is unchecked. A façade may catch checked I/O and choose its own unchecked exception, as in the example.
7. **No String results in this milestone.** Legacy unannotated String results carry unchecked-null state; expected-type-sensitive fences and null-tolerant contexts differ. Mapping them to ordinary non-null String loses semantics; mapping every result to String? changes source typing; fencing every call changes null-forwarding/discard behavior. A non-null annotation-only result policy would require a precise annotation and trust contract. None is silently selected here.
8. **No new runtime artifact or dependency policy.** JDK 25 minimum/release, Gradle/dependency pins, five compiler JARs, ordinary application artifacts, explicit local classpath roots and separate runtime roots remain. No sibling reads, Ceylon installation, repository lookup, `.car`, CMR, JBoss Modules or forked javac. Private body dependencies remain the caller's runtime responsibility.

## Implementation paths and API implications

Production edits, once authorized, should be confined to the existing `typechecker` interop adapter, scalar lowering/IR as necessary, tests, acceptance script and implemented documentation. No grammar/bootstrap/analyzer redesign is required.

- `PreparedJavaDependencies`: retain existing validation, collision, metadata and fingerprint contracts; detach the raw annotation presence needed for the new reference-signature rule. Do not resolve/load annotations or broaden reference discovery. Package annotation presence is associated with the indexed package-info entry.
- `JavaSymbolReader`: recognize platform String parameters and VOID results; apply whole accessible surface policy before model installation. Keep real missing-reference `DEPENDENCY` distinct from known unsupported `UNSUPPORTED`. No inherited-member or overload selection is needed because the existing owner rules remain.
- `JavaInterop.attach`: construct the real optional String/declared-void models above. Preserve eager complete installation before declarations/imports, the identity-aware use gate before remaining semantic phases, and resolved-target validation afterward. Fresh bootstrap/model ownership and finally cleanup remain unchanged.
- Physical facts: replace the misleadingly narrow `JavaPrimitive` use with exact parameter/result kinds, e.g. `JavaParameterKind { LONG, BOOLEAN, STRING }` and `JavaResultKind { LONG, BOOLEAN, VOID }`; update `JavaStaticTarget` accordingly. Validate descriptor agreement in its constructor. This intentionally requires rebuilding Java clients of this public record; it is not a stable compiler-library binary compatibility promise. Keep high-level checker/compiler overloads/options/results and CLI syntax unchanged. Do not grow a general Java type algebra for three parameter and three result kinds.
- `ScalarLowering.call`: validate each actual non-null scalar argument carrier against the physical target, distinguish void result using its physical kind and declared-void model, and reject value use before emission. The optional formal is not permission to lower nullable actual values. Keep identity checks, `$bN` names and original-syntax admission intact.
- `ScalarIr` already has STRING/VOID and a dedicated external target. Keep invariant checking; avoid a void expression accidentally acquiring a scalar carrier. `JavaEmitter` already emits qualified direct invocations; preserve canonical `reference(...)` registration for **every** emitted type.
- `GeneratedJavaFileManager`, generated Program preflight, same-root recheck, javac isolation and `OutputPublication` should need no redesign. Preserve package/type capture filtering, empty source/module/processor paths, `-proc:none`, `-implicit:none`, retained internal-javac staging and nonreplacing publication/retry behavior. Do not emit adapters/bridges or reserve additional packages just for String parameters.

CLI keeps `--java-dependency` repeatable one-path inputs. No new option or script. Parser is unchanged. Root/format/metadata/changed-input failures remain **2**; source/semantic/unsupported surface/use/entry failures **1**; bootstrap/internal/generated-javac failures **3**; success **0**. Keep path/line/UTF-16-column diagnostics, origins, sorting and stderr/stdout separation. Expected unsupported constructs must never reach javac as internal failures.

## Small implementation increments

1. **Physical signatures and reference policy.** Add exact kinds, descriptor invariants, platform String identity and raw annotation admission; tests for directories/JARs, lookalike String, absent annotation classes, whole-owner failures and missing signatures. No broad loader port.
2. **Semantic integration.** Map String? with underlying carrier and void/Anything; test actual declaration identity, fresh repeated checks, diagnostics, aliases, null-argument checker behavior and early use exclusions. Production checker becomes usable for this surface before backend support is claimed.
3. **Backend.** Add actual-argument and result-context admission; compile/run text façade, both formats, verify descriptors and effect ordering. Keep output/publication and file-manager behavior unchanged. No returned String or nullable values.
4. **CLI acceptance and handoff.** Exercise copied distributions and new cases through real source launchers; run all baseline regressions and clean offline generation. Update README only now with executed commands, and PLAN/spec with exact results. Independent review is a subsequent closure step; implementation tests do not close the milestone.

## Behavioral acceptance matrix

Each negative compile must publish no application; input/source failures must not leave retained internal-failure staging. Verify at API and appropriate CLI boundaries. Parameterize directories/JARs where indicated instead of inferring one from the other.

| Behavior | Expected result |
| --- | --- |
| Reports.store example, directory/JAR, explicit runtime roots | Checker/compiler 0; runtime file is exact UTF-8 `total: 42`; compilation itself creates no report. No dependency classes copied. |
| Mixed String/long/boolean parameters, zero-arg void, long/boolean results, String source functions and templates | Exact values/descriptors, no boxing; void expression body works; nonvoid calls can be discarded. |
| Text fidelity | Empty, quotes, slash/backslash-u, controls, CR/LF, supplementary Unicode, combining sequences, existing literal-limit and large-concat fallback cases preserve values. |
| Aliases, same-spelled source symbols, distinct physical owners, reversed batches/roots | Correct identity bindings and runtime targets; fresh models per invocation; no alias-based physical name construction. |
| Null/optional actual to unannotated String parameter | Ordinary checker follows String? typing; compiler rejects unsupported actual execution with location/origin 1; no fake non-null formal. |
| Wrong scalar type/arity, missing method, named arguments | Existing semantic diagnostics/codes where applicable, exit 1. |
| Void used as local/return value/operand/condition/argument; print(void call) | Source semantic error or explicit backend admission error 1; never generated-javac error 3. Declared-void function call statement/expression-body controls succeed. |
| String result, even discarded or unused imported method | Whole-owner UNSUPPORTED / 1 before installation. String result remains excluded even if annotated non-null. |
| Annotation boundary | Raw visible/invisible/type-use/parameter/owner/package annotations on new String surface reject / 1 even without annotation classes; primitive-only policy unchanged; recognizable Ceylon metadata still / 2. |
| `demo.String`, boxed types, arrays, Object, CharSequence, additional primitives | Known unsupported / 1; genuinely missing referenced signature type is DEPENDENCY / 1. |
| One valid method plus invalid overload/field/instance/inherited owner/interface/throws/bean method | Whole imported owner rejected / 1, even if only valid member used. Unimported helpers remain outside owner adaptation. |
| Constructors, instance/field/callable/type/metamodel uses, user JDK imports | Existing admission/semantic failure / 1; no new platform source visibility. |
| Nested side-effect arguments and short circuiting | Left-to-right single evaluation; false &&/true || skip calls; throwing earlier argument prevents later effects. |
| Static initializer, void body exception, runtime-only missing helper | Check/compile execute no dependency initialization; runtime propagates native JVM failure without wrapping/retry; later output does not occur. |
| Missing runtime dependency | Separate launch fails with JVM linkage error; compiler does not bundle/download it. |
| Existing `b1`/`b2`, generated String/AssertionError/java/org/demo helpers, default/nested package-prefix helpers | Both formats remain executable with String parameters, including unused helpers accessible to dependency bodies. Preserve all 004 regressions. |
| Direct/hidden exact generated Program binary, malformed/changed inputs, duplicate roots/binaries/source packages, reserved platform packages | Existing structured input errors / 2 before emission/publication. |
| Manifest Class-Path, MR/module descriptors, metadata, hostile processors, source-only/ambient dependency | Existing isolation/rejection holds in reader and generated javac; no annotation loading. |
| Failure cleanup, handle release, output race/retry/internal-javac staging | Existing assertions unchanged and passing; new reference-signature failures release JARs. No retry of semantic analysis/whole compilation. |

Final implementation validation must retain the complete historical baseline: **168 tests, zero failures/errors/skips, and 115 copied-distribution acceptance processes** were independently passed for M4. These are historical counts, not a new 005 result or a target count after adding tests. Explicitly replace only the old exclusions that this approved scope supersedes (void returns and String parameters), with positive tests and retained neighboring exclusions. Do not silently delete tests or weaken assertions. Use a clean offline `clean check :cli:prepareCompiler` plus the updated acceptance runner and record new counts.

## Decisions before implementation and deferred questions

**Scope approved by the implementation request:** this façade-oriented String-input/void-result milestone, including unannotated-only new reference signatures and the checker/compiler null boundary. Its practical limitation is absence of text results/read APIs; widening that goal requires revising this spec before production work.

Recommendation among alternatives: proceed with this scope; then investigate nullable String results with optional/narrowing execution as a coherent next contract. Integer range loops are an independent useful language increment. Ceylon libraries should follow a dedicated ABI/version/metadata decision, not application JAR repackaging.

No decision here settles the permanent JVM backend, stable Ceylon library ABI, named-module/JPMS mapping, annotation ecosystem, boxed runtime or Java object interoperation. Implementation uncertainty remains in raw annotation association and all hostile naming combinations: the prototype does not implement the annotation gate and is not exhaustive. Resolve routine details with focused tests; if satisfying them requires exposing JDK declarations, changing null semantics, adding runtime support or weakening isolation, return with concrete options instead of expanding scope.

## Production implementation record (2026-10-31)

The user authorized this exact scope. Production work began at `c406172f2633b87bdf45f38402817e551c06889a` on `main`, with the existing modified PLAN and untracked 005 brief/spec/experiments preserved. Milestones 1–4 remain closed. No commits, agents, extra legacy sources or dependency/runtime artifacts were introduced.

Implemented separate exact parameter/result enums and descriptor invariants; release-25 platform String recognition; detached raw owner/package/method/parameter/type-use annotation presence; genuine fresh optional String and declared-void/Anything models; and scalar actual/result-context admission. The existing IR/emitter already represent direct String/void calls, so no bridges or runtime layer were needed. Input preparation/fingerprints, generated name/type isolation, standard javac restrictions, phase order and publication behavior remain intact.

New regression coverage exercises the specified semantics and annotation locations without annotation classes, both dependency formats, exact text bytes/descriptors, model ownership, null/optional rejection, void contexts, result exclusions, aliases, root/batch ordering, generated-name captures, missing runtime and JVM exception/evaluation behavior. Only the old void-return policy negative was superseded; all unrelated exclusions and tests stay enabled. The acceptance script retains its original probes and adds production String/void/annotation cases. `examples/java-text` and README provide a separately verified report example.

Exact commands, intermediate fixture corrections, full counts, evidence paths and validation limits are recorded in [PLAN section 5.3](../docs/history/milestone-05-java-text-effects.md#53-approved-production-implementation-2026-10-31). Production implementation validation and independent milestone closure are separate; independent review remains pending.

Final production acceptance: **178 tests** (99 frontend, 49 JVM, 30 CLI), zero failures/errors/skips; clean offline build executed all 24 tasks in 6m 31s. `verify-jvm.ps1` passed, and expanded `verify-java-interop.ps1` passed **190 copied-distribution processes**, preserving the original 115 plus 75 new probes. Evidence: `build/acceptance-jvm/20261031-131523-642fb503/`, `build/acceptance-java-interop/20261031-131020-b0c59156/`; root logs `build/m5-clean-acceptance.log` and `build/m5-interop-acceptance.log`. README report commands also passed with exact UTF-8 `total: 42`. These Windows/JDK 25 results do not establish other-platform or OS-enforced isolation support. Independent review remains pending; implementation validation does not close the milestone.

## Independent review closure (2026-10-31)

Independent review found no blocker and required no production or test changes. Clean offline regeneration passed all 178 tests with zero failures/errors/skips, and the copied-distribution acceptance runner passed all 190 processes. Eleven supplementary review processes verified cross-root package annotation rejection, return type-use annotation rejection without annotation classes, and static initialization only at application execution. Exact commands, logs and limits are recorded in [PLAN section 5.4](../docs/history/milestone-05-java-text-effects.md#54-independent-acceptance-review-2026-10-31). This closes Milestone 5 within this specification and supersedes historical review-pending statements above.
