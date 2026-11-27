package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedArray;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Source-pinned Java storage and traversal group for the original Float Array owner. */
final class FloatArrayRuntimeProduct {
    static final String OWNER = "ceylon.language.Array";
    static final String SOURCE = "ceylon/language/Array.java";
    static final String SHA256 = "bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da";
    static final String CONSTRUCTOR_METADATA_SHA256 = "eadf2af825b875cff912e6741cc91f8a017a05a0dfa6bf9cf7ce8a5b58759db2";
    static final String OPERATIONS = "float-array-operations.tsv";
    static final String OPERATIONS_RECORD = """
            source	owner	member	descriptor
            Array.java	ceylon.language.Array	set	(JLjava/lang/Object;)Ljava/lang/Object;
            """;
    static final String BINDINGS = "float-array-bindings.tsv";
    static final String RECORD = """
            source	owner	member	descriptor
            Array.java	ceylon.language.Array	<init>	(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Iterable;)V
            Array.java	ceylon.language.Array	<init>	(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;ILjava/lang/Object;)V
            Array.java	ceylon.language.Array	<init>	(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Array$ofSize_;JLjava/lang/Object;)V
            Array.java	ceylon.language.Array	instanceForFloats	([D)Lceylon/language/Array;
            Array.java	ceylon.language.Array	instance	([F)Lceylon/language/Array;
            Array.java	ceylon.language.Array	instance	([D)Lceylon/language/Array;
            Array.java	ceylon.language.Array	getSize	()J
            Array.java	ceylon.language.Array	getEmpty	()Z
            Array.java	ceylon.language.Array	getFromFirst	(J)Ljava/lang/Object;
            Array.java	ceylon.language.Array	unsafeItem	(I)Ljava/lang/Object;
            Array.java	ceylon.language.Array	iterator	()Lceylon/language/Iterator;
            Array.java	ceylon.language.Array$ArrayIterator	next	()Ljava/lang/Object;
            Array.java	ceylon.language.Array	toArray	()Ljava/lang/Object;
            Array.java	ceylon.language.Array	$getType$	()Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
            Array.java	ceylon.language.Array	$ceylon$language$List$impl	()Lceylon/language/List$impl;
            Array.java	ceylon.language.Array	getRest	()Lceylon/language/List;
            ConstructorName.java	org.eclipse.ceylon.compiler.java.metadata.ConstructorName	value	()Ljava/lang/String;
            """;
    static final String OMISSIONS = """
            Other Array parents and operations	The selected owner implements the existing List and Iterable slots, with Float-family storage, constructors, traversal, indexing and rest. The remaining search, range, mutation, callbacks, copying into another array, metamodel and serialization slots are open.
            Other Array element descriptors and Java factories	The selected constructors and factories admit nonnullable Ceylon Float, java.lang.Float and java.lang.Double. Other storage branches and factories remain unlinked.
            Array compiler linkage	The JVM owner is available to verified clients. Ceylon calls retain their earlier compiler representation until the public Array linking milestone.
            Array metadata outside the selected class and constructors	The projection retains the native class and type parameter metadata, the named constructor marker, and metadata on the copied slots. SearchableList, Ranged and mutator parent metadata is outside this projection.
            """;

    private FloatArrayRuntimeProduct() {}

