# Imported source provenance

Paths are original upstream paths. Revisions identify the imported source, not a
build-time checkout dependency. Original packages, copyright and license headers
are retained. New Fenix integration code uses Apache-2.0. Full license texts are
in [licenses/](licenses/): common, model, typechecker and language Apache-2.0;
compiler-java GPLv2 with Classpath Exception; and the ANTLR notice. JARs and the
distribution retain these license files. No historical binary is a build input.

| Original file group | Legacy revision | License | Adaptation / destination |
| --- | --- | --- | --- |
| `common/src/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | model/src/common; shared complete helpers/resources; local import-carrier encoding, coordinate rules and runtime inventory support. |
| `model/src/** (except unused loader/ClassFileUtil.java)` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | model/src/main; one compiler/runtime model; explicit artifact aliases, ClassFile/reflect mirrors, target/running JDK inventories; remove repository/alternate-JDK and forked classfile APIs; retain lazy completion and model identity. |
| `typechecker/src/** (parser, tree, analyzer, context, io, util)` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | typechecker/src/main and src/treegen; standalone parser/tree generation and semantic pipeline; located interpolation diagnostics, null recovered-child handling, per-unit flow facts, local descriptor inputs and diagnostic/report facades. |
| `typechecker/en/{master.xml,modules/*.xml}` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Ten unchanged specification XML sources in docs/specification/en; original author attribution and typechecker license retained. New Gradle/xslTNG HTML publishing; no legacy styles, support tree, JARs or Ant publishing code. |
| `language/src/ceylon/language/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | One canonical copy in language/src; the language subproject exports the bootstrap selection and test inputs as build resources; source manifests authenticate the selected original inputs; original native swaps. |
| `language/runtime/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | 163 native Java inputs in language/runtime; stock javac bootstrap; only the individual native adaptations below. Test resources use these same inputs, including the approved Float.min correction. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/** (including recovery)` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | jvm/src/main; replace langtools trees with Fenix syntax and checked model queries, preserve pass order; explicit receivers/result hints, Java bounds/erasure, local helper scope, compact bootstrap metadata, annotations and stock-source flow/naming; remove fork/repository/archive infrastructure. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/{AnnotationLoader,TypeFactory,SourceDeclarationVisitor,ForcedCaptureVisitor,MethodOrValueReferenceVisitor}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | jvm/src/main; annotation/capture/source-owner preparation; checked-language annotations and common model packages; detach binary/source inputs. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/CeylonModelLoader.java (source-owner and functional-interface queries)` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | Adapt source registration and descriptor queries in ClassFileModelInputs and public javac bridges; no javac internals. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/util/Util.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | Retain quoting/copying/declaration helpers; remove repository/archive and fork symbol paths. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/tools/{MavenPomUtil,Java9Util,JarOutputRepositoryManager,MetaInfServices}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | Adapt deterministic pom/module descriptors and service publication to local artifacts and stock javac; no repository output. |
| `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | 2,164 Ceylon, 1,600 Java-reference and 116 Java fixture inputs under legacy-corpus; original source bytes/headers retained; source batches, diagnostics, prerequisites and runtime expectations encoded in manifests. Exclude repository/packaging/binary-compatibility/debugger/fork-recovery and model harness folders. |
| `compiler-java/test/java8/src/com/ceylon/java8/{Interface,Test,TypeAnnotation,TypeAnnotations}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | Four unchanged support sources; separate Java-8 prerequisite module for corpus cases. |
| `language/{test,test-java,test-jvm,test-resource}/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | 185 exact original inputs under language-suite, verified by manifest; real resource/source mapping and original Java tests; WrappingTest needs unavailable compiler.wrapping support. |
| `ceylon-sdk/source/ceylon/{collection,buffer,file,io,math,numeric,interop/java}/**` | `e19b70e4d747426d7c657440f657937fc362dc73` | Apache-2.0 | 175 Ceylon/11 Java source fixtures under sdk-source; unchanged module versions and source bodies; explicit preceding SDK/JDK inputs. |
| `ceylon-sdk/source/ceylon/test/**` | `e19b70e4d747426d7c657440f657937fc362dc73` | Apache-2.0 | 55 files under sdk-source; only module.ceylon and Runner.ceylon omit obsolete JBoss/runtime dependencies and use registered local module lookup; other 53 unchanged. |
| `ceylon-sdk/test-source/test/ceylon/collection/**` | `e19b70e4d747426d7c657440f657937fc362dc73` | Apache-2.0 | 18 unchanged original test files under sdk-tests; separate Fenix entry uses createTestRunner. |
| `java-main/src/org/eclipse/ceylon/compiler/java/runtime/Main.java (ClassPath/setup/registerInMetamodel)` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Adapt local graph/inventory and language-first registration in RuntimeModuleGraph/Metamodel; boot descriptors and local metadata replace repository/JBoss loading. |
| `cli/src/org/eclipse/ceylon/common/{tool/**,tools/**} and resources/services` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Port parser/binder/help framework and explicit service loading; omit repository plugins, PATH discovery, downloader and CeylonDocToolTool. |
| `cli/test/src/org/eclipse/ceylon/common/tool/** and service fixture` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Original framework assertions run with JUnit Vintage; omit obsolete suite aggregator. |
| `cli/bin/{ceylon,ceylon.bat}` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Local-home/Java selection and argument forwarding; direct classpath main; no downloader/registry or delayed expansion. |
| `tool-provider/src/org/eclipse/ceylon/compiler/java/runtime/tools/{CeylonToolProvider,Compiler,CompilerOptions,CompilationListener,Backend}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Public compiler/listener contract; explicit local source/class/module paths, runtime directory and output; JVM implementation uses Fenix; omit repository runners. |
| `dist/samples/{helloworld,interop-java,with-module,no-module}/source/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | 12 unchanged sources in examples/samples; installed-command instructions replace Ant/repository plugin build. |
| `compiler-java/src/org/eclipse/ceylon/ceylondoc/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | GPL-2.0 with Classpath Exception | 15 Java files/14 assets; HTML, Markdown, search and source pages; local Fenix models/DocUnit adapter, canonical source roots, default-module and file-URI handling; omit network probing; identical Bootstrap/jQuery help assets are packaged from the ceylondoc copy. |
| `tools/src/org/eclipse/ceylon/tools/{fatjar,new_,bashcompletion,version}/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Explicit local fat-JAR graph/services, collision-safe project scaffolding, framework completion and token-preserving version edits; remove repository/Ant/Eclipse plumbing. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/ParseUtil.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Original keyword quoting for project scaffolding. |
| `dist/templates/{hello-world,java-interop,module,simple}/source/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | 12 templates in cli/templates; nine unchanged, Java interop runtime-version placeholder, obsolete Ant instructions removed from two empty entries. |
| `dist/contrib/scripts/ceylon-completion.bash` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Apache-2.0 | Shipped Bash adapter preserving array arguments, spaces and empty words. |
| `dist/NOTICE (ANTLR attribution)` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | ANTLR BSD notice | Retained in licenses/antlr-NOTICE and packaged with component license files. |

## Individually adapted native language files

All paths below are relative to language/runtime at the Eclipse revision above;
all retain Apache-2.0 headers and original Ceylon APIs/bodies except the approved
Float.min correction. Each adaptation is marked Fenix in the source.

| Original native path | Adaptation |
| --- | --- |
| `org/eclipse/ceylon/compiler/java/language/BooleanArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/ByteArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/CharArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/DoubleArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/FloatArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/IntArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/LongArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `org/eclipse/ceylon/compiler/java/language/ShortArray.java` | Replace javax.annotation.Generated with javax.annotation.processing.Generated (source retention). |
| `ceylon/language/Float.java` | Approved Iterable minimum correction: Math.min, including negative zero. |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/meta/ClassInitializerConstructor.java` | Minimal raw getType return with exact original loaded-model TypeInfo added first; ancestry/bounds/body retained. |
| `org/eclipse/ceylon/compiler/java/runtime/model/RuntimeModelLoader.java` | Recover inverse local getter/setter link through exact Java nest/back-reference matching; lazy explicit/local discovery. |
| `org/eclipse/ceylon/compiler/java/runtime/model/RuntimeModuleManager.java` | Register local graph artifacts and map full JDK build versions to existing running-feature-version models. |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java` | Explicit graph registration and lazy first-query discovery with host override/reset semantics. |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/ImportImpl.java` | Canonical injective Java-legal annotation-carrier lookup with historical-name fallback. |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/ModuleImpl.java` | Dynamic JPMS read/use for standard service loading with Ceylon filtering. |
