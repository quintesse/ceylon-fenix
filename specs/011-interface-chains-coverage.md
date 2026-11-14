# M11 production acceptance coverage ledger

2026-11-13 pilot. Contract: [spec 011](011-interface-chains.md). Complete current
entry point: `specs/experiments/011-interface-chains/acceptance.py`. The default
`production.py` remains a legacy comparison runner. No historical probe changed.

| Old assertion / fixture | Current replacement or retained check |
| --- | --- |
| JDK 25 version, copied five-JAR distribution, fresh home, sanitized Java environment | Retained `production.py --retained-only`, unchanged assertions |
| Exact four-file canonical source, 25-line oracle, both argv orders | Retained canonical loop, unchanged |
| Class-directory and executable-JAR oracle, `java.base` only, ten class files and exact archive inventory | Retained canonical loop, unchanged |
| Generated source has two `extends`, thirteen default bodies | Retained generated-source assertions |
| Six exact source-map file/line/column/predicate checks | Retained `checks` table, unchanged |
| All nine nested binaries: no bridge/synthetic helpers, two physical extends, scalar descriptors | Retained `javap` inventory |
| Three inherited self methods preserve receiver identity | Retained external `Identity` reflection probe |
| Canonical declaration/member reversal, physical filename and package ordering | Retained `permuted` source copy and execution |
| Aliased formal/deep transport, disjoint chains, scalar/optional/reference/void methods | Retained `formal-deep` execution |
| Empty chain, actual overrides at depths, unused descendants | Retained `empty`, `depth-actuals` |
| Three physical source-file traversal orders, 25-level chain | Retained `file-order-0/1/2`, `long-chain` |
| Changing reads, saved values, lazy paths, receiver/argument/body and concatenation order | Retained `changing-effects` exact output |
| Receiver/argument/child getter/child method/class getter/class method exceptions prevent later effects | Retained six `throw-*` processes: exact stdout and exception stderr |
| Skipped getters never throw | Retained `skipped` execution |
| M14 initialization and M15 bound-reference positive replacements | Retained `eager-chain`, `m15-bound` |
| Every excluded family, four declaration/use/file variants, both argv orders | `M11AcceptanceTest.rejectedBatch`: 32 × 4 × 2 cases |
| Every semantic family, entry and declaration in separate physical files, both argv orders | Same JUnit method: 12 × 2 cases |
| Fixture parses; original-syntax/direct semantic/typed boundary trace | Same JUnit case, direct frontend check once per physical fixture (order0), logged boundary |
| Syntax rejection never reaches checker/bootstrap; no rejected batch reaches emitter/publication | Same invocation-local throwing seams as `ProductionAdmission` |
| No result artifacts/output/staging, located expected diagnostic origin, no accidental parse/lexer/semantic failure | Same API assertions per case |
| Stable frontend codes 350/600/9000/500 | Same per-family switch and assertion |
| CLI exit 1, empty stdout, error stderr, no Internal failure, no output/staging | Same `CompileCommand.run` per case with explicit streams; additionally requires numeric line/column |
| Actual source-launch exit/streams at syntax, semantic and typed boundaries | Retained three subprocess negatives: `block-getter-0`, `semantic-wrong-type`, `typed-no-implementor-0` |
| Inputs remain unchanged; no home repository or leaked staging | Retained final source/JAR byte checks and recursive staging/home checks; JUnit per-case staging checks |

All migrated source text is preserved verbatim in
`cli/src/test/resources/m11-negative-cases.txt` (declaration/use delimiters are
fixture metadata). Variants reproduce the old `use_only` rule for callable,
named and spread, including the otherwise-admitted declarations. Stable IDs:
`family/v{0..3}/order{0..1}`; semantic families have `v0` only. Physical filenames
remain `part0..2.ceylon`, or `entry.ceylon` and `part.ceylon` for semantic cases.
The valid entry is always physically present; each batch gets an independent
compiler invocation, so unrelated rejection families cannot mask each other.
The test lives in the CLI test source set so it can exercise `CompileCommand`,
and uses the JVM package to access the existing package-private fail-fast seams.
This introduces no production API, module dependency cycle or compiler hook.

Excluded families (all eight cases each): reabstract, multiple-parents,
passive-diamond, redundant-ancestor, resolved-diamond, covariant,
optional-refinement, block-getter, reference-getter, generics,
initializer-assert, unsupported-overridden, defaulted, empty-diamond,
multi-no-implementor, reabstract-formal, reabstract-no-implementor,
unsupported-no-implementor, nullable-getter, private, late, setter, super,
generic-method, sequenced-supplied, callable, named, spread, singleton,
superclass, typed-overridden, typed-no-implementor.

Semantic families (both orders each): competing-refinements, illegal-nondefault,
illegal-reopen, missing-actual, missing-formal, wrong-type, cycle, arity,
inaccessible, formal-body, immutable, aliased-nondefault.

The generated-binary collision inventory (all nine nested types as directories
and JARs), hostile dependency names/mutation and racing publication are retained
in `InterfaceChainCompilerTest`, without alteration. The ordinary full JUnit
gate also retains all existing source-launcher, missing/corrupt bootstrap,
missing dependency, processor/source-path and runtime/publication isolation
tests. These unique checks were never implemented by the repetitive M11 CLI
negative matrix and are not removed or replaced by the pilot.

The profiling/worker follow-up keeps this entire ledger active. The common
`M11AcceptanceTest` implementation is now abstract; `M11AcceptanceSingleTest`
executes all 280 IDs, or `M11AcceptanceShard0Test` / `M11AcceptanceShard1Test`
execute even/odd canonical inventory positions in separate JVMs. Full acceptance
validates the exact canonical ID set, uniqueness, shard assignment and distinct
process identity; no assertion or invocation is omitted. Named cases and source
text remain unchanged. Focused runs are known subsets and always labeled as
experiments, including a 280-case `--matrix-only` worker comparison without the
retained external phase. A complete aggregate requires that phase as before.
