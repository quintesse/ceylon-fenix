# M92 inclusive native span on a closed Tuple

## 2026-11-21 implementation and focused validation

Implemented the [approved M92 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M91 commit `fbb446a5a30e5a039d516a74fbba3f2d9b028ee5`.

- Inclusive indexing and direct `Tuple.span` on a checked closed scalar
  Tuple execute the native prefix-copy branch. Both have the
  checker's widened Sequential result. The Tuple owner proof follows
  the result through immutable locals and typed reads and traversal.
  Open terminals, sequence-valued pairs, retained spans and mutable
  result storage receive located JVM rejections.
- A full ascending span returns a fresh Tuple with distinct value
  and nullability arrays. A descending span reverses both arrays.
  The tagged prefix runs backward as `2, 1, tag`, a negative start
  clips to the first position, and a disjoint interval gives
  canonical Empty.
- A terminal proxy verifies first-bound narrowing precedes the size
  read. A valid first bound and a large second bound reach the size
  read. Closed Tuple controls confirm the large second bound clips
  and preserves the full prefix. The source map anchors the
  specialized native body to the pinned Tuple source.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.inclusiveTupleSpans*' :jvm:test --tests '*StreamCompilerTest.closedTuple*' --tests '*StreamCompilerTest.sliceRejections*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
~~~

The focused wrapper exited 0 in 24 seconds as reported by Gradle.
The collection-composition fixture adds the tagged descending span
and the direct disjoint span in all four packaging forms.
[Original sources and native adaptation](../../IMPORTS.md#m92-inclusive-native-span-on-a-closed-tuple)

Two staged JVM processes checked argument effects. With an oversized first
value, the program printed `receiver`, `first` and `last`, then exited
1 with `ceylon.language.OverflowException` and the message
`2147483648 cannot be safely converted into a 32-bit integer`. A
throwing first argument printed `receiver` and `first`, then exited
1 with the original arithmetic exception. The second argument was
skipped. Separate public CLI cases rejected an open terminal, retained
method, mutable result and a String bound with exit 1, located diagnostics
and no published application. The String bound failed during checking.

~~~powershell
pwsh -NoProfile -File build/m92/effects.ps1
pwsh -NoProfile -File build/m92/rejection.ps1
python build/m92/provenance.py
~~~

The provenance probe matches seven pinned Ceylon sources against the
repository resources and staged checker JAR. It separately verifies
the native Tuple and Util Git blobs and their relevant branch anchors.
Only the explicit provenance comparison reads the sibling checkout.

## 2026-11-21 frozen candidate and completion

The 524-input candidate is recorded in `build/m92/inputs-before.json`
with SHA-256
`de63e0ed9768ec35b40f180adb28d53e53f731f4fa3a6c4d5bdbe6692c6f2606`.
Both manifests match byte for byte. The timed offline wrapper exited 0
with **493 passing tests** in **527.8028134 seconds** and zero failures,
errors or skips.
[Command, environment and coverage](development-feedback.md#2026-11-21-m92-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched the 524-input candidate
against M91 base `fbb446a5a30e5a039d516a74fbba3f2d9b028ee5`. The
manifest SHA-256 is
`de63e0ed9768ec35b40f180adb28d53e53f731f4fa3a6c4d5bdbe6692c6f2606`.
All 493 fresh tests passed in 527.8028134 seconds.

The reviewer independently compared the native Tuple and Util paths.
Staged CLI probes carried a flattened spread and an exact `.rest`
through helpers. A span from Integer `2147483647` to
`-9223372036854775808` produced `3` and `2`, and a disjoint interval
with the minimum second bound reported size `0`. A first bound of
`-2147483649` failed with
`-2147483649 cannot be safely converted into a 32-bit integer`.
Relaying a widened native span result into `.slice` received a located
JVM rejection and published no application.
