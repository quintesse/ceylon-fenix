package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.model.loader.ModelLoader.DeclarationType;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.util.TypePrinter;

/** Compares loaded Ceylon declarations, independently of Java signatures and layouts. */
public final class ModelAbi {
    private ModelAbi() {}
    private static final TypePrinter TYPES = new TypePrinter(false, true, false, true, true, true, true, false);

    public record Inventory(SortedMap<String, String> properties, SortedMap<String, String> owners,
                            SortedMap<String, String> coverage, SortedMap<String, String> errors) {
        public boolean complete() { return errors.isEmpty(); }
    }
    public record Difference(String declaration, String property, String before, String after) {
        String line() { return declaration + "\t" + property + "\t" + escape(before) + "\t" + escape(after); }
    }

    public static final class Session implements AutoCloseable {
        final ClassFileModelInputs loader;
        final ClassFileMirrors mirrors;
        final Map<String, byte[]> classes;
        private final SortedMap<String, Declaration> declarations = new TreeMap<>();
        private final TreeMap<String, String> properties = new TreeMap<>(), owners = new TreeMap<>(),
                coverage = new TreeMap<>(), errors = new TreeMap<>();
        private final Set<Declaration> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        private String active;

        public Session(Path jar, List<Path> support) throws IOException {
            classes = new TreeMap<>();
            try (var archive = new JarFile(jar.toFile())) {
                for (var entry : archive.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                    try (var input = archive.getInputStream(entry)) {
                        String name = entry.getName().replace('/', '.').replaceFirst("\\.class$", "");
                        if (classes.put(name, input.readAllBytes()) != null) throw new IOException("Duplicate class: " + name);
                    }
                }
            }
            var dependencies = PreparedJavaDependencies.prepare(new JavaDependencyInputs(support), List.of());
            mirrors = new ClassFileMirrors(dependencies, classes);
            loader = new ClassFileModelInputs(dependencies, classes);
            loader.initializeBinaryLanguage("1.3.4-SNAPSHOT");
        }

        public Inventory inventory() {
            Boolean previous = TypeCache.setEnabled(false);
            try {
                for (var name : classes.keySet()) {
                    try {
                        var mirror = mirrors.find(name);
                        if (mirror.getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Ignore") != null) {
                            coverage.put(name, "ignored compiler/runtime helper"); continue;
                        }
                        if (mirror.isAnonymous() || mirror.isLocalClass()) {
                            coverage.put(name, "local implementation; visited through its model container if exposed"); continue;
                        }
                        if (name.endsWith(".$module_") || name.endsWith(".$package_")) {
                            coverage.put(name, "module/package descriptor"); continue;
                        }
                        var module = loader.findModuleForClassMirror(mirror);
                        var roots = new ArrayList<Declaration>();
                        for (var kind : DeclarationType.values()) {
                            var declaration = loader.convertToDeclaration(module, name, kind);
                            if (declaration instanceof UnknownType unknown) throw new IllegalStateException("Unresolved declaration: "
                                    + (unknown.getErrorReporter() == null ? name : unknown.getErrorReporter().getMessage()));
                            if (declaration != null && !roots.contains(declaration)) roots.add(declaration);
                        }
                        coverage.put(name, roots.isEmpty() ? "no exposed declaration" : "loaded");
                        for (var root : roots) declaration(root, identity(root), name);
                    } catch (RuntimeException | LinkageError failure) {
                        errors.put(name, active + ": " + message(failure));
                        if (Boolean.getBoolean("fenix.model.trace")) { System.err.println("MODEL " + name); failure.printStackTrace(); }
                    }
                }
                // Lazy containers store local declarations separately from their
                // ordinary members. Walk only declarations the real loader has
                // actually registered, in their original enclosing scopes.
                var inspected = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
                boolean more;
                do {
                    more = false;
                    for (var entry : loader.binaryModelDeclarations().entrySet()) for (var local : entry.getValue()) {
                        if (visited.contains(local) || !inspected.add(local)) continue;
                        more = true;
                        try {
                            declaration(local, identity(local), entry.getKey());
                            coverage.put(entry.getKey(), "loaded cached declaration, including local model scope");
                        } catch (RuntimeException | LinkageError failure) {
                            errors.put(entry.getKey(), active + ": " + message(failure));
                        }
                    }
                } while (more);
                return new Inventory(Collections.unmodifiableSortedMap(properties), Collections.unmodifiableSortedMap(owners),
                        Collections.unmodifiableSortedMap(coverage), Collections.unmodifiableSortedMap(errors));
            } finally { TypeCache.setEnabled(previous); Type.resetDepth(0); }
        }

