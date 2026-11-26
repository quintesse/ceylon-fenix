# M222 complete descriptor-aware JVM language frontend

Implemented 2026-11-26 from M221 at
`53c87c332f7acd57cfa30a36c57105c57bbbf36b`. Closed after independent
review round 1. [Approved R4.1 batch](../../PLAN.md#approved-r41-batch--m220m222) ·
[M222 contract](../../specs/r4-complete-jvm-library-frontend.md)

## Investigation and implementation

The first probe reused the existing measured StringBuilder and
runtime/system member sets. It checked three complete units and left
eight errors in StringTokens and 16 in process. A second probe
checked all 223 units after binding the 14 remaining Java facts.
The scratch sources and both results are under
`build/m222/investigation/`.

The production frontend reads both the existing bounded symbols and
the selected class and instance signatures in the same local javac
task. It projects each owner once so the Java types carried by the
standard stream fields are the same types tested by the reader and
print calls. The bounded builder keeps both `insert` overloads and
both `substring` arities, with the verified JVM descriptors. The
original character-array calls use `[C`. Java nominal String
construction is distinct from Ceylon text bridging at selected
parameter and result boundaries. No generic application-level Java
conversion is introduced.

For the standard input path the frontend verifies both reader classes
directly extend `java.io.Reader`. The real InputStreamReader
constructor consumes InputStream and the BufferedReader constructor
consumes Reader. The readLine fact declares exactly
`java.io.IOException`, whose verified direct Java Exception parent
maps to the existing language exception hierarchy. The Java readLine,
property and environment results retain their unchecked-null flags.
The original catch and cause pass with the production model.

All 230 original Ceylon streams and 27 Java counterpart streams
remain byte-identical at the pinned revision. The complete library
checker uses the original seven descriptors, package visibility,
common declarations, JVM alternatives and Java counterpart choices.
The caller supplies the local source export. The checked phases
perform no external module resolution or remote repository access.

## Whole unit results

| Original unit | Resolved JDK uses | Checked JVM evidence |
| --- | ---: | --- |
| `StringBuilder.ceylon` | 48 | String and `[C` insert overloads, both substring arities, and the JDK declaring owners. |
| `StringTokens.ceylon` | 8 | Nominal Java String copy construction, Integer index operations and the Ceylon String substring result. |
| `process.ceylon` | 15 | Actual standard stream fields, exact reader constructors, nullable line and the declared IOException. |
| `runtime.ceylon` | 7 | JDK numeric fields, `Math.ulp(double)`, and the system property. |
| `system.ceylon` | 8 | System clocks and the measured time-zone, locale and charset operations. |

The whole source set passed all 223 declaration units with zero
errors and zero warnings. The result contains 116 bound Java
expression uses. All 2,198 branch rows match M221, including the
unaltered backend and header selection. The ordinary application
checker has matching diagnostics before and after the trusted
check. It accepts the valid source and continues to reject implicit
Java String and I/O admission. The full production inventory is in
`build/m222/production-inventory.tsv`.

## 2026-11-26 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' --tests '*VerifiedLanguageDescriptorsTest' --tests '*BootstrapTest' --tests '*TypecheckerTest' --offline --console=plain --max-workers=4
~~~

All 22 focused cases passed. The expanded source-set case checks the
complete original set, both StringBuilder overload families and the
four rejection locations for incompatible reader and String
conversions. The positive control covers EOF narrowing and an
IOException catch with a Ceylon exception cause. All previous source
pin, signature, package visibility, frontend isolation and JVM branch
regressions remain exercised. Logs and XML are under
`build/m222/focused/`.

## 2026-11-26 fresh incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **532.674771 seconds** on Windows 11 Pro 26200
with Temurin 25.0.4.1+1 and Gradle 9.2.1. All 691 tests ran freshly
(96 CLI, 421 JVM, 174 checker), with zero failures, errors or skips.
The test identities match M221. Coverage expanded within the existing
source-set tests to check all original units, exact overloads, reader
constructors, exception typing, rejected conversions and application
isolation. Before and after manifests match across all 935 inputs,
SHA-256 `e6a598f58c7e253e7288f2d6fb21a8cc348a76d4f63f323730ae8e6aa819d1fc`.
The command log, XML, manifests and timing summary are archived under
`build/m222/completion/`.

The CLI finished last. Wrapper time fell by 11.976 seconds from M221
and rose by 5.566 seconds (1.06%) from M219. CLI began at +3.936
seconds after downstream compilation and staging. The whole-source
case took 3.862 seconds, up from 2.061 in M221, and stayed below the
absolute growth threshold. No individual case triggered the screen
against M219, M220 or M221. The historical M203 Float case still
shows the cumulative cost previously attributed to the expanded
M219 witness (22.399 seconds here versus 22.041 at M219).
[M219 matched timing evidence](milestone-219-complete-float-witness-replay.md#2026-11-26-matched-runtime-growth)

## 2026-11-26 Independent review round 1

**APPROVED.** The 935 working inputs matched SHA-256
`e6a598f58c7e253e7288f2d6fb21a8cc348a76d4f63f323730ae8e6aa819d1fc`.
The independent review matched all 257 source streams to the pinned
upstream blobs and ran the public checker from the staged compiler.
All 223 declaration units checked cleanly with zero errors or warnings.
The 2,198 declaration records and 30 prior bindings matched M221.
The result contained 86 new uses, bringing the total to 116.

JDK 25 reflection matched all 73 distinct facts by public member,
receiver and declaring owner, exact descriptor and declared exceptions.
The checker model placed both concrete readers under `Reader` and
`IOException` under Ceylon `Exception`. It retained unchecked-null
markers for `readLine`, `getProperty` and `getenv`. The semantic probe
accepted both insert and substring overloads, EOF narrowing and
an exception cause. Ten negative checks rejected incompatible reader
arguments, implicit nominal String conversions, unsupported
constructors and wrong overload arguments or arities. Ordinary
application admission and import diagnostics matched before and after.
Review commands and results are in `build/m222/review-round-1/`.

The canonical offline wrapper ran all 691 tests freshly in
**532.674771 seconds** with zero failures, errors or skips. The CLI
finished last. The wrapper was 11.976 seconds faster than M221 and
5.566 seconds slower than the M219 batch baseline. Neither wrapper nor
individual cases met the growth thresholds against M219, M220 or M221.
The earlier M203 Float comparison is covered by the accepted M219
witness growth reconciliation.

## 2026-11-26 closure and batch reassessment

Independent review round 1 approved M222. The working and staged inputs
matched all 935 paths and hashes in the approved manifest
`e6a598f58c7e253e7288f2d6fb21a8cc348a76d4f63f323730ae8e6aa819d1fc`,
including the replacement of `PlatformJavaGenericMembers.java` with
`PlatformJavaSurface.java`. All 691 tests passed freshly offline in
532.674771 seconds. [Independent review](#2026-11-26-independent-review-round-1) ·
[Suite evidence](development-feedback.md#2026-11-26-m222-fresh-incremental-validation)

The M220–M222 batch completed R4.1. M220 verified JVM source selection
with all seven original descriptors and checked five of the 13 units
identified at M219. M221 checked three more using JDK generic signatures.
M222 checked the remaining five and verified that all 223 original
declaration units pass with zero errors and warnings. All 257 pinned
Ceylon and Java streams matched the upstream source bytes.

R4.2 mixed-library compilation and linkage, R4.3 whole-artifact
reconciliation and R4.4 complete replay remain open. The next checkpoint
is to assess where the existing mixed-library build stops with the
verified JVM selection and scope a bounded R4.2 milestone.
