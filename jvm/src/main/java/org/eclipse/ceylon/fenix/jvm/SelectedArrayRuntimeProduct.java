package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.FloatArrayRuntimeProduct.select;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Scope;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Native Array storage linked to the selected checked List tail. */
final class SelectedArrayRuntimeProduct {
    static final String ARRAY_SOURCE = "language/src/ceylon/language/Array.ceylon";
    static final String LIST_SOURCE = "language/src/ceylon/language/List.ceylon";
    static final String BINDINGS = "nullable-array-bindings.tsv";
    static final String OMISSIONS = """
            Other Array element descriptors and factories	The iterable constructor admits Integer|Null reference storage. Eight static factories alias Java primitive arrays. The five Ceylon-boxed views and other constructors remain open.
            Other Array parents and operations	The selected owner supplies size, empty, indexing, iteration, set through IndexedCorrespondenceMutator, live List rest, first and immutable sequence snapshots. Native measure and directional spans copy the selected reference or primitive storage. Other operations, parents and metadata remain open.
            Array application lowering	Separate JVM consumers call the native owner. Ordinary Ceylon application compilation continues to use its existing collection representation.
            """;
    private static final String ARRAY = FloatArrayRuntimeProduct.OWNER;
    private static final String LIST = LanguageRuntime.LIST;
    private static final String COMPANION = ListPrefixRuntimeProduct.OWNER;
    private static final String SUBLIST = COMPANION + "$Sublist";
    private static final String CURSOR = SUBLIST + "$Cursor";
    private static final String INDEXED = "(J)Ljava/lang/Object;";
    private static final String REST = "()Lceylon/language/List;";
    private static final String ITERATOR = "()Lceylon/language/Iterator;";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String CONSTRUCTOR = "(" + DESCRIPTOR + "Lceylon/language/Iterable;)V";
    static final String SET = "(JLjava/lang/Object;)Ljava/lang/Object;";

    record Emission(Map<Branch, Binding> branches, String bindings) {}

    private SelectedArrayRuntimeProduct() {}

