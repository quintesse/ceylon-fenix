package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

final class AppliedClassProduct {
    static final String DIRECTORY = "META-INF/ceylon-fenix/";
    static final String RECORD = DIRECTORY + "checked-applied-class.tsv";
    static final String PARAMETERS = DIRECTORY + "runtime-applied-class-parameters.tsv";
    static final String NATIVE = "org/eclipse/ceylon/compiler/java/runtime/metamodel/";
    static final String DEFAULT_PROVIDER = "language/runtime/" + NATIVE + "DefaultValueProvider.java";
    static final String JAVAC_UTIL_EXCERPT = "applied-class-util-excerpt.java.txt";
    static final String JAVAC_UTIL_EXCERPT_SHA = "9dead0a51cbd0a16d1646f1d0343be8725e9cbcdba6e45d8a800357d71bf71ae";
    static final Map<String, String> NATIVE_PINS = Map.of(
            "language/runtime/" + NATIVE + "meta/ClassImpl.java", "9dea872adfe3072a9fe0e03a69b778a4bf75f2f941793a121dd2c7b2bfb8af1c",
            "language/runtime/" + NATIVE + "ConstructorDispatch.java", "b45832b2bb316d8d859330e8a23330a5b3e8bae6fcc345427ea544ef597aae4a",
            "language/runtime/" + NATIVE + "MethodHandleUtil.java", "0eee2e62beca7fe2210f404a251b319d658a50bc4435533c865b89cf36916abe",
            DEFAULT_PROVIDER, "c77a398bc3fa9f2df681214bcb6f6c6372d95b31db139510d3e1f1cd0321be37");
    private static final String MODEL = "ceylon.language.meta.model.";
    private static final String DECLARATION = "Lceylon/language/meta/declaration/ClassDeclaration;";
    private static final String CLASS = NATIVE + "meta/ClassImpl";
    private static final String DISPATCH = NATIVE + "ConstructorDispatch";
    private static final String HANDLE = NATIVE + "MethodHandleUtil";
    private static final String META = NATIVE + "Metamodel";
    private final CheckedRuntimeAllocation allocation;
    private final Map<String, String> digests;
    private final StringBuilder ledger = new StringBuilder("kind\tsource\tsha256\tline\tdeclaration\towner\tmember\tdescriptor\n");
    private final StringBuilder parameters = new StringBuilder("owner\tsource\tsha256\tparameter\ttype\tdefaulted\tsequenced\n");

    private AppliedClassProduct(CheckedRuntimeAllocation allocation, Map<String, String> digests) {
        this.allocation = allocation;
        this.digests = digests;
    }

