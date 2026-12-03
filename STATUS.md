# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Task 3 of [agent-tasks.md](docs/design/agent-tasks.md): establish the historical
runtime's launch requirements. Task 2's codegen import compiles; it is not wired
into `CeylonJvmCompiler`. No Task 3 work has started.

## Numbers

| Measure | Value |
| --- | --- |
| Java tree factories covered | 46 / 46 direct factories, plus Import, Continue and four visitor-only factories |
| Named Symtab type expressions | 145 (Task 2 adds direct `syms.ceylonLazyIterableType`) |
| Files imported | 131 Java files: 92 codegen (79 top-level + 13 recovery), 39 supporting helpers |
| Codegen files changed vs. original | 45 adapted, 45 byte-identical, 2 deleted (ClassWriter/FileObject fork wrappers) |
| Supporting files changed vs. original | 8 adapted/extracted, 31 byte-identical; 3 additional Fenix-owned adapters |
| Deferred entries | 3, listed at the end of [javac-surface.md](docs/design/javac-surface.md) |
| Task 2 focused tests | 54 pass, 0 fail (5 new adaptation tests + 49 shim/printer tests) |
| Full suite before Task 2 | 810 tests: 737 pass, 73 fail |
| Full suite after Task 2 | 815 tests: 742 pass, 73 fail; identical failing test names |
| Legacy corpus cases compiling / running (new backend) | not measured yet; runner is Task 5 |
| CLI program tests passing (29 programs) | new backend: 0 · old backend: not measured separately |
| `ceylon.language` files compiled by Fenix | 0 (runtime comes from the pinned 1.3.4 JARs) |

## What works today

All retained codegen and recovery files compile against the Fenix Java trees.
Semantic javac Symbol/Type queries use qualified syntax or checked Ceylon model
declarations. Source positions survive named-type construction and constructor
body copies. Javac writer, target/options, repository and archive plumbing are
removed. Provenance and the GPLv2/Classpath license are in `IMPORTS.md` and `licenses`.

`JavaPrinter` is unchanged. The shim only adds the missing LazyIterable type
field, with coverage. `ScalarLowering`, `ScalarIr` and `JavaEmitter` are unchanged;
the existing compiler/CLI still use them. LetExpr lowering remains Task 4.

Full suite: 174 typechecker passes; JVM 447 pass / 49 fail; CLI 121 pass / 24 fail.
Task 2 full runs took 7m 35s and 6m 3s (final committed source). Failing test
identities match the Task 1 final log; the command exits nonzero for those failures.

## Typechecker inputs still needed

- Register checked `Modules` and a `TypeFactory` bound to a checked package in
  the codegen `Context`; provide the source JavaFileObject and Ceylon LineMap.
  Fenix supplies checked trees, Units and the source language model already;
  PhasedUnit/module-manager/javac scope objects are no longer required.
- Supply complete JDK/dependency models, `ceylon.language.serialization`
  (`Reference`/`Deconstructor`), compiler-runtime `Getter*` models for late
  attributes, and Java annotation proxy/container information. Current platform
  models cover selected Java APIs; imported mirrors have no classfile loader.
  Missing lookups fail explicitly (Deferred D2).
- Run the compiler-specific pre-passes in legacy `loader/CeylonEnter` order:
  EE/unsupported/annotation declarations; boxing declarations/small declarations/
  annotation models; then native checking, boxing, small, deferred, definite
  assignment, type-parameter capture and interface processing. Fenix's semantic
  pipeline does not run these. CeylonTransformer/CeylonVisitor already pair
  getters/setters and assign labels/local names.

## Open decisions

- `LetExpr` lowering strategy (hoisting, helper method or lambda); decide in Task 4.

No Task 2 blockers. Deferred work is explicit: Java output position mapping,
unavailable checked models, and model-derived receivers for unqualified generic
invocations. No javac semantic emulation was introduced.

## Recent

- 2026-12-04: Completed Task 2: imported 92 codegen + 39 helper files, adapted 53 and deleted 2; 3 Deferred entries; compile succeeds, focused 54/0, full 742/73 with unchanged failures; next Task 3.
