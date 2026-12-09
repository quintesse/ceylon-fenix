/*
 * Copyright Red Hat Inc. and/or its affiliates and other contributors
 * as indicated by the authors tag. All rights reserved.
 *
 * This copyrighted material is made available to anyone wishing to use,
 * modify, copy, or redistribute it subject to the terms and conditions
 * of the GNU General Public License version 2.
 *
 * This particular file is subject to the "Classpath" exception as provided in the
 * LICENSE file that accompanied this code.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT A
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License,
 * along with this distribution; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA  02110-1301, USA.
 */

package org.eclipse.ceylon.ceylondoc;

import static org.eclipse.ceylon.ceylondoc.Util.join;

import java.awt.Desktop;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

import org.eclipse.ceylon.ceylondoc.Util.ReferenceableComparatorByName;
import org.eclipse.ceylon.common.Constants;
import org.eclipse.ceylon.common.FileUtil;
import org.eclipse.ceylon.common.ModuleSpec;
import org.eclipse.ceylon.common.log.Logger;
import org.eclipse.ceylon.common.tool.Argument;
import org.eclipse.ceylon.common.tool.Description;
import org.eclipse.ceylon.common.tool.Hidden;
import org.eclipse.ceylon.common.tool.Option;
import org.eclipse.ceylon.common.tool.OptionArgument;
import org.eclipse.ceylon.common.tool.ParsedBy;
import org.eclipse.ceylon.common.tool.RemainingSections;
import org.eclipse.ceylon.common.tool.StandardArgumentParsers;
import org.eclipse.ceylon.common.tool.Summary;
import org.eclipse.ceylon.common.tools.CeylonTool;
import org.eclipse.ceylon.compiler.typechecker.analyzer.ModuleSourceMapper;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.cli.LocalInputsTool;
import org.eclipse.ceylon.compiler.java.runtime.tools.*;
import org.eclipse.ceylon.fenix.jvm.DocumentationModels;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import java.nio.file.Path;
import java.nio.charset.Charset;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.compiler.typechecker.tree.Walker;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.CompilationUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.Expression;
import org.eclipse.ceylon.model.cmr.ArtifactResult;
import org.eclipse.ceylon.model.loader.AbstractModelLoader;
import org.eclipse.ceylon.model.typechecker.model.Annotation;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Element;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.FunctionOrValue;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.NothingType;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Referenceable;
import org.eclipse.ceylon.model.typechecker.model.Scope;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeAlias;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;
import org.eclipse.ceylon.model.typechecker.util.ModuleManager;

@Summary("Generates HTML API documentation from local Ceylon sources")
@Description("Uses explicit local dependencies and the installed runtime. No repository lookup or downloads.")
public class CeylonDocTool extends LocalInputsTool {
    private String out = "modules";
    @OptionArgument(argumentName="directory")
    public void setOut(String out) { this.out = out; }
    public Logger getLogger() { return richLog; }
    private String encoding = "UTF-8";
    private String header;
    private String footer;
    private boolean includeNonShared;
    private boolean includeSourceCode;
    private boolean ignoreMissingDoc;
    private boolean ignoreMissingThrows;
    private boolean ignoreBrokenLink;
    private boolean browse;
    private boolean bootstrapCeylon;
    private List<File> javaSources = List.of();
    @OptionArgument(longName="java-source", argumentName="directory")
    @Description("Explicit native Java source root for language-module bootstrap documentation; repeatable.")
    public void setJavaSource(List<File> roots) { javaSources = roots; }
    private String resourceFolder;
    private List<File> sourceFolders = Arrays.asList(new File("source"));
    private List<File> docFolders = Arrays.asList(new File("doc"));
    private List<String> moduleSpecs = Arrays.asList("*");
    private List<String> links = new LinkedList<String>();

    private final Set<Module> allModules = new java.util.LinkedHashSet<>();
    protected Set<Module> getModules() { return allModules; }
    private Module currentModule;
    private File tempDestDir;
    private final List<DocUnit> phasedUnits = new LinkedList<DocUnit>();
    private final List<Module> modules = new LinkedList<Module>();
    private final Map<TypeDeclaration, List<Class>> subclasses = new IdentityHashMap<TypeDeclaration, List<Class>>();
    private final Map<TypeDeclaration, List<ClassOrInterface>> satisfyingClassesOrInterfaces = new IdentityHashMap<TypeDeclaration, List<ClassOrInterface>>();
    private final Map<TypeDeclaration, List<Function>> annotationConstructors = new IdentityHashMap<TypeDeclaration, List<Function>>();
    private final Map<Referenceable, DocUnit> modelUnitMap = new IdentityHashMap<Referenceable, DocUnit>();
    private final Map<Referenceable, Node> modelNodeMap = new IdentityHashMap<Referenceable, Node>();
    private final Map<Parameter, DocUnit> parameterUnitMap = new IdentityHashMap<Parameter, DocUnit>();
    private final Map<Parameter, Node> parameterNodeMap = new IdentityHashMap<Parameter, Node>();
    private final Map<String, Boolean> moduleUrlAvailabilityCache = new HashMap<String, Boolean>();
    protected Logger richLog;

    public CeylonDocTool() {
        resourceFolder = ".resources";
        richLog = new CeylondLogger(true, false);
    }
    @OptionArgument(argumentName="encoding")
    @Description("Sets the encoding used for reading source files (default: UTF-8)")
    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    public String getEncoding(){
        return encoding;
    }