    static Emission emit(VerifiedLanguageSourceSet.Result selection, String nativePath, byte[] original,
                         CheckedEmissionRuntimeProduct.ArrayRefinement refinement,
                         Map<String, String> generated) {
        var arrayUnit = unit(selection, ARRAY_SOURCE);
        var listUnit = unit(selection, LIST_SOURCE);
        var array = (Tree.ClassDefinition) arrayUnit.unit().compilationUnit().getDeclarations().getFirst();
        var list = (Tree.InterfaceDefinition) listUnit.unit().compilationUnit().getDeclarations().getFirst();
        var model = array.getDeclarationModel();
        var unit = model.getUnit();
        var listModel = list.getDeclarationModel();
        var element = model.getTypeParameters().getFirst().getType();
        var listType = model.getType().getSupertype(listModel);
        require(arrayUnit.javaCounterparts().equals(List.of(nativePath)) && model.isNative() && model.isFinal()
                && listModel == unit.getListDeclaration() && listType != null
                && listType.isExactly(listModel.appliedType(null, List.of(element)))
                && model.getMember("rest", null, false) == member(listModel, "rest"), "native Array and inherited List rest");
        var constructor = model.getDefaultConstructor();
        var parameters = constructor.getParameterList().getParameters();
        require(constructor.isShared() && constructor.isNative() && parameters.size() == 1
                && parameters.getFirst().getType().isExactly(unit.getIterableType(element))
                && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced(), "iterable constructor");
        var size = (TypedDeclaration) member(model, "size");
        var empty = (TypedDeclaration) member(model, "empty");
        var indexed = (Function) member(model, "getFromFirst");
        var iterator = (Function) member(model, "iterator");
        var set = (Function) member(model, "set");
        var first = (TypedDeclaration) member(model, "first");
        var sequence = (Function) member(model, "sequence");
        require(List.of(size, empty, indexed, iterator, set, first, sequence).stream()
                .allMatch(slot -> slot.isNative() && slot.isShared() && slot.isActual())
                && size.getType().isExactly(unit.getIntegerType()) && empty.getType().isExactly(unit.getBooleanType())
                && indexed.getType().isExactly(unit.getOptionalType(element))
                && parameterTypes(indexed).equals(List.of(unit.getIntegerType()))
                && iterator.getType().isExactly(unit.getIteratorDeclaration().appliedType(null, List.of(element)))
                && parameterTypes(iterator).isEmpty() && set.isDeclaredVoid()
                && parameterTypes(set).equals(List.of(unit.getIntegerType(), element))
                && first.getType().isExactly(unit.getOptionalType(element))
                && sequence.getType().isUnion() && sequence.getType().getCaseTypes().size() == 2
                && sequence.getType().getCaseTypes().stream().anyMatch(type -> type.isExactly(unit.getEmptyType()))
                && sequence.getType().getCaseTypes().stream().anyMatch(type -> type.isExactly(unit.getSequenceType(element)))
                && parameterTypes(sequence).isEmpty(), "native storage and snapshot slots");

        FloatIndexedRuntimeProduct.emitSelectedTail(list, generated);
        generated.put(FloatArrayRuntimeProduct.SOURCE, extract(original, refinement.javaParent()));

        var outputs = new IdentityHashMap<Branch, Binding>();
        bind(outputs, arrayUnit, model, ARRAY, "<type>", "Lceylon/language/Array;");
        var initializer = arrayUnit.selectedDeclarations().stream()
                .filter(site -> site.declaration() instanceof Tree.Constructor syntax && syntax.getConstructor() == constructor)
                .findFirst().orElseThrow();
        outputs.put(initializer.branch(), new Binding(ARRAY, "<init>", CONSTRUCTOR));
        bind(outputs, arrayUnit, size, ARRAY, "getSize", "()J");
        bind(outputs, arrayUnit, empty, ARRAY, "getEmpty", "()Z");
        bind(outputs, arrayUnit, indexed, ARRAY, "getFromFirst", INDEXED);
        bind(outputs, arrayUnit, iterator, ARRAY, "iterator", ITERATOR);
        bind(outputs, arrayUnit, set, ARRAY, "set", SET);
        bind(outputs, arrayUnit, first, ARRAY, "getFirst", "()Ljava/lang/Object;");
        bind(outputs, arrayUnit, sequence, ARRAY, "sequence", "()Lceylon/language/Sequential;");
        bind(outputs, listUnit, member(listModel, "rest"), COMPANION, "getRest", REST);
        bind(outputs, listUnit, member(listModel, "getElement"), COMPANION, "getElement", INDEXED);
        bind(outputs, listUnit, member(listModel, "Sublist"), SUBLIST, "<type>", "Lceylon/language/List$impl$Sublist;");
        return new Emission(outputs, """
                source\tlines\towner\tmember\tdescriptor\tselection
                %1$s\t116-122,160-178,270-275,278,280-290,305,395-402,405,407-414,475-486,488\t%2$s\t<init>\t%3$s\tNative Iterable, sized List and Array copy routes; closed Integer|Null component selection
                %1$s\t604-607,611-612,702-703\t%2$s\t<init>\t(%4$sLjava/lang/Object;)V\tRetain the element descriptor, reference storage and size
                %1$s\t1058-1066\t%2$s\tgetEmpty,getSize\t()Z,()J\tNative Array bounds
                %1$s\t1225-1252,1269-1273\t%2$s\tgetFromFirst,unsafeItem\t(J)Ljava/lang/Object;,(I)Ljava/lang/Object;\tNative indexed reference reads
                %1$s\t1133-1157,1202-1205\t%2$s\titerator\t%5$s\tNative BaseIterator cursor with canonical Finished
                %1$s\t1401-1434\t%2$s\tset\t%6$s\tReference write and native bounds assertions
                %1$s\t1671-1674,2110-2114\t%2$s\ttoArray,$getType$\t()Ljava/lang/Object;,()%4$s\tNative storage and nominal reification
                %1$s\t2747-2751,2774-2777\t%2$s\t$ceylon$language$List$impl,getRest\t()Lceylon/language/List$impl;,%7$s\tNative dispatch to the generated companion
                %8$s\t131-132\t%9$s\tgetRest\t%7$s\tTwo size reads, captured bounds and canonical Empty
                %8$s\t674-678\t%10$s\t<init>\t(Lceylon/language/List$impl;JJ)V\tAssert and capture the inclusive bounds
                %8$s\t683,685\t%10$s\tgetSize,getLastIndex\t()J,()Lceylon/language/Integer;\tChecked size and last index
                %8$s\t687-688\t%10$s\tgetRest\t%7$s\tNested sibling view of the same List
                %8$s\t693-696\t%10$s\tgetFromFirst\t%12$s\tRelative index into the original List
                %8$s\t698-705\t%10$s\titerator\t%5$s\tFresh indexed cursor over the original List
                %8$s\t698-705\t%11$s\tnext\t()Ljava/lang/Object;\tFresh cursor calls the checked outer getElement and returns canonical Finished
                %8$s\t102-110,703\t%9$s\tgetElement\t%12$s\tOuter indexed read with the checked null assertion
                callable/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java\t\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor\tcontainsNull\t()Z\tNull admission for the existing selected nominal and union carriers
                """.formatted(nativePath, ARRAY, CONSTRUCTOR, DESCRIPTOR, ITERATOR, SET, REST, LIST_SOURCE,
                COMPANION, SUBLIST, CURSOR, INDEXED));
    }