        public Declaration declaration(String key) { return declarations.get(key); }
        public Declaration classDeclaration(String binaryName) {
            var mirror = Objects.requireNonNull(mirrors.find(binaryName), binaryName);
            return loader.convertToDeclaration(loader.findModuleForClassMirror(mirror), binaryName, DeclarationType.TYPE);
        }

        private void declaration(Declaration d, String key, String owner) {
            active = key;
            if (!visited.add(d)) return;
            if (declarations.putIfAbsent(key, d) != null) throw new IllegalStateException("Duplicate model declaration: " + key);
            owners.put(key, owner);
            put(key, "kind", d.getDeclarationKind().name());
            boolean abstraction = d instanceof Function f && f.isAbstraction() || d instanceof Class c && c.isAbstraction();
            if (d instanceof TypedDeclaration typed) put(key, "type", abstraction ? "<overload abstraction>" : type(typed.getType()));
            if (d instanceof TypeDeclaration type) {
                put(key, "extended", type(type.getExtendedType()));
                put(key, "satisfied", types(type.getSatisfiedTypes()));
                put(key, "cases", types(type.getCaseTypes()));
                put(key, "self", type(type.getSelfType()));
                parameters(key, type.getTypeParameters());
            } else if (d instanceof Function function) parameters(key, function.getTypeParameters());
            if (d instanceof Functional function) {
                put(key, "void", Boolean.toString(function.isDeclaredVoid()));
                int list = 0;
                for (var ps : function.getParameterLists()) {
                    int index = 0;
                    for (var p : ps.getParameters()) parameter(key, "parameter[" + list + "][" + index++ + "]", p, owner);
                    put(key, "parameter[" + list++ + "].count", Integer.toString(index));
                }
                put(key, "parameter-lists", Integer.toString(list));
            }
            if (d instanceof Value value) {
                put(key, "variable", Boolean.toString(value.isVariable()));
                if (value.getSetter() != null && value.getSetter().getParameter() != null)
                    parameter(key, "setter", value.getSetter().getParameter(), owner);
            }
            if (d instanceof Setter setter && setter.getParameter() != null) parameter(key, "setter", setter.getParameter(), owner);
            if (d instanceof Scope scope) for (var member : List.copyOf(scope.getMembers())) {
                if (member instanceof TypeParameter || member.isParameter()) continue;
                declaration(member, key + "/" + localIdentity(member), owner);
            }
            if (d instanceof Function function && function.isAbstraction())
                for (var overload : function.getOverloads()) declaration(overload, key + "/" + localIdentity(overload), owner);
            if (d instanceof Class klass && klass.isAbstraction())
                for (var overload : klass.getOverloads()) declaration(overload, key + "/" + localIdentity(overload), owner);
        }
        private void parameters(String key, List<TypeParameter> parameters) {
            put(key, "type-parameters", Integer.toString(parameters.size()));
            for (int i = 0; i < parameters.size(); i++) {
                var p = parameters.get(i); String prefix = "type-parameter[" + i + "].";
                put(key, prefix + "name", p.getName());
                put(key, prefix + "variance", p.isCovariant() ? "out" : p.isContravariant() ? "in" : "invariant");
                put(key, prefix + "bounds", types(p.getSatisfiedTypes()));
                put(key, prefix + "cases", types(p.getCaseTypes()));
                put(key, prefix + "default", type(p.getDefaultTypeArgument()));
                put(key, prefix + "defaulted", Boolean.toString(p.isDefaulted()));
                put(key, prefix + "non-erased-bounds", String.valueOf(p.hasNonErasedBounds()));
            }
        }
        private void parameter(String key, String prefix, Parameter p, String owner) {
            put(key, prefix + ".name", p.getName());
            put(key, prefix + ".type", type(p.getModel().getType()));
            put(key, prefix + ".defaulted", Boolean.toString(p.isDefaulted()));
            put(key, prefix + ".sequenced", Boolean.toString(p.isSequenced()));
            put(key, prefix + ".at-least-one", Boolean.toString(p.isAtLeastOne()));
            if (p.getModel() instanceof Function function) declaration(function, key + "/" + prefix, owner);
        }
        private void put(String key, String property, String value) { properties.put(key + "\t" + property, value); }
        @Override public void close() throws IOException { loader.close(); }
    }

