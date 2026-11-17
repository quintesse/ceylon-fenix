# M32 — source stream investigation and proposal

## 2026-11-17 planning at closed M31

**Phase: awaiting scope approval.** The user requested the next coherent library-reuse proposal and an implementor handoff using milestone-workflow defaults. The coordinator delegated this planning investigation to Astra High. Baseline is clean `dab472b` (`feat(jvm): execute numerical protocols and native Byte`), closed M31. No production/build/test changes, suite run or commit were made. Scratch probes are ignored build outputs; only planning Markdown changes are proposed.

Recommendation: [spec 032](../../specs/032-source-streams.md), **original stream algorithms on actual source iterators**, with [implementation handoff](../../specs/032-source-streams-implementation-handoff.md). Approve one delivery encompassing checked result discrimination, real protocol traversal and the nine original bodies. This moves beyond both literal Integer ranges and M27's private callback pack without requiring a complete collection library.

### Candidate comparison and actual dependencies

| Candidate | Observable result and source dependency trace | Cost / follow-on assessment |
| --- | --- | --- |
| **Recommended: source streams and original Boolean algorithms/defaults** | `any/every/count` each takes `{Boolean*}`, acquires an iterator through original for traversal and tests each Boolean. `Iterator` has one formal `Element|Finished next()` and no original executable body. `Iterable` declares covariant Element/Absent, Absent bounded by Null and a Category<Object> parent; iterator is its formal producer. The selected empty/size/each/count/any/every defaults require Finished discrimination, exact element callbacks, private counter state and virtual dispatch. size delegates to count with an always-true lambda. | Substantial but coherent: checked unions/narrowing, scalar/reference/null payload transport and selective protocol layout are the hard work. Existing state/callables/numeric boxes/Finished reduce prerequisites. Opens later lazy transformations, numeric reducers and collection iterators. Nine bodies and four complete files, with honest partial Iterable accounting. |
| First-class ranges and original numeric reducers | `Range<Element>` is a nonempty Sequence with Span/Measure cases and Enumerable bound; contains uses a reified Element test, and its full inherited surface reaches Sequential/List/collection operations. `sum.ceylon`'s real JVM body switches Integer/Float/String/Finished, narrows repeated next results, uses StringBuilder and asserts a result of reified Value. | Larger than traversing a source stream. M31's Enumerable is necessary but not sufficient. Fake range lists or primitive-only replacement sum would not execute these originals. Follow after stream representation and nonempty/collection/type-test contracts are separately ready. |
| Complete original Entry | Two stored generic parameters look small, but pair constructs a tuple, coalesced narrows optional Item, equals tests Entry<Object,Anything> and compares arbitrary keys/items, hash uses nullable access, and string calls stringify. | Broader generic classes, tuples, runtime type arguments and Object equality/rendering. Useful map/pair foundation; weak next delivery while these unrelated prerequisites remain. Selecting only getters would add little actual body reuse. |
| Numeric parse/format and text-native growth | Integer.parse returns Integer|ParseException; format has radix and optional Character grouping separator and delegates to formatInteger. Native wrappers delegate to original language helpers rather than closing this with JDK parse/format alone. Existing numerical assessment traces String/Character indexing, runtime limits, StringBuilder and optional/defaulted behavior. Full native String also depends on list/iterator/runtime metadata shells. | Potential useful alternative, but a wider text/Unicode/failure contract with fewer newly satisfied prerequisites. A small String leaf could be cheaper, but postpones the common stream boundary. Do not import whole legacy wrappers or substitute JDK behavior for original algorithms. |

Inspected current `ScalarIr`, `ScalarLowering` syntax/selection/type/capture/ForStatement paths, `VerifiedLanguageFunction`, `VerifiedNumericUnit`, `LanguageBootstrap`, current original resources, [numerical assessment](../../specs/030-numerical-scope-investigation.md) and [library roadmap](../../specs/language-library-reuse-report.md). Reference-only inspection read sibling PROJECT_OVERVIEW, native Integer wrapper dependencies and pinned Git blobs; no build/compiler input was added from there. The older roadmap's failure counts describe its own historical baseline and are not current failures.

The current backend has scalar nullable String but no general result union. For loops accept a direct literal range or the factory's own callback pack; capture handles positive exists on text. The source producer probe confirms this is a backend boundary, not a missing source grammar/library declaration. A full Iterable import would drag dozens of unused methods into code generation, so the proposed private representation deliberately carries selected slots and checked logical ancestry separately. It must not stub Category.contains or silently drop an attempted call. Source declarations remain checked/validated; unsupported user bodies are rejected even if unused.

### Executed probes