    private static List<org.eclipse.ceylon.model.typechecker.model.Type> parameterTypes(Function function) {
        return function.getFirstParameterList().getParameters().stream().map(parameter -> parameter.getType()).toList();
    }

    static UnitResult unit(VerifiedLanguageSourceSet.Result selection, String source) {
        return selection.units().stream().filter(unit -> unit.unit().sourceName().equals(source)).findFirst().orElseThrow();
    }

    private static Declaration member(Scope owner, String name) {
        return owner.getDirectMember(name, null, false);
    }

    static void bind(Map<Branch, Binding> outputs, UnitResult unit, Declaration declaration,
                     String owner, String member, String descriptor) {
        bind(outputs, unit, declaration, new Binding(owner, member, descriptor));
    }

    static void bind(Map<Branch, Binding> outputs, UnitResult unit, Declaration declaration, Binding binding) {
        var site = unit.selectedDeclarations().stream().filter(candidate -> candidate.declaration().getDeclarationModel() == declaration)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing collection linkage selection: " + declaration));
        outputs.put(site.branch(), binding);
    }

    private static String extract(byte[] original, String checkedParent) {
        var lines = new String(original, StandardCharsets.UTF_8).lines().toList();
        require(lines.get(69).contains(checkedParent.substring(checkedParent.lastIndexOf('.') + 1)),
                "selected checked parent on the original native class");
        // Retain the native reference branches and the three constructor routes.
        var iterable = select(lines, 160, 178)
                .replace("        if (elements instanceof List)", "        var clazz = arrayElementClass($reifiedElement);\n        if (elements instanceof List)")
                + select(lines, 270, 275).indent(-4) + select(lines, 278, 278);
        var list = select(lines, 280, 290) + select(lines, 305, 305)
                + select(lines, 395, 402).indent(-4) + select(lines, 405, 405);
        var copy = select(lines, 407, 414) + select(lines, 475, 486).indent(-4) + select(lines, 488, 488);
        var storage = select(lines, 604, 612) + select(lines, 619, 619) + select(lines, 692, 694) + select(lines, 701, 703);
        var index = select(lines, 1225, 1236) + select(lines, 1249, 1252)
                + select(lines, 1268, 1273) + select(lines, 1286, 1308) + select(lines, 1311, 1314);
        var set = select(lines, 1401, 1417) + select(lines, 1430, 1434)
                + select(lines, 1589, 1614) + select(lines, 1618, 1621);
        var rest = (select(lines, 2747, 2751).replace("@Override @Ignore", "@Ignore")
                + select(lines, 2774, 2777)).replace("<? extends Element>", "<Element>");
        var copyArray = select(lines, 1629, 1669);
        var snapshot = select(lines, 1997, 1997) + select(lines, 1999, 2009);
        var span = select(lines, 857, 991);
        var measure = select(lines, 994, 1049);
        var types = """
                    private enum ArrayType {
                        JavaLong, JavaDouble, JavaInteger, JavaByte, JavaBoolean, JavaCharacter, JavaShort, JavaFloat, Other
                    }
                """ + select(lines, 2504, 2510).replace("getArrayElementClass()", "getKlass()")
                + select(lines, 2514, 2516).replace("else if", "if") + select(lines, 2520, 2522)
                + select(lines, 2526, 2528) + select(lines, 2532, 2534) + select(lines, 2538, 2549) + select(lines, 2556, 2559);
        return (select(lines, 1, 10) + """
                import java.util.ArrayList;
                import java.util.Arrays;
                import static java.lang.System.arraycopy;
                import static java.util.Arrays.copyOfRange;
                import static org.eclipse.ceylon.compiler.java.Util.toInt;
                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
                import org.eclipse.ceylon.compiler.java.metadata.Class;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Name;
                import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                """ + select(lines, 57, 59) + """
                public final class Array<Element> implements List<Element>, Iterable<Element, Null>,
                        ReifiedType, java.io.Serializable, %s {
                    private static final long serialVersionUID = 8612707712992151156L;
                    private static final TypeDescriptor NULLABLE_INTEGER =
                            TypeDescriptor.union(TypeDescriptor.klass(Integer.class), TypeDescriptor.klass(Null.class));

                    private static java.lang.Class<?> arrayElementClass(TypeDescriptor element) {
                        if (!NULLABLE_INTEGER.equals(element))
                            throw new IllegalArgumentException("Array requires the Integer|Null element descriptor");
                        return Integer.class;
                    }
                """.formatted(checkedParent) + select(lines, 75, 75) + select(lines, 86, 88) + select(lines, 101, 106)
                + select(lines, 116, 122) + iterable + list + copy + storage + select(lines, 726, 804) + types
                + select(lines, 1058, 1060) + select(lines, 1062, 1062) + select(lines, 1064, 1066)
                + select(lines, 1133, 1157) + select(lines, 1202, 1205) + index + set
                + copyArray + select(lines, 1909, 1917) + snapshot
                + select(lines, 1671, 1674) + select(lines, 2110, 2114) + rest
                + select(lines, 77, 77).stripTrailing() + "\n"
                + select(lines, 847, 849) + select(lines, 852, 854) + span + measure + "}\n")
                .replace("$reifiedElement.getArrayElementClass()", "arrayElementClass($reifiedElement)");
    }

