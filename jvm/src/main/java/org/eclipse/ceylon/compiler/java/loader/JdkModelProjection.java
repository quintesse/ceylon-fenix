package org.eclipse.ceylon.compiler.java.loader;

import com.sun.source.util.JavacTask;
import java.io.*;
import java.net.URI;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Fenix: on-demand java.base type headers only, using stock javac's public model API. */
public final class JdkModelProjection implements AutoCloseable {
    private final StandardJavaFileManager files;
    private final Elements elements;
    private final Types types;
    private final Module javaBase;
    private final Map<String, ClassOrInterface> declarations = new HashMap<>();
    private final Map<javax.lang.model.element.Element, TypeParameter> parameters = new HashMap<>();
    private final Map<String, Package> packages = new HashMap<>();

    public JdkModelProjection(Modules modules) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        files = compiler.getStandardFileManager(null, Locale.ROOT, java.nio.charset.StandardCharsets.UTF_8);
        for (var location : java.util.List.of(StandardLocation.CLASS_PATH, StandardLocation.SOURCE_PATH,
                StandardLocation.MODULE_PATH, StandardLocation.ANNOTATION_PROCESSOR_PATH))
            files.setLocationFromPaths(location, java.util.List.of());
        var anchor = new SimpleJavaFileObject(URI.create("string:///FenixJdkAnchor.java"), JavaFileObject.Kind.SOURCE) {
            @Override public CharSequence getCharContent(boolean ignore) { return "final class FenixJdkAnchor {}"; }
        };
        var task = (JavacTask) compiler.getTask(new StringWriter(), files, null,
                java.util.List.of("--release", "25", "-proc:none", "-implicit:none"), null, java.util.List.of(anchor));
        task.parse();
        task.analyze();
        elements = task.getElements();
        types = task.getTypes();
        javaBase = new Module() {
            @Override public Package getDirectPackage(String name) { return packageModel(name); }
        };
        javaBase.setName(java.util.List.of("java", "base"));
        javaBase.setVersion("25");
        javaBase.setAvailable(true);
        javaBase.setLanguageModule(modules.getLanguageModule());
        modules.getListOfModules().add(javaBase);
        var applications = new java.util.LinkedHashSet<>(modules.getListOfModules());
        applications.add(modules.getDefaultModule());
        for (var module : applications)
            if (module != javaBase && !module.isLanguageModule())
                module.addImport(new ModuleImport(null, javaBase, false, false, Backend.Java.asSet()));
    }

    public Module module() { return javaBase; }

    private Package packageModel(String name) {
        var existing = packages.get(name);
        if (existing != null) return existing;
        var element = elements.getPackageElement(elements.getModuleElement("java.base"), name);
        if (element == null) return null;
        var pkg = new Package() {
            @Override public Declaration getDirectMember(String member, java.util.List<Type> signature, boolean variadic) {
                // Fenix: model Unit probes optional synthetic array declarations too.
                if (elements.getTypeElement(elements.getModuleElement("java.base"), name + "." + member) == null) return null;
                return declaration(name + "." + member);
            }
        };
        pkg.setName(java.util.List.of(name.split("\\.")));
        pkg.setModule(javaBase);
        pkg.setShared(true);
        packages.put(name, pkg);
        javaBase.getPackages().add(pkg);
        return pkg;
    }

    public ClassOrInterface declaration(String qualifiedName) {
        var cached = declarations.get(qualifiedName);
        if (cached != null) return cached;
        var element = elements.getTypeElement(elements.getModuleElement("java.base"), qualifiedName);
        if (element == null) throw unsupported("declaration unavailable: " + qualifiedName);
        boolean isInterface = element.getKind().isInterface();
        ClassOrInterface declaration = isInterface ? new HeaderInterface() : new HeaderClass();
        declarations.put(qualifiedName, declaration); // recursive bounds/supertypes may refer back here
        var pkg = packageModel(elements.getPackageOf(element).getQualifiedName().toString());
        var unit = new ExternalUnit();
        unit.setPackage(pkg);
        unit.setFilename(element.getSimpleName() + ".class");
        unit.setFullPath("jrt:/java.base/" + elements.getBinaryName(element).toString().replace('.', '/') + ".class");
        unit.setRelativePath(elements.getBinaryName(element).toString().replace('.', '/') + ".class");
        unit.setSupportedBackends(Backend.Java.asSet());
        declaration.setName(element.getSimpleName().toString());
        declaration.setContainer(element.getEnclosingElement() instanceof TypeElement outer
                ? declaration(outer.getQualifiedName().toString()) : pkg);
        declaration.setScope(declaration.getContainer());
        declaration.setUnit(unit);
        declaration.setShared(element.getModifiers().contains(Modifier.PUBLIC));
        declaration.setStatic(element.getModifiers().contains(Modifier.STATIC));
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class klass) {
            klass.setFinal(element.getModifiers().contains(Modifier.FINAL));
            klass.setAbstract(element.getModifiers().contains(Modifier.ABSTRACT));
        }
        unit.addDeclaration(declaration);
        pkg.addUnit(unit);
        var typeParameters = new ArrayList<TypeParameter>();
        for (var parameterElement : element.getTypeParameters()) {
            var parameter = new TypeParameter();
            parameter.setName(parameterElement.getSimpleName().toString());
            parameter.setUnit(unit);
            parameter.setContainer(declaration);
            parameter.setScope(declaration);
            parameter.setDeclaration(declaration);
            parameter.setReified(false);
            parameters.put(parameterElement, parameter);
            typeParameters.add(parameter);
        }
        declaration.setTypeParameters(typeParameters);
        for (var parameterElement : element.getTypeParameters()) {
            var parameter = parameters.get(parameterElement);
            parameter.setExtendedType(unit.getAnythingType());
            parameter.setSatisfiedTypes(parameterElement.getBounds().stream().map(this::type).toList());
        }
        for (var parent : types.directSupertypes(element.asType())) {
            var projected = type(parent);
            if (projected.getDeclaration() instanceof Interface) declaration.getSatisfiedTypes().add(projected);
            else declaration.setExtendedType(projected);
        }
        // Java Object is the root of Java's hierarchy; retain Ceylon's universal supertype.
        if (declaration.getExtendedType() == null) declaration.setExtendedType(unit.getObjectType());
        return declaration;
    }

    private Type type(TypeMirror mirror) {
        return switch (mirror.getKind()) {
            case DECLARED -> {
                var declared = (DeclaredType) mirror;
                var owner = declaration(((TypeElement) declared.asElement()).getQualifiedName().toString());
                Type qualifier = declared.getEnclosingType().getKind() == TypeKind.DECLARED ? type(declared.getEnclosingType()) : null;
                var arguments = new ArrayList<Type>();
                var variances = new HashMap<TypeParameter, SiteVariance>();
                for (int i = 0; i < declared.getTypeArguments().size(); i++) {
                    var argument = declared.getTypeArguments().get(i);
                    if (argument instanceof WildcardType wildcard) {
                        var bound = wildcard.getSuperBound() == null ? wildcard.getExtendsBound() : wildcard.getSuperBound();
                        arguments.add(bound == null ? owner.getUnit().getObjectType() : type(bound));
                        variances.put(owner.getTypeParameters().get(i), wildcard.getSuperBound() == null ? SiteVariance.OUT : SiteVariance.IN);
                    } else arguments.add(type(argument));
                }
                var result = owner.appliedType(qualifier, arguments);
                result.setVarianceOverrides(variances);
                yield result;
            }
            case TYPEVAR -> {
                var parameter = parameters.get(((TypeVariable) mirror).asElement());
                if (parameter == null) throw unsupported("unbound type parameter: " + mirror);
                yield parameter.getType();
            }
            default -> throw unsupported("unsupported header type: " + mirror);
        };
    }

    private static UnsupportedOperationException unsupported(String detail) {
        return new UnsupportedOperationException("Fenix: D2 " + detail);
    }

    private static final class HeaderClass extends org.eclipse.ceylon.model.typechecker.model.Class {
        @Override public boolean isJava() { return true; }
        @Override public java.util.List<Declaration> getMembers() { throw unsupported("Java members are not projected"); }
    }
    private static final class HeaderInterface extends Interface {
        @Override public boolean isJava() { return true; }
        @Override public java.util.List<Declaration> getMembers() { throw unsupported("Java members are not projected"); }
    }

    @Override public void close() throws IOException { files.close(); }
}