    @OptionArgument(argumentName="header")
    @Description("Sets the header text to be placed at the top of each page.")
    public void setHeader(String header) {
        this.header = header;
    }

    public String getHeader() {
        return header;
    }

    @OptionArgument(argumentName="footer")
    @Description("Sets the footer text to be placed at the bottom of each page.")
    public void setFooter(String footer) {
        this.footer = footer;
    }

    public String getFooter() {
        return footer;
    }

    @Option(longName="non-shared")
    @Description("Includes documentation for package-private declarations.")
    public void setIncludeNonShared(boolean includeNonShared) {
        this.includeNonShared = includeNonShared;
    }

    public boolean isIncludeNonShared() {
        return includeNonShared;
    }

    @Option(longName="source-code")
    @Description("Includes source code in the generated documentation.")
    public void setIncludeSourceCode(boolean includeSourceCode) {
        this.includeSourceCode = includeSourceCode;
    }

    public boolean isIncludeSourceCode() {
        return includeSourceCode;
    }

    @Option(longName = "ignore-missing-doc")
    @Description("Do not print warnings about missing documentation.")
    public void setIgnoreMissingDoc(boolean ignoreMissingDoc) {
        this.ignoreMissingDoc = ignoreMissingDoc;
    }

    @Option(longName = "ignore-missing-throws")
    @Description("Do not print warnings about missing throws annotation.")
    public void setIgnoreMissingThrows(boolean ignoreMissingThrows) {
        this.ignoreMissingThrows = ignoreMissingThrows;
    }

    @Option(longName = "ignore-broken-link")
    @Description("Do not print warnings about broken links.")
    public void setIgnoreBrokenLink(boolean ignoreBrokenLink) {
        this.ignoreBrokenLink = ignoreBrokenLink;
    }

    @Hidden
    @Option(longName = "bootstrap-ceylon")
    @Description("Is used when documenting the Ceylon language module.")
    public void setBootstrapCeylon(boolean bootstrapCeylon) {
        this.bootstrapCeylon = bootstrapCeylon;
    }

    @OptionArgument(longName="source", argumentName="dirs")
    @ParsedBy(StandardArgumentParsers.PathArgumentParser.class)
    @Description("An alias for `--src` (default: `./source`)")
    public void setSource(List<File> source) {
        setSourceFolders(source);
    }

    @OptionArgument(longName="src", argumentName="dir")
    @ParsedBy(StandardArgumentParsers.PathArgumentParser.class)
    @Description("A directory containing Ceylon and/or Java source code (default: `./source`)")
    public void setSourceFolders(List<File> sourceFolders) {
        this.sourceFolders = sourceFolders;
    }

    @OptionArgument(longName="doc", argumentName="dirs")
    @ParsedBy(StandardArgumentParsers.PathArgumentParser.class)
    @Description("A directory containing your module documentation (default: `./doc`)")
    public void setDocFolders(List<File> docFolders) {
        this.docFolders = docFolders;
    }

    @Argument(argumentName="modules", multiplicity="*")
    public void setModuleSpecs(List<String> moduleSpecs) {
        this.moduleSpecs = moduleSpecs;
    }

    public List<String> getLinks() {
        return links;
    }

    @OptionArgument(longName="link", argumentName="dir-or-url")
    @Description("The URL or path of a module repository containing " +
            "documentation for external dependencies." +
            "\n\n" +
            "The URL must use one of the supported protocols " +
            "(http://, https:// or file://) or be a path to a directory. " +
            "The argument can start with a module name prefix, " +
            "separated from the URL by a `=` character, so that only " +
            "those external modules " +
            "whose name begins with the prefix will be linked using that URL.\n" +
            "Can be specified multiple times." +
            "\n\n" +
            "Examples:\n" +
            "\n" +
            "    --link "+Constants.REPO_URL_CEYLON+"\n" +
            "    --link ceylon.math="+Constants.REPO_URL_CEYLON+"\n"+
            "    --link com.example=http://example.com/ceylondoc/")
    public void setLinks(List<String> linkArgs) {
        this.links = new ArrayList<String>();
        if( linkArgs != null ) {
            for(String link : linkArgs) {
                links.add(validateLink(link));
            }
        }
    }

    private String validateLink(String link) {
        String[] linkParts = LinkRenderer.divideToPatternAndUrl(link);
        String moduleNamePattern = linkParts[0];
        String moduleRepoUrl = linkParts[1];

        if (!LinkRenderer.isHttpProtocol(moduleRepoUrl) && !LinkRenderer.isFileProtocol(moduleRepoUrl)) {
            File moduleRepoFile = applyCwd(new File(moduleRepoUrl));
            if (moduleRepoFile.exists() && moduleRepoFile.isDirectory()) {
                moduleRepoUrl = moduleRepoFile.toURI().toString();
            } else {
                throw new IllegalArgumentException(CeylondMessages.msg("error.unexpectedLink", link));
            }
        }

        return moduleNamePattern != null ? (moduleNamePattern + "=" + moduleRepoUrl) : moduleRepoUrl;
    }

    @Option(longName="browse")
    @Description("Open module documentation in browser.")
    public void setBrowse(boolean browse) {
        this.browse = browse;
    }

    @OptionArgument(longName="resource-folder", argumentName="dir")
    @Description("A directory name, where the documentation resources (css, js, ...) will be placed (default: .resources)")
    public void setResourceFolder(String resourceFolder) {
        this.resourceFolder = resourceFolder;
    }

