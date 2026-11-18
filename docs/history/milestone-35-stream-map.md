# M35 investigation — original lazy stream map

## 2026-11-18 proposal at closed M34

**Phase: awaiting user scope approval.** Starting checkout was clean on
`main` at `db4b0c62a6be31f2e3632c65b0e02a1f1055aa9f`. The Astra High
investigator compared successors, used the staged public compiler and inspected
the live checked model. Only proposal/status Markdown and ignored scratch
probes changed. Implementation, full-suite validation and independent review
can begin in sequence after scope approval. Closure and commit would require
subsequent user authorization.

Recommend **the original lazy Iterable.map plus exact generic stream results**.
The original transforms each pulled element into a result of an independently
chosen type. Its producer structure already executes in M34. The remaining
work connects M33's generic member result and callback substitution to that
producer for both trusted and source-defined methods. See [proposed spec
035](../../specs/035-stream-map.md) and the [conditional Sol Medium
handoff](../../specs/035-stream-map-implementation-handoff.md).

### Candidates and dependencies

| Candidate | Observable outcome | Actual dependencies, relative cost and next capabilities |
| --- | --- | --- |
| **Original map** | An Integer source can produce lazy String payloads, be projected again and be consumed by filter/fold. Mapped null remains data. | **Moderate.** The original at Iterable line 409 needs only the existing one-generator lazy producer, owner and unary callback. New work is exact `Iterable<Result,Absent>` on a generic member, opaque output capture/transport, closed adapters and virtual refinements. Reuses M33/M34 and enables reusable user-defined projections. Supplies map for flatMap/collect consumers pending their other prerequisites. |
| Original longerThan/shorterThan | Read only enough elements to settle a length bound, including on an unbounded stream; negative/zero bounds can return before iterator creation. | **Lower.** Lines 203–231 use Integer comparison, increments, early return and for traversal. Extend verified method shapes beyond existing callback/default assumptions. Two original bodies, little new compiler capability. |
| Original first/getFromFirst/last | Return the first, indexed or last element of an empty or populated stream, including Integer payloads. | **Moderate to high.** Lines 237–279 need optional Element/result carriers and narrowing even for scalars; first also has an Absent assertion and last calls first before traversing. Advances optional scalars and possibly assertion lowering, independent of projections. A useful alternative if optional results become the priority. |
| Original reduce | Seed from the first element, invoke an accumulating callback for the rest and return null on empty. | **Higher.** Lines 561–583 combine `Result\|Element\|Absent`, an intermediate `Result\|Element`, Finished narrowing and an Absent assertion. M33's opaque R accumulation covers only part. Would advance heterogeneous unions and optional scalar results. |
| Original flatMap/expand | Flatten a stream of streams into one lazy traversal. | **Higher.** Iterable lines 437–443 call both map and expand. The complete `expand.ceylon` body on line 31 has two generator clauses. Needs stream-valued elements, related absent types and a nested resumable iteration state. A later consumer of M35, with outstanding independent work. |

