# M30 planning record — practical Integer and Float

## 2026-11-17 direction accepted; acceptance contract for approval

The user selected practical Integer/Float execution before the remaining numerical protocols and requested a concrete acceptance spec and implementation handoff. This supersedes the narrow Ordinal/Enumerable proposal. It authorizes planning; implementation approval, independent review and closure have not occurred. The [earlier evidence](milestone-30-enumerable.md) and [two-delivery feasibility assessment](../../specs/030-numerical-scope-investigation.md) remain historical inputs.

The [acceptance contract](../../specs/030-practical-numbers.md) selects signed long/binary64 direct computation and a per-application box for the four original numeric protocol views and generic plus/times. It enumerates scalar slots, operator pairs, supported writable targets, exceptions, diagnostics and packs. It explicitly recommends the pinned JVM outcomes for modulo zero, Float-to-Integer at +2^63 and negative Integer powers at bases ±1. The [handoff](../../specs/030-practical-numbers-implementation-handoff.md) lists authorities, packaging changes and checkpoints. The target is three newly executed Ceylon predicate bodies on Float, a cumulative 29 bodies, 17 complete files and four partial files. Native method reuse and packaging adaptations have their own accounting; the current demonstrated counts remain M29's 26/17 plus three partial files.

### Focused planning evidence

Closed M29 `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc`, Windows PowerShell, Temurin 25.0.4.1+1-LTS, staged compiler. The exact 24-output-line Ceylon caller in the spec **typechecked with exit 0**. Compilation exited 1, starting with AddAssignOp at 5:27, PostfixDecrementOp at 5:39, and FloatLiteral at 8:69; empty stdout, absent fresh destination. A separate JDK-only arithmetic/formatting control (`Oracle.java`) printed the listed stdout. That control models the selected comparisons and bounded mixed equality; it is not a Ceylon execution or a test of the new boxes. Additional sources with Numeric<Float> and Summable<Integer> views, an ordinary recursive Numeric-bounded function, a bound `2.0.times` reference and nested `i+=(i+=2)` all typechecked.

The checker independently rejected mixed ordering (`i<f` 3:11 and `f<=>i` 3:23), narrowing `i+=f` 4:5, increment of Float 4:13, Float remainder 5:11 and the two mixed named plus calls at 6:18 and 6:40. A source containing `Number<Integer>`, `Float?` and Object-typed equals input checked, but failed backend admission. New tests need to distinguish frontend errors from backend restrictions and ensure the valid newly admitted witnesses no longer trigger the old guard.

An invocation-owned bootstrap probe verified the fully typed expression trees of `Float.undefined`, `Float.infinite` and `Float.finite`. References resolve to the genuine package infinity and the actual Float.undefined owner. The infinity resource contains distinct header, JVM and JS owners; only the single JVM constant is needed. The three printed predicates and the field-binding adapter must be tracked separately. Whole-stream comparisons matched Fenix resources, staged typechecker JAR and pinned upstream for Integer, Float, infinity, AssertionError, Exception and OverflowException. The first three hashes and Java source hashes appear in the handoff. The three error resource hashes (in that order) are `3ed6dc32ab5abc908bb92263fb7dc7cb3ca9cc211a156ef0e7a13363a623c4d8`, `ed4a859dc3e4737cc3ccead06928ca7f385ebbbe2747b5378a27f0fb817c4ad1` and `3bd2a82009ff4634dfda9d9ccda176bd5610cc45a2164428f085527052c58f17`.

To reproduce, save the first spec block as `accept.ceylon` in a scratch directory. Run from ceylon-fenix:

~~~powershell
$p='build/m30-practical-spec-c78084e'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/accept.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/out-$([guid]::NewGuid())" "$p/accept.ceylon"
~~~

Local scratch retains the complete inputs, command/stream/exit JSON, `Oracle.java` and `expected.txt`, `Owners.java` and `owners.txt`, and `pins.py` for source bytes. Only explicit reference/provenance reads used the sibling checkout. The M29 clean completion took 479.8253209 s with 345 tests, exit 0. No new full suite was run and no M30 production implementation has been made.

## 2026-11-17 user approval and implementation phase

The user approved the entire practical-numbers contract, including modulo-zero
ArithmeticException, Float.integer saturation at +2^63 and Integer negative
powers at bases ±1. Implementation and independent review are authorized;
closure and commit remain separate. Phase: implementation, review round 0.
The prior planning statements above are historical.

