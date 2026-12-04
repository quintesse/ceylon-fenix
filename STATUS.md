# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

**Phase 1 complete.** Next: Task 5 of
[agent-tasks.md](docs/design/agent-tasks.md), the legacy corpus runner.
Task 3 review approved. Task 4's four programs compile through
`TransformerJvmCompiler` and run against the three pinned runtime JARs.
The CLI and `CeylonJvmCompiler` still use the existing backend until Task 7.

## Numbers

| Measure | Value |
| --- | --- |
| Java tree factories covered | 46 / 46 direct factories, plus Import, Continue and four visitor-only factories |
| Named Symtab type expressions | 145 |
| Files imported | 133 Java files: 92 codegen (79 top-level + 13 recovery), 41 supporting helpers |
| Codegen files changed vs. original | 46 adapted, 44 byte-identical, 2 deleted (ClassWriter/FileObject fork wrappers) |
| Supporting files changed vs. original | 9 adapted/extracted, 32 byte-identical; 4 additional Fenix-owned adapters |
| Deferred entries | 4, listed at the end of [javac-surface.md](docs/design/javac-surface.md) |
| Task 4 focused tests | 14 pass, 0 fail: 4 acceptance programs, 7 LetExpr behavior tests, 3 generic JDK projection tests |
| Full suite baseline after Task 3 | 817 tests: 744 pass, 73 fail |
| Full suite after Task 4 | 831 tests: 758 pass, 73 fail; identical failing names |
| Legacy corpus cases compiling / running (new backend) | not measured yet; runner is Task 5 |
| CLI program tests passing (29 programs) | new backend: 0 · old backend: not measured separately |
| `ceylon.language` files compiled by Fenix | 0 (runtime comes from the pinned 1.3.4 JARs) |

## What works today

`TransformerJvmCompiler` wires checked Modules/TypeFactory, the legacy capture
and codegen pre-passes with batch barriers, transformers, LetExpr lowering,
JavaPrinter, stock in-process javac and OutputPublication. Codegen errors cannot
publish recovery stubs as successful programs. Native language headers resolve
to owners in the authenticated pinned runtime. The generated ordinary mains
store arguments and call the entry; no module/metamodel launcher is needed here.

Four acceptance programs pass in fresh JVMs: hello world; function arithmetic
plus string template; class with constructor/initialized attributes and a method;
inclusive range loop. No program reaches D3, which remains deferred.
`ScalarLowering`, `ScalarIr`, `JavaEmitter` and the CLI are unchanged.

D2 decision implemented: generic on-demand java.base type-header projection
through public stock javac Elements/Types, with class/interface kind, invariant
unreified parameters, recursive bounds, generic/enclosing supertypes and wildcard
variance. Headers are cached and registered in java.base/packages, imported by
the application, and queried by CeylonModelLoader/TypeFactory. No type allowlist
or per-type adapters; methods/fields fail with `Fenix: D2 ...`. Full model-loader
port over javax.lang.model mirrors is explicitly planned for Phase 3.

LetExpr decision implemented: conservative statement hoisting where evaluation
order permits, private static/instance helpers with explicit local arguments
elsewhere; no lambdas. D4 records helper extraction limits (writes to enclosing
local bindings and unavailable result types). The acceptance programs currently
emit no LetExpr; separate stock-javac compile/run tests verify the pass.

Full suite (`.\gradlew.bat test --offline`): 7m 31s, nonzero for exactly the
same 73 failing names as Task 3. Typechecker: 174 pass (up-to-date); JVM:
463 pass / 49 fail; CLI: 121 pass / 24 fail. No new failures.

## Remaining model inputs

Full JDK/dependency members, non-java.base models, serialization
Reference/Deconstructor, compiler-runtime Getter models and annotation
proxy/container loading remain deferred. Phase 3 owns the full model loader.
D1 printed-position mapping and D3 model-derived generic receivers remain deferred.

## Open decisions

None. D2 and LetExpr are resolved; D3 was not reached by Task 4.

## Recent

- 2026-12-04: Completed Task 4/Phase 1: four transformer programs run, generic D2 headers and hoisting/helper LetExpr pass implemented, focused 14/0, full 758/73 in 7m 31s (same failures); next Task 5.
- 2026-12-04: Task 3 approved: minimal launcher verified against three pinned JARs, focused 2/0, full 744/73 (same failures).
