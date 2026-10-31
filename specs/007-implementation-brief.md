# Milestone 7 implementation brief

Status: **approved for implementation**. Authoritative contract: [007](007-bounded-loops.md).
No further scope approval is required. Do not commit, publish, delegate or contact
other chats. The sibling legacy checkout is read-only reference, never an input.

Read AGENTS, PLAN, README, specs 002–006 and available implementation briefs.
Verify HEAD/status and preserve newer work. Baseline is clean 0b441cdcab8acabc83a21dd1a8d7800c055e1c3f.
Preserve M6's 187-test independent closure, 26-process nullable acceptance and
separate 190-process implementation interop evidence.

Trace ScalarLowering/ScalarIr/JavaEmitter, compiler/file-manager/publication,
checker/pipeline, ControlFlowVisitor and DeclarationVisitor guarded bindings.
Implement in reviewable increments: A transfers on existing while loops;
B direct literal spans sharing loop targets; C copied-distribution acceptance/docs.

Use explicit invocation-owned loop identities and identity-targeted transfers.
Push/pop targets with finally, including rejected declarations; no targets leak
across functions. Carry validated integer endpoints and iterator binding in a
typed span payload, not a Range value kind. Validate endpoint syntax separately
then reuse existing literal lowering before BigInteger distance computation.

Emit deterministic private labels, a private cursor and immutable iteration
binding. Java for-update performs `more=cursor!=last; cursor=more?cursor+step:cursor`
(comma-separated Java update expressions), so continue advances but break/return/
throw do not. Preserve reachability barriers and nonvoid defensive epilogues.

Investigation artifacts under build/experiments/007-investigation/16d3248d contain
17 frontend/compiler cases, 11 detail cases and 980 standalone loop comparisons.
These demonstrate feasibility, not production support. Preserve useful probes
under specs/experiments/007-bounded-loops; keep logs under ignored build. Durable
acceptance must not depend on disposable artifacts or the sibling checkout.

Full validation commands and required cases are in spec 007 and the approved user
contract. Record implementation progress separately from investigation evidence
and independent review. No unresolved scope decision authorizes broader language
semantics, dynamic bounds, general ranges or ecosystem machinery.

Implementation handoff: A–C are implemented and the clean 200-test regression and
35-process loop acceptance pass. The implementation is in ScalarIr, ScalarLowering
and JavaEmitter, with LoopCompilerTest, neighboring exclusion updates and the
copied-distribution runner. README now documents verified behavior. PLAN §7
records actual commands/results and corrections; independent review and closure
remain pending. Review the approved boundary, including existing frontend errors
and M6 guard identities, without treating planning probes as production evidence.
