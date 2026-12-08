package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.common.JVMModuleUtil;
import org.eclipse.ceylon.compiler.java.loader.AnnotationLoader;
import org.eclipse.ceylon.compiler.java.loader.SourceDeclarationVisitor;
import org.eclipse.ceylon.compiler.java.codegen.Naming;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;
import org.eclipse.ceylon.model.loader.*;
import org.eclipse.ceylon.model.loader.Timer;
import org.eclipse.ceylon.model.loader.mirror.*;
import org.eclipse.ceylon.model.loader.model.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.util.JdkModules;
import org.eclipse.ceylon.model.typechecker.util.ModuleManager;

/** Installs the legacy metadata loader over detached classfile mirrors, before checking sources. */
final class ClassFileModelInputs extends AbstractModelLoader implements ExternalModelInputs, AutoCloseable {
    private final ClassFileMirrors mirrors;
    private final Set<String> names;
    private final PreparedJavaDependencies dependencies;
    private final Map<String, byte[]> runtime;
    private JavaFunctionalInterfaces functionalInterfaces;
    private final Map<java.nio.file.Path, Module> javaModules = new HashMap<>();
    private final Set<java.nio.file.Path> anonymousInputs = new HashSet<>();
    private final Map<String, Module> packageOwners = new HashMap<>();
    private final Set<Module> compiledModules = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Module> sourceModules = Collections.newSetFromMap(new IdentityHashMap<>());
    private ModuleManager registry;
    private Module classpath;
    private AnnotationLoader annotations;
    private List<Package> languageSourcePackages;
    private List<Package> userSourcePackages = List.of();
    private final Set<String> sourceDeclarations = new HashSet<>();
    private final boolean bootstrap;
    private final Set<String> nativeOwners;
    private final JavaSourceMirrors nativeMirrors;

    ClassFileModelInputs(PreparedJavaDependencies dependencies, Map<String, byte[]> runtime) {
        this(dependencies, runtime, null, null);
    }
    ClassFileModelInputs(PreparedJavaDependencies dependencies, Map<String, byte[]> runtime, Set<String> nativeOwners, JavaSourceMirrors nativeMirrors) {
        this.dependencies = dependencies;
        this.runtime = runtime;
        this.bootstrap = nativeOwners != null;
        this.nativeOwners = nativeOwners == null ? Set.of() : Set.copyOf(nativeOwners);
        this.nativeMirrors = nativeMirrors;
        mirrors = new ClassFileMirrors(dependencies, runtime); names = new HashSet<>(mirrors.names());
        if (nativeMirrors != null && !bootstrap) names.addAll(nativeMirrors.names());
    }

    /** Binary-only diagnostic session: no checked-source graph or bootstrap declarations. */
    void initializeBinaryLanguage(String version) {
        modules = new Modules();
        jdkProvider = new JdkProvider();
        var language = createModule(List.of("ceylon", "language"), version);
        language.setLanguageModule(language); language.setAvailable(true);
        modules.setLanguageModule(language); modules.getListOfModules().add(language);
        var manager = new ModuleManager() {
            { setModules(ClassFileModelInputs.this.modules); }
            @Override protected Module createModule(List<String> name, String version) {
                return ClassFileModelInputs.this.createModule(name, version);
            }
        };
        findOrCreatePackage(language, CEYLON_LANGUAGE);
        initialize(modules, manager);
        // Select the loader's existing binary path, not its source-bootstrap path.
        languageSourcePackages = List.of();
        isBootstrap = false;
        modules.setDefaultModule(classpath);
        sourcesBound(List.of());
        language.addImport(new ModuleImport(null, classpath, false, false));
        language.addImport(new ModuleImport(null, manager.getOrCreateModule(List.of("java", "base"), jdkProvider.getJDKVersion()), false, false));
    }

