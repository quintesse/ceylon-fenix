# M172 review handoff

Review against `d858d27b11bb25a31b357ef17d6926d749fb828b` and
[spec 172](172-linked-iterator.md). The frozen 637 code, build and fixture
inputs in `build/m172/inputs-before.json` have manifest SHA-256
`de96cf998c45eaa3daecf0ab752237999271e6c41c4d8c9d550925133bfe9e6b`.
The [milestone record](../docs/history/milestone-172-linked-iterator.md)
describes the ABI checkpoint, artifact delta and focused validation.

| Seam | Evidence and risk to verify |
| --- | --- |
| `VerifiedLanguageSlice`, `VerifiedStreamUnit`, `LanguageLibraryBuilder`, `LanguageRuntime` | Source pin and checked generic formal determine the addition. Verify the Iterator name, owner and erased `next` descriptor, exact runtime input verification, and the unchanged comparison and earlier JVM leaves. |
| `NativeNumbers`, `Integer.iterator-box`, `IMPORTS.md` | The new variant projects the original same-type boxed comparison and hash fold. Previous product class pins and scalar mixed helpers retain their contract. The new carrier's signed range and Float limits are recorded. |
| `LinkedIterator`, `SourceLibrarySymbols`, `SourceLibraryCompiler`, `CompileCommand` | Check exact applied `Iterator<Integer?>` and union return shape, required verified local runtime, signature and declaration-map agreement, collision checks, classpath isolation and transactional publication. |
| `ScalarLowering`, `JavaEmitter` | Stream/refinement and capture logic lower one pull and sentinel/null checks. The linked source-library reference and box routes must stay on the library-owned protocol rather than emitting private carriers. |
| `CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer` | Real producer and consumer CLI builds, independent javac and separate JVM launch. The test inspects interface machinery, shared box/sentinel ownership, signed values, equality, hash and failure paths. |

Focused reports and the first ABI checkpoint are archived under `build/m172/`.
The exact clean offline wrapper exited 0 in 578.5651481 seconds with 664
passes, zero failures, errors or skips and all 27 actionable tasks executed.
The before and after manifests match. All 663 M171 test identifiers remain.
[Timed validation record](../docs/history/development-feedback.md#m172-linked-nullable-iterator)
The reviewed target inventory remains open for broader R4 work.
