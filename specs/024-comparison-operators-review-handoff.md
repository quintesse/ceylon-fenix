# M24 independent review handoff

Review against approved [spec 024](024-comparison-operators.md) and the
[implementation handoff](024-comparison-operators-implementation-handoff.md).
The user approved the original-backend named virtual dispatch policy and asked
for implementation, validation and independent review; the user subsequently
authorized closure and commit after round-1 approval.
Baseline: `62192a13e6650146da8441b27e63a5b2fe83ba58`. Shared working-tree candidate.
Current phase: closed after explicit user authorization on 2026-11-17.
See the [closure record](../docs/history/milestone-24-comparison-operators.md#2026-11-17-milestone-closure).

## Candidate and evidence

Frozen inputs: build/m24-validation/inputs-before.json, 628 non-Markdown paths,
SHA-256 eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89.
No input additions or deletions. Modified implementation inputs are only
ScalarLowering.java, GenericReferenceCompilerTest.java and the two existing
CLI comparable fixture files. Use build/m24-manifest.py after/all to capture
matching post-validation inputs and the final documentation inventory.
Coordinator-owned focused CLI passed its one case (zero failures/errors/skips),
wrapper 8s, command wall 8.7836s, test time 6.565s. The clean completion passed
329 tests in 516.5960156 seconds, exit 0; all 26 actionable tasks executed.
CLI39/JVM183/typechecker107, zero failures/errors/skips. Windows ESPERANZA,
Temurin 25.0.4.1+1-LTS, JAVA_HOME C:\Users\tako\.jbang\currentjdk, Gradle 9.2.1.
Evidence: build/m24-validation/completion.log and completion.json, counts.json,
per-module XML, test-identifiers.json and test-identifier-delta.json. The final
M23 328 testcase identities all remain, with the one combined operator case added.
inputs-after.json exactly matches inputs-before.json and its SHA-256 above.
The candidate-files.json inventory is generated after these evidence docs.
Focused GenericReferenceCompilerTest passed 12 cases, zero failures/errors/skips,
wrapper 47s (test time 36.076s), exit 0; build/m24-focused-jvm.log.

## Review seams

ScalarLowering.originalComparable is selected from the verified invocation-owned
library unit. comparisonOperator resolves that actual declaration's supertype,
uses validateApplication to prove the specific exact direct self-application,
requires K or exact Comparable<K> on the left and exact K on the right, and binds
the named root slot only from the verified declaration. Input validation precedes
erased boundary adaptation. This deliberately does not reuse spelling-based
lookup on source class methods. Existing explicit method-target interpretation
is unchanged. No emitter, IR, runtime, library or dependency change.

The syntax gate admits CompareOp but not WithinOp. Integer relational operators
retain the old binary scalar route; Integer CompareOp and String relations reject
before generation. Existing expression sequencing evaluates the MemberCall
receiver before its sole argument once each, and keeps skipped &&/|| regions lazy.

## Coverage and limits

The new combined API program covers all twelve inherited predicate truth cells,
all three canonical <=> identities, aliased Comparable and exact interface views,
receiver/right evaluation order, every named virtual override, and both skipped
Boolean paths. Existing map assertions retain all four original default lines.
Negative controls retain independent located unused-code failure, Integer
three-way, chained comparison, wrong-class and lookalike-protocol causes.
Scalar-only original-unit omission remains observable. The existing CLI family
runs the unchanged named calls followed by the exact accepted operator oracle
from class directories and executable JARs and checks java.base/publication.
No additional original body is introduced: seven unchanged files, twelve bodies.
Broader variance, native scalars, generic algorithms, equality and library ABI
remain outside approved scope. Full clean completion passed 83.4039844 seconds below the 600-second limit.
Independent review **APPROVED** M24 in round 1 with no actionable findings. M24 is closed with explicit user authorization on 2026-11-17. [Review record](../docs/history/milestone-24-comparison-operators.md#2026-11-17-independent-review-round-1)