Environment: Windows development checkout; Temurin `25.0.4.1+1-LTS`, existing staged M31 `cli/build/parser/lib` compiler. No Gradle invocation was necessary. Scripts/results remain under `build/m32-investigation-dab472b/`, with launcher scripts `build/m32-probe.py`, `build/m32-typed.py` and `build/m32-retention.py`.

1. The combined proposed program uses named mutable-state Boolean and nullable String iterators, source Iterable producers, all nine proposed original bodies, a direct for loop, manual `while (!is Finished item=cursor.next())` and `is Finished`. Public `typecheck.java` exited **0**, successful source-only semantics and empty stderr. The final explicitly typed callback version took about **2.964 seconds**. A first draft also typechecked with inferred lambda parameters; explicit parameters were chosen to avoid broadening source callback syntax unnecessarily.
2. Public `compile.java --entry run` on that same final source exited **1**, empty stdout and located diagnostics, in about **0.540 seconds**. It rejected UnionType at next return declarations, IterableType at source satisfaction, the protocol for loop, IsCondition and IsOp. Neither `compile-out` nor `typed-out` was published. Original algorithm execution, boxed Boolean, null transport and proposed stdout have **not** been demonstrated. The earlier inferred-callback draft additionally hit InitializerParameter syntax rejection.
3. A separate existing-M31 Byte control compiled with exit **0** and ran under `--limit-modules java.base`, exit **0**, stdout `255\n0\n`, empty stderr. Its source is `shared void run() { variable Byte b=255.byte; print((b++).unsigned); print(b.unsigned); }`. This confirms a working staged compiler and numeric state behavior independently of the new rejection.
4. Whole-stream comparison for six relevant originals matched Fenix resources, staged typechecker JAR entries and upstream Git revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. This is a focused six-stream planning check, not a fresh all-200 completion validation.

| Original file | Bytes | SHA-256 |
| --- | ---: | --- |
| Iterator.ceylon | 1874 | 205d8145f4f3cabb171c0a746fbd8555f2a12eb1ecbf5b36c300a9e098890422 |
| Iterable.ceylon | 71556 | 444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd |
| Category.ceylon | 4401 | 8d1795598b62bf331783648ae89a826656f51def8d6ea756707ed3bea6514878 |
| any.ceylon | 887 | 58a0624d9a6f9f2bc952d9c9f9c426298f81e175851d3d27983812b6efa0822f |
| every.ceylon | 893 | 035e29a07dfdb4134e52c9d8792a1244658c0ba04a1eeebf2eade3df20324c69 |
| count.ceylon | 812 | cc021bfa471fc26a134f228694de9cc2882336733120d38749c009366cbfda9f |

Reproduce from ceylon-fenix with the spec acceptance block copied to a scratch program.ceylon and a fresh output path:

~~~powershell
$probe = 'build/m32-investigation-dab472b'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$probe/program.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/fresh-out" "$probe/program.ceylon"
java --limit-modules java.base -cp "$probe/control-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

`results.json` preserves the first probe/control command arrays, exits, elapsed times and streams; `typed-results.json` preserves the final callback-typed probe; `provenance.json` preserves all six comparisons. Program/output paths are disposable and are not part of maintained tests until implementation approval. No handwritten prototype result is presented as Fenix execution.

### Approval decisions and future validation

The proposed approval covers selective executable Iterable members without narrowing its checked public API; exact named source producers; a private matched result/protocol/Boolean carrier; and nullable elements distinct from Finished. Reject Finished-overlap, broad Object/Anything elements and nonempty/widened applications for now. No library source/API adaptation or native-wrapper import is requested. Nullable source references are an explicit new transport boundary, not an implied claim that general nullable scalar/generic execution already works.

The accepted baseline remains **35 original bodies in 23 complete unchanged files plus four intact selected-body files**, Binary's default separately counted, and 115 native descriptors (110 unchanged, five documented adaptations). Proposed successful M32 adds nine bodies, four complete files and one selected-body file, targeting **44/27/five**. Iterator contributes a complete formal protocol but zero bodies; Iterable is partial and Category has zero body credit.

M31's frozen clean completion passed 365 tests (39 CLI, 219 JVM, 107 checker) in **509.9736397 seconds**. That evidence belongs to M31 and is not rerun or repurposed as M32 validation. The future M32 delivery must freeze inputs and run exactly the clean offline command in the handoff/development guide: `clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`, timed wrapper-to-exit **under 600 seconds**, with every test task fresh. Broader coverage cost remains unmeasured. Record totals/coverage changes/environment/timing and manifests in feedback history, preserve all 200 streams and native accounting, and leave completion open if required coverage exceeds the budget. Independent review follows implementation; no approval, implementation, review or closure is claimed here.

