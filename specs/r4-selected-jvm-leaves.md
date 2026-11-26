# M223 — Compile the selected identityHash and infinity JVM bodies

The caller gives the mixed builder a local source export rooted above `language/` at upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The builder checks it with `VerifiedLanguageSourceSet`, lowers the selected JVM bodies of `identityHash` and `infinity`, and publishes a runtime JAR alongside a selection report in one new directory. These are the first two bodies whose emission is driven by the R4.1 selection. Both already had executable implementations in the historical mixed build. [Approved batch](../PLAN.md#approved-r42-batch--m223m225)

## Inputs and outputs

Add a documented entry point on the staged `LanguageLibraryBuilder` for an explicit export and new output directory. Use the same trusted frontend, pinned inventory and local JDK 25 model as M222. All seven descriptors, 223 declaration units and 27 Java counterparts must verify. The builder consumes the successful check's actual trees, declarations and platform members. It may use the historical ordering slice for supporting owners, metadata and native Java inputs. It must obtain both leaf bodies from the export's single checked model.

Emit the historical JVM-leaves slice with its verified descriptors, source map, binding records, provenance, licenses and indexed payloads. Compile Java with the existing isolated JDK compiler. The normal explicit `--language-runtime` path must accept the resulting JAR with its existing fingerprint checks. On the baseline JDK the JAR has 27 classes and seven resources and SHA-256 `56e08bfd1866d826403549f9d3c74486c3f65ba84bbe273b898fcca460bcd378`. The existing builder invocations keep their calling and byte-output contracts, including the separate M219 complete-Float owner product. [M219 runtime inventory](../docs/history/milestone-219-complete-float-witness-replay.md#runtime-inventory-and-refusal-evidence)

Write a deterministic machine-readable report alongside the JAR. Identify the revision and runtime digest. Account for every verified source path and digest, including descriptors and Java counterpart selections, and preserve the source identity, line, backend, disposition and header link of the declaration selections. Mark the two emitted branches with their actual owner, member and JVM descriptor. Distinguish contract and excluded declarations from selected implementations outside the two-body route. Attribute supporting owners to their existing mixed-build inputs so the report distinguishes the two new selection-to-product links from established support. It is sufficient to refer to the JAR's existing source and binding records for that support. Include a reason for each omitted category. The report order and contents must be independent of export and staging directory names.

| Source | Verified selection | Local platform member | Runtime method |
| --- | --- | --- | --- |
| `identityHash.ceylon` | JVM method at line 17 linked to the header at 14, member use at 22 | Public static `java.lang.System.identityHashCode(Ljava/lang/Object;)I` from `java.base` | `ceylon.language.identityHash_.identityHash(Ljava/lang/Object;)J`, with the actual argument evaluated once and the JDK result widened to long |
| `infinity.ceylon` | JVM getter at line 24 linked to the header at 22, field use at 29 | Public static field `java.lang.Double.POSITIVE_INFINITY:D` from `java.base` | `ceylon.language.infinity_.get_()D`, preserving the exact positive-infinity bits |

The selected platform expression and scoped import must resolve to the same JDK declarations used by the body verifier. The Double field's constant value may be inlined by javac. Verify its field identity in the checked Ceylon tree and its value at runtime.

## Acceptance

- Build from an explicitly staged local export using only source inputs, the staged compiler and JDK 25. Inspect the complete report against the frontend's selections and the published JAR. At the pin there are 2,198 branch rows, including 1,589 Ceylon selections, 476 contracts and 133 backend exclusions. Exactly two selected rows claim emission through the new route.
- Run the existing separately compiled Ceylon caller and Java observer with the new JAR supplied explicitly. Verify the identity hash on the same Ceylon instance, the raw double bits, both defining code origins, and the expected two `true` lines. Historical implicit-runtime rejection and payload-tamper checks continue to run in their behavior family.
- Reject changed or missing pinned inputs before publication. Include a selected Ceylon body and a non-emitted pinned input, such as a Java counterpart. Give the offending upstream path. An absent destination stays absent, an existing destination is preserved, and no partial report or JAR is exposed.
- Update implemented usage, milestone evidence, feedback history and the R4 progress row. Keep whole-library mixed compilation, remaining Java/Ceylon linkage, inventory reconciliation and complete replay open.

[Implementor handoff](r4-selected-jvm-leaves-handoff.md)