    /** Diagnostic snapshot, including locals kept outside Scope.getMembers(). */
    Map<String, List<Declaration>> binaryModelDeclarations() {
        var result = new TreeMap<String, List<Declaration>>();
        var cached = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        cached.addAll(typeDeclarationsByName.values()); cached.addAll(valueDeclarationsByName.values());
        for (var declaration : cached) {
            var mirror = switch (declaration) {
                case LazyClass type -> type.classMirror;
                case LazyInterface type -> type.classMirror;
                case LazyFunction function -> function.classMirror;
                case LazyValue value -> value.classMirror;
                case null, default -> null;
            };
            if (mirror != null && runtime.containsKey(mirror.getQualifiedName()))
                result.computeIfAbsent(mirror.getQualifiedName(), ignored -> new ArrayList<>()).add(declaration);
        }
        return result;
    }
    @Override public void initialize(Modules modules, ModuleManager registry) {
        this.modules = modules; this.registry = registry;
        languageSourcePackages = modules.getLanguageModule().getPackages().stream()
                .sorted(Comparator.comparingInt((Package p) -> p.getNameAsString().length()).reversed()).toList();
        initModuleManager(registry); jdkProvider = new JdkProvider();
        typeFactory = new Unit(); typeParser = new TypeParser(this); timer = new Timer(false);
        if (bootstrap) sourcePackage(modules.getLanguageModule(), CEYLON_LANGUAGE);
        isBootstrap = true; setupWithNoStandardModules(); annotations = new AnnotationLoader(this, typeFactory);
        classpath = registry.getOrCreateModule(List.of("fenix", "java", "classpath"), "unversioned");
        ((LazyModule)classpath).setJava(true); classpath.setAvailable(true);
        for (String name : names) if ((name.endsWith("." + NamingBase.MODULE_DESCRIPTOR_CLASS_NAME) || name.endsWith("." + NamingBase.OLD_MODULE_DESCRIPTOR_CLASS_NAME))) {
            var mirror = mirrors.find(name);
            var metadata = mirror.getAnnotation(CEYLON_MODULE_ANNOTATION);
            if (metadata == null) continue;
            String moduleName = (String)metadata.getValue("name"), version = (String)metadata.getValue("version");
            if (moduleName == null || version == null || moduleName.equals(CEYLON_LANGUAGE)) continue;
            compiledModules.add(registry.getOrCreateModule(ModuleManager.splitModuleName(moduleName), version));
        }
        for (var root : dependencies.classPath()) {
            var artifact = dependencies.artifacts().get(root);
            var identity = artifact.identities().isEmpty()
                    ? new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.ModuleIdentity("fenix.java.input" + javaModules.size(), "unversioned")
                    : artifact.identities().getFirst();
            if (artifact.identities().isEmpty()) anonymousInputs.add(root);
            var module = registry.getOrCreateModule(ModuleManager.splitModuleName(identity.name()), identity.version());
            if (artifact.ceylonModules().isEmpty()) {
                ((LazyModule)module).setJava(true); module.setNativeBackends(Backend.Java.asSet()); module.setAvailable(true);
                var descriptor = artifact.descriptor();
                ((LazyModule)module).setExportedJavaPackages(descriptor != null && !descriptor.isAutomatic()
                        ? descriptor.exports().stream().filter(e -> !e.isQualified()).map(e -> e.source()).toList()
                        : names.stream().filter(n -> root.equals(dependencies.classPathRoot(n))).map(ClassFileModelInputs::packageName).distinct().toList());
            }
            // A class directory may bundle several Ceylon modules; their package prefixes
            // retain ownership below. An ordinary artifact has one model for every alias.
            if (artifact.ceylonModules().size() <= 1) {
                javaModules.put(root, module);
                for (var alias : artifact.identities()) registry.registerArtifactIdentity(alias.name(), alias.version(), module);
            }
        }
        for (var root : dependencies.classPath()) {
            var artifact = dependencies.artifacts().get(root);
            if (!artifact.ceylonModules().isEmpty()) continue; // @Module defines this graph.
            var module = javaModules.get(root);
            if (module == null) continue;
            for (var required : artifact.requirements()) {
                Module target = registry.findArtifactModule(required.name(), required.version());
                // Build tools chose the supplied version. An unversioned requires/pom
                // edge names that artifact; this performs no resolution or lookup.
                if (target == null) target = registry.findArtifactModule(required.name(), null);
                if (target == null && jdkProvider.isJDKModule(required.name()))
                    target = registry.getOrCreateModule(ModuleManager.splitModuleName(required.name()), jdkProvider.getJDKVersion());
                if (target != null && target != module)
                    module.addImport(new ModuleImport(null, target, required.optional(), required.shared(), Backend.Java.asSet()));
            }
        }
    }

