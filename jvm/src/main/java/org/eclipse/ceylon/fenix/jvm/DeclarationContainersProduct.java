package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.VariableTree;
import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedJvmLeaves;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Checked public declaration interfaces with the selected original JVM wrappers. */
final class DeclarationContainersProduct {
    static final String RECORD = "META-INF/ceylon-fenix/registered-declaration-containers.tsv";
    static final String SOURCE_ROOT = "language/src/ceylon/language/";
    private static final String NATIVE_ROOT = "language/runtime/";
    private static final String RUNTIME = "org/eclipse/ceylon/compiler/java/runtime/";
    private static final String META = RUNTIME + "metamodel/";
    private static final String DECL = "ceylon.language.meta.declaration.";
    private static final String TD = "L" + RUNTIME + "model/TypeDescriptor;";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String SEQUENCE = "Lceylon/language/Sequential;";
    private static final String MODULE_REF = "Lceylon/language/meta/declaration/Module;";
    private static final String PACKAGE_REF = "Lceylon/language/meta/declaration/Package;";
    private static final String MODULES_OWNER = "ceylon/language/meta/modules_";
    private static final String MODULES_HEADER = SOURCE_ROOT + "meta/modules.ceylon";
    static final String MODULES = NATIVE_ROOT + MODULES_OWNER + ".java";
    static final String MODULES_SHA = "ef100df6960fdd641ae4dd164c84d11d9998593d0af6bdf0384b62d9adc28c2e";
    static final String MODEL_ERROR = NATIVE_ROOT + META + "ModelError.java";
    private static final String UTIL = NATIVE_ROOT + "org/eclipse/ceylon/compiler/java/Util.java";
    private static final String UTIL_SHA = "f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319";
    private static final String UTIL_EXCERPT_SHA = "73707cf372761c726dcffa920ce75c53f2fa8788bb43e8664fc07c3572765a0b";
    private record Span(int first, int last, String adaptation) {
        String range() { return first + "-" + last; }
        String read(List<String> lines) { return String.join("\n", lines.subList(first - 1, last)) + "\n"; }
    }
    private record Native(String name, String sha, List<Span> spans, List<String> imports) {
        String javaPath() { return META + "decl/" + name + ".java"; }
        String source() { return NATIVE_ROOT + javaPath(); }
    }
    private static Span span(int first, int last) { return new Span(first, last, "original"); }
    private static Span adapted(int first, int last, String detail) { return new Span(first, last, detail); }
    private static final List<Native> WRAPPERS = List.of(
            new Native("ModuleImpl", "f3f94f761d169121497435f09216f7e78da27fc566aa4a696253f68e43e8c7c6", List.of(
                    span(63, 65), span(67, 76), adapted(78, 98, "installed boot-provider identity"),
                    adapted(107, 120, "synchronized package snapshot"), span(122, 134),
                    adapted(136, 151, "synchronized reference snapshot via checked Iterable.sequence"),
                    span(219, 234), span(289, 321)), List.of(
                            "java.lang.reflect.AnnotatedElement", "java.util.ArrayList", "java.util.List",
                            "org.eclipse.ceylon.compiler.java.Util", "org.eclipse.ceylon.compiler.java.metadata.Ignore",
                            "org.eclipse.ceylon.compiler.java.metadata.Name", "org.eclipse.ceylon.compiler.java.metadata.TypeInfo",
                            "ceylon.language.Sequential", "ceylon.language.meta.declaration.Import", "ceylon.language.meta.declaration.Package")),
            new Native("PackageImpl", "1207d5fe53bb1a751194eaf18c3c021a6531b5cae2c2165b9a6d8b190b619547", List.of(
                    span(42, 46), span(48, 57), span(59, 76), span(85, 104), span(224, 261)), List.of(
                            "java.lang.annotation.Annotation", "java.lang.reflect.AnnotatedElement",
                            "org.eclipse.ceylon.compiler.java.Util", "org.eclipse.ceylon.compiler.java.metadata.Ceylon",
                            "org.eclipse.ceylon.compiler.java.metadata.Ignore", "org.eclipse.ceylon.compiler.java.metadata.TypeInfo",
                            "ceylon.language.meta.declaration.AnnotatedDeclaration")),
            new Native("ImportImpl", "e6cbfc9b0824c377f8c33097030ca57fa9bab476221e14899f0a828c1be49c34", List.of(
                    span(28, 33), span(34, 44), span(46, 77), span(79, 141)), List.of(
                            "java.lang.annotation.Annotation", "java.lang.reflect.Field", "org.eclipse.ceylon.common.Nullable",
                            "org.eclipse.ceylon.compiler.java.metadata.Ceylon", "org.eclipse.ceylon.compiler.java.metadata.Ignore",
                            "org.eclipse.ceylon.compiler.java.metadata.TypeInfo", "org.eclipse.ceylon.model.typechecker.model.ModuleImport")));
    static Map<String, String> nativePins() {
        var result = new TreeMap<String, String>();
        result.put(MODEL_ERROR, "ef7849bbc625160e361255ac3163d7e59a9c562e56a98cc2dcee88b6d07dad1a");
        for (var wrapper : WRAPPERS) result.put(wrapper.source(), wrapper.sha());
        return result;
    }

