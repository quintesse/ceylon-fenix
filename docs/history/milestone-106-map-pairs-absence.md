# M106 checked absence on mapPairs

## 2026-11-22 implementation and focused validation

Implemented the [approved M106 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M105 commit `d5c095ceb75f895076e59820d9eddf1725ddc562`.

- The compiler binds both checked absence arguments of original
  `mapPairs` in source order. Two `Nothing` inputs give a
  nonempty result. Each combination containing `Null` has a
  possibly empty result. The four applications have separate
  wrapper owners. Only the nonempty owner advertises the
  nonempty runtime marker.
- A mapped pair of nonempty listed streams crosses a direct
  `{Integer+}` helper and is widened to immutable `{Integer*}`
  before traversal. It prints `11` and `22`. Traced source
  owners show that each application remains lazy, including a
  statically possibly empty source that yields values and one
  whose cursor ends on its first pull.
- The checker verifies both type arguments and the result in
  all four orientations. Each mixed orientation is rejected
  when the result is falsely declared `{Integer+}`.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.mapPairsChecks*' --tests '*OriginalAndOrTest' :jvm:test --tests '*StreamCompilerTest.mapPairs*' --tests '*StreamCompilerTest.nullablePairedInputs*' --tests '*StreamCompilerTest.nonempty*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper passed in 24 seconds as reported by Gradle.
The staged CLI fixture ran under `--limit-modules java.base`.
Its source map identifies four specializations of the same original
`mapPairs` body and preserves the original guard and returns. The
bundled and staged `pairs.ceylon` match the 8034-byte pin at SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
The original declaration executes across four checked absence
applications. Library source imports and adaptations total zero.
Evidence is in `build/m106/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **543.3880494
seconds**. All **530 tests** passed, including 53 CLI, 316 JVM and
161 checker cases, with zero failures, errors or skips. Two new
test identifiers extend the prior 528.

Both 534-input manifests match SHA-256
`6e0fcaec1400781cc67f891807f45ba83146ff1491e9820d80f09e3cdb99e8eb`.
The wrapper log, timing, copied XML, input and test deltas, and
staged provenance are in `build/m106/`.
[Completion command and environment](development-feedback.md#2026-11-22-m106-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** Independent review matched all 534 frozen inputs
and confirmed the 530-test completion result. A linked executable
JAR transported a nonempty mapped result through a widening helper.
The ordinary stream yielded 11. An intentionally broken nonempty
source exhausted on its first pull. The mapped result preserved the
runtime marker, and original `Iterable.first` raised its nonempty
assertion after the left pull.

The checker and compiler refused a possibly empty mapped result
promised as nonempty at line 1, column 56. Each exited 1, with the
requested application output absent. Review evidence is in
`build/m106/review/probes.log` and
`build/m106/review/false-promise-rechecked.log`.

M106 is closed. M107 uses this reviewed implementation.
