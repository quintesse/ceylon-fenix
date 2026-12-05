package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.util.JavacTask;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.Elements;
import javax.tools.*;
import org.eclipse.ceylon.model.loader.mirror.*;
import org.eclipse.ceylon.model.loader.mirror.AnnotationMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeKind;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Native source declarations through public javac APIs; no binary language owners. */
final class JavaSourceMirrors implements AutoCloseable {
    private final StandardJavaFileManager files;
    private final Elements elements;
    private final Map<String, ClassMirror> classes = new HashMap<>();
    private final Set<String> owners;

    JavaSourceMirrors(List<Path> sources, List<Path> classPath, Set<String> owners) throws IOException {
        this.owners = Set.copyOf(owners);
        var compiler = ToolProvider.getSystemJavaCompiler();
        files = compiler.getStandardFileManager(null, Locale.ROOT, java.nio.charset.StandardCharsets.UTF_8);
        files.setLocationFromPaths(StandardLocation.CLASS_PATH, classPath);
        for (var location : List.of(StandardLocation.SOURCE_PATH, StandardLocation.MODULE_PATH,
                StandardLocation.ANNOTATION_PROCESSOR_PATH)) files.setLocationFromPaths(location, List.of());
        // Only declarations are consumed here. The Ceylon/Java cycle is resolved
        // by the separate, fresh mixed-source compilation after transformation.
        var task = (JavacTask) compiler.getTask(new StringWriter(), files, d -> {},
                List.of("--release", "25", "-proc:none", "-implicit:none"), null, files.getJavaFileObjectsFromPaths(sources));
        task.parse(); task.analyze(); elements = task.getElements();
    }

