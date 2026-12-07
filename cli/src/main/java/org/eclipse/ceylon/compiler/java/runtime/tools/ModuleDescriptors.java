package org.eclipse.ceylon.compiler.java.runtime.tools;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.common.Backends;
import org.eclipse.ceylon.common.ModuleUtil;
import org.eclipse.ceylon.compiler.typechecker.analyzer.*;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.Modules;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.util.ModuleManager;

/** Syntax/descriptor phases only: no language bootstrap, typechecking, or dependency lookup. */
public final class ModuleDescriptors {
    private ModuleDescriptors() {}
    public enum ImportKind { CEYLON, COORDINATES }
    public record Import(String name, String version, ImportKind kind, boolean shared,
                         boolean optional, List<String> nativeBackends) {
        public Import { nativeBackends = List.copyOf(nativeBackends); }
    }
    public record Description(Path descriptor, String name, String version, String groupId,
                              String artifactId, List<String> nativeBackends, List<Import> imports) {
        public Description { nativeBackends = List.copyOf(nativeBackends); imports = List.copyOf(imports); }
        public String coordinates() { return groupId + ":" + artifactId + ":" + version; }
    }

    public static Description read(Path descriptor) throws IOException {
        return read(descriptor, StandardCharsets.UTF_8);
    }

    public static Description read(Path descriptor, Charset encoding) throws IOException {
        var parsed = CeylonParserFacade.parse(descriptor.toString(), Files.readString(descriptor, encoding));
        if (!parsed.successful()) throw new IOException("Invalid descriptor " + descriptor + ": " + parsed.diagnostics());
        var root = parsed.compilationUnit();
        if (root.getModuleDescriptors().size() != 1) throw new IOException("Expected one module descriptor: " + descriptor);
        var ast = root.getModuleDescriptors().getFirst();
        var manager = new ModuleManager();
        var modules = new Modules(); manager.initCoreModules(modules);
        String name = String.join(".", ast.getImportPath().getIdentifiers().stream().map(identifier -> {
            String text = identifier.getText();
            return text.startsWith("\\i") || text.startsWith("\\I") ? text.substring(2) : text;
        }).toList());
        var pkg = manager.createPackage(name, modules.getDefaultModule());
        var unit = new Unit(); unit.setFilename("module.ceylon"); unit.setPackage(pkg);
        unit.setSupportedBackends(Backends.ANY); root.setUnit(unit);
        root.visit(new LiteralVisitor());
        var links = new ModuleSourceMapper();
        var visitor = new ModuleVisitor(manager, links, pkg, true);
        root.visit(visitor); visitor.setPhase(ModuleVisitor.Phase.REMAINING); root.visit(visitor);
        var errors = new ArrayList<String>();
        root.visit(new Visitor() {
            @Override public void handleException(Exception e, Node n) { throw new IllegalStateException(e); }
            @Override public void visitAny(Node n) {
                for (var error : n.getErrors()) if (!error.isWarning())
                    errors.add(error.getLine() + ": " + error.getMessage());
                super.visitAny(n);
            }
        });
        if (!errors.isEmpty()) throw new IOException("Invalid descriptor " + descriptor + ": " + String.join("; ", errors));
        var model = visitor.getMainModule();
        var coordinates = ModuleUtil.getMavenCoordinates(name);
        String group = model.getGroupId() == null ? coordinates[0] : model.getGroupId();
        String artifact = model.getArtifactId() != null ? model.getArtifactId()
                : model.getGroupId() == null ? coordinates[1] : name;
        var imports = new ArrayList<Import>();
        for (var item : ast.getImportModuleList().getImportModules()) {
            var dependency = model.getImports().stream().filter(i -> i.getModule().getNameAsString().equals(item.getName()))
                    .findFirst().orElseThrow(() -> new IOException("Unsupported module import: " + item.getName()));
            String imported = dependency.getModule().getNameAsString();
            if (imported.startsWith("maven:")) imported = imported.substring(6);
            imports.add(new Import(imported, dependency.getModule().getVersion(),
                    imported.contains(":") ? ImportKind.COORDINATES : ImportKind.CEYLON,
                    dependency.isExport(), dependency.isOptional(), backends(dependency.getNativeBackends())));
        }
        return new Description(descriptor.toAbsolutePath().normalize(), name, model.getVersion(), group, artifact,
                backends(model.getNativeBackends()), imports);
    }

    public static List<Description> scan(List<Path> inputs, Charset encoding) throws IOException {
        var files = new TreeSet<Path>();
        for (Path input : inputs) {
            if (Files.isDirectory(input)) try (var walk = Files.walk(input)) {
                for (Path path : walk.filter(p -> p.getFileName().toString().equals("module.ceylon"))
                        .filter(Files::isRegularFile).toList()) files.add(path.toRealPath());
            } else files.add(input.toRealPath());
        }
        var result = new ArrayList<Description>();
        var names = new HashSet<String>();
        for (Path path : files) {
            var description = read(path, encoding);
            if (!names.add(description.name())) throw new IOException("Duplicate module descriptor: " + description.name());
            result.add(description);
        }
        return List.copyOf(result);
    }

    private static List<String> backends(Backends backends) {
        var names = new TreeSet<String>();
        for (var backend : backends) names.add(backend.nativeAnnotation);
        return List.copyOf(names);
    }
}
