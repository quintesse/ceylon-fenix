# M123 optional fixed-pair transport

## 2026-11-22 implementation

The [approved M123 scope](../../specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance)
starts from M122 at `acef1277dc4cdfd76bea1e234ceac7083252412d`.
Direct typed helpers and immutable locals carry the exact optional
pairs `[String,Integer]?` and `[Integer,Integer?]?`. The private
JVM representation reuses the fixed Tuple reference and uses JVM null
for outer absence. Transport compares the checked pair types at
argument, return and storage boundaries so the common Java type cannot
authorize widening either position.

Positive `exists` evaluates and saves the reference once, then exposes
the checked present pair to the existing flat `let` lowering. A present
numeric row can still contain null in its second position. The existing
Tuple use analysis tracks the present binding and recognizes the
synthetic Null view in the else branch.

## 2026-11-22 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.optionalFixedPairs*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*ConditionalExpressionCompilerTest' --offline --console=plain
~~~

All 14 focused tests passed. The
[execution fixture](../../jvm/src/test/resources/programs/streams/optional-fixed-pairs.ceylon)
passed under `--limit-modules java.base`. Its output proves the
two-position reads, one evaluation per pair-producing operand, and the
distinction between a null reading and an absent pair. The grouped
rejection test verifies located JVM errors and fresh output absence for
an unsupported pair type, positional widening across the optional
boundary, mutable storage, object state and an escaping helper value.

## 2026-11-22 first frozen suite run

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, the wrapper exited 0 in **626.3307130 seconds**.
All 567 tests ran freshly and passed. The CLI, JVM and checker
contributed 57, 345 and 165 tests. The prior identifiers all remain.
The two added cases took 2.202 seconds in the JVM XML.

CLI tests started at 295.965 seconds after both JVM forks took the
available workers while CLI recompilation and staging were pending.
The equivalent M122 CLI tests started at 1.400 seconds. Their summed
case time was 330.204 seconds for M123 and 331.058 seconds for M122.
The first run exceeded the limit by 26.3307130 seconds. A retry with
current staged outputs uses the same command and input bytes.

The 556 before and after inputs match manifest SHA-256
`976ec25ddae20c303361704d0f092fad03a584167d2bbfc86f9c6c7f9fcf68d4`.
Timing, manifests, copied test XML, coverage delta and module timings
are in `build/m123/`. The staged typechecker and compiler also
accepted the fixture. The application printed the seven expected
lines with empty stderr under `--limit-modules java.base`.
The staged CLI rejected `[Integer,Integer]?` at a source location
with exit 1 and left the fresh output absent. The CLI captures
are in `build/m123/oracle/`.

## 2026-11-22 frozen candidate and completion

The identical offline command ran again after CLI staging and
compilation were current. The stopwatch recorded **586.0201267
seconds** through exit 0, 13.9798733 seconds under the limit. The CLI
task started after 1.362 seconds and ended after 334.345 seconds.
All three test tasks ran freshly and passed **567 tests** with zero
failures, errors or skips. The two new JVM cases took 2.080 seconds.
The CLI, JVM and checker totals were 57, 345 and 165.

The 556-input manifest matches the first run before and after.
Timing, manifests, copied test XML and comparisons are in
`build/m123/retry/`. The staged checker independently reports a
String and an Integer for the label pair and an Integer and an
Integer? for the numeric pair. `git diff --check` passed.

## 2026-11-22 independent review round 1

**CHANGES REQUIRED.** Review recalculated all 556 inputs against both
attempts' before and after manifests at SHA-256
`976ec25ddae20c303361704d0f092fad03a584167d2bbfc86f9c6c7f9fcf68d4`.
The retry log recorded all three test tasks executing, and the copied
XML contained 567 distinct cases with zero failures, errors or skips.
All 565 M122 identifiers remain and the two additions cover M123.
The retry exited 0 after 586.0201267 seconds.

With the staged compiler, an explicit `if (exists row = observe(...))`
evaluated the helper once for each guard and ran correctly with a numeric
second position, a null second position and an absent row. The staged
checker accepted optional positional widening, a negated exists guard,
a captured optional row and an optional row in a listed stream. The JVM
compiler rejected each with a located diagnostic and exit 1, leaving
the fresh output absent.

