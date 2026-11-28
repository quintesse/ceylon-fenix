package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.util.SourcePositions;
import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

/** Selects three pinned upstream nominal conversion methods for the registered graph. */
final class NominalDescriptorProduct {
    private static final String OWNER = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor";
    static final String SOURCE = "language/runtime/" + OWNER + ".java";
    static final String DIGEST = "76b9066af771fae3bb9ef53ae08572c9666c3456cd6c271f1d36eb38d5a3b42e";
    static final String RECORD = "META-INF/ceylon-fenix/runtime-nominal-conversion.tsv";

    private record Method(String owner, String name, List<String> parameters, int first, int last, String sha256,
            String adaptation) {
        String output() { return OWNER + "$" + owner + ".class"; }
    }

    private static final Method VARIANCE = new Method("Generic", "applyUseSiteVariance", List.of("TypeDeclaration", "Type"),
            171, 197, "453788bc9513e2ce0dfeca9d23909ce5f041b735790601320e150c39c9cc7d78", "unchanged body");
    private static final Method TO_TYPE = new Method("Class", "toType", List.of("RuntimeModuleManager"),
            319, 321, "da2648aa32bb24f1e469de79167d20a65efd0080791a26ef46646c16adc74572", "private graph resolver interface");
    private static final Method PRODUCED = new Method("Class", "toProducedType", List.of("Type", "RuntimeModuleManager"),
            324, 339, "afe7aeb69d42fe09ca8bab09726d5241d977bbe5d7b223bc48a3e47884502269",
            "graph-local module and type lookup and recursive descriptor conversion");
    private static final Method GET_ARGUMENT = new Method("Generic", "getTypeArgument", List.of("int"),
            142, 144, "53a978b84e49ed96d30b5169430c08d9bdbbbddfe4e5162e11eb797aeda09bde", "unchanged body");
    private static final List<Method> METHODS = List.of(VARIANCE, TO_TYPE, PRODUCED);

    private NominalDescriptorProduct() {}

    static byte[] project(byte[] projected, Path staging, Function<String, InputStream> resources, boolean typeMetamodel, boolean mixed) throws IOException {
        byte[] raw;
        try (var stream = resources.apply("model-support/upstream/TypeDescriptor.java")) {
            if (stream == null) throw new IOException("Missing pinned nominal descriptor: " + SOURCE);
            raw = stream.readAllBytes();
        }
        if (!NativeNumbers.digest(raw).equals(DIGEST)) throw new IOException("Pinned nominal descriptor mismatch: " + SOURCE);
        Files.createDirectories(staging);
        var source = Files.write(staging.resolve("TypeDescriptor.java"), raw);
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        var selected = IsolatedJavac.parse(List.of(source), (unit, positions) ->
                (mixed ? Stream.concat(METHODS.stream(), Stream.of(GET_ARGUMENT)) : METHODS.stream())
                        .map(method -> select(unit, positions, lines, method)).toList()).getFirst();
        var base = new String(projected, StandardCharsets.UTF_8);
        var body = base.stripTrailing();
        if (!body.endsWith("}") || !body.contains("public final class TypeDescriptor")
                || !body.contains("return new TypeDescriptor(owner, closed);"))
            throw new IOException("Unexpected nominal descriptor projection");
        base = body.substring(0, body.length() - 1)
                .replace("Class<?>", "java.lang.Class<?>")
                .replace("public final class TypeDescriptor", "public sealed class TypeDescriptor permits TypeDescriptor.Generic")
                .replace("return new TypeDescriptor(owner, closed);", "return new Class(owner, closed);")
                .replace("import java.util.List;", """
                        import java.util.ArrayList;
                        import java.util.List;
                        import org.eclipse.ceylon.compiler.java.metadata.Variance;
                        import org.eclipse.ceylon.model.typechecker.model.Module;
                        import org.eclipse.ceylon.model.typechecker.model.SiteVariance;
                        import org.eclipse.ceylon.model.typechecker.model.Type;
                        import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
                        import org.eclipse.ceylon.model.typechecker.model.TypeParameter;""");
        if (mixed) {
            var arity = "int arity = owner == AbstractCallable.class ? 2 : owner.getTypeParameters().length;";
            if (!base.contains(arity)) throw new IOException("Unexpected nominal descriptor arity check");
            // The pinned wrapper reifies Element. Its second Java parameter describes backing storage.
            base = base.replace(arity, """
                    int arity = owner == AbstractCallable.class ? 2
                            : owner == org.eclipse.ceylon.compiler.java.language.AbstractArrayIterable.class
                            ? 1 : owner.getTypeParameters().length;""");
        }
        var types = """
                    /** The installed graph supplies these services within its verified loader. */
                    public interface Resolver {
                        Module findModuleForClass(java.lang.Class<?> owner);
                        TypeDeclaration findTypeDeclaration(Module module, String binaryName);
                        Type resolve(TypeDescriptor descriptor);
                    }

                    abstract sealed static class Generic extends TypeDescriptor permits Class {
                        protected final TypeDescriptor[] typeArguments;
                        protected final Variance[] useSiteVariance = new Variance[0];

                        private Generic(java.lang.Class<?> owner, List<TypeDescriptor> arguments) {
                            super(owner, arguments);
                            typeArguments = arguments.toArray(TypeDescriptor[]::new);
                        }

                """ + selected.get(0) + (mixed ? selected.get(3) : "") + """
                    }

                    public static final class Class extends Generic {
                        private final java.lang.Class<?> klass;

                        private Class(java.lang.Class<?> klass, List<TypeDescriptor> arguments) {
                            super(klass, arguments);
                            this.klass = klass;
                        }

                """ + selected.get(1).replace("RuntimeModuleManager", "Resolver")
                + selected.get(2).replace("RuntimeModuleManager", "Resolver")
                        .replace("(TypeDeclaration) moduleManager.getModelLoader().getDeclaration(module, typeName, DeclarationType.TYPE)",
                                "moduleManager.findTypeDeclaration(module, typeName)")
                        .replace("Metamodel.getProducedType(typeArg)", "moduleManager.resolve(typeArg)")
                + "    }\n}\n";
        var result = base + types;
        if (typeMetamodel) result = EntryTupleMetamodelProduct.descriptor(TypeMetamodelProduct.extendDescriptor(result, source, lines), mixed);
        return result.getBytes(StandardCharsets.UTF_8);
    }