    private static String identity(Declaration d) { return d.getQualifiedNameString() + ":" + localIdentity(d); }
    private static String localIdentity(Declaration d) {
        String key = d.getDeclarationKind() + " " + d.getPrefixedName() + " " + d.getNativeBackends() + (d.isStatic() ? " static" : "");
        if (d instanceof Function f && f.isAbstraction() || d instanceof Class c && c.isAbstraction()) key += " overload-set";
        if (d instanceof Functional f) for (var ps : f.getParameterLists())
            key += "(" + String.join(",", ps.getParameters().stream().map(p -> escape(type(p.getModel().getType()))
                    + (p.getModel().getType().getUnderlyingType() == null ? "" : "[" + p.getModel().getType().getUnderlyingType() + "]")
                    + (p.isSequenced() ? p.isAtLeastOne() ? "+" : "*" : "")).toList()) + ")";
        return key;
    }
    static String type(Type type) {
        if (type == null) return "<none>";
        // Unknown is an explicit model result, not a successfully recovered type.
        // Preserve its diagnostic and list it separately in every report. An
        // erasure site with an unknown baseline cannot supply annotation values.
        if (type.isUnknown()) return "<unknown: " + type.getFirstUnknownTypeError() + ">";
        if (type.getDeclaration() instanceof Constructor constructor)
            return "constructor(" + type(constructor.getExtendedType()) + ")";
        if (type.getDeclaration().getName() == null && !type.isUnion() && !type.isIntersection())
            throw new IllegalStateException("Nameless type " + type.getDeclaration().getClass().getName() + " in " + type.getDeclaration().getContainer());
        String text = TYPES.print(type, null);
        return type.containsUnknowns() ? text + " <unknown: " + type.getFirstUnknownTypeError() + ">" : text;
    }
    /** Annotation payloads are exported from a resolved pinned model, never guessed. */
    public static String metadataType(Type type) {
        if (type == null || type.containsUnknowns() || type.getDeclaration() instanceof Constructor)
            throw new IllegalArgumentException("Cannot derive metadata from an unresolved or constructor model type");
        return TYPES.print(type, null);
    }
    private static String types(List<Type> types) { return types == null ? "<none>" : types.stream().map(ModelAbi::type).sorted().toList().toString(); }
    private static String message(Throwable e) { return e.getClass().getName() + ": " + e.getMessage(); }
    private static String escape(String text) { return text == null ? "<absent>" : text.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "\\r").replace("\n", "\\n"); }

    public static List<Difference> compare(Inventory before, Inventory after) {
        if (!before.complete() || !after.complete()) throw new IllegalArgumentException("Model inventories have loading errors");
        var keys = new TreeSet<>(before.properties().keySet()); keys.addAll(after.properties().keySet());
        var differences = new ArrayList<Difference>();
        for (String key : keys) if (!Objects.equals(before.properties().get(key), after.properties().get(key))) {
            int tab = key.indexOf('\t'); differences.add(new Difference(key.substring(0, tab), key.substring(tab + 1), before.properties().get(key), after.properties().get(key)));
        }
        return List.copyOf(differences);
    }
    private static void write(Path path, Map<String, String> values) throws IOException {
        Files.write(path, values.entrySet().stream().map(e -> e.getKey() + "\t" + escape(e.getValue())).toList());
    }
    public static void main(String[] args) throws Exception {
        if (args.length == 7 && args[0].equals("--member-metadata")) {
            try (var session = new Session(Path.of(args[1]), List.of(Path.of(args[2]), Path.of(args[3])))) {
                var owner = (TypeDeclaration) session.classDeclaration(args[4]);
                var members = owner.getMembers().stream().filter(d -> d.getName().equals(args[5])).toList();
                if (members.size() != 1 || !(members.getFirst() instanceof TypedDeclaration member))
                    throw new IllegalArgumentException("Expected exactly one typed member: " + args[4] + "." + args[5]);
                String annotation = "@org.eclipse.ceylon.compiler.java.metadata.TypeInfo(\""
                        + metadataType(member.getType()).replace("\\", "\\\\").replace("\"", "\\\"") + "\")";
                Files.writeString(Path.of(args[6]), "// Derived through the Fenix ClassFile loader from "
                        + Path.of(args[1]).toAbsolutePath() + "\n// " + args[4] + "." + args[5] + "\n" + annotation + "\n");
                System.out.println(annotation);
            }
            return;
        }
        if (args.length != 5) throw new IllegalArgumentException("ModelAbi before.jar after.jar common.jar model.jar report-directory");
        Path output = Files.createDirectories(Path.of(args[4]));
        var support = List.of(Path.of(args[2]), Path.of(args[3]));
        Inventory before, after;
        try (var session = new Session(Path.of(args[0]), support)) { before = session.inventory(); }
        try (var session = new Session(Path.of(args[1]), support)) { after = session.inventory(); }
        write(output.resolve("before.tsv"), before.properties()); write(output.resolve("after.tsv"), after.properties());
        write(output.resolve("before-owners.tsv"), before.owners()); write(output.resolve("after-owners.tsv"), after.owners());
        write(output.resolve("before-coverage.tsv"), before.coverage()); write(output.resolve("after-coverage.tsv"), after.coverage());
        write(output.resolve("before-errors.tsv"), before.errors()); write(output.resolve("after-errors.tsv"), after.errors());
        write(output.resolve("before-unknowns.tsv"), unknowns(before)); write(output.resolve("after-unknowns.tsv"), unknowns(after));
        if (!before.complete() || !after.complete()) {
            String summary = "MODEL INCOMPLETE: " + before.errors().size() + " / " + after.errors().size() + " class-loading errors";
            Files.writeString(output.resolve("summary.txt"), summary + "\n"); System.err.println(summary); System.exit(2);
        }
        var differences = compare(before, after);
        Files.write(output.resolve("differences.tsv"), differences.stream().map(Difference::line).toList());
        String summary = "Ceylon model: " + before.owners().size() + " / " + after.owners().size() + " declarations; "
                + before.properties().size() + " / " + after.properties().size() + " properties; " + differences.size() + " differences; "
                + unknowns(before).size() + " / " + unknowns(after).size() + " explicit unknown model properties";
        Files.writeString(output.resolve("summary.txt"), summary + "\n"); System.out.println(summary);
        if (!differences.isEmpty()) System.exit(1);
    }
    private static SortedMap<String, String> unknowns(Inventory inventory) {
        var result = new TreeMap<String, String>();
        inventory.properties().forEach((key, value) -> { if (value.contains("<unknown:")) result.put(key, value); });
        return result;
    }
}