Reading the synthetic Null binding in a shorthand guard's else branch
triggers an internal compiler error. In `build/m123/review1/null-complement.ceylon`,
`if (exists row)` guards an immutable `[String,Integer]?` returned by
a direct typed helper. The else branch reads `Null copy = row;` and
reuses that value as an absent optional pair. The staged typechecker
exits 0. The staged compiler exits 3, with javac rejecting assignment
of the saved `$fixedTuple` to a `java.lang.String` local. The fresh
output stays absent and the compiler retains diagnostic staging.
The failing read reuses the snapshot's JVM carrier through the implicit
test path in `ScalarLowering.existsCapture` and `view`. Give the Null
complement a correctly typed emitted value, such as by reusing the
explicit presence-test capture path, and exercise the else read in
the existing execution fixture. Recheck one evaluation and distinct
outer and inner null behavior, then freeze and validate the fixed inputs.

Probe sources, commands, checker results, compiler diagnostics, and
runtime outputs are in `build/m123/review1/`.

## 2026-11-22 round 1 correction

The reviewer reproduced a javac error when the synthetic `else`
binding was assigned to an explicitly typed `Null` local. The implicit
exists capture had bound that local to the saved Tuple reference.
Optional fixed pairs now use the existing explicit presence test.
The present branch reads the saved Tuple as before. The absent branch
binds a Null value that can be read and passed to an exact helper.

~~~powershell
.\gradlew.bat :cli:prepareCompiler :cli:testClasses :jvm:test --tests '*StreamCompilerTest.optionalFixedPairs*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*ConditionalExpressionCompilerTest' --offline --console=plain
~~~

All 14 focused tests passed. The existing fixture now assigns the
else view to a typed Null local, passes it through the exact helper
and observes absence again. The reviewer's original fixture and the
site of the existing unsupported shape were checked against the staged
CLI. The reviewer fixture compiled and printed `result`, `outer null`,
`result`, `kept` and `8` with empty stderr under
`--limit-modules java.base`. The unsupported shape reported a located
error, exited 1 and left fresh output absent.
Captured commands and results are in `build/m123/revised/oracle/`.

## 2026-11-22 corrected frozen candidate and completion

The corrected candidate passed the same offline suite in
**582.4149462 seconds** through exit 0, 17.5850538 seconds under
the limit. All **567 tests** executed freshly with zero failures,
errors or skips. The CLI, JVM and checker totals were 57, 345
and 165. Test identifiers match the first candidate.

The CLI and JVM staging tasks were current. Both JVM forks still
acquired their workers ahead of CLI tests. CLI began at 252.547
seconds and ended last at 582.241 seconds. The timing comparison
shows that staging readiness alone does not determine worker order.

Both 556-input manifests match SHA-256
`78b5763c63addd93806b0b44f6822e47316dbd1c4b9c2e6226ea03e5fcbf1f48`.
The wrapper timing, matching input manifests, copied test XML,
test delta, timing comparison and staged probes are in
`build/m123/revised/`. `git diff --check` passed.

## 2026-11-22 independent review round 2

**APPROVED.** Review checked the current inventory and recalculated
all 556 hashes against the revised before and after manifests at SHA-256
`78b5763c63addd93806b0b44f6822e47316dbd1c4b9c2e6226ea03e5fcbf1f48`.
Only the lowering and execution fixture changed since round 1.
All three test tasks executed in the retry log, with 567 distinct XML
cases and zero failures, errors or skips. The 565 M122 identifiers
remain, and the two M123 cases ran. The suite exited 0 in 582.4149462
seconds.

The staged CLI compiled the original reproducer. Under
`--limit-modules java.base`, it printed `result`, `outer null`,
`result`, `kept` and `8`, with exit 0 and empty stderr. The explicit
presence test keeps the same snapshot for the present pair and emits
a null literal for the absent branch's checked binding. A separate
conditional-expression probe used the narrowed row in its present
arm and passed the Null complement to a typed helper in its absent
arm. It ran with one helper evaluation per guard. A direct exists
binding still distinguished numeric, null-position and absent-row
cases. A listed stream of optional pairs still produced located
diagnostics, exited 1 and left the fresh output absent.

Review verification, probe sources, commands and captured results
are in `build/m123/review2/`.

## 2026-11-22 closure

M123 closed after independent round 2 approval and the corrected
567-test offline run in 582.4149462 seconds. The working tree and
staged code, build inputs, tests and fixtures match the 556 reviewed
inputs identified above. The next approved milestone runs the original
`findPair` through the exact optional pair boundary.