The first runnable checkpoint compiled the exact 24-line caller through the
staged public CLI and executed with `--limit-modules java.base`, matching all
24 expected lines. A separate protocol-view probe exercised native minus,
retained scalar/protocol methods, a renamed bounded generic and nested updates.
These editing probes are not completion evidence.

## 2026-11-17 implementation candidate and validation

Phase: **ready for independent review round 1**. Independent review has not occurred; review round 0.
Closure and commit remain unauthorized. The entire accepted practical-numbers
contract, including all three pinned JVM choices, is implemented through normal
checker/compiler/CLI entry points. The superseded Enumerable proposal remains historical.

The backend adds binary64 carriers/literals, native arithmetic/members, exact
numeric protocol views, private per-application boxes and closed callable
boundaries while emitting one original plus/times body across native and source
witnesses. The actual three Float predicate trees lower with an evaluated primitive
receiver. Local updates snapshot old value before the RHS, compute once and store
only after normal completion. Existing primitive II operations retain their IR
and omit native artifacts. Native protocol identities come from the exact verified
original map. Unary-positive native view recovery uses NumericCastExpr; source
self recovery preserves its existing cast and identity. The source/branch/callback,
computed getter, stored field and retained-method regression executes real products.

Native inputs are packaged/pinned and staged transactionally. Imported helper
excerpts retain `ceylon.language`; compiler-owned NumericValue is in
`org.eclipse.ceylon.fenix.runtime`. Only the explicitly approved original throwable
counterparts use the required ceylon.language identities. Read failures/tampering
are internal failures; ordinary output-write failures remain I/O failures.
Huge valid exponents produce the required warning/error rather than leaking the
narrower BigDecimal exponent range. The general parser-corruption probe now uses
unpinned Character, retaining its diagnostic assertion; dedicated Integer pins
continue rejecting corruption before parsing. See [IMPORTS](../../IMPORTS.md).

### Executed completion evidence

Windows NT 10.0.26200.0, PowerShell, Temurin 25.0.4.1+1-LTS,
`C:\Users\tako\.jbang\currentjdk`, pinned Gradle 9.2.1, provisioned offline
inputs and the existing two bounded JVM workers. Frozen exact command:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**499.4791255s through wrapper exit, exit 0**, all 27 participating actionable
tasks executed. **352 fresh tests: 39 CLI / 206 JVM / 107 checker**,
zero failures/errors/skips; 100.5208745s below the limit. Seven new JVM test IDs extend existing
behavior families; no baseline ID was removed. Real CLI/classes/JAR processes
execute freshly. Supplemental standalone public-CLI classes and executable-JAR
launches match the exact 24-line oracle with empty stderr and only java.base;
commands/streams and retained products are under `build/m30-validation/acceptance/`.

649-input before/after inventories match SHA-256 `24d45f5809ed35552c5ecf80f8ac030089cffb8d3df87873ddc780e26c5a9645`. There are 14 added
implementation/resource/fixture/license inputs and no deleted inputs relative to
closed M29 `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc`. The final candidate inventory
includes all tracked and nonignored paths, separately from this implementation
manifest. All 200 original Ceylon streams match closed M29, pinned upstream and
the freshly built typechecker JAR. There are zero Ceylon/API adaptations.

Native retention: 71 exact I/F method descriptors, 67 unchanged normalized-text
bodies and four documented compare/equals adaptations; two adapted helper shells,
three bounded throwable counterparts and one compiler-owned tag/payload seam have
separate accounting. Original source execution reaches 29 bodies in 17 complete
unchanged files plus four intact selected-body files. No complete Integer/Float,
infinity or exception API execution claim is made. Packaging/provenance review is
in `build/m30-validation/packaging-review.json`. Build/runtime inputs are local
packaged resources; only development provenance checks read the sibling checkout.

### Earlier attempts and focused corrections

- Attempt 1: 555.5861011s, exit 1; CLI 39 passed, JVM 206 ran with six unchanged
  primitive IR/product-shape assertions failing. Corrected production II dispatch
  instead of loosening assertions; 14 affected checks passed in 40s.
