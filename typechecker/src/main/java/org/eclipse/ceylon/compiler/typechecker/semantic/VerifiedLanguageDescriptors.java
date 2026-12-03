package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleFinder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.analyzer.LiteralVisitor;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;

/** Verifies the pinned module and package declarations for the trusted JVM library build. */
public final class VerifiedLanguageDescriptors {
    private static final String SOURCE_ROOT = "language/src/";
    private static final List<Pin> PINS = List.of(
            new Pin("ceylon/language/module.ceylon", "f3f673cba00de9f0f364335cae963578b9d2d6b2a3fa4ddfdb5ae0f51f44470b"),
            new Pin("ceylon/language/package.ceylon", "b0bb14a9626f8a1feb6e3a76952d034e102b0fe091f4c1c78060726a644334ef"),
            new Pin("ceylon/language/impl/package.ceylon", "4a44db2938152b31310e9c100339bb148b321e1a2ff58ff76e2fdcf2ee9ddd4d"),
            new Pin("ceylon/language/meta/package.ceylon", "91e79adb553acab9f032d4c2ae7d7c04bfae098dd07d7036fdc3bbf0d6fa6717"),
            new Pin("ceylon/language/meta/declaration/package.ceylon", "196740077b5c9f602cdc2aec3089f51e26fd8e2a882489cb913bc523e22b6c2e"),
            new Pin("ceylon/language/meta/model/package.ceylon", "6c240e327e6d6b64181e5cefba3a1cd76d692f47706c6a66970c21aa2052e1b2"),
            new Pin("ceylon/language/serialization/package.ceylon", "059026005286fc8c0e84497318be79c1605d97ff45aad0f70cdf2d1fb13048ee"));

    private record Pin(String path, String sha256) {}

    public record Annotation(String name, List<String> arguments) {}

    public record JvmImport(String name, String declaredVersion, String systemModule,
                           List<Annotation> annotations) {}

    public record Module(String name, String version, String namespace, String group,
                         List<Annotation> annotations, JvmImport jvmImport) {}

    public record Package(String name, boolean shared, List<Annotation> annotations) {}

    private final Module module;
    private final List<Package> packages;
    private final Map<String, String> sourceDigests;

    private VerifiedLanguageDescriptors(Module module, List<Package> packages, Map<String, String> sourceDigests) {
        this.module = module;
        this.packages = List.copyOf(packages);
        this.sourceDigests = Map.copyOf(sourceDigests);
    }

    public Module module() { return module; }
    public List<Package> packages() { return packages; }
    public Map<String, String> sourceDigests() { return sourceDigests; }

    public static boolean selects(String name) {
        return PINS.stream().anyMatch(pin -> name.equals(LanguageBootstrap.ROOT + pin.path()));
    }

    public static VerifiedLanguageDescriptors check(Function<String, InputStream> resources) throws IOException {
        var module = verifyModule(PINS.getFirst().path(), read(PINS.getFirst(), resources));
        var packages = new ArrayList<Package>();
        var sourceDigests = new LinkedHashMap<String, String>();
        sourceDigests.put(SOURCE_ROOT + PINS.getFirst().path(), PINS.getFirst().sha256());
        for (var pin : PINS.subList(1, PINS.size())) {
            packages.add(verifyPackage(pin.path(), read(pin, resources)));
            sourceDigests.put(SOURCE_ROOT + pin.path(), pin.sha256());
        }
        return new VerifiedLanguageDescriptors(module, packages, sourceDigests);
    }

    private static Tree.CompilationUnit read(Pin pin, Function<String, InputStream> resources) throws IOException {
        var resource = LanguageBootstrap.ROOT + pin.path();
        try (var stream = resources.apply(resource)) {
            if (stream == null) throw new IOException("Missing pinned language descriptor: " + resource);
            var bytes = stream.readAllBytes();
            if (!digest(bytes).equals(pin.sha256())) throw new IOException("Pinned language descriptor mismatch: " + resource);
            return parse(pin.path(), new String(bytes, StandardCharsets.UTF_8));
        }
    }

    static Tree.CompilationUnit parse(String path, String source) throws IOException {
        var parsed = CeylonParserFacade.parse(SOURCE_ROOT + path, source);
        if (!parsed.successful())
            throw new IOException("Invalid language descriptor: " + parsed.diagnostics());
        var root = parsed.compilationUnit();
        root.visit(new LiteralVisitor());
        var invalid = new ArrayList<String>();
        root.visit(new Visitor() {
            @Override public void visitAny(Node node) {
                for (var message : node.getErrors())
                    if (!message.isWarning()) invalid.add(message.getMessage());
                super.visitAny(node);
            }
        });
        require(invalid.isEmpty(), path, "invalid literal: " + invalid);
        require(root.getCompilerAnnotations().isEmpty() && root.getDeclarations().isEmpty()
                && root.getImportList().getImports().isEmpty(), path, "expected a descriptor-only unit");
        return root;
    }

