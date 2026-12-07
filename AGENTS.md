# Ceylon Fenix: agent instructions

## Goal

Revive Ceylon on modern JVMs: Ceylon source → typechecker → Java source →
stock `javac` (JDK 25) → ordinary class directories and JARs. The immediate
priority is a broad subset of real Ceylon programs that compile and run; widen
from there.

## Fixed decisions

Ask the user before changing any of these.

- JDK 25 minimum. Standalone Gradle build (pinned wrapper 9.2.1). Subprojects
  `model`, `typechecker`, `jvm`, `cli`; add one only when it has a clear job.
- No forked javac, no CMR, no JBoss Modules, no `.car` archives and no remote
  module lookup. Dependencies are explicit local classpath inputs.
- The JVM backend emits Java source and compiles it in-process with stock javac.
- The backend is a **port of the legacy `compiler-java` code generator**
  (`../ceylon-eclipse/compiler-java/src/org/eclipse/ceylon/compiler/java/codegen`).
  When the legacy transformers already contain the logic for a construct,
  port it; do not invent a new per-case lowering. Design:
  [docs/design/transformer-backend.md](docs/design/transformer-backend.md).
- Generated code targets the historical 1.3.4 JVM calling convention and links
  against the source-built runtime JARs (`ceylon.language`, `common`, `model`).
  Pinned historical binaries are optional comparison baselines only.
- Imported code keeps its original package names, copyright and license
  headers (`compiler-java` is GPLv2 with Classpath Exception; the frontend is
  Apache 2.0). Add one line per imported file or file group to `IMPORTS.md`:
  original path, legacy revision, adaptation summary.
- The Ceylon-facing API and the `.ceylon` sources of `ceylon.language` are
  preserved. Changing them needs explicit user confirmation.
- Dependencies, Java modules and packaging follow the agreed direction in
  [docs/design/dependencies.md](docs/design/dependencies.md). Do not make
  choices that contradict it without asking.
- `../ceylon-eclipse` is reference material only. The build must not read it.

## How to work

1. Read `STATUS.md` first. It is the only plan. At the end of each work
   session, update its numbers, current goal, open decisions and a dated
   one-line entry under "Recent". Keep it short; replace stale text instead
   of appending.
2. Work in large, coherent steps toward the current goal. Porting a whole
   transformer area at once is better than many one-test increments.
3. Commit whenever a step builds and its tests behave as expected, using
   conventional commit messages. No candidates, review rounds, approvals,
   handoff documents or per-step history files.
4. Decide implementation details yourself. Ask the user only about language
   semantics, the `ceylon.language` API, the fixed decisions above, or a change
   that would make the post-javac ClassFile step necessary for correctness (see
   "Keep the post-javac step optional" in transformer-backend.md).
5. Report accurately what was run, what passed and what did not.

## Tests

- Tests check behavior: a program compiles and prints the expected output, or
  invalid code produces the expected diagnostic. Do not assert that valid
  programs are rejected. Do not assert generated names or layouts unless the
  assertion guards a specific bug.
- The progress measure is the legacy compiler test corpus run through Fenix
  (see the design doc). Its runner reports pass/fail counts and does not fail
  the build for cases not yet expected to pass. Record the counts in `STATUS.md`.
- All other tests stay green. A test that no longer reflects the goal is
  deleted, not kept red.
- During edits, run focused tests, for example
  `.\gradlew.bat :jvm:test --tests '*SomeTest' --offline`. Before merging,
  run `.\gradlew.bat test --offline`, `.\gradlew.bat :jvm:corpus --offline`,
  `.\gradlew.bat :cli:cliPrograms --offline` and
  `.\gradlew.bat :cli:distributionTests --offline` sequentially.
  Normal `test` runs a small corpus smoke sample; `:jvm:corpus` runs all cases
  and fails on any must-pass regression. There is no timing
  budget; if the full suite exceeds about 10 minutes, note it in `STATUS.md`.

## Archive

The previous backend's plan, specs, history records and scripts were removed.
They remain in git at commit `d774f553` (`PLAN.md`, `specs/`, `docs/history/`,
`scripts/`). Consult them with `git show d774f553:<path>` only for a specific
question, such as a known JVM interop trap. Do not recreate per-milestone records.

## Layout

| Path | Contents |
| --- | --- |
| `typechecker/`, `model/` | Imported parser, typechecker and model (Apache 2.0) |
| `jvm/` | JVM backend: transformers, Java tree, printer, in-process javac, output publication |
| `cli/` | `parse.java`, `typecheck.java`, `compile.java` launch scripts and CLI tests |
| `docs/usage/` | User-facing usage guides; keep them in step with actual behavior |
| `docs/design/` | Current design documents |
| `IMPORTS.md` | Imported source provenance |

Generated files, logs and scratch output go under ignored `build/` directories.
