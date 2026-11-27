package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.bind;
import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.unit;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.PlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedOperatingSystem;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;

/** Selected operatingSystem getters and their source-checked property read. */
final class OperatingSystemRuntimeProduct {
    static final String BINDINGS = "operating-system-bindings.tsv";
    static final String OWNER = "ceylon.language.operatingSystem_";
    static final String PROCESS_OWNER = "ceylon.language.process_";
    static final String PROPERTY = "$propertyValue$";
    static final String OMISSIONS = """
            Remaining process members	Only the checked JVM propertyValue body is projected. Process object initialization, streams, arguments and environment queries remain open.
            Other operatingSystem backends and metadata	The verified JVM object selects the shared getters and JVM version and newline. The JS actual and descriptive metadata are outside the selected projection.
            """;

    private static final String STRING = "Ljava/lang/String;";
    private static final String GETTER = "()" + STRING;
    private static final String PROPERTY_DESCRIPTOR = "(" + STRING + ")" + STRING;
    private static final String HOLDER_DESCRIPTOR = "()Lceylon/language/operatingSystem_;";
    private static final String STRING_SOURCE = "language/src/ceylon/language/String.ceylon";

    record Emission(Map<Branch, Binding> branches, Set<PlatformUse> platformUses, String bindings) {}

    private OperatingSystemRuntimeProduct() {}

    static Emission emit(VerifiedLanguageSourceSet.Result selection, String stringNative, Map<String, String> generated) {
        var source = unit(selection, VerifiedOperatingSystem.SOURCE);
        var processSource = unit(selection, VerifiedOperatingSystem.PROCESS);
        var body = VerifiedOperatingSystem.verify(source, processSource);
        var string = unit(selection, STRING_SOURCE);
        var bindings = new IdentityHashMap<Branch, Binding>();
        var ledger = new StringBuilder("source\tline\towner\tmember\tdescriptor\tselection\n");
        bind(bindings, source, body.object().declaration().getDeclarationModel(),
                new Binding(OWNER, "get_", HOLDER_DESCRIPTOR, "Selected JVM operatingSystem holder"));
        row(ledger, VerifiedOperatingSystem.SOURCE, "73", OWNER, "get_", HOLDER_DESCRIPTOR, "First-access canonical object");
        for (var getter : body.getters()) {
            var model = getter.declaration().getDeclarationModel();
            var name = SourceLibrarySymbols.getter(model.getName());
            var attribution = getter.header() == null ? "Checked shared operatingSystem getter" : "Checked JVM operatingSystem getter";
            bind(bindings, source, model, new Binding(OWNER, name, GETTER, attribution));
            row(ledger, VerifiedOperatingSystem.SOURCE, Integer.toString(getter.branch().line()), OWNER, name, GETTER, attribution);
        }
        var property = body.property();
        bind(bindings, processSource, property.declaration().getDeclarationModel(),
                new Binding(PROCESS_OWNER, PROPERTY, PROPERTY_DESCRIPTOR, "Selected JVM process property body"));
        row(ledger, VerifiedOperatingSystem.PROCESS, "180-182", PROCESS_OWNER, PROPERTY, PROPERTY_DESCRIPTOR,
                "Guard empty key and transport the nullable Java property without a null fence");
        bind(bindings, string, body.lowercased(), LanguageRuntime.STRING, "getLowercased", PROPERTY_DESCRIPTOR);
        bind(bindings, string, body.empty(), LanguageRuntime.STRING, "getEmpty", "(" + STRING + ")Z");
        row(ledger, stringNative, "162-167", LanguageRuntime.STRING, "getLowercased", PROPERTY_DESCRIPTOR,
                "Pinned raw String helper with dotted-I expansion and Locale.ROOT");
        row(ledger, stringNative, "294-298", LanguageRuntime.STRING, "getEmpty", "(" + STRING + ")Z", "Pinned raw String emptiness check");
        row(ledger, stringNative, "1195-1212", LanguageRuntime.STRING, body.contains().getName(), "(Ljava/lang/Object;)Z",
                "Existing native membership with boxed Ceylon String needles");
        platformRow(ledger, VerifiedOperatingSystem.SOURCE, body.lineSeparator().use());
        platformRow(ledger, VerifiedOperatingSystem.PROCESS, body.getProperty().use());

        generated.put(OWNER.replace('.', '/') + ".java", operatingSystem(body));
        var platform = body.getProperty().use().member().key();
        generated.put(PROCESS_OWNER.replace('.', '/') + ".java", """
                package ceylon.language;

                public final class process_ {
                    private process_() {}

                    public static java.lang.String $propertyValue$(java.lang.String name) {
                        return String.getEmpty(name) ? null : %s.%s(name);
                    }
                }
                """.formatted(platform.owner(), platform.name()));
        return new Emission(bindings, Set.of(body.lineSeparator().use(), body.getProperty().use()), ledger.toString());
    }

