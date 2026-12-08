package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.tools.*;
import org.eclipse.ceylon.compiler.java.codegen.*;
import org.eclipse.ceylon.compiler.java.loader.*;
import org.eclipse.ceylon.compiler.java.tools.CeylonLog;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.eclipse.ceylon.model.typechecker.model.Modules;

/** Closed source-batch compiler using the ported compiler-java pipeline and stock javac. */
public final class CeylonJvmCompiler {
    private CeylonJvmCompiler() {}

    record BootstrapInputs(List<Path> nativeSources, Set<String> nativeOwners, Set<String> swappedSources) {}

    static JvmCompileResult compileLanguage(List<SourceUnit> sources, Path output, List<Path> support,
            BootstrapInputs bootstrap, Observer observer) throws IOException {
        return compile(sources, new JvmCompileOptions(null, output,
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(support), null), observer, true, bootstrap);
    }

    public static JvmCompileResult compile(java.util.List<SourceUnit> sources, JvmCompileOptions options)
            throws IOException {
        return compile(sources, options, JavaSourceInputs.empty());
    }

    public static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            JavaSourceInputs javaSources) throws IOException {
        if (options == null || options.entryPoint() == null)
            throw new IllegalArgumentException("Supply entry package/function and new output directory");
        return compile(sources, options, Observer.NONE, javaSources);
    }

    /** Compile an entryless source batch and publish its classes as a standalone JAR. */
    public static JvmCompileResult compileLibrary(java.util.List<SourceUnit> sources, JvmLibraryCompileOptions options)
            throws IOException {
        return compileLibrary(sources, options, JavaSourceInputs.empty());
    }

    public static JvmCompileResult compileLibrary(List<SourceUnit> sources, JvmLibraryCompileOptions options,
            JavaSourceInputs javaSources) throws IOException {
        if (options == null || options.outputJar() == null)
            throw new IllegalArgumentException("Supply a new source library JAR path");
        Path output = options.outputJar().toAbsolutePath().normalize();
        if (output.getParent() == null || !output.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
            throw new IllegalArgumentException("Library output requires a .jar path");
        return compile(sources, new JvmCompileOptions(null, OutputPublication.resolveOutput(output),
                options.javaDependencies(), options.languageRuntime()), Observer.NONE, true, null, javaSources);
    }

    // Measurement hooks observe the normal pipeline, including Java rejected by javac.
    interface Observer {
        Observer NONE = new Observer() {};
        default void checked(TypecheckResult result) throws IOException {}
        default void generated(String name, String source) throws IOException {}
        default void javac(java.util.List<javax.tools.Diagnostic<? extends JavaFileObject>> diagnostics) throws IOException {}
    }

    // An entryless measurement compiles exactly the legacy source batch, without adding a launcher declaration.
    static JvmCompileResult compile(java.util.List<SourceUnit> sources, JvmCompileOptions options, Observer observer)
            throws IOException {
        return compile(sources, options, observer, JavaSourceInputs.empty());
    }

    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options, Observer observer,
            JavaSourceInputs javaSources) throws IOException {
        return compile(sources, options, observer, false, null, javaSources);
    }

    private static JvmCompileResult compile(java.util.List<SourceUnit> sources, JvmCompileOptions options,
            Observer observer, boolean library) throws IOException {
        return compile(sources, options, observer, library, null);
    }

    private static JvmCompileResult compile(java.util.List<SourceUnit> sources, JvmCompileOptions options,
            Observer observer, boolean library, BootstrapInputs bootstrap) throws IOException {
        return compile(sources, options, observer, library, bootstrap, JavaSourceInputs.empty());
    }

    private static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            Observer observer, boolean library, BootstrapInputs bootstrap, JavaSourceInputs handwritten) throws IOException {
        if (options == null || options.outputDirectory() == null)
            throw new IllegalArgumentException("Supply a new output directory");
        if (options.entryPoint() != null) CeylonTypechecker.validatePackageName(options.entryPoint().packageName());
        Path output = options.outputDirectory().toAbsolutePath().normalize();
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(output.toString());
        if (output.getParent() == null) throw new IllegalArgumentException("Output must have a parent directory");
        sources = bootstrap == null ? CeylonTypechecker.validateSources(sources) : List.copyOf(sources);
        PreparedJavaDependencies dependencies;
        try (var phase = CompilerPhase.start("inputs.dependencies")) {
            dependencies = PreparedJavaDependencies.prepare(options.javaDependencies(), sources);
        }
        if (bootstrap == null && options.languageRuntime() == null) throw new IllegalArgumentException("Supply the built language runtime");
        for (var dependency : dependencies.classPath())
            if (output.startsWith(dependency)) throw new IOException("Output overlaps an explicit dependency: " + dependency);
        LanguageRuntime runtime;
        Map<String, byte[]> runtimeClasses;
        try (var phase = CompilerPhase.start("inputs.runtime")) {
            runtime = bootstrap == null ? LanguageRuntime.prepare(options.languageRuntime(), dependencies) : null;
            runtimeClasses = runtime == null ? Map.of() : runtime.modelClasses();
        }
        var modelPath = new ArrayList<>(dependencies.classPath());
        if (options.languageRuntime() != null) modelPath.add(options.languageRuntime());
        try (var natives = bootstrap != null ? new JavaSourceMirrors(bootstrap.nativeSources(), dependencies.classPath(), bootstrap.nativeOwners())
                : handwritten.sources().isEmpty() ? null : new JavaSourceMirrors(handwritten.sources(), modelPath, null, handwritten.encoding());
             var binaryModels = new ClassFileModelInputs(dependencies, runtimeClasses,
                bootstrap == null ? null : bootstrap.nativeOwners(), natives)) {
        TypecheckResult checked;
        try (var phase = CompilerPhase.start("frontend.total")) {
            checked = bootstrap == null ? CeylonTypechecker.checkPrepared(sources, dependencies, binaryModels)
                    : CeylonTypechecker.checkLanguageSources(sources, binaryModels);
        }
        observer.checked(checked);
        if (!checked.successful()) return CeylonJvmCompiler.failure(checked.diagnostics());
        if (options.entryPoint() != null) {
            var entry = options.entryPoint();
            boolean found = checked.units().stream().filter(u -> u.packageName().equals(entry.packageName()))
                    .flatMap(u -> u.compilationUnit().getDeclarations().stream())
                    .anyMatch(d -> d instanceof org.eclipse.ceylon.compiler.typechecker.tree.Tree.AnyMethod m
                            && m.getDeclarationModel().getName().equals(entry.functionName())
                            && m.getDeclarationModel().isShared() && m.getDeclarationModel().isDeclaredVoid()
                            && m.getDeclarationModel().getTypeParameters().isEmpty()
                            && m.getDeclarationModel().getParameterLists().size() == 1
                            && m.getDeclarationModel().getParameterLists().getFirst().getParameters().isEmpty());
            if (!found) return failure(java.util.List.of(new Diagnostic(entry.packageName() + "::" + entry.functionName(),
                    Diagnostic.Severity.ERROR, Diagnostic.Origin.CODEGEN, 0, 0,
                    "Entry must be a shared void function with no parameters or type parameters", 0)));
        }
        var sourceDiagnostics = new ArrayList<>(checked.diagnostics());
        var seenMessages = Collections.newSetFromMap(new IdentityHashMap<org.eclipse.ceylon.compiler.typechecker.tree.Message, Boolean>());
        for (var unit : checked.units()) unit.compilationUnit().visit(strict(new Visitor() {
            @Override public void visitAny(org.eclipse.ceylon.compiler.typechecker.tree.Node node) {
                seenMessages.addAll(node.getErrors());
                super.visitAny(node);
            }
        }));
        binaryModels.prepareCodegen();

        var context = new Context();
        context.put(AbstractTransformer.BOOTSTRAP, bootstrap != null);
        var pkg = checked.units().getFirst().compilationUnit().getUnit().getPackage();
        var modules = new Modules();
        modules.setDefaultModule(pkg.getModule());
        modules.setLanguageModule(pkg.getModule().getLanguageModule());
        var pending = new ArrayDeque<org.eclipse.ceylon.model.typechecker.model.Module>();
        for (var unit : checked.units()) pending.add(unit.compilationUnit().getUnit().getPackage().getModule());
        while (!pending.isEmpty()) {
            var module = pending.remove();
            if (modules.getListOfModules().add(module))
                for (var dependency : module.getImports()) pending.add(dependency.getModule());
        }
        context.put(Modules.class, modules);
        var factory = new TypeFactory(context);
        factory.setPackage(pkg);
        context.put(TypeFactory.class, factory);

        var declarations = new LinkedHashMap<String, JCClassDecl>();
        var declarationModules = new HashMap<String, org.eclipse.ceylon.model.typechecker.model.Module>();
        var sourceLines = new HashMap<String, Position.LineMap>();
        var sourceNames = new HashMap<String, String>();
        var transformer = CeylonTransformer.getInstance(context);
        try (var phase = CompilerPhase.start("codegen.prepare")) { prepare(checked, transformer, runtime, binaryModels, bootstrap); }
        try (var phase = CompilerPhase.start("codegen.transform")) {
        for (var unit : checked.units()) {
            if (bootstrap != null && bootstrap.swappedSources().contains(unit.sourceName())) continue;
            var input = sources.stream().filter(source -> source.sourceName().equals(unit.sourceName())).findFirst().orElseThrow();
            var file = new SimpleJavaFileObject(URI.create("string:///" + unit.sourceName().replace('\\', '/').replace(" ", "%20")), JavaFileObject.Kind.SOURCE) {
                @Override public CharSequence getCharContent(boolean ignore) { return input.source(); }
            };
            transformer.setFileObject(file);
            CeylonLog.instance(context).useSource(file);
            char[] text = input.source().toCharArray();
            var lineMap = Position.makeLineMap(text, text.length, false);
            transformer.setMap(lineMap);
            for (var descriptor : unit.compilationUnit().getModuleDescriptors()) {
                for (var imported : descriptor.getImportModuleList().getImportModules()) {
                    boolean artifactAlias = false;
                    for (var artifact : dependencies.artifacts().values()) {
                        if (artifact.ceylonModules().size() <= 1 && !artifact.identities().isEmpty()
                                && artifact.identities().stream().anyMatch(i -> i.name().equals(imported.getName()))) {
                            imported.setName(artifact.identities().getFirst().name());
                            artifactAlias = true;
                            break;
                        }
                    }
                    if (!artifactAlias && imported.getVersion() != null) {
                        String version = imported.getVersion().getText().replace("\"", "");
                        imported.setName(org.eclipse.ceylon.model.typechecker.util.JdkModules.canonicalName(imported.getName(), version));
                    }
                }
            }
            var trees = transformer.transformAfterTypeChecking(unit.compilationUnit());
            var codegenDiagnostics = codegenDiagnostics(unit, seenMessages);
            sourceDiagnostics.addAll(codegenDiagnostics);
            if (codegenDiagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR))
                return failure(sourceDiagnostics);
            String javaPackage = org.eclipse.ceylon.compiler.java.util.Util.quoteJavaKeywords(unit.packageName());
            for (var tree : trees) {
                if (!(tree instanceof JCClassDecl declaration))
                    throw new UnsupportedOperationException("Fenix: top-level output is not a class: " + tree.getClass());
                String name = (javaPackage.isEmpty() ? "" : javaPackage + ".") + declaration.name;
                if (declarations.put(name, declaration) != null) throw new IllegalStateException("Duplicate generated class: " + name);
                declarationModules.put(name, unit.compilationUnit().getUnit().getPackage().getModule());
                sourceLines.put(name, lineMap);
                sourceNames.put(name, unit.sourceName().replace('\\', '/').replaceAll("^.*/", ""));
            }
        }
        }
        if (!CeylonLog.instance(context).errors().isEmpty())
            throw new IllegalStateException("Codegen diagnostics: " + CeylonLog.instance(context).errors());
        var generated = new LinkedHashMap<String, String>();
        var debugSources = new HashMap<String, CeylonDebugInfo.Source>();
        var owners = new HashSet<String>(dependencies.binaryNames());
        owners.addAll(runtimeClasses.keySet()); owners.addAll(declarations.keySet());
        if (natives != null) owners.addAll(natives.names());
        var references = new HashSet<String>();
        var packages = new HashSet<String>();
        try (var javaPhase = CompilerPhase.start("codegen.java");
             var generics = new JavaGenericLowering(dependencies.classPath(), runtimeClasses, declarations,
                bootstrap == null ? handwritten.sources() : bootstrap.nativeSources(), handwritten.encoding())) {
            for (var entry : declarations.entrySet()) {
                var declaration = entry.getValue();
                try (var phase = CompilerPhase.start("lowering")) {
                    generics.lower(declaration);
                    LetExprLowering.lower(declaration);
                    JavaSourceLowering.lower(declaration);
                }
                var resolved = JavaNameLowering.lower(declaration, name -> owners.contains(name) || generics.isTypeOwner(name));
                references.addAll(resolved);
                // Retain genuine enclosing classes, without treating package
                // prefixes that happen to name unrelated classes as type owners.
                for (String owner : resolved) references.addAll(generics.enclosingTypeOwners(owner));
                int dot = entry.getKey().lastIndexOf('.');
                packages.add(dot < 0 ? "" : entry.getKey().substring(0, dot));
                var make = TreeMaker.instance(context);
                var compilation = make.TopLevel(org.eclipse.ceylon.fenix.javatree.List.nil(),
                        dot < 0 ? null : make.qualified(entry.getKey().substring(0, dot)),
                        org.eclipse.ceylon.fenix.javatree.List.of(declaration));
                JavaPrinter.PrintedSource printed;
                try (var phase = CompilerPhase.start("emission")) {
                    printed = new JavaPrinter().print(compilation, sourceLines.get(entry.getKey()));
                }
                String java = printed.source();
                debugSources.put(entry.getKey().replace('.', '/') + ".java",
                        new CeylonDebugInfo.Source(sourceNames.get(entry.getKey()), printed.lines(), printed.syntheticMethods()));
                observer.generated(entry.getKey(), java);
                generated.put(entry.getKey(), java);
            }
        }
        String main = options.entryPoint() == null ? null : (options.entryPoint().packageName().isEmpty() ? "" : org.eclipse.ceylon.compiler.java.util.Util.quoteJavaKeywords(options.entryPoint().packageName()) + ".")
                + options.entryPoint().functionName() + "_";
        if (main != null && !generated.containsKey(main)) throw new IllegalArgumentException("Entry point not found: " + options.entryPoint());
        dependencies.recheck();
        Files.createDirectories(output.getParent());
        Path stage = Files.createTempDirectory(output.getParent(), ".fenix-transformer-");
        boolean retained = false;
        try {
            var javaSources = new ArrayList<Path>();
            var sourceOwners = new LinkedHashMap<Path, org.eclipse.ceylon.model.typechecker.model.Module>();
            var sourcePackages = new HashMap<Path, String>();
            try (var phase = CompilerPhase.start("io.staging")) {
            for (var entry : generated.entrySet()) {
                // Library owners may differ only by case (e.g. parseUri/parseURI).
                // Keep source units separate even on a case-insensitive filesystem.
                var source = stage.resolve("src/" + (library ? javaSources.size() + "/" : "")
                        + entry.getKey().replace('.', '/') + ".java");
                Files.createDirectories(source.getParent());
                Files.writeString(source, entry.getValue());
                javaSources.add(source);
                sourceOwners.put(source, declarationModules.get(entry.getKey()));
                int dot = entry.getKey().lastIndexOf('.');
                sourcePackages.put(source, dot < 0 ? "" : entry.getKey().substring(0, dot));
            }
            }
            var classes = Files.createDirectory(stage.resolve("classes"));
            var classPath = new ArrayList<>(dependencies.classPath());
            var runtimeSnapshot = runtime == null ? null : runtime.stage(stage);
            if (runtimeSnapshot != null) classPath.add(runtimeSnapshot);
            if (bootstrap != null) for (Path source : bootstrap.nativeSources()) {
                sourceOwners.put(source, modules.getLanguageModule());
                sourcePackages.put(source, natives.packageName(source));
            }
            var originalJava = new HashMap<Path, Path>();
            if (bootstrap == null && natives != null) for (Path original : handwritten.sources()) {
                String javaPackage = natives.packageName(original);
                String logicalPackage = org.eclipse.ceylon.common.JVMModuleUtil.unquoteJavaKeywords(javaPackage);
                var module = modules.getListOfModules().stream().filter(m -> !m.isDefaultModule()
                        && (logicalPackage.equals(m.getNameAsString()) || logicalPackage.startsWith(m.getNameAsString() + "."))
                        && checked.units().stream().anyMatch(u -> u.compilationUnit().getUnit().getPackage().getModule() == m))
                        .max(Comparator.comparingInt(m -> m.getNameAsString().length()))
                        .orElseGet(() -> checked.units().stream().map(u -> u.compilationUnit().getUnit().getPackage().getModule())
                                .filter(org.eclipse.ceylon.model.typechecker.model.Module::isDefaultModule).findFirst()
                                .orElseThrow(() -> new IllegalArgumentException("Java package is outside the selected source modules: " + javaPackage)));
                Path staged = stage.resolve("handwritten/" + originalJava.size() + "/" + original.getFileName());
                Files.createDirectories(staged.getParent());
                Files.writeString(staged, Files.readString(original, handwritten.encoding()));
                sourceOwners.put(staged, module); sourcePackages.put(staged, javaPackage); originalJava.put(staged, original);
            }
            var diagnostics = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            NamedModuleCompilation.Output compiledOutput;
            try {
                compiledOutput = NamedModuleCompilation.compile(stage, sourceOwners, sourcePackages, classPath, dependencies,
                        runtimeSnapshot, references, packages, diagnostics, writer);
            } finally {
                observer.javac(diagnostics.getDiagnostics());
            }
            boolean compiled = compiledOutput != null;
            var libraryClasses = compiled ? compiledOutput.flat() : null;
            if (!compiled) {
                if (!handwritten.sources().isEmpty()) {
                    for (var diagnostic : diagnostics.getDiagnostics()) {
                        if (diagnostic.getKind() != javax.tools.Diagnostic.Kind.ERROR) continue;
                        Path file = diagnostic.getSource() == null ? null : Path.of(diagnostic.getSource().toUri());
                        sourceDiagnostics.add(new Diagnostic(file == null ? "javac" : originalJava.getOrDefault(file, file).toString(),
                                Diagnostic.Severity.ERROR, Diagnostic.Origin.CODEGEN, (int)diagnostic.getLineNumber(),
                                (int)diagnostic.getColumnNumber(), diagnostic.getMessage(Locale.ROOT), 0));
                    }
                    return failure(sourceDiagnostics);
                }
                retained = true;
                throw new IllegalStateException("Transformer javac failure; staging retained at " + stage + "\n"
                        + diagnostics.getDiagnostics() + "\n" + writer);
            }
            var nativeUnits = new HashSet<String>();
            if (bootstrap != null) bootstrap.nativeOwners().stream().map(name -> name.replace('.', '/') + ".java").forEach(nativeUnits::add);
            else if (natives != null) for (Path original : handwritten.sources()) {
                String javaPackage = natives.packageName(original);
                nativeUnits.add((javaPackage.isEmpty() ? "" : javaPackage.replace('.', '/') + "/") + original.getFileName());
            }
            try (var phase = CompilerPhase.start("classfile.postprocess")) {
                libraryClasses.replaceAll((name, bytes) -> name.endsWith(".class") && !compiledOutput.suppliedClasses().contains(name)
                        ? CeylonDebugInfo.rewrite(bytes, debugSources, nativeUnits) : bytes);
            }
            // Publish individual named module JARs for a batch, and retain the
            // flat classpath view used by the source-batch/legacy measurement API.
            var moduleJars = new ArrayList<Path>();
            if (!compiledOutput.modules().isEmpty() && !libraryClasses.containsKey("module-info.class")) {
                Path moduleDirectory = Files.createDirectory(stage.resolve("modules"));
                for (var entry : compiledOutput.modules().entrySet()) {
                    var bytes = new TreeMap<>(entry.getValue());
                    bytes.replaceAll((name, value) -> name.endsWith(".class") && !compiledOutput.suppliedClasses().contains(name)
                            ? CeylonDebugInfo.rewrite(value, debugSources, nativeUnits) : value);
                    Path jar = moduleDirectory.resolve(entry.getKey() + ".jar");
                    OutputPublication.packageClasses(bytes, jar); moduleJars.add(jar);
                }
            }
            if (runtimeSnapshot != null) Files.delete(runtimeSnapshot);
            dependencies.recheck();
            if (library) {
                Path jar = stage.resolve("library.jar");
                OutputPublication.packageClasses(libraryClasses, jar);
                var artifacts = new ArrayList<Path>(); artifacts.add(output);
                Path companion = output.resolveSibling(output.getFileName() + ".modules");
                if (!moduleJars.isEmpty()) {
                    if (Files.exists(companion)) throw new FileAlreadyExistsException(companion.toString());
                    new OutputPublication().publish(stage.resolve("modules"), companion);
                    for (Path moduleJar : moduleJars) artifacts.add(companion.resolve(moduleJar.getFileName()));
                }
                try { new OutputPublication().publish(jar, output); }
                catch (IOException failure) {
                    if (!moduleJars.isEmpty()) try (var files = Files.walk(companion)) {
                        for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
                    }
                    throw failure;
                }
                return new JvmCompileResult(true, sorted(sourceDiagnostics), null, artifacts);
            }
            for (var entry : libraryClasses.entrySet()) {
                Path file = classes.resolve(entry.getKey()); Files.createDirectories(file.getParent()); Files.write(file, entry.getValue());
            }
            try (var phase = CompilerPhase.start("publication")) { new OutputPublication().publish(stage, output); }
            try (var files = Files.walk(output)) {
                return new JvmCompileResult(true, sorted(sourceDiagnostics), main, files.filter(Files::isRegularFile).sorted().toList());
            }
        } finally {
            if (!retained && Files.exists(stage)) try (var files = Files.walk(stage)) {
                for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
        }
    }

    // Fenix: CeylonEnter's preparation passes, preserving batch boundaries and ordering.
    private static void prepare(TypecheckResult checked, CeylonTransformer gen, LanguageRuntime runtime, ClassFileModelInputs binaryModels,
            BootstrapInputs bootstrap) {
        var boxing = new CompilerBoxingDeclarationVisitor(gen);
        var visited = Collections.newSetFromMap(new IdentityHashMap<org.eclipse.ceylon.model.typechecker.model.Declaration, Boolean>());
        var language = checked.units().getFirst().compilationUnit().getUnit().getPackage().getModule().getLanguageModule();
        for (var languagePackage : language.getPackages()) {
            if (languagePackage instanceof org.eclipse.ceylon.model.loader.model.LazyPackage) continue;
            for (var declaration : languagePackage.getMembers()) prepareLanguageBoxing(declaration, boxing, visited);
        }
        binaryModels.prepareLanguageAbi();
        var forced = new ForcedCaptureVisitor();
        for (var unit : checked.units()) {
            var tree = unit.compilationUnit();
            tree.visit(strict(forced));
            for (var declaration : tree.getUnit().getDeclarations()) {
                if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed
                        && !(typed instanceof org.eclipse.ceylon.model.typechecker.model.Setter) && !typed.isCaptured())
                    tree.visit(strict(new MethodOrValueReferenceVisitor(typed)));
            }
        }
        visit(checked, gen.getEeVisitor(), new UnsupportedVisitor(gen.getEeVisitor()), new AnnotationDeclarationVisitor(gen));
        visit(checked, new CompilerBoxingDeclarationVisitor(gen), new SmallDeclarationVisitor(), new AnnotationModelVisitor(gen));
        visit(checked, new JvmMissingNativeVisitor(model -> {
            var pkg = org.eclipse.ceylon.model.typechecker.model.ModelUtil.getPackage(model);
            return pkg != null && pkg.getModule().isLanguageModule()
                    && (bootstrap == null ? runtime.owns(Naming.toplevelClassName(pkg.getNameAsString(), model))
                        : bootstrap.nativeOwners().contains(Naming.toplevelClassName(pkg.getNameAsString(), model)));
        }), new CompilerBoxingVisitor(gen), new SmallVisitor(),
                new DeferredVisitor(), new DefiniteAssignmentVisitor(), new TypeParameterCaptureVisitor(), new InterfaceVisitor());
    }

    // Source-loaded language models need the same boxing preparation as source declarations.
    private static void prepareLanguageBoxing(org.eclipse.ceylon.model.typechecker.model.Declaration declaration,
            CompilerBoxingDeclarationVisitor boxing, Set<org.eclipse.ceylon.model.typechecker.model.Declaration> visited) {
        if (!visited.add(declaration)) return;
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Scope scope)
            for (var member : scope.getMembers()) prepareLanguageBoxing(member, boxing, visited);
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed
                && !(typed instanceof org.eclipse.ceylon.model.typechecker.model.Setter))
            boxing.prepareExternalDeclaration(typed);
    }

    private static void visit(TypecheckResult checked, Visitor... visitors) {
        for (var unit : checked.units()) for (var visitor : visitors) unit.compilationUnit().visit(strict(visitor));
    }

    private static Visitor strict(Visitor visitor) {
        return visitor.setExceptionHandler((exception, node) -> {
            throw new IllegalStateException("Transformer visitor failed at " + node.getNodeType() + " " + node.getLocation(), exception);
        });
    }

    private static java.util.List<Diagnostic> codegenDiagnostics(CheckedUnit unit,
            Set<org.eclipse.ceylon.compiler.typechecker.tree.Message> seenMessages) {
        var diagnostics = new ArrayList<Diagnostic>();
        unit.compilationUnit().visit(strict(new Visitor() {
            @Override public void visitAny(org.eclipse.ceylon.compiler.typechecker.tree.Node node) {
                for (var error : node.getErrors()) {
                    if (error instanceof CodeGenError codegen && codegen.getCause() != null)
                        throw new IllegalStateException("Codegen failed in " + unit.sourceName() + ": " + error.getMessage(), codegen.getCause());
                    if (seenMessages.add(error)) {
                        var location = error instanceof org.eclipse.ceylon.compiler.typechecker.tree.AnalysisMessage analysis
                                ? analysis.getTreeNode() : node;
                        var token = location.getToken();
                        diagnostics.add(new Diagnostic(unit.sourceName(),
                                error.isWarning() ? Diagnostic.Severity.WARNING : Diagnostic.Severity.ERROR, Diagnostic.Origin.CODEGEN,
                                token == null ? 0 : token.getLine(), token == null ? 0 : token.getCharPositionInLine() + 1,
                                error.getMessage(), error.getCode()));
                    }
                }
                super.visitAny(node);
            }
        }));
        return diagnostics.stream().distinct().toList();
    }
    static List<Diagnostic> sorted(List<Diagnostic> diagnostics) {
        return diagnostics.stream().sorted(Comparator.comparing(Diagnostic::sourceName)
                .thenComparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column)).toList();
    }
    static JvmCompileResult failure(List<Diagnostic> diagnostics) {
        return new JvmCompileResult(false, sorted(diagnostics), null, List.of());
    }

}
