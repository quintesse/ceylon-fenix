# M14 implementor handoff

**Historical handoff:** M14 is now closed following independent review and user
authorization on 2026-11-13; see [closure §14.5](../docs/history/milestone-14-instance-state.md#145-milestone-closure-2026-11-13).
The instructions below record the implementation-stage boundary.

2026-11-12. **ACCEPTED FOR IMPLEMENTATION.** The user accepted spec 014 in full;
[authorization §14.2](../docs/history/milestone-14-instance-state.md#142-user-acceptance-and-implementor-handoff-2026-11-12)
records approval. Implement all three checkpoints and their validation. M14 remains
open; importing library code, milestone closure and commit are not authorized.

## Contract to carry forward

Read AGENTS, PLAN, [spec 014](014-instance-state.md), its
[investigation](014-instance-state-investigation.md) and
[history](../docs/history/milestone-14-instance-state.md). M1–M13 are closed;
baseline is `e8bbe4495210af15dbc0b64449742e9f8d35f8e1`. Preserve the M13 P2 guards,
M12 sequencing/performance fix and all current execution/diagnostic/publication
guarantees. The [source/probe runner instructions](experiments/014-instance-state/README.md)
distinguish frontend success, current backend rejection and actual M13 execution.

Implement **all three** checkpoints in spec 014. Approval authorizes private
retained parameters, eager immutable/private mutable fields and lexical
initialization; it does not authorize public setters,
top-level/object initialization, callables, wider generics or library linking.
No original library source/API/body change or new dependency is needed.
Preserve the existing uncommitted planning documents and experiment fixtures.
Do not rerun the planning approval process or stop after a single checkpoint.

## Suggested implementation sequence

1. Inventory `ScalarLowering.objectType`, member discovery/binding, constructor
   argument consumption and read/write paths. Identify constructor parameters,
   own stored attributes, locals and getter slots by frontend declaration identity.
   Keep applied generic type checks separate from erased physical storage. Do not
   let a parameter/field name collision or same-erasure types collapse identities.
2. Split IR constructor signature, storage declarations and ordered initializer
   body. Preserve source locations. A field is not necessarily a constructor
   argument or an exposed getter. Provide owning-instance storage read/write
   operations rather than smuggling raw source identifiers into emitter text.
   Keep immutable versus variable state explicit and preserve shared virtual slots.
3. Implement checkpoint 1, then checkpoint 2. Use the linked runnable fixtures
   below as exact small gates; add focused identity/order/carrier tests and
   exclusion negatives. Keep remaining checkpoint forms rejected before emission.
4. Implement checkpoint 3 by lowering initializer regions with the same rules
   as method regions, while distinguishing persistent direct-body fields from
   nested-block locals. Check frontend rules before lowering; no relaxation of
   definite assignment, self escape or default/formal/inherited initializer access.
   Emit parameter binds then lexical operations in the constructor body.
5. Complete spec 014 §5. Update old negative expectations only for admitted forms.
   Preserve planning probes as a historical baseline; create a **new production
   runner** for M14 execution rather than rewriting run.py into evidence it never
   produced. Record actual output, diagnostics, hashes, source maps and binary
   inventory. Review generic casts/result bridges in state as well as scalar tests.
6. Append implementation evidence to history without rewriting investigation
   results. Prepare independent review covering all checkpoint/exclusion families,
   then await separate user authorization for closure/commit.

## Runnable checkpoint fixtures

- [Checkpoint 1](experiments/014-instance-state/checkpoints/immutable/run.ceylon):
  private parameter plus eager shared immutable property. Exact stdout
  `init\n3\n3\n`, exit 0, empty stderr after implementation.
- [Checkpoint 2](experiments/014-instance-state/checkpoints/mutable/run.ceylon):
  persistent private counter with two independent instances. Exact stdout
  `1\n2\n1\n`, exit 0, empty stderr after implementation.
- [Checkpoint 3](experiments/014-instance-state/candidate/): complete canonical
  app; exact [26-line oracle](experiments/014-instance-state/candidate.expected.txt).

For the first two, compile the respective run.ceylon with the current
`java -cp 'cli/build/parser/lib/*' cli/compile.java --out <fresh-output> --entry run <file>`
command, then execute generated Program. These commands are **future positive
gates**, not claims they succeed on M13. Baseline run.py checks that they parse,
typecheck and currently reject without emission.

## Validation gates and review seams

From the project root, using JDK 25, the required final regression sequence is:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
python specs/experiments/007-bounded-loops/run.py --jdk $env:JAVA_HOME
python specs/experiments/008-reference-objects/run.py --jdk $env:JAVA_HOME
python specs/experiments/009-interface-implementations/production.py --jdk $env:JAVA_HOME
python specs/experiments/010-interface-properties/production.py --jdk $env:JAVA_HOME
python specs/experiments/011-interface-chains/production.py --jdk $env:JAVA_HOME
python specs/experiments/012-conditional-expressions/production.py --jdk $env:JAVA_HOME
python specs/experiments/013-generic-references/production.py --jdk $env:JAVA_HOME
# Add the new M14 production runner once implemented; it does not exist yet.
```

These were **not** run for this planning change except the separate up-to-date
prepareCompiler task recorded in history. No task may be described as fresh when
Gradle reused its outputs. Record clean versus cached results explicitly.

Review constructor argument/RHS failure order; field reads around later expression
regions; two-instance separation and alias visibility; frontend-invalid forward/self
references; generic type identity; private versus shared/virtual reads; whole-batch
unused/untaken admission; source-map attribution; collision inventory and no runtime
compiler dependency. Run name/package/declaration permutations, not only reversed
argv. Existing dependency recheck, javac input isolation, no-partial-publication,
race and useful internal-failure retention are required regression seams.

For failed post-construction writes, a separate handwritten **test harness** may
reflectively invoke generated methods, catch the explicit helper's exception and
reread generated state. Record it as harness code, not a reimplementation of the
program or original library execution. Keep the throwing helper an explicit local
test dependency; do not expand Java interop to pass arbitrary source objects.

## Decisions to escalate, not silently enlarge

An admitted frontend-legal program that cannot use the proposed field/constructor
representation must be shown with its exact failure and options. Shared setter
dispatch, default/late state, top-level retry/cycles, closure cells, new bridge
families, runtime boxing, trusted library mode and ABI choices require a separate
bounded decision. Routine binding/IR organization is not an approval question.

At completion, report this as compiler prerequisites for unchanged library bodies.
Keep original byte hashes/APIs and all excluded declarations intact; zero new
original-library closures is the honest expected result. A future milestone must
measure native/generated class closure and source selection before claiming reuse.