    static void emit(VerifiedArray checked, byte[] original, boolean operations, Map<String, String> generated) {
        verifyChecked(checked);
        var lines = new String(original, StandardCharsets.UTF_8).lines().toList();
        var header = select(lines, 1, 10) + """
                import java.util.ArrayList;
                import java.util.Arrays;
                import static java.lang.System.arraycopy;
                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
                import org.eclipse.ceylon.compiler.java.metadata.Class;
                import org.eclipse.ceylon.compiler.java.metadata.ConstructorName;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Name;
                import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                """ + select(lines, 57, 59) + """
                public final class Array<Element> implements List<Element>, Iterable<Element, Null>,
                        ReifiedType, java.io.Serializable {
                """;
        var copies = select(lines, 160, 488).replace("        if (elements instanceof List) {",
                "        arrayElementClass($reifiedElement);\n        if (elements instanceof List) {");
        var classification = select(lines, 2475, 2504)
                + "        java.lang.Class<?> arrayElementClass = arrayElementClass($reifiedElement);\n"
                + select(lines, 2511, 2559);
        var inherited = select(lines, 2747, 2751).replace("@Override @Ignore", "@Ignore")
                + "\n" + select(lines, 2774, 2777);
        var mutation = operations ? select(lines, 1401, 1434).replace("    @Override\n", "")
                + select(lines, 1589, 1621) + """
                    public static Iterable<Float, java.lang.Void> $listedFloats(java.util.function.DoubleSupplier... values) {
                        return new Iterable<Float, java.lang.Void>() {
                            @Override
                            public TypeDescriptor $mappedAbsentType$() {
                                return TypeDescriptor.nothing();
                            }

                            @Override
                            public Iterator<Float> iterator() {
                                return new BaseIterator<Float>(Float.$TypeDescriptor$) {
                                    private int index;

                                    @Override
                                    public java.lang.Object next() {
                                        return index == values.length ? finished_.get_()
                                                : Float.instance(values[index++].getAsDouble());
                                    }
                                };
                            }
                        };
                    }
                """ : "";
        if (operations) verifySetter(checked);
        var implementation = header + select(lines, 73, 158) + copies
                + select(lines, 490, 703) + select(lines, 776, 794) + select(lines, 806, 812)
                + select(lines, 1058, 1060) + "\n" + select(lines, 1062, 1066)
                + select(lines, 1133, 1157) + select(lines, 1202, 1205)
                + select(lines, 1225, 1252) + select(lines, 1268, 1314)
                + select(lines, 1671, 1674) + select(lines, 2110, 2114)
                + classification + inherited + mutation + """

                    private static java.lang.Class<?> arrayElementClass(TypeDescriptor element) {
                        if (element == null || element.containsNull() || element == TypeDescriptor.nothing())
                            throw new IllegalArgumentException("Array requires a closed nonnullable Float descriptor");
                        var owner = element.getKlass();
                        if (owner != Float.class && owner != java.lang.Float.class && owner != java.lang.Double.class)
                            throw new IllegalArgumentException("Unsupported Array element descriptor: " + owner.getTypeName());
                        return owner;
                    }
                }
                """;
        generated.put(SOURCE, implementation.replace("$reifiedElement.getArrayElementClass()", "arrayElementClass($reifiedElement)"));
    }

    private static void verifyChecked(VerifiedArray checked) {
        var model = checked.declaration();
        var syntax = (Tree.ClassDefinition) checked.unit().compilationUnit().getDeclarations().getFirst();
        verifyOfSize(syntax);
        var list = model.getUnit().getListDeclaration();
        var element = model.getTypeParameters().getFirst().getType();
        var view = model.getType().getSupertype(list);
        require(view != null && view.getTypeArgumentList().getFirst().isExactly(element)
                && model.getMember("rest", null, false) == list.getDirectMember("rest", null, false),
                "checked List parent and inherited rest");
    }