- Attempt 2: 587.8497132s, exit 1; all 352 tests ran, only the generic corruption
  probe's pre-pin parser-diagnostic assumption failed. Its Character replacement,
  huge-exponent handling, resource-read failure mapping and exact protocol identity
  checks passed the four targeted checks in 14s.
- Attempt 3 was canceled by coordinator request for the mandatory runtime namespace
  correction. Gradle daemon interval 373.564s; exact wrapper stopwatch was canceled,
  so no complete timing is claimed. CLI passed; JVM was interrupted. Real classes/JAR
  feedback after the correction passed in 19s.
- Attempt 4: 615.2871579s, exit 0, 352 fresh tests, but over budget by 15.2871579s.
  A later exact unary-positive native-view probe reproduced internal javac casts;
  the corrected existing matrix test passed in 6s. This prior green input does not
  establish validation of the final candidate.

All prior logs/manifests/reports remain in attempt1–attempt4. No test, behavior
family or timing deadline was removed/increased. A bounded JFR sample found warm
ordinary compilation dominated by existing bootstrap.analysis (1.19–1.33s), with
lowering 0.47–0.55ms, javac 37–50ms and staging about 2ms. Sampling was dominated by
existing semantic visitors/model lookup, with no native helper/lowering hotspot;
about 37GB of 64GB memory was free and workers were CPU-active. Broader unchanged
families varied substantially against M29. This is measured timing risk, not a
claim that the over-budget run passed the completion criterion.

Full evidence: `build/m30-validation/` contains completion/log, copied XML, counts,
test IDs/delta, matching manifests, resource/native retention ledgers, focused
reports, profiling, isolated products and complete candidate identity/patch.

### 2026-11-17 independent review, round 1 of 3

**CHANGES REQUIRED.** Reviewed closed M29 base `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc`.
Before writing this record the reviewer independently enumerated the tracked and
nonignored paths and checked all 809 file hashes, including the 649 frozen
implementation inputs. Complete inventory SHA-256
`070ba2dc4940d7cd860aa685302734f56c256e33159cfbdd244317c7d616feb2`.
Before/after implementation manifest SHA-256
`24d45f5809ed35552c5ecf80f8ac030089cffb8d3df87873ddc780e26c5a9645`.
Reused the matching clean offline run above (499.4791255 seconds, exit 0, all
27 tasks executed). Recounted the 352 XML cases (39 CLI, 206 JVM, 107 checker,
zero failed, errored or skipped) and checked the delta of seven additions and
zero removals. Independently replayed the class and executable JAR commands on
java.base, compared both outputs to the 24-line oracle including empty stderr,
and reran jdeps (java.base).

The review traced the checked declarations, generic-body and native slot
selection, primitive/native-box and fixed Integer argument conventions,
sequencing regions, literal diagnostics, predicate source maps, resource
failure handling and generated product assembly against the accepted matrix.
The completed tests include native/source sharing of the original times body,
an IR assertion on the overriding minus slot, located rejection in unused
declarations, exceptional update paths and the three pinned JVM discrepancies.
The reviewer independently compared all 200 Ceylon streams against both pinned
Git trees and the compiled typechecker JAR. The four full upstream Java file
digests matched. The retention ledger has 71 distinct descriptors, 67 unchanged
bodies and the four documented compare/equals adaptations. The Ceylon execution
accounting remains 29 bodies in 17 complete unchanged files and four intact
files with selected bodies.

The following fresh-source probes used the staged public compiler with
`java -cp "cli/build/parser/lib/*" cli/compile.java --entry run --out <fresh-output> <source>`.
Exact arguments, outputs, exit codes and controls are in
`build/m30-validation/review1/results.json`. Both failures produced empty
stdout and left the requested destination absent.

1. **P1 — A scalar argument to an indirect protocol-view parameter reaches javac unboxed.**
   In `ScalarLowering.call` around line 1846, indirect invocation checks each
   argument with `consume` and forwards the original expression to
   `IndirectCall`. Compile
   `Float recover(Invertible<Float> x)=>+x; shared void run(){value callback=recover; print(callback(2.5));}`.
   The command exits 3. Javac reports that a double cannot be converted to the
   generated Invertible interface at Program.java:48. Calling
   `recover(2.5)` directly and passing an explicitly widened local to the
   retained callback both compiled and printed 2.5. Apply the argument boundary
   conversion after the exact-signature check, preserving receiver/argument
   evaluation order. Extend the existing callback/view test with retained
   callbacks accepting scalar I and F arguments to their matching protocol
   views, including a marked argument evaluated once. Verify the application
   compiles, runs and produces the recovered values.
