package org.eclipse.ceylon.fenix.jvm;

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
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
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
            var emitted = addCheckedDeclarations(checked, sources, javaFiles, provenance);
            recordJvmOrigins(checked, emitted, classes);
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

    private static Map<String, JavaEmitter.Output> addCheckedDeclarations(VerifiedLanguageSlice checked, Path root, List<Path> javaFiles,
            Map<String, String> provenance) throws IOException {
        var diagnostics = new ArrayList<org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic>();
        var units = new ArrayList<>(checked.orderingUnits());
        units.add(checked.finished().unit());
        provenance.putAll(VerifiedLanguageSlice.finishedSourceDigests());
        var nativeByte = checked.nativeNumbers().bytes().getType();
        for (var protocol : checked.numericProtocols()) {
            if (nativeByte.getSupertype(protocol.declaration()) == null) continue;
            units.add(protocol.unit());
        }
        for (var body : checked.publishedJvmDeclarations()) {
            units.add(body.unit());
            provenance.put(body.leaf().upstream(), body.leaf().digest());
        }
        var lowering = new ScalarLowering(diagnostics);
        var application = lowering.lowerVerifiedLibrary(checked, units);
        if (!diagnostics.isEmpty()) throw new IOException("Cannot lower verified library declarations: " + diagnostics);
        var symbols = lowering.verifiedLibraryLinkage(application, units);
        var emitted = JavaEmitter.emitLibrary(application, symbols);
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

    private static void recordEntries(Path root) throws IOException {
        var entries = new TreeMap<String, byte[]>();
        try (var files = Files.walk(root)) {
            for (var file : files.filter(Files::isRegularFile).toList())
                entries.put(root.relativize(file).toString().replace(File.separatorChar, '/'), Files.readAllBytes(file));
        }
        var record = new StringBuilder();
        entries.forEach((name, bytes) -> record.append(name).append('\t').append(bytes.length).append('\t')
                .append(NativeNumbers.digest(bytes)).append('\n'));
        write(root.resolve("META-INF/ceylon-fenix/library-entries.tsv"), record.toString().getBytes(StandardCharsets.UTF_8));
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
