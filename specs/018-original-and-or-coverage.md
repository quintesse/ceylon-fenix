# M18 production coverage ledger

Run `python specs/experiments/018-original-and-or/production.py --jdk $env:JAVA_HOME`
after staging. Default mode is complete acceptance; `--smoke` and `--preflight`
are incomplete editing feedback. `--execution-only` skips the rejection matrix and writes only an execution checkpoint. The runner creates a fresh
`build/acceptance-original-and-or/<run>/` with commands, exits, stdout/stderr,
timings, pins, inventories, maps and bytecode. Only complete success writes
`summary.json`. Final candidate results and exact paths are in the
[M18 history](../docs/history/milestone-18-original-and-or.md).

| Spec 018 boundary | Production assertions and stable case IDs |
| --- | --- |
| Pins and identity | `resources.json` verifies repository/staged equality for not/and/or. `OriginalAndOrTest` injects missing, doc, body and swapped resources for each descriptor. `BootstrapTest` retains duplicate manifest, malformed and unreadable tests. Production `corrupt-{not,and,or}-{doc,body,missing,swap}` tests CLI 3/no publication with colliding dependency resources; `unused-corrupt-*` verifies even unselected inputs. `ProductionProof` compares checked package/use/import identities, fresh invocations, intact operators, p/q and common val bindings after lowering; both checker routes and public no-trust construction are checked. |
| Selection | `subset-0` through `subset-7` check all eight map inventories via named aliases, including no-use and import-only. Canonical implicit and aliased/inferred applications, state cases with repeated calls, two actuals and a generic forwarder check one original body per declaration. No general bootstrap body discovery is enabled. Import-only is emission evidence. |
| Impersonation | `{and,or}-mixed`, `mixed-forged-{and,or}`, `forged-{not,and,or}`, exact original user copies, user first/second parameter docs, tagged/since, wildcard and unrelated calls. Reserved package/subpackage API and CLI checks. Same-path resources in directory/JAR dependencies do not replace compiler resources. User paths colliding with every pin are escaped even when unused. |
| Semantics | CLI canonical, the public two-argument API, and two additional instrumented fresh compiles launch classes and executable JARs with the entire unchanged 26-line oracle, exit zero, empty stderr and java.base closure. `{and,or}-state` proves independent captures, interleaving, eager ordered factories, one argument evaluation, received-reference identity through state, two concrete actuals and generic forwarding. `nested-actual` exercises recursively admitted `Box<X>` applications. Mixed cases compose with genuine not. |
| Abrupt completion | `{and,or}-throw-{left,right,skipped,factory,rightfactory,argument}` checks exact trace/exit and no later marker. Left and taken-right throwing frames map to the original stage line. Right-skipped callback cannot throw. Left factory prevents right factory; right factory prevents stage use; argument failure prevents either callback. |
| Exactness and diagnostics | Both callback slots have independent wrong input/result/arity frontend failures and frontend-valid inexact projected callback rejections, each with unused/untaken variants. Domain families cover Integer, Boolean, String, nullable source reference and callable actuals; Java actuals use an explicit dependency and the prepared route. Generic function values, ordinary parameter docs, tagged/since, wildcard and unrelated bootstrap calls remain rejected. The matrix observes actual compiler checker diagnostics and requires them to be preserved; syntax rejections must precede the checker. |
| Whole batch | Every negative family runs six physical filename/package/input/declaration layouts with a valid genuine-not entry through fail-fast emitter/publication hooks. CLI negatives reverse file order. `layout-0..3` permute package, file, declaration and input order while retaining the aliased import before declarations. Diagnostics require offending file, line, column and origin, with no missing-entry distraction. |
| Bytecode and source | `inspect` discovers factory/stage names dynamically, verifies two final callback captures, two indirect Boolean invocations, same Object argument loads and ifeq/ifne conditional branch. Generated Java and maps anchor both callbacks to original 19:12 and 19:22; callback markers and throwing frames distinguish sites sharing a JVM line. API proof inspects intact checked AST after actual lowering. Each canonical route records the binary inventory and hashes. |
| Artifacts/isolation | Every canonical generated binary collides against both directory and JAR inputs. Invalid-batch API replacement is refused by existing-output validation before source admission and preserves all earlier bytes without emitter/publication; CLI existing-output refusal preserves hashes. Full JUnit and verify-jvm/verify-java-interop retain dependency recheck, processor/classpath isolation and publication checks. Compiler JARs, launcher, explicit sources/dependencies and empty home suffice; applications launch with JDK alone. |
| Preservation | Two additional complete unchanged files and exercised bodies, zero source/native adaptations, no public library API change. Original not is separate M17 credit. Existing license headers, Apache-2.0 license and notices remain. No broader generic domain, runtime ABI, Finished/iteration or general linking is claimed. |

## Approved M17 mapping

Run the complete predecessor gate with `--m18-contract`. Omitting it preserves
historical baseline mode, whose four reference-valid rejection expectations no
longer hold on M18.

| Historical stable ID | M18 success coverage | Replacement rejection ID |
| --- | --- | --- |
| `and` | Same source in 6 API layouts and one reversed CLI batch | `and-integer` |
| `or` | Same source in 6 API layouts and one reversed CLI batch | `or-integer` |
| `and-untaken` | Same source in 6 API layouts and one reversed CLI batch | `and-untaken-integer` |
| `or-untaken` | Same source in 6 API layouts and one reversed CLI batch | `or-untaken-integer` |

The 24 API successes execute the original valid entry and verify its output;
selected original pair maps/factories are present without executing dormant uses.
The four CLI successes do the same. Each replacement uses exact Integer
callbacks, passes semantic checking and fails backend admission in the offending
file, with no emission/publication. Six layouts plus one CLI batch per replacement
restore former batch-rejection coverage one-for-one. All 26 unaffected families
(156 API layouts and 26 CLI negatives), canonical not, throwing frame, bytecode,
impersonation, no-use/import-only, corruption, collisions and isolation stay active.
`migrated-api-summary.txt`, `api-summary.txt`, commands and complete summary record
actual counts. M16 and all guide-mandated predecessors remain separate final gates.

Validation audits argv/classpaths and implementation sources; it does not claim
OS-enforced filesystem/network denial or an OS access trace. Imported compiler
models/ASTs remain mutable and invocation-owned; public result constructors do
not mint verified handles. Independent review remains required.

All 17 final gates passed. The candidate contains 593 frozen non-document inputs.
The manifest SHA-256 is `1e6d7f333e9d26eace12f1d745019258ac75989b36ed1f9fdf89fa22d52b0d55`.
See the [final evidence](../docs/history/milestone-18-original-and-or.md#185-final-validation-and-independent-review-handoff-2026-11-14)
for commands, counts, hashes and verification limits.
