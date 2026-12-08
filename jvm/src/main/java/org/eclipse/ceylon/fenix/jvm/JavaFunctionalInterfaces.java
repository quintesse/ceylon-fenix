package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.util.JavacTask;
import java.io.*;
import java.net.URI;
import java.nio.file.Path;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;
import org.eclipse.ceylon.model.loader.ModelResolutionException;
import org.eclipse.ceylon.model.loader.mirror.ClassMirror;
import org.eclipse.ceylon.model.loader.mirror.FunctionalInterfaceType;
import org.eclipse.ceylon.model.loader.mirror.MethodMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeParameterMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeKind;

/** Public javac model equivalent of the legacy loader's findDescriptorType queries. */
final class JavaFunctionalInterfaces implements AutoCloseable {
    private final StandardJavaFileManager files;
    private final Elements elements;
    private final Types types;
    private final ClassFileMirrors mirrors;
    private final JavaSourceMirrors sourceMirrors;
    private Element sourceContext;
    private final Map<String, Optional<Descriptor>> descriptors = new HashMap<>();
    private record Descriptor(TypeElement owner, ExecutableElement method, ExecutableType type, MethodMirror mirror) {}

    JavaFunctionalInterfaces(List<Path> classPath, Map<String, byte[]> snapshot, ClassFileMirrors mirrors) throws IOException {
        this(classPath, snapshot, mirrors, null);
    }