    ClassMirror find(String name) {
        if (!owners.contains(name) && owners.stream().noneMatch(n -> name.startsWith(n + "$"))) return null;
        var element = elements.getTypeElement(name.replace('$', '.'));
        return element == null ? null : klass(element);
    }
    private ClassMirror klass(TypeElement element) {
        String name = elements.getBinaryName(element).toString();
        return classes.computeIfAbsent(name, n -> new SourceClass(element));
    }
    private org.eclipse.ceylon.model.loader.mirror.AnnotationMirror annotation(javax.lang.model.element.AnnotationMirror a) {
        return new AnnotationMirror() {
            public Object getValue() { return getValue("value"); }
            public Object getValue(String name) {
                for (var entry : elements.getElementValuesWithDefaults(a).entrySet())
                    if (entry.getKey().getSimpleName().contentEquals(name)) return value(entry.getValue().getValue());
                return null;
            }
        };
    }
    private Object value(Object value) {
        if (value instanceof javax.lang.model.type.TypeMirror t) return type(t);
        if (value instanceof javax.lang.model.element.AnnotationMirror a) return annotation(a);
        if (value instanceof VariableElement e) return e.getSimpleName().toString();
        if (value instanceof javax.lang.model.element.AnnotationValue a) return value(a.getValue());
        if (value instanceof List<?> list) return list.stream().map(this::value).toList();
        return value;
    }
    private abstract class Annotated implements AnnotatedMirror, AccessibleMirror {
        final Element element;
        Annotated(Element element) { this.element = element; }
        public String getName() { return element.getSimpleName().toString(); }
        public AnnotationMirror getAnnotation(String name) {
            return element.getAnnotationMirrors().stream().filter(a -> a.getAnnotationType().toString().equals(name))
                    .findFirst().map(JavaSourceMirrors.this::annotation).orElse(null);
        }
        public Set<String> getAnnotationNames() {
            var names = new HashSet<String>(); element.getAnnotationMirrors().forEach(a -> names.add(a.getAnnotationType().toString())); return names;
        }
        boolean has(Modifier modifier) { return element.getModifiers().contains(modifier); }
        public boolean isPublic() { return has(Modifier.PUBLIC); }
        public boolean isProtected() { return has(Modifier.PROTECTED); }
        public boolean isDefaultAccess() { return !isPublic() && !isProtected() && !has(Modifier.PRIVATE); }
        public boolean isStatic() { return has(Modifier.STATIC); }
        public boolean isFinal() { return has(Modifier.FINAL); }
        public boolean isAbstract() { return has(Modifier.ABSTRACT); }
    }
    private final class SourceClass extends Annotated implements ClassMirror {
        final TypeElement declaration;
        SourceClass(TypeElement element) { super(element); declaration = element; }
        public String getQualifiedName() { return declaration.getQualifiedName().toString(); }
        public String getFlatName() { return elements.getBinaryName(declaration).toString(); }
        public PackageMirror getPackage() { return () -> elements.getPackageOf(declaration).getQualifiedName().toString(); }
        public boolean isInterface() { return declaration.getKind().isInterface(); }
        public boolean isAnnotationType() { return declaration.getKind() == ElementKind.ANNOTATION_TYPE; }
        public boolean isEnum() { return declaration.getKind() == ElementKind.ENUM; }
        public boolean isInnerClass() { return declaration.getNestingKind() == NestingKind.MEMBER; }
        public boolean isLocalClass() { return declaration.getNestingKind() == NestingKind.LOCAL; }
        public boolean isAnonymous() { return declaration.getNestingKind() == NestingKind.ANONYMOUS; }
        public boolean isLoadedFromSource() { return true; }
        public boolean isJavaSource() { return true; }
        public boolean isCeylonToplevelAttribute() { return getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Attribute") != null; }
        public boolean isCeylonToplevelObject() { return getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Object") != null; }
        public boolean isCeylonToplevelMethod() { return getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Method") != null; }
        public String getCacheKey(Module module) { return org.eclipse.ceylon.model.loader.AbstractModelLoader.getCacheKeyByModule(module, getFlatName()); }
        public List<MethodMirror> getDirectMethods() {
            return declaration.getEnclosedElements().stream().filter(e -> e instanceof ExecutableElement)
                    .map(e -> (MethodMirror)new SourceMethod((ExecutableElement)e)).toList();
        }
        public List<FieldMirror> getDirectFields() {
            return declaration.getEnclosedElements().stream().filter(e -> e.getKind().isField())
                    .map(e -> (FieldMirror)new SourceField((VariableElement)e)).toList();
        }
        public List<TypeParameterMirror> getTypeParameters() { return declaration.getTypeParameters().stream().map(JavaSourceMirrors.this::parameter).toList(); }
        public List<ClassMirror> getDirectInnerClasses() {
            return declaration.getEnclosedElements().stream().filter(e -> e instanceof TypeElement).map(e -> klass((TypeElement)e)).toList();
        }
        public TypeMirror getSuperclass() { return type(declaration.getSuperclass()); }
        public ClassMirror getEnclosingClass() { return declaration.getEnclosingElement() instanceof TypeElement t ? klass(t) : null; }
        public MethodMirror getEnclosingMethod() { return declaration.getEnclosingElement() instanceof ExecutableElement e ? new SourceMethod(e) : null; }
        public List<TypeMirror> getInterfaces() { return declaration.getInterfaces().stream().map(JavaSourceMirrors.this::type).toList(); }
    }
    private final class SourceMethod extends Annotated implements MethodMirror {
        final ExecutableElement declaration;
        SourceMethod(ExecutableElement element) { super(element); declaration = element; }
        public boolean isConstructor() { return declaration.getKind() == ElementKind.CONSTRUCTOR; }
        public boolean isDefaultMethod() { return declaration.isDefault(); }
        public boolean isStaticInit() { return false; }
        public boolean isVariadic() { return declaration.isVarArgs(); }
        public List<VariableMirror> getParameters() { return declaration.getParameters().stream().map(p -> (VariableMirror)new SourceVariable(p)).toList(); }
        public TypeMirror getReturnType() { return type(declaration.getReturnType()); }
        public boolean isDeclaredVoid() { return declaration.getReturnType().getKind() == javax.lang.model.type.TypeKind.VOID; }
        public List<TypeParameterMirror> getTypeParameters() { return declaration.getTypeParameters().stream().map(JavaSourceMirrors.this::parameter).toList(); }
        public boolean isDefault() { return declaration.getDefaultValue() != null; }
        public ClassMirror getEnclosingClass() { return klass((TypeElement)declaration.getEnclosingElement()); }
    }
    private final class SourceField extends Annotated implements FieldMirror {
        SourceField(VariableElement element) { super(element); }
        public TypeMirror getType() { return type(element.asType()); }
    }
    private final class SourceVariable extends Annotated implements VariableMirror {
        SourceVariable(VariableElement element) { super(element); }
        public TypeMirror getType() { return type(element.asType()); }
    }
    private TypeParameterMirror parameter(TypeParameterElement parameter) {
        return new TypeParameterMirror() {
            public String getName() { return parameter.getSimpleName().toString(); }
            public List<TypeMirror> getBounds() { return parameter.getBounds().stream().map(JavaSourceMirrors.this::type).toList(); }
        };
    }
    private TypeMirror type(javax.lang.model.type.TypeMirror original) {
        if (original == null || original.getKind() == javax.lang.model.type.TypeKind.NONE) return null;
        return new TypeMirror() {
            public TypeMirror getQualifyingType() { return original instanceof DeclaredType d ? type(d.getEnclosingType()) : null; }
            public String getQualifiedName() { return original instanceof DeclaredType d ? elements.getBinaryName((TypeElement)d.asElement()).toString() : original.toString(); }
            public List<TypeMirror> getTypeArguments() { return original instanceof DeclaredType d ? d.getTypeArguments().stream().map(JavaSourceMirrors.this::type).toList() : List.of(); }
            public TypeKind getKind() { return TypeKind.valueOf(original.getKind().name()); }
            public TypeMirror getComponentType() { return original instanceof ArrayType a ? type(a.getComponentType()) : null; }
            public boolean isPrimitive() { return original.getKind().isPrimitive(); }
            public boolean isRaw() { return original instanceof DeclaredType d && d.getTypeArguments().isEmpty() && !((TypeElement)d.asElement()).getTypeParameters().isEmpty(); }
            public TypeMirror getUpperBound() { return original instanceof WildcardType w ? type(w.getExtendsBound()) : null; }
            public TypeMirror getLowerBound() { return original instanceof WildcardType w ? type(w.getSuperBound()) : null; }
            public ClassMirror getDeclaredClass() { return original instanceof DeclaredType d ? klass((TypeElement)d.asElement()) : null; }
            public TypeParameterMirror getTypeParameter() { return original instanceof TypeVariable v ? parameter((TypeParameterElement)v.asElement()) : null; }
        };
    }
    @Override public void close() throws IOException { files.close(); }
}