    private static String operatingSystem(VerifiedOperatingSystem.Body body) {
        var classifications = new StringBuilder();
        for (var arm : body.name().cases()) {
            String choice = arm.needles().stream().map(needle -> "normalized.contains(String.instance(" + quote(needle) + "))")
                    .collect(Collectors.joining(" || "));
            classifications.append("            if (").append(choice).append(") return ")
                    .append(quote(arm.classification())).append(";\n");
        }
        var platform = body.lineSeparator().use().member().key();
        return """
                package ceylon.language;

                public final class operatingSystem_ {
                    private operatingSystem_() {}

                    public static operatingSystem_ get_() { return $holder.$value; }

                    private static final class $holder {
                        private static final operatingSystem_ $value = new operatingSystem_();
                    }

                    public java.lang.String getName() {
                        var property = process_.$propertyValue$(%s);
                        if (property != null) {
                            var normalized = String.instance(String.getLowercased(property));
                %s        }
                        return %s;
                    }

                    public java.lang.String getVersion() {
                        var property = process_.$propertyValue$(%s);
                        return property == null ? %s : property;
                    }

                    public java.lang.String getNewline() { return %s.%s(); }

                %s
                %s
                    public java.lang.String getString() {
                        return %s + getName() + %s + getVersion() + %s;
                    }
                }
                """.formatted(quote(body.name().key()), classifications, quote(body.name().fallback()), quote(body.version().key()),
                quote(body.version().fallback()), platform.owner(), platform.name(),
                separator("getFileSeparator", body.fileSeparator()), separator("getPathSeparator", body.pathSeparator()),
                quote(body.rendering().get(0)), quote(body.rendering().get(1)), quote(body.rendering().get(2)));
    }

    private static String separator(String method, VerifiedOperatingSystem.Separator body) {
        return """
                    public java.lang.String %s() {
                        var result = process_.$propertyValue$(%s);
                        if (result == null) throw new AssertionError("Assertion failed" + getNewline() + %s);
                        return result;
                    }
                """.formatted(method, quote(body.key()), quote("\tviolated " + body.assertion()));
    }

    private static String quote(String value) { return JavaEmitter.quote(value); }

    private static void platformRow(StringBuilder ledger, String source, PlatformUse use) {
        var key = use.member().key();
        row(ledger, source, Integer.toString(use.line()), key.owner(), key.name(), key.descriptor(), use.classLocation());
    }

    private static void row(StringBuilder target, String... columns) {
        target.append(String.join("\t", columns)).append('\n');
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = Class.forName(OWNER, false, loader);
        var holder = Class.forName(OWNER + "$$holder", false, loader);
        var process = Class.forName(PROCESS_OWNER, false, loader);
        var text = loader.loadClass(LanguageRuntime.STRING);
        if (!Modifier.isFinal(owner.getModifiers()) || !Modifier.isPrivate(owner.getDeclaredConstructor().getModifiers())
                || holder.getEnclosingClass() != owner || holder.getDeclaredField("$value").getType() != owner)
            throw new IllegalStateException("Unexpected operatingSystem singleton projection");
        var lookup = MethodHandles.publicLookup();
        lookup.findStatic(owner, "get_", MethodType.methodType(owner));
        for (var name : java.util.List.of("getName", "getVersion", "getNewline", "getFileSeparator", "getPathSeparator", "getString"))
            lookup.findVirtual(owner, name, MethodType.methodType(String.class));
        lookup.findStatic(process, PROPERTY, MethodType.methodType(String.class, String.class));
        lookup.findStatic(text, "getLowercased", MethodType.methodType(String.class, String.class));
        lookup.findStatic(text, "getEmpty", MethodType.methodType(boolean.class, String.class));
    }
}