    static byte[] withNullAdmission(byte[] original) {
        return new String(original, StandardCharsets.UTF_8).replace("    public Class<?> getKlass()", """
                    public boolean containsNull() {
                        return owner == Null.class || owner == null && components.stream().anyMatch(TypeDescriptor::containsNull);
                    }

                    public Class<?> getKlass()""").getBytes(StandardCharsets.UTF_8);
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(ARRAY);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var list = loader.loadClass(LIST);
        var companion = loader.loadClass(COMPANION);
        var sublist = loader.loadClass(SUBLIST);
        var cursor = loader.loadClass(CURSOR);
        var lookup = MethodHandles.publicLookup();
        lookup.findConstructor(owner, MethodType.methodType(void.class, descriptor, iterable));
        lookup.findVirtual(owner, "getSize", MethodType.methodType(long.class));
        lookup.findVirtual(owner, "getEmpty", MethodType.methodType(boolean.class));
        lookup.findVirtual(owner, "getFromFirst", MethodType.methodType(Object.class, long.class));
        lookup.findVirtual(owner, "unsafeItem", MethodType.methodType(Object.class, int.class));
        lookup.findVirtual(owner, "set", MethodType.methodType(Object.class, long.class, Object.class));
        lookup.findVirtual(owner, "iterator", MethodType.methodType(iterator));
        lookup.findVirtual(owner, "toArray", MethodType.methodType(Object.class));
        lookup.findVirtual(owner, "$getType$", MethodType.methodType(descriptor));
        lookup.findVirtual(owner, "$ceylon$language$List$impl", MethodType.methodType(companion));
        lookup.findVirtual(owner, "getRest", MethodType.methodType(list));
        var integer = loader.loadClass(LanguageRuntime.INTEGER);
        lookup.findVirtual(owner, "measure", MethodType.methodType(owner, integer, long.class));
        lookup.findVirtual(owner, "span", MethodType.methodType(owner, integer, integer));
        for (var method : List.of("spanFrom", "spanTo"))
            lookup.findVirtual(owner, method, MethodType.methodType(owner, integer));
        lookup.findVirtual(companion, "getRest", MethodType.methodType(list));
        lookup.findVirtual(descriptor, "containsNull", MethodType.methodType(boolean.class));
        require(list.isAssignableFrom(owner) && iterable.isAssignableFrom(owner)
                && list.isAssignableFrom(sublist) && iterable.isAssignableFrom(sublist)
                && iterator.isAssignableFrom(cursor)
                && sublist.getDeclaredMethod("getRest").getReturnType() == list
                && sublist.getDeclaredMethod("iterator").getReturnType() == iterator
                && sublist.getDeclaredMethod("getSize").getReturnType() == long.class
                && sublist.getDeclaredMethod("getFromFirst", long.class).getReturnType() == Object.class
                && cursor.getDeclaredMethod("next").getReturnType() == Object.class,
                "published List slots and nested owner contracts");
    }

    private static void require(boolean condition, String subject) {
        if (!condition) throw new IllegalStateException("Unexpected checked selected Array projection: " + subject);
    }
}
