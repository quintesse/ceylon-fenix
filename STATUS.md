# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Task 2 of [agent-tasks.md](docs/design/agent-tasks.md): import the legacy
codegen, adapt its imports and remaining semantic/infrastructure dependencies,
and compile it inside `jvm` against the Java tree shim. Keep the full suite
no worse than the measured baseline.

## Numbers

| Measure | Value |
| --- | --- |
| Java tree factories covered | 46 / 46 direct factories, plus Import, Continue and four visitor-only factories |
| Named Symtab type expressions | 144 / 144 (308 codegen uses) |
| Task 1 focused tests | 49 pass, 0 fail |
| Full suite before Task 1 (measured) | 761 tests: 688 pass, 73 fail |
| Full suite after Task 1 (measured) | 810 tests: 737 pass, 73 fail (same failing tests) |
| Legacy corpus cases compiling / running (new backend) | not measured yet; runner is Task 5 |
| CLI program tests passing (29 programs) | new backend: 0 · old backend: not measured separately |
| `ceylon.language` files compiled by Fenix | 0 (runtime comes from the pinned 1.3.4 JARs) |

## What works today

The Fenix-owned Java tree shim and printer compile and execute synthetic Java
through `IsolatedJavac`. The [javac surface inventory](docs/design/javac-surface.md)
records all factories, imports, named types and remaining Task 2 adaptations.
`LetExpr` is represented and rejected clearly until Task 4 lowers it.

Ceylon parsing, typechecking and JVM compilation still use the old backend.
Its existing failing tests remain for Task 7; the three old backend files are
untouched. See [README](README.md) and [docs/usage](docs/usage).
Full suite: baseline 10m 17s (above ten minutes); final 6m 2s. Existing failures
are unchanged: 49 JVM and 24 CLI; typechecker has 174 passes.

## Open decisions

- `LetExpr` lowering strategy (hoisting, helper method or lambda); decide in Task 4.

No Task 1 blockers. Semantic Symbol/Type and compiler infrastructure adaptations
are inventoried for Task 2.

## Recent

- 2026-12-04: Completed Task 1 shim/printer: 46/46 factories, 144 types, 49 new tests; full suite 737 pass / 73 existing fail; next Task 2.
