# M189 original language descriptors

## 2026-11-25 Implementation

Starting from `6db252f261d0c810b228a27115cb5ae9ec466db3`, the trusted
builder checks byte pins, parses and interprets literals, validates module
coordinates, the JVM import, package names and visibility, and emits a new
properties record in the descriptor-bearing successor to the M188 product.
The existing compiler admission path checks the entire successor payload
against the inherited M188 class pins and the three descriptor resource
changes. Ordinary source batches continue to reject module and package
descriptors before semantic analysis.
[Scope](../../specs/r4-language-descriptors-proposal.md) ·
[Import provenance](../../IMPORTS.md#m189-language-module-and-package-descriptors) ·
[Usage and format](../usage/jvm-language-library.md#build-the-descriptor-bearing-language-library)

## 2026-11-25 Focused and clean validation

The focused builder, checker and combined CLI cases passed. They read the
descriptor resource using `Properties.load(Reader)`, ran the packaged map
and List prefix witnesses, and tested missing, modified and misplaced
descriptor sources, inconsistent declarations and a modified artifact.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageDescriptorsTest' :jvm:test --tests '*rejectsMissingModifiedAndMisplacedLanguageDescriptorsBeforeStaging' :cli:test --tests '*invokesOriginalMapsAcrossIndependentLibraries' --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*TypecheckCommandTest.copiedDistributionChecksSourcesAndPackagedInventory' --offline --console=plain --max-workers=4
~~~

The first clean run exposed the copied distribution's old source count of
201. The updated assertion accounts for the seven descriptors by exact path
and reconciles the other 201 resources with the existing 200-unit ordinary
manifest and `impl/bases.ceylon`. The focused inventory rerun passed.

The final clean offline wrapper exited 0 in 468.1182339 seconds with all
681 tests executed freshly. The 747 frozen inputs matched before and after
at manifest SHA-256
`b90644776cc2e4760d80393c3b70698b384db19f7b2b3cbf99b23e9c7c07bf60`.
The runtime growth review found no threshold crossings.
[Timed validation and coverage](development-feedback.md#2026-11-25-m189-language-descriptors-clean-validation)

## 2026-11-25 Isolated replay

The isolated checkout used the 747 frozen files with no sibling legacy
checkout. All 15 staging tasks executed offline. Its descriptor-bearing
runtime is byte-identical to the main checkout's, at SHA-256
`4a7bce448e41d4c81a30c321c07cd8a294a0c7cefda3917394c1bf6fc2bb1849`.
All 107 indexed payload entries match the 108-entry JAR. The predecessor
M188 runtime reproduced byte for byte at SHA-256
`33a24a55bbd642ec83759123625675df57e6204d0f5823e0bc39e57b651e9738`
and passed the combined application oracle using the current compiler.
All 83 class entries match the M188 payload. The resource differences
are the descriptor record, entry index and provenance.

A standalone Java reader using only `java.base` recovered
`ceylon.language/1.3.4-SNAPSHOT`, `maven:org.ceylon-lang`, the declared
`java.base/7` JVM import and its resolved `jrt:/java.base` URI. It
reported all six packages, with only `ceylon.language.impl` private,
the three `Metamodel` tags and the `Serialization` tag and `1.2.0`
since annotation. The provenance record reconciles with all seven
unchanged upstream files.

Both checkout builds matched the 46-line Ceylon application and
four-line Java observer oracles with explicit classpaths,
`-Xverify:all` and only `java.base`. Jdeps also found only
`java.base`. The compiler refused JARs with altered or stripped metadata
before publication. The replay retained the owner, bytecode and
unsupported List carrier checks. Raw differences in the separate
producer and consumer libraries are confined to the six known
checkout path fields documented in M188.

~~~powershell
python build/m189/reproduce.py build/m189/completion/inputs-before.json --output build/m189/replay
~~~

The per-entry inventories, reader output, execution logs, rejection
diagnostics and JAR digests are in `build/m189/replay/products/`.

## 2026-11-25 Independent round 1 and closure

Independent review approved all 747 frozen inputs at manifest SHA-256
`b90644776cc2e4760d80393c3b70698b384db19f7b2b3cbf99b23e9c7c07bf60`.
The reviewer confirmed the passing 681-test clean run, preservation of
the 678 earlier cases, absence of timing threshold crossings and the
matching isolated replay. A fresh build with Turkish locale and the
`Pacific/Auckland` timezone reproduced the same artifact. Removing
or altering the original module descriptor in the staged distribution
failed before publication. Ordinary descriptor rejection matched M188,
and the application and observer oracles matched on the independent
artifact. The independent inputs and logs are in
`build/m189/independent-6ctmkqhh/`.

M189 is closed within the approved original-descriptor scope. The next
approved step is M190 explicit artifact registration and lookup.
[Current R4 gate audit](r4-gate-audit.md#2026-11-25-reassessment-after-original-descriptor-processing)
