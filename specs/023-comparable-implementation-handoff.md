# M23 implementor handoff — after approval

**Closed on 2026-11-16 after independent review round 2 and explicit user closure/commit authorization.** Work from the closed M22 implementation at `ed3915c78c3915e9ea33304869bd4a2b5d6219df`. The [proposal](023-comparable.md) defines the domain, original caller and oracles. The [investigation](../docs/history/milestone-23-comparable.md) separates observed M22 behavior from M23 targets.

## 1. Execute a renamed user protocol

The following exact input passes the baseline checker. Its proposed output is `true\nfalse\n`. This proves execution on user declarations independent of the original interface's spelling.

~~~ceylon
interface Order<in T> given T satisfies Order<T> {
    shared formal Comparison relation(T other);
    shared default Boolean above(T other) => relation(other) === larger;
}
class Ticket(shared Integer n) satisfies Order<Ticket> {
    shared actual Comparison relation(Ticket other) {
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Boolean higher(Order<Ticket> lhs, Ticket rhs) => lhs.above(rhs);
shared void run() {
    value a = Ticket(1);
    value b = Ticket(2);
    print(higher(b,a));
    print(higher(a,b));
}
~~~

In JVM `ScalarLowering`, inspect `syntax`, `validateTypeParameters`, `validateApplication`, `validateGenericArgument`, the declaration inventory and `objectType`. Admit the constraint nodes only where typed admission subsequently proves this complete protocol shape. Inventory protocols and concrete direct applications before body lowering. Identify the parameter, bound owner, bound argument, satisfying class and substituted members by model identity. Stop at the owner/parameter identity when validating the recursive bound. Checking a finite `P<T>` edge must terminate without recursively expanding its bound. Keep existing arbitrary-bound, projection and parameter-bridge guards for other declarations. Validate typed applications reached indirectly (for example inside a Box or an inferred call), plus exact protocol view parameters, returns and aliases. No whole-program assumption that every model whose bound is well-formed has an executable implementation.

In `signatureCompatible`, `functionStage`, `call`, `reference`, `consumeArguments` and member-root binding, compare the class actual's checked signature with the inherited typed reference after applying the receiving class. For this protocol, compare the caller's argument against the checked applied parameter at the use site before consuming it at the slot's erased boundary. Keep the declared parameter of the concrete source body logically concrete. Emit one JVM Object input at the member root and introduce a fresh binding with one checked reference cast to the actual class at entry when required. Feed that binding to the existing body, including closures. This keeps explicit default refinements and calls through direct or interface receivers on the same virtual slot. The existing `CastExpr`, typed local and ordinary `MemberCall` are suitable building blocks; carry source locations through `ScalarIr`, `ExpressionRegions` and `JavaEmitter`. Avoid an overload that only works on direct class calls. Javac's existing covariant-result bridges alone cannot adapt the input on an erased interface.

Exercise the renamed checkpoint, full comparison table, evaluation and override oracles in the existing generic-reference/interface execution families. Include a second direct concrete implementation with its own exact application, and retain the frontend wrong-class-argument case. A typed signature mismatch must fail before generation, rather than surfacing as a Java compilation error or ClassCastException.

## 2. Execute the unchanged unit through both checker routes

In the semantic package, follow `LanguageBootstrap.read/load`, `CeylonTypechecker`, `TypecheckResult` and `VerifiedComparisonUnit`. Bind one internally constructed invocation-owned capability to the verified complete Comparable unit, using the actual parser bytes and digest recorded in the investigation. Verify the single interface, recursive parameter/bound, formal, four default members, parameter identities, return declarations, comparison results and case references. Preserve metadata on its actual owners, including the interface's six `see` targets, its `by`/`tagged`, the formal's `see(function equals)` and each default's `since("1.1.0")`. Use the existing bootstrapped resources and prepared/ordinary analysis. Fresh invocations own distinct models and public result constructors cannot confer executable origin.

In `ScalarLowering.lower`, identify direct demand from checked types, uses and genuine named imports, including aliases. A selected Comparable unit has a verified executable dependency on Comparison. Select each unit once before member inventory. For this pair a checked explicit dependency suffices; a general bootstrap reachability/linking subsystem is beyond the checkpoint. Keep the reverse `Comparison → Comparable` metadata edge inert, including the Comparison-only caller from M22. A named Comparable import alone is a useful directional test since it contains no user expression referencing Comparison. A homonymous user protocol or a supplied matching source label cannot confer trusted origin. Include the new protected label in `loc` handling. Preserve no-use omission and missing/changed/swapped byte failures in the existing `OriginalAndOrTest` family.

For all four defaults, inspect the generated source map and `javap -c -p` output. Verify original lines 98, 104, 110 and 116, ordinary virtual invocation of the concrete comparator via the formal slot, reads of the original lazy case values, identity and negation semantics, and a typed recovery at the concrete entry. Show one original default implementation per declaration across both concrete applications. Do not implement the results with Java Comparable, scalar comparator intrinsics or a name-indexed case table.

## 3. Package and verify

Extend the existing JVM behavioral tests and real relocated `CompileCommandTest`/program resources. Use the exact spec caller and stdout for class-directory and executable-JAR launches with isolated inputs, exit 0, empty runtime stderr and only `java.base` application dependencies. Cover a located valid-but-unsupported declaration in a mixed batch, absence of a fresh output, and preservation of previously published bytes using the existing CLI harness. Keep frontend-invalid, executable-unsupported and bootstrap-resource failures distinct. Share a compiled application across compatible success checks to conserve time.

During edits, run affected tests or individual methods in `GenericReferenceCompilerTest`, the relevant interface family, semantic `OriginalAndOrTest` and CLI `CompileCommandTest`. Use ordinary test resources. Avoid new milestone gates, standalone acceptance runners and repeated whole-bootstrap launches for each truth-table cell.

For the proposed compiler generation/distribution change, freeze code/build inputs/fixtures, then perform one clean offline completion run from the root with JDK 25:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$exit = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exit
~~~

Require exit 0, fresh CLI/JVM/typechecker tasks including real packaged runs, no unexpected failures/errors/skips and strictly **less than 600 seconds** measured wrapper-to-exit. Closed M22's comparable clean measurement left about 35 seconds. This is historical headroom, not a forecast. Reuse test setup and existing relocated processes where useful. If essential coverage exceeds budget, record the measured cost and leave the milestone open. Record final command, JDK/environment, elapsed time, counts, coverage delta, frozen inputs, source provenance and source-map/bytecode evidence in [development feedback](../docs/history/development-feedback.md) and the milestone history. The [validation guide](../docs/usage/development-feedback.md) governs alternative completion commands if actual change classification differs. Independent review may reuse matching frozen evidence.
