# M170 class-level executable closure

The [witness](../../cli/src/test/resources/programs/r3-resource-exit.ceylon)
was compiled once per mode. Each product below records class bytes from
that run. Reachable means there is a traversed symbolic edge from the
generated Program, using the current product and its explicit runtime
when present. Shipped means the class exists in the product outside
that traversal. Reachability includes classfile references, including
annotation descriptors and generated nestmates. Execution credit
comes from the trace and the selected instructions.

## Generated application classes

Both application products contain these eight classes with identical
bytes. The JDK edges of the listed classes resolve to java.base.

| Binary name | Origin and role | Class SHA-256 | Non-JDK symbolic targets | Status |
| --- | --- | --- | --- | --- |
| `org.eclipse.ceylon.fenix.generated.Program$$integerBox` | Generated private Integer union carrier with one long payload. | `2866f655e542c6bd349ffc5b43eebfca2039f67282b02346f2844544a59d6ce0` | `org.eclipse.ceylon.fenix.generated.Program`, `org.eclipse.ceylon.fenix.runtime.NumericValue` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program$$t0` | Witness Label declaration at line 1. | `6266ea9d437ca0d9fa404444230e44e4f1f2ade8be9d5748f60fa731ab31edee` | `org.eclipse.ceylon.fenix.generated.Program` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program$$t1` | Witness Lease declaration at line 29. Implements destroy. | `b71c3797868a34934ee4c95557737c221db09c7e75332c2636bcd021c04c313f` | `org.eclipse.ceylon.fenix.generated.Program`, `org.eclipse.ceylon.fenix.generated.Program$$t4` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program$$t2` | Witness Lock declaration at line 34. Implements obtain and release. | `3471021b31b4b74586df02cf87492a9f2616e402ee4ccb9b9cc66270265666d6` | `ceylon.language.AssertionError`, `org.eclipse.ceylon.fenix.generated.Program`, `org.eclipse.ceylon.fenix.generated.Program$$t5` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program$$t3` | Original Usable.ceylon at 10:1. Generated private common interface. | `9460ec6eab2aa5d550b777d3945df96c18cd79f200a4fc6f0db3ebc428110efa` | `org.eclipse.ceylon.fenix.generated.Program` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program$$t4` | Original Destroyable.ceylon at 10:1. Generated private destroy interface. | `3dbf09f3020734ce49f099cce8a0b2827b9aa3a4c15328c598b74f154cf79a74` | `org.eclipse.ceylon.fenix.generated.Program`, `org.eclipse.ceylon.fenix.generated.Program$$t3` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program$$t5` | Original Obtainable.ceylon at 10:1. Generated private obtain and release interface. | `26f7c1256f15613b18f81a928669a4821c7cf9be7c7539795385c02d7ea0c1b2` | `org.eclipse.ceylon.fenix.generated.Program`, `org.eclipse.ceylon.fenix.generated.Program$$t3` | Reachable |
| `org.eclipse.ceylon.fenix.generated.Program` | Generated from the witness. Entry, optional selection, type switch and resource protection. | `0cc73ddab73f57b20104aaebad5207c59e119e166e1e6f9a667dd6e12f28e388` | `ceylon.language.AssertionError`, `ceylon.language.Integer`, `ceylon.language.OverflowException`, `org.eclipse.ceylon.fenix.generated.Program$$integerBox`, `org.eclipse.ceylon.fenix.generated.Program$$t0`, `org.eclipse.ceylon.fenix.generated.Program$$t1`, `org.eclipse.ceylon.fenix.generated.Program$$t2`, `org.eclipse.ceylon.fenix.generated.Program$$t3`, `org.eclipse.ceylon.fenix.generated.Program$$t4`, `org.eclipse.ceylon.fenix.generated.Program$$t5` | Reachable |

## Additional embedded application classes

The embedded application ships these eight classes alongside the
generated application classes. Its closure reaches thirteen classes
total. Float, Byte and ByteValue ship with the existing numeric
selection and have no path from the witness entry owner.
[Native source adaptations](../../IMPORTS.md)