Documentation verification: all local link targets in the five changed planning/status
files exist; the acceptance block matches the successfully typechecked probe apart
from whitespace, and its proposed oracle has 22 lines. Both rejected output paths
remain absent. `git -c core.whitespace=cr-at-eol diff --check` passed. Working-tree
inventory contains only these five Markdown paths; scratch artifacts are ignored.
No compiler/test completion claim is made for this documentation-only phase.

## 2026-11-17 user acceptance and implementation

The user approved the exact scope of spec 032 and requested implementation,
completion validation and independent review. Phase: **implementation in progress**.
The planning observations above remain historical. No completion, independent
review, closure or commit is claimed by this entry.

## 2026-11-17 implementation checkpoints and frozen completion

The accepted scope is implemented through the normal checked compiler/CLI path.
The first public checkpoint compiled a mutable Boolean Iterator and executed
false/true/Finished through binding-form negative while narrowing under java.base.
The complete accepted example then compiled and matched all 22 proposed oracle
lines. Those observations are now covered by maintained tests, separately from
the planning frontend-only evidence above.

Seven StreamCompilerTest cases execute the nine original bodies, original maps
and size-lambda location; positive/negative if/while and post-if guard snapshots;
nullable reference payload identity/storage/capture; exact retained protocol and
callback values; numeric payload bits; all selected virtual overrides; fresh/shared
iterator behavior; trace counts, nested transfers, per-iteration retained closures,
loop-else; exceptions at source/iterator/next/callback with preserved cause; infinite
short-circuit and break before forbidden next; frontend failures and independently
located unsupported unused code. The final focused family passed in 17 s.
The larger 84-case affected-family run exposed three shared-family issues:
callback-pack traversal accidentally demanding Iterable, generic void retention,
and a rejection vector whose syntax is now admissible. They were corrected and
all three affected checks plus stream tests passed in 27 s. The rejection vector
was moved to typed admission with its witness retained; no baseline test ID was
removed. These are editing results, not full completion claims.

OriginalAndOrTest and StreamProtocolTest verify fresh checked identities,
intact unselected public declarations, whole-resource failures and detached
capabilities. The CLI test shares the exact fixture, relocates compiler inputs
and empty home, checks java.base classes/JAR execution and jdeps, preserves
preexisting output bytes/status 2, rejects unused sequence execution with status 1,
and rejects missing Iterator/corrupt Iterable inputs with internal status 3 and no
publication. Combined focused checker/CLI feedback passed in 24 s. The strengthened
checked stream signatures then passed their focused checker family in 6 s.

All production/build/tests/fixtures are frozen in
`build/m32-validation/inputs-before.json`: **482 inputs**, SHA-256
`697380810284d9d7279149023d65970fbe1e19c768df5edac190831f84525eec`.
`freeze.py`, `freeze.json`, `source-retention-before.json`, `native-retention.json`,
`host.json` and `java-version.txt` retain reproducible identity/provenance checks.
All 200 streams match HEAD and pinned upstream bytes. The 115 native descriptors
retain 110 unchanged bodies and the same five documented adaptations. Explicit
upstream Git reads are provenance inspection, never compiler/build inputs.

**Phase: clean completion running; independent review not yet performed.** The
required command is `clean check :cli:prepareCompiler --offline --no-build-cache
--console=plain`, timed from wrapper invocation through exit in
`build/m32-validation/clean-completion.log` and `completion.json`. Final counts,
input comparison and timing will be appended after the observed result.
No closure or commit is authorized or performed.

### Diagnostic completion and boundary corrections

The first frozen clean attempt exited **1** after **467.84175 s** (all 25 reached
tasks executed). CLI's 40 tests passed. JVM's 226 tests executed with four failures;
the checker task was not reached. This attempt is **diagnostic evidence only**,
retained with the original 482-input manifest, timing, logs and complete reached
XML under `build/m32-validation/diagnostic-candidate/`. Its manifest remains
`697380810284d9d7279149023d65970fbe1e19c768df5edac190831f84525eec`.
No production/build/test/fixture input changed during that run.

The failures identified an expression-bodied void invocation discard regression,
unnecessary expression-body casts changing two established original-body IR
proofs, and a rejection assertion for syntax now admitted by spec 032. Result
conversion is now limited to next-result carriers at new expression/local/getter
boundaries; existing singleton This/SingletonRead shapes and nonvoid invocation
discard are preserved. The two now-supported predecessor vectors were replaced
with arbitrary Integer|String and Iterator<Anything> negatives, and their genuine
Integer|Finished/Iterator<String> positives are covered by an import-only Iterator
application. Its forged display path remains user-attributed and it demands no
Iterable defaults or numeric boxes. The original singleton test ID and other
rejection causes are retained. An is test on an already-Finished value remains an
unsupported next-result test, now diagnosed after semantic checking rather than
by the former blanket IsCondition syntax ban.

