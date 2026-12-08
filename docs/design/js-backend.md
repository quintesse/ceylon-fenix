# JavaScript backend

Status: agreed direction (2026-12-08), not yet implemented. Phase 6 in
ROADMAP.md. Read together with [dependencies.md](dependencies.md), whose
principles (no module repository, `module.ceylon` as the source of truth, one
kind of dependency, build tools resolve and Fenix validates) apply here with
npm in the role Maven plays on the JVM.

## Decisions

1. **Node and browsers from the start.** Both are supported and tested from
   the first working version.
2. **Faithful port first.** Keep the legacy module format (a CommonJS/AMD
   wrapper). Adding or switching to ES modules is a later, separate step.
3. **npm replaces the module repository.** Every compiled Ceylon module is an
   npm package; npm (or another JS package manager) resolves dependencies and
   Node loads them from `node_modules`.

## The legacy backend

Source: `ceylon-eclipse/compiler-js` and `ceylon-eclipse/language/runtime-js`.

- **Compiler**: about 58 main Java files (~24K lines). Core is
  `GenerateJsVisitor` (~4,100 lines) with generators for classes, invocations,
  comprehensions, conditions, try/catch, destructuring, serialization and
  metamodel support, plus `loader/` (JSON model loading and writing) and
  `util/`. It works directly on the typechecker AST and model; it never used
  javac. Dependencies: typechecker and model (present in Fenix), the legacy
  tool framework (ported to Fenix in Task 19), and the CMR (about 40 imports;
  to be removed, as on the JVM side).
- **Output per module**: one `.js` file wrapped as
  `(function(define){ define(function(require, exports, module){ ... }) })`,
  working as CommonJS (Node) and AMD (browsers via require.js), plus a
  `-model.js` file holding the module's Ceylon metadata as JSON (the JS
  counterpart of the `@Ceylon` annotations). Modules load each other with
  `require`. The legacy compiler also generated an npm `package.json`
  (`util/NpmDescriptorGenerator`).
- **Language module**: `runtime-js` holds about 870 files, mostly native JS.
  `Stitcher` merges them with the compiled `ceylon.language` sources into one
  `ceylon.language.js`, in the order given by `runtime-js/MASTER.txt`; native
  declarations are looked up by file name conventions documented in
  `runtime-js/README.md`.
- **Tools**: `CeylonCompileJsTool`, `CeylonRunJsTool` (starts `node` with
  `NODE_PATH` pointing into the repository layout and a wrapper `require`),
  `CeylonTestJsTool`.
- **Tests**: Java unit tests in `compiler-js/src/test`; more importantly the
  language suite in `language/test` is shared between backends and is the main
  acceptance measure on JS as well.

## Packaging and naming

Each compiled module becomes an npm package with a generated `package.json`
(port of legacy `NpmDescriptorGenerator`): name, version, description/license/
authors from module annotations, `dependencies` and `optionalDependencies` from
imports (JVM-only native imports omitted), `main`, and `files`.

**npm package name.** npm scopes (`@scope/name`) belong to one npm account or
organization, so third-party modules cannot publish under an official scope.
Rule (matching the legacy generator where it had one):

1. Default: the npm name is the Ceylon module name, unscoped:
   `com.example.foo` → `com.example.foo`. Reverse-domain module names keep this
   unique in practice, as on the JVM.
2. Explicit override in the module descriptor, using the same group/artifact
   declaration that sets Maven coordinates. The legacy generator mapped group
   plus artifact to `@group/artifact`; check that npm accepts the scope
   (scopes are npm user/organization names; dots may not be allowed) and define
   the mapping or a clear error.
3. Official modules: `ceylon.*` publish as `@ceylon/*`, and an import of
   `ceylon.collection` resolves to `@ceylon/collection` by a small built-in
   rule. The unscoped `ceylon.*` names should be reserved on npm.
4. npm names are lowercase only: define the mapping or a clear error for
   module names npm rejects.

**Resolution does not depend on the npm name.** The generated `package.json`
records the Ceylon identity explicitly (for example
`"ceylon": { "module": "com.example.foo", "version": "1.0" }`), next to the
`-model.js` metadata. An import matches an installed package by Ceylon module
name or by npm name. A package with Ceylon metadata is a Ceylon module;
anything else is plain JavaScript, used through `dynamic` blocks or legacy
`npm:` imports (accepted, as `maven:` is on the JVM).

## Browsers

Two ways of running in a browser, both tested:

1. **Direct AMD loading**: compiled modules loaded in a page via require.js,
   as legacy supported. Tested automatically with a headless browser
   (Playwright with Chromium).
2. **Bundled**: an application bundled from npm packages with a bundler
   (e.g. esbuild, Vite or webpack). CommonJS packages should mostly work; one
   bundler test confirms it.

## Plan (Phase 6)

Same working rules as earlier phases: port faithfully, keep ported files close
to the original, generic fixes only, commit per step, all suites green.
Prerequisite: Node.js (current LTS) on the development machine and in WSL;
record the version in docs/development.md.

- **J1 Investigation.** Complete this document with what is still unknown:
  exact output layout, `-model.js` format and versioning, how `run-js` resolves
  modules, every CMR use in `compiler-js`, which legacy tests exist and how the
  language suite was run on JS. No code changes beyond notes.
- **J2 Compiler port.** Copy `compiler-js` with provenance, port it onto
  Fenix's typechecker, model and tool framework, remove the CMR (explicit
  inputs, as on the JVM). Exit: a hello world compiles and runs on Node with
  explicitly given module paths, against the legacy-built language module if
  needed for bootstrapping.
- **J3 Language module.** Copy `runtime-js`, port `Stitcher`, build
  `ceylon.language.js` and its model from the Fenix `language` subproject.
  Exit: hello world runs on Node against the Fenix-built language module.
- **J4 Language suite on JS.** Run the shared language suite on Node and in a
  headless browser (AMD); then the JS-capable SDK modules (at least
  `ceylon.collection` with its own tests via `ceylon.test` on JS). Progress
  measure: assertions/failures per group, compared with the JVM results.
- **J5 Commands and packaging.** `ceylon compile-js`, `ceylon run-js`,
  `ceylon test-js` in the distribution; generated `package.json` with the
  naming rule above; resolution from `node_modules` instead of a repository
  layout; a bundler test; POSIX verification.
- **J6 Interop.** `native("js")`, `dynamic` blocks, npm dependencies without
  Ceylon metadata, mixed Ceylon/JS projects.

## Open points

- npm scope rules for the group/artifact override (rule 2 above).
- Whether `run-js` should install nothing and only use an existing
  `node_modules`, mirroring the JVM rule that tools never download.
- ES modules: when, and whether as an option or a replacement.
- Publishing to npm belongs with the JVM publishing decisions in ROADMAP.md
  (coordinates, versioning, binary namespace does not apply to JS).
