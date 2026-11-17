# M31 investigation — numerical protocols

## 2026-11-17 proposal on closed M30

**Awaiting user approval, review round 0.** Baseline `3f4188d15f6c0d7f0e0567cb1ac5aac17403ee2b`, clean main at investigation start. The agreed [two-delivery direction](../../specs/030-numerical-scope-investigation.md) identifies this follow-on; the [M31 contract](../../specs/031-numerical-protocols.md) and [implementor handoff](../../specs/031-numerical-protocols-implementation-handoff.md) propose the precise boundary. No implementation, build or test input changed. The reviewed M30 result remains 353 fresh tests in 502.9410019 s (97.0589981 s headroom); those measurements apply to M30. No completion suite ran for this investigation. [M30 closure](milestone-30-practical-numbers.md#2026-11-17-milestone-closure)

### Decision and alternatives

| Candidate | Result and cost from the actual M30 baseline |
| --- | --- |
| Six protocols, native Byte and Integer bit/ordinal operations in one delivery | A genuine source Integral uses its two original defaults, a different Numeric class supplies an exponent, and Float scales a nonnumeric source vector. Native and source witnesses share checked applications, root slots and state update semantics. The new work is proof/substitution across unlike slots, original block/default lowering and matching native bridges. Use internal checkpoints before the combined packaged oracle. |
| Return to the historical Ordinal/Enumerable-only proposal or native bits alone | Either is independently runnable inside M31. The old plan for a separate original Integer.sign body became obsolete with the accepted JVM native sign. Native bits alone leave no source protocol route; ordinal-only leaves Integral, independent operand positions and Byte transport unresolved. Neither alternative needs its own milestone or extra full-suite gate. |
| Expand to all numerical library consumers | Range is a nonempty sequence, span/measure and reducers need iteration and real collections, parse/format needs text, optional/error results and runtime support. There is one concrete dependency on default Object rendering in the source Integral error branch. Bound admitted Integral witnesses to an executable string refinement. This keeps the error path real without committing M31 to the entire fallback or formatting API. |

The M30 wrapper representation already handles primitive long/double, direct/retained calls, per-app Numeric boxes, original generic clients, sequencing regions, transactional native staging and the three throwable classes. Its `nativeBoxes` loop assumes every slot takes erased same-kind values and returns same-kind, and maps every getter to getNegated. The `$integer()` Boolean marker has no third value. Its checked protocol verifier and numericRole matcher assume a single invariant self parameter for Numeric shapes. Those assumptions break on fixed Integer indexes, Boolean arguments/results, checked Comparison, two type parameters, Scalable's second-position self and Byte's independent ancestry. Generalizing the exact slot machinery once costs more initially than a scalar shortcut but is needed for genuine source overrides. A reusable shared native ABI would also change generated protocol identities and packaging. Keep the private matched boxes and original methods. The accepted M30 indirect-call conversion and constructor-width regressions remain relevant.

M14 already has a checked writable path for private stored fields on the owning instance, both unqualified and `this`-qualified, plus declaration-bound locals. M30 expressly limited new operator updates to locals. M31 proposes to share the existing write proof with the new snapshots and compound dispatch on **both** supported storage locations; authorization for fields is an expansion. Public setters/indexes/other receivers would need different storage and evaluation rules.

For invalid modulus, Integral interpolates its actual self-typed argument. Source Object.string normally uses className(this), virtual hash and Integer.format(hash,#10), whose radix literal is hexadecimal 0x10 (16). Class-default Identifiable.hash in turn uses identityHash. Allow explicit executable string refinements for M31 source Integral witnesses; this makes the true branch/error contract testable independently of metamodel/text work. The inherited fallback remains an explicit admission diagnostic. M30's three pinned JVM discrepancies carry forward. The native Integer neighbour/offset methods explicitly check overflow, whereas the corresponding Ceylon native header expressions use wrapping plus/minus. Select the pinned JVM methods, preserve the wrapping adjacent getters, and keep the original Enumerable defaults on source witnesses.

### Executed probes

Windows, Temurin 25.0.4.1+1-LTS, closed-M30 staged CLI at `cli/build/parser/lib/*`. Local scratch under `build/m31-investigation-3f4188d/` retains source, scripts, models, command arrays, exit/stream JSON and the native outputs. The exact [acceptance program](../../specs/031-numerical-protocols.md#acceptance-program) typechecked (0). Public compile exited 1 at ScaleOp 55:12 and UnionAssignOp 57:5 with empty stdout and no destination. Its stdout oracle in the proposal is expected M31 behavior; closed M30 did not execute it.

| Probe on closed M30 | Observed result |
| --- | --- |
| Existing control with Numeric<Float>.times(1.5) on 2.0, (-7).modulo(3), (-1)^(-3), 1==1.0 | Typecheck and public compilation 0. Isolated class execution with java.base exited 0, empty stderr, stdout `3.0 / 2 / -1 / true` on separate lines. |
| Native Number<Float>, Comparable<Integer>, Ordinal<Integer>, Enumerable<Byte>, both exact native Exponentiable applications, Summable<Byte> | Typecheck 0; compile 1 at 1:19 (“Protocol applications require a concrete direct self-application”). A separate Binary<Byte> probe checked and failed at 1:19 on the unsupported scalar type. |
| Owner-field postfix, preincrement on an Ordinal view, retained `2.byte.set` and Binary<Byte>.set at one and two arguments, full-arity required Byte callback | Typechecked 0 (shape.ceylon). Compile 1, including field update at 2:67. A separate probe showed that `(++o).n` on declared Ordinal<V> fails typechecking; the accepted example reads `(++o).successor.n` instead. Use the checker's actual result type on update expressions. |
| Distinct exponent mismatch, Byte multiplication/order, Float named scale receiving Integer | Whole in place of Factor failed typecheck at 53:52. Wrong named scale, multiplication and order independently reported errors at 1:134/147/169. Operator Integer scale for Float checked, including 9007199254740993. Byte/Integer equality checked with expected disjoint-type warnings. |
| Projected Integral and Byte? in unused declaration | Typecheck 0; compile 1 with located diagnostic for Integral<out Integer> and absent destination. Test these causes separately in implementation. |
| Binary infix `~` and `~=` on Byte | Checker 0. Compile 1 at 1:43/85 for ComplementOp/ComplementAssignOp. Pinned language spec `typechecker/en/modules/expressions.xml` sections bitwise and sets list unary ~, AND, OR, &= and &#124;= for Binary, and binary complement for Set. ExpressionVisitor marks non-Set bitwise operations Binary without establishing a Binary complement member. Upstream JVM Operators.getOperator/getAssignmentOperator map only Union/Intersection to Binary slots; ComplementOp retains the Set name complement. Binary declares named xor only. Preserve a located rejection of both unsupported forms. Legacy alias annotations `leftShift` and `rightShift` also do not make callable Ceylon members in this checker (both typecheck errors on a separate source). |
| Checked bootstrap owners | `Owners.java` inspected fresh bootstrapped models using the staged compiler. Verified owners against the package by identity and printed reciprocal self/independent bounds and variance. Enumerable getters refine Ordinal roots; line 94 resolves to Integer.sign and Enumerable.offset. Integral.modulo references Number.positive/negative, genuine AssertionError and Integral.remainder; divides reads Integral.zero. Binary.set bit expression resolves to true, clear calls the genuine Binary.set with false. Scalable's self model is Value, its second parameter. Details in owners.txt. |

Inspection of upstream `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/expression/operator/ScaleOp.src` shows the integer-expression factor boxed as a widened JVM double. `ExpressionTransformer.transform(Tree.ScaleOp)` emits temporaries in factor then scalable order. These are source inspections. The legacy compiler was not run.

**Native control.** `native.py` extracted full static method texts (brace matching by exact name and parameter signature) from pinned upstream Git blobs into scratch-only JDK classes B and I. Eight original Byte methods (three shifts, get, two-argument-bit set with receiver, offset, signed and unsigned) and five Integer methods (offsetSign, offset, neighbour, getByte and rightLogicalShift) compiled and ran with M30's existing bounded Exception/OverflowException sources. Only shells, an import of the counterpart and the harness were supplied; the thirteen method bodies were unchanged. Output:

~~~text
-1 255 1
127 255 128
false 255 9223372036854775807
1
ceylon.language.OverflowException "9223372036854775807 has no neighbour with offset 1"
ceylon.language.OverflowException "offset from -9223372036854775808 to 1 cannot be represented as a 64 bit integer."
~~~

The narrow control does not establish Byte boxing/equals, source default execution or the full native slice. Those require the implementation and isolated product. Whole upstream Java SHA-256 values: Byte.java `39171aadf7845649d3373334c06f6443323263cd9a34e3cc259ecaf120b01ce3`, Integer.java `b18ddd9b572b01753899fd9d2728f787424302e1f3af54461592b8fd72b1d796`.

**Verified complete streams.** Each row matched three ways across the Fenix resource, staged typechecker JAR entry and `git show 060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/<file>` in the reference checkout. Existing 200-resource preservation is required again on the final candidate. This focused planning check compared the seven new owners.

| File | Bytes | SHA-256 |
| --- | ---: | --- |
| Ordinal.ceylon | 2097 | ebd0df864f4f3bddad7ec6e11a4174b66d1b9beb138914c5048d7c9b4b2e608f |
| Enumerable.ceylon | 3399 | 8a1a0434750235703fa3f31eaa38cf2de24048880fbce83d3a3dd8595dac57bb |
| Integral.ceylon | 3519 | dba18690bff58dfd931d35f24b9c3d57ee97e16311b325814fec2ff72c9632d5 |
| Exponentiable.ceylon | 1652 | 940fa1123af8e4d954141239995c9abae0e5a4f63a4a1df77467ea659f3a4951 |
| Binary.ceylon | 3363 | 538bd1f4d08fcbdb6125764d0a5eea9b762ceef4b76ccc8da8dde20bd6a18025 |
| Scalable.ceylon | 1763 | 0f8cf8f10d461c0063ab8f67cef9cf1dba9cd34018b78bc5358e48144b9d2c2c |
| Byte.ceylon | 6787 | ad49d4b57f5b025b9bf07167a01a77d1bcf22f40d6582719c61ebf76bad5a66a |

### Reproduction and next action

From ceylon-fenix on JDK 25 with the staged M30 compiler, copy the spec's first code block into a scratch program.ceylon. For the public compiler probes run:

~~~powershell
$p='build/m31-investigation-3f4188d'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/program.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/out-$([guid]::NewGuid())" "$p/program.ceylon"
java --limit-modules java.base -cp "$p/control-out/classes" org.eclipse.ceylon.fenix.generated.Program
javac -cp 'cli/build/parser/lib/*' -d $p "$p/Owners.java"
java -cp "$p;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.Owners
python "$p/native.py"
~~~

The last command compares the seven streams, extracts the thirteen methods, compiles the scratch-only classes with javac and runs NativeProbe. Only these explicit provenance and design inspections used the sibling checkout. No product or build uses new inputs. Scope approval would authorize one implementation with four internal checkpoints and subsequent independent review. Preserve the 29-body/17-complete/four-selected baseline until execution evidence establishes the proposed 35/23/four total, plus the separate default-expression credit.


## 2026-11-17 approved implementation checkpoints

The user approved spec 031, including both the executable-string Integral witness
boundary and private owner-field updates, and authorized implementation followed
by the independent review/fix cycle. Phase: implementation complete; completion
validation in progress; review round 1 not started. No closure/commit authorization
is assumed. The original investigation above remains historical evidence.

The implementation extends the existing checked-model, IR, region, emitter and
transaction paths. It verifies six whole protocol streams plus native Byte,
substitutes the actual self position and independent exponent/factor, merges equal
shared roots, and preserves ordinary source hierarchies. Native slots use checked
logical input/result descriptors rather than M30's same-kind assumption. Byte has
one signed-byte carrier and a distinct equality marker. Source Integral renders
through a bounded internal Object.string slot and throws the existing genuine
AssertionError counterpart. Existing assignment proof/regions now cover private
owner-field compounds and Ordinal prefix/postfix.

Runnable checkpoints passed: Ordinal-only and original Enumerable defaults;
combined accepted 23-line program; inherited/retained Binary default and native
views; Byte equality/bits/transport edges; Integral return/assertion/throwing-renderer
branches and original maps; source default/override dispatch, independent native
exponent and source factor, Integer-to-Float scale widening, native overflow/views,
and source/native/local/field updates. Alias/reflection tests demonstrate that
failed RHS/operations skip the outer store while preserving inner state. Scale
left/right failures skip subsequent evaluation/dispatch. A Binary+Ordinal-only
application selects exactly those original interfaces and no native inputs.

The affected GenericReference/InstanceState family run executed 48 tests in 94 s
with one test-wiring failure: putting syntax-rejected complement forms into a
multi-source lowering-negative batch prevented lowering of the other inputs.
Those independent negatives now compile separately; the focused rejection family
passes. Other learned defects fixed during edits were native parameter recovery
for independent factor/exponent slots, demand for unused native-parameter box
classes, and native staging when only a compiler-owned numeric marker is referenced.
Focused results are editing feedback, not full completion evidence.

The existing CLI packaging family now shares the accepted fixture with API tests.
It passed in 18 s through public compile, isolated java.base classes/JAR launches,
jdeps, default/body maps and subsequent invalid/preexisting-output checks. The
OriginalAndOrTest family passed in 9 s. No baseline test ID was removed; superseded
rejection vectors now have positive witnesses alongside remaining negatives.
Native body/default retention counts remain separate: six additional Ceylon bodies,
six complete protocol files, one default expression; 44 additional native descriptors
(43 unchanged bodies, Byte.equals adapted). Timed completion and final manifests
will be appended below.


## 2026-11-17 clean completion and review candidate

Phase: **ready for independent review round 1**. Baseline remains closed M30
`3f4188d15f6c0d7f0e0567cb1ac5aac17403ee2b`; no commit was made.

The frozen command was
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1 and existing two
bounded JVM workers. From 17:27:44.7763391Z through 17:36:14.7495713Z:
**509.9736397 s**, exit **0**, **all 27 tasks executed**, 90.0263603 s below budget.
The CLI, JVM and checker test tasks all executed freshly after clean regeneration.
**365 tests: 39 CLI, 219 JVM, 107 checker; zero failures/errors/skips.**
The 353 baseline IDs are retained and twelve JVM IDs added. No suite retry or
implementation change occurred after this completion.

`build/m31-validation/inputs-before.json` and `inputs-after.json` identify the same
477 non-Markdown source/build/test/fixture/license inputs, manifest SHA-256
`570dceb4e3c5479cbe25cea2f75f26c5996a07725a6aa72ca18466102bdc0b40`.
`completion.json`, `clean-completion.log`, `counts.json`, `test-identifiers.json`,
`test-identifier-delta.json` and each module's copied `test-results/` retain exact
commands, timing, environment and coverage. Current module reports are also in
`cli/build/reports/tests/test/`, `jvm/build/reports/tests/test/` and
`typechecker/build/reports/tests/test/`.

`source-retention-before.json` verifies every one of the 200 bundled Ceylon streams
against both HEAD and upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
`packaged-retention.json` verifies the fresh staged JAR bytes. `native-retention.json`
compares all 115 exact descriptors to pinned original bodies: 110 unchanged,
M30's four adaptations byte-equivalent to their baseline method texts, and only
the documented Byte.equals identity/payload adaptation newly added. Integer's
sixteen added methods and Byte's other twenty-seven bodies are unchanged.
The Byte constructor representation calls unchanged Integer.getByte; no legacy
wrapper shell is used. Source retention is **35 bodies in 23 complete unchanged
files plus four intact selected-body files**, with Binary's original true default
counted separately once. No Byte header/native/helper/box body is added to that count.

The durable product replay in `isolated-product-candidate/` copies compiler JARs
and compile.java from the fresh distribution and sets an empty home. The exact
accepted fixture compiles to ordinary class directories and a standalone JAR;
both run under java.base with exact stdout and empty stderr. jdeps reports only
java.base; contents/javap show the application's sole Byte box and no compiler,
ANTLR, CMR or JBoss runtime classes. Six independently rejected programs cover
Byte multiplication/order, incompatible named scale, wrong exponent, unselected
Integer.character and inherited-only Integral string. They return 1 before output
publication with empty stdout and located diagnostics. Existing output returns 2
with identical bytes. A retained second application shares one original plus body
between Byte and Whole and executes native Byte minus/ordinal overrides; generated
calls and original plus/Invertible source maps establish origin separately from
matching scalar results. Commands/status/streams/hashes are in `product-replay.json`.
Only explicit Git-blob provenance inspection accessed the sibling; build/compiler
inputs and isolated runtime are independent of it and use no Ceylon installation.

See the [review handoff](../../specs/031-numerical-protocols-review-handoff.md).
The all-file candidate manifest also includes the finalized status/usage/provenance
and handoff Markdown; those post-suite evidence-only edits do not change the frozen
compiler/build/test/fixture inputs. Review/closure/commit remain pending.


## 2026-11-17 independent review round 1

Verdict: **APPROVED**. Phase: **awaiting user closure**. The approved M31 scope
is implemented with no actionable findings. Closure and commit have not been
authorized or performed. This is round 1 of the default three-round review limit.

The independent reviewer inspected the diff against closed M30
`3f4188d15f6c0d7f0e0567cb1ac5aac17403ee2b`, the accepted spec/handoffs, checked
protocol admission and substitutions, default/actual dispatch, native box parameter
and result recovery, Byte equality separation, source assertion rendering, writable
owner-field snapshots and transactional publication. The original Binary default
expression is lowered from its checked tree; protocol bodies retain original
source locations. Native overrides and generated bridges are not credited as
original Ceylon bodies. The six new bodies, six complete protocol units and one
separate default expression support the stated cumulative 35/23/four counts.

Before review-only documentation edits, all **817 candidate paths** matched
`candidate-files.json` (SHA-256
`2f2d6f03914f595bcfc2572e6253b8c0a5ba366983ad8fd376ecd902e4743c72`), including
an independent added/deleted-path comparison. Both frozen manifests matched all
**477** current non-Markdown inputs (SHA-256
`570dceb4e3c5479cbe25cea2f75f26c5996a07725a6aa72ca18466102bdc0b40`).
The reviewer independently repeated the upstream/baseline comparisons for all
**200 original streams** and all **115 native descriptors**: **110 unchanged
bodies, five documented adaptations**, including the sole new Byte.equals seam.
All copied distribution JARs matched the fresh distribution, all 200 packaged
streams and ten packaged native resources matched the retention evidence.
Build/runtime source search found no sibling-checkout references. Explicit Git
blob reads for provenance remain distinct from build/compiler/runtime inputs.

The matching required clean completion is reused, not rerun:
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`,
**509.9736397 s**, exit **0**, 27 executed tasks on the recorded JDK 25/Windows host.
An independent XML recount confirms **365 tests (39 CLI / 219 JVM / 107 checker)**,
zero failures/errors/skips. The retained baseline-ID comparison reports all 353
baseline IDs plus twelve added tests. Publication, corruption, exact-oracle,
source-map, abrupt-update and operand-order coverage was inspected in these tests
and the retained replay. No completion inputs changed during review.

Additional independent public-CLI probes under
`build/m31-validation/review-round1/`:

- `probes.py` / `probes.json`: a single combined transport application compiles
  and executes with exact 13-line stdout and empty stderr. It combines a retained
  Binary.set alias captured by an immutable lambda, omission and required callbacks,
  indirect Byte protocol results, a stored Scalable view and bound scale callback,
  Enumerable<Byte> postfix storage, and five Integral<Integer> compound updates.
- `stored.py` / `stored-probe.json`: the already supported stored constructor
  parameter `shared actual String string` is accepted on an Integral witness.
  Nonpositive modulo throws the actual language AssertionError with
  `modulus must be positive: stored0`; no stdout. Eager body-field string refinements
  remain outside the previously supported string forms and are not claimed here.
- `product.py` / `product-check.json`: independently replayed the retained accepted
  class directory and JAR under `--limit-modules java.base`; both exit 0 with the
  exact accepted 23-line stdout and empty stderr. Also verifies packaged inputs.
- `verify.py` / `verified-evidence.json`: reproducible manifest/XML checks and
  independent retention copies. Initial probe drafts used a reserved identifier
  and attempted to print a protocol-view update directly; frontend/backend
  rejection was expected for those draft errors, corrected before the successful
  transport probe. No production or maintained-test change was needed.

These targeted probes supplement the matched completion rather than establish
additional suite gates. All review scripts/artifacts are ignored build outputs;
only phase/evidence Markdown changed. The reviewed implementation is ready for
explicit user closure authorization.


## 2026-11-17 milestone closure

The user accepted the independent round-1 APPROVED verdict and explicitly requested
"Close M31 and commit using milestone-workflow with current defaults."
M31 is **closed within approved spec 031**, including the bounded source Integral
string-refinement requirement and compound/prefix/postfix authority on private
owner fields. No implementation or library API changed during closure.

Before recording closure, all 817 candidate paths were exhaustively checked for
additions, deletions and content changes. Every one of the 477 frozen implementation,
build, test, fixture and license inputs matched the accepted manifest SHA-256
`570dceb4e3c5479cbe25cea2f75f26c5996a07725a6aa72ca18466102bdc0b40`.
Only PLAN.md and the M31/feedback history records differed from the original
817-path manifest. Their exact review-only content was reconstructed from the
reviewer's record script and original candidate hashes/patch; all three matched.
No unexplained difference, added path or deleted path remained. The verified
post-review 817-path manifest SHA-256 is
`0fd183fa771ef5b878b2e3465ad410ab528d6c98ce6976d10106cb3098f93dcd`.

The identical-input completion is reused: clean offline check/prepareCompiler,
509.9736397 s through wrapper exit, exit 0, all 27 tasks executed; 365 fresh tests
(39 CLI / 219 JVM / 107 checker), zero failures/errors/skips. All 353 baseline IDs,
200 unchanged original streams and the documented 115 native descriptors remain
verified. Independent probes/replays and the round-1 verdict are recorded above.
No suite rerun was necessary. Closure/status documentation is the only post-review
change. The staged code/build/test/fixture contents are checked against the same
approved hashes before commit; `build/m31-validation/closure/` retains the
reproducible checks, pre-closure and staged manifests and identity evidence.
