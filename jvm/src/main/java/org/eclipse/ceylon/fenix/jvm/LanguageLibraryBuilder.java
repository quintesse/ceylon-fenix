package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.ExpressionStatementTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ParameterizedTypeTree;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice.AnnotationProjection;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedInitializationError;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNominalRuntime;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedRuntimeObjects;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Builds the pinned native bootstrap archive from the staged compiler distribution. */
public final class LanguageLibraryBuilder {
    private static final String REVISION = "060c4faecbcf0f334565832354683b4bb1d31e2c";
    private static final String LICENSE_HASH = "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30";
    private record Pin(String resource, String upstream, String digest) {}
    private static final List<Pin> PINS = List.of(
            new Pin("ceylon/language/className_.java", "language/runtime/ceylon/language/className_.java",
                    "01ecff360f33224864e52d170a169defe3f4e4d45083f6f3646da7d07830c25f"),
            metadata("Ceylon", "f7cd20e1b8a4b3cd5d7cf60e8bc40824eeec03bb163abb850966c72c1b3c7c1b"),
            metadata("Ignore", "615e561cb47bb4b1a2c2168f456287544ce62b5b8b965e6e3b03faa4d0078250"),
            metadata("Method", "38b960bb18fac64fa6db23f693a9c5535ee70aaeefbecf9657b7aabd1e864687"),
            metadata("Name", "bdcb7cee6bfbb99e913d58463364a33e5bada3758b1bc392f85932304739821d"),
            new Pin("ceylon/language/Callable.java", "language/runtime/ceylon/language/Callable.java",
                    "cccd5bb1f97f19da85c2fcd5babdfce024c8879f5614b9f95ef5b63539f748f9"),
            new Pin("org/eclipse/ceylon/compiler/java/language/AbstractIterator.java",
                    "language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractIterator.java",
                    "459600c9562d908c88c8bb85957da1d5c9010b9ab88151d44e843580d975801d"),
            new Pin("org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java",
                    "language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java",
                    "8ec52d7204eac53fb42a3204262e14d99815b30a61cd316f0c84334e4c72b3b9"),
            metadata("TypeParameter", "792d978fd6fa44e7b7d1e667a3f4aa276fee3719db72257b727f1b3c1969f36f"),
            metadata("TypeParameters", "1cab5454f45045f9f65f8aa86777ada38a607b98320f8c1bae1a29337bb8fe51"),
            metadata("Variance", "29dae379077539e605c5541922a6fb7f0103b2936540850238b361e69bf5dd92"),
            new Pin("ceylon/language/Boolean.java", "language/runtime/ceylon/language/Boolean.java",
                    "823ac45b6a25d637614bc2e3d112f69929f33bde12444be16d9508f243a42afa"),
            new Pin("ceylon/language/true_.java", "language/runtime/ceylon/language/true_.java",
                    "3f07830624750c3a832f6fb9a5f993dc238228981641d4366014e3b3e7afbc69"),
            new Pin("ceylon/language/false_.java", "language/runtime/ceylon/language/false_.java",
                    "768351f7cd4d314c24b7c8495d8a4b4189be9fa3184eceed55902d889be48502"),
            new Pin("org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType.java",
                    "model/src/org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType.java",
                    "fc0281752b11e9fe1be4466a81c4689cc9807ff10ef8d84b5f04b78876b066b4"),
            new Pin("org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java",
                    "jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java",
                    "9356201749f5b34717d726b4a5a04dd7647a15294ae464370703f9f316ebe89f"),
            metadata("CaseTypes", "0e00ac61fc18ddaba20e187789c26be2ce45d62e91b54ec4fc2e5529010ebce8"),
            metadata("Class", "bf249116d80cb9ef0470180afc2749017a72406c6ba68faad74e5bac5e488b52"),
            metadata("Object", "2e52aa7db6791a0c9295f44bd940e5bfef9862757e8c937897f3e475e545b985"),
            metadata("SatisfiedTypes", "0f8c13749c170f521f1a144581fca65e82dba88697e3d3131ae266a9572f706e"),
            metadata("Transient", "1ebe1c040d98dfc1892b62ebee9b0f2f580ec81eff65eba8421eb9aa7e2fb76b"),
            metadata("ValueType", "c7300fb779f919ce5ade9dddf234b092124407768b860dc25ad95c9ad1594769"),
            metadata("TypeInfo", "4d988d2ec2b3ac151ced14ec33194f82cdd194ef031de605751e3b1d7133206f"),
            new Pin("META-INF/licenses/language-LICENSE", "language/LICENSE", LICENSE_HASH),
            new Pin("META-INF/licenses/model-LICENSE", "model/LICENSE", LICENSE_HASH));