    static Map<String, String> allNativePins() {
        var result = nativePins();
        result.putAll(TypeParameterMapsProduct.nativePins());
        result.putAll(AppliedInterfaceProduct.NATIVE_PINS);
        result.putAll(AppliedClassProduct.NATIVE_PINS);
        result.putAll(IterableLoopsProduct.NATIVE_PINS);
        result.putAll(IterableEnumerationProduct.PINS);
        result.putAll(OpenNominalProduct.NATIVE_PINS);
        return result;
    }

    static Map<String, byte[]> readInputs(Path root) throws IOException {
        var selected = new TreeMap<String, byte[]>();
        for (var entry : allNativePins().entrySet()) {
            var path = root.resolve(entry.getKey());
            if (!Files.isRegularFile(path)) throw new IOException("Missing pinned language source: " + entry.getKey());
            var bytes = Files.readAllBytes(path);
            requireDigest(bytes, entry.getValue(), entry.getKey());
            selected.put(entry.getKey(), bytes);
        }
        return selected;
    }

    private final CheckedRuntimeAllocation allocation;
    private final List<CheckedRuntimeAllocation.Contribution> contributions;
    private final Map<String, String> sourceDigests = new TreeMap<>();
    private final List<String> nativeRows = new ArrayList<>();
    private record Omission(String source, Branch branch) {}
    private final List<Omission> omitted = new ArrayList<>();

    private DeclarationContainersProduct(CheckedRuntimeAllocation allocation, int first) {
        this.allocation = allocation;
        var allocated = allocation.contributions();
        contributions = List.copyOf(allocated.subList(first, allocated.size()));
    }