2. **P2 — An unsupported wide Float constructor reports an internal compiler failure.**
   `ScalarLowering.objectType` around line 2257 appends the constructor
   parameters without the JVM slot-limit check used for methods and closures.
   Generate an unused `class Wide(Float p0, ..., Float p127) {}` next to
   `shared void run(){}`. Each double uses two slots and the instance consumes
   one. The command exits 3 with javac's `too many parameters` at Program.java:133.
   The 127-Float control compiles and runs. Check the 254 explicit parameter-slot
   maximum on the checked source constructor, counting I and F as two slots
   and other carriers as one. Verify the boundary case executes and the
   excessive case receives a located unsupported diagnostic before emission,
   exit 1, empty stdout and no fresh destination. Include a mixed-width case
   to distinguish slot count from argument count.

Sol should address both findings, freeze the revised inputs and run the required
timed clean offline completion before independent review round 2. This review
changed only this milestone record and ignored probe artifacts.

### 2026-11-17 round-1 fixes and revised round-2 candidate

Phase: **ready for independent review round 2**. Both findings are addressed by the implementor and await
independent verification; no approved verdict, closure or commit is claimed.
The independent round-1 record and original candidate/evidence remain preserved.

- P1: indirect invocation now consumes each argument and applies the same checked
  boundary conversion used by direct calls before constructing IndirectCall.
  The existing native callback/view matrix includes retained Float and Integer
  callbacks called with scalar arguments, direct controls and callee/left/right/
  dispatch markers. Each marker executes once in that order. Existing abrupt
  tests cover throwing left/right scalar arguments to retained protocol-view
  callbacks, skipping later operands and dispatch; source-witness controls remain.
- P2: source constructors count JVM carrier slots, using two for Integer/Float
  and one for other admitted carriers, and reject more than 254 explicit slots
  before emission. A 127-Float constructor actually executes. Unused 128-Float
  and mixed-width 255-slot classes receive located unsupported diagnostics before
  emission. CLI checks assert exit 1, empty stdout and no fresh destination.

Focused four-case feedback passed in **23s**. Fresh staged public source-launcher
replays confirm the review's indirect example now exits 0 and prints 2.5, the
128-Float class exits 1 without output publication, and the 127-Float control
compiles/runs. Exact streams/commands are in
`build/m30-validation/round2/focused-public-repros.json`.

Revised frozen completion command:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Same JDK/OS/Gradle/offline environment and existing bounded workers as above.
**502.9410019s through wrapper exit, exit 0**, all 27 actionable tasks executed;
**353 fresh tests (39 CLI / 207 JVM / 107 checker)**, zero failures/errors/skips;
97.0589981s below 600s. One constructor test ID was added relative to the reviewed candidate;
none removed. The real CLI class/JAR case executed freshly. Source preservation
remains all 200 original streams unchanged against closed M29, pinned upstream
and the fresh typechecker JAR. Native accounting is unchanged at 71 descriptors,
67 unchanged bodies and four documented adaptations; Ceylon accounting remains
29 bodies in 17 complete unchanged files plus four intact selected-body files.

649 revised inputs match before/after SHA-256 `da6dbdad855ced1927ea32b272982fc2a54f7bf81dcefe6a86175884b74762f2`. Exactly four inputs
changed from round 1: ScalarLowering, GenericReferenceCompilerTest,
InstanceStateCompilerTest and CompileCommandTest. None added/deleted. The delta,
complete candidate inventory/patch, XML, counts, IDs, resource/native ledgers and
focused evidence are under `build/m30-validation/round2/`; round-1 data is retained
in its original locations and `round1-candidate/`. No unrelated scope, dependency,
source/API, deadline, concurrency or test-coverage reduction was introduced.

### 2026-11-17 independent review round 2