    static AppliedClassProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated, Map<String, String> digests) {
        var product = new AppliedClassProduct(allocation, digests);
        var sources = new TreeMap<String, String>();
        product.face(sources, "ClassModel", List.of("ClassOrInterface"), "ClassOrInterface<T>", true);
        var model = product.face(sources, "Class", List.of("ClassModel", "Applicable"), "ClassModel<T,A>, Applicable<T,A>", false);
        for (var binary : List.of(CLASS, DISPATCH, HANDLE, NATIVE + "DefaultValueProvider"))
            allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.SHARED, binary.replace('/', '.'), binary + ".java");
        for (var name : List.of("InvocationException", "IncompatibleTypeException")) product.exception(sources, name);
        allocation.publish(CheckedRuntimeAllocation.Writer.APPLIED_CLASS, sources, generated);
        product.primary("Character", "character", "Character");
        product.primary("Singleton", "element", "Element");
        generated.compute("ceylon/language/Singleton.java", (p,s) -> AppliedInterfaceGraph.replace(s,
                "public Singleton(TypeDescriptor elementType,", "public Singleton(@org.eclipse.ceylon.compiler.java.metadata.Ignore TypeDescriptor elementType,"));
        return product;
    }

    private ClassOrInterface face(Map<String, String> sources, String name, List<String> parents, String javaParents, boolean declaration) {
        var binary = MODEL + name;
        var path = "language/src/" + binary.replace('.', '/') + ".ceylon";
        var unit = allocation.graph().unit(path).unit().compilationUnit().getUnit();
        var model = (ClassOrInterface) unit.getPackage().getDirectMember(name, null, false);
        var typeParameters = model.getTypeParameters();
        if (!model.isSealed() || typeParameters.size() != 2 || !typeParameters.getFirst().isCovariant()
                || !typeParameters.getLast().isContravariant()
                || typeParameters.getLast().getSatisfiedTypes().size() != 1
                || typeParameters.getLast().getSatisfiedTypes().getFirst().getDeclaration() != unit.getSequentialDeclaration()
                || !model.getSatisfiedTypes().stream().map(type -> type.getDeclaration().getName()).toList().equals(parents))
            throw new IllegalStateException("Unexpected checked applied class ABI " + binary);
        var output = binary.replace('.', '/') + ".java";
        allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.APPLIED_CLASS, binary, output);
        row("checked-owner", allocation.graph().root(model).syntax(), new Slot(binary, "<type>", "L" + binary.replace('.', '/') + ";"));
        if (declaration) {
            var member = model.getDirectMember("declaration", null, false);
            if (!member.isFormal() || !member.isActual()) throw new IllegalStateException("Missing checked declaration refinement");
            var syntax = allocation.graph().sites(member).stream().filter(site -> site.executable()).findFirst().orElseThrow();
            row("checked-formal", syntax.syntax(), new Slot(binary, "getDeclaration", "()" + DECLARATION));
        }
        for (var member : model.getMembers())
            if (member.isShared() && !member.getName().equals("declaration"))
                allocation.graph().sites(member).stream().filter(site -> site.executable()).findFirst().ifPresent(site ->
                        row("deferred", site.syntax(), new Slot(binary, member.getName(), "")));
        sources.put(output, "package ceylon.language.meta.model;\n@org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)\n"
                + CheckedEmissionRuntimeProduct.checkedTypeMetadata(model)
                + "public interface " + name + "<T, A extends ceylon.language.Sequential<?>> extends " + javaParents + " {\n"
                + (declaration ? "    ceylon.language.meta.declaration.ClassDeclaration getDeclaration();\n" : "") + "}\n");
        return model;
    }

    private void exception(Map<String, String> sources, String name) {
        var binary = MODEL + name;
        var path = "language/src/" + binary.replace('.', '/') + ".ceylon";
        var root = allocation.graph().unit(path).unit().compilationUnit();
        var declaration = (Tree.ClassDefinition) root.getDeclarations().getFirst();
        var model = declaration.getDeclarationModel();
        var parameter = model.getFirstParameterList().getParameters().getFirst();
        if (!parameter.getName().equals("message") || parameter.isDefaulted() || parameter.isSequenced()
                || !parameter.getType().isExactly(root.getUnit().getStringType())
                || !(declaration.getExtendedType().getInvocationExpression().getPositionalArgumentList()
                        .getPositionalArguments().getFirst() instanceof Tree.ListedArgument argument)
                || !(argument.getExpression().getTerm() instanceof Tree.BaseMemberExpression read)
                || read.getDeclaration() != parameter.getModel()
                || model.getExtendedType().getDeclaration() != root.getUnit().getLanguageModuleDeclaration("Exception"))
            throw new IllegalStateException("Unexpected checked exception initializer " + binary);
        var output = binary.replace('.', '/') + ".java";
        allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.APPLIED_CLASS, binary, output);
        row("checked-forwarder", declaration, new Slot(binary, "<init>", "(Ljava/lang/String;)V"));
        sources.put(output, "package ceylon.language.meta.model;\n@org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)\n"
                + "public class " + name + " extends ceylon.language.Exception {\n"
                + "    public " + name + "(java.lang.String message) { super(message); }\n}\n");
    }

    private void primary(String name, String parameterName, String type) {
        var path = "language/src/ceylon/language/" + name + ".ceylon";
        var unit = allocation.graph().unit(path).unit().compilationUnit().getUnit();
        var model = (org.eclipse.ceylon.model.typechecker.model.Class) unit.getLanguageModuleDeclaration(name);
        var parameter = model.getFirstParameterList().getParameters().getFirst();
        var expected = name.equals("Character") ? model : model.getTypeParameters().getFirst();
        if (!parameter.getName().equals(parameterName) || parameter.getDeclaration() != model || parameter.getModel().getUnit() != unit
                || parameter.getModel().getContainer() != model || parameter.isDefaulted() || parameter.isSequenced()
                || !parameter.getType().isExactly(expected.getType()) || unit.getNullType().isSubtypeOf(model.getType()))
            throw new IllegalStateException("Unexpected checked primary parameter " + model);
        parameters.append(String.join("\t", "ceylon.language." + name, path, digests.get(path), parameterName, type, "false", "false")).append('\n');
    }

    private void row(String kind, org.eclipse.ceylon.compiler.typechecker.tree.Node site, Slot slot) {
        var indexed = allocation.graph().site(site);
        if (!kind.equals("deferred")) allocation.contribution(site, slot, kind);
        ledger.append(String.join("\t", kind, indexed.unit().sourceName(), digests.get(indexed.unit().sourceName()),
                Integer.toString(site.getToken().getLine()), indexed.declaration().getQualifiedNameString(),
                slot.owner(), slot.member(), slot.descriptor())).append('\n');
    }

    void stage(Path root, List<Path> files, Map<String, byte[]> raw, Map<String, String> provenance) throws IOException {
        for (var entry : new TreeMap<>(NATIVE_PINS).entrySet()) {
            var data = raw.get(entry.getKey());
            if (data == null || !NativeNumbers.digest(data).equals(entry.getValue()))
                throw new IOException("Pinned language source mismatch: " + entry.getKey());
            var path = entry.getKey().substring("language/runtime/".length());
            var output = root.resolve(path);
            Files.createDirectories(output.getParent());
            files.add(Files.writeString(output, AppliedClassSources.project(path, data), StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE_NEW));
            provenance.put(entry.getKey(), entry.getValue());
            ledger.append("native-source\t").append(entry.getKey()).append('\t').append(entry.getValue()).append('\n');
        }
        for (var name : List.of("ClassModel", "Class", "InvocationException", "IncompatibleTypeException")) {
            var path = "language/src/ceylon/language/meta/model/" + name + ".ceylon";
            provenance.put(path, digests.get(path));
        }
    }

    void record(Path classes) throws IOException {
        invocation(classes, META, "getAppliedMetamodel", CLASS, "<init>", Opcode.INVOKESPECIAL);
        invocation(classes, CLASS, "getDispatch", DISPATCH, "<init>", Opcode.INVOKESPECIAL);
        invocation(classes, CLASS, "apply", DISPATCH, "apply", Opcode.INVOKEVIRTUAL);
        invocation(classes, CLASS, "namedApply", DISPATCH, "namedApply", Opcode.INVOKEVIRTUAL);
        invocation(classes, DISPATCH, "reflectionToMethodHandle", "java/lang/invoke/MethodHandles$Lookup", "unreflectConstructor", Opcode.INVOKEVIRTUAL);
        invocation(classes, DISPATCH, "reflectionToMethodHandle", HANDLE, "insertReifiedTypeArguments", Opcode.INVOKESTATIC);
        var unary = "(Ljava/lang/Object;)Ljava/lang/Object;";
        invocation(classes, DISPATCH, "$call$", unary, "java/lang/invoke/MethodHandle", "invokeExact", unary, Opcode.INVOKEVIRTUAL);
        invocation(classes, META, "initializerArguments", "ceylon/language/Tuple", "instance", Opcode.INVOKESTATIC);
        invocation(classes, HANDLE, "insertReifiedTypeArguments", "java/lang/invoke/MethodHandles", "insertArguments", Opcode.INVOKESTATIC);
        invocation(classes, HANDLE, "unboxArguments", "java/lang/invoke/MethodHandles$Lookup", "findVirtual", Opcode.INVOKEVIRTUAL);
        invocation(classes, META, "namedApply", "ceylon/language/Array", "sequence", Opcode.INVOKEVIRTUAL);
        invocation(classes, META, "apply", "org/eclipse/ceylon/compiler/java/Util", "apply", Opcode.INVOKESTATIC);
        invocation(classes, "org/eclipse/ceylon/compiler/java/Util", "apply", "ceylon/language/Callable", "$call$", Opcode.INVOKEINTERFACE);
        for (var owner : List.of(CLASS, DISPATCH, HANDLE, NATIVE + "DefaultValueProvider", META,
                "ceylon/language/meta/model/Class", "ceylon/language/meta/model/ClassModel", "ceylon/language/Singleton",
                "ceylon/language/meta/model/InvocationException", "ceylon/language/meta/model/IncompatibleTypeException")) {
            var path = owner + ".class";
            ledger.append("class\t").append(path).append('\t').append(NativeNumbers.digest(Files.readAllBytes(classes.resolve(path)))).append('\n');
        }
        ledger.append("native-span\tClassImpl.java\t56-301,435-451\n")
                .append("native-span\tConstructorDispatch.java\t54-218,322-397,455-582,584-716,764-783\n")
                .append("native-span\tMethodHandleUtil.java\t43-49,203-207,234-242,302-346\n")
                .append("native-span\tMetamodel.java\t626-637,664-672,1265-1286,1331-1338,1799-1845,1861-1903\n");
        Files.writeString(classes.resolve(PARAMETERS), parameters, StandardCharsets.UTF_8);
        Files.writeString(classes.resolve(RECORD), ledger, StandardCharsets.UTF_8);
    }

    private void invocation(Path classes, String owner, String member, String type, String target, Opcode opcode) throws IOException {
        invocation(classes, owner, member, null, type, target, null, opcode);
    }

    private void invocation(Path classes, String owner, String member, String descriptor,
            String type, String target, String targetDescriptor, Opcode opcode) throws IOException {
        var model = ClassFile.of().parse(classes.resolve(owner + ".class"));
        var call = model.methods().stream().filter(method -> method.methodName().equalsString(member)
                && (descriptor == null || method.methodType().equalsString(descriptor)))
                .flatMap(method -> method.code().stream().flatMap(code -> code.elementStream())
                        .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                        .filter(i -> i.opcode() == opcode && i.owner().asInternalName().equals(type)
                                && i.name().equalsString(target) && (targetDescriptor == null || i.type().equalsString(targetDescriptor)))
                        .map(i -> List.of(i.type().stringValue(), method.methodType().stringValue())))
                .findFirst().orElseThrow(() -> new IOException("Missing applied class invocation: " + owner + "." + member
                        + (descriptor == null ? "" : descriptor) + " -> " + type + "." + target
                        + (targetDescriptor == null ? "" : targetDescriptor)));
        ledger.append(String.join("\t", "invoke", owner, member, opcode.name(), type, target, call.getFirst(),
                call.getLast())).append('\n');
    }
}
