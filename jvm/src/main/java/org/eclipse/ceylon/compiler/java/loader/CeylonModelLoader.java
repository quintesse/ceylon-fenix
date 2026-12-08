package org.eclipse.ceylon.compiler.java.loader;

import org.eclipse.ceylon.fenix.javatree.Context;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.eclipse.ceylon.model.loader.model.AnnotationProxyClass;
import org.eclipse.ceylon.model.loader.mirror.AnnotationMirror;
import org.eclipse.ceylon.model.loader.mirror.TypeMirror;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Fenix: queries checked Ceylon models only; no classfile loading or javac semantic objects. */
public final class CeylonModelLoader {
    private final Modules modules;
    private JdkModelProjection projection;

    public CeylonModelLoader(Modules modules) { this.modules = java.util.Objects.requireNonNull(modules); }

    public static CeylonModelLoader instance(Context context) {
        CeylonModelLoader loader = context.get(CeylonModelLoader.class);
        if (loader == null) {
            Modules modules = context.get(Modules.class);
            if (modules == null) throw new IllegalStateException("Fenix: checked Modules must be registered before codegen");
            loader = new CeylonModelLoader(modules);
            loader.projection = context.get(JdkModelProjection.class);
            context.put(CeylonModelLoader.class, loader);
        }
        return loader;
    }

    public Module getLanguageModule() { return modules.getLanguageModule(); }

    public Module getJDKBaseModule() {
        return modules.getListOfModules().stream().filter(m -> "java.base".equals(m.getNameAsString()))
                .findFirst().orElseThrow(() -> new UnsupportedOperationException("Fenix: java.base model is not installed"));
    }

    public Declaration getDeclaration(Module module, String packageName, String qualifiedName, Scope scope) {
        // Fenix: the optional header projection resolves Java type declarations on demand.
        if (projection != null && module == projection.module()) return projection.declaration(qualifiedName);
        org.eclipse.ceylon.model.typechecker.model.Package pkg = module == null ? null : module.getPackage(packageName);
        Scope container = pkg;
        Declaration result = null;
        String relative = qualifiedName.substring(packageName.isEmpty() ? 0 : packageName.length() + 1);
        for (String part : relative.split("\\.")) {
            if (container == null) { result = null; break; }
            result = container.getDirectMember(part, null, false);
            container = result instanceof Scope nested ? nested : null;
        }
        if (result == null) throw new UnsupportedOperationException("Fenix: checked model declaration is unavailable: " + qualifiedName);
        return result;
    }

    public Type getType(Module module, String packageName, String qualifiedName, Scope scope) {
        Declaration declaration = getDeclaration(module, packageName, qualifiedName, scope);
        if (declaration instanceof TypeDeclaration type) return type.getType();
        throw new UnsupportedOperationException("Fenix: checked declaration is not a type: " + qualifiedName);
    }

    public Interface getRepeatableContainer(Class klass) {
        if (klass instanceof AnnotationProxyClass proxy) {
            AnnotationMirror annotation = proxy.iface.classMirror.getAnnotation("java.lang.annotation.Repeatable");
            if (annotation != null) {
                TypeMirror mirror = (TypeMirror) annotation.getValue();
                String name = mirror.getQualifiedName();
                for (Module module : modules.getListOfModules()) {
                    String pkg = mirror.getDeclaredClass().getPackage().getQualifiedName();
                    if (module.getPackage(pkg) != null) return (Interface) getDeclaration(module, pkg, name, null);
                }
                throw new UnsupportedOperationException("Fenix: repeatable annotation container model is unavailable: " + name);
            }
        }
        return null;
    }

    public static String qualifiedName(JCExpression name) {
        if (name instanceof JCIdent id) return id.name.toString();
        if (name instanceof JCFieldAccess field) {
            String prefix = qualifiedName(field.selected);
            return prefix.isEmpty() ? field.name.toString() : prefix + "." + field.name;
        }
        throw new IllegalArgumentException("Expected a qualified Java type name");
    }

    public static String packageName(JCExpression name) {
        String qualified = qualifiedName(name);
        int dot = qualified.lastIndexOf('.');
        return dot < 0 ? "" : qualified.substring(0, dot);
    }
}
