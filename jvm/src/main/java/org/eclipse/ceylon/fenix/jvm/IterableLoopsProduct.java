package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked Iterable defaults and the native reference arrays which refine those slots. */
final class IterableLoopsProduct {
    static final String BINDINGS = "checked-iterable-loops.tsv";
    static final String RECORD = "META-INF/ceylon-fenix/" + BINDINGS;
    private static final String JAVA = "org/eclipse/ceylon/compiler/java/language/";
    private static final String NATIVE = "language/runtime/" + JAVA;
    static final String ABSTRACT = NATIVE + "AbstractArrayIterable.java";
    static final String OBJECT = NATIVE + "ObjectArrayIterable.java";
    static final Map<String, String> NATIVE_PINS = Map.of(
            ABSTRACT, "3aca40c9788affcf0b6711d629f97a733acda4b40954231cb8ab1332929147eb",
            OBJECT, "74999452b7522d4f60af660e72da100cfbdc816d4f30fbad8c2e0740e7b96b15");
    static final String SOURCE = IterableMapRuntimeProduct.UPSTREAM;
    private static final String TYPE = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    static final String ABSENCE = "$iterableAbsentType$";
    static final List<String> METHODS = List.of("each", "reduce", "find", "findLast", "count", "every");

    private final StringBuilder ledger = new StringBuilder("kind\tsource\tposition\tdeclaration\towner\tmember\tdescriptor\tevidence\n");
    private final java.util.ArrayList<String> absenceOwners = new java.util.ArrayList<>();

    private IterableLoopsProduct() {}

    static String descriptor(String name) {
        return "(" + (name.equals("reduce") ? TYPE : "") + CALLABLE + ")" + switch (name) {
            case "count" -> "J";
            case "every" -> "Z";
            default -> "Ljava/lang/Object;";
        };
    }