    static DeclarationContainersProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated, byte[] modules) {
        var graph = allocation.graph();
        int first = allocation.contributions().size();
        var sources = new LinkedHashMap<String, String>();
        var scope = Map.of("Identifiable", SOURCE_ROOT + "Identifiable.ceylon",
                "Declaration", SOURCE_ROOT + "meta/declaration/Declaration.ceylon",
                "AnnotatedDeclaration", SOURCE_ROOT + "meta/declaration/AnnotatedDeclaration.ceylon",
                "Module", SOURCE_ROOT + "meta/declaration/ModuleAndPackage.ceylon",
                "Package", SOURCE_ROOT + "meta/declaration/ModuleAndPackage.ceylon",
                "Import", SOURCE_ROOT + "meta/declaration/ModuleAndPackage.ceylon");
        var expectedParents = Map.of("Identifiable", List.of(), "Declaration", List.of(),
                "AnnotatedDeclaration", List.of(DECL + "Declaration", "ceylon.language.Annotated"),
                "Module", List.of("ceylon.language.Identifiable", DECL + "AnnotatedDeclaration"),
                "Package", List.of("ceylon.language.Identifiable", DECL + "AnnotatedDeclaration"),
                "Import", List.of("ceylon.language.Identifiable", "ceylon.language.Annotated"));
        for (var entry : new TreeMap<>(scope).entrySet()) {
            var name = entry.getKey();
            var model = (ClassOrInterface) checked(graph, entry.getValue(), name);
            var actualParents = model.getSatisfiedTypes().stream()
                    .map(parent -> CheckedRuntimeAllocation.canonicalBinary(parent.getDeclaration())).toList();
            if (!expectedParents.get(name).equals(actualParents))
                throw new IllegalStateException("Wrong checked declaration parents: " + model.getQualifiedNameString() + ": " + actualParents);
            var binary = CheckedRuntimeAllocation.canonicalBinary(model);
            var path = binary.replace('.', '/') + ".java";
            allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.CONTAINERS, binary, path);
            allocation.contribution(graph.root(model).syntax(), new Slot(binary, "<type>", "L" + binary.replace('.', '/') + ";"), "checked-owner");
            var text = new StringBuilder("package " + binary.substring(0, binary.lastIndexOf('.')) + ";\n")
                    .append("@org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)\n")
                    .append(CheckedEmissionRuntimeProduct.checkedTypeMetadata(model))
                    .append("public interface ").append(name);
            if (!actualParents.isEmpty()) text.append(" extends ").append(String.join(", ", actualParents));
            text.append(" {\n    org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor $TypeDescriptor$ = ")
                    .append("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor.klass(").append(name).append(".class);\n");
            for (var member : model.getMembers()) {
                var sites = graph.sites(member).stream().filter(CheckedDeclarationGraph.Site::executable).toList();
                if (sites.isEmpty()) continue;
                var signature = memberSignature(name, member.getName());
                if (signature == null) continue;
                if (!member.isShared() || !name.equals("Identifiable") && !member.isFormal())
                    throw new IllegalStateException("Incorrect checked declaration visibility " + member.getQualifiedNameString());
                var definition = sites.getFirst();
                verifySignature(member, signature.descriptor());
                if (name.equals("Identifiable")) verifyIdentityDefault(definition);
                var slot = allocation.contribution(sites.getFirst().syntax(), new Slot(binary, signature.name(), signature.descriptor()),
                        name.equals("Identifiable") ? "checked-default" : "checked-formal");
                text.append("    ").append(signature.java()).append(' ').append(slot.member()).append(signature.parameters()).append(";\n");
                if (name.equals("Identifiable")) {
                    boolean equality = slot.member().equals("equals");
                    var carrier = "Lceylon/language/Identifiable;";
                    var companion = allocation.contribution(definition.syntax(), new Slot(binary, "$" + member.getName() + "$default",
                            "(" + carrier + (equality ? "Ljava/lang/Object;)Z" : ")J")), "derived-identity-default");
                    text.append(equality ? "    static boolean " : "    static long ").append(companion.member())
                            .append(equality ? "(Identifiable receiver, java.lang.Object that) { return receiver == that; }\n"
                                    : "(Identifiable receiver) { return java.lang.System.identityHashCode(receiver); }\n");
                }
            }
            sources.put(path, text.append("}\n").toString());
        }
        var anchor = checked(graph, MODULES_HEADER, "modules");
        var moduleOwner = MODULES_OWNER.replace('/', '.');
        allocation.claimContributionOwner(anchor, CheckedRuntimeAllocation.Writer.CONTAINERS, moduleOwner, MODULES_OWNER + ".java");
        var site = graph.root(anchor);
        if (!anchor.isNativeHeader() || !graph.unit(MODULES_HEADER).javaCounterparts().equals(List.of(MODULES)))
            throw new IllegalStateException("Unexpected checked native modules counterpart");
        allocation.contribution(site.syntax(), new Slot(moduleOwner, "get_", "()L" + MODULES_OWNER + ";"), "native-counterpart");
        var nativeMembers = ((org.eclipse.ceylon.model.typechecker.model.Value) anchor).getTypeDeclaration();
        for (var member : List.of("list", "find", "default")) {
            var definition = nativeMembers.getDirectMember(member, null, false);
            if (definition == null || !definition.isShared() || !definition.isNative())
                throw new IllegalStateException("Missing checked native modules member " + member);
            var nativeSite = graph.sites(definition).stream().findFirst().orElseThrow();
            var slot = switch (member) {
                case "list" -> new Slot(moduleOwner, "getList", "()" + SEQUENCE);
                case "find" -> new Slot(moduleOwner, "find", "(" + TEXT.repeat(2) + ")" + MODULE_REF);
                default -> new Slot(moduleOwner, "getDefault", "()" + MODULE_REF);
            };
            verifySignature(definition, slot.descriptor());
            allocation.contribution(nativeSite.syntax(), slot, "native-contract");
        }
        sources.put(MODULES_OWNER + ".java", new String(modules, StandardCharsets.UTF_8));
        allocation.publish(CheckedRuntimeAllocation.Writer.CONTAINERS, sources, generated);
        var product = new DeclarationContainersProduct(allocation, first);
        var bound = product.contributions.stream().map(CheckedRuntimeAllocation.Contribution::site)
                .filter(siteWithBranch -> siteWithBranch.branch() != null)
                .map(siteWithBranch -> new Omission(siteWithBranch.unit().sourceName(), siteWithBranch.branch()))
                .collect(java.util.stream.Collectors.toSet());
        for (var path : new java.util.TreeSet<>(scope.values())) {
            for (var branch : graph.unit(path).declarations()) {
                var selected = new Omission(path, branch);
                if (!bound.contains(selected)) product.omitted.add(selected);
            }
        }
        return product;
    }

    private static void verifySignature(Declaration member, String expected) {
        var unit = member.getUnit();
        var type = ((TypedDeclaration) member).getType();
        var parameters = member instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                ? method.getFirstParameterList().getParameters().stream().map(p -> descriptor(p.getType(), unit)).toList()
                : List.<String>of();
        var result = member.getQualifiedNameString().equals("ceylon.language::Identifiable.hash")
                && type.isExactly(unit.getIntegerType()) ? "I" : descriptor(type, unit);
        var actual = "(" + String.join("", parameters) + ")" + result;
        if (!expected.equals(actual)) throw new IllegalStateException("Incorrect checked slot " + member.getQualifiedNameString() + ": " + actual);
    }

    private static String descriptor(org.eclipse.ceylon.model.typechecker.model.Type type, Unit unit) {
        if (type.isExactly(unit.getStringType())) return TEXT;
        if (type.isExactly(unit.getBooleanType())) return "Z";
        if (type.isExactly(unit.getObjectType())) return "Ljava/lang/Object;";
        if (unit.isOptionalType(type)) type = unit.getDefiniteType(type);
        if (unit.isSequentialType(type)) return SEQUENCE;
        return "L" + CheckedRuntimeAllocation.canonicalBinary(type.getDeclaration()).replace('.', '/') + ";";
    }

    private static void verifyIdentityDefault(CheckedDeclarationGraph.Site site) {
        var declaration = site.declaration();
        var unit = declaration.getUnit();
        boolean valid;
        if (site.syntax() instanceof Tree.MethodDeclaration method) {
            var original = method.getSpecifierExpression().getExpression().getTerm();
            valid = original instanceof Tree.IfExpression choose
                    && choose.getIfClause().getConditionList().getConditions().size() == 1
                    && choose.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.IsCondition test
                    && test.getType().getTypeModel().getDeclaration() == declaration.getContainer()
                    && choose.getIfClause().getExpression().getTerm() instanceof Tree.IdenticalOp same
                    && same.getLeftTerm() instanceof Tree.This
                    && same.getRightTerm() instanceof Tree.BaseMemberExpression narrowed
                    && narrowed.getDeclaration() == ((Tree.Variable) test.getVariable()).getDeclarationModel()
                    && choose.getElseClause().getExpression().getTerm() instanceof Tree.BaseMemberExpression fallback
                    && fallback.getDeclaration() == unit.getFalseValueDeclaration();
        } else {
            var attribute = (Tree.AttributeDeclaration) site.syntax();
            var original = attribute.getSpecifierOrInitializerExpression().getExpression().getTerm();
            valid = original instanceof Tree.InvocationExpression invoke
                    && invoke.getPrimary() instanceof Tree.BaseMemberExpression target
                    && (target.getDeclaration() == VerifiedJvmLeaves.Leaf.IDENTITY_HASH.declaration(unit)
                        || org.eclipse.ceylon.model.typechecker.model.ModelUtil.getNativeHeader(target.getDeclaration())
                            == VerifiedJvmLeaves.Leaf.IDENTITY_HASH.declaration(unit))
                    && CheckedArguments.singleListed(invoke) != null
                    && CheckedArguments.singleListed(invoke).getTerm() instanceof Tree.This;
        }
        if (!valid) throw new IllegalStateException("Unexpected checked identity default at " + site.location());
    }

    private record Signature(String name, String descriptor, String java, String parameters) {}
    private static Signature memberSignature(String owner, String name) {
        return switch (owner + "." + name) {
            case "Declaration.name", "Import.name" -> new Signature("getName", "()" + TEXT, "java.lang.String", "()");
            case "Declaration.qualifiedName" -> new Signature("getQualifiedName", "()" + TEXT, "java.lang.String", "()");
            case "Module.version", "Import.version" -> new Signature("getVersion", "()" + TEXT, "java.lang.String", "()");
            case "Module.members" -> new Signature("getMembers", "()" + SEQUENCE, "ceylon.language.Sequential<? extends Package>", "()");
            case "Module.dependencies" -> new Signature("getDependencies", "()" + SEQUENCE, "ceylon.language.Sequential<? extends Import>", "()");
            case "Module.findPackage", "Module.findImportedPackage" -> new Signature(name, "(" + TEXT + ")" + PACKAGE_REF,
                    "Package", "(java.lang.String name)");
            case "Package.container", "Import.container" -> new Signature("getContainer", "()" + MODULE_REF, "Module", "()");
            case "Package.shared", "Import.shared" -> new Signature("getShared", "()Z", "boolean", "()");
            case "Import.optional" -> new Signature("getOptional", "()Z", "boolean", "()");
            case "Identifiable.equals" -> new Signature("equals", "(Ljava/lang/Object;)Z", "boolean", "(java.lang.Object that)");
            case "Identifiable.hash" -> new Signature("hashCode", "()I", "int", "()");
            default -> null;
        };
    }

    private static Declaration checked(CheckedDeclarationGraph graph, String source, String name) {
        var pkg = graph.unit(source).unit().compilationUnit().getUnit().getPackage();
        var model = pkg.getDirectMember(name, null, false);
        if (model == null || !graph.root(model).unit().sourceName().equals(source))
            throw new IllegalStateException("Missing checked declaration " + source + ": " + name);
        return model;
    }

    void stage(Path root, Path rawRoot, List<Path> javaFiles, Map<String, byte[]> raw, Map<String, String> provenance, Map<String, String> checkedDigests) throws IOException {
        for (var wrapper : WRAPPERS) {
            var path = rawRoot.resolve(wrapper.javaPath());
            var inputs = raw.get(wrapper.source());
            write(path, inputs);
            var source = projectWrapper(path, inputs, wrapper);
            javaFiles.add(write(root.resolve(wrapper.javaPath()), source.getBytes(StandardCharsets.UTF_8)));
        }
        javaFiles.add(write(root.resolve(META + "ModelError.java"), raw.get(MODEL_ERROR)));
        provenance.putAll(nativePins());
        provenance.put(MODULES, MODULES_SHA);
        provenance.put(UTIL, UTIL_SHA);
        var checkedPaths = new java.util.TreeSet<String>();
        for (var contribution : contributions) checkedPaths.add(contribution.site().unit().sourceName());
        for (var source : checkedPaths) {
            var digest = java.util.Objects.requireNonNull(checkedDigests.get(source), source);
            sourceDigests.put(source, digest);
            provenance.put(source, digest);
        }
    }

    private String projectWrapper(Path raw, byte[] bytes, Native input) throws IOException {
        var header = new String(bytes, StandardCharsets.UTF_8);
        var lines = header.lines().toList();
        return IsolatedJavac.parse(List.of(raw), (unit, positions) -> {
            var owner = unit.getTypeDecls().stream().filter(ClassTree.class::isInstance).map(ClassTree.class::cast)
                    .filter(type -> type.getSimpleName().contentEquals(input.name())).findFirst().orElseThrow();
            for (var declaration : owner.getMembers()) {
                long from = unit.getLineMap().getLineNumber(positions.getStartPosition(unit, declaration));
                long to = unit.getLineMap().getLineNumber(positions.getEndPosition(unit, declaration) - 1);
                var matches = input.spans().stream().skip(1).filter(s -> from <= s.last() && to >= s.first()).toList();
                if (matches.isEmpty()) continue;
                var range = matches.getFirst();
                if (matches.size() != 1 || from < range.first() || to > range.last())
                    throw new IllegalStateException("Pinned native declaration crosses projection span " + input.source() + ":" + from);
                var member = declaration instanceof MethodTree method ? method.getName() + "("
                        + String.join(",", method.getParameters().stream().map(p -> p.getType().toString()).toList()) + ")"
                        : ((VariableTree) declaration).getName().toString();
                var source = new Span((int) from, (int) to, range.adaptation());
                nativeRows.add(String.join("\t", input.source(), input.sha(), member, source.range(),
                        NativeNumbers.digest(source.read(lines).getBytes(StandardCharsets.UTF_8)), source.adaptation()));
            }
            var selected = new StringBuilder(header.substring(0, header.indexOf("package ")))
                    .append("package ").append(unit.getPackageName()).append(";\n");
            var imports = new ArrayList<>(input.imports());
            imports.addAll(List.of("org.eclipse.ceylon.compiler.java.runtime.metamodel.AnnotationBearing",
                    "org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel",
                    "org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType",
                    "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor"));
            if (input.name().equals("ModuleImpl"))
                imports.add("org.eclipse.ceylon.compiler.java.language.ObjectArrayIterable");
            for (var name : imports) {
                if (unit.getImports().stream().noneMatch(value -> value.getQualifiedIdentifier().toString().equals(name)))
                    throw new IllegalStateException("Missing pinned native import " + name);
                selected.append("import ").append(name).append(";\n");
            }
            for (var span : input.spans()) selected.append(span.read(lines));
            return selected.append("}\n").toString()
                    .replace("declaration.isJava()", "Metamodel.isBootModule(declaration)")
                    .replace("public Sequential<? extends Package> getMembers()", "public synchronized Sequential<? extends Package> getMembers()")
                    .replace("public Sequential<? extends Import> getDependencies()", "public synchronized Sequential<? extends Import> getDependencies()");
        }).getFirst();
    }

    static byte[] extendUtil(byte[] base, Function<String, InputStream> resources) throws IOException {
        var name = "model-support/upstream/Util.declaration-containers.txt";
        try (var input = resources.apply(name)) {
            if (input == null) throw new IOException("Missing pinned Util members");
            var bytes = input.readAllBytes();
            requireDigest(bytes, UTIL_EXCERPT_SHA, name);
            var source = new String(LanguageLibraryBuilder.appendUtilMember(base, bytes), StandardCharsets.UTF_8)
                    .replace("public final class Util", """
                            import ceylon.language.Sequential;
                            import ceylon.language.Tuple;
                            import ceylon.language.empty_;
                            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                            public final class Util""");
            return source.getBytes(StandardCharsets.UTF_8);
        }
    }

    static byte[] extendGraph(byte[] base) {
        var source = new String(base, StandardCharsets.UTF_8);
        source = replace(source, "import org.eclipse.ceylon.common.Backend;", """
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ModuleImpl;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.PackageImpl;
                import org.eclipse.ceylon.common.Backend;""");
        source = replace(source, "Map<Class<?>, BinaryDescriptorReader.Holder> descriptorMirrors) implements", """
                Map<Class<?>, BinaryDescriptorReader.Holder> descriptorMirrors,
                    Module boot, List<Module> installed, Map<Module, ModuleImpl> modules,
                    Map<Package, PackageImpl> packages) implements""");
        source = replace(source, "        @Override public Module findModuleForClass", """
                        synchronized ModuleImpl moduleWrapper(Module member) {
                            if (member != module && member != boot)
                                throw new IllegalArgumentException("Module is outside the registered graph");
                            return modules.computeIfAbsent(member, ModuleImpl::new);
                        }

                        synchronized PackageImpl packageWrapper(Package member) {
                            var owner = member.getModule();
                            if ((owner != module && owner != boot) || owner.getDirectPackage(member.getNameAsString()) != member)
                                throw new IllegalArgumentException("Package is outside the registered graph");
                            return packages.computeIfAbsent(member, PackageImpl::new);
                        }

                        @Override public Module findModuleForClass""");
        source = replace(source, "        base.setLanguageModule(language);", """
                        base.setLanguageModule(language);
                        var exports = new java.util.HashSet<String>();
                        for (var exported : provider.getDescriptor().exports()) {
                            if (!exported.isQualified()) exports.add(exported.source());
                        }
                        for (var nameInProvider : new java.util.TreeSet<>(provider.getDescriptor().packages())) {
                            var pkg = new Package();
                            pkg.setName(segments(nameInProvider));
                            pkg.setModule(base);
                            pkg.setShared(exports.contains(nameInProvider));
                            base.getPackages().add(pkg);
                        }""");
        source = replace(source, "Collections.unmodifiableMap(descriptorOwners), Collections.unmodifiableMap(mirrors));", """
                Collections.unmodifiableMap(descriptorOwners), Collections.unmodifiableMap(mirrors),
                                base, List.of(language, base), new IdentityHashMap<>(), new IdentityHashMap<>());""");
        source = replace(source, "    private static void bind(", """
                    private static Graph requiredGraph() {
                        var installed = graph;
                        if (installed == null) throw new IllegalStateException("Language model is not registered");
                        return installed;
                    }

                    public static List<Module> installedModules() { return requiredGraph().installed(); }
                    public static ModuleImpl moduleWrapper(Module model) { return requiredGraph().moduleWrapper(model); }
                    public static PackageImpl packageWrapper(Package model) { return requiredGraph().packageWrapper(model); }
                    public static boolean isBootModule(Module model) { return requiredGraph().boot() == model; }
                    public static java.lang.Class<?> getDescriptorClass(Object model) { return requiredGraph().descriptorClasses().get(model); }

                    private static void bind(""");
        return source.getBytes(StandardCharsets.UTF_8);
    }

    static String extendMetamodel(String base, ClassTree owner, com.sun.source.tree.CompilationUnitTree unit,
            com.sun.source.util.SourcePositions positions, List<String> lines) {
        var methods = new StringBuilder();
        methods.append(select(owner, unit, positions, lines, "getJavaAnnotationClass", List.of("Class<? extends Annotation>"),
                1195, 1212));
        methods.append(select(owner, unit, positions, lines, "newModelError", List.of("String", "Throwable"), 1943, 1948));
        methods.append(select(owner, unit, positions, lines, "isAnnotated",
                List.of("TypeDescriptor", "AnnotationBearing"), 2012, 2043));
        var moduleList = select(owner, unit, positions, lines, "getModuleList", List.of(), 1288, 1304);
        var listBody = new Span(1293, 1300, "").read(lines)
                .replace("getOrCreateMetamodel(null, module, null, true)", "module.isAvailable() ? getOrCreateMetamodel(module) : null");
        if (!moduleList.contains("return iterable.take(i).sequence();")) throw new IllegalStateException("Unexpected original modules snapshot");
        var originalFind = select(owner, unit, positions, lines, "findLoadedModule", List.of("String", "String"), 1309, 1320);
        var originalDefault = select(owner, unit, positions, lines, "getDefaultModule", List.of(), 1325, 1329);
        for (var method : List.of(originalFind, originalDefault))
            if (!method.contains("getOrCreateMetamodel(null, module, null, true) : null"))
                throw new IllegalStateException("Unexpected original optional module lookup");

        base = replace(base, "import java.util.Map;", """
                import java.util.Map;
                import java.lang.annotation.Annotation;
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.language.ObjectArrayIterable;
                import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ModuleImpl;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.PackageImpl;
                import org.eclipse.ceylon.model.typechecker.model.Module;
                import org.eclipse.ceylon.model.typechecker.model.Package;
                import ceylon.language.Sequential;""");
        return base.stripTrailing().substring(0, base.stripTrailing().lastIndexOf('}')) + methods + """
                    public static ModuleImpl getOrCreateMetamodel(Module model) {
                        return RegisteredLanguageModel.moduleWrapper(model);
                    }

                    public static PackageImpl getOrCreateMetamodel(Package model) {
                        return RegisteredLanguageModel.packageWrapper(model);
                    }

                    public static boolean isBootModule(Module model) {
                        return RegisteredLanguageModel.isBootModule(model);
                    }

                    public static Class<?> getJavaClass(Object model) {
                        return RegisteredLanguageModel.getDescriptorClass(model);
                    }

                    public static <T> Sequential<T> snapshot(TypeDescriptor element, T[] values, int count) {
                        T[] populated = count == values.length ? values : java.util.Arrays.copyOf(values, count);
                        ceylon.language.List<T> list = (ceylon.language.List<T>) Util.sequentialWrapper(element, populated);
                        return ceylon.language.Iterable.$sequence$default(element, list::iterator);
                    }

                    public static Sequential<? extends ceylon.language.meta.declaration.Module> getModuleList() {
                        var view = RegisteredLanguageModel.installedModules().toArray(Module[]::new);
                """ + listBody + """
                        return new ObjectArrayIterable<ceylon.language.meta.declaration.Module>(
                                ceylon.language.meta.declaration.Module.$TypeDescriptor$, array).take(i).sequence();
                    }

                    public static ceylon.language.meta.declaration.Module findLoadedModule(String name, String version) {
                        for (var module : RegisteredLanguageModel.installedModules()) {
                            if (module.isAvailable() && module.getNameAsString().equals(name)
                                    && Util.eq(module.getVersion(), version)) return getOrCreateMetamodel(module);
                        }
                        return null;
                    }

                    public static ceylon.language.meta.declaration.Module getDefaultModule() {
                        for (var module : RegisteredLanguageModel.installedModules()) {
                            if (module.isAvailable() && module.isDefaultModule()) return getOrCreateMetamodel(module);
                        }
                        return null;
                    }
                }
                """;
    }

    static String select(ClassTree owner, com.sun.source.tree.CompilationUnitTree unit,
            com.sun.source.util.SourcePositions positions, List<String> lines, String name, List<String> parameters,
            int first, int last) {
        var matching = owner.getMembers().stream().filter(MethodTree.class::isInstance).map(MethodTree.class::cast)
                .filter(method -> method.getName().contentEquals(name)
                        && method.getParameters().stream().map(p -> p.getType().toString()).toList().equals(parameters)).toList();
        if (matching.size() != 1) throw new IllegalStateException("Expected one pinned Metamodel method " + name);
        var found = matching.getFirst();
        var map = unit.getLineMap();
        var actualFirst = map.getLineNumber(positions.getStartPosition(unit, found));
        var actualLast = map.getLineNumber(positions.getEndPosition(unit, found) - 1);
        if (actualFirst != first || actualLast != last)
            throw new IllegalStateException("Pinned Metamodel method span " + name + " at " + actualFirst + "-" + actualLast);
        return new Span(first, last, "original").read(lines);
    }

    private static String replace(String source, String original, String update) {
        if (source.indexOf(original) < 0 || source.indexOf(original) != source.lastIndexOf(original))
            throw new IllegalStateException("Unexpected declaration projection near " + original);
        return source.replace(original, update);
    }

    void record(Path classes) throws IOException {
        var out = new StringBuilder("kind\tsource\tsource_sha256\tline_or_span\tchecked_declaration\tjvm_owner\tjvm_member\tshape_or_adaptation\n");
        for (var binding : contributions) {
            var source = binding.site().unit().sourceName();
            var slot = binding.slot();
            if (!slot.member().equals("<type>")) requireMethod(classes, slot);
            var edges = binding.signature().stream().map(edge -> edge.kind() + "="
                    + (edge.target() == null ? "" : edge.target().getQualifiedNameString())
                    + (edge.type() == null ? "" : ":" + edge.type().asQualifiedString())).toList();
            out.append(String.join("\t", binding.role(), source, sourceDigests.get(source),
                    Integer.toString(binding.site().branch() == null ? binding.syntax().getToken().getLine() : binding.site().branch().line()),
                    binding.declaration().getQualifiedNameString(),
                    slot.owner(), slot.member(), slot.descriptor() + " " + String.join(",", edges))).append('\n');
        }
        for (var omission : omitted) {
            var source = omission.source();
            var branch = omission.branch();
            out.append(String.join("\t", "omitted", source, sourceDigests.get(source),
                    Integer.toString(branch.line()), branch.name(), "", "", branch.syntax())).append('\n');
        }
        for (var row : nativeRows) out.append("native-span\t").append(row).append('\n');
        var nativeRoot = META + "decl/";
        recordRefinements(out, classes, nativeRoot + "ModuleImpl", "Module", List.of(
                "getVersion", "getMembers", "getDependencies", "findPackage", "findImportedPackage"));
        recordRefinements(out, classes, nativeRoot + "PackageImpl", "Package", List.of("getContainer", "getShared"));
        recordRefinements(out, classes, nativeRoot + "ImportImpl", "Import", List.of(
                "getName", "getVersion", "getContainer", "getShared", "getOptional"));
        for (var name : List.of("ModuleImpl", "PackageImpl", "ImportImpl")) {
            if (!name.equals("ImportImpl"))
                recordRefinements(out, classes, nativeRoot + name, "Declaration", List.of("getName", "getQualifiedName"));
            recordRefinement(out, classes, nativeRoot + name, "ceylon.language.Identifiable", "equals", "(Ljava/lang/Object;)Z");
            recordRefinement(out, classes, nativeRoot + name, "ceylon.language.Identifiable", "hashCode", "()I");
            recordRefinement(out, classes, nativeRoot + name, "ceylon.language.Annotated", "annotated", "(" + TD + ")Z");
            requireMethod(classes, new Slot((nativeRoot + name).replace('/', '.'), "$getType$", "()" + TD));
        }
        requireMethod(classes, new Slot(MODULES_OWNER.replace('/', '.'), "$getType$", "()" + TD));
        for (var entry : nativePins().entrySet())
            out.append(String.join("\t", "native-input", entry.getKey(), entry.getValue())).append('\n');
        out.append("native-input\t").append(MODULES).append('\t').append(MODULES_SHA).append('\n');
        out.append("util-members\t").append(UTIL).append('\t').append(UTIL_SHA)
                .append("\t1059-1067,1589-1595\t").append(UTIL_EXCERPT_SHA).append('\n');
        for (var source : List.of("ceylon/language/Identifiable", "ceylon/language/meta/declaration/Declaration",
                "ceylon/language/meta/declaration/AnnotatedDeclaration", "ceylon/language/meta/declaration/Module",
                "ceylon/language/meta/declaration/Package", "ceylon/language/meta/declaration/Import",
                META + "Metamodel", META + "decl/ModuleImpl", META + "decl/PackageImpl",
                META + "decl/ImportImpl", META + "ModelError", MODULES_OWNER, RUNTIME + "model/TypeDescriptor$Generic",
                "org/eclipse/ceylon/fenix/runtime/model/RegisteredLanguageModel",
                "org/eclipse/ceylon/fenix/runtime/model/RegisteredLanguageModel$Graph", "org/eclipse/ceylon/compiler/java/Util",
                "ceylon/language/Array")) {
            var file = classes.resolve(source + ".class");
            if (!ClassFile.of().parse(file).thisClass().asInternalName().equals(source))
                throw new IOException("Incorrect declaration container owner " + source);
            out.append(String.join("\t", "class", source + ".class", NativeNumbers.digest(Files.readAllBytes(file)))).append('\n');
        }
        checkCall(classes, MODULES_OWNER, "getList", "()" + SEQUENCE, META + "Metamodel", "getModuleList", "()" + SEQUENCE);
        checkCall(classes, MODULES_OWNER, "find", "(" + TEXT.repeat(2) + ")" + MODULE_REF,
                META + "Metamodel", "findLoadedModule", "(" + TEXT.repeat(2) + ")" + MODULE_REF);
        checkCall(classes, MODULES_OWNER, "getDefault", "()" + MODULE_REF, META + "Metamodel", "getDefaultModule", "()" + MODULE_REF);
        for (var member : List.of("ModuleImpl", "PackageImpl", "ImportImpl")) {
            var owner = META + "decl/" + member;
            checkCall(classes, owner, "annotated", "(" + TD + ")Z", META + "Metamodel", "isAnnotated",
                    "(" + TD + "L" + META + "AnnotationBearing;)Z");
        }
        checkCall(classes, META + "decl/ModuleImpl", "getMembers", "()" + SEQUENCE,
                "org/eclipse/ceylon/compiler/java/Util", "sequentialWrapper", "(" + TD + "[Ljava/lang/Object;)" + SEQUENCE);
        var wrapper = "org/eclipse/ceylon/compiler/java/language/ObjectArrayIterable";
        var constructor = "(" + TD + "[Ljava/lang/Object;)V";
        for (var reader : List.of(new Slot(META + "decl/ModuleImpl", "getDependencies", "()" + SEQUENCE),
                new Slot(META + "Metamodel", "getModuleList", "()" + SEQUENCE))) {
            checkCall(classes, reader.owner(), reader.member(), reader.descriptor(), wrapper, "<init>", constructor, Opcode.INVOKESPECIAL);
            checkCall(classes, reader.owner(), reader.member(), reader.descriptor(), wrapper, "sequence", "()" + SEQUENCE, Opcode.INVOKEVIRTUAL);
        }
        checkCall(classes, META + "Metamodel", "getModuleList", "()" + SEQUENCE,
                wrapper, "take", "(J)L" + wrapper + ";", Opcode.INVOKEVIRTUAL);
        checkCall(classes, META + "Metamodel", "snapshot", "(" + TD + "[Ljava/lang/Object;I)" + SEQUENCE,
                "ceylon/language/Iterable", "$sequence$default", "(" + TD + "Lceylon/language/Iterable;)" + SEQUENCE);
        Files.writeString(classes.resolve(RECORD), out);
    }

    private void recordRefinements(StringBuilder out, Path classes, String provider, String owner, List<String> names)
            throws IOException {
        for (var name : names) {
            var slot = contributions.stream().map(CheckedRuntimeAllocation.Contribution::slot)
                    .filter(candidate -> candidate.owner().equals(DECL + owner) && candidate.member().equals(name))
                    .findFirst().orElseThrow();
            recordRefinement(out, classes, provider, slot.owner(), name, slot.descriptor());
        }
    }

    private static void recordRefinement(StringBuilder out, Path classes, String provider, String owner, String member,
            String descriptor) throws IOException {
        var target = provider.replace('/', '.');
        requireMethod(classes, new Slot(target, member, descriptor));
        out.append(String.join("\t", "native-refinement", owner, target, member, descriptor)).append('\n');
    }

    private static void requireMethod(Path classes, Slot slot) throws IOException {
        var type = ClassFile.of().parse(classes.resolve(slot.owner().replace('.', '/') + ".class"));
        if (type.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                && method.methodType().equalsString(slot.descriptor())))
            throw new IOException("Missing checked declaration-container slot " + slot);
    }

    private static void checkCall(Path classes, String owner, String name, String descriptor,
            String target, String member, String signature) throws IOException {
        checkCall(classes, owner, name, descriptor, target, member, signature, Opcode.INVOKESTATIC);
    }

    private static void checkCall(Path classes, String owner, String name, String descriptor,
            String target, String member, String signature, Opcode opcode) throws IOException {
        var type = ClassFile.of().parse(classes.resolve(owner + ".class"));
        if (type.methods().stream().filter(method -> method.methodName().equalsString(name)
                && method.methodType().equalsString(descriptor)).flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream()).filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .noneMatch(call -> call.opcode() == opcode && call.owner().asInternalName().equals(target)
                        && call.name().equalsString(member) && call.type().equalsString(signature)))
            throw new IOException("Missing original declaration-container call " + owner + "." + name);
    }

    private static Path write(Path path, byte[] bytes) throws IOException {
        Files.createDirectories(path.getParent());
        return Files.write(path, bytes);
    }

    private static void requireDigest(byte[] bytes, String digest, String source) throws IOException {
        if (!NativeNumbers.digest(bytes).equals(digest)) throw new IOException("Pinned language source mismatch: " + source);
    }
}
