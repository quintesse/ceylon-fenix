# M157 standalone Comparable runtime

## 2026-11-24 investigation and implementation

[Spec 157](../../specs/157-standalone-comparable-runtime.md) projects
the checked original Comparable interface into the boxed ordering
product. The bootstrap already pinned and verified the complete
Comparable unit. The builder checks that unit and Comparison in one
model, lowers the interface with the existing source declaration and
method paths, and binds its Comparison references to the standalone
case owners. It uses the established erased Object parameter carrier.
No original source or native runtime resource was changed.

The stage verifies the established Comparison payload fingerprints,
the exact additional Comparable class and the public method shapes.
The same build from the CLI and public Java API produces identical
archives. The archive records capture the source and entry digests
and the omitted metadata and bounds. Missing and modified inputs
are rejected before staging and an existing destination is preserved.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingOrModified*' :cli:test --tests '*CompileCommandTest.builds*SliceAndRunsSeparateJavaConsumer' --offline --no-build-cache --console=plain --max-workers=4
~~~

Three JVM and four CLI tests passed. A separate javac invocation
built the Java ordering consumer with only the product on its
classpath and empty source and module paths. A fresh Java process
limited to `java.base` checked the twelve default results, one
compare call per default, argument identity, virtual override and
explicit default dispatch, and same-loader Comparison identities.
The builder tests also checked the exact inventory and omitted
metadata, and rejected missing and same-sized modified source bytes.

The staged builder produced the following SHA-256 digests.
The first three match the staged M151 artifacts byte-for-byte.

| Product | SHA-256 |
|---|---|
| Minimal | `25339f258b93479f1781ee52bc4e8c6ff3ea10b75770ae44be26f4f0aca4ed55` |
| Boxed Integer | `10a9c7c9541aa606213601bed4ccd4e8135daf16ef0f6ab42c4ab1076b11a69f` |
| Boxed Comparison | `5a95b2112bc53e84d0be218ec6f1bdb93d9de074efa7dade1be7a84705b6dd41` |
| Boxed ordering | `5ba025c93bc7f4e203560486724bff7eb4dca7148db924dacb1f078f0cfa40c8` |

`jdeps --recursive --print-module-deps` printed `java.base` for
the ordering JAR. Its Comparable disassembly has one virtual
interface call per default. The existing application linker
rejected the ordering JAR with exit 2 and no output. Artifacts,
disassembly and probe outputs are under `build/m157/`.

## 2026-11-24 completion validation

The fresh offline suite passed 639 tests in 538.4104397 seconds with
exit 0 and zero failures, errors or skips. The matching 615-input
manifests have SHA-256
`de8f96a4f1dcd5fea6562f178a7d3cdf7ea9a90868a9f1b76482495f762e7113`.
All 637 M156 test identifiers remain. The JVM and CLI each add one
case to the runtime builder families.
[Command, environment and coverage](development-feedback.md#2026-11-24-m157-standalone-comparable-runtime)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M157 against `00cf932`. The
reviewer verified the 615 frozen inputs and reused the 639-test
completion result. A fresh staged build reproduced the ordering
JAR digest, the exact inventory and the earlier three product bytes.
The JAR depends on `java.base`. The application compiler rejected the
provisional ordering JAR with exit 2 and no publication.

A separately compiled Java probe ran the four defaults in two
isolated defining loaders. Each default passed the checked argument
to one virtual comparison and propagated the original
OverflowException instance. Each loader used its own canonical
Comparison cases. The sources and outputs are in
`build/m157/review-round-1/`. Closure matched the staged inputs to
the approved candidate.