    public String getOut() {
        return out;
    }

    @Override public void initialize(CeylonTool mainTool) throws Exception { super.initialize(mainTool); }

    private void initializeModels() throws Exception {
        var charset = Charset.forName(encoding);
        // Fenix: descriptor scanning resolves aliases (including Windows short names).
        var roots = new ArrayList<Path>();
        for (File folder : sourceFolders) roots.add(applyCwd(folder).toPath().toRealPath());
        var descriptions = ModuleDescriptors.scan(roots, charset);
        var selected = new java.util.LinkedHashSet<String>();
        if (moduleSpecs.isEmpty() || moduleSpecs.contains("*")) {
            descriptions.forEach(d -> selected.add(d.name()));
            selected.add("default");
        }
        else for (String spec : moduleSpecs) {
            String[] parts = spec.split("/", 2);
            if (parts[0].equals("default")) {
                if (parts.length == 2 && !parts[1].equals("unversioned")) throw new IllegalArgumentException("Source version differs: " + spec);
                selected.add("default"); continue;
            }
            var d = descriptions.stream().filter(x -> x.name().equals(parts[0])).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No source module: " + spec));
            if (parts.length == 2 && !parts[1].equals(d.version())) throw new IllegalArgumentException("Source version differs: " + spec);
            selected.add(d.name());
        }
        if (selected.isEmpty()) throw new IllegalArgumentException("No source modules selected");
        var sources = new ArrayList<SourceUnit>();
        for (Path root : roots) try (var files = Files.walk(root)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".ceylon")).sorted().toList()) {
                var owner = descriptions.stream().filter(d -> file.startsWith(d.descriptor().getParent()))
                        .max(java.util.Comparator.comparingInt(d -> d.descriptor().getParent().getNameCount()));
                if (selected.contains(owner.map(ModuleDescriptors.Description::name).orElse("default")))
                    sources.add(new SourceUnit(file.toString(), root.relativize(file.getParent()).toString().replace(File.separatorChar, '.'), Files.readString(file, charset)));
            }
        }
        if (sources.isEmpty()) throw new IllegalArgumentException("No Ceylon sources selected");
        var runtime = RuntimeLayout.read(null);
        var deps = new ArrayList<Path>(runtime.support()); deps.addAll(paths(classPaths)); deps.addAll(RuntimeLayout.moduleInputs(paths(modulePaths)));
        var nativeFiles = new ArrayList<Path>();
        for (File root : javaSources) try (var files = Files.walk(applyCwd(root).toPath())) {
            nativeFiles.addAll(files.filter(f -> f.toString().endsWith(".java")).sorted().toList());
        }
        if (bootstrapCeylon && nativeFiles.isEmpty()) throw new IllegalArgumentException("Language documentation requires --java-source for its native Java implementation models");
        DocumentationModels.withModels(sources, new JavaDependencyInputs(deps), runtime.language(), bootstrapCeylon, nativeFiles, result -> {
            for (var diagnostic : result.diagnostics()) if (diagnostic.severity() == org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Severity.ERROR)
                System.err.println(diagnostic.sourceName() + ":" + diagnostic.line() + ": " + diagnostic.message());
            if (!result.successful()) throw new IllegalArgumentException("Documentation typechecking failed");
            for (var unit : result.units()) {
                Module module = unit.compilationUnit().getUnit().getPackage().getModule();
                if (selected.contains(module.getNameAsString()) && !modules.contains(module)) modules.add(module);
                phasedUnits.add(new DocUnit(unit, charset));
                collectModules(module);
            }
            try { makeDoc(); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        });
    }
    private void collectModules(Module module) {
        if (!allModules.add(module)) return;
        for (var dependency : module.getImports()) collectModules(dependency.getModule());
    }

    public String getFileName(TypeDeclaration type) {
        // we need postfix, because objects can have same file name like classes/interfaces in not case-sensitive file systems
        String postfix;
        if (type instanceof Class && type.isAnonymous()) {
            postfix = ".object";
        } else {
            postfix = ".type";
        }

        List<String> names = new LinkedList<String>();
        Scope scope = type;
        while (scope instanceof TypeDeclaration) {
            names.add(0, ((TypeDeclaration) scope).getName());
            scope = scope.getContainer();
        }

        return join(".", names) + postfix + ".html";
    }

    private File getFolder(Package pkg) {
        Module module = pkg.getModule();
        List<String> unprefixedName;
        if(module.isDefaultModule())
            unprefixedName = pkg.getName();
        else{
            // remove the leading module name part
            unprefixedName = pkg.getName().subList(module.getName().size(), pkg.getName().size());
        }
        File dir = new File(getApiOutputFolder(module), join("/", unprefixedName));
        if(shouldInclude(module))
            FileUtil.mkdirs(dir);
        return dir;
    }

    private File getFolder(TypeDeclaration type) {
        return getFolder(getPackage(type));
    }

    private File getApiOutputFolder(Module module) {
        return getOutputFolder(module, "api");
    }

    private File getDocOutputFolder(Module module) {
        return getOutputFolder(module, "doc");
    }

    private File getOutputFolder(Module module, String subDir) {
        File folder = new File(new File(tempDestDir, module.getNameAsString().replace('.', File.separatorChar)), module.getVersion() + "/module-doc");
        if (subDir != null) {
            folder = new File(folder, subDir);
        }
        if (shouldInclude(module)) {
            FileUtil.mkdirs(folder);
        }
        return folder;
    }

    private File getObjectFile(Object modPgkOrDecl) throws IOException {
        final File file;
        if (modPgkOrDecl instanceof TypeDeclaration) {
            TypeDeclaration type = (TypeDeclaration)modPgkOrDecl;
            String filename = getFileName(type);
            file = new File(getFolder(type), filename);
        } else if (modPgkOrDecl instanceof Module) {
            String filename = "index.html";
            file = new File(getApiOutputFolder((Module)modPgkOrDecl), filename);
        } else if (modPgkOrDecl instanceof Package) {
            String filename = "index.html";
            file = new File(getFolder((Package)modPgkOrDecl), filename);
        } else {
            throw new RuntimeException(CeylondMessages.msg("error.unexpected", modPgkOrDecl));
        }
        return file.getCanonicalFile();
    }

    @Override
    public void run() throws Exception {
        tempDestDir = applyCwd(new File(out)).getAbsoluteFile();
        initializeModels();
    }

    private void makeDoc() throws IOException {
        buildNodesMaps();
        if (includeSourceCode) copySourceFiles();
        collectSubclasses();
        collectAnnotationConstructors();
        for (Module module : modules) {
            documentModule(module);
            for (File docFolder : docFolders) {
                File moduleDocFolder = new File(applyCwd(docFolder), join("/", module.getName()));
                if (moduleDocFolder.exists()) FileUtil.copyAll(moduleDocFolder, getDocOutputFolder(module));
            }
            File index = new File(getApiOutputFolder(module), "index.html");
            System.out.println("Documented " + module.getNameAsString() + "/" + module.getVersion() + " -> " + index);
            if (browse) Desktop.getDesktop().browse(index.toURI());
        }
    }

    private boolean isEmpty(Module module) {
        for(Package pkg : getPackages(module))
            if(!pkg.getMembers().isEmpty())
                return false;
        return true;
    }

    private void documentModule(Module module) throws IOException {
        try {
            currentModule = module;
            clearModuleUrlAvailabilityCache();

            doc(module);
            makeApiIndex(module);
            makeIndex(module);
            makeSearch(module);

            File resourcesDir = getResourcesDir(module);
            copyResource("resources/ceylondoc.css", new File(resourcesDir, "ceylondoc.css"));
            copyResource("resources/ceylondoc.js", new File(resourcesDir, "ceylondoc.js"));

            copyResource("resources/bootstrap.min.css", new File(resourcesDir, "bootstrap.min.css"));
            copyResource("resources/bootstrap.min.js", new File(resourcesDir, "bootstrap.min.js"));
            copyResource("resources/jquery-1.8.2.min.js", new File(resourcesDir, "jquery-1.8.2.min.js"));

            copyResource("resources/ceylon.css", new File(resourcesDir, "ceylon.css"));
            copyResource("resources/rainbow.min.js", new File(resourcesDir, "rainbow.min.js"));
            copyResource("resources/rainbow.linenumbers.js", new File(resourcesDir, "rainbow.linenumbers.js"));
            copyResource("resources/ceylon.js", new File(resourcesDir, "ceylon.js"));

            copyResource("resources/favicon.ico", new File(resourcesDir, "favicon.ico"));
            copyResource("resources/ceylondoc-logo.png", new File(resourcesDir, "ceylondoc-logo.png"));
            copyResource("resources/ceylondoc-icons.png", new File(resourcesDir, "ceylondoc-icons.png"));
            copyResource("resources/NOTICE.txt", new File(getApiOutputFolder(module), "NOTICE.txt"));
        }
        finally {
            currentModule = null;
        }
    }

    private void clearModuleUrlAvailabilityCache() {
        String[] moduleUrls = moduleUrlAvailabilityCache.keySet().toArray(new String[] {});
        for (String moduleUrl : moduleUrls) {
            if (LinkRenderer.isFileProtocol(moduleUrl)) {
                moduleUrlAvailabilityCache.remove(moduleUrl);
            }
        }
    }

    private void collectSubclasses() throws IOException {
        for (Module module : modules) {
            for (Package pkg : getPackages(module)) {
                for (Declaration decl : pkg.getMembers()) {
                    if(!shouldInclude(decl)) {
                        continue;
                    }
                    if (decl instanceof ClassOrInterface) {
                        ClassOrInterface c = (ClassOrInterface) decl;
                        // subclasses map
                        if (c instanceof Class) {
                            Type superclass = c.getExtendedType();
                            if (superclass != null) {
                                TypeDeclaration superdec = superclass.getDeclaration();
                                if (subclasses.get(superdec) == null) {
                                    subclasses.put(superdec, new ArrayList<Class>());
                                }
                                subclasses.get(superdec).add((Class) c);
                            }
                        }

                        List<Type> satisfiedTypes = new ArrayList<Type>(c.getSatisfiedTypes());
                        if (satisfiedTypes != null && satisfiedTypes.isEmpty() == false) {
                            // satisfying classes or interfaces map
                            for (Type satisfiedType : satisfiedTypes) {
                                TypeDeclaration superdec = satisfiedType.getDeclaration();
                                if (satisfyingClassesOrInterfaces.get(superdec) ==  null) {
                                    satisfyingClassesOrInterfaces.put(superdec, new ArrayList<ClassOrInterface>());
                                }
                                satisfyingClassesOrInterfaces.get(superdec).add(c);
                            }
                        }
                    }
                }
            }
        }
    }

    private void collectAnnotationConstructors() {
        for (Module module : modules) {
            for (Package pkg : getPackages(module)) {
                for (Declaration decl : pkg.getMembers()) {
                    if (decl instanceof Function && decl.isAnnotation() && shouldInclude(decl)) {
                        Function annotationCtor = (Function) decl;
                        TypeDeclaration annotationType = annotationCtor.getTypeDeclaration();
                        List<Function> annotationConstructorList = annotationConstructors.get(annotationType);
                        if (annotationConstructorList == null) {
                            annotationConstructorList = new ArrayList<Function>();
                            annotationConstructors.put(annotationType, annotationConstructorList);
                        }
                        annotationConstructorList.add(annotationCtor);
                    }
                }
            }
        }
    }

    private Writer openWriter(File file) throws IOException {
        return new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
    }

    private void makeSearch(Module module) throws IOException {
        Writer writer = openWriter(new File(getApiOutputFolder(module), "search.html"));
        try {
            new Search(module, this, writer).generate();
        } finally {
            writer.close();
        }
    }

    private void buildNodesMaps() {
        for (final DocUnit pu : phasedUnits) {
            CompilationUnit cu = pu.getCompilationUnit();
            Walker.walkCompilationUnit(new Visitor() {
                public void visit(Tree.Declaration that) {
                    modelUnitMap.put(that.getDeclarationModel(), pu);
                    modelNodeMap.put(that.getDeclarationModel(), that);
                    super.visit(that);
                }
                public void visit(Tree.ObjectDefinition that) {
                    if( that.getDeclarationModel() != null && that.getDeclarationModel().getTypeDeclaration() != null ) {
                        TypeDeclaration typeDecl = that.getDeclarationModel().getTypeDeclaration();
                        modelUnitMap.put(typeDecl, pu);
                        modelNodeMap.put(typeDecl, that);
                    }
                    super.visit(that);
                }
                public void visit(Tree.PackageDescriptor that) {
                    if (that.getImportPath() != null && that.getImportPath().getModel() != null) {
                        Referenceable model = that.getImportPath().getModel();
                        modelUnitMap.put(model, pu);
                        modelNodeMap.put(model, that);
                    }
                    super.visit(that);
                }
                public void visit(Tree.ModuleDescriptor that) {
                    if (that.getImportPath() != null && that.getImportPath().getModel() != null) {
                        Referenceable model = that.getImportPath().getModel();
                        modelUnitMap.put(model, pu);
                        modelNodeMap.put(model, that);
                    }
                    super.visit(that);
                }
                public void visit(Tree.SpecifierStatement that) {
                    modelUnitMap.put(that.getDeclaration(), pu);
                    modelNodeMap.put(that.getDeclaration(), that);
                    super.visit(that);
                }
                public void visit(Tree.Parameter param) {
                    parameterUnitMap.put(param.getParameterModel(), pu);
                    parameterNodeMap.put(param.getParameterModel(), param);
                    super.visit(param);
                }
            }, cu);
        }
    }

    private void copySourceFiles() throws FileNotFoundException, IOException {
        for (DocUnit pu : phasedUnits) {
            Package pkg = pu.getUnit().getPackage();
            if (!shouldInclude(pkg)) {
                continue;
            }

            File file = new File(getFolder(pu.getPackage()), pu.getUnitFile().getName()+".html");
            File dir = file.getParentFile();
            if (!dir.exists() && !FileUtil.mkdirs(dir)) {
                throw new IOException(CeylondMessages.msg("error.couldNotCreateDirectory", file));
            }
            Writer writer = openWriter(file);
            try {
                Markup markup = new Markup(writer);
                markup.write("<!DOCTYPE html>");
                markup.open("html xmlns='http://www.w3.org/1999/xhtml'");
                markup.open("head");
                markup.tag("meta charset='UTF-8'");
                markup.around("title", pu.getUnit().getFilename());
                markup.tag("link href='" + getResourceUrl(pkg, "favicon.ico") + "' rel='shortcut icon'");
                markup.tag("link href='" + getResourceUrl(pkg, "ceylon.css") + "' rel='stylesheet' type='text/css'");
                markup.tag("link href='" + getResourceUrl(pkg, "ceylondoc.css") + "' rel='stylesheet' type='text/css'");
                markup.tag("link href='//fonts.googleapis.com/css?family=Inconsolata' rel='stylesheet' type='text/css'");

                markup.open("script type='text/javascript'");
                markup.write("var resourceBaseUrl = '" + getResourceUrl(pkg, "") + "'");
                markup.close("script");

                markup.around("script src='" + getResourceUrl(pkg, "jquery-1.8.2.min.js") + "' type='text/javascript'");
                markup.around("script src='" + getResourceUrl(pkg, "rainbow.min.js") + "' type='text/javascript'");
                markup.around("script src='" + getResourceUrl(pkg, "rainbow.linenumbers.js") + "' type='text/javascript'");
                markup.around("script src='" + getResourceUrl(pkg, "ceylon.js") + "' type='text/javascript'");
                markup.around("script src='" + getResourceUrl(pkg, "ceylondoc.js") + "' type='text/javascript'");
                markup.close("head");
                markup.open("body", "pre", "code data-language='ceylon' style='font-family: Inconsolata, Monaco, Courier, monospace'");

                String encoding = getEncoding();
                if (encoding == null) {
                    encoding = "UTF-8";
                }
                InputStreamReader isr = encoding != null ?
                    new InputStreamReader(pu.getUnitFile().getInputStream(), encoding) :
                    new InputStreamReader(pu.getUnitFile().getInputStream());
                try (BufferedReader input = new BufferedReader(isr)) {
                    String line = input.readLine();
                    while (line != null) {
                        markup.text(line, "\n");
                        line = input.readLine();
                    }
                }
                markup.close("code", "pre", "body", "html");
            } finally {
                writer.close();
            }
        }
    }

    private void doc(Module module) throws IOException {
        Writer rootWriter = openWriter(getObjectFile(module));
        try {
            ModuleDoc moduleDoc = new ModuleDoc(this, rootWriter, module);
            moduleDoc.generate();
            for (Package pkg : getPackages(module)) {
                if(pkg.getMembers().isEmpty()){
                    continue;
                }
                // document the package
                if (!isRootPackage(module, pkg)) {
                    Writer packageWriter = openWriter(getObjectFile(pkg));
                    try {
                        new PackageDoc(this, packageWriter, pkg).generate();
                    } finally {
                        packageWriter.close();
                    }
                }
                // document its members
                for (Declaration decl : pkg.getMembers()) {
                    doc(decl);
                }

                if (pkg.getNameAsString().equals(AbstractModelLoader.CEYLON_LANGUAGE)) {
                    docNothingType(pkg);
                }
            }
        } finally {
            rootWriter.close();
        }

    }

    private void docNothingType(Package pkg) throws IOException {
        final Annotation nothingDoc = new Annotation();
        nothingDoc.setName("doc");
        nothingDoc.addPositionalArgument(
                "The special type _Nothing_ represents: \n" +
                " - the intersection of all types, or, equivalently \n" +
                " - the empty set \n" +
                "\n" +
                "_Nothing_ is assignable to all other types, but has no instances. \n" +
                "A reference to a member of an expression of type _Nothing_ is always an error, since there can never be a receiving instance. \n" +
                "_Nothing_ is considered to belong to the module _ceylon.language_. However, it cannot be defined within the language. \n" +
                "\n" +
                "Because of the restrictions imposed by Ceylon's mixin inheritance model: \n" +
                "- If X and Y are classes, and X is not a subclass of Y, and Y is not a subclass of X, then the intersection type X&Y is equivalent to _Nothing_. \n" +
                "- If X is an interface, the intersection type X&Nothing is equivalent to _Nothing_. \n" +
                "- If X&lt;T&gt; is invariant in its type parameter T, and the distinct types A and B do not involve type parameters, then X&lt;A&gt;&X&lt;B&gt; is equivalent to _Nothing_. \n");

        NothingType nothingType = new NothingType(pkg.getUnit()) {
            @Override
            public List<Annotation> getAnnotations() {
                return Collections.singletonList(nothingDoc);
            }
        };

        doc(nothingType);
    }

    private void makeIndex(Module module) throws IOException {
        File dir = getResourcesDir(module);
        Writer writer = openWriter(new File(dir, "index.js"));
        try {
            new IndexDoc(this, writer, module).generate();
        } finally {
            writer.close();
        }
    }

    private void makeApiIndex(Module module) throws IOException {
        Writer writer = openWriter(new File(getApiOutputFolder(module), "api-index.html"));
        try {
            new IndexApiDoc(this, writer, module).generate();
        } finally {
            writer.close();
        }
    }

    private File getResourcesDir(Module module) throws IOException {
        File dir = new File(getApiOutputFolder(module), resourceFolder);
        if (!dir.exists() && !FileUtil.mkdirs(dir)) {
            throw new IOException();
        }
        return dir;
    }

    /**
     * Determines whether the given package is the 'root package' (i.e. has the
     * same fully qualified name as) of the given module.
     * @param module
     * @param pkg
     * @return
     */
    protected boolean isRootPackage(Module module, Package pkg) {
        if(module.isDefaultModule())
            return pkg.getNameAsString().isEmpty();
        return pkg.getNameAsString().equals(module.getNameAsString());
    }

    private void copyResource(String path, File file) throws IOException {
        File dir = file.getParentFile();
        if (!dir.exists()
                && !FileUtil.mkdirs(dir)) {
            throw new IOException();
        }
        try (InputStream resource = getClass().getResourceAsStream(path)) {
            copy(resource, file);
        }
    }

    private void copy(InputStream resource, File file)
            throws FileNotFoundException, IOException {
        try (OutputStream os = new FileOutputStream(file)) {
            byte[] buf = new byte[1024];
            int read;
            while ((read = resource.read(buf)) > -1) {
                os.write(buf, 0, read);
            }
            os.flush();
        }
    }

    public void doc(Declaration decl) throws IOException {
        if (decl instanceof TypeDeclaration) {
            if (shouldInclude(decl)) {
                Writer writer = openWriter(getObjectFile(decl));
                try {
                    new ClassDoc(this, writer, (TypeDeclaration) decl).generate();
                } finally {
                    writer.close();
                }
            }
        }
    }

    protected Package getPackage(Declaration decl) {
        Scope scope = decl.getContainer();
        while (!(scope instanceof Package)) {
            scope = scope.getContainer();
        }
        return (Package)scope;
    }

    protected Module getModule(Object modPkgOrDecl) {
        if (modPkgOrDecl instanceof Module) {
            return (Module)modPkgOrDecl;
        } else if (modPkgOrDecl instanceof Package) {
            return ((Package)modPkgOrDecl).getModule();
        } else if (modPkgOrDecl instanceof Declaration) {
            return getPackage((Declaration)modPkgOrDecl).getModule();
        }
        throw new RuntimeException();
    }

    List<Package> getPackages(Module module) {
        List<Package> packages = new ArrayList<Package>();
        for (Package pkg : module.getPackages()) {
            if (shouldInclude(pkg)) {
                packages.add(pkg);
            }
        }
        Collections.sort(packages, ReferenceableComparatorByName.INSTANCE);
        return packages;
    }

    protected boolean shouldInclude(Declaration decl) {
        if (!includeNonShared && !decl.isShared()) {
            return false;
        }
        if (decl.isNativeImplementation()) {
            return false;
        }
        return true;
    }

    protected boolean shouldInclude(Package pkg) {
        return (includeNonShared || pkg.isShared()) && pkg.getMembers().size() > 0;
    }

    protected boolean shouldInclude(Module module){
        return modules.contains(module);
    }

    /**
     * Returns the absolute URI of the page for the given thing
     * @param obj (Module, Package, Declaration etc)
     * @throws IOException
     */
    private URI getAbsoluteObjectUrl(Object obj) throws IOException {
        File f = getObjectFile(obj);
        if (f == null) {
            throw new RuntimeException(CeylondMessages.msg("error.noPage", obj));
        }
        return f.toURI();
    }

    /**
     * Gets the base URL
     * @return Gets the base URL
     */
    private URI getBaseUrl(Module module) throws IOException {
        return getApiOutputFolder(module).getCanonicalFile().toURI();
    }

    /**
     * Generates a relative URL such that:
     * <pre>
     *   uri1.resolve(relativize(url1, url2)).equals(uri2);
     * </pre>
     * @param uri
     * @param uri2
     * @return A URL suitable for a link from a page at uri to a page at uri2
     * @throws IOException
     */
    private URI relativize(Module module, URI uri, URI uri2) throws IOException {
        if (!uri.isAbsolute()) {
            throw new IllegalArgumentException(CeylondMessages.msg("error.expectedUriToBeAbsolute", uri));
        }
        if (!uri2.isAbsolute()) {
            throw new IllegalArgumentException(CeylondMessages.msg("error.expectedUriToBeAbsolute", uri2));
        }
        URI baseUrl = getBaseUrl(module);
        StringBuilder sb = new StringBuilder();
        URI r = uri;
        if (!r.equals(baseUrl)) {
            r = uri.resolve(URI.create(sb.toString()));
            if (!r.equals(baseUrl)) {
                r = uri;
            }
        }
        while (!r.equals(baseUrl)) {
            sb.append("../");
            r = uri.resolve(URI.create(sb.toString()));
        }
        URI result = URI.create(sb.toString() + baseUrl.relativize(uri2));
        if (result.isAbsolute()) {
            // FIXME: this throws in some cases even for absolute URIs, not sure why
            //throw new RuntimeException("Result not absolute: "+result);
        }
        if (!uri.resolve(result).equals(uri2)) {
            throw new RuntimeException(CeylondMessages.msg("error.failedUriRelativize", uri, uri2, result));
        }
        return result;
    }

    protected String getObjectUrl(Object from, Object to) throws IOException {
        return getObjectUrl(from, to, true);
    }

    protected String getObjectUrl(Object from, Object to, boolean withFragment) throws IOException {
        Module module = getModule(from);
        URI fromUrl = getAbsoluteObjectUrl(from);
        URI toUrl = getAbsoluteObjectUrl(to);
        String result = relativize(module, fromUrl, toUrl).toString();
        if (withFragment
                && to instanceof Package
                && isRootPackage(module, (Package)to)) {
            result += "#section-package";
        }
        return result;
    }

    protected String getResourceUrl(Object from, String to) throws IOException {
        Module module = getModule(from);
        URI fromUrl = getAbsoluteObjectUrl(from);
        URI toUrl = getBaseUrl(module).resolve(resourceFolder + "/" + to);
        String result = relativize(module, fromUrl, toUrl).toString();
        return result;
    }

    /**
     * Gets a URL for the source file containing the given thing
     * @param from Where the link is relative to
     * @param modPkgOrDecl e.g. Module, Package or Declaration
     * @return A (relative) URL, or null if no source file exists (e.g. for a
     * package or a module without a descriptor)
     * @throws IOException
     */
    protected String getSrcUrl(Object from, Object modPkgOrDecl) throws IOException {
        URI fromUrl = getAbsoluteObjectUrl(from);
        Module module = getModule(from);
        String filename;
        File folder;
        if (modPkgOrDecl instanceof Element) {
            Unit unit = ((Element)modPkgOrDecl).getUnit();
            filename = unit.getFilename();
            folder = getFolder(unit.getPackage());
        } else if (modPkgOrDecl instanceof Package) {
            filename = "package.ceylon";
            folder = getFolder((Package)modPkgOrDecl);
        } else if (modPkgOrDecl instanceof Module) {
            Module moduleDecl = (Module)modPkgOrDecl;
            folder = getApiOutputFolder(moduleDecl);
            filename = Constants.MODULE_DESCRIPTOR;
        } else {
            throw new RuntimeException(CeylondMessages.msg("error.unexpected", modPkgOrDecl));
        }

        File srcFile = new File(folder, filename + ".html").getCanonicalFile();
        String result;
        if (srcFile.exists()) {
            URI url = srcFile.toURI();
            result = relativize(module, fromUrl, url).toString();
        } else {
            result = null;
        }
        return result;
    }

    protected DocUnit getUnit(Referenceable referenceable) {
        return modelUnitMap.get(referenceable);
    }

    protected Node getNode(Referenceable referenceable) {
        return modelNodeMap.get(referenceable);
    }

    protected DocUnit getParameterUnit(Parameter parameter) {
        return parameterUnitMap.get(parameter);
    }

    protected Node getParameterNode(Parameter parameter) {
        return parameterNodeMap.get(parameter);
    }

    protected List<Function> getAnnotationConstructors(TypeDeclaration klass) {
        return annotationConstructors.get(klass);
    }

    protected List<ClassOrInterface> getSatisfyingClassesOrInterfaces(TypeDeclaration klass) {
        return satisfyingClassesOrInterfaces.get(klass);
    }

    protected List<Class> getSubclasses(TypeDeclaration klass) {
        return subclasses.get(klass);
    }

    protected Map<String, Boolean> getModuleUrlAvailabilityCache() {
        return moduleUrlAvailabilityCache;
    }

    /**
     * Returns the starting and ending line number of the given declaration
     * @param decl The declaration
     * @return [start, end]
     */
    protected int[] getDeclarationSrcLocation(Declaration decl) {
        Node node = modelNodeMap.get(decl);
        if (node == null) {
            return null;
        } else {
            return new int[] { node.getToken().getLine(), node.getEndToken().getLine() };
        }
    }

    protected Module getCurrentModule() {
        return currentModule;
    }

    public List<Module> getDocumentedModules(){
        return modules;
    }

    protected void warningMissingDoc(String name, Referenceable scope) {
        if (!ignoreMissingDoc) {
            richLog.warning(CeylondMessages.msg("warn.missingDoc", name, getPosition(getNode(scope))));
        }
    }

    protected void warningBrokenLink(String docLinkText, Tree.DocLink docLink, Referenceable scope) {
        if (!ignoreBrokenLink) {
            richLog.warning(CeylondMessages.msg("warn.brokenLink", docLinkText, getWhere(scope), getPosition(docLink)));
        }
    }

    protected void warningSetterDoc(String name, Declaration scope) {
        richLog.warning(CeylondMessages.msg("warn.setterDoc", name, getPosition(getNode(scope))));
    }

    protected void warningMissingThrows(Declaration d) {
        if (ignoreMissingThrows) {
            return;
        }

        final Scope scope = d.getScope();
        final DocUnit unit = getUnit(d);
        final Node node = getNode(d);
        if (scope == null || unit == null || unit.getUnit() == null || node == null || !(d instanceof FunctionOrValue)) {
            return;
        }

        List<Type> documentedExceptions = new ArrayList<Type>();
        for (Annotation annotation : d.getAnnotations()) {
            if (annotation.getName().equals("throws")) {
                String exceptionName = annotation.getPositionalArguments().get(0);
                Declaration exceptionDecl = scope.getMemberOrParameter(unit.getUnit(), exceptionName, null, false);
                if (exceptionDecl instanceof TypeDeclaration) {
                    documentedExceptions.add(((TypeDeclaration) exceptionDecl).getType());
                }
            }
        }

        final List<Type> thrownExceptions = new ArrayList<Type>();
        node.visitChildren(new Visitor() {
            @Override
            public void visit(Tree.Throw that) {
                Expression expression = that.getExpression();
                if (expression != null) {
                    thrownExceptions.add(expression.getTypeModel());
                } else {
                    thrownExceptions.add(unit.getUnit().getExceptionType());
                }
            }
            @Override
            public void visit(Tree.Declaration that) {
                // the end of searching
            }
        });

        for (Type thrownException : thrownExceptions) {
            boolean isDocumented = false;
            for (Type documentedException : documentedExceptions) {
                if (thrownException.isSubtypeOf(documentedException)) {
                    isDocumented = true;
                    break;
                }
            }
            if (!isDocumented) {
                richLog.warning(CeylondMessages.msg("warn.missingThrows", thrownException.asString(), getWhere(d), getPosition(getNode(d))));
            }
        }
    }

    private String getWhere(Referenceable scope) {
        String where = "";
        if (scope instanceof Module) {
            where += "module ";
        } else if (scope instanceof Package) {
            where += "package ";
        } else if (scope instanceof Class) {
            where += "class ";
        } else if (scope instanceof Interface) {
            where += "interface ";
        } else if (scope instanceof TypeAlias) {
            where += "type alias ";
        } else if (scope instanceof TypeParameter) {
            where += "type parameter ";
        } else if (scope instanceof Function) {
            if (((Function) scope).isToplevel()) {
                where += "function ";
            } else {
                where += "method ";
            }
        } else if (scope instanceof Value) {
            if (((Value) scope).isToplevel()) {
                where += "value ";
            } else if (((Value) scope).isParameter()) {
                where += "parameter ";
            } else {
                where += "attribute ";
            }
        }
        if( scope instanceof Declaration ) {
            where += ((Declaration) scope).getQualifiedNameString();
        } else {
            where += scope.getNameAsString();
        }
        return where;
    }

    private String getPosition(Node node) {
        if (node != null &&
                node.getToken() != null &&
                node.getUnit() != null &&
                node.getUnit().getFilename() != null) {
            return "(" + node.getUnit().getFilename() + ":" + node.getToken().getLine() + ")";
        }
        return "";
    }

}