Read-only auditing during the diagnostic run also found two exact-domain checks
to add: a dual Iterator/Iterable source class must have the same checked element,
and eager instance-field initializers must reject widened producer applications.
The corrected tests cover both, expression/block return, getter, local and argument
widening. Constructors/assignments already use the exact boundary; callbacks retain
full logical signatures and captures retain validated declaration types. Additional
numeric callbacks prove matched Integer/Float/Byte boxes beyond direct loop
unboxing. Required unary void callbacks now forward through a source parameter,
including block and genuinely declared-void invocation expression lambdas; general
Anything-valued callbacks remain unsupported. Unknown functional signatures reject
at admission instead of attempting a member-root lookup.

Fresh affected-family feedback: NullableText **7** and ReferenceObject **28** tests
pass; the final Stream **7** cases pass in **17 s** after recognizing the checked
void invocation target. The earlier combined 42-case feedback exposed that new
expression-lambda issue and is not counted as a green completion.

The corrected final candidate was frozen again: **482 inputs**, manifest SHA-256
`f05b87303e6cc6fd9f27e70b6b05b32983b9714e1e4d4a33a86634c32360c8ee`.
All 200 original streams and 115 native descriptors were verified again. The final
required clean command is running against that unchanged candidate; its result
will be recorded below. Revalidation is justified by the corrected implementation
and maintained witnesses, not an unchanged-suite retry.

## 2026-11-17 final completion and review candidate

**Phase: ready for independent review round 1.** User-approved spec 032 is
implemented and validated. No independent approval, closure, staging or commit is
claimed. Review starts from [the concrete handoff](../../specs/032-source-streams-review-handoff.md).

The corrected frozen command was
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`. From UTC **18:54:03.8905872** to
**19:03:03.8837993** on 2026-11-17, the wrapper-to-exit stopwatch measured
**539.9906995 s**, exit **0**, **27 actionable tasks executed**, 60.0093005 s below
budget. Environment: Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1,
two bounded isolated JVM test workers, one worker for other modules, unchanged
deadlines. Clean regeneration/staging and all test tasks executed freshly.

**375 tests: 40 CLI, 226 JVM, 109 checker; zero failures/errors/skips.** All **365**
M31 baseline IDs remain; **ten added** (seven JVM, two checker, one CLI). Existing
reference/singleton/nullable-text, callable-pack, numeric, parser/checker,
publication and dependency behavior remain in the integrated suite. Superseded
rejection vectors have positive witnesses and remaining domain negatives; no
coverage family/test ID was removed and no exclusion or migration flag was added.
See [feedback evidence](development-feedback.md#2026-11-17-m32-source-streams).

`build/m32-validation/inputs-before.json` and `inputs-after.json` are identical:
**482 non-Markdown inputs**, SHA-256
`f05b87303e6cc6fd9f27e70b6b05b32983b9714e1e4d4a33a86634c32360c8ee`.
`after.py` checked hashes and additions/deletions. `completion.json`,
`clean-completion.log`, `counts.json`, `test-identifiers.json`,
`test-identifier-delta.json` and copied module `test-results/` retain commands,
actual timing/environment, fresh-task and XML evidence. No completion input
changed after the final freeze. The all-file `candidate-files.json` includes the
finalized documentation; `candidate.patch`/git status preserve the change inventory.

All **200 original Ceylon streams** match HEAD and upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`; fresh staged JAR entries match frozen
source bytes. All **115 native descriptors** are unchanged from M31: **110 unchanged
upstream bodies / five documented adaptations**. Native resources/license entries
match fresh packaging. `source-retention-before.json`, `native-retention.json`,
`packaged-retention.json`, `freeze.py` and `after.py` retain reproducible checks.
The explicit sibling Git reads were provenance inspection; build/backend/bootstrap
source search found no sibling-checkout input. No source/public API adaptation,
new native import, CMR/JBoss/repository machinery or compiler runtime was added.

The durable `isolated-product-review/` replay copies fresh compiler JARs and the
shared accepted source, uses an empty home, and compiles through public compile.java.
Class-directory and executable-JAR launches under `--limit-modules java.base`
produce exactly the 22-line oracle, exit 0 and empty stderr. jdeps reports only
java.base; contents include generated/compiler-owned runtime classes and the
existing approved native helpers for integer updates, with no compiler/ANTLR/JBoss
classes. Generated maps include all nine original body locations (Iterable
192/197/374/963/982/999, any/every 20 and count 17), the size lambda, Iterator and
Finished, and no Category body. Copied compiler JAR hashes match staging.
`product.py` / `product-replay.json` retain all commands/streams/artifacts; this
replays maintained coverage and is not an extra suite gate. An initial replay
assertion assumed every product class was generated; the correct approved native
helper/runtime classes were then included in its contents audit, with no product
or test-input change.

