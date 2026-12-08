# Roadmap

Future work is specified in prompts or added here. This is direction and pending
user decisions, not a numbered execution history. Current implementation and
measured compatibility are in [STATUS.md](STATUS.md).

## Decisions before publication

- **Versioning:** choose the Fenix product/compiler version and its relationship
  to the language module version; the current local build uses 0.1.0 and the
  preserved language metadata uses 1.3.4-SNAPSHOT.
- **Fenix coordinates:** choose group/artifact names for published compiler,
  runtime and plugin artifacts. The current development group is not a publication
  decision.
- **Gradle module mapping:** decide whether one Gradle project holds one Ceylon
  module or multiple modules, and how source sets/publications map to them.
- **Resolved version mismatch:** decide error, warning or ignore when a build
  tool selects a version different from module.ceylon. Also settle optional
  imports as compileOnly versus a feature variant. See
  [dependencies.md](docs/design/dependencies.md#open-questions).

## Later work and binary namespace findings

- **Decision pending: binary namespace (`com.redhat.ceylon` vs `org.eclipse.ceylon`).**
  Published Ceylon releases (1.3.3 and earlier, e.g. `org.ceylon-lang` on Maven
  Central) and third-party Ceylon libraries use `com.redhat.ceylon` package names
  in their class files, including the metadata annotations
  (`com.redhat.ceylon.compiler.java.metadata.Ceylon`) and every runtime class
  compiled code calls. The Eclipse import (first commit 2017-12-07) renamed
  everything to `org.eclipse.ceylon` with no compatibility code, and no Eclipse
  Ceylon release is known to have been published. So Fenix currently cannot
  read or run any published Ceylon binary. The user leans towards going back to
  the original `com.redhat.ceylon` names for everything that appears in compiled
  output, so published artifacts just work. Points to settle then:
  - scope: only binary-visible names (the runtime support packages in
    `ceylon.language`, metadata annotations, and whatever runtime/model names
    compiled code or the runtime loader references) or the whole codebase;
  - Current Java module names (`org.eclipse.ceylon.model`, `.common`);
  - Java-level ABI differences between Fenix output and 1.3.3 binaries
    (signatures, bridges, naming) and whether old binaries run unchanged;
  - the `ceylon.language` version those binaries import (1.3.3) versus Fenix's,
    i.e. the version-mismatch question in the dependency design;
  - any naming or trademark considerations in using `com.redhat` names.

  Findings from the 2026-12-08 discussion:
  - Runtime types that appear in `ceylon.language`'s own public signatures fix
    the binary format. `TypeDescriptor` is a parameter of practically every
    generic constructor and method (e.g. `Array(TypeDescriptor $reifiedElement, ...)`;
    356 references in the native Java alone), and JVM method calls bind to the
    exact parameter types. Delegating copies under the old package names
    therefore work only for static utility methods, not for such types: old
    code calling `ceylon.language` would hit `NoSuchMethodError`. There can be
    only one name for these types.
  - Realistic options:
    1. `com.redhat.ceylon` names for the binary-visible runtime: published
       binaries load and link unchanged (remaining Java-level ABI differences
       to be tested); permanently tied to Red Hat's namespace.
    2. Neutral names chosen once, plus relocation of old JARs
       (`com/redhat/ceylon/...` → new names in their class files, as Maven
       Shade/jarjar do): automatic in the Gradle plugin via an artifact
       transform, and a `ceylon` subcommand for one-off conversion. Published
       originals are not used unchanged.
  - Neutral naming caveat: avoid `ceylon.*` package names (the namespace of
    Ceylon modules; `ceylon.runtime` was a legacy module name). A
    language-owned domain name such as `org.ceylonlang.runtime` /
    `org.ceylonlang.metadata` (after ceylon-lang.org, historical Maven group
    `org.ceylon-lang`) avoids clashes.
  - Reading both annotation namespaces is easy, but cannot be gated by the
    binary version: Red Hat 1.3.x and Eclipse 1.3.4 both write major 8. With
    option 2, relocated JARs carry the new names and need no special reading.
  This must be decided **before Fenix publishes any artifacts**, since every
  published artifact fixes the namespace in its class files. Until then, keep
  the binary-visible names as they are and do not add new binary-visible
  `org.eclipse.ceylon` names beyond what is needed. (A check of reading
  Eclipse-era 1.3.4-SNAPSHOT binaries was considered and dropped: such
  binaries exist only as local builds.)
- **Fenix publishing and build-tool plugins**: publish Fenix's own artifacts,
  then a Gradle plugin and a Maven plugin, per [dependency design](docs/design/dependencies.md). Waits for the
  user's decisions on Fenix's coordinates and version and on how many Ceylon
  modules a Gradle project holds.
- **JavaScript backend (Phase 6, next)**: port `ceylon-eclipse/compiler-js` and
  `language/runtime-js`; Node and browsers from the start, faithful CommonJS/AMD
  format first, npm packaging. Design, naming rule and plan (J1–J6):
  [docs/design/js-backend.md](docs/design/js-backend.md).
- **Installation channels**: e.g. SDKMAN, using `ceylon-eclipse/dist/sdkman.sh`
  as a reference for how Ceylon was published there.
- **Editor support**: a language server on the typechecker. The formatter
  (`ceylon format`) and `ceylon-ide-common` (completion, quick fixes) live in
  separate legacy repositories and are candidates to port then.
