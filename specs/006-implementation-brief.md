# Milestone 6 implementation brief

Status: **in progress**. Contract: [006](006-nullable-text-results.md).

Read AGENTS.md, PLAN.md, README.md, specs 002–005 and the 005 probes first.
Baseline HEAD was verified as cea40bb93cd433097e1a5db9081890f9e6c1a232 with
a clean working tree. Preserve M1–5 closure and existing changes; no commits,
publication or delegation are authorized by this implementation request.

1. Record contract/evidence and reproducible real frontend model probes.
2. Extend JavaResultKind, symbol/provenance recognition, raw annotation policy
   and real models. Reject result execution until safe lowering exists.
3. Implement nullable source transport and exists together; verify source-only
   helpers. Track possible null independently at every consumption boundary.
4. Enable returned Java text through these rules; test absent/present, snapshots,
   repeated reads, synthetic else/GuardedVariable identity and runtime failures.
5. Run clean offline tests and copied CLI acceptance; document implemented usage
   only after verification. Leave independent closure explicitly pending.

Trace CeylonTypechecker/SemanticPipeline, PreparedJavaDependencies,
JavaSymbolReader/JavaInterop/JavaBindings/JavaStaticTarget, ScalarLowering/IR/
JavaEmitter, CeylonJvmCompiler/GeneratedJavaFileManager/OutputPublication and CLI
before changes. Do not port the obsolete loader/runtime. The unsafe 005 returned
String overlay is a negative control, never production code to copy wholesale.

No unresolved semantic choices: follow the approved contract. Broader nullable
types, annotation interpretation, reusable ABI and module packaging remain
deferred design questions. Record newly discovered limitations explicitly.