Original credit is **nine additional bodies**, **four complete unchanged files**
and **one additional intact selected-body file**, reaching **44 / 27 / five**.
Iterator has zero bodies; Category has zero executable credit. Binary's one
original default expression remains separate. No full Iterable/Category/runtime
closure or reusable Java library ABI is claimed. Independent review is the next
action, with closure/commit still awaiting later explicit user authorization.

## 2026-11-17 independent review — round 1 of 3

**Verdict: CHANGES REQUIRED.** The independent reviewer inspected the approved
specification, implementation diff, checked-owner verification, lowering/emission,
maintained tests and completion artifacts. No production/build/test/fixture input
was changed by review. No staging, closure or commit was performed.

Before probing, all **826 candidate paths** matched `candidate-files.json`
(SHA-256 `16fde480a98757ff2b72ec27ca65cd9eee0af6a26f80129330e2db9d8d8cfce3`),
including added/deleted-path checks. All **482 completion inputs** matched
`inputs-before.json` (SHA-256
`f05b87303e6cc6fd9f27e70b6b05b32983b9714e1e4d4a33a86634c32360c8ee`).
The successful 539.9906995-second clean command is applicable to those inputs;
review did not repeat that unchanged suite. Independent XML counting confirms
375 fresh tests (40 CLI / 226 JVM / 109 checker), no failures/errors/skips,
365 retained baseline IDs and ten additions. The log records all 27 tasks executed.
The retention records account for 200 unchanged original streams and 115 native
descriptors (110 unchanged / five previously justified adaptations). Inspection
found the genuine Finished singleton, original selected bodies/virtual slots,
sentinel-before-payload conversion and no Category execution stub or new native
library source adaptation.

Review probes use the public CLI and fresh ignored output paths. Reproduce each
with `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out
'build/m32-review-round1/<name>-fresh' 'build/m32-review-round1/<name>.ceylon'`.
Sources, commands, exits and streams are retained in
`build/m32-review-round1/{results,more-results,evidence-audit}.json` and adjacent
`.ceylon` files; drivers are `build/m32-review.py`, `build/m32-more-review.py` and
`build/m32-evidence-review.py`. Passing class-directory probes run under
`--limit-modules java.base`: positive nullable-reference while narrowing prints
`3`; a renamed Reader/read Integer|Finished interface prints `7`; mutable
next-result transport prints `7` and `8`.

### R1.1 — P2: nullable-reference post-if guard loses its payload kind

Location: `ScalarIr.java:142` (Capture convenience constructor) and
`ScalarLowering.java:1314,1493` (guarded variables / exists capture).
This well-typed source is rejected with exit 1, empty stdout and
`Present exists binding must be non-null scalar String`:

~~~ceylon
class Item(shared Integer id) {}
void visit(Item? item) {
    if (exists item) {} else { return; }
    print(item.id);
}
shared void run() { visit(Item(3)); visit(null); }
~~~

The immediate exists branch receives Item, but the saved Capture still records
STRING as its positive view. A following frontend GuardedVariable restores that
incorrect kind. This breaks the approved positive optional-reference narrowing
analogous to nullable text. Fix the capture to retain its actual non-null payload
kind and use that same kind for branch and post-if views. Add a maintained
regression with null/non-null calls and immutable capture of the post-guard value;
the source above must compile and print exactly `3`.

### R1.2 — P2: retained calls bypass exact stream transport admission

Location: `ScalarLowering.java:2118` (indirect invocation argument loop).
The following compiles and prints `accepted widening` (both exits 0), although
the approved contract rejects Iterator<String> -> Iterator<String?> transport:

~~~ceylon
class C() satisfies Iterator<String> {
    shared actual String|Finished next() => finished;
}
void accept(Iterator<String?> c) {}
shared void run() {
    value f=accept;
    f(C());
    print("accepted widening");
}
~~~

Direct calls already perform exactStreams checks; indirect calls only consume
the erased Reference carrier, discarding the logical argument applications.
Apply equivalent exact checked/logical validation before callable argument
conversion, including Iterator and Iterable applications. Add independently
located unused-code rejection witnesses for both protocols through retained
functions/lambdas, and retain successful exact-signature callbacks. Widened cases
must return unsupported status 1 before javac and leave no fresh destination.

