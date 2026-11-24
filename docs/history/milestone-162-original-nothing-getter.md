# M162 original `nothing` getter

## 2026-11-24 implementation

[Spec 162](../../specs/162-original-nothing-getter.md) adds one
complete original Ceylon unit to application execution. Bootstrap
verifies the existing 858-byte resource before parsing and retains
its text with the invocation's checked getter and assertion. A
resolved read or named import selects that declaration by identity.
Lowering emits one private computed accessor, including when an
import is unused. The accessor runs on every evaluation.

The source assertion path takes the selected unit's verified text
and builds its failure message from the checked description and
condition. A terminal, checked `false` assertion raises the
original AssertionError directly. The application source map
retains both the pinned assertion and the individual read. An
application source label identical to the bootstrap label receives
a separate `user:` origin, and its text cannot replace the original.

The same accessor path lowers an ordinary immutable top-level
`Nothing` block getter ending in a supported throw or literal-false
assertion. Source getters with other result types and unsupported
bottom block shapes still receive located diagnostics before
publication. Stored initialization continues to use the separate
first-access path.

The bundled source SHA-256 is
`4a3eb129d7c7ae28d59485a1705cb31b23f3188ee1073bc89c93e7841969282b`.
The unchanged file and upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` resolve to Git blob
`f794436970a85c5b3d5ab5b864b4bf1df6021cdf`. The sibling checkout
was consulted only for this provenance comparison. The original
AssertionError owner is an existing dependency in both packaging
modes.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :jvm:test --tests '*JvmCompilerTest' --tests '*ConditionalExpressionCompilerTest' :cli:test --tests '*CompileCommandTest.originalNothingGetter*' --tests '*CompileCommandTest.corruptBootstrap*' --tests '*CompileCommandTest.nothingResults*' --tests '*CompileCommandTest.linkedAssertedRanking*' --offline --no-build-cache --console=plain --max-workers=4
~~~

The filtered command passed 44 JVM and four CLI cases and reused the
three passing bootstrap cases from the preceding filtered invocation.
Early checks corrected the assertion token expectation to distinguish
the literal description on line 20 from the condition on line 21.
The uncaught-read comparison uses the platform line separator because
the CLI harness preserves program stderr.

The embedded class directory and ordering-linked JAR printed exactly
`ok`, `cleanup` and `false` under `java.base`, with exit 0 and empty
program stderr. The linked JAR inventories no overlapping runtime
class owners, and the ordering JAR contains AssertionError. The
embedded classes contain their own AssertionError owner. A separate
direct unaliased read exits 1 with the original failure class and
exact message. The maps identify the read at application line 2,
column 51 and the original condition at line 21, column 13.

The JVM test uses the original display name for an application
source, an unused alias import and a source homonym. It verifies
the original accessor's assertion IR and separate application
origin, runs a renamed assertion getter and a homonymous explicit
throw getter, and rejects unsupported getter shapes transactionally.
A CLI probe changes one byte of the original resource without
changing its length. Bootstrap rejects the pin before publication.

The staged builder reproduced the four previously approved runtime
products byte for byte.

| Runtime product | SHA-256 |
| --- | --- |
| Minimal | `25339f258b93479f1781ee52bc4e8c6ff3ea10b75770ae44be26f4f0aca4ed55` |
| Boxed Integer | `10a9c7c9541aa606213601bed4ccd4e8135daf16ef0f6ab42c4ab1076b11a69f` |
| Boxed Comparison | `5a95b2112bc53e84d0be218ec6f1bdb93d9de074efa7dade1be7a84705b6dd41` |
| Boxed ordering | `65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b` |

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder build/m162/minimal.jar
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer build/m162/boxed.jar
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-comparison build/m162/comparison.jar
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-ordering build/m162/ordering.jar
~~~

Local validation outputs are under `build/m162/`.

## 2026-11-24 completion validation

The fresh offline suite passed 647 tests in 571.9499044 seconds,
with exit 0 and zero failures, errors or skips. All 645 M161 test
identifiers remain. The 620-input before and after manifests match
SHA-256 `33c38e4207a563efd9502a3eda73e2fe57765130dff0f70733f33eb719a674de`.
[Command, environment and coverage](development-feedback.md#2026-11-24-m162-original-nothing-getter)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M162. The reviewer matched
the 620 frozen inputs, specification and provenance record and
reused the 647-test completion evidence. The original source
matched the pinned upstream blob, and all four runtime JAR
digests matched the approved products.

An independent renamed import, direct argument and source homonym
probe ran embedded and ordering-linked under `java.base`. Both
runs exited 0 with empty stderr and printed `true`, `left`,
`cleanup`, `false`, `source homonym` and `source caught` in that
order. The embedded output carried AssertionError, and the linked
application JAR had no overlapping runtime class entries. Source
maps retained line 21, column 13 of the original condition and
separate application read locations. A nullable return and a
getter with a shadowed `false` were rejected before publication.
The probe sources and results are under `build/m162/review-round-1/`.

Closure matched the staged input blobs, specification and
provenance record to the independently approved candidate.

## 2026-11-24 batch reassessment

M161 and M162 close the approved batch. M161 supplied abrupt
completion in typed application expressions. M162 adds one
complete original Ceylon unit, `nothing.ceylon`, to application
execution and relies on the existing AssertionError implementation.
Embedded and linked execution retain the getter body in the
application. Standalone getter publication remains deferred until
a separate consumer requires it. The next milestone remains a
planning decision.
