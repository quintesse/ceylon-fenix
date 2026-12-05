package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.lang.classfile.*;
import java.lang.classfile.attribute.*;
import java.lang.constant.ClassDesc;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.common.JVMModuleUtil;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;
import org.eclipse.ceylon.model.loader.JdkProvider;
import org.eclipse.ceylon.model.loader.mirror.*;
import org.eclipse.ceylon.model.loader.mirror.AnnotationMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeKind;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Detached mirrors over explicit classfiles and jrt. No class loading or compiler internals. */
final class ClassFileMirrors {
    private final PreparedJavaDependencies inputs;
    private final Map<String, byte[]> runtime;
    private final Map<String, BinaryClass> classes = new HashMap<>();
    private final JdkProvider jdk = new JdkProvider();
    ClassFileMirrors(PreparedJavaDependencies inputs, Map<String, byte[]> runtime) { this.inputs = inputs; this.runtime = runtime; }
    Set<String> names() { var names = new TreeSet<>(inputs.binaryNames()); names.addAll(runtime.keySet()); return names; }
    private static String binaryName(ClassDesc type) {
        String descriptor = type.descriptorString();
        return descriptor.substring(1, descriptor.length() - 1).replace('/', '.');
    }
    BinaryClass find(String name) {
        name = JVMModuleUtil.quoteJavaKeywords(name);
        if (classes.containsKey(name)) return classes.get(name);
        try {
            byte[] bytes = runtime.get(name);
            if (bytes == null) bytes = inputs.classBytes(name);
            if (bytes == null) {
                String pkg = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : "";
                String module = jdk.getJDKModuleNameForPackage(pkg);
                if (module != null) {
                    Path path = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("modules", module, name.replace('.', '/') + ".class");
                    if (Files.isRegularFile(path)) bytes = Files.readAllBytes(path);
                }
            }
            if (bytes == null) { classes.put(name, null); return null; }
            var result = new BinaryClass(ClassFile.of().parse(bytes)); classes.put(name, result); return result;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private Map<String, AnnotationMirror> annotations(List<Attribute<?>> attrs) {
        var result = new LinkedHashMap<String, AnnotationMirror>();
        for (var attr : attrs) {
            List<Annotation> annotations = attr instanceof RuntimeVisibleAnnotationsAttribute a ? a.annotations()
                    : attr instanceof RuntimeInvisibleAnnotationsAttribute a ? a.annotations() : List.of();
            for (var annotation : annotations) result.put(binaryName(annotation.classSymbol()), annotation(annotation));
        }
        return result;
    }
    private AnnotationMirror annotation(Annotation annotation) {
        return new AnnotationMirror() {
            public Object getValue() { return getValue("value"); }
            public Object getValue(String name) {
                for (var element : annotation.elements()) if (element.name().equalsString(name)) return value(element.value());
                var type = find(binaryName(annotation.classSymbol()));
                if (type != null) for (var method : type.model.methods()) if (method.methodName().equalsString(name)) {
                    var d = method.findAttribute(Attributes.annotationDefault());
                    if (d.isPresent()) return value(d.get().defaultValue());
                }
                return null;
            }
        };
    }
    private Object value(AnnotationValue value) {
        if (value instanceof AnnotationValue.OfConstant c) return c.resolvedValue();
        if (value instanceof AnnotationValue.OfEnum e) return e.constantName().stringValue();
        if (value instanceof AnnotationValue.OfClass c) return type(Signature.of(c.classSymbol()), Map.of());
        if (value instanceof AnnotationValue.OfAnnotation a) return annotation(a.annotation());
        if (value instanceof AnnotationValue.OfArray a) return a.values().stream().map(this::value).toList();
        throw new IllegalArgumentException("Unknown annotation value " + value);
    }
    private abstract class Annotated implements AnnotatedMirror {
        private final Map<String, AnnotationMirror> annotations;
        Annotated(List<Attribute<?>> attrs) { annotations = annotations(attrs); }
        Annotated(Map<String, AnnotationMirror> annotations) { this.annotations = annotations; }
        public AnnotationMirror getAnnotation(String name) { return annotations.get(name); }
        public Set<String> getAnnotationNames() { return Collections.unmodifiableSet(annotations.keySet()); }
    }
    private abstract class Accessible extends Annotated implements AccessibleMirror {
        final int flags;
        Accessible(List<Attribute<?>> attrs, int flags) { super(attrs); this.flags = flags; }
        public boolean isPublic() { return (flags & 1) != 0; }
        public boolean isPrivate() { return (flags & 2) != 0; }
        public boolean isProtected() { return (flags & 4) != 0; }
        public boolean isDefaultAccess() { return (flags & 7) == 0; }
        public boolean isStatic() { return (flags & 8) != 0; }
        public boolean isFinal() { return (flags & 16) != 0; }
    }
    final class BinaryClass extends Accessible implements ClassMirror {
        final ClassModel model;
        final ClassSignature signature;
        private Map<String, TypeParameterMirror> variables;
        BinaryClass(ClassModel model) {
            super(model.attributes(), model.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                    .filter(i -> i.innerClass().asInternalName().equals(model.thisClass().asInternalName())).findFirst()
                    .map(InnerClassInfo::flagsMask).orElse(model.flags().flagsMask()));
            this.model = model;
            signature = model.findAttribute(Attributes.signature()).map(SignatureAttribute::asClassSignature).orElse(null);
        }
        Map<String, TypeParameterMirror> variables() {
            if (variables == null) {
                variables = new LinkedHashMap<>();
                var outer = getEnclosingClass();
                if (outer instanceof BinaryClass b) variables.putAll(b.variables());
                addParameters(variables, signature == null ? List.of() : signature.typeParameters());
            }
            return variables;
        }
        public String getName() {
            return model.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                    .filter(i -> i.innerClass().asInternalName().equals(model.thisClass().asInternalName())).findFirst()
                    .flatMap(InnerClassInfo::innerName).map(n -> n.stringValue()).orElseGet(() -> {
                        String name = getFlatName(); return name.substring(name.lastIndexOf('.') + 1);
                    });
        }
        public String getQualifiedName() { return getFlatName(); }
        public String getFlatName() { return model.thisClass().asInternalName().replace('/', '.'); }
        public PackageMirror getPackage() { return () -> { String n = getFlatName(); int p = n.lastIndexOf('.'); return p < 0 ? "" : n.substring(0, p); }; }
        public boolean isInterface() { return (flags & 0x200) != 0; }
        public boolean isAnnotationType() { return (flags & 0x2000) != 0; }
        public boolean isAbstract() { return (flags & 0x400) != 0; }
        public boolean isEnum() { return (flags & 0x4000) != 0; }
        public boolean isInnerClass() { return getEnclosingClass() != null && !isLocalClass(); }
        public boolean isLocalClass() { return model.findAttribute(Attributes.enclosingMethod()).isPresent(); }
        public boolean isAnonymous() {
            return model.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                    .anyMatch(i -> i.innerClass().asInternalName().equals(model.thisClass().asInternalName()) && i.innerName().isEmpty());
        }
        public boolean isLoadedFromSource() { return false; }
        public boolean isJavaSource() { return false; }
        public boolean isCeylonToplevelAttribute() { return getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Attribute") != null; }
        public boolean isCeylonToplevelObject() { return getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Object") != null; }
        public boolean isCeylonToplevelMethod() { return getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Method") != null; }
        public String getCacheKey(Module module) { return org.eclipse.ceylon.model.loader.AbstractModelLoader.getCacheKeyByModule(module, getFlatName()); }
        public List<MethodMirror> getDirectMethods() {
            return model.methods().stream().filter(m -> (m.flags().flagsMask() & (0x1000 | 0x40)) == 0)
                    .map(m -> (MethodMirror)new BinaryMethod(this, m)).toList();
        }
        public List<FieldMirror> getDirectFields() {
            return model.fields().stream().filter(f -> (f.flags().flagsMask() & 0x1000) == 0).map(f -> (FieldMirror)new BinaryField(this, f)).toList();
        }
        public List<TypeParameterMirror> getTypeParameters() {
            return signature == null ? List.of() : signature.typeParameters().stream().map(p -> variables().get(p.identifier())).toList();
        }
        public List<ClassMirror> getDirectInnerClasses() {
            return model.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                    .filter(i -> i.outerClass().map(o -> o.asInternalName().equals(model.thisClass().asInternalName())).orElse(false))
                    .map(i -> (ClassMirror)find(i.innerClass().asInternalName().replace('/', '.'))).filter(Objects::nonNull).toList();
        }
        public TypeMirror getSuperclass() {
            // Match Class.getGenericSuperclass()/javac: an interface's classfile
            // super_class=Object is a JVM encoding detail, not model ancestry.
            if (isInterface()) return null;
            if (signature != null) return type(signature.superclassSignature(), variables());
            return model.superclass().map(c -> type(Signature.of(c.asSymbol()), variables())).orElse(null);
        }
        public List<TypeMirror> getInterfaces() {
            return signature != null ? signature.superinterfaceSignatures().stream().map(s -> type(s, variables())).toList()
                    : model.interfaces().stream().map(c -> type(Signature.of(c.asSymbol()), variables())).toList();
        }
        public ClassMirror getEnclosingClass() {
            var enclosing = model.findAttribute(Attributes.enclosingMethod());
            if (enclosing.isPresent()) return find(enclosing.get().enclosingClass().asInternalName().replace('/', '.'));
            return model.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                    .filter(i -> i.innerClass().asInternalName().equals(model.thisClass().asInternalName())).findFirst()
                    .flatMap(InnerClassInfo::outerClass).map(c -> (ClassMirror)find(c.asInternalName().replace('/', '.'))).orElse(null);
        }
        public MethodMirror getEnclosingMethod() {
            var enclosing = model.findAttribute(Attributes.enclosingMethod());
            if (enclosing.isEmpty() || enclosing.get().enclosingMethodName().isEmpty()) return null;
            var owner = (BinaryClass)getEnclosingClass();
            return owner.model.methods().stream().filter(m -> m.methodName().equalsString(enclosing.get().enclosingMethodName().get().stringValue())
                    && m.methodType().equalsString(enclosing.get().enclosingMethodType().get().stringValue()))
                    .findFirst().map(m -> (MethodMirror)new BinaryMethod(owner, m)).orElse(null);
        }
        @Override public String toString() { return getFlatName(); }
    }
    private void addParameters(Map<String, TypeParameterMirror> variables, List<Signature.TypeParam> params) {
        for (var p : params) variables.put(p.identifier(), new TypeParameterMirror() {
            public String getName() { return p.identifier(); }
            public List<TypeMirror> getBounds() {
                var result = new ArrayList<TypeMirror>(); p.classBound().ifPresent(s -> result.add(type(s, variables)));
                p.interfaceBounds().forEach(s -> result.add(type(s, variables))); return result;
            }
        });
    }
    final class BinaryMethod extends Accessible implements MethodMirror {
        final BinaryClass owner; final MethodModel model; final MethodSignature signature;
        final Map<String, TypeParameterMirror> variables;
        BinaryMethod(BinaryClass owner, MethodModel model) {
            super(model.attributes(), model.flags().flagsMask()); this.owner = owner; this.model = model;
            signature = model.findAttribute(Attributes.signature()).map(SignatureAttribute::asMethodSignature)
                    .orElseGet(() -> MethodSignature.of(model.methodTypeSymbol()));
            variables = new LinkedHashMap<>(owner.variables()); addParameters(variables, signature.typeParameters());
        }
        public String getName() { return model.methodName().stringValue(); }
        public boolean isConstructor() { return getName().equals("<init>"); }
        public boolean isStaticInit() { return getName().equals("<clinit>"); }
        public boolean isAbstract() { return (flags & 0x400) != 0; }
        public boolean isVariadic() { return (flags & 0x80) != 0; }
        public boolean isDefaultMethod() { return owner.isInterface() && !isAbstract() && !isStatic() && !isPrivate(); }
        public boolean isDefault() { return model.findAttribute(Attributes.annotationDefault()).isPresent(); }
        public ClassMirror getEnclosingClass() { return owner; }
        public boolean isDeclaredVoid() { return model.methodTypeSymbol().returnType().descriptorString().equals("V"); }
        public TypeMirror getReturnType() { return type(signature.result(), variables); }
        public List<TypeParameterMirror> getTypeParameters() { return signature.typeParameters().stream().map(p -> variables.get(p.identifier())).toList(); }
        public List<VariableMirror> getParameters() {
            int rawCount = model.methodTypeSymbol().parameterCount();
            // Same synthetic-prefix rules as the legacy ReflectionMethod/JavacMethod.
            int prefix = isConstructor() ? owner.isEnum() ? 2 : owner.getEnclosingClass() != null && !owner.isStatic() ? 1 : 0 : 0;
            int offset = signature.arguments().size() == rawCount ? 0 : prefix;
            var visible = model.findAttribute(Attributes.runtimeVisibleParameterAnnotations()).map(RuntimeVisibleParameterAnnotationsAttribute::parameterAnnotations).orElse(List.of());
            var invisible = model.findAttribute(Attributes.runtimeInvisibleParameterAnnotations()).map(RuntimeInvisibleParameterAnnotationsAttribute::parameterAnnotations).orElse(List.of());
            var names = model.findAttribute(Attributes.methodParameters()).map(MethodParametersAttribute::parameters).orElse(List.of());
            var result = new ArrayList<VariableMirror>();
            for (int i = prefix; i < signature.arguments().size() + offset; i++) {
                int raw = i, index = i - offset;
                var annotations = new LinkedHashMap<String, AnnotationMirror>();
                for (var lists : List.of(visible, invisible)) {
                    int at = lists.size() == rawCount ? raw : raw - prefix;
                    if (at >= 0 && at < lists.size()) for (var a : lists.get(at)) annotations.put(binaryName(a.classSymbol()), annotation(a));
                }
                String name = i < names.size() ? names.get(i).name().map(n -> n.stringValue()).orElse("arg" + index) : "arg" + index;
                result.add(new BinaryParameter(name, type(signature.arguments().get(index), variables), annotations));
            }
            return result;
        }
    }
    private final class BinaryParameter extends Annotated implements VariableMirror {
        final String name; final TypeMirror type;
        BinaryParameter(String name, TypeMirror type, Map<String, AnnotationMirror> annotations) { super(annotations); this.name = name; this.type = type; }
        public String getName() { return name; }
        public TypeMirror getType() { return type; }
    }
    private final class BinaryField extends Accessible implements FieldMirror {
        final BinaryClass owner; final FieldModel model;
        BinaryField(BinaryClass owner, FieldModel model) { super(model.attributes(), model.flags().flagsMask()); this.owner = owner; this.model = model; }
        public String getName() { return model.fieldName().stringValue(); }
        public TypeMirror getType() {
            return type(model.findAttribute(Attributes.signature()).map(SignatureAttribute::asTypeSignature)
                    .orElseGet(() -> Signature.of(model.fieldTypeSymbol())), owner.variables());
        }
    }
    private TypeMirror type(Signature signature, Map<String, TypeParameterMirror> variables) { return new BinaryType(signature, null, variables); }
    private TypeMirror argument(Signature.TypeArg argument, Map<String, TypeParameterMirror> variables) {
        if (argument instanceof Signature.TypeArg.Bounded b && b.wildcardIndicator() == Signature.TypeArg.Bounded.WildcardIndicator.NONE) return type(b.boundType(), variables);
        return new BinaryType(null, argument, variables);
    }
    private final class BinaryType implements TypeMirror {
        final Signature signature; final Signature.TypeArg wildcard; final Map<String, TypeParameterMirror> variables;
        BinaryType(Signature signature, Signature.TypeArg wildcard, Map<String, TypeParameterMirror> variables) { this.signature = signature; this.wildcard = wildcard; this.variables = variables; }
        public TypeKind getKind() {
            if (wildcard != null) return TypeKind.WILDCARD;
            if (signature instanceof Signature.ClassTypeSig) return TypeKind.DECLARED;
            if (signature instanceof Signature.TypeVarSig) return TypeKind.TYPEVAR;
            if (signature instanceof Signature.ArrayTypeSig) return TypeKind.ARRAY;
            if (signature instanceof Signature.BaseTypeSig b) return switch (b.baseType()) {
                case 'V' -> TypeKind.VOID; case 'Z' -> TypeKind.BOOLEAN; case 'B' -> TypeKind.BYTE; case 'C' -> TypeKind.CHAR;
                case 'S' -> TypeKind.SHORT; case 'I' -> TypeKind.INT; case 'J' -> TypeKind.LONG; case 'F' -> TypeKind.FLOAT; case 'D' -> TypeKind.DOUBLE;
                default -> throw new IllegalArgumentException("Unknown base signature " + b);
            };
            throw new IllegalArgumentException("Unknown signature " + signature);
        }
        public String getQualifiedName() {
            if (signature instanceof Signature.ClassTypeSig c) return c.classDesc().descriptorString().substring(1, c.classDesc().descriptorString().length() - 1).replace('/', '.');
            if (signature instanceof Signature.TypeVarSig v) return v.identifier();
            if (signature instanceof Signature.BaseTypeSig) return getKind().name().toLowerCase(Locale.ROOT);
            if (signature instanceof Signature.ArrayTypeSig) return getComponentType().getQualifiedName() + "[]";
            return signature == null ? "?" : signature.signatureString();
        }
        public TypeMirror getQualifyingType() { return signature instanceof Signature.ClassTypeSig c ? c.outerType().map(s -> type(s, variables)).orElse(null) : null; }
        public List<TypeMirror> getTypeArguments() { return signature instanceof Signature.ClassTypeSig c ? c.typeArgs().stream().map(a -> argument(a, variables)).toList() : List.of(); }
        public TypeMirror getComponentType() { return signature instanceof Signature.ArrayTypeSig a ? type(a.componentSignature(), variables) : null; }
        // ReflectionType includes void.class: metadata uses it as the absent
        // getter/setter class sentinel rather than as a declared reference type.
        public boolean isPrimitive() { return getKind() == TypeKind.VOID || getKind().isPrimitive(); }
        public boolean isRaw() { return getKind() == TypeKind.DECLARED && getTypeArguments().isEmpty() && getDeclaredClass() != null && !getDeclaredClass().getTypeParameters().isEmpty(); }
        public TypeMirror getUpperBound() { return wildcard instanceof Signature.TypeArg.Bounded b && b.wildcardIndicator() == Signature.TypeArg.Bounded.WildcardIndicator.EXTENDS ? type(b.boundType(), variables) : null; }
        public TypeMirror getLowerBound() { return wildcard instanceof Signature.TypeArg.Bounded b && b.wildcardIndicator() == Signature.TypeArg.Bounded.WildcardIndicator.SUPER ? type(b.boundType(), variables) : null; }
        public ClassMirror getDeclaredClass() { return signature instanceof Signature.ClassTypeSig ? find(getQualifiedName()) : null; }
        public TypeParameterMirror getTypeParameter() { return signature instanceof Signature.TypeVarSig v ? variables.get(v.identifier()) : null; }
        @Override public String toString() { return signature == null ? "?" : signature.signatureString(); }
    }
}