### R1.3 — P2: new capture kinds reach String-only conditional lowering

Location: `ScalarLowering.java:2067–2082` (conditional expression).
Both `conditional-finished.ceylon` and `conditional-reference.ceylon` produce
internal failure status 3 from generated javac errors, with no final destination:

~~~ceylon
Integer|Finished item() => 7;
shared void run() {
    value n=item();
    print(if (!is Finished n) then n else 0);
}
~~~

~~~ceylon
class Item(shared Integer id) {}
Integer visit(Item? x) => if (exists x) then x.id else 0;
shared void run() { print(visit(Item(3))); print(visit(null)); }
~~~

The old conditional path hardcodes a String snapshot and a non-null test and
never emits the Finished payload view. New `capture()` kinds now flow into it,
generating incompatible Object/reference-to-String assignments and undefined
`$s0$view`/missing member references. Make single-condition lowering honor the
captured value type, actual test and each branch's payload view without widening
the existing conditional result domain. Test positive/negative Finished and
nullable-reference conditions, null versus Finished, and expression-once behavior;
these scalar-result examples should print `7` and `3\n0`. If an expression form
is intentionally outside the accepted boundary, reject it with a located
unsupported diagnostic before emission instead of admitting an internal failure.

The next phase is implementor fixes and fresh affected feedback, then a newly
frozen clean completion for changed production inputs and independent round 2.
Only this history record and the review handoff are changed after the reviewed
all-file manifest; the completion-input manifest remains unchanged. No approval
or closure is implied by the matching earlier validation.

## 2026-11-17 round-1 fixes and round-2 candidate freeze

**Phase: corrected implementation in fresh clean completion for round 2.** The
three independent findings have been addressed; the reviewer has not yet verified
the fixes. No closure, staging or commit is authorized.

- **R1.1:** exists capture now stores the actual positive payload kind rather than
  a String default. Branch and post-if GuardedVariable views share that kind.
  Maintained null/non-null source-reference calls and immutable post-guard capture
  execute through the normal compiler path.
- **R1.2:** indirect invocation validates each provided argument's checked type
  against the checked callable parameter type with exactStreams before carrier
  conversion. This handles retained functions/lambdas and both protocols; implicit
  Binary.set default arguments retain their existing special handling. The audit
  confirmed direct/constructor arguments, local/state init/assignment, expression/
  block return and getters already validate exact applications, and callable
  conversion/capture retains closed logical signatures. New unused-code negatives
  independently cover Iterator/Iterable widening through functions and lambdas;
  successful exact calls and forwarding callbacks remain executable. The isolated
  CLI test now requires status 1, empty stdout, located diagnostics and no fresh
  output for retained widening.
- **R1.3:** conditional lowering saves the real capture carrier and uses its real
  test. Finished branches introduce typed payload views inside their own regions,
  after the test; the opposite branch retains its own kind. Nullable-reference
  exists uses the actual reference snapshot. The conditional result domain remains
  the existing scalar/text subset. Optional references no longer count as text,
  so excluded optional-reference result/defaulting and general next-result choices
  produce located unsupported diagnostics before javac. Maintained positives cover
  positive/negative and binding tests, previous immutable results, Integer/Float/
  Byte/Boolean payloads, null versus Finished and expression-once markers.

Related extraction auditing added demand for the matched numeric box whenever
payload casts are actually emitted: direct traversal, if/while views, conditional
regions and post-guard recovery. This supports all-Finished numeric producers/
results without an undeclared cast target. Demand is not attached merely to a
result declaration, preserving the Iterator-only no-unrelated-box proof. Empty
Integer/Float/Byte results and empty Float traversal are covered. No native source,
library API or approved domain was broadened.

Fresh focused feedback passed StreamCompilerTest **9** plus NullableTextCompilerTest
**7** in **35 s**, and GenericCallable/ConditionalExpression families plus the
updated isolated CLI test in **65 s**. A first conditional fixture used a newly
bound name in its else branch, which Ceylon does not permit; prior immutable results
now exercise that branch. An initial numeric-box demand was too broad and failed
the minimal-linking assertion; extraction-based demand corrected it. Neither
unsuccessful editing run is a full validation claim.

The four exact reviewer public-CLI repros were replayed successfully before freeze:
reference-guard prints `3`, conditional-finished prints `7`, conditional-reference
prints `3` then `0`, and indirect-widening rejects with status 1, empty stdout and
no destination. Commands/statuses/streams are in
`build/m32-validation/round2/review-repros.json` and copied `.ceylon` inputs under
`review-repros/`.