The comparisons above use the complete bundled originals and M32–M34 contracts.
Length/optional/reduce were also investigated on M33 as recorded in [M34
planning](milestone-34-lazy-filter.md#2026-11-17-investigation-at-closed-m33).
The current probes below target the uncertainty that changes the map estimate.
No new claim of running the alternative algorithms is made. The R3 roadmap
specifically names mapping, captured callbacks, nullable elements and effect
timing on source-only applications. [Library reuse roadmap](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)

### Executed baseline probes

Windows checkout, Temurin 25.0.4.1+1-LTS. The staged CLI, typechecker, model
and JVM JARs matched their local module build JARs byte-for-byte. Against these
JARs: **ten public typechecks, ten public compiles, one java.base-only control
execution and one live model inspection**. No Gradle task, full suite, legacy
compiler or implementation overlay ran. Every failing compile returned 1 with
empty stdout, located diagnostics and no new destination. The control compile
and execution returned 0.

Each case includes the Cursor/Numbers definitions in the spec. The first eight
inputs plus command arrays, outputs and elapsed times are in ignored
`build/m35-investigation-db4b0c6/{probe.py,results.json}`; the supplemental
`value-parameter.ceylon`, `retained-wide.ceylon` and `MapModel.java` are in
the same directory. The table gives behaviors and call shapes for reproducing
the experiments independently of those scratch files.

| Case | Typecheck / compile | Observed result |
| --- | --- | --- |
| Control, `{for(n in odds) label(n)}` | 0 / 0 | The program ran under java.base and printed `created\n1\nlabel 1\n3\nlabel 3\n1\n3\n2\n`, empty stderr. The effectful mapper ran again during size traversal. |
| Explicit `odds.map<String>(label)`, identical surrounding program | 0 / 1 | Unsupported qualified member at 14:18. Direct behavioral comparison in [spec 035](../../specs/035-stream-map.md). |
| Inferred `source.map((Integer n)=>n.string)`, then fold<String> | 0 / 1 | Unsupported qualified member at 13:18. |
| Retained `source.map<String>` through `{Integer*}`, then invoke | 0 / 1 | Unsupported qualified member at 13:21. |
| Independently named `Projector.project<T>` with generic comprehension yield | 0 / 1 | Generic-member result rejected at definition 12:5 and retained use 16:19. This isolates the compiler capability from trusted member selection. |
| Alpha-renamed `{T*} map<T>(T collecting(Integer element))` on a source class | 0 / 1 | Actual rejected as an inherited runtime refinement at 13:5, then retained view use rejected at 20:16. The actual printed an override marker in its source and returned a comprehension over Numbers(1). |
| Widen mapped `{String*}` to a `{String?*}` local | 0 / 1 | Existing exact-stream diagnostic at 12:5 before lowering the map expression. |
| `x.map<String>((String s)=>s)` on `{Integer*}` | 1 / 1 | Same semantic error at 12:32 for both commands; callback not assignable to `String(Integer)`. |
| Source formal `{T*} project<T>(T(Integer) convert)`, alpha-renamed actual with guard and retained interface call | 0 / 1 | Unsupported generic result at formal 12:5, actual 15:5 and use 20:13. Frontend accepts the callable value spelling, exact refinement and guarded source form. |
| Pass `xs.map<String>` to a parameter declared `{String?*}(String(Integer))` | 0 / 1 | Frontend accepts callable result covariance. Backend currently rejects the member at 12:32. Once map exists, retain a rejection for the logical result mismatch despite shared JVM representation. |

Representative commands from the project root with a fresh output path:

~~~powershell
$mapProbe = 'build/m35-investigation-db4b0c6'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$mapProbe/map.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$mapProbe/new-map" "$mapProbe/map.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$mapProbe/new-control" "$mapProbe/control.ceylon"
java --limit-modules java.base -cp "$mapProbe/new-control/classes" org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' "$mapProbe/MapModel.java" "$mapProbe/map.ceylon"
~~~

The model probe invoked production `CeylonTypechecker.check`. It found ten
verified owners on Iterable, with map present but unowned. The method's result
declaration, first type argument and second type argument were respectively
identical to the original Iterable, its method Result and owner Absent. The
callback result and single input likewise matched Result and owner Element.
The enumeration's checked type was **exactly the declared result**, its source
was `Iterable<Element,Absent>`, and the yielded invocation bound to the callback
and loop variable by identity. The method starts at its documentation line 379
and the comprehension/yield is on line 409. The closed call had type argument
String, callable value `{String*}(String(Integer))` and result `{String*}`.
This resolves the original Absent question without introducing nonempty
application support or modifying the Ceylon declaration.

The working, staged and pinned upstream copies of `Iterable.ceylon` all
matched: 71,556 bytes, SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
Only the read-only Git blob comparison used the sibling, at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. All public probes and the model
inspection used staged Fenix JARs. Full source/native inventory counts and
suite timing are carried from [closed M34](milestone-34-lazy-filter.md#2026-11-18-milestone-closure);
this planning turn verified the specific Iterable bytes and staged JARs.

### Approval and delivery evidence

The decision is whether to admit this one result shape now, using private
generic producer/callback transport on the existing exact source domain.
Whole-file or native source imports, general generics and nonempty streams
are separate decisions. Current evidence establishes the checker contracts
and an executable equivalent control. Original map execution, review and
the 47th body remain prospective. M34's last full suite took 477.57949 s
with 384 fresh passing tests; M35 has no completion measurement. The proposed
handoff chooses one timed clean offline completion under 600 seconds and
specifies the focused compiler, trust, dispatch, packaging and exactness
checks that precede it.

## 2026-11-18 user approval and expanded scope

The user approved spec 035 and explicitly added both original length methods,
`Iterable.longerThan` and `Iterable.shorterThan`, from the alternatives above.
The accepted implementation uses the existing checked for traversal, integer
comparisons/updates and early return. Verify negative/zero bounds before iterator
acquisition, exact counts at equality, null as data, Finished as termination,
finite-prefix decisions on infinite input and stage-specific failures. The
updated spec also covers identity-based independent selection and virtual
direct/retained dispatch. The target is **49 original bodies / 27 complete
unchanged files / five intact selected-body files**, with eleven Iterable
defaults. The user asked for implementation, validation and independent review
under the milestone workflow. [Accepted spec](../../specs/035-stream-map.md)

## 2026-11-18 implementation and focused validation

`VerifiedStreamUnit` verifies the original map's Element, Result and Absent
identities, the exact source and enumeration applications, and the callback
invocation's binding. It verifies both length methods as original Integer-to-
Boolean block defaults with traversal over `this`. The pin and original bytes
are unchanged. `ScalarLowering` selects each optional default by checked
declaration identity, including refinement roots, and lowers the original
comprehension and length blocks through existing structural mechanisms.

Ordinary source generic projections admit one invariant implicit-bound result
parameter, one exact stream result and one required unary callback. The method
parameter is opaque in the body and admitted as a comprehension yield within
that member's lowering scope. The original Iterable owner retains its own Absent
type in the checker. The private stream carrier serves all closed applications,
and callable signatures retain exact logical applications before adaptation.
Retention and actual dispatch use the existing virtual slot and callback
adapters. No runtime artifact, native method or original resource was added.

The isolated packaged selection test found a backend failure while mapping an
empty Integer source. A generated erased-to-Integer mapper adapter required the
private numeric box, but the empty iterator and surrounding operations registered
no such box. The shared numeric recovery boundary now registers its carrier.
The original failing XML and the passing regression are retained in the
validation directory. This fix also covers analogous recovery from a generic
method variable at a matched callback boundary.

Focused feedback passed with two checker tests, all 14 stream JVM tests and the
isolated packaged CLI test. The final JVM and CLI invocation took 52 seconds
in Gradle's log. Before integrated validation, public staged compiler probes
reproduced the seven-line spec map oracle, inferred fold result `123`, retained
map, guarded value-parameter projection and retained actual override. The
retained widened result probe produced a located unsupported error.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' :jvm:test --tests '*StreamCompilerTest' --offline --console=plain
~~~

The shared success fixture exercises left-to-right evaluation and repeated
traversal, shared cursor lifetimes, post-Finished pulls, nullable String and
source references, identity and duplicates, Boolean/Byte/Integer/Float boxes,
composition in both filter/map orders, stored and captured retained maps, exact
formal/default/actual source projections and concrete/Iterable dispatch. Its
length trace covers the negative/zero short circuits, equality, empty input,
null counting and exhaustion. The JVM failure family exercises stage-specific
exceptions, both length operations on a guarded infinite source, and map with a
decisive downstream consumer. The checker/JVM/CLI coverage also checks original
line maps, folded and filtered controls, independent packaged map/longerThan
selection, pre-emission rejections and status 1/2/3 publication behavior.

## 2026-11-18 frozen completion and review candidate

**Phase: ready for independent review, round 1.** Base is closed M34
`db4b0c62a6be31f2e3632c65b0e02a1f1055aa9f`. Review the uncommitted working
tree using `build/m35-validation/candidate-summary.json` and
`candidate-files.json`. The frozen 482-path input manifest SHA-256 is
`7c12f350c5e88c67528024c56ba960f4d0606de26e6867a654ce95f12df1d610`.
All inputs matched before and after the command, including added/deleted
checks. The [review handoff](../../specs/035-stream-map-review-handoff.md)
maps acceptance cases to the current tests and implementation seams.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

The 12:04:44 CET completion on Windows 11 10.0.26200 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1 returned exit 0 after **577.339236 seconds**
from wrapper invocation through exit. All 27 actionable tasks executed.
The XML reports show **384 passing tests** (40 CLI, 233 JVM, 111 checker),
zero failures/errors/skips and no removed or added test IDs. The selected
families gained the cases listed above. Headroom was 22.660764 seconds.
Reports and the reproducible timing command are indexed in the
[development feedback record](development-feedback.md#2026-11-18--m35-map-and-length-bounds).

Replaying the staged public compiler also produced 259 exact lines from both
class-directory and executable-JAR launches under `java.base`, exit 0 with
empty stderr. `jdeps` reported `java.base`. The retained product includes the
generated Java, source map, JAR, stdout/stderr and exact command arrays in
`build/m35-validation/product/`. Source maps include original ranges for map
and both length bounds. The original map and filter producer IR and the
M34-only control ran in the integrated tests.

The input delta against closed M34 contains only two production Java files,
three test Java files and the two stream fixtures. Build and source-launch
configuration resolve repository sources and staged libraries. The isolated
CLI process and class/JAR launches used only those staged inputs. Sibling
checkout access in the validation helpers was limited to read-only upstream
Git blob comparisons for provenance. The 200 original Ceylon streams matched
both closed M34 and the pinned upstream revision and were byte-identical in
the staged typechecker JAR. Native resources are unchanged, with all 115
descriptors audited (110 unchanged bodies and five earlier adaptations).

Executable source credit is **49 bodies / 27 complete unchanged files / five
intact selected-body files**, with eleven Iterable defaults. Iterator and
Category add no body credit. Independent verdict, closure and commit remain
pending.

## 2026-11-18 independent review round 1 and fixes

**CHANGES REQUIRED** in round 1 of 3. The independent reviewer matched the 839
candidate paths and 482 frozen inputs, checked test coverage and source
retention, and reproduced class/JAR execution under `java.base`. Additional
probes exercised exactness, actual refinements and Byte/Float transport. The
round-1 candidate manifest and clean run remain in `build/m35-validation/`.
The review reproductions are retained in `build/m35-review-round-1/results.json`
and `results-exactness.json`.

- A typed `let` initializer widened a mapped `{String*}` to `{String?*}` after
  carrier erasure. The fix compares the checked initializer and binding stream
  applications before lowering either as a transport. The exact `let` still
  executes. The isolated staged CLI rejects the widening at the binding with
  status 1, empty stdout and no published output.
- Null-only inline mapping callbacks reached standalone callable signature
  lowering before applying the checked contextual `String?` or `Item?` result.
  Retained projections also rejected a non-null inline String result in the
  `String?` context. The fix uses the contextual result for a required inline
  callback while independently checking exact input types. After retention or
  transport, the closed projection signature supplies the same context. Stored
  callback values still require exact signatures and standalone Null callable
  results remain outside the supported domain.

## 2026-11-18 round 2 candidate validation

**Phase: ready for independent round 2.** Base remains closed M34
`db4b0c62a6be31f2e3632c65b0e02a1f1055aa9f`. The round-2 evidence and
`candidate-summary.json` are in `build/m35-validation-round2/`. The SHA-256 for
the frozen 482-path input manifest is
`5bd7d998fd765bfeea68645e6de0ce967a17afce227080db1d33efdfee5abb0b`.
The five changed inputs since round 1 are JVM lowering, the JVM and CLI
stream tests, and the two shared stream fixture files.

Focused JVM/CLI feedback passed all 14 stream JVM tests and the staged
packaging test. The clean offline command finished at 12:26:15 CET with
**384 passing tests** (40 CLI, 233 JVM, 111 checker) in **576.2206576 seconds**,
exit 0. All 27 actionable tasks executed. The reports contain zero failures,
errors or skips and retain all previous test IDs. The budget headroom was
23.7793424 seconds. All frozen hashes and the complete input inventory match
before and after. The staged compiler replay matched **272 lines** from both
classes and the executable JAR with empty stderr and exit 0 under `java.base`.
The original 200 Ceylon streams and the 115 native descriptors remain intact.
[Development feedback](development-feedback.md#2026-11-18--m35-round-1-fixes-and-round-2-completion)

Nine targeted public compiler replays used the preserved round-1 sources.
The exact `let`, three direct null-only callbacks, and retained null and
non-null inline callbacks matched their execution oracles. Both the mapped
and the M34 source-stream `let` widenings and the stored callback variance
rejected at located diagnostics with status 1 and no publication. Exact
commands and outputs are in `build/m35-validation-round2/review-replays/results.json`.

## 2026-11-18 independent review round 2 approved

**APPROVED, round 2 of 3. Awaiting user closure.** The retained independent Sol
High reviewer matched all 839 candidate paths and both 482-input manifests.
The reviewed candidate manifest in
`build/m35-validation-round2/candidate-files.json` has SHA-256
`2151528ea2903cfa16a4f8b9b22d3c90e9b5de0a17806c7c73d49ddccd176ebd`.
The frozen input manifest SHA-256 is
`5bd7d998fd765bfeea68645e6de0ce967a17afce227080db1d33efdfee5abb0b`.

The reviewer reused matching clean offline completion evidence: 384 fresh tests,
all prior IDs retained, exit 0 in 576.2206576 seconds. Independent class-directory
and executable JAR replays under `java.base` each matched all 272 expected lines.
The exact typed `let` ran and the widened form rejected without publication.
Direct and retained nullable mappers preserved null. A retained mapper preserved
callback timing through higher-order callable transport and an alpha-renamed
actual. Stored callback variance and widened nested callable signatures still
rejected with located diagnostics. A standalone `shorterThan` selected only its
original optional body and stopped at the decisive pull. The detailed probes
are in `build/m35-review-round-2/results.json`.

Following review, only `PLAN.md`, this record, the spec and the review handoff
were amended to record approval and closure status. Preserve the original
reviewed manifest for closure and compare those four Markdown paths separately.

## 2026-11-18 milestone closure

M35 is closed within the [approved contract](../../specs/035-stream-map.md).
The user accepted the independent round-2 APPROVED verdict and explicitly
authorized closure and commit.

Closure verified all 839 reviewed paths and 482 frozen inputs against the
manifests recorded in the approval above, including the Git index and the
added/deleted path inventories. The four review-status Markdown amendments
were the only differing paths. The reviewed versions were reconstructed,
matched to their approved SHA-256 hashes, and compared to the current text.
Closure evidence is in `build/m35-validation-round2/closure/`.

The matching clean offline run remains the acceptance result. It returned
exit 0 in **576.2206576 seconds**, executed all 27 actionable tasks and passed
**384 fresh tests** (40 CLI, 233 JVM, 111 checker) with zero failures, errors or
skips. The staged class-directory and executable JAR each matched all 272
stdout lines with empty stderr under `java.base`. All test IDs, 200 original
Ceylon streams and 115 native descriptors retain their reviewed accounting.
The round-1 findings are resolved. Executable source credit is **49 bodies /
27 complete unchanged files / five intact selected-body files**, including
eleven Iterable defaults. Closure changed status and evidence Markdown and
reused the verified validation for identical implementation inputs.
