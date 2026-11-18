# M38 independent review handoff

[Approved contract](038-heterogeneous-reduce.md) ·
[Implementation and validation record](../docs/history/milestone-38-heterogeneous-reduce.md)

See [the current timing evidence](#canonical-timing).

## Round 1

Compare with closed M37 at `77986f1171daff4e9e07b374fa19280e46ac0af5`.
The frozen input inventory has 482 paths and SHA-256
`1aa5e1d574fb75a2538fc563fb6c623ff08b6829a228160363c43a9d6dbd45fe`.
Use `build/m38-validation/candidate-summary.json` and `candidate-files.json`
for the full worktree identity, including documentation and added paths.
The directory also holds the byte-level before/after input lists, suite log
and XML, focused reports, and staged compilation and execution traces.

Review the checked original declaration and both pull sites in
`VerifiedStreamUnit`. Examine exact source refinement signatures and
the adapters between checked closed callback signatures and the erased open
accumulator in `ScalarLowering`. Verify that the emitter distinguishes the
genuine Finished singleton, null, and each admitted payload case before
recovering a narrowed value. Check that the branch complement and mutable and
retained callable boundaries preserve the logical union identity.

`StreamProtocolTest`, `StreamCompilerTest` and the existing isolated
`CompileCommandTest` cover declaration selection, the original source map,
class/JAR execution, runtime effects and early failures. The shared fixture
has 535 output lines. A standalone public replay covers the
five-line example in the spec. The baseline had 384 test IDs. Use
`test-identifier-delta.json` and `counts.json` to confirm the completion run's
coverage and timing. If probing remaining risks, use the frozen staged
distribution and keep the project build and fixture inputs intact.


The corrected offline wrapper exited 0 in 600.281172 seconds with all
384 fresh test IDs and no failures, errors or skips. The current strict
timing requirement remains open by 0.281172 seconds. Both launch forms
matched the public and shared outputs under `java.base`, with empty stderr.
`product/results.json` records the staged compiler identity, replay commands
and located rejection results.


## Round 2

Round 1 required fixes for Boolean complements and a literal Boolean branch
in a heterogeneous result, null-only inline reducers on direct and retained
paths, and stale usage text. The four-path frozen input delta is in
`build/m38-validation-round2/input-delta-from-round1.json`.
[Round-1 findings](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-18-independent-review-round-1)

Review the normalized case matching and transient conditional carrier, and the
exact checked callback inputs on both nullable reduction paths. The direct
call uses the verified original reduction family. The retained call checks
the role of the nullable callback Result in the exact closed signature.
The integrated fixture exercises all reported behaviors and rejects widened
callback inputs. The staged replay also uses the individual review sources.

The frozen manifest has 482 files and matches before and after, SHA-256
`ac32fc93173aa3e8c60ebcf207c8ff87ccf8a08978c8aa5a3e02c26e6630e816`. The complete worktree identity,
per-file hashes, suite XML, commands and isolated product results are under
`build/m38-validation-round2/`. The wrapper exited 0 in 608.7832379 seconds
with 384 fresh passes and no failures, errors or skips. The run exceeded the strict under-600-second requirement by 8.7832379 seconds. Timing remains open.
[Round-2 validation](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-18-round-2-validation-and-handoff)


## Round 3

Round 2 found that a nested conditional with a genuine Boolean singleton as
its checked result failed when the outer conditional combined it with an
Integer. The fix admits a branch by its checked singleton type and lowered
Boolean carrier. Existing exact callable signatures retain their checked
types. The integrated fixture and isolated replay produce `false` and `5`.
[Round-2 verdict](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-18-independent-review-round-2)

All 482 frozen input hashes match before and after, manifest SHA-256
`9a37c1c7300c8a546086d258e41c94b08d33adfefef14a6034ba556e892fc24e`. The three changed paths from round 2, full candidate identity,
suite results and isolated launcher commands are in
`build/m38-validation-round3/`. The wrapper exited 0 in 614.018896 seconds,
with 384 fresh passes. The run exceeded the strict under-600-second requirement by 14.018896 seconds. Timing remains open.
[Round-3 validation](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-18-round-3-validation-and-handoff)


## Round 4

Round 3 found a conditional result that failed when its inner branch already
carried the valid heterogeneous union. Round 4 checks whether an already
lowered branch physically carries the genuine singleton present in its
normalized checked type. The wider physical carrier stays local to the
expression. The shared fixture and independent reproducer exercise
`false`, `5`, and `6` alongside nullable and symmetric branches and the
two-case ceiling.
[Round-3 verdict](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-18-independent-review-round-3)

All 482 frozen input hashes match before and after, manifest SHA-256
`6cb3c5918f24f51ff351eb882c1c50dc371b1a91c58a0e22ff77f0d9fd4aba51`. The four changed paths from round 3, complete candidate
identity, suite results and isolated launcher commands are under
`build/m38-validation-round4/`. The wrapper exited 0 in 608.2303175 seconds,
with 384 fresh passes. The run exceeded the strict under-600-second requirement by 8.2303175 seconds. Timing remains open.
[Round-4 validation](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-18-round-4-validation-and-handoff)


## Canonical timing

Independent round 4 verified the compiler behavior and found the wrapper
duration was the only open requirement. The user authorized parallel
project tests within two Gradle workers and kept the strict under-600-second
limit. Review the documented command change and the fresh canonical result.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in 521.3959648 seconds with all 384 reviewed test IDs
passing freshly. The result meets the strict under-600-second requirement by 78.6040352 seconds. The 482 frozen input hashes and staged distribution
match round 4. The existing isolated class-directory and executable JAR results
apply to the matching staged binaries.

Use `build/m38-validation-parallel/` for the complete candidate and frozen
input manifests, wrapper log, standard XML report copies and analysis.
[Canonical timing evidence](../docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-m38-canonical-parallel-validation)