Round-2 production/build/tests/fixtures/licenses are frozen as **482 inputs** in
`build/m32-validation/round2/inputs-before.json`, SHA-256
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b`.
All 200 originals and 115 native descriptors were independently verified again.
The required clean command is running against these inputs, with log/stopwatch
metadata under `round2/`. The first candidate's root manifests, 375-test completion
and independent round-1 record remain preserved and are not reused as validation
of the changed implementation. Final completion/re-review readiness follows below.

## 2026-11-17 corrected completion and independent round-2 handoff

**Phase: ready for independent review round 2 of 3.** R1.1–R1.3 are implemented
and covered by fresh execution; the reviewer has not yet verified the fixes.
No staging, closure or commit is authorized or performed.

The corrected frozen command
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`
passed in **543.3663655 s**, exit **0**, **27 actionable tasks executed**, from
2026-11-17T19:24:27.2377653Z through 19:33:30.6070324Z. Environment remains Windows 11
10.0.26200 / Temurin 25.0.4.1+1-LTS / Gradle 9.2.1, unchanged bounded workers and
deadlines. All test tasks executed freshly after clean regeneration/staging. The
invocation is **56.6336345 s below 600**.

**377 tests: 40 CLI / 228 JVM / 109 checker; zero failures/errors/skips.** All 375
first-candidate IDs remain (thus all 365 closed-M31 IDs); two JVM behavior IDs were
added for post-guard/conditional payload views and exact retained-stream arguments.
Existing nullable-text, generic-callable, conditional-expression and other behavior
families remain active. Unsupported vectors expanded without dropping previous
coverage or adding filters/exclusion matrices. The existing isolated CLI test now
also exercises retained widening's required status 1/no-publication behavior.

All **482** frozen implementation/build/test/fixture/license inputs match before
and after completion, including added/deleted paths. Manifest SHA-256 is
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b`.
Evidence under `build/m32-validation/round2/`: `inputs-before.json`,
`inputs-after.json`, `completion.json`, `clean-completion.log`, `counts.json`,
`test-identifiers.json`, `test-identifier-delta.json`, copied module `test-results/`,
`source-retention-before.json`, `native-retention.json`, `packaged-retention.json`,
`freeze.py`, `after.py` and `review-repros.json`. No completion input changed after
freeze. The round-2 all-file candidate manifest/patch/state include the final
handoff/status evidence. Root-level manifests and 375-test completion remain
preserved as the historical first candidate, not validation for the changed code.

The repeated provenance check verifies all **200 original streams** unchanged
against HEAD/upstream and fresh packaged JAR bytes. All **115 native descriptors**
remain unchanged from M31 (**110 unchanged original bodies/five documented
adaptations**); no native input/source/API change was made. Original execution
credit remains **44 bodies / 27 complete files / five selected-body files**, with
Binary's default separate and Category zero. Build/runtime continue without sibling
inputs, compiler runtime or remote discovery.

The retained final replay under `round2/isolated-product-review/` copies fresh staged
JARs and an empty home, compiles the shared accepted source and matches all 22
oracle lines in classes/JAR launches under java.base, exit 0 and empty stderr.
Jdeps reports java.base; all nine original body locations/size lambda map and no
Category map are verified. Compiler JAR hashes match current staging. This is an
inspectable replay of maintained coverage, not another suite gate. The exact four
reviewer repros already passed the required public compile/runtime results before
the identical final freeze. See the updated
[review handoff](../../specs/032-source-streams-review-handoff.md).

## 2026-11-17 independent review — round 2 of 3

**Verdict: APPROVED. No actionable findings remain. Phase: awaiting user closure.**
This approval covers the accepted bounded M32 contract and the corrected candidate
below, not full Iterable/Category or general runtime closure. Closure, staging and
commit remain unauthorized and were not performed.

Before review probes, the reviewer independently verified all **826 paths**, hashes
and lengths in `build/m32-validation/round2/candidate-files.json` (SHA-256
`20ed142f7ee4c41fc76df9b35830a2c94ecaf76c51e1386fcc5c0c2e089c7af6`), including
added/deleted paths. All **482 frozen completion inputs** match
`round2/inputs-before.json` (SHA-256
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b`).
Independent XML/log auditing confirms **377 tests (40 CLI / 228 JVM / 109 checker)**,
zero failures/errors/skips, all **375** prior candidate IDs retained, and all **27**
tasks executed. The required fresh clean result of **543.3663655 seconds / exit 0**
is applicable and below 600 seconds; no unchanged full-suite rerun was needed.

