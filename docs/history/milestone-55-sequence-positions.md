# M55 — immutable sequence position queries

## 2026-11-19 implementation

M55 starts at closed M54 `fc0cbaf487d8982d96fb59c8a0aae086a344d778`
under the [approved batch](../../specs/jvm-sequence-measure-lookup-batch.md#m55--query-positions-in-immutable-sequences).

Direct and retained `defines` and `getFromLast` execute the original List
defaults on materialized nonempty sequences and the matching originals
on Empty. The verifier binds `Correspondence.defines` and `List.getFromLast`
to the List and Empty declarations. An inferred List result from a
measured `Sequence|Empty` keeps its checked List type and can use these
same slots through its proven private sequence carrier. Same-named
user members retain their own dispatch.

`defines` distinguishes an addressable null element from a missing
index. `getFromLast` delegates to virtual `getFromFirst(size-1-index)`
and keeps the applied optional or exact Null result. The reverse offset
uses signed Integer arithmetic and reaches the existing full-width
bounds check. The caller evaluates its receiver then its key. Binding
a retained method evaluates its receiver once and each invocation
evaluates its key, including calls on Empty with a checked Null result.

Chained comparisons admit three exact Integer operands and both forms
of bound. As in the original JVM backend, the middle is evaluated once
before the lower bound, and the upper is evaluated only when the first
comparison passes. The existing expression regions preserve this order
when the upper expression introduces statements. The original List
bodies require no new native operation. Public lastIndex, arbitrary
List and Correspondence receivers and other Comparable domains stay
outside the executable scope.
[Original locations and comparison provenance](../../IMPORTS.md#m55-original-immutable-sequence-position-queries)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 77.5514669 seconds. It ran 21
JVM and two CLI tests and reused 14 passing checker results on the same
inputs. Logs, timing, and focused XML reports are under `build/m55/`.

The checker verifies the exact Empty Null result, retained callable
signatures, the checked refinement identities and both bound nodes.
Separate demand probes select the original List methods without calling
size or getFromFirst directly. Shared execution covers nullable and
missing positions, first and last slots, both signed extremes, wide keys,
reference identity, receiver capture and argument effects, same-named
source members, and a proven List result of measure. Comparison probes
cover equality at open and closed endpoints, short-circuiting, and an
upper bound whose evaluation introduces a local binding. Rejection
probes require located diagnostics before publication for unsupported
receivers and comparison domains, public lastIndex, and wrong operand
types. The first run caught a reserved name in two rejection test inputs.

The staged CLI compiled the approved example, which printed `true`,
`-1`, `false`, `-1`, `9` on separate lines.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m55/basic --entry run build/m55/basic.ceylon
java --limit-modules java.base -cp build/m55/basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The separately built boxed Integer runtime linked to both the example
and the shared 1,268-line stream fixture. All four linked class-directory
and JAR launches under `java --limit-modules java.base` exited 0, produced
empty stderr and matched their expected stdout. The commands and outputs
are under `build/m55/linked.ps1` and `build/m55/linked.log`.

The eight in-tree Array, ArraySequence, Empty, Sequence, Sequential,
Ranged, List and Correspondence blobs match the pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The sibling checkout supplied
the source comparison in `build/m55/upstream-blobs.txt`. The build and
compiler use bundled resources and Gradle-provisioned inputs.

## 2026-11-19 frozen candidate and completion

The fresh offline suite exited 0 in **471.0904777 seconds** with
411 tests and zero failures, errors or skips. All 500 frozen inputs
matched before and after. Manifest SHA-256
`62197140e54fd8027583ea35ac8509f6312aef33dc2b180a8bc937f676b9314c`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m55-offline-completion)

## 2026-11-19 independent review, round 1

**APPROVED** against M54 `fc0cbaf487d8982d96fb59c8a0aae086a344d778`.
The reviewer independently enumerated and rehashed all 500 current inputs.
They matched both frozen manifests with SHA-256
`62197140e54fd8027583ea35ac8509f6312aef33dc2b180a8bc937f676b9314c`.
The wrapper log shows fresh CLI, JVM and typechecker test tasks. The archived
XML reports yielded 45, 242 and 124 tests respectively, with zero failures,
errors or skips. The suite exited 0 in 471.0904777 seconds. All four linked
class-directory and JAR outputs matched their oracles with empty stderr.

The eight bundled library blobs matched the pinned upstream revision.
The reviewer traced the checked Correspondence and List roots to the
original List defaults and exact Empty refinements, and checked the
receiver gate for materialized sequences and proven List results. The
reverse lookup keeps its signed offset through the existing forward
bounds check. For a backing size `n`, a key at least `n` produces a
negative offset. A negative key produces an offset at least `n` or
wraps to a negative one. The call boundary preserves the optional and
exact Null results. The suite checks receiver capture and argument effects,
and requires located diagnostics and unpublished outputs for the rejection cases.

An independent staged CLI probe put a chained comparison in the upper
branch of another chain and used local bindings in the outer middle
and lower operands. It observed middle before lower for both chains,
skipped the failing inner chain's upper operand and skipped the entire
nested chain when the outer lower comparison failed. The same program
verified retained reverse lookup with nullable String elements and
non-null Boolean elements. A stored null still had a defined index. Compilation
and launch exited 0 with the 13 expected stdout lines and empty launch
stderr. The probe source and outputs are under `build/m55/review/`.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m55/review/nested --entry run build/m55/review/nested.ceylon
java --limit-modules java.base -cp build/m55/review/nested/classes org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-19 milestone and batch closure

The approved batch authorizes one local commit per independently verified
milestone. The closure check matches all 500 live inputs and staged blobs
to the reviewed M55 manifests. The verification record is under
`build/m55/closure/`.

| Milestone | Fresh tests | Test additions | Elapsed seconds |
| --- | ---: | ---: | ---: |
| M53 baseline | 406 | — | 458.4409774 |
| M54 measured slices | 408 | 2 | 471.1292904 |
| M55 position queries | 411 | 3 | 471.0904777 |

Both milestone suites exited 0 with no failures, errors, skips or removed
test identifiers. M54 adds the remaining measured bracket form. M55 adds
position checks and reverse indexing to those windows and the existing
materialized immutable sequences. [Offline completion records](development-feedback.md#2026-11-19-m54-offline-completion)

The recommended follow-up is a bounded investigation of eager `collect`.
Trace `ArraySequence.collect` through native `Array.collect` to the original
`List.collect`. Probe the local List object's captured Array and callback,
its indexed reads, and the applied Result nullability through materialization.
Sequence views require separate work on Subsequence and Reverse owners.
Public `lastIndex` requires a shared optional Integer slot for nonempty and
Empty receivers. These remain provisional candidates.