    private LanguageLibraryBuilder() {}

    public static void main(String[] args) {
        if (args.length != 1 || args[0].startsWith("--")) {
            System.err.println("Usage: LanguageLibraryBuilder <new-output.jar>");
            System.exit(2);
        }
        try {
            build(Path.of(args[0]));
        } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
            System.err.println(failure.getMessage());
            System.exit(1);
        }
    }

    public static void build(Path destination) throws IOException {
        var output = destination.toAbsolutePath().normalize();
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(output.toString());
        if (output.getParent() == null) throw new IllegalArgumentException("Output must have a parent directory");
        var checked = VerifiedLanguageSlice.checkForPublication();
        Files.createDirectories(output.getParent());
        var stage = Files.createTempDirectory(output.getParent(), ".fenix-library-");
        try {
            var sources = Files.createDirectory(stage.resolve("src"));
            var classes = Files.createDirectory(stage.resolve("classes"));
            var javaFiles = new ArrayList<Path>();
            var provenance = new TreeMap<String, String>();
            for (var pin : PINS) {
                try (var input = LanguageLibraryBuilder.class.getResourceAsStream("library/" + pin.resource())) {
                    if (input == null) throw new IOException("Missing pinned library input: " + pin.upstream());
                    var bytes = input.readAllBytes();
                    if (!NativeNumbers.digest(bytes).equals(pin.digest()))
                        throw new IOException("Pinned library input mismatch: " + pin.upstream());
                    if (pin.resource().endsWith(".java"))
                        javaFiles.add(write(sources.resolve(pin.resource()), bytes));
                    else write(classes.resolve(pin.resource()), bytes);
                    provenance.put(pin.upstream(), pin.digest());
                }
            }
            for (var annotation : checked.annotations()) {
                var file = sources.resolve("ceylon/language/" + annotation.owner() + ".java");
                javaFiles.add(write(file, project(annotation).getBytes(StandardCharsets.UTF_8)));
            }
            var emitted = addCheckedDeclarations(checked, sources, classes, javaFiles, provenance);
            recordJvmOrigins(checked, emitted, classes);
            recordNativeObjects(checked, emitted, classes);
            recordCheckedSourceMap(emitted, classes);
            var diagnostics = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            if (!IsolatedJavac.compile(javaFiles, classes, List.of(), diagnostics, writer, manager -> manager))
                throw new IOException("Language library javac failed: " + diagnostics.getDiagnostics() + "\n" + writer);
            var record = new StringBuilder("upstream-revision\t").append(REVISION).append('\n');
            provenance.put("language/src/ceylon/language/annotations.ceylon",
                    VerifiedLanguageSlice.sourceDigests().get("language/src/ceylon/language/annotations.ceylon"));
            provenance.put("language/src/ceylon/language/className.ceylon",
                    VerifiedLanguageSlice.sourceDigests().get("language/src/ceylon/language/className.ceylon"));
            provenance.forEach((path, digest) -> record.append(digest).append('\t').append(path).append('\n'));
            write(classes.resolve("META-INF/ceylon-fenix/library-sources.tsv"), record.toString().getBytes(StandardCharsets.UTF_8));
            recordEntries(classes);
            var jar = stage.resolve("library.jar");
            packageClasses(classes, jar);
            new OutputPublication().publish(jar, output);
        } finally {
            try (var paths = Files.walk(stage)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }

    private static Map<String, JavaEmitter.Output> addCheckedDeclarations(VerifiedLanguageSlice checked, Path root, Path classes, List<Path> javaFiles,
            Map<String, String> provenance) throws IOException {
        var diagnostics = new ArrayList<org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic>();
        var units = new ArrayList<>(checked.orderingUnits());
        units.add(checked.finished().unit());
        provenance.putAll(VerifiedLanguageSlice.finishedSourceDigests());
        var iterationUnits = Set.of(checked.iterator().unit().sourceName(), checked.emptyIterator().unit().sourceName(),
                checked.iterationParent().sourceName(), checked.iterable().unit().sourceName());
        units.add(checked.iterationParent());
        units.add(checked.iterable().unit());
        units.add(checked.iterator().unit());
        units.add(checked.emptyIterator().unit());
        units.addAll(checked.callableContracts());
        var nativeBases = reifiedNativeParents(checked.nativeBases(), javaFiles);
        if (!nativeBases.isEmpty()) {
            units.add(checked.nativeBases());
            var source = VerifiedNominalRuntime.Source.BASES;
            provenance.put(source.upstream(), source.digest());
        }
        for (var unit : checked.booleanUnits()) {
            var source = VerifiedLanguageSlice.BOOLEAN_SOURCES.stream().filter(pin -> pin.source().equals(unit.sourceName()))
                    .findFirst().orElseThrow();
            provenance.put("language/src/ceylon/language/" + source.name() + ".ceylon", source.sha256());
            if (unit.compilationUnit().getDeclarations().stream().anyMatch(declaration -> !declaration.getDeclarationModel().isNative()))
                units.add(unit);
        }
        for (var nativeSource : NativeNumbers.stage(root, Set.of(LanguageRuntime.EXCEPTION))) {
            provenance.put("jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric/" + nativeSource.getFileName(),
                    NativeNumbers.digest(Files.readAllBytes(nativeSource)));
            javaFiles.add(nativeSource);
        }
        provenance.put("language/src/ceylon/language/Callable.ceylon", VerifiedLanguageSlice.CALLABLE_SHA256);
        for (var source : VerifiedSequences.PINS) if (checked.callableContracts().stream().anyMatch(unit -> unit.sourceName().equals(source.source())))
            provenance.put("language/src/ceylon/language/" + source.name() + ".ceylon", source.sha256());
        for (var source : VerifiedStreamUnit.RESOURCES) if (iterationUnits.contains(source.source()))
            provenance.put("language/src/ceylon/language/" + source.name() + ".ceylon", source.sha256());
        for (var source : VerifiedSequences.PINS) if (iterationUnits.contains(source.source()))
            provenance.put("language/src/ceylon/language/" + source.name() + ".ceylon", source.sha256());
        var nativeByte = checked.nativeNumbers().bytes().getType();
        for (var protocol : checked.numericProtocols()) {
            if (nativeByte.getSupertype(protocol.declaration()) == null) continue;
            units.add(protocol.unit());
        }
        for (var body : checked.publishedJvmDeclarations()) {
            units.add(body.unit());
            provenance.put(body.leaf().upstream(), body.leaf().digest());
        }
        for (var object : checked.runtimeObjects()) {
            units.add(object.unit());
            var source = Arrays.stream(VerifiedRuntimeObjects.Source.values())
                    .filter(candidate -> candidate.path().equals(object.unit().sourceName())).findFirst().orElseThrow();
            provenance.put(source.upstream(), source.digest());
        }
        var skipped = Collections.newSetFromMap(new IdentityHashMap<org.eclipse.ceylon.model.typechecker.model.Declaration, Boolean>());
        ScalarLowering lowering;
        ScalarIr.Application application;
        do {
            diagnostics.clear();
            lowering = new ScalarLowering(diagnostics);
            application = lowering.lowerVerifiedLibrary(checked, units, skipped, nativeBases);
        } while (skipped.addAll(lowering.rejectedPublicMembers()));
        if (!diagnostics.isEmpty()) throw new IOException("Cannot lower verified library declarations: " + diagnostics);
        var symbols = lowering.verifiedLibraryLinkage(application, units);
        var emitted = JavaEmitter.emitLibrary(application, symbols,
                NativeCallableSlots.read(root.resolve("ceylon/language/Callable.java")),
                nativeBases.stream().map(base -> base.getDeclarationModel().getQualifiedNameString().replace("::", "."))
                        .collect(java.util.stream.Collectors.toUnmodifiableSet()));
        var contracts = new StringBuilder("owner\tview\tparent\n");
        symbols.objects().values().stream().filter(shape -> !shape.parents().isEmpty())
                .sorted(Comparator.comparing(SourceLibrarySymbols.DeclarationShape::binaryName)).forEach(shape -> {
                    for (var parent : shape.parents())
                        contracts.append(shape.binaryName()).append("\tchecked\t").append(parent.logical()).append('\n');
                    for (var parent : shape.physicalParents())
                        contracts.append(shape.binaryName()).append("\tjvm\t").append(parent.javaName()).append('\n');
                });
        write(classes.resolve("META-INF/ceylon-fenix/library-contracts.tsv"), contracts.toString().getBytes(StandardCharsets.UTF_8));
        if (application.objects().stream().anyMatch(object -> object.singleton() instanceof ScalarIr.FirstAccessObject)) {
            emitted.put(LanguageRuntime.INITIALIZATION_ERROR, JavaEmitter.emitInitializationError(checked.initializationError()));
            var support = NativeNumbers.stage(root, Set.of(LanguageRuntime.ASSERTION_ERROR));
            for (var adapted : support)
                provenance.put("jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric/" + adapted.getFileName(),
                        NativeNumbers.digest(Files.readAllBytes(adapted)));
            javaFiles.addAll(support);
            provenance.put("language/src/ceylon/language/InitializationError.ceylon", VerifiedInitializationError.SHA256);
        }
        var protocolOwners = new TreeMap<String, CheckedUnit>();
        for (var protocol : checked.numericProtocols()) if (units.contains(protocol.unit()))
            protocolOwners.put(protocol.declaration().getQualifiedNameString().replace("::", "."), protocol.unit());
        boolean removed;
        do {
            removed = false;
            for (var owner : protocolOwners.keySet()) {
                var output = emitted.get(owner);
                var companion = emitted.get(owner + "$impl");
                if (output != null && java.util.stream.Stream.of(output, companion).filter(Objects::nonNull)
                        .flatMap(unit -> unit.referencedTypes().stream())
                        .anyMatch(type -> type.startsWith("ceylon.language.") && !emitted.containsKey(type))) {
                    emitted.remove(owner);
                    emitted.remove(owner + "$impl");
                    removed = true;
                }
            }
        } while (removed);
        for (var entry : protocolOwners.entrySet()) if (emitted.containsKey(entry.getKey())) {
            var source = VerifiedNumericUnit.RESOURCES.stream()
                    .filter(resource -> resource.source().equals(entry.getValue().sourceName())).findFirst().orElseThrow();
            provenance.put("language/src/ceylon/language/" + source.name() + ".ceylon", source.sha256());
        }
        for (var entry : emitted.entrySet()) {
            var file = root.resolve(entry.getKey().replace('.', '/') + ".java");
            javaFiles.add(write(file, entry.getValue().source().getBytes(StandardCharsets.UTF_8)));
        }
        provenance.putAll(VerifiedLanguageSlice.comparisonSourceDigests());
        provenance.putAll(VerifiedLanguageSlice.comparableSourceDigests());
        provenance.putAll(VerifiedLanguageSlice.extremaSourceDigests());
        return emitted;
    }

    private static Set<Tree.ClassDefinition> reifiedNativeParents(CheckedUnit bases, List<Path> nativeSources) throws IOException {
        var declarations = new LinkedHashMap<String, Tree.ClassDefinition>();
        for (var site : bases.compilationUnit().getDeclarations()) {
            if (!(site instanceof Tree.ClassDefinition base)) continue;
            var model = base.getDeclarationModel();
            if (model.isShared() && model.isAbstract() && !model.getTypeParameters().isEmpty())
                declarations.put(model.getQualifiedNameString().replace("::", "."), base);
        }
        var selected = new LinkedHashSet<Tree.ClassDefinition>();
        for (var unit : IsolatedJavac.parse(nativeSources)) {
            var imports = unit.getImports().stream().filter(imported -> !imported.isStatic())
                    .map(imported -> imported.getQualifiedIdentifier().toString()).toList();
            for (var type : unit.getTypeDecls()) {
                if (!(type instanceof ClassTree klass)
                        || !(klass.getExtendsClause() instanceof ParameterizedTypeTree parent)) continue;
                var binaryName = parent.getType().toString();
                if (!binaryName.contains(".")) {
                    var simpleName = binaryName;
                    binaryName = imports.stream().filter(imported -> imported.endsWith("." + simpleName))
                            .findFirst().orElse(unit.getPackageName() + "." + binaryName);
                }
                var base = declarations.get(binaryName);
                if (base == null) continue;
                int arity = base.getDeclarationModel().getTypeParameters().size();
                if (parent.getTypeArguments().size() != arity || base.getDeclarationModel().getParameterList() == null
                        || !base.getDeclarationModel().getParameterList().getParameters().isEmpty())
                    throw new IOException("Native superclass requires a checked generic parameter application: " + binaryName);
                var constructorArguments = klass.getMembers().stream().filter(MethodTree.class::isInstance)
                        .map(MethodTree.class::cast).filter(method -> method.getReturnType() == null)
                        .anyMatch(method -> hasDescriptorSuperCall(method, imports, arity));
                if (!constructorArguments) throw new IOException("Missing checked descriptor constructor for " + binaryName);
                selected.add(base);
            }
        }
        return Set.copyOf(selected);
    }

    private static boolean hasDescriptorSuperCall(MethodTree constructor, List<String> imports, int arity) {
        if (constructor.getBody() == null || constructor.getBody().getStatements().isEmpty()
                || !(constructor.getBody().getStatements().getFirst() instanceof ExpressionStatementTree statement)
                || !(statement.getExpression() instanceof MethodInvocationTree call)
                || !call.getMethodSelect().toString().equals("super") || call.getArguments().size() != arity) return false;
        var descriptorType = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
        var descriptors = constructor.getParameters().stream()
                .filter(parameter -> parameter.getType().toString().equals(descriptorType)
                        || parameter.getType().toString().equals("TypeDescriptor") && imports.contains(descriptorType))
                .map(parameter -> parameter.getName().toString()).toList();
        return call.getArguments().stream().map(Object::toString).toList().equals(descriptors);
    }

    private static void recordJvmOrigins(VerifiedLanguageSlice checked, Map<String, JavaEmitter.Output> emitted,
            Path root) throws IOException {
        var bindings = new StringBuilder();
        var mappings = new StringBuilder();
        for (var body : checked.publishedJvmDeclarations()) {
            var declaration = (TypedDeclaration)body.implementation().getDeclarationModel();
            var owner = declaration.getQualifiedNameString().replace("::", ".") + "_";
            var member = declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function
                    ? declaration.getName() : "get_";
            var abi = CheckedLibraryExports.descriptor(CheckedLibraryExports.argumentCarriers(declaration),
                    CheckedLibraryExports.carrier(declaration.getType()));
            var used = new LinkedHashSet<PlatformJavaMembers.Key>();
            body.implementation().visit(new Visitor() {
                @Override public void visit(Tree.StaticMemberOrTypeExpression expression) {
                    var target = body.symbols().get(expression.getDeclaration());
                    if (target != null) used.add(target.key());
                    super.visit(expression);
                }
            });
            for (var target : used)
                bindings.append(body.leaf().upstream()).append('\t').append(target.owner()).append('\t')
                        .append(target.name()).append('\t').append(target.descriptor()).append('\t')
                        .append(owner).append('\t').append(member).append('\t').append(abi).append('\n');
            mappings.append(Objects.requireNonNull(emitted.get(owner)).sourceMap());
        }
        var metadata = root.resolve("META-INF/ceylon-fenix");
        write(metadata.resolve("jvm-leaf-bindings.tsv"), bindings.toString().getBytes(StandardCharsets.UTF_8));
        write(metadata.resolve("jvm-leaf-source-map.tsv"), mappings.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void recordNativeObjects(VerifiedLanguageSlice checked, Map<String, JavaEmitter.Output> emitted,
            Path root) throws IOException {
        var bindings = new StringBuilder("declaration\tbackend\tform\towner\tmember\tdescriptor\n");
        var platform = new StringBuilder("owner\tmember\tdescriptor\tform\n");
        var mapping = new StringBuilder();
        for (var object : checked.runtimeObjects()) {
            var checkedName = object.header().getDeclarationModel().getName();
            var owner = object.unit().packageName() + "." + SourceLibrarySymbols.ownerName(checkedName, false);
            bindings.append(checkedName).append("\tjvm\tsingleton\t").append(owner).append("\tget_\t()L")
                    .append(owner.replace('.', '/')).append(";\n");
            for (var property : object.properties()) {
                var member = property.getDeclarationModel();
                var form = property.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression
                        ? "computed" : "stored";
                bindings.append(checkedName).append('.').append(member.getName())
                        .append(member.isNativeImplementation() ? "\tjvm\t" : "\tshared\t").append(form)
                        .append('\t').append(owner).append('\t').append(CheckedLibraryExports.memberName(member))
                        .append('\t').append(CheckedLibraryExports.descriptor(List.of(), CheckedLibraryExports.carrier(member.getType())))
                        .append('\n');
            }
            object.platform().values().stream().distinct()
                    .sorted(Comparator.comparing((PlatformJavaMembers.Member target) -> target.key().owner())
                            .thenComparing(target -> target.key().name()).thenComparing(target -> target.key().descriptor()))
                    .forEach(target -> platform.append(target.key().owner()).append('\t').append(target.key().name())
                            .append('\t').append(target.key().descriptor()).append('\t')
                            .append(target.field() ? "field" : target.property() ? "bean" : "method").append('\n'));
            mapping.append(Objects.requireNonNull(emitted.get(owner)).sourceMap());
        }
        var metadata = root.resolve("META-INF/ceylon-fenix");
        write(metadata.resolve("runtime-object-bindings.tsv"), bindings.toString().getBytes(StandardCharsets.UTF_8));
        write(metadata.resolve("runtime-platform-bindings.tsv"), platform.toString().getBytes(StandardCharsets.UTF_8));
        write(metadata.resolve("runtime-object-source-map.tsv"), mapping.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void recordEntries(Path root) throws IOException {
        var entries = new TreeMap<String, byte[]>();
        try (var files = Files.walk(root)) {
            for (var file : files.filter(Files::isRegularFile).toList())
                entries.put(root.relativize(file).toString().replace(File.separatorChar, '/'), Files.readAllBytes(file));
        }
        var record = new StringBuilder("path\tbytes\tsha256\n");
        entries.forEach((name, bytes) -> record.append(name).append('\t').append(bytes.length).append('\t')
                .append(NativeNumbers.digest(bytes)).append('\n'));
        write(root.resolve("META-INF/ceylon-fenix/library-entries.tsv"), record.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void recordCheckedSourceMap(Map<String, JavaEmitter.Output> emitted, Path root) throws IOException {
        var mappings = new StringBuilder("owner\tjava-line\tsource\tline\tcolumn\n");
        new TreeMap<>(emitted).forEach((owner, output) ->
            output.sourceMap().lines().forEach(line -> mappings.append(owner).append('\t').append(line).append('\n')));
        write(root.resolve("META-INF/ceylon-fenix/library-source-map.tsv"), mappings.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static Pin metadata(String name, String digest) {
        var path = "org/eclipse/ceylon/compiler/java/metadata/" + name + ".java";
        return new Pin(path, "model/src/" + path, digest);
    }

    private static String project(AnnotationProjection annotation) {
        var targets = String.join(", ", annotation.targets().stream().sorted()
                .map(target -> "ElementType." + target.name()).toList());
        var member = annotation.stringSequence()
                .map(name -> "java.lang.String[] " + name + "() default {};").orElse("");
        return """
                package ceylon.language;
                import java.lang.annotation.*;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                @Retention(RetentionPolicy.RUNTIME)
                @Target({%s})
                @Ignore
                public @interface %s { %s }
                """.formatted(targets, annotation.owner(), member);
    }

    private static Path write(Path file, byte[] content) throws IOException {
        Files.createDirectories(file.getParent());
        return Files.write(file, content);
    }

    static void packageClasses(Path classes, Path jar) throws IOException {
        Comparator<Path> order = Comparator.comparing(file -> classes.relativize(file).toString().replace(File.separatorChar, '/'));
        try (var files = Files.walk(classes);
             var archive = new JarOutputStream(Files.newOutputStream(jar))) {
            for (var file : files.filter(Files::isRegularFile).sorted(order).toList()) {
                var name = classes.relativize(file).toString().replace(File.separatorChar, '/');
                var entry = new JarEntry(name);
                entry.setTime(0);
                archive.putNextEntry(entry);
                Files.copy(file, archive);
                archive.closeEntry();
            }
        }
    }
}