The reviewer compared the corrected lowering/IR/test changes with the preserved
round-1 patch. R1.1 now saves the actual optional-reference payload in Capture and
recovers the same post-guard view. R1.2 checks indirect arguments against the
checked callable parameter applications before erased carrier conversion. R1.3
uses the actual snapshot carrier/test and typed branch-local recovery regions;
scalar/text conditional results remain bounded and optional-reference/general
union result forms reject before emission. The related numeric demand is attached
to actual emitted payload extraction, including empty producers, while the existing
Iterator-only no-unrelated-box assertion remains in the passing suite. No new
library/public API/native-source change or unrelated scope expansion was found.

All four original reviewer repros were independently rerun through current public
`cli/compile.java` with fresh outputs. `reference-guard` compiles and prints `3`;
`conditional-finished` prints `7`; `conditional-reference` prints `3` then `0`.
All three compile/run with exit 0 and empty stderr under `--limit-modules java.base`.
`indirect-widening` now returns exit 1, empty stdout, a located exact-transport
diagnostic and no destination. A separate empty-numeric extraction probe exercises
Integer positive-if/else, Float negative-while and post-guard recovery, Byte
positive conditional and Integer negative conditional, with only Finished returned
by producers. It compiles/runs with exit 0 and empty stderr and prints exactly
`integer end`, `byte end`, `0`; no missing numeric cast target or premature unbox
occurs.

Review artifacts are in `build/m32-review-round2/`: `identity-evidence.json`,
`repro-results.json`, `numeric-probe.json`, source inputs and generated outputs.
Reproduce a probe with `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry
run --out 'build/m32-review-round2/<name>-fresh'
'build/m32-review-round2/<name>.ceylon'`, then launch its classes under java.base.
Drivers `build/m32-review-round2.py` and `build/m32-review-round2-numeric.py` retain
the verification/command logic. Round-2 completion/provenance/product replay
evidence remains under `build/m32-validation/round2/`: 200 original streams and
115 native descriptors are preserved, with the same nine newly executed original
bodies, selected dispatch and isolation accounting reviewed in round 1.

The reviewer changed only this history and the review handoff after the all-file
candidate manifest. No production/build/test/fixture input changed. Any later
closure must verify the approved 482-input manifest plus added/deleted inputs,
and explicitly account for these review/status documentation amendments.

Coordinator status synchronization after the round-2 verdict: PLAN.md and the
review handoff now identify **APPROVED in round 2; awaiting user closure**. These
status-only amendments supplement the reviewer's two documentation changes; no
production/build/test/fixture inputs changed. HEAD remains `dab472b`, the index
is empty, and diff whitespace checks pass. M32 has not been closed or committed.


## 2026-11-17 milestone closure

The user accepted the independent round-2 APPROVED verdict and explicitly requested
"Close M32 and commit using milestone-workflow with the current defaults."
M32 is **closed within approved spec 032**. The three round-1 findings are verified
fixed and no actionable finding remains. No implementation, library source/API,
native resource or test change was made during closure.

Before recording closure, all **826 candidate paths**, lengths and hashes were
checked against the approved round-2 manifest SHA-256
`20ed142f7ee4c41fc76df9b35830a2c94ecaf76c51e1386fcc5c0c2e089c7af6`, including
added/deleted paths. All **482** code/build/test/fixture/license inputs matched the
approved manifest SHA-256
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b`.
There were no additions/deletions and no implementation drift.

Only PLAN.md, this history and the review handoff differed from the all-file
candidate. Their approved text was recovered exactly from candidate.patch and
verified against the approved hashes before comparing current bytes. The exact
deltas are the reviewer's APPROVED verdict/probes and coordinator's stated
status-table/header/phase/history synchronization. All remaining approved content
is unchanged. No unexplained difference remains. The audited post-review 826-path
manifest SHA-256 is
`f2ad72877d7b139fe4533d114df623c8226c4f40f655c241ca2a6aa6bbb15a9d`.
Reconstruction snapshots, exact diffs and identity proofs are retained under
`build/m32-validation/round2/closure/`.

The identical-input completion is reused: required clean offline check/prepareCompiler,
**543.3663655 s**, exit **0**, all **27 actionable tasks executed**;
**377 fresh tests (40 CLI / 228 JVM / 109 checker)**, zero failures/errors/skips.
All 375 previous-candidate IDs and 365 closed-M31 IDs remain. The XML/input/staged
JAR audit was repeated read-only during closure; no suite rerun was needed. The
reviewer independently verified the matching evidence and focused repros. All
200 original streams and 115 native descriptors retain their documented
preservation accounting.

Closure updates only status/evidence documentation. The staged implementation,
complete path inventory and authorized documentation are verified before commit
against the same approved implementation hashes. The closure directory records
post-review, closure and staged manifests and the exact staged change inventory.
No full Iterable/Category/runtime closure or new successor milestone is implied.