**APPROVED in round 2 of 3.** Both round-1 findings are resolved. Phase:
**awaiting user closure**. Reviewed the working tree against closed M29
`c78084e4c6a642edb2684c0ca5114ad7b3ce92cc`. Independently enumerated and
verified all 809 candidate paths and every size/hash against the pre-verdict
inventory, SHA-256 `5efa126123b27ef841678519ad21c5f5b1e112dc8aacb0eb93a581280f7455cb`.
Both 649-input manifests match those files, SHA-256
`da6dbdad855ced1927ea32b272982fc2a54f7bf81dcefe6a86175884b74762f2`.
Compared with the reviewed round-1 inputs, exactly four changed: ScalarLowering
and the three tests identified above, with zero additions/deletions.

Verified the indirect-call loop consumes and converts each argument against its
expected parameter carrier before sequencing the call. An independent public
CLI probe called one returned callback with a scalar Float and Integer in
positions requiring their respective Invertible views. The isolated class
launch printed callee, left, right and dispatch once each in that order, then
9.5. The same program constructed a class with 125 Floats, one Integer and two
Booleans (254 explicit slots), evaluated its actual state and printed 10.5.
Compilation and launch exited 0 with empty stderr. Adding a third Boolean to
an unused copy of the class produced exit 1, an unsupported slot-limit diagnostic
at 1:12, empty stdout and absent destination. The check runs on the checked
source parameter list before emission. Exact sources, commands and streams are
in `build/m30-validation/round2/review/`.

Reused the matching clean offline completion: 502.9410019 seconds, exit 0,
27 tasks executed. The reviewer independently recounted 353 XML cases (39 CLI,
207 JVM and 107 checker), zero failures/errors/skips. The added constructor test
and extended callback/abrupt and CLI cases preserve all round-1 identifiers.
All 200 streams in the rebuilt typechecker JAR matched the round-1 resource
hashes previously checked against both Git trees. The native ledger is identical
across rounds. Execution accounting remains 29 original Ceylon bodies in 17
whole unchanged files plus four intact files with selected bodies. This verdict
covers the accepted scope of spec 030 and all three pinned compatibility choices.

No actionable findings remain. The complete post-verdict inventory for a future
authorized closure is `build/m30-validation/round2/review/post-verdict-files.json`.
The reviewer changed only the plan, history index, milestone record and review
handoff.

### 2026-11-17 milestone closure

The user explicitly requested **close and commit** after independent
**APPROVED round 2 of 3**. M30 is now closed within the accepted practical
Integer/Float contract and all three pinned JVM compatibility choices. No new
scope is authorized; the remaining numerical protocols and Byte are follow-on work.

Before any closure edits, enumerated tracked/nonignored paths, staged/unstaged
changes and untracked additions, checking additions and deletions as well as
content. All **809 paths** exactly matched the approved post-verdict inventory
`build/m30-validation/round2/review/post-verdict-files.json`, SHA-256
`11c74f5c30a9d6d6fad29c1ed3142f3ab5c04be927dee25338f799580bc49bdd`.
HEAD remained closed M29 `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc` and the index
was empty. All **649 frozen implementation inputs** matched the accepted manifest,
SHA-256 `da6dbdad855ced1927ea32b272982fc2a54f7bf81dcefe6a86175884b74762f2`.
There were zero unexpected additions, deletions or byte differences.

Reused the matching accepted clean offline result: **502.9410019s, exit 0,
all 27 actionable tasks executed, 353 fresh tests (39 CLI / 207 JVM / 107 checker),
zero failures/errors/skips**, with 97.0589981s below the 600s limit. Recounted the
copied XML and checked completion/log evidence. All 200 original streams still
match the freshly built typechecker JAR and accepted resource hashes. Native
accounting remains 71 descriptors, 67 unchanged bodies and four documented
adaptations; Ceylon execution remains 29 bodies in 17 complete unchanged files
plus four intact selected-body files. No implementation/build/test/fixture/native
input changes or suite rerun were needed for closure.

Reproducible verification artifacts are retained locally:
[pre-closure identity](../../build/m30-validation/round2/closure/pre-closure-verification.json),
[accepted evidence](../../build/m30-validation/round2/closure/accepted-evidence-verification.json)
and [staged comparison](../../build/m30-validation/round2/closure/staged-verification.json).
The closure scripts in that directory record enumeration, hash verification and
staging checks. Stage only the 43 authorized M30 implementation, planning,
documentation, test, resource and license paths; inspect their staged diff and
compare all frozen implementation bytes before committing. Only closure Markdown
may differ from the approved post-verdict inventory. The resulting local commit
and final working-tree status are reported by the closure task.