| Binary name | Origin and role | Class SHA-256 | Non-JDK symbolic targets | Status |
| --- | --- | --- | --- | --- |
| `ceylon.language.AssertionError` | Adapted native AssertionError.java. Extends java.lang.Error. | `3c561867faa8013c452bd45eb7b4218caaa3c7006cff03b95e819be719e047ec` | None | Reachable |
| `ceylon.language.Byte` | Adapted native Byte.java. Shipped with the integer native bundle. | `b5194586a21dd4060099bb459b3620951080171dff632ff8fdaed9f6e7823835` | `ceylon.language.Integer`, `org.eclipse.ceylon.fenix.runtime.ByteValue` | Shipped |
| `ceylon.language.Exception` | Adapted native Exception.java. Extends java.lang.RuntimeException. | `dca1bb6e686726e0ae85e014600cef1b29843ffcf2e63edb0123bbabb65620f3` | None | Reachable |
| `ceylon.language.Float` | Adapted native Float.java. Shipped with the integer native bundle. | `1ece0cbda05c80ab643cbbefc6b4d7e1697ab66642bdc34df8ed4b29aad07dfe` | `ceylon.language.Exception`, `ceylon.language.Integer`, `ceylon.language.OverflowException`, `org.eclipse.ceylon.fenix.runtime.NumericValue` | Shipped |
| `ceylon.language.Integer` | Adapted native Integer.java. Provides the scalar string conversion in this witness. | `f8330e98d5decef5d012594bf6e730de27f0829887b96933992ce727fd7faa6e` | `ceylon.language.AssertionError`, `ceylon.language.OverflowException`, `org.eclipse.ceylon.fenix.runtime.NumericValue` | Reachable |
| `ceylon.language.OverflowException` | Adapted native OverflowException.java. Extends the staged Ceylon Exception. | `54151a5717073b322bbc9230614dfed37fae83d833d9d3f8f83505c205ebb476` | `ceylon.language.Exception` | Reachable |
| `org.eclipse.ceylon.fenix.runtime.ByteValue` | Fenix native numeric bridge interface ByteValue.java. | `caf0193e61b6aca4365d5799f59130b9a7922d5909047b4693e2aa9de9e0a788` | None | Shipped |
| `org.eclipse.ceylon.fenix.runtime.NumericValue` | Fenix native numeric bridge interface NumericValue.java. | `7d9458c5ca71e65e1e490afa23583e1288e70e0cdf74d30fbf81adc439bea2bc` | None | Reachable |

## Verified ordering runtime classes

The linked application reaches eight runtime classes alongside its
eight generated classes. Those eight runtime classes include the four
native language owners, NumericValue, and three annotation classes.
The application calls the scalar Integer string conversion. The union
payload uses the generated private Integer carrier from the table
above. Derived annotation reachability comes from bytecode metadata.
The other seventeen runtime classes ship with the ordering product.

