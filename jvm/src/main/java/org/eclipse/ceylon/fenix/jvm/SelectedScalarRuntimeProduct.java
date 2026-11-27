package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;

/** Checked and native scalar owners required by the Ceylon-boxed Array views. */
final class SelectedScalarRuntimeProduct {
    static final String BINDINGS = "selected-scalar-bindings.tsv";
    static final String OMISSIONS = """
            Mixed Float owner	The selected runtime carries the bounded scalar and descriptor projection. The complete Float owner remains in its independent product.
            Mixed Integer owner	The selected runtime carries the existing scalar projection, mixed Float equality and native reification members.
            """;

    private SelectedScalarRuntimeProduct() {}

    static ClassOrInterface checkedByte(VerifiedLanguageSourceSet.Result selection) {
        var unit = SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/Byte.ceylon").unit();
        var syntax = unit.compilationUnit();
        var model = (ClassOrInterface) syntax.getDeclarations().getFirst().getDeclarationModel();
        var pkg = syntax.getUnit().getPackage();
        var parents = List.of("Binary", "Invertible", "Enumerable");
        if (model != pkg.getDirectMember("Byte", null, false) || !model.isNative() || !model.isFinal()
                || model.getSatisfiedTypes().size() != parents.size())
            throw new IllegalStateException("Incompatible checked Byte declaration");
        for (int index = 0; index < parents.size(); index++) {
            var type = model.getSatisfiedTypes().get(index);
            if (type.getDeclaration() != pkg.getDirectMember(parents.get(index), null, false)
                    || !type.getVarianceOverrides().isEmpty() || type.getTypeArgumentList().size() != 1
                    || type.getTypeArgumentList().getFirst().getDeclaration() != model)
                throw new IllegalStateException("Incompatible checked Byte parent: " + parents.get(index));
        }
        return model;
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = java.lang.invoke.MethodHandles.publicLookup();
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var reified = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType");
        for (var owner : List.of(loader.loadClass(LanguageRuntime.INTEGER), loader.loadClass(LanguageRuntime.FLOAT))) {
            boolean integer = owner.getName().equals(LanguageRuntime.INTEGER);
            var carrier = integer ? long.class : double.class;
            lookup.findConstructor(owner, MethodType.methodType(void.class, carrier));
            var box = lookup.findStatic(owner, "instance", MethodType.methodType(owner, carrier));
            lookup.findVirtual(owner, integer ? "longValue" : "doubleValue", MethodType.methodType(carrier));
            var field = lookup.findStaticGetter(owner, "$TypeDescriptor$", descriptor);
            var type = lookup.findVirtual(owner, "$getType$", MethodType.methodType(descriptor));
            var value = call(box, integer ? (Object) 13L : 13.0);
            if (!reified.isAssignableFrom(owner) || call(type, value) != call(field))
                throw new IllegalStateException("Incompatible selected scalar descriptor: " + owner.getName());
        }
    }

    private static Object call(java.lang.invoke.MethodHandle handle, Object... arguments) {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (Throwable failure) {
            throw new IllegalStateException("Cannot exercise selected scalar owner", failure);
        }
    }

    static String bindings(Path classes, Map<String, String> provenance) throws IOException {
        var record = new StringBuilder("source\tsha256\tentry\tclass_sha256\tselection\n");
        for (var name : List.of("Byte", "Float", "Integer")) {
            var path = "language/runtime/ceylon/language/" + name + ".java";
            var output = "ceylon/language/" + name + ".class";
            var detail = switch (name) {
                case "Byte" -> "Unchanged whole source; checked Binary, Invertible and Enumerable parents";
                case "Float" -> "M191 numeric/Float.java and Float.box bounded scalar and descriptor implementation";
                default -> "Integer.box and Integer.float-box; original reification at lines 52–54 and 1099–1103";
            };
            record.append(String.join("\t", path, provenance.get(path), output,
                    NativeNumbers.digest(Files.readAllBytes(classes.resolve(output))), detail)).append('\n');
        }
        return record.toString();
    }

    static void bindBranches(VerifiedLanguageSourceSet.Result selection,
            Map<VerifiedLanguageSourceSet.Branch, LanguageSelectionReport.Binding> bindings) {
        for (var name : List.of("Byte", "Float", "Integer", "Binary", "Summable", "Invertible")) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/" + name + ".ceylon");
            var branch = unit.declarations().stream().filter(candidate -> candidate.topLevel() && candidate.name().equals(name))
                    .findFirst().orElseThrow();
            var owner = "ceylon.language." + name;
            bindings.put(branch, new LanguageSelectionReport.Binding(owner, "<type>", "L" + owner.replace('.', '/') + ";",
                    "Selected scalar or checked numeric protocol"));
        }
    }
}
