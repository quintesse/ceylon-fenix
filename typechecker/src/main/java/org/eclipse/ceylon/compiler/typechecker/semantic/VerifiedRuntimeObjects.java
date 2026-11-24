package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.compiler.typechecker.util.NativeUtil;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Request;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** One native object assembled from checked header and JVM declarations. */
public record VerifiedRuntimeObjects(CheckedUnit unit, Tree.ObjectDefinition header, Tree.ObjectDefinition implementation,
        List<Tree.AttributeDeclaration> properties, Map<Declaration, PlatformJavaMembers.Member> platform) {
    public VerifiedRuntimeObjects {
        properties = List.copyOf(properties);
        platform = Collections.unmodifiableMap(new IdentityHashMap<>(platform));
    }

    public enum Source {
        RUNTIME("runtime", 6441, "7919b732232ef16a5a6888c9f50b3806add6ee92aeede2ee0694b41f2d0e30ef",
                List.of("type", "name", "version", "integerSize", "integerAddressableSize", "minIntegerValue",
                        "maxIntegerValue", "maxArraySize", "maxFloatValue", "minFloatValue", "epsilon", "maxExactIntegralFloat", "string")),
        SYSTEM("system", 3270, "da40ad49b4ee99cf3d8bf97125d9f290cfadc5f466d9eb842d1fc6f27b1faf3a",
                List.of("milliseconds", "nanoseconds", "timezoneOffset", "locale", "characterEncoding", "string"));

        private final String name;
        final int bytes;
        private final String sha256;
        private final List<String> properties;

        Source(String name, int bytes, String sha256, List<String> properties) {
            this.name = name;
            this.bytes = bytes;
            this.sha256 = sha256;
            this.properties = properties;
        }

        public String declaration() { return name; }
        public String owner() { return "ceylon.language." + name + "_"; }
        public String path() { return LanguageBootstrap.ROOT + "ceylon/language/" + name + ".ceylon"; }
        public String upstream() { return "language/src/ceylon/language/" + name + ".ceylon"; }
        public String digest() { return sha256; }
        public List<String> properties() { return properties; }
    }

    private static final List<Request> RUNTIME = List.of(
            staticMember("java.lang.System", "getProperty", "(Ljava/lang/String;)Ljava/lang/String;"),
            staticMember("java.lang.Long", "MIN_VALUE", "J"),
            staticMember("java.lang.Long", "MAX_VALUE", "J"),
            staticMember("java.lang.Integer", "MAX_VALUE", "I"),
            staticMember("java.lang.Double", "MAX_VALUE", "D"),
            staticMember("java.lang.Double", "MIN_VALUE", "D"),
            staticMember("java.lang.Math", "ulp", "(D)D"));
    private static final List<Request> SYSTEM = List.of(
            staticMember("java.lang.System", "currentTimeMillis", "()J"),
            staticMember("java.lang.System", "nanoTime", "()J"),
            new Request(new Key("java.util.TimeZone", "getDefault", "()Ljava/util/TimeZone;"), true, true),
            new Request(new Key("java.util.TimeZone", "getOffset", "(J)I"), false, false),
            new Request(new Key("java.util.Locale", "getDefault", "()Ljava/util/Locale;"), true, true),
            new Request(new Key("java.util.Locale", "toLanguageTag", "()Ljava/lang/String;"), false, false),
            staticMember("java.nio.charset.Charset", "defaultCharset", "()Ljava/nio/charset/Charset;"),
            new Request(new Key("java.nio.charset.Charset", "name", "()Ljava/lang/String;"), false, false));

    private static Request staticMember(String owner, String name, String descriptor) {
        return new Request(new Key(owner, name, descriptor), true, false);
    }

    private static final Map<String, Source> SOURCES = Arrays.stream(Source.values()).collect(
            java.util.stream.Collectors.toUnmodifiableMap(Source::path, source -> source));

    static Optional<Source> selection(String path) {
        return Optional.ofNullable(SOURCES.get(path));
    }

    static List<Request> requests() {
        return java.util.stream.Stream.concat(RUNTIME.stream(), SYSTEM.stream()).toList();
    }

    static List<VerifiedRuntimeObjects> verify(List<CheckedUnit> units, TrustedPlatformModel model,
            Map<Key, PlatformJavaMembers.Member> members, SemanticDiagnostics diagnostics) {
        var result = new ArrayList<VerifiedRuntimeObjects>();
        for (var source : Source.values()) {
            var unit = units.stream().filter(candidate -> candidate.sourceName().equals(source.path())).findFirst().orElseThrow();
            var root = unit.compilationUnit();
            var value = root.getUnit().getLanguageModuleDeclaration(source.name);
            var actual = ModelUtil.getNativeDeclaration(value, Backend.Java);
            var header = syntax(root, value);
            var implementation = syntax(root, actual);
            if (header == null || implementation == null || !value.isNativeHeader() || !value.isShared()
                    || !actual.getNativeBackends().equals(Backend.Java.asSet()) || ModelUtil.getNativeHeader(actual) != value) {
                root.addError("Expected a matching JVM native object for " + source.name);
                diagnostics.collect(List.of(unit));
                continue;
            }
            var properties = new ArrayList<Tree.AttributeDeclaration>();
            for (var statement : NativeUtil.mergeStatements(implementation.getClassBody(), header, Backend.Java)) {
                if (!(statement instanceof Tree.AttributeDeclaration property) || !property.getDeclarationModel().isShared()
                        || property.getDeclarationModel().isVariable() || property.getSpecifierOrInitializerExpression() == null) {
                    statement.addError("Expected an implemented immutable shared property in " + source.name);
                    continue;
                }
                var declaration = property.getDeclarationModel();
                if (declaration.isNativeImplementation()) {
                    var nativeHeader = ModelUtil.getNativeHeader(declaration);
                    if (!(nativeHeader instanceof Value field) || field.getContainer() != header.getAnonymousClass()
                            || !field.getType().isExactly(declaration.getType())
                            || !declaration.getNativeBackends().equals(Backend.Java.asSet()))
                        property.addError("Expected a matching JVM native property for " + declaration.getName());
                } else if (declaration.getContainer() != header.getAnonymousClass() || !declaration.isActual()) {
                    property.addError("Expected an original shared refinement for " + declaration.getName());
                }
                properties.add(property);
            }
            if (!properties.stream().map(property -> property.getDeclarationModel().getName()).toList().equals(source.properties))
                implementation.addError("Unexpected merged JVM property set for " + source.name);

            var selected = new IdentityHashMap<Declaration, PlatformJavaMembers.Member>();
            for (var request : source == Source.RUNTIME ? RUNTIME : SYSTEM) {
                var declaration = model.declaration(request.key());
                if (declaration == null) implementation.addError("Missing JVM platform member " + request.key());
                else selected.put(declaration, members.get(request.key()));
            }
            var used = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            var uses = new Visitor() {
                @Override public void visit(Tree.MemberOrTypeExpression member) {
                    var declaration = member.getDeclaration();
                    if (declaration != null && declaration.isJava() && !(member instanceof Tree.BaseTypeExpression)) {
                        if (selected.containsKey(declaration)) used.add(declaration);
                        else member.addError("Unexpected JVM platform member " + declaration.getName());
                    }
                    super.visit(member);
                }
            };
            properties.forEach(property -> property.getSpecifierOrInitializerExpression().visit(uses));
            if (!used.equals(selected.keySet())) implementation.addError("Unexpected JVM platform binding set for " + source.name);
            diagnostics.collect(List.of(unit));
            result.add(new VerifiedRuntimeObjects(unit, header, implementation, properties, selected));
        }
        return List.copyOf(result);
    }

    private static Tree.ObjectDefinition syntax(Tree.CompilationUnit root, Declaration declaration) {
        if (declaration == null) return null;
        return root.getDeclarations().stream().filter(Tree.ObjectDefinition.class::isInstance)
                .map(Tree.ObjectDefinition.class::cast).filter(object -> object.getDeclarationModel() == declaration)
                .findFirst().orElse(null);
    }
}