    @Override public Module createModule(List<String> name, String version) {
        var result = new LazyModule() { @Override protected AbstractModelLoader getModelLoader() { return ClassFileModelInputs.this; } };
        result.setName(name); result.setVersion(version); result.setLanguageModule(modules.getLanguageModule());
        String moduleName = result.getNameAsString();
        if (jdkProvider.isJDKModule(moduleName) && JdkModules.supportedVersion(version)) {
            result.setJava(true); result.setNativeBackends(Backend.Java.asSet()); result.setAvailable(true);
            result.setExportedJavaPackages(List.copyOf(jdkProvider.getJDKExports(moduleName)));
        }
        result.setPackagePathsProvider(() -> packageOwners.entrySet().stream().filter(e -> e.getValue() == result)
                .map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet()));
        return result;
    }
    @Override public Package sourcePackage(Module module, String name) {
        var pkg = findOrCreatePackage(module, name); pkg.setDescriptorLoaded(true); return pkg;
    }
    @Override public void sourcesBound(List<CheckedUnit> units) {
        // Fenix: CeylonModelLoader.setupSourceFileObjects registers these names
        // with ClassReader. Our detached reader records source precedence directly.
        for (var unit : units) unit.compilationUnit().visit(new SourceDeclarationVisitor() {
            private void register(String name) { sourceDeclarations.add(name.replace("\\i", "").replace("\\I", "")); }
            private String prefix() { return unit.packageName().isEmpty() ? "" : JVMModuleUtil.quoteJavaKeywords(unit.packageName()) + "."; }
            @Override public void loadFromSource(Tree.Declaration declaration) {
                if (bootstrap || checkNative(declaration)) register(Naming.toplevelClassName(JVMModuleUtil.quoteJavaKeywords(unit.packageName()), declaration));
            }
            @Override public void loadFromSource(Tree.ModuleDescriptor descriptor) { register(prefix() + Naming.MODULE_DESCRIPTOR_CLASS_NAME); }
            @Override public void loadFromSource(Tree.PackageDescriptor descriptor) { register(prefix() + Naming.PACKAGE_DESCRIPTOR_CLASS_NAME); }
        }.setExceptionHandler((failure, node) -> { throw new IllegalStateException("Source registration failed at " + node.getLocation(), failure); }));
        if (nativeMirrors != null && !bootstrap) nativeMirrors.ceylonSources(this::sourceBinaryName);
        userSourcePackages = units.stream().map(u -> u.compilationUnit().getUnit().getPackage()).distinct()
                .sorted(Comparator.comparingInt((Package p) -> p.getNameAsString().length()).reversed()).toList();
        // Source module discovery can rebind a package from default to its named module.
        packagesByName.clear();
        for (var unit : units) {
            var pkg = unit.compilationUnit().getUnit().getPackage(); sourceModules.add(pkg.getModule());
            // An explicit Java helper root may share the module's identity. The
            // source descriptor still defines a Ceylon module and its package visibility.
            if (pkg.getModule() instanceof LazyModule lazy) lazy.setJava(false);
            packageOwners.put(pkg.getNameAsString(), pkg.getModule()); findOrCreatePackage(pkg.getModule(), pkg.getNameAsString());
        }
        if (bootstrap) {
            languageSourcePackages = List.copyOf(modules.getLanguageModule().getPackages());
            for (String owner : nativeOwners) packageOwners.put(packageName(owner), modules.getLanguageModule());
        }
        if (nativeMirrors != null && !bootstrap) for (String name : nativeMirrors.names()) {
            String pkg = packageName(name).replace("$", "");
            Module owner = sourceModules.stream().filter(m -> !m.isDefaultModule()
                    && (pkg.equals(m.getNameAsString()) || pkg.startsWith(m.getNameAsString() + ".")))
                    .max(Comparator.comparingInt(m -> m.getNameAsString().length())).orElse(classpath);
            packageOwners.put(pkg, owner);
        }
        for (String module : jdkProvider.getJDKModuleNames()) registry.getOrCreateModule(List.of(module.split("\\.")), jdkProvider.getJDKVersion());
        for (String name : names) {
            String pkg = packageName(name).replace("$", "");
            if (packageOwners.containsKey(pkg)) continue;
            // Fenix: an entryless/default batch consumes explicit Java inputs as a
            // classpath, just like class directories. JPMS identities apply to
            // named source modules; they must not make default declarations native.
            Module owner = sourceModules.stream().allMatch(Module::isDefaultModule)
                    ? classpath : javaModules.getOrDefault(dependencies.classPathRoot(name), classpath);
            // Raw Java helper directories can contribute to the source module's
            // own package subtree, but cannot expose unrelated packages implicitly.
            if (anonymousInputs.contains(dependencies.classPathRoot(name)))
                for (var module : sourceModules)
                    if (!module.isDefaultModule() && (pkg.equals(module.getNameAsString()) || pkg.startsWith(module.getNameAsString() + "."))
                            && (owner.isJava() || module.getNameAsString().length() > owner.getNameAsString().length())) owner = module;
            if (pkg.equals(CEYLON_LANGUAGE) || pkg.startsWith(CEYLON_LANGUAGE + ".")
                    || pkg.startsWith("org.eclipse.ceylon.compiler.java.language")
                    || pkg.startsWith("org.eclipse.ceylon.compiler.java.runtime")
                    || pkg.startsWith("org.eclipse.ceylon.compiler.java.metadata")) owner = modules.getLanguageModule();
            else for (var module : compiledModules)
                if ((pkg.equals(module.getNameAsString()) || pkg.startsWith(module.getNameAsString() + "."))
                        && (!compiledModules.contains(owner) || module.getNameAsString().length() > owner.getNameAsString().length())) owner = module;
            packageOwners.put(pkg, owner);
        }
        for (var entry : packageOwners.entrySet()) {
            if (entry.getValue().getDirectPackage(entry.getKey()) == null) findOrCreatePackage(entry.getValue(), entry.getKey());
        }
        for (var module : compiledModules) if (!sourceModules.contains(module)) loadCompiledModule(module);
        if (!bootstrap) {
            var language = modules.getLanguageModule();
            var descriptor = mirrors.find("ceylon.language.$module_");
            if (descriptor != null) {
                String group = getAnnotationStringValue(descriptor, CEYLON_MODULE_ANNOTATION, "group");
                String artifact = getAnnotationStringValue(descriptor, CEYLON_MODULE_ANNOTATION, "artifact");
                if (group != null && !group.isEmpty()) language.setGroupId(group);
                if (artifact != null && !artifact.isEmpty()) language.setArtifactId(artifact);
            }
        }
        for (var module : sourceModules) {
            module.addImport(new ModuleImport(null, classpath, false, false));
            if (module.isDefaultModule()) {
                for (var dependency : List.copyOf(modules.getListOfModules()))
                    if (dependency != module && (dependency.isJava() || compiledModules.contains(dependency)))
                        module.addImport(new ModuleImport(null, dependency, false, false));
            }
        }
        loadPackageDescriptors();
    }
    void prepareCodegen() {
        // Internal codegen queries need java.base even when the source has no Java imports.
        Module base = registry.getOrCreateModule(List.of("java", "base"), jdkProvider.getJDKVersion());
        for (var source : sourceModules)
            if (!bootstrap || source.getImports().stream().noneMatch(i -> i.getModule() == base))
                source.addImport(new ModuleImport(null, base, false, false));
        // Fenix: AbstractModelLoader.setupCompanionClass tests the binary owner.
        // Preserve checked language declarations, but give codegen the same ABI fact
        // as a LazyInterface loaded from the authenticated runtime.
        if (bootstrap) {
            // The language's native Java implementation depends on the explicit
            // support modules as well as the descriptor's java.base import.
            for (var source : sourceModules) for (var dependency : dependencies.classPath().stream().map(javaModules::get).filter(Objects::nonNull).toList())
                if (source.getImports().stream().noneMatch(i -> i.getModule() == dependency))
                    source.addImport(new ModuleImport(null, dependency, false, false, Backend.Java.asSet()));
            return; // Fenix: InterfaceVisitor determines companion bodies from source.
        }
        for (var pkg : languageSourcePackages) for (var declaration : pkg.getMembers()) {
            if (declaration instanceof Interface iface && iface.isToplevel()) {
                String owner = Naming.toplevelClassName(JVMModuleUtil.quoteJavaKeywords(pkg.getNameAsString()), iface);
                iface.setCompanionClassNeeded(mirrors.find(owner + "$impl") != null);
            }
        }
    }
    void prepareLanguageAbi() {
        if (bootstrap) return; // Fenix: source preparation/annotation visitors own the output ABI.
        // The source graph supplies Ceylon identity/types. Calls link against the
        // runtime, so use the same erasure/untrusted flags as its binary models.
        var visited = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var pkg : languageSourcePackages) for (var declaration : pkg.getMembers()) {
            var mirror = mirrors.find(Naming.toplevelClassName(JVMModuleUtil.quoteJavaKeywords(pkg.getNameAsString()), declaration));
            if (mirror != null) prepareLanguageAbi(declaration, mirror, visited);
        }
    }
    private void prepareLanguageAbi(Declaration declaration, ClassMirror owner, Set<Declaration> visited) {
        if (!visited.add(declaration)) return;
        if (declaration instanceof TypedDeclaration typed && !(typed instanceof Setter) && typed.getName() != null) {
            String selector = Naming.selector(typed, 0);
            var candidates = owner.getDirectMethods().stream().filter(m -> m.getName().equals(selector)
                    && m.isStatic() == (typed.isToplevel() || typed.isStatic())
                    && m.getAnnotation(CEYLON_IGNORE_ANNOTATION) == null).toList();
            if (candidates.size() == 1) {
                var method = candidates.getFirst();
                markUnboxed(typed, method, method.getReturnType());
                markTypeErased(typed, method, method.getReturnType());
                markUntrustedType(typed, method, method.getReturnType());
                if (typed instanceof Function function && function.isAnnotation() && function.getAnnotationConstructor() == null)
                    annotations.setAnnotationConstructor(function, owner, method);
            }
        }
        if (declaration instanceof ClassOrInterface container) for (var member : container.getMembers()) {
            if (member instanceof ClassOrInterface) {
                var nested = mirrors.find(owner.getFlatName() + "$" + JVMModuleUtil.quoteJavaKeywords(member.getName()));
                if (nested != null) prepareLanguageAbi(member, nested, visited);
            } else prepareLanguageAbi(member, owner, visited);
        }
    }
    private static String packageName(String name) { int dot = name.lastIndexOf('.'); return dot < 0 ? "" : name.substring(0, dot); }
    private Declaration languageSource(String name, DeclarationType kind) {
        String logical = name.replace('$', '.');
        var sourcePackages = new ArrayList<>(languageSourcePackages); sourcePackages.addAll(userSourcePackages);
        for (var pkg : sourcePackages) {
            if (!pkg.getNameAsString().isEmpty() && !logical.startsWith(pkg.getNameAsString() + ".")) continue;
            String relative = pkg.getNameAsString().isEmpty() ? logical : logical.substring(pkg.getNameAsString().length() + 1);
            Declaration result = null; Scope scope = pkg;
            for (String part : relative.split("\\.")) {
                if (scope == null) return null;
                // Fenix: source packages can be LazyPackage during bootstrap. A
                // missing source name must not recursively re-enter mirror lookup.
                String memberName = part;
                result = bootstrap ? scope.getMembers().stream().filter(d -> memberName.equals(d.getName())).findFirst().orElse(null)
                        : scope.getDirectMember(part, null, false);
                if (result == null && part.endsWith("_")) {
                    String valueName = part.substring(0, part.length() - 1);
                    result = bootstrap ? scope.getMembers().stream().filter(d -> valueName.equals(d.getName())).findFirst().orElse(null)
                            : scope.getDirectMember(valueName, null, false);
                }
                if (result == null) return null;
                scope = result instanceof Scope nested ? nested : null;
            }
            if (kind == DeclarationType.TYPE && result instanceof Value value) return value.getTypeDeclaration();
            return result;
        }
        return null;
    }
    @Override public Declaration getDeclaration(Module module, String pkgName, String name, Scope scope) {
        // Fenix: only the checked language packages are bootstrap sources. Other
        // language packages use the legacy binary declaration cache, including
        // the separate type/value entries of a recursively completed object.
        if (name.startsWith(CEYLON_LANGUAGE + ".")
                && languageSourcePackages.stream().noneMatch(pkg -> pkg.getNameAsString().equals(pkgName)))
            return convertToDeclaration(getLanguageModule(), name, DeclarationType.TYPE);
        return super.getDeclaration(module, pkgName, name, scope);
    }
    @Override public Declaration convertToDeclaration(Module module, String name, DeclarationType kind) {
        Declaration source = (name.startsWith(CEYLON_LANGUAGE + ".") || isSourceDeclaration(name)) ? languageSource(name, kind) : null;
        if (source != null) return source;
        if (!bootstrap && nativeMirrors != null && nativeMirrors.owns(name)) {
            var mirror = nativeMirrors.find(name);
            if (mirror != null) module = findModuleForClassMirror(mirror);
        }
        return super.convertToDeclaration(module, name, kind);
    }
    @Override public Declaration convertToDeclaration(Module module, ClassMirror mirror, DeclarationType kind) {
        String name = mirror.getFlatName();
        Declaration source = (name.startsWith(CEYLON_LANGUAGE + ".") || isSourceDeclaration(name)) ? languageSource(name, kind) : null;
        if (source != null) return source;
        if (!bootstrap && nativeMirrors != null && nativeMirrors.owns(name)) module = findModuleForClassMirror(mirror);
        return super.convertToDeclaration(module, mirror, kind);
    }
    @Override protected ClassMirror lookupNewClassMirror(Module module, String name) {
        String binary = JVMModuleUtil.quoteJavaKeywords(name);
        if (isSourceDeclaration(binary)) return null;
        if (name.startsWith(CEYLON_LANGUAGE + ".") && languageSource(name, DeclarationType.TYPE) != null) return null;
        ClassMirror mirror = nativeMirrors == null ? mirrors.find(name) : nativeMirrors.find(name);
        if (mirror == null) mirror = mirrors.find(name);
        if (mirror == null && lastPartHasLowerInitial(name) && !name.endsWith("_") && !sourceDeclarations.contains(binary + "_"))
            mirror = nativeMirrors == null ? mirrors.find(name + "_") : nativeMirrors.find(name + "_");
        return mirror;
    }
    private String sourceBinaryName(String name) {
        for (String source : sourceDeclarations) {
            if (name.equals(source) || name.startsWith(source + "$")) return name;
            if (name.startsWith(source + ".")) return source + name.substring(source.length()).replace('.', '$');
        }
        return null;
    }
    private boolean isSourceDeclaration(String binary) { return sourceBinaryName(binary) != null; }
    @Override protected String assembleJavaClass(String name, String pkg) {
        String relative = pkg.isEmpty() ? name : name.substring(pkg.length() + 1);
        return (pkg.isEmpty() ? "" : pkg + ".") + relative.replace('.', '$');
    }
    @Override public Module findModuleForClassMirror(ClassMirror mirror) {
        String pkg = mirror.getPackage().getQualifiedName().replace("$", "");
        String platform = jdkProvider.getJDKModuleNameForPackage(pkg);
        return platform == null ? packageOwners.getOrDefault(pkg, classpath)
                : registry.getOrCreateModule(List.of(platform.split("\\.")), jdkProvider.getJDKVersion());
    }
    @Override public boolean loadPackage(Module module, String pkg, boolean declarations) {
        boolean platform = jdkProvider.isJDKPackage(module.getNameAsString(), pkg);
        boolean exists = platform || packageOwners.get(pkg) == module;
        if (!exists) return false;
        if (declarations && loadedPackages.add(cacheKeyByModule(module, pkg))) {
            Set<String> files = new TreeSet<>();
            if (platform) {
                var path = java.nio.file.FileSystems.getFileSystem(java.net.URI.create("jrt:/"))
                        .getPath("modules", module.getNameAsString(), pkg.replace('.', '/'));
                try (var stream = java.nio.file.Files.list(path)) {
                    stream.filter(p -> p.toString().endsWith(".class")).forEach(p -> files.add(pkg + "." + p.getFileName().toString().replaceFirst("\\.class$", "")));
                } catch (IOException e) { throw new UncheckedIOException(e); }
            } else for (String name : names) if (packageName(name).replace("$", "").equals(pkg)) files.add(name);
            for (String name : files) {
                String simple = name.substring(name.lastIndexOf('.') + 1);
                if (simple.indexOf('$', 1) >= 0 || isModuleOrPackageDescriptorName(simple)
                        || isSourceDeclaration(name) || isTypeHidden(module, name)) continue;
                convertToDeclaration(module, name, DeclarationType.TYPE);
            }
            if (module.getNameAsString().equals(JAVA_BASE_MODULE_NAME) && pkg.equals("java.lang")) loadJavaBaseExtras();
        }
        return true;
    }
    @Override protected boolean isOverridingMethod(MethodMirror method) {
        return method.getAnnotation("ceylon.language.ActualAnnotation$annotation$") != null
                || inheritedMethods(method).stream().anyMatch(m -> sameParameters(method, m));
    }
    @Override protected boolean isOverloadingMethod(MethodMirror method) { return inheritedMethods(method).stream().anyMatch(m -> !sameParameters(method, m)); }
    private List<MethodMirror> inheritedMethods(MethodMirror method) {
        var result = new ArrayList<MethodMirror>(); var pending = new ArrayDeque<ClassMirror>(); var seen = new HashSet<String>();
        pending.add(method.getEnclosingClass());
        while (!pending.isEmpty()) {
            var cls = pending.remove(); if (!seen.add(cls.getFlatName())) continue;
            if (cls != method.getEnclosingClass()) for (var candidate : cls.getDirectMethods())
                if (candidate.getName().equals(method.getName()) && (candidate.isPublic() || candidate.isProtected() || candidate.isDefaultAccess()) && !candidate.isStatic()) result.add(candidate);
            var parent = cls.getSuperclass(); if (parent != null && parent.getDeclaredClass() != null) pending.add(parent.getDeclaredClass());
            for (var type : cls.getInterfaces()) if (type.getDeclaredClass() != null) pending.add(type.getDeclaredClass());
        }
        return result;
    }
    private static boolean sameParameters(MethodMirror left, MethodMirror right) {
        if (left instanceof ClassFileMirrors.BinaryMethod a && right instanceof ClassFileMirrors.BinaryMethod b) {
            String x = a.model.methodType().stringValue(), y = b.model.methodType().stringValue();
            return x.substring(0, x.indexOf(')')).equals(y.substring(0, y.indexOf(')')));
        }
        return false;
    }
    // Fenix: CeylonModelLoader's descriptor queries use public javac Elements/Types;
    // the existing AbstractModelLoader still builds all callable/coercion models.
    private JavaFunctionalInterfaces functionalInterfaces() {
        if (functionalInterfaces == null) try {
            functionalInterfaces = new JavaFunctionalInterfaces(dependencies.classPath(), runtime, mirrors, bootstrap ? null : nativeMirrors);
        } catch (IOException failure) { throw new UncheckedIOException(failure); }
        return functionalInterfaces;
    }
    @Override protected String isFunctionalInterface(ClassMirror klass) {
        if (klass == null || !klass.isInterface() || klass.isAnnotationType()) return null;
        var method = functionalInterfaces().method(klass);
        if (method == null) return null;
        String name = method.getName();
        boolean getter = name.length() > 3 && name.startsWith("get") && isStartOfJavaBeanPropertyName(name.codePointAt(3))
                && !Set.of("getString", "getHash", "getEquals").contains(name) && !method.isDeclaredVoid();
        boolean is = name.length() > 2 && name.startsWith("is") && isStartOfJavaBeanPropertyName(name.codePointAt(2))
                && !Set.of("isString", "isHash", "isEquals").contains(name) && method.getReturnType().getKind() == TypeKind.BOOLEAN;
        return method.getParameters().isEmpty() && (getter || is) ? NamingBase.getJavaAttributeName(name) : name;
    }
    @Override protected boolean isFunctionalInterfaceType(TypeMirror type) {
        return type.getKind() == TypeKind.DECLARED && isFunctionalInterface(type.getDeclaredClass()) != null;
    }
    @Override protected FunctionalInterfaceType getFunctionalInterfaceType(TypeMirror type) {
        return functionalInterfaces().type(type);
    }
    @Override public void close() throws IOException {
        if (functionalInterfaces != null) functionalInterfaces.close();
    }
    @Override protected void logWarning(String message) { /* Legacy nonfatal model warnings do not replace located diagnostics. */ }
    @Override protected void logVerbose(String message) {}
    @Override protected void logError(String message) { throw new ModelResolutionException(message); }
    @Override protected UnknownType.ErrorReporter makeModelErrorReporter(Module module, String message) {
        return new UnknownType.ErrorReporter(message) { @Override public void reportError() { throw new ModelResolutionException(getMessage()); } };
    }
    @Override protected void setAnnotationConstructor(LazyFunction method, MethodMirror mirror) { annotations.setAnnotationConstructor(method, mirror); }
    @Override protected void makeInteropAnnotationConstructorInvocation(AnnotationProxyMethod ctor, AnnotationProxyClass klass, List<Parameter> params) {
        annotations.makeInterorAnnotationConstructorInvocation(ctor, klass, params);
    }
}
