package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.module.ModuleFinder;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;
import org.eclipse.ceylon.model.typechecker.util.JdkModules;

/** Reports omitted legacy source-path context without adding inputs or suppressing diagnostics. */
final class LegacyCorpusContext {
    record OmittedModule(String descriptor, List<String> missing) {
        String cause() {
            return "runner context: native(\"jvm\") module descriptor omitted (needs: "
                    + (missing.isEmpty() ? "no additional imports" : String.join(", ", missing)) + ")";
        }
    }

    static OmittedModule omittedNativeModule(Path root, List<SourceUnit> sources, String source,
                                             Set<String> available) throws IOException {
        Path file = root.resolve(source).normalize();
        if (!file.startsWith(root)) return null;
        for (Path parent = file.getParent(); parent != null && !parent.equals(root); parent = parent.getParent()) {
            Path descriptor = parent.resolve("module.ceylon");
            if (!Files.isRegularFile(descriptor)) continue;
            String name = root.relativize(descriptor).toString().replace('\\', '/');
            if (sources.stream().anyMatch(s -> s.sourceName().replace('\\', '/').equals(name))) return null;
            var parsed = CeylonParserFacade.parse(name, Files.readString(descriptor));
            if (!parsed.successful() || parsed.compilationUnit().getModuleDescriptors().size() != 1) return null;
            var module = parsed.compilationUnit().getModuleDescriptors().getFirst();
            if (!TreeUtil.getNativeBackend(module.getAnnotationList(), null).supports(Backend.Java)) return null;
            var missing = new TreeSet<String>();
            if (module.getImportModuleList() != null) for (var dependency : module.getImportModuleList().getImportModules()) {
                String imported = dependency.getImportPath() == null ? unquote(dependency.getQuotedLiteral().getText())
                        : TreeUtil.formatPath(dependency.getImportPath().getIdentifiers());
                String version = dependency.getVersion() == null ? "<constant>" : unquote(dependency.getVersion().getText());
                String canonical = JdkModules.canonicalName(imported, version);
                boolean platform = JdkModules.supportedVersion(version) && ModuleFinder.ofSystem().find(canonical).isPresent();
                if (!platform && !available.contains(canonical + "/" + version)) missing.add(imported + "/" + version);
            }
            return new OmittedModule(name, List.copyOf(missing));
        }
        return null;
    }

    private static String unquote(String text) {
        return text.length() >= 2 && (text.startsWith("\"") || text.startsWith("'"))
                ? text.substring(1, text.length() - 1) : text;
    }
}