    static Module verifyModule(String path, Tree.CompilationUnit root) throws IOException {
        require(root.getModuleDescriptors().size() == 1 && root.getPackageDescriptors().isEmpty(),
                path, "expected one module descriptor");
        var declaration = root.getModuleDescriptors().getFirst();
        var name = pathName(declaration.getImportPath());
        var version = quoted(declaration.getVersion());
        var namespace = declaration.getNamespace() == null ? "" : declaration.getNamespace().getText();
        var group = quoted(declaration.getGroupQuotedLiteral());
        require(name.equals(LanguageBootstrap.MODULE_NAME) && version.equals(LanguageBootstrap.MODULE_VERSION)
                && namespace.equals("maven") && group.equals("org.ceylon-lang")
                && declaration.getGroupImportPath() == null && declaration.getArtifact() == null
                && declaration.getClassifier() == null && declaration.getCompilerAnnotations().isEmpty(),
                path, "expected the pinned ceylon.language module coordinates");
        var imports = declaration.getImportModuleList();
        require(imports.getConstants().isEmpty() && imports.getImportModules().size() == 1,
                path, "expected one platform module import");
        return new Module(name, version, namespace, group,
                annotations(path, declaration.getAnnotationList(), Set.of("doc", "label", "by", "license")),
                verifyJvmImport(path, imports.getImportModules().getFirst()));
    }

    private static JvmImport verifyJvmImport(String path, Tree.ImportModule declaration) throws IOException {
        var name = pathName(declaration.getImportPath());
        var version = quoted(declaration.getVersion());
        var annotations = annotations(path, declaration.getAnnotationList(), Set.of("native"));
        require(name.equals("java.base") && version.equals("7")
                && annotations.equals(List.of(new Annotation("native", List.of("jvm"))))
                && declaration.getNamespace() == null && declaration.getQuotedLiteral() == null
                && declaration.getArtifact() == null && declaration.getClassifier() == null
                && declaration.getConstantVersion() == null && declaration.getCompilerAnnotations().isEmpty(),
                path, "expected the JVM-only java.base \"7\" import");
        var systemModule = ModuleFinder.ofSystem().find(name).flatMap(reference -> reference.location())
                .filter(uri -> uri.toString().equals("jrt:/" + name))
                .orElseThrow(() -> new IOException(SOURCE_ROOT + path + ": installed JDK module unavailable: " + name));
        return new JvmImport(name, version, systemModule.toString(), annotations);
    }

    static Package verifyPackage(String path, Tree.CompilationUnit root) throws IOException {
        require(root.getPackageDescriptors().size() == 1 && root.getModuleDescriptors().isEmpty(),
                path, "expected one package descriptor");
        var declaration = root.getPackageDescriptors().getFirst();
        var expected = path.substring(0, path.lastIndexOf('/')).replace('/', '.');
        var name = pathName(declaration.getImportPath());
        require(name.equals(expected) && declaration.getCompilerAnnotations().isEmpty(),
                path, "expected package " + expected + ", got " + name);
        var annotations = annotations(path, declaration.getAnnotationList(),
                Set.of("doc", "by", "tagged", "since", "shared"));
        var shared = annotations.stream().anyMatch(annotation -> annotation.name().equals("shared"));
        require(shared != name.equals("ceylon.language.impl"), path, "unexpected package visibility for " + name);
        return new Package(name, shared, annotations);
    }

    private static List<Annotation> annotations(String path, Tree.AnnotationList list, Set<String> allowed) throws IOException {
        var values = new LinkedHashMap<String, Annotation>();
        var doc = list.getAnonymousAnnotation();
        if (doc != null) {
            require(doc.getStringLiteral() != null && allowed.contains("doc"), path, "unexpected documentation annotation");
            values.put("doc", new Annotation("doc", List.of(doc.getStringLiteral().getText())));
        }
        for (var annotation : list.getAnnotations()) {
            var name = ((Tree.BaseMemberExpression) annotation.getPrimary()).getIdentifier().getText();
            require(allowed.contains(name) && !name.equals("doc") && !values.containsKey(name)
                    && annotation.getPositionalArgumentList() != null, path, "unsupported descriptor annotation " + name);
            var arguments = new ArrayList<String>();
            for (var argument : annotation.getPositionalArgumentList().getPositionalArguments()) {
                if (!(argument instanceof Tree.ListedArgument listed)
                        || !(listed.getExpression().getTerm() instanceof Tree.StringLiteral literal))
                    throw new IOException(SOURCE_ROOT + path + ": expected string literal argument to " + name);
                arguments.add(literal.getText());
            }
            boolean validArity = switch (name) {
                case "by", "tagged" -> !arguments.isEmpty();
                case "shared" -> arguments.isEmpty();
                default -> arguments.size() == 1;
            };
            require(validArity, path, "unexpected argument count for " + name);
            values.put(name, new Annotation(name, List.copyOf(arguments)));
        }
        return List.copyOf(values.values());
    }

    private static String pathName(Tree.ImportPath path) {
        return path == null ? "" : TreeUtil.formatPath(path.getIdentifiers());
    }

    private static String quoted(Tree.QuotedLiteral literal) {
        return literal == null ? "" : literal.getText().substring(1, literal.getText().length() - 1);
    }

    private static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private static void require(boolean condition, String path, String message) throws IOException {
        if (!condition) throw new IOException(SOURCE_ROOT + path + ": " + message);
    }
}
