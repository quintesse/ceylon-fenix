# M237.1 native source staging foundation

## Implementation handoff at M236.1

Ready for implementation against reviewed M236.1, `9ac7e3543771e6b563f179846c11734dc22d51f5`. Both round-2 rebuilds match SHA-256 `8143f7b44ce02629332ff0c458d541429c860431766c593c022de7d70dababc9` for `string.jar` and `da43e0776c79f10b46f16eee38f0d68d15e96ce813f03133c24026866c38d497` for `selection.tsv`. Rechecking all 159 indexed sizes and hashes confirmed 126 classes and 34 resources in the archive. It has 15 metadata classes and none of the 14 owners below. The reviewed clean suite ran 694 fresh tests in 570.8494264 seconds, with 17.426 seconds in the expanded linkage case. Full native-source and mixed-support reconciliation remains open. [Approved ordering](../PLAN.md#approved-overnight-r42-batch--m230m240) · [M236.1 round-2 product](../docs/history/milestone-236-1-checked-emission-foundation.md#2026-11-27-round-2-reproducible-selected-product)

Stage and compile the complete original getter and captured-variable box families. These 14 runtime-helper files depend only on the JDK, share a practical caller and can enter the selected mixed artifact unchanged. The earlier standalone experiment compiled a combined group of 78 getter, box and metadata sources and exercised capture and metadata. Fresh integrated production and relocation evidence is required for this checkpoint. [Earlier experiment](language-library-reuse-report.md#6-jdk-25-experiments-and-remaining-blockers)

## Post-M236.1 feasibility evidence

Extracted the 14 individual blobs from the pinned Git revision into a fresh scratch source directory. Each SHA-256 and the 14-row comparison lock matched the inventory. Temurin 25.0.4.1 javac with `--release 25 -proc:none -implicit:none -encoding UTF-8` and empty class, source, module and processor paths emitted exactly the 14 expected class names. The scratch helper JAR had only `java.base` dependencies according to `jdeps --print-module-deps`.

A separate Java observer compiled against that helper JAR alone. After relocation, `java -Xverify:all --limit-modules java.base -cp 'consumer;capture.jar' Observer` exercised eight typed getters, six default and value box constructors, mutation through captured boxes, null and reference identity, and all six original serialVersionUID values. It checked each owner's CodeSource against the relocated helper JAR. The probe sources, observer and outputs are under `build/m237/investigation/post-m236-1-7jc1lda3`. Production integration remains an acceptance requirement.

## Native inventory and admission

The pinned revision is `060c4faecbcf0f334565832354683b4bb1d31e2c`. Git tree inspection found 163 tracked paths under `language/runtime/`, all Java. Each blob digest matched the source inventory. The 27 Java inputs already in the trusted frontend manifest match on both path and digest. Its 24 paired Ceylon source units, 27 counterpart files and seven descriptor units retain their current verification roles. [Native inventory](../docs/history/r4-inventory/sources.tsv) · [Frontend pins](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/pinned-language-sources.tsv)

| Runtime group | Files | Treatment |
| --- | ---: | --- |
| Native Java counterparts | 27 | Reuse the existing frontend pins. Track whole-owner, partial-owner and pending compilation separately. |
| Runtime helpers | 67 | Includes 14 getter/box inputs admitted here, eight M234 template outputs, and 45 other helpers with individual dispositions. The eight generated files are golden outputs of their pinned template and filter sets. |
| Metamodel | 52 | Track dependencies on generated meta declarations, reification and the semantic model. |
| Reification/loader | 4 | Track ReifiedType, TypeDescriptor, RuntimeModelLoader and RuntimeModuleManager individually, including existing projections and pending registration work. |
| Serialization | 2 | Track the serialization constructor marker and Serializable interface against generated serialization declarations. |
| Java collection wrappers | 10 | Track concrete dependencies on emitted Iterable, Entry, List, Set, Map and conversions. |
| IDE launcher exclusion | 1 | Exclude `language/runtime/org/eclipse/ceylon/compiler/java/runtime/ide/Launcher.java` from the 162 target candidates. |

Use a compact, sorted production manifest or equivalent typed data with original path, SHA-256 and role. Keep the trusted frontend's counterpart bijection intact. Of the 135 additional target paths, eight have a generator and 127 are hand-maintained Java. A catalog row describes a pinned candidate. Only an admitted owner contributes a javac source input. Preserve older products' explicit input contracts. Stage the admitted files from verified local bytes, compare every reused pin, and reject ambiguous or duplicate owner paths before javac/publication. Build and runtime inputs must work after relocation using explicit sources and resources. The sibling checkout and historical inventory are investigation evidence.

The comparison locks below derive from UTF-8 records sorted by original path, each written as `path<TAB>lowercase SHA-256<LF>` with no header. They provide reproducible checks on membership independently of production manifest format.

| Comparison set | Records | SHA-256 of records |
| --- | ---: | --- |
| All tracked runtime Java, including the excluded launcher | 163 | `a751bd2f3150f1fa6b008bbc7dca2aab4bb8bf5c2151e00812e6ce77718e3177` |
| The 14 admitted getter/box files | 14 | `f5233d99cf23fa735a77cd34d52463ef85c3ef8c09cc1b6c85bf500e81d2bd32` |
| The distinct model metadata support group | 64 | `0fd374d6693f8ca89b75bfc36d05f3eafcb829150abb88d8b223bda509c92a33` |

## Admitted owners and source preservation

Every file below is under `language/runtime/org/eclipse/ceylon/compiler/java/language/`. Preserve its package, complete body, public signature, generic signature where present, field modifiers and serialization identifier. The reference box and primitive boxes implement `java.io.Serializable`. Each getter is an interface with one `get_()` method.

| Carrier | Getter source | Box source | JVM carrier |
| --- | --- | --- | --- |
| Reference | Getter.java | VariableBox.java | Object erasure, with the original type variable |
| boolean | GetterBoolean.java | VariableBoxBoolean.java | Z |
| byte | GetterByte.java | VariableBoxByte.java | B |
| char | GetterChar.java | — | C |
| double | GetterDouble.java | VariableBoxDouble.java | D |
| float | GetterFloat.java | — | F |
| int | GetterInt.java | VariableBoxInt.java | I |
| long | GetterLong.java | VariableBoxLong.java | J |

Record upstream paths, revision, raw source digests and whole-file reuse in IMPORTS and the selected product's source/entry ledgers. All 163 runtime and 64 metadata sources carry upstream Apache-2.0 headers. The relevant component license roots are `language/LICENSE`, `model/LICENSE` and, when common support enters the artifact, `common/LICENSE`. All three blobs have SHA-256 `cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30`. The pinned trees contain no component NOTICE under those three roots. Retain applicable existing distribution notices and packaged component licenses. [License inventory](../docs/history/r4-inventory.md#java-support-and-resources)

## Acceptance and handoff

1. Compile the 14 unmodified inputs with standard JDK 25 javac. The probe above demonstrates independent closure with empty class/source/module/processor paths. Verify all 14 class entries in the actual selected runtime compiled by the existing isolated javac route. Keep standalone scratch output out of production inputs. Compare expected owners, original source hashes, class hashes, real method descriptors and public field types. Each file produces one top-level class or interface, taking this selected product from 126 to 140 classes. Record the actual new or updated inventory/source/entry resources separately. Carry forward M236.1's existing class payloads, all 109 positive bindings among 2,198 declaration rows, the three separately recorded shorthand bodies, and all 29 emitted platform uses among 116. The new Java helpers receive their own native-source attribution. [Isolated javac](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/IsolatedJavac.java) · [M236.1 inventory](../docs/history/r4-inventory.md#2026-11-27-m2361-checked-emission-checkpoint)
2. Compile a separate Java consumer against the selected JAR. For all six boxes verify the actual default and explicit-value constructors, default values, and public `ref` mutation. Use each matching getter to observe a value after mutating the captured box. Use distinctive float/char results for the two remaining getters. Exercise the reference box with null and an identity-distinct object. Verify generic declarations and the original Serializable/serialVersionUID facts as well as primitive field, constructor and interface-call descriptors. Move runtime and consumer to a fresh directory and run under `-Xverify:all --limit-modules java.base`. Confirm the defining origins of the families and caller. Attribute this execution to a separate Java consumer. Ceylon capture lowering gains credit when checked emitted bodies actually use these owners.
3. Build from two independent explicit exports and compare the runtime JAR, source/selection records and all expected payload hashes. Exercise a missing/modified admitted source and a conflicting owner on isolated inputs, checking deterministic rejection and no published partial result. Inventory membership must leave excluded and pending owners out of the compiled product. Record actual case coverage and changes against the reviewed predecessor.
4. Reuse existing selected build/consumer work in the suite where practical. Freeze code/build/fixtures and run one timed `.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4`. Record elapsed through exit, environment, fresh totals, changed case and peer timings, final task and growth against the reviewed predecessor and M229. The batch's 630-second limit is advisory and any excess must be reported. Independent review closes this checkpoint only. [Development feedback](../docs/usage/development-feedback.md#runtime-growth-review)

## Next native closure work

Keep the 64 `model/src/org/eclipse/ceylon/compiler/java/metadata/` definitions in a separate support checkpoint. They comprise 62 annotation interfaces and two enums, with JDK and intra-package dependencies. Deduplicate existing whole-file inputs by pin and owner. Verify retention, targets, defaults and annotation values through concrete native/generated emitters and consumers before crediting the complete metadata group. The observed M236.1 count of 15 leaves 49 candidate owner names for reconciliation.

The wider M237 envelope still requires a disposition for every native input, exact dependencies for partially generated wrappers and native owners, and both directions of real generated/native linkage. Carry forward unresolved BaseIterable/primitive Array aliasing, collection implementation bodies, real TypeDescriptor/model conversion, serialization and explicit local registration. Capture qualified loader, semantic model and resource needs at the M238 boundary. Full mixed compilation and relocated execution remain M239–M240 obligations.
