package org.eclipse.ceylon.fenix.interop;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.nio.file.Path;
import java.util.function.BiFunction;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;
import org.antlr.runtime.*;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonLexer;

/** Public JDK symbols are consumed and detached within one closeable task. */
final class JavaSymbolReader {
    record Owner(String name, String origin, List<JavaStaticTarget> methods, String problem, boolean missing) {
        Owner { methods = List.copyOf(methods); }
    }
    static boolean lowerName(String name) {
        var lexer = new CeylonLexer(new ANTLRStringStream(name + " "));
        var tokens = new CommonTokenStream(lexer);
        return !name.isEmpty() && Character.isLowerCase(name.codePointAt(0)) && SourceVersion.isIdentifier(name) && !SourceVersion.isKeyword(name)
                && tokens.LT(1).getType() == CeylonLexer.LIDENTIFIER && name.equals(tokens.LT(1).getText())
                && tokens.LT(2).getType() == Token.EOF && lexer.getErrors().isEmpty();
    }
    static boolean methodName(String name) {
        return name.matches("[a-z][A-Za-z0-9_]*") && lowerName(name)
                && !Set.of("hash", "string", "equals", "hashCode", "toString").contains(name)
                && !name.matches("(?:get|is|set)[A-Z_].*");
    }
    static boolean ownerName(String name) {
        String pkg = PreparedJavaDependencies.packageName(name);
        return !pkg.isEmpty() && Arrays.stream(pkg.split("\\.")).allMatch(JavaSymbolReader::lowerName)
                && name.substring(pkg.length() + 1).matches("[A-Z][A-Za-z0-9_]*");
    }
    static Map<String, Owner> read(PreparedJavaDependencies inputs, Set<String> names) throws IOException {
        if (names.isEmpty()) return Map.of();
        inputs.recheck();
        return analyze(inputs.classPath(), (task, diagnostics) -> {
            var reader = new Reader(task.getElements(), task.getTypes(), inputs);
            var facts = new TreeMap<String, Owner>();
            for (var name : new TreeSet<>(names)) facts.put(name, reader.owner(name));
            // Any expected missing references have been made source-associated above.
            if (diagnostics.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR)
                    && facts.values().stream().noneMatch(Owner::missing))
                throw new IllegalStateException("Unexpected Java symbol diagnostics: " + diagnostics.getDiagnostics());
            return Map.copyOf(facts);
        });
    }

    static <T> T analyze(List<Path> classPath,
            BiFunction<JavacTask, DiagnosticCollector<JavaFileObject>, T> inspect) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK 25 with JavaCompiler is required");
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var fm = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, classPath);
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.MODULE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
            var anchor = new SimpleJavaFileObject(URI.create("string:///FenixBinaryAnchor.java"), JavaFileObject.Kind.SOURCE) {
                @Override public CharSequence getCharContent(boolean ignore) { return "final class FenixBinaryAnchor {}"; }
            };
            var task = (JavacTask) compiler.getTask(new StringWriter(), fm, diagnostics,
                    List.of("--release", "25", "-proc:none", "-implicit:none", "-encoding", "UTF-8"), null, List.of(anchor));
            task.parse(); task.analyze();
            return inspect.apply(task, diagnostics);
        }
    }
    static String descriptor(TypeMirror t, Types types, Elements elements) {
        return switch (t.getKind()) {
            case LONG -> "J"; case BOOLEAN -> "Z"; case INT -> "I"; case SHORT -> "S";
            case BYTE -> "B"; case CHAR -> "C"; case FLOAT -> "F"; case DOUBLE -> "D"; case VOID -> "V";
            case ARRAY -> "[" + descriptor(((ArrayType)t).getComponentType(), types, elements);
            case DECLARED -> "L" + elements.getBinaryName((TypeElement)((DeclaredType)t).asElement()).toString().replace('.', '/') + ";";
            case TYPEVAR -> descriptor(types.erasure(t), types, elements);
            default -> "L" + t.toString().replace('.', '/') + ";";
        };
    }
    static String descriptor(ExecutableElement m, Types types, Elements elements) {
        return "(" + String.join("", m.getParameters().stream().map(p -> descriptor(p.asType(), types, elements)).toList()) + ")" + descriptor(m.getReturnType(), types, elements);
    }

    private static final class Reader {
        final Elements elements; final Types types; final PreparedJavaDependencies inputs;
        Reader(Elements elements, Types types, PreparedJavaDependencies inputs) { this.elements = elements; this.types = types; this.inputs = inputs; }
        private static final class Missing extends RuntimeException { Missing(String text) { super(text); } }
        void closure(TypeMirror t, Set<String> seen) {
            if (t == null || !seen.add(t.getKind() + ":" + t)) return;
            switch (t.getKind()) {
                case ERROR -> throw new Missing(t.toString());
                case ARRAY -> closure(((ArrayType)t).getComponentType(), seen);
                case DECLARED -> {
                    var d = (DeclaredType)t; var e = (TypeElement)d.asElement();
                    String name = elements.getBinaryName(e).toString();
                    // The declared mirror already identifies the resolved binary. Re-resolving
                    // its qualified spelling can confuse a package prefix with a helper type.
                    // ERROR mirrors above and explicit-root membership still detect missing types.
                    if (!inputs.entries.containsKey(name) && elements.getModuleOf(e).isUnnamed())
                        throw new Missing(name);
                    d.getTypeArguments().forEach(a -> closure(a, seen));
                }
                case TYPEVAR -> { var v = (TypeVariable)t; closure(v.getUpperBound(), seen); closure(v.getLowerBound(), seen); }
                case WILDCARD -> { var w = (WildcardType)t; closure(w.getExtendsBound(), seen); closure(w.getSuperBound(), seen); }
                case INTERSECTION -> ((IntersectionType)t).getBounds().forEach(b -> closure(b, seen));
                default -> { }
            }
        }
        JavaParameterKind parameter(TypeMirror t) {
            if (t.getKind() == TypeKind.LONG) return JavaParameterKind.LONG;
            if (t.getKind() == TypeKind.BOOLEAN) return JavaParameterKind.BOOLEAN;
            var string = elements.getTypeElement("java.lang.String");
            if (!elements.getModuleOf(string).getQualifiedName().contentEquals("java.base"))
                throw new IllegalStateException("Invalid platform String");
            return types.isSameType(t, string.asType()) ? JavaParameterKind.STRING : null;
        }
        JavaResultKind result(TypeMirror t) {
            return switch (t.getKind()) {
                case LONG -> JavaResultKind.LONG; case BOOLEAN -> JavaResultKind.BOOLEAN;
                case VOID -> JavaResultKind.VOID;
                default -> parameter(t) == JavaParameterKind.STRING ? JavaResultKind.STRING : null;
            };
        }
        TypeElement indexedOwner(String name) {
            // Imports request indexed top-level binaries, not Java source qualified-name
            // resolution: a legal unimported helper 'alpha.demo' must not hide package
            // 'alpha.demo' and its Numbers.class. Package members expose real javac
            // symbols directly, without hiding helpers or constructing semantic models.
            var pkg = elements.getPackageElement(PreparedJavaDependencies.packageName(name));
            if (pkg != null) for (var member : pkg.getEnclosedElements())
                if (member instanceof TypeElement type && elements.getBinaryName(type).contentEquals(name))
                    return type;
            return null;
        }
        Owner owner(String name) {
            var entry = inputs.entries.get(name); String context = name;
            var cls = indexedOwner(name);
            if (cls == null) return new Owner(name, entry.origin(), List.of(), "Missing referenced class " + name, true);
            try {
                closure(cls.getSuperclass(), new HashSet<>());
                for (var i : cls.getInterfaces()) closure(i, new HashSet<>());
                for (var p : cls.getTypeParameters()) for (var b : p.getBounds()) closure(b, new HashSet<>());
                for (var member : cls.getEnclosedElements()) {
                    if (!accessible(member)) continue;
                    context = name + "." + member.getSimpleName();
                    if (member instanceof ExecutableElement m) {
                        context += descriptor(m, types, elements);
                        closure(m.getReturnType(), new HashSet<>());
                        for (var p : m.getParameters()) closure(p.asType(), new HashSet<>());
                        for (var t : m.getThrownTypes()) closure(t, new HashSet<>());
                        for (var p : m.getTypeParameters()) for (var b : p.getBounds()) closure(b, new HashSet<>());
                    } else if (member instanceof VariableElement v) closure(v.asType(), new HashSet<>());
                }
            } catch (Missing e) { return new Owner(name, entry.origin(), List.of(), "missing referenced class " + e.getMessage() + " in " + context, true); }
            var object = elements.getTypeElement("java.lang.Object");
            if (!elements.getModuleOf(object).getQualifiedName().contentEquals("java.base")) throw new IllegalStateException("Invalid platform Object");
            if (!ownerName(name) || cls.getKind() != ElementKind.CLASS || cls.getNestingKind() != NestingKind.TOP_LEVEL
                    || !cls.getModifiers().containsAll(Set.of(Modifier.PUBLIC, Modifier.FINAL))
                    || cls.getModifiers().contains(Modifier.SEALED) || !cls.getTypeParameters().isEmpty()
                    || !cls.getInterfaces().isEmpty() || !types.isSameType(cls.getSuperclass(), object.asType()))
                return unsupported(name, entry, "owner must be a named public final top-level nongeneric utility class directly extending java.lang.Object with no interfaces");
            for (var field : new TreeMap<>(entry.fields()).entrySet()) if ((field.getValue() & (1 | 4)) != 0)
                return unsupported(name, entry, "unsupported accessible field " + name + "." + field.getKey());
            if (!entry.accessibleNestedTypes().isEmpty())
                return unsupported(name, entry, "unsupported accessible nested type " + entry.accessibleNestedTypes().getFirst());
            var methods = new ArrayList<JavaStaticTarget>(); var seen = new HashSet<String>();
            for (var method : new TreeMap<>(entry.methods()).entrySet()) {
                String methodName = method.getKey().substring(0, method.getKey().indexOf('('));
                if (!methodName.startsWith("<") && (method.getValue() & (1 | 4)) != 0 && !seen.add(methodName))
                    return unsupported(name, entry, "unsupported overload " + name + "." + method.getKey());
            }
            seen.clear();
            for (var member : cls.getEnclosedElements()) {
                if (!accessible(member) || member.getKind() == ElementKind.CONSTRUCTOR) continue;
                String memberName = member.getSimpleName().toString();
                if (!(member instanceof ExecutableElement m) || member.getKind() != ElementKind.METHOD)
                    return unsupported(name, entry, "unsupported accessible member " + memberName + (member instanceof VariableElement v ? ":" + descriptor(v.asType(), types, elements) : ""));
                String desc = descriptor(m, types, elements); String label = name + "." + memberName + desc;
                if (!seen.add(memberName)) return unsupported(name, entry, "unsupported overload " + label);
                var params = m.getParameters().stream().map(p -> parameter(p.asType())).toList();
                Integer flags = entry.methods().get(memberName + desc);
                if (!methodName(memberName) || !m.getModifiers().containsAll(Set.of(Modifier.PUBLIC, Modifier.STATIC))
                        || m.getModifiers().contains(Modifier.NATIVE) || !m.getTypeParameters().isEmpty() || m.isVarArgs()
                        || !m.getThrownTypes().isEmpty() || result(m.getReturnType()) == null || params.contains(null)
                        || flags == null || (flags & (0x1000 | 0x0040)) != 0)
                    return unsupported(name, entry, "unsupported method signature/name/flags " + label);
                if (params.contains(JavaParameterKind.STRING) || result(m.getReturnType()) == JavaResultKind.STRING) {
                    var packageInfo = inputs.entries.get(PreparedJavaDependencies.packageName(name) + ".package-info");
                    if (entry.annotated() || (packageInfo != null && packageInfo.annotated())
                            || entry.annotatedMethods().contains(memberName + desc))
                        return unsupported(name, entry, "annotations on String-bearing Java surface are unsupported: " + label);
                }
                methods.add(new JavaStaticTarget(name, memberName, desc, params, result(m.getReturnType())));
            }
            // javac may hide synthetic/bridge members: they still belong to the physical surface.
            for (var m : new TreeMap<>(entry.methods()).entrySet()) if ((m.getValue() & (1 | 4)) != 0
                    && (m.getValue() & (0x1000 | 0x40)) != 0)
                return unsupported(name, entry, "unsupported synthetic/bridge method " + name + "." + m.getKey());
            return new Owner(name, entry.origin(), methods, null, false);
        }
        Owner unsupported(String name, PreparedJavaDependencies.Entry entry, String reason) { return new Owner(name, entry.origin(), List.of(), reason, false); }
        boolean accessible(Element e) { return e.getModifiers().contains(Modifier.PUBLIC) || e.getModifiers().contains(Modifier.PROTECTED); }
    }
}