    static Tree.Constructor verifyOfSize(Tree.ClassDefinition syntax) {
        var model = syntax.getDeclarationModel();
        var unit = model.getUnit();
        var element = model.getTypeParameters().getFirst().getType();
        var named = syntax.getClassBody().getStatements().stream().filter(Tree.Constructor.class::isInstance)
                .map(Tree.Constructor.class::cast).filter(constructor -> "ofSize".equals(constructor.getConstructor().getName()))
                .findFirst().orElseThrow();
        var slot = named.getConstructor();
        var inputs = slot.getParameterList().getParameters();
        require(slot.isShared() && slot.isNative() && inputs.size() == 2
                && inputs.getFirst().getType().isExactly(unit.getIntegerType()) && inputs.getLast().getType().isExactly(element)
                && inputs.stream().noneMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced()), "checked ofSize constructor");
        return named;
    }

    private static void verifySetter(VerifiedArray checked) {
        var model = checked.declaration();
        var unit = model.getUnit();
        var element = model.getTypeParameters().getFirst().getType();
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) model.getDirectMember("set", null, false);
        var inputs = method.getFirstParameterList().getParameters();
        require(method.isShared() && method.isNative() && method.isActual() && method.isDeclaredVoid()
                && inputs.size() == 2 && inputs.getFirst().getType().isExactly(unit.getIntegerType())
                && inputs.getLast().getType().isExactly(element)
                && inputs.stream().noneMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced()),
                "checked set method");
    }

    static String operationOmissions(String base) {
        return base.replace("traversal, indexing and rest. The remaining search, range, mutation, callbacks",
                    "traversal, indexing, rest and set. The remaining search, range, callbacks")
                .replace("The JVM owner is available to verified clients. Ceylon calls retain their earlier compiler representation until the public Array linking milestone.",
                    "Exact Float construction, indexed reads and mutation use the verified JVM owner. Other Ceylon Array representations retain their previous boundaries.");
    }

    static String select(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first - 1, last)) + "\n";
    }

    static void verify(ClassLoader loader, boolean operations) throws ReflectiveOperationException {
        var owner = loader.loadClass(OWNER);
        var marker = loader.loadClass(OWNER + "$ofSize_");
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var list = loader.loadClass(LanguageRuntime.LIST);
        var companion = loader.loadClass(ListPrefixRuntimeProduct.OWNER);
        var lookup = MethodHandles.publicLookup();
        lookup.findConstructor(owner, MethodType.methodType(void.class, descriptor, iterable));
        lookup.findConstructor(owner, MethodType.methodType(void.class, descriptor, int.class, Object.class));
        lookup.findConstructor(owner, MethodType.methodType(void.class, descriptor, marker, long.class, Object.class));
        lookup.findStatic(owner, "instanceForFloats", MethodType.methodType(owner, double[].class));
        lookup.findStatic(owner, "instance", MethodType.methodType(owner, float[].class));
        lookup.findStatic(owner, "instance", MethodType.methodType(owner, double[].class));
        lookup.findVirtual(owner, "getSize", MethodType.methodType(long.class));
        lookup.findVirtual(owner, "getEmpty", MethodType.methodType(boolean.class));
        lookup.findVirtual(owner, "getFromFirst", MethodType.methodType(Object.class, long.class));
        lookup.findVirtual(owner, "unsafeItem", MethodType.methodType(Object.class, int.class));
        lookup.findVirtual(owner, "iterator", MethodType.methodType(iterator));
        lookup.findVirtual(owner, "getRest", MethodType.methodType(list));
        lookup.findVirtual(owner, "$ceylon$language$List$impl", MethodType.methodType(companion));
        lookup.findVirtual(owner, "toArray", MethodType.methodType(Object.class));
        lookup.findVirtual(owner, "$getType$", MethodType.methodType(descriptor));
        if (operations) {
            lookup.findVirtual(owner, "set", MethodType.methodType(Object.class, long.class, Object.class));
            lookup.findStatic(owner, "$listedFloats", MethodType.methodType(iterable, java.util.function.DoubleSupplier[].class));
        }
        var constructorName = "org.eclipse.ceylon.compiler.java.metadata.ConstructorName";
        var annotation = java.util.Arrays.stream(marker.getDeclaredAnnotations())
                .filter(candidate -> candidate.annotationType().getName().equals(constructorName)).findFirst().orElseThrow();
        require(list.isAssignableFrom(owner) && iterable.isAssignableFrom(owner)
                && annotation.annotationType() == loader.loadClass(constructorName)
                && annotation.annotationType().getMethod("value").invoke(annotation).equals("ofSize"),
                "Array parents and native constructor marker");
    }

    private static void require(boolean condition, String subject) {
        if (!condition) throw new IllegalStateException("Unexpected checked Array storage projection: " + subject);
    }
}
