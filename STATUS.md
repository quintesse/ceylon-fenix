# Status

Updated: 2026-12-03 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Phase 1 of the [transformer backend](docs/design/transformer-backend.md):
Java tree shim, Java printer, ported `compiler-java` codegen compiling inside
the Fenix build, `LetExpr` lowering. Done when a hello-world `run()` compiles
with the new backend and runs against the pinned runtime JARs.

## Numbers

| Measure | Value |
| --- | --- |
| Legacy corpus cases compiling / running (new backend) | not measured yet |
| CLI program tests passing (29 programs) | new backend: 0 · old backend: not measured separately |
| `ceylon.language` files compiled by Fenix | 0 (runtime comes from the pinned 1.3.4 JARs) |
| Full suite at branch point (old backend, last recorded) | 758 tests: 653 pass, 105 fail |

## What works today (old backend)

Parsing and typechecking of explicit source batches. JVM compilation of a
limited subset, linked against the pinned historical runtime JARs. See
[README](README.md) and [docs/usage](docs/usage).

## Open decisions

- `LetExpr` lowering strategy (hoisting, helper method or lambda); decide during Phase 1.
- Whether the old backend's red tests are deleted now or with `ScalarLowering`
  in Phase 2.

## Recent

- 2026-12-03: Adopted the transformer-port direction. Rewrote `AGENTS.md`. Removed
  `PLAN.md`, `specs/`, `docs/history/` and `scripts/` (still in git at `d774f553`).
