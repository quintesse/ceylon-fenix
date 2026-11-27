package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Signature;
import java.lang.reflect.AccessFlag;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;

/** Records checked nominal declarations and verifies their emitted JVM owners. */
final class NominalModelBindings {
    static final String RECORD = "META-INF/ceylon-fenix/runtime-nominal-bindings.tsv";
    private static final String RECORDS = "META-INF/ceylon-fenix/";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String NATIVE_CHARACTER = "language/runtime/ceylon/language/Character.java";

    private NominalModelBindings() {}

    static void record(Path classes, VerifiedLanguageSlice checked, Map<String, String> provenance) throws IOException {
        var character = checked.characterRuntime().character().getDeclarationModel();
        var indexed = checked.emptySequenceRuntime().indexed();
        var singleton = (Class) indexed.singleton().declaration();
        var record = new StringBuilder("owner\tpackage\tdeclaration\tkind\tsource\tsource_sha256\tclass_sha256\torigin\tinput\tinput_sha256"
                + "\tshared\tfinal\tserializable\tnative\tparameter\tvariance\tconstraint\tdefault\n");
        record.append(binding(classes, character, List.of(), NATIVE_CHARACTER, CharacterRuntimeProduct.BINDINGS, provenance));
        record.append(binding(classes, singleton, List.of(indexed.element()), null, SingletonRuntimeProduct.BINDINGS, provenance));
        Files.writeString(classes.resolve(RECORD), record);
    }

    private static String binding(Path classes, Class declaration, List<TypeParameter> parameters, String nativeSource,
            String bindings, Map<String, String> provenance) throws IOException {
        var pkg = declaration.getUnit().getPackage().getNameAsString();
        var owner = pkg + "." + declaration.getName();
        var filename = declaration.getUnit().getFilename();
        var source = "language/src/" + pkg.replace('.', '/') + "/" + filename;
        var input = nativeSource == null ? source : nativeSource;
        var sourceDigest = provenance.get(source);
        var inputDigest = provenance.get(input);
        if (!declaration.isToplevel() || !declaration.isShared() || !declaration.isFinal()
                || declaration.isAnonymous() || declaration.isAbstract()
                || declaration.isNativeHeader() != (nativeSource != null)
                || !declaration.getQualifiedNameString().equals(pkg + "::" + declaration.getName())
                || !filename.equals(declaration.getName() + ".ceylon")
                || sourceDigest == null || inputDigest == null || !declaration.getTypeParameters().equals(parameters))
            throw new IOException("Unexpected checked nominal class: " + owner);
        var names = parameters.stream().map(TypeParameter::getName).toList();
        for (var parameter : parameters) {
            if (parameter.getDeclaration() != declaration || parameter.getContainer() != declaration
                    || !parameter.isCovariant() || parameter.isContravariant() || parameter.isDefaulted()
                    || parameter.getDefaultTypeArgument() != null || !parameter.getSatisfiedTypes().isEmpty()
                    || parameter.getCaseTypes() != null && !parameter.getCaseTypes().isEmpty())
                throw new IOException("Unexpected checked nominal parameter: " + owner + "." + parameter.getName());
        }
        var path = owner.replace('.', '/') + ".class";
        var bytes = Files.readAllBytes(classes.resolve(path));
        verifyClassFile(ClassFile.of().parse(bytes), owner, names);
        if (Files.readAllLines(classes.resolve(RECORDS + bindings)).stream().skip(1).noneMatch(line -> {
            var row = line.split("\\t", -1);
            return row[0].equals(input) && row[2].equals(owner);
        })) throw new IOException("Missing nominal source attribution: " + owner);
        return String.join("\t", owner, pkg, declaration.getQualifiedNameString(), "class", source, sourceDigest,
                NativeNumbers.digest(bytes), nativeSource == null ? "generated" : "native", input, inputDigest,
                Boolean.toString(declaration.isShared()), Boolean.toString(declaration.isFinal()),
                Boolean.toString(declaration.isSerializable()), declaration.isNativeHeader() ? "header" : "none",
                String.join(",", names), String.join(",", names.stream().map(name -> "out").toList()), "none", "none") + "\n";
    }

    static void verifyClassFile(ClassModel model, String owner, List<String> names) throws IOException {
        var variables = model.findAttribute(Attributes.signature()).stream()
                .flatMap(attr -> attr.asClassSignature().typeParameters().stream()).toList();
        if (!model.thisClass().asInternalName().replace('/', '.').equals(owner)
                || !model.flags().has(AccessFlag.PUBLIC) || !model.flags().has(AccessFlag.FINAL)
                || model.flags().has(AccessFlag.INTERFACE) || model.flags().has(AccessFlag.ABSTRACT)
                || !variables.stream().map(Signature.TypeParam::identifier).toList().equals(names)
                || variables.stream().anyMatch(variable -> !variable.interfaceBounds().isEmpty()
                        || variable.classBound().stream().noneMatch(bound -> bound.signatureString().equals("Ljava/lang/Object;")))
                || model.interfaces().stream().noneMatch(it -> it.asInternalName()
                        .equals("org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType"))
                || !hasMethod(model, "$getType$", "()" + DESCRIPTOR)
                || !names.isEmpty() && !hasMethod(model, "<init>", "(" + DESCRIPTOR + "Ljava/lang/Object;)V"))
            throw new IOException("Nominal checked header differs from JVM owner: " + owner);
    }

    private static boolean hasMethod(ClassModel model, String name, String descriptor) {
        return model.methods().stream().anyMatch(method -> method.methodName().equalsString(name)
                && method.methodType().equalsString(descriptor) && method.flags().has(AccessFlag.PUBLIC)
                && !method.flags().has(AccessFlag.STATIC));
    }
}