    static IterableLoopsProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            byte[] array, byte[] string, Map<String, String> digests) {
        var product = new IterableLoopsProduct();
        var owner = (org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) allocation.graph().sites().stream()
                .filter(site -> site.declaration().getQualifiedNameString().equals("ceylon.language::Iterable"))
                .findFirst().orElseThrow().declaration();
        var bodies = new StringBuilder();
        for (var name : METHODS) {
            var model = owner.getDirectMember(name, null, false);
            var syntax = (Tree.MethodDefinition) allocation.graph().sites(model).stream().filter(site -> site.syntax() instanceof Tree.MethodDefinition)
                    .findFirst().orElseThrow().syntax();
            var kind = switch (name) {
                case "every" -> Kind.BOOLEAN;
                case "count" -> Kind.INTEGER;
                case "find", "findLast" -> CheckedStreamBody.ELEMENT;
                default -> Kind.ERASED;
            };
            var lowered = CheckedStreamBody.lowerDefault(SOURCE, syntax, kind, descriptor(name));
            var from = allocation.contribution(syntax, new Slot(LanguageRuntime.ITERABLE, name, lowered.descriptor()), "checked-loop-default");
            var parameter = lowered.function().parameters().getFirst().binding();
            var declaration = switch (name) {
                case "each" -> "default java.lang.Object each(Callable<? extends java.lang.Object> " + parameter + ")";
                case "reduce" -> "default <Result> java.lang.Object reduce(TypeDescriptor $reifiedResult, Callable<? extends Result> " + parameter + ")";
                case "find", "findLast" -> "default Element " + name + "(Callable<? extends Boolean> " + parameter + ")";
                case "count" -> "default long count(Callable<? extends Boolean> " + parameter + ")";
                case "every" -> "default boolean every(Callable<? extends Boolean> " + parameter + ")";
                default -> throw new AssertionError(name);
            };
            product.verifyFormal(syntax, name);
            bodies.append(JavaEmitter.emitCheckedDefault(lowered.function(), declaration));
            product.row("checked", SOURCE, Integer.toString(syntax.getIdentifier().getToken().getLine()),
                    model.getQualifiedNameString(), from.owner(), from.member(), from.descriptor(), digests.get(SOURCE));
            for (var site : lowered.sites()) {
                product.row(site.kind(), SOURCE, site.at().line() + ":" + site.at().column(), site.declaration(),
                        site.jvmOwner(), site.member(), site.descriptor(), "");
                if (site.member().isEmpty()) continue;
                var target = new Slot(site.jvmOwner(), site.member(), site.descriptor());
                var opcode = switch (site.kind()) {
                    case "successor", "finished" -> Opcode.INVOKESTATIC;
                    case "unbox" -> Opcode.INVOKEVIRTUAL;
                    default -> Opcode.INVOKEINTERFACE;
                };
                if (site.syntax() instanceof Tree.InvocationExpression call
                        && Set.of("iterator", "next", "callback").contains(site.kind()))
                    allocation.contributionCall(syntax, call.getPrimary(), site.target(), from, target, opcode);
                else allocation.checkDerivedInvocation(from, target, opcode);
            }
        }
        generated.compute("ceylon/language/Iterable.java", (path, source) ->
                AppliedInterfaceGraph.replace(
                        AppliedInterfaceGraph.replace(source, "var array = new Array<E>(elementType, receiver);",
                                "if (receiver instanceof org.eclipse.ceylon.compiler.java.language.AbstractArrayIterable<?, ?>) "
                                        + "return Array.$itemsSnapshot$(elementType, receiver);\n"
                                        + "        var array = new Array<E>(elementType, receiver);"),
                        "}\n\nfinal class Mapped", SUPPORT + bodies + "}\n\nfinal class Mapped"));
        generated.compute("ceylon/language/Array.java", (path, source) -> append(AppliedInterfaceGraph.replace(source, "Iterable<? extends E, Null> items",
                        "Iterable<? extends E, ?> items"), nativeArray(array)));
        generated.compute("ceylon/language/String.java", (path, source) -> append(source, nativeString(string)));
        product.reifyAbsence(allocation, generated, owner, digests);
        return product;
    }

    private void reifyAbsence(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            org.eclipse.ceylon.model.typechecker.model.TypeDeclaration iterable, Map<String, String> digests) {
        var descriptorType = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
        var absence = "    @Override public " + descriptorType + " " + ABSENCE + "() { return %s; }\n";
        var optional = absence.formatted("ceylon.language.Null.$TypeDescriptor$");
        var iterablePath = "ceylon/language/Iterable.java";
        for (var view : List.of("skip", "take", "coalesced")) {
            var member = (org.eclipse.ceylon.model.typechecker.model.TypedDeclaration) iterable.getDirectMember(view, null, false);
            var result = member.getType().getSupertype(iterable);
            if (result == null || !result.getTypeArgumentList().getLast().isNull())
                throw new IllegalStateException("Unexpected checked absence for Iterable." + view);
            var owner = switch (view) {
                case "skip" -> "Skipped";
                case "take" -> "Taken";
                default -> "Coalesced";
            };
            var anchor = "final class " + owner + "<E> implements Iterable<E, Null> {\n";
            generated.compute(iterablePath, (path, source) -> AppliedInterfaceGraph.replace(source, anchor, anchor + optional));
            absence("ceylon.language." + (view.equals("coalesced") ? "Iterable$" : "") + owner, SOURCE, member, digests);
        }
        var map = (org.eclipse.ceylon.model.typechecker.model.Function) iterable.getDirectMember("map", null, false);
        var mapped = map.getType().getSupertype(iterable);
        if (mapped == null || !mapped.getTypeArgumentList().getLast().isExactly(iterable.getTypeParameters().getLast().getType()))
            throw new IllegalStateException("Unexpected checked mapped absence");
        generated.compute(iterablePath, (path, source) -> AppliedInterfaceGraph.replace(source,
                "        // The admitted receivers inheriting the default have checked Absent=Null.\n"
                        + "        return TypeDescriptor.klass(Iterable.class, resultType, TypeDescriptor.klass(Null.class));\n    }",
                "        return TypeDescriptor.klass(Iterable.class, resultType, " + ABSENCE + "());\n    }\n\n"
                        + absence.formatted("source." + ABSENCE + "()")));
        absence("ceylon.language.Mapped", SOURCE, map, digests);

        for (var name : List.of("Array", "String", "Empty", "Sequence", "StringBuilder", "Collection")) {
            boolean sequence = name.equals("Sequence");
            var binary = sequence ? SelectedSpanRuntimeProduct.OWNER : "ceylon.language." + name;
            var source = "language/src/ceylon/language/" + name + ".ceylon";
            var owner = (org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) allocation.graph().sites().stream()
                    .filter(site -> site.declaration().getQualifiedNameString().equals("ceylon.language::" + name))
                    .findFirst().orElseThrow().declaration();
            var view = owner.getType().getSupertype(iterable);
            if (view == null || !(sequence ? view.getTypeArgumentList().getLast().isNothing()
                    : view.getTypeArgumentList().getLast().isNull()))
                throw new IllegalStateException("Unexpected checked absence for " + binary);
            if (name.equals("Collection")) {
                absence("ceylon.language.Iterable", source, owner, digests);
                continue;
            }
            var body = sequence ? absence.formatted(descriptorType + ".NothingType") : optional;
            var member = owner instanceof org.eclipse.ceylon.model.typechecker.model.Interface
                    ? body.replace("public ", "default ") : body;
            generated.compute(binary.replace('.', '/') + ".java", (path, java) -> append(java, member));
            absence(binary, source, owner, digests);
        }
        var bases = org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSerializationHelpers.BASES;
        var baseOwner = "ceylon.language.impl.BaseIterable";
        var base = (org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) allocation.graph().sites().stream()
                .filter(site -> site.declaration().getQualifiedNameString().equals("ceylon.language.impl::BaseIterable"))
                .findFirst().orElseThrow().declaration();
        var baseView = base.getType().getSupertype(iterable);
        if (baseView == null || !baseView.getTypeArgumentList().getLast().isExactly(base.getTypeParameters().getLast().getType()))
            throw new IllegalStateException("Unexpected checked BaseIterable absence");
        generated.compute(baseOwner.replace('.', '/') + ".java", (path, source) -> append(source, absence.formatted("absentType")));
        absence(baseOwner, bases, base, digests);
    }

    private void absence(String owner, String source, org.eclipse.ceylon.model.typechecker.model.Declaration declaration,
            Map<String, String> digests) {
        absenceOwners.add(owner);
        row("receiver-absence", source, "", declaration.getQualifiedNameString(), owner, ABSENCE, "()" + TYPE, digests.get(source));
    }

    private void verifyFormal(Tree.MethodDefinition syntax, String name) {
        var method = syntax.getDeclarationModel();
        var unit = syntax.getUnit();
        var arguments = method.getFirstParameterList().getParameters();
        var callback = (org.eclipse.ceylon.model.typechecker.model.Function) arguments.getFirst().getModel();
        var arity = callback.getFirstParameterList().getParameters().size();
        boolean compatible = switch (name) {
            case "each" -> method.isDeclaredVoid() && callback.isDeclaredVoid() && arity == 1;
            case "reduce" -> method.getTypeParameters().size() == 1
                    && callback.getType().getDeclaration() == method.getTypeParameters().getFirst() && arity == 2;
            case "count" -> method.getType().isExactly(unit.getIntegerType()) && callback.getType().isExactly(unit.getBooleanType()) && arity == 1;
            case "every" -> method.getType().isExactly(unit.getBooleanType()) && callback.getType().isExactly(unit.getBooleanType()) && arity == 1;
            default -> method.getType().isSubtypeOf(unit.getOptionalType(unit.getIterableDeclaration().getTypeParameters().getFirst().getType()))
                    && callback.getType().isExactly(unit.getBooleanType()) && arity == 1;
        };
        if (!compatible) throw new IllegalStateException("Unexpected checked Iterable callback or return " + method);
    }

    private static String append(String source, String methods) {
        return source.substring(0, source.lastIndexOf('}'))
                + methods.replace("@FunctionalParameter(", "@org.eclipse.ceylon.compiler.java.metadata.FunctionalParameter(")
                + "}\n";
    }

    private static String nativeArray(byte[] raw) {
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        return spans(lines, List.of("count", "every", "find", "findLast", "reduce", "each"), false);
    }

    private static String nativeString(byte[] raw) {
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        return spans(lines, List.of("find", "findLast", "reduce", "each", "every", "count"), true);
    }

    private static String spans(List<String> lines, List<String> names, boolean statics) {
        var source = new StringBuilder();
        for (var name : names) {
            var declarations = java.util.stream.IntStream.range(0, lines.size()).filter(i ->
                    lines.get(i).matches(".*\\b" + name + "\\(.*")
                            && lines.get(i).strip().matches("(public |reduce\\().*")).toArray();
            var expected = statics ? 2 : 1;
            if (declarations.length != expected) throw new IllegalStateException("Unexpected pinned native declaration " + name);
            for (int first : declarations) {
                if (lines.get(first).stripLeading().startsWith("reduce(")) first--;
                int body = first;
                while (!lines.get(body).stripTrailing().endsWith("{")) body++;
                int end = body + 1;
                while (!lines.get(end).equals("    }")) end++;
                source.append(String.join("\n", lines.subList(first, end + 1))).append('\n');
            }
        }
        return source.toString();
    }

    void stage(Path sources, List<Path> java, Map<String, byte[]> inputs, Map<String, String> provenance) throws IOException {
        for (var entry : NATIVE_PINS.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            var raw = inputs.get(entry.getKey());
            if (raw == null || !NativeNumbers.digest(raw).equals(entry.getValue()))
                throw new IOException("Pinned language source mismatch: " + entry.getKey());
            var path = sources.resolve(entry.getKey().substring("language/runtime/".length()));
            Files.createDirectories(path.getParent());
            java.add(Files.write(path, raw, StandardOpenOption.CREATE_NEW));
            provenance.put(entry.getKey(), entry.getValue());
            row("native-whole", entry.getKey(), "", "", "", "", "", entry.getValue());
        }
    }

    void record(Path classes) throws IOException {
        for (var owner : List.of("ceylon/language/Iterable", "ceylon/language/Array", "ceylon/language/String",
                JAVA + "AbstractArrayIterable", JAVA + "AbstractArrayIterable$1", JAVA + "ObjectArrayIterable")) {
            var path = owner + ".class";
            row("class", "", "", "", owner, "", "", NativeNumbers.digest(Files.readAllBytes(classes.resolve(path))));
        }
        var iterable = ClassFile.of().parse(classes.resolve("ceylon/language/Iterable.class"));
        var nativeLoops = ClassFile.of().parse(classes.resolve(JAVA + "AbstractArrayIterable.class"));
        for (var name : METHODS) {
            var signature = genericDescriptor(name);
            for (var type : List.of(iterable, nativeLoops)) {
                var method = type.methods().stream().filter(candidate -> candidate.methodName().equalsString(name)
                        && candidate.methodType().equalsString(descriptor(name))).findFirst().orElseThrow();
                if (method.findAttribute(Attributes.signature()).stream().noneMatch(attribute -> attribute.signature().equalsString(signature)))
                    throw new IOException("Unexpected Iterable loop signature for " + type.thisClass().asInternalName() + "." + name);
                var invoke = name.equals("reduce") ? "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
                        : "(Ljava/lang/Object;)Ljava/lang/Object;";
                if (method.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                        .noneMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                                && call.owner().asInternalName().equals("ceylon/language/Callable")
                                && call.name().equalsString("$call$") && call.type().equalsString(invoke)))
                    throw new IOException("Missing erased callback for " + type.thisClass().asInternalName() + "." + name);
                row("jvm-signature", "", "", signature, type.thisClass().asInternalName(), name, descriptor(name), invoke);
            }
        }
        for (var owner : absenceOwners) {
            var type = ClassFile.of().parse(classes.resolve(owner.replace('.', '/') + ".class"));
            var method = type.methods().stream().filter(candidate -> candidate.methodName().equalsString(ABSENCE)
                    && candidate.methodType().equalsString("()" + TYPE)).findFirst().orElseThrow();
            if (owner.equals("ceylon.language.Mapped") && method.code().orElseThrow().elementStream()
                    .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                    .noneMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE && call.owner().asInternalName().equals("ceylon/language/Iterable")
                            && call.name().equalsString(ABSENCE) && call.type().equalsString("()" + TYPE)))
                throw new IOException("Missing mapped receiver absence delegation");
            if (owner.equals("ceylon.language.Iterable") && method.code().orElseThrow().elementStream()
                    .filter(TypeCheckInstruction.class::isInstance).map(TypeCheckInstruction.class::cast)
                    .noneMatch(check -> check.opcode() == Opcode.INSTANCEOF
                            && check.type().asInternalName().equals("ceylon/language/Collection")))
                throw new IOException("Missing checked Collection receiver test");
        }
        Files.writeString(classes.resolve(RECORD), ledger, StandardCharsets.UTF_8);
    }

    private static String genericDescriptor(String name) {
        var predicate = "(Lceylon/language/Callable<+Lceylon/language/Boolean;>;)";
        return switch (name) {
            case "each" -> "(Lceylon/language/Callable<+Ljava/lang/Object;>;)Ljava/lang/Object;";
            case "reduce" -> "<Result:Ljava/lang/Object;>(" + TYPE + "Lceylon/language/Callable<+TResult;>;)Ljava/lang/Object;";
            case "find", "findLast" -> predicate + "TElement;";
            case "count" -> predicate + "J";
            case "every" -> predicate + "Z";
            default -> throw new AssertionError(name);
        };
    }

    private void row(String... columns) {
        ledger.append(String.join("\t", columns)).append('\n');
    }

    private static final String SUPPORT = """

            private static boolean condition(boolean value) { return value; }

            default boolean $allowsEmptyReduction$() {
                var absent = $iterableAbsentType$();
                if (absent.equals(Null.$TypeDescriptor$)) return true;
                if (absent.equals(TypeDescriptor.NothingType)) return false;
                throw new IllegalArgumentException("Unsupported checked receiver absence " + absent);
            }

            default TypeDescriptor $iterableAbsentType$() {
                if (this instanceof org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType reified) {
                    var type = reified.$getType$();
                    if (type instanceof TypeDescriptor.Class && type.getKlass() == Iterable.class
                            && type.arguments().size() == 2) return type.arguments().getLast();
                }
                if (this instanceof Collection<?>) return Null.$TypeDescriptor$;
                throw new IllegalArgumentException("The selected reducer requires receiver absence evidence");
            }
            """;
}
