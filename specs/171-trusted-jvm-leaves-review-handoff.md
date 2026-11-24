# M171 review handoff

Review the implementation against `c39a473be843d998e00d465a6668869b2ad251e5`
and [spec 171](171-trusted-jvm-leaves.md). The frozen round 2 candidate has 631 code,
build and fixture inputs in `build/m171/inputs-before.json`, SHA-256
`c82c9c3d7eb3f669c39328dc60f144a2a68ca4f66f63a2534c4f3979788a3a86`.
The [implementation record](../docs/history/milestone-171-trusted-jvm-leaves.md)
maps the original sources, runtime classes, descriptors and focused outcomes.

| Seam | Evidence and risk to verify |
| --- | --- |
| `LanguageBootstrap`, `VerifiedLanguageSlice`, `VerifiedJvmLeaves`, `PlatformJavaMembers` | The trusted build selects exactly the pinned units and real members obtained from a public JDK 25 JavacTask. Native overload pairing uses actual header and JVM implementation identity. Java class/member attachment belongs to the invocation's trusted bootstrap. The focused `BootstrapTest` includes same-named JS branches, missing and wrong JVM bodies, and incompatible and absent JDK members. |
| `LanguageLibraryBuilder`, `JavaEmitter`, `LanguageRuntime` | `--jvm-leaves` publishes in staging. Its 34-entry product extends the 30-entry ordering product and verifies compiler-owned entry pins independent of the runtime's records. The two extra classes, selected member provenance and generated line mappings are accounted for. The builder input rejection regression preserves publication guarantees. |
| `ScalarLowering`, `ScalarIr`, `ExpressionRegions`, `JavaEmitter` | Dispatch by checked declaration identity, including explicitly imported aliases. Both calls reach the verified runtime owners. The hash argument uses the existing `Identifiable` proof and crosses the boundary as the same reference. Previous scalar/ordering behavior uses its established lowering. |
| `CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava` | Real builder and compile commands, generated source and map, direct static call bytecode, `i2l`, source-path isolation, independently compiled Java observer and a relocated launch limited to `java.base`. A spoofed replacement has a valid classfile, the Java `int` descriptor and updated entry metadata. It is rejected before emission. |
| `gradle.properties` | Round 1 reproduced all test results with serial project scheduling and exceeded the wall budget. Round 2 enables project-level parallel scheduling under four global workers. Compare the fresh reports, start offsets and test IDs with `build/m171/serial/`. |

The exact clean wrapper completed in **567.4480257 seconds** with 663 passes,
zero failures, errors or skips, and all 27 actionable tasks executed. All 659
M170 test identifiers remain. The archived reports, before/after manifests and
test starts under `build/m171/` match the revised candidate.
[Timed validation record](../docs/history/development-feedback.md#m171-trusted-jvm-leaves)

The [R4 inventory](../docs/history/r4-inventory.md) and the two-row
[M171 delta](../docs/history/milestone-171-trusted-jvm-leaves.md#2026-11-24-implementation-and-focused-validation)
account for remaining source and artifact omissions. R4 and the next
Iterator milestone stay open.