| Binary name | Origin and role | Class SHA-256 | Non-JDK symbolic targets | Status |
| --- | --- | --- | --- | --- |
| `ceylon.language.AssertionError` | Adapted native AssertionError.java. Extends java.lang.Error. | `3c561867faa8013c452bd45eb7b4218caaa3c7006cff03b95e819be719e047ec` | None | Reachable |
| `ceylon.language.Comparable` | Original Comparable.ceylon default/slot projection. | `d28a96628b2e79900a0938e589026222f124ad990c08ff5d1a0734edce2b7a89` | `ceylon.language.Comparison`, `ceylon.language.larger_`, `ceylon.language.smaller_` | Shipped |
| `ceylon.language.Comparison` | Original Comparison.ceylon enumerated base projection. | `dbeece5082f755104a984c3f47bedb4ccb7a55a50eec924d1368e1c64a93298b` | `ceylon.language.equal_`, `ceylon.language.larger_`, `ceylon.language.smaller_` | Shipped |
| `ceylon.language.Exception` | Adapted native Exception.java. Extends java.lang.RuntimeException. | `dca1bb6e686726e0ae85e014600cef1b29843ffcf2e63edb0123bbabb65620f3` | None | Reachable |
| `ceylon.language.Finished` | Original Finished.ceylon base projection. | `5bcb0246bac47270dc892dfe7b7a22583016873bae7ad674ea954c89d3d4b428` | `ceylon.language.finished_` | Shipped |
| `ceylon.language.Integer` | Adapted native Integer.java with Integer.box. Supplies the scalar string conversion. | `85c008cdc8e30eb9233378b628c04e023aed6a72f01e8d1ba940d24578afc872` | `ceylon.language.AssertionError`, `ceylon.language.OverflowException`, `ceylon.language.SharedAnnotation$annotation$`, `org.eclipse.ceylon.compiler.java.metadata.Ignore`, `org.eclipse.ceylon.compiler.java.metadata.Name`, `org.eclipse.ceylon.fenix.runtime.NumericValue` | Reachable |
| `ceylon.language.NativeAnnotation$annotation$` | Native annotation interface projected from annotations.ceylon. | `c41e21e65a8fa80891b3486b725d36fe79ba5bd654adc691c53c82ec7a183cd0` | `org.eclipse.ceylon.compiler.java.metadata.Ignore` | Shipped |
| `ceylon.language.OverflowException` | Adapted native OverflowException.java. Extends the staged Ceylon Exception. | `54151a5717073b322bbc9230614dfed37fae83d833d9d3f8f83505c205ebb476` | `ceylon.language.Exception` | Reachable |
| `ceylon.language.SharedAnnotation$annotation$` | Shared annotation interface projected from annotations.ceylon. | `7476de6889bae8ae2cc3a8cae3a41696ac951d46e868ca2ac0f65f136ea2cdb0` | `org.eclipse.ceylon.compiler.java.metadata.Ignore` | Reachable |
| `ceylon.language.className_` | Original native className_.java plus projected className.ceylon header. | `b826ef60f6a404a763a59703720f8e63d47b37168dcc0d60f582a6c44809138d` | `ceylon.language.NativeAnnotation$annotation$`, `ceylon.language.SharedAnnotation$annotation$`, `org.eclipse.ceylon.compiler.java.metadata.Ceylon`, `org.eclipse.ceylon.compiler.java.metadata.Method`, `org.eclipse.ceylon.compiler.java.metadata.Name`, `org.eclipse.ceylon.compiler.java.metadata.TypeInfo` | Shipped |
| `ceylon.language.equal_$$holder` | Generated lazy holder for Comparison.ceylon equal. | `b6dbccde41763aba0e2aa0d1a1cdb4210a4911e7ce8c14d5e05168723272097d` | `ceylon.language.equal_` | Shipped |
| `ceylon.language.equal_` | Original Comparison.ceylon equal case projection. | `17ae771cb80cefb6b0d149da58d7093eaa48f0e682a0ddf4aa0c3b748d4074de` | `ceylon.language.Comparison`, `ceylon.language.equal_$$holder` | Shipped |
| `ceylon.language.finished_` | Original Finished.ceylon singleton projection. | `c47b14ee0351605bf0ae21896df521e42bcebf11aa42de3d6e0cd22eac393cff` | `ceylon.language.Finished` | Shipped |
| `ceylon.language.larger_$$holder` | Generated lazy holder for Comparison.ceylon larger. | `8450dfb4db01940edaccfaea88083a6d243047e4d56c25d77ccab5dd63533fec` | `ceylon.language.larger_` | Shipped |
| `ceylon.language.larger_` | Original Comparison.ceylon larger case projection. | `da14cb4cc3ea311f689d0df926d96315f27a1412290f4f1a8519637b3844a4d8` | `ceylon.language.Comparison`, `ceylon.language.larger_$$holder`, `ceylon.language.smaller_` | Shipped |
| `ceylon.language.largest_` | Original largest.ceylon body with private ordering projection. | `4cf5edfd49ada8a94c3a30f4210749f863262f679f6d818fa5b7271639971e6b` | `ceylon.language.Comparable` | Shipped |
| `ceylon.language.smaller_$$holder` | Generated lazy holder for Comparison.ceylon smaller. | `ab6f3ded8a1e1c0824429d0a1e475e7b0a56161cf4419121fe11bc7135d3c85e` | `ceylon.language.smaller_` | Shipped |
| `ceylon.language.smaller_` | Original Comparison.ceylon smaller case projection. | `c59baeb9d674b63866b37970ddce8ebc3d4e5f30ff8748a62ffd873a5cce37ab` | `ceylon.language.Comparison`, `ceylon.language.larger_`, `ceylon.language.smaller_$$holder` | Shipped |
| `ceylon.language.smallest_` | Original smallest.ceylon body with private ordering projection. | `c312a163e2030d0b119562221f9b63a24e3cf4fa6294a38b467fb613cfbf9747` | `ceylon.language.Comparable` | Shipped |
| `org.eclipse.ceylon.compiler.java.metadata.Ceylon` | Pinned Ceylon.java compiler annotation from the ordering product. | `08dbe57d89f6ab3534d42fc638fd9ec6b1528531c25e6c68fa5f9ab32a19963a` | None | Shipped |
| `org.eclipse.ceylon.compiler.java.metadata.Ignore` | Pinned Ignore.java compiler annotation from the ordering product. | `174302a3b550fc65018f2623943d5ccb56cfe8491f7ddb8293fede86e3fdea52` | None | Reachable |
| `org.eclipse.ceylon.compiler.java.metadata.Method` | Pinned Method.java compiler annotation from the ordering product. | `d9b860e29907b2072eb3827ffa463b9f40535b021d76b77b40259ab34b52bbd9` | None | Shipped |
| `org.eclipse.ceylon.compiler.java.metadata.Name` | Pinned Name.java compiler annotation from the ordering product. | `6ec6eb94362e85ce7d27244eb0074625ffba7ba6d01d0bd93bb35847ae95ea52` | None | Reachable |
| `org.eclipse.ceylon.compiler.java.metadata.TypeInfo` | Pinned TypeInfo.java compiler annotation from the ordering product. | `ae84bf6912ae0bce06a4ed82a36fa8f5b09260cf6636ae660fa5656b830ceae0` | None | Shipped |
| `org.eclipse.ceylon.fenix.runtime.NumericValue` | Fenix native numeric bridge interface NumericValue.java. | `7d9458c5ca71e65e1e490afa23583e1288e70e0cdf74d30fbf81adc439bea2bc` | None | Reachable |