    private static String select(CompilationUnitTree unit, SourcePositions positions, List<String> lines, Method expected) {
        var outer = classes(unit.getTypeDecls(), "TypeDescriptor").reduce(NominalDescriptorProduct::duplicate).orElseThrow();
        var owner = classes(outer.getMembers(), expected.owner()).reduce(NominalDescriptorProduct::duplicate).orElseThrow();
        var method = owner.getMembers().stream().filter(MethodTree.class::isInstance).map(MethodTree.class::cast)
                .filter(tree -> tree.getName().contentEquals(expected.name()))
                .filter(tree -> tree.getParameters().stream().map(p -> p.getType().toString()).toList().equals(expected.parameters()))
                .reduce(NominalDescriptorProduct::duplicate).orElseThrow();
        var map = unit.getLineMap();
        long first = map.getLineNumber(positions.getStartPosition(unit, method));
        long last = map.getLineNumber(positions.getEndPosition(unit, method) - 1);
        var text = String.join("\n", lines.subList(expected.first() - 1, expected.last())) + "\n";
        if (first + method.getModifiers().getAnnotations().size() != expected.first() || last != expected.last()
                || !NativeNumbers.digest(text.getBytes(StandardCharsets.UTF_8)).equals(expected.sha256()))
            throw new IllegalStateException("Unexpected pinned nominal descriptor method: " + expected);
        return text;
    }

    private static Stream<ClassTree> classes(List<? extends com.sun.source.tree.Tree> members, String name) {
        return members.stream().filter(ClassTree.class::isInstance).map(ClassTree.class::cast)
                .filter(tree -> tree.getSimpleName().contentEquals(name));
    }

    private static <T> T duplicate(T first, T second) {
        throw new IllegalStateException("Duplicate pinned nominal descriptor source declaration");
    }

    static void record(Path classes) throws IOException {
        var model = "org/eclipse/ceylon/model/typechecker/model/";
        requireCall(classes, VARIANCE, model + "Type", "setVariance");
        requireCall(classes, TO_TYPE, OWNER + "$Class", "toProducedType");
        requireCall(classes, PRODUCED, model + "TypeDeclaration", "appliedType");
        requireCall(classes, PRODUCED, OWNER + "$Resolver", "resolve");
        var record = new StringBuilder("source\tsha256\towner\tmethod\tlines\tmethod_sha256\tadaptation\tentry\tclass_sha256\n");
        for (var method : METHODS) {
            var bytes = Files.readAllBytes(classes.resolve(method.output()));
            record.append(String.join("\t", SOURCE, DIGEST, method.owner(), method.name(), method.first() + "–" + method.last(),
                    method.sha256(), method.adaptation(), method.output(), NativeNumbers.digest(bytes))).append('\n');
        }
        Files.writeString(classes.resolve(RECORD), record);
    }

    private static void requireCall(Path classes, Method method, String owner, String name) throws IOException {
        var output = ClassFile.of().parse(classes.resolve(method.output()));
        if (output.methods().stream().filter(m -> m.methodName().equalsString(method.name())).flatMap(m -> m.code().stream())
                .flatMap(code -> code.elementStream()).filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .noneMatch(call -> call.owner().asInternalName().equals(owner) && call.name().equalsString(name)))
            throw new IOException("Missing selected nominal conversion call: " + method.name() + " -> " + owner + "." + name);
    }
}