    JavaFunctionalInterfaces(List<Path> classPath, Map<String, byte[]> snapshot, ClassFileMirrors mirrors,
            JavaSourceMirrors sourceMirrors) throws IOException {
        this.mirrors = mirrors; this.sourceMirrors = sourceMirrors;
        if (sourceMirrors != null) {
            files = null; elements = sourceMirrors.elements(); types = sourceMirrors.types(); return;
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        files = compiler.getStandardFileManager(null, Locale.ROOT, java.nio.charset.StandardCharsets.UTF_8);
        files.setLocationFromPaths(StandardLocation.CLASS_PATH, classPath);
        for (var location : List.of(StandardLocation.SOURCE_PATH, StandardLocation.MODULE_PATH,
                StandardLocation.ANNOTATION_PROCESSOR_PATH)) files.setLocationFromPaths(location, List.of());
        var binaries = new HashMap<String, Binary>();
        snapshot.forEach((name, bytes) -> binaries.put(name, new Binary(name, bytes)));
        var inputs = new ForwardingJavaFileManager<StandardJavaFileManager>(files) {
            @Override public Iterable<JavaFileObject> list(Location location, String pkg, Set<JavaFileObject.Kind> kinds,
                    boolean recurse) throws IOException {
                var result = new ArrayList<JavaFileObject>();
                super.list(location, pkg, kinds, recurse).forEach(result::add);
                if (location == StandardLocation.CLASS_PATH && kinds.contains(JavaFileObject.Kind.CLASS))
                    for (var binary : binaries.values()) {
                        int dot = binary.name.lastIndexOf('.');
                        String ownerPackage = dot < 0 ? "" : binary.name.substring(0, dot);
                        if (ownerPackage.equals(pkg) || recurse && ownerPackage.startsWith(pkg + ".")) result.add(binary);
                    }
                return result;
            }
            @Override public String inferBinaryName(Location location, JavaFileObject file) {
                return file instanceof Binary binary ? binary.name : super.inferBinaryName(location, file);
            }
            @Override public JavaFileObject getJavaFileForInput(Location location, String name, JavaFileObject.Kind kind) throws IOException {
                return location == StandardLocation.CLASS_PATH && kind == JavaFileObject.Kind.CLASS && binaries.containsKey(name)
                        ? binaries.get(name) : super.getJavaFileForInput(location, name, kind);
            }
        };
        var anchor = new SimpleJavaFileObject(URI.create("string:///FenixSamAnchor.java"), JavaFileObject.Kind.SOURCE) {
            @Override public CharSequence getCharContent(boolean ignore) { return "final class FenixSamAnchor {}"; }
        };
        var task = (JavacTask) compiler.getTask(new StringWriter(), inputs, diagnostic -> {},
                List.of("--release", "25", "-proc:none", "-implicit:none"), null, List.of(anchor));
        task.parse(); task.analyze();
        elements = task.getElements(); types = task.getTypes();
    }

    MethodMirror method(ClassMirror mirror) {
        var descriptor = descriptor(mirror);
        return descriptor == null ? null : descriptor.mirror;
    }

    private Descriptor descriptor(ClassMirror mirror) {
        if (mirror == null || !mirror.isInterface() || mirror.isAnnotationType()) return null;
        return descriptors.computeIfAbsent(mirror.getQualifiedName(), name -> Optional.ofNullable(find(mirror))).orElse(null);
    }

    private Descriptor find(ClassMirror mirror) {
        var owner = elements.getTypeElement(canonicalName(mirror));
        if (owner == null || !elements.isFunctionalInterface(owner)) return null;
        var objectMethods = ElementFilter.methodsIn(elements.getAllMembers(elements.getTypeElement("java.lang.Object")))
                .stream().filter(m -> m.getModifiers().contains(Modifier.PUBLIC)).toList();
        var candidates = ElementFilter.methodsIn(elements.getAllMembers(owner)).stream()
                .filter(m -> m.getModifiers().contains(Modifier.ABSTRACT) && !m.getModifiers().contains(Modifier.STATIC))
                .filter(m -> objectMethods.stream().noneMatch(o -> o.getSimpleName().contentEquals(m.getSimpleName())
                        && types.isSubsignature((ExecutableType)m.asType(), (ExecutableType)o.asType()))).toList();
        for (var method : candidates) {
            // Legacy findDescriptorType rejects universally quantified descriptors.
            if (!method.getTypeParameters().isEmpty()) continue;
            var type = (ExecutableType)types.asMemberOf((DeclaredType)owner.asType(), method);
            if (candidates.stream().anyMatch(other -> {
                var target = (ExecutableType)types.asMemberOf((DeclaredType)owner.asType(), other);
                return !types.isSubsignature(type, target) || !(types.isSameType(type.getReturnType(), target.getReturnType())
                        || types.isSubtype(type.getReturnType(), target.getReturnType()));
            })) continue;
            String declaring = elements.getBinaryName((TypeElement)method.getEnclosingElement()).toString();
            if (sourceMirrors != null && sourceMirrors.owns(declaring))
                return new Descriptor(owner, method, type, sourceMirrors.method(method));
            var binary = mirrors.find(declaring);
            if (binary == null) return null;
            String signature = signature((ExecutableType)types.erasure(method.asType()));
            for (var candidate : binary.getDirectMethods())
                if (candidate instanceof ClassFileMirrors.BinaryMethod entry && candidate.getName().contentEquals(method.getSimpleName())
                        && entry.model.methodType().equalsString(signature)
                        && candidate.getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Ignore") == null)
                    return new Descriptor(owner, method, type, candidate);
        }
        return null;
    }

    private String canonicalName(ClassMirror mirror) {
        var enclosing = mirror.getEnclosingClass();
        return enclosing == null ? mirror.getQualifiedName() : canonicalName(enclosing) + "." + mirror.getName();
    }

    FunctionalInterfaceType type(TypeMirror input) {
        var descriptor = descriptor(input.getDeclaredClass());
        if (descriptor == null) throw new ModelResolutionException("Failed to find functional interface type in " + input);
        sourceContext = descriptor.method;
        var mapping = new HashMap<Element, TypeMirror>();
        var parameters = descriptor.owner.getTypeParameters();
        if (!input.isRaw()) for (int i = 0; i < parameters.size(); i++) {
            TypeMirror argument = input.getTypeArguments().get(i);
            // The ground target type of a wildcard SAM uses its bound, as in
            // legacy Types.findDescriptorType/removeWildcards (JLS 9.9).
            if (argument.getKind() == TypeKind.WILDCARD)
                argument = argument.getLowerBound() != null ? argument.getLowerBound() : argument.getUpperBound();
            if (argument != null) mapping.put(parameters.get(i), argument);
        }
        var type = input.isRaw() ? (ExecutableType)types.erasure(descriptor.type) : descriptor.type;
        var arguments = new ArrayList<TypeMirror>();
        for (var parameter : type.getParameterTypes()) arguments.add(detach(parameter, mapping));
        if (descriptor.method.isVarArgs()) arguments.set(arguments.size() - 1, arguments.getLast().getComponentType());
        return new FunctionalInterfaceType(descriptor.mirror, detach(type.getReturnType(), mapping), arguments, descriptor.method.isVarArgs());
    }

    private TypeMirror detach(javax.lang.model.type.TypeMirror type, Map<Element, TypeMirror> mapping) {
        if (type instanceof TypeVariable variable) {
            TypeMirror argument = mapping.get(variable.asElement());
            return argument != null ? argument : detach(types.erasure(type), mapping);
        }
        if (sourceMirrors != null && type.getKind() == javax.lang.model.type.TypeKind.ERROR)
            return sourceMirrors.resolvedType(type, sourceContext);
        TypeKind kind = TypeKind.valueOf(type.getKind().name());
        String name = type.toString();
        List<TypeMirror> arguments = List.of();
        TypeMirror qualifier = null, component = null, upper = null, lower = null;
        ClassMirror declaration = null;
        boolean raw = false;
        if (type instanceof DeclaredType declared) {
            var element = (TypeElement)declared.asElement();
            name = elements.getBinaryName(element).toString(); declaration = sourceMirrors == null ? null : sourceMirrors.find(name);
            if (declaration == null) declaration = mirrors.find(name);
            arguments = declared.getTypeArguments().stream().map(t -> detach(t, mapping)).toList();
            raw = arguments.isEmpty() && !element.getTypeParameters().isEmpty();
            if (declared.getEnclosingType().getKind() == javax.lang.model.type.TypeKind.DECLARED)
                qualifier = detach(declared.getEnclosingType(), mapping);
        } else if (type instanceof ArrayType array) component = detach(array.getComponentType(), mapping);
        else if (type instanceof WildcardType wildcard) {
            if (wildcard.getExtendsBound() != null) upper = detach(wildcard.getExtendsBound(), mapping);
            if (wildcard.getSuperBound() != null) lower = detach(wildcard.getSuperBound(), mapping);
        }
        return new Detached(name, kind, arguments, qualifier, component, upper, lower, declaration, raw);
    }

    private record Detached(String getQualifiedName, TypeKind getKind, List<TypeMirror> getTypeArguments,
            TypeMirror getQualifyingType, TypeMirror getComponentType, TypeMirror getUpperBound,
            TypeMirror getLowerBound, ClassMirror getDeclaredClass, boolean isRaw) implements TypeMirror {
        public boolean isPrimitive() { return getKind.isPrimitive() || getKind == TypeKind.VOID; }
        public TypeParameterMirror getTypeParameter() { return null; }
    }

    private String signature(ExecutableType method) {
        return "(" + method.getParameterTypes().stream().map(this::signature).collect(java.util.stream.Collectors.joining())
                + ")" + signature(method.getReturnType());
    }
    private String signature(javax.lang.model.type.TypeMirror type) {
        return switch (type.getKind()) {
            case BOOLEAN -> "Z"; case BYTE -> "B"; case SHORT -> "S"; case INT -> "I"; case LONG -> "J";
            case CHAR -> "C"; case FLOAT -> "F"; case DOUBLE -> "D"; case VOID -> "V";
            case ARRAY -> "[" + signature(((ArrayType)type).getComponentType());
            case DECLARED -> "L" + elements.getBinaryName((TypeElement)((DeclaredType)type).asElement()).toString().replace('.', '/') + ";";
            default -> throw new IllegalArgumentException("Not an erased Java type: " + type);
        };
    }
    private static final class Binary extends SimpleJavaFileObject {
        final String name; final byte[] bytes;
        Binary(String name, byte[] bytes) {
            super(URI.create("memory:///" + name.replace('.', '/') + ".class"), Kind.CLASS);
            this.name = name; this.bytes = bytes;
        }
        @Override public InputStream openInputStream() { return new ByteArrayInputStream(bytes); }
    }
    @Override public void close() throws IOException { if (files != null) files.close(); }
}