## Classfile and provenance observations

Generated `Program.java` declares the common interface at line 50
and its children at lines 52 and 55 in both modes.
The compiler source map attributes these three definitions to the
pinned Usable, Destroyable and Obtainable files, each at 10:1.
Destroyable's formal slot maps to 31:5, and Obtainable's slots map to
39:5 and 48:5. In `javap -p -s -c`, the destroy and release descriptors are
`(Ljava/lang/Throwable;)V`. Obtain has descriptor `()V`.
`Lease` implements the private Destroyable interface and `Lock`
implements the private Obtainable interface. Those source classes
provide the executable cleanup methods.

The optional join stores the exact Label carrier. Presence is tested
on that saved local and the fallback appears only in the absent arm.
The type switch saves one Object, tests the generated Label and Integer
carrier classes, casts the Label or reads the Integer's long field,
and invokes `ceylon.language.Integer.toString(J)Ljava/lang/String;`
for the numeric arm. The resource workflow uses platform Throwable
locals and invokes `addSuppressed(Ljava/lang/Throwable;)V` in its
guarded cleanup paths. The packaged trace exercises acquisition,
body failure, user recovery and a failed final obtain. M169 separately
executes the suppression paths and proves identity and ordering.

The embedded `native-origins.tsv` names the six adapted Ceylon runtime
classes above. The linked application has no native-origin file because
its needed native owners are supplied by the ordering runtime. The
runtime manifest records `library-sources.tsv`, `library-entries.tsv`
and `library-omissions.tsv` under `META-INF/ceylon-fenix/`. The omissions
include implicit Object/String carriers, the metamodel and omitted
documentation annotations. This artifact matches the previously
verified ordering product digest.

## Commands and products

See the [reproduction and launch results](milestone-170-packaged-r3-witness.md)
for compilation, packaging and the precise JDK dependency commands. Full
tool output and copied runtime metadata are in `build/m170/audit/`. The
recorded JAR digests identify this run's files. The maintained parity
check compares class-entry bytes.

| Input or product | SHA-256 |
| --- | --- |
| `cli/src/test/resources/programs/r3-resource-exit.ceylon` | `f56f06017b7c6610123bd826dfe6431e27751485a1cb74d292ab2c31825906f1` |
| `cli/src/test/resources/programs/r3-resource-exit.txt` | `5f3acc70ef83c8b8b641f591481f75b4707357f41ba2424f5500ba079922e771` |
| `build/m170/audit/ordering.jar` | `65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b` |
| `build/m170/audit/embedded.jar` | `58b7dff54927a5ce00162b8698dddec6863d2dd05d41370140d4b587743630ed` |
| `build/m170/audit/linked-plain.jar` | `6190643bb96816b4b34ba560575bccca3cbed5a5c3df0f9e2b97949fefc571b8` |
| `build/m170/audit/linked-executable.jar` | `42747def2b9972b05dece63b3fa49d96755761cc107af3b97fae7073ac136e1d` |

The embedded executable JAR matches the 16 directory class names and digests. Both linked JARs match the eight linked directory class names and digests. The linked application and runtime share zero class owners.
