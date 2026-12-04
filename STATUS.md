# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Task 4 of [agent-tasks.md](docs/design/agent-tasks.md): wire the transformer
pipeline and LetExpr lowering; compile and run its four acceptance programs.
Task 3's minimal runtime launcher is verified; the ported codegen is unchanged
and remains separate from `CeylonJvmCompiler`.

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
| Task 3 runtime launch tests | 2 pass, 0 fail; fresh JVMs, empty/nonempty process arguments, three authenticated runtime JARs |
| Full suite after Task 2 | 815 tests: 742 pass, 73 fail; identical failing test names |
| Full suite after Task 3 | 817 tests: 744 pass, 73 fail; identical failing test names |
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

A hand-written legacy-style run_ compiles with stock javac and runs using only
the pinned language/common/model JARs. Its main stores arguments and calls run;
no module/metamodel launcher is needed for these operations. The 77-line
"Runtime launch" section in transformer-backend.md records the runtime evidence,
Task 4's D2 model paths and the proposed model-based D3 receiver fix.

Full suite (`.\gradlew.bat test --offline`): 174 typechecker passes (up-to-date);
JVM 449 pass / 49 fail; CLI 121 pass / 24 fail. Task 3 took 7m 53s and exits
nonzero for the same 73 failures as Task 2's final run; no new failing names.

## Typechecker inputs still needed

- Register checked `Modules` and a `TypeFactory` bound to a checked package in
  the codegen `Context`; provide the source JavaFileObject and Ceylon LineMap.
  Fenix supplies checked trees, Units and the source language model already;
  PhasedUnit/module-manager/javac scope objects are no longer required.
- Supply JDK/dependency models (Task 4's minimum is under Open decisions),
  `ceylon.language.serialization` (`Reference`/`Deconstructor`), compiler-runtime
  `Getter*` models for indirect attributes/local getter wrappers, and Java
  annotation proxy/container information. Current platform
  models cover selected Java APIs; imported mirrors have no classfile loader.
  Missing lookups fail explicitly (D2); ordinary classes also dereference a
  missing Serializable model. Getter/serialization models are not needed by
  Task 4's four basic programs.
- Run the compiler-specific pre-passes in legacy `loader/CeylonEnter` order:
  EE/unsupported/annotation declarations; boxing declarations/small declarations/
  annotation models; then native checking, boxing, small, deferred, definite
  assignment, type-parameter capture and interface processing. Fenix's semantic
  pipeline does not run these. CeylonTransformer/CeylonVisitor already pair
  getters/setters and assign labels/local names.

## Open decisions

- `LetExpr` lowering strategy (hoisting, helper method or lambda); decide in Task 4.
- D2 blocks Task 4's class and range loop. Smallest proposed fix: project the
  JDK 25 `java.lang.Iterable<T>` interface and `java.io.Serializable` marker
  from stock javac's `Elements`/`Types` (reuse the JavaSymbolReader/
  TrustedPlatformModel approach), preserving Java declaration kind and generic
  parameter metadata; register java.base/packages in checked Modules and import
  it where TypeFactory needs package visibility. These paths need no Java members
  or java.util.Iterator model. No full classfile loader or language API change.

D3 stays deferred: qualify generic calls from invocation/delegate/setter models,
including generated static owners and instance/outer/companion receivers;
design only in Task 3.

## Recent

- 2026-12-04: Completed Task 3: minimal launcher verified against three pinned JARs, focused 2/0, full 744/73 (same failures); documented D2's Iterable/Serializable blockers and D3 receiver design; codegen unchanged; next Task 4.
- 2026-12-04: Completed Task 2: imported 92 codegen + 39 helper files, adapted 53 and deleted 2; 3 Deferred entries; compile succeeds, focused 54/0, full 742/73 with unchanged failures; next Task 3.
