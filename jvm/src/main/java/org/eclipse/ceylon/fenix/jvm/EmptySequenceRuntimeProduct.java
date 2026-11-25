package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** The public JVM projection of the original empty sequence and its cursor. */
final class EmptySequenceRuntimeProduct {
    static final String BINDINGS = "empty-sequence-bindings.tsv";
    private static final String OMISSIONS = """
            List, Sequential and Empty outside size, indexed lookup, rest and iterator	The projection retains the public slots used by the shared Empty witness
            List defaults for size, rest and iterator	The bounded projection uses the checked Empty refinements; nonempty List execution is outside this product
            Other collection parents and refinements, and sequence reification	Full collection dispatch, %s, Ranged and String/List remain open
            emptyIterator.string and collection documentation and annotations	The cursor projects next; the native Callable metadata is retained unchanged
            """;

    private EmptySequenceRuntimeProduct() {}

    static String omissions(boolean tuple, boolean fixedUnaryCallable) {
        return OMISSIONS.formatted(tuple ? "general Tuple shapes" : "Tuple") + (fixedUnaryCallable ? "" : """
                Callable capture, invocation from Ceylon and logical descriptor arity	The native overloads link at their original JVM signatures; AbstractCallable and descriptor application remain open
                """);
    }

    static String emit(VerifiedSequences checked, Map<String, String> generated, boolean stringInput, boolean listPrefix) {
        var list = checked.list().declaration();
        var seq = checked.sequential().declaration();
        var empty = checked.empty().declaration();
        var unit = empty.getUnit();
        var element = list.getTypeParameters().getFirst();
        require(list == unit.getListDeclaration() && seq == unit.getSequentialDeclaration()
                && empty == unit.getEmptyDeclaration() && element.isCovariant()
                && seq.getTypeParameters().getFirst().isCovariant()
                && seq.getType().getSupertype(list).isExactly(list.appliedType(null,
                        List.of(seq.getTypeParameters().getFirst().getType())))
                && empty.getType().getSupertype(seq).isExactly(unit.getSequentialType(unit.getNothingType())),
                "List, Sequential and Empty applications");

        var size = (Value) list.getDirectMember("size", null, false);
        var rest = (Value) list.getDirectMember("rest", null, false);
        var iterator = (Function) list.getDirectMember("iterator", null, false);
        var indexed = (Function) list.getDirectMember("getFromFirst", null, false);
        var get = checked.listGet().getDeclarationModel();
        var index = get.getFirstParameterList().getParameters().getFirst().getName();
        var cursor = unit.getIteratorDeclaration();
        require(size.isShared() && size.getType().isExactly(unit.getIntegerType())
                && rest.isShared() && rest.getType().isExactly(list.getType())
                && iterator.isShared() && iterator.getType().isExactly(cursor.appliedType(null, List.of(element.getType())))
                && indexed.isShared() && indexed.isFormal() && indexed.getType().isExactly(get.getType())
                && indexed.getFirstParameterList().getParameters().getFirst().getType().isExactly(unit.getIntegerType()),
                "List slots");
        var seqSize = (Value) seq.getDirectMember(size.getName(), null, false);
        var seqRest = (Value) seq.getDirectMember(rest.getName(), null, false);
        require(seqSize.isShared() && seqSize.isFormal() && seqSize.getType().isExactly(size.getType())
                && seqRest.isShared() && seqRest.isFormal() && seqRest.getType().isExactly(seq.getType()), "Sequential slots");

        var elementName = element.getName();
        var seqElement = seq.getTypeParameters().getFirst().getName();
        var body = new StringBuilder("package ceylon.language;\npublic interface ").append(list.getName())
                .append('<').append(elementName).append("> {\n");
        emitSlot(body, false, "long", getter(size), "", null);
        emitSlot(body, false, list.getName() + "<" + elementName + ">", getter(rest), "", null);
        emitSlot(body, false, cursor.getName() + "<" + elementName + ">", iterator.getName(), "", null);
        emitSlot(body, false, elementName, indexed.getName(), "long " + index, null);
        // VerifiedSequences checks the original List.get delegation and its argument identity.
        emitSlot(body, false, elementName, get.getName(), "long " + index, indexed.getName() + "(" + index + ")");
        if (listPrefix) body.append(ListPrefixRuntimeProduct.emit(checked, generated));
        put(generated, list.getName(), body);

        body = new StringBuilder("package ceylon.language;\npublic interface ").append(seq.getName())
                .append('<').append(seqElement).append("> extends ").append(list.getName()).append('<').append(seqElement).append("> {\n");
        emitSlot(body, true, "long", getter(seqSize), "", null);
        emitSlot(body, true, seq.getName() + "<" + seqElement + ">", getter(seqRest), "", null);
        put(generated, seq.getName(), body);

        var emptyValue = checked.emptyObject().syntax().getDeclarationModel();
        var iteratorValue = checked.emptyIterator().syntax().getDeclarationModel();
        var next = checked.emptyIterator().bodies().getFirst();
        var nextModel = (Function) VerifiedSequences.declaration(next);
        require(emptyValue == unit.getLanguageModuleDeclaration(emptyValue.getName()) && emptyValue.isShared()
                && ((Tree.ObjectDefinition) checked.emptyObject().syntax()).getClassBody().getStatements().isEmpty()
                && checked.emptyObject().declaration().getType().getSupertype(empty).isExactly(empty.getType())
                && iteratorValue == unit.getLanguageModuleDeclaration(iteratorValue.getName()) && iteratorValue.isShared()
                && checked.emptyIterator().declaration().getType().getSupertype(cursor)
                        .isExactly(cursor.appliedType(null, List.of(unit.getNothingType())))
                && nextModel.getRefinedDeclaration() == cursor.getDirectMember("next", null, false)
                && nextModel.getType().isExactly(((TypeDeclaration) unit.getLanguageModuleDeclaration("Finished")).getType()),
                "empty and emptyIterator singletons");

        require(empty.getCaseTypes().size() == 1
                && empty.getCaseTypes().getFirst().getDeclaration() == checked.emptyObject().declaration(), "Empty enumerated case");
        body = new StringBuilder("package ceylon.language;\npublic sealed interface ").append(empty.getName())
                .append(" extends ").append(seq.getName()).append("<java.lang.Void>")
                .append(stringInput ? ", Iterable<java.lang.Void, Null> permits " : " permits ")
                .append(emptyValue.getName()).append("_ {\n");
        var selectedSize = checkedBody(checked.empty(), size.getName());
        var selectedIndexed = checkedBody(checked.empty(), indexed.getName());
        var selectedRest = checkedBody(checked.empty(), rest.getName());
        var selectedIterator = checkedBody(checked.empty(), iterator.getName());
        require(term(selectedSize).getTypeModel().isExactly(unit.getIntegerType())
                && term(selectedIndexed) instanceof Tree.BaseMemberExpression nil && nil.getDeclaration() == unit.getNullValueDeclaration()
                && term(selectedRest) instanceof Tree.This
                && term(selectedIterator) instanceof Tree.BaseMemberExpression open && open.getDeclaration() == iteratorValue,
                "Empty selected bodies");
        emitSlot(body, true, "long", getter((Value) VerifiedSequences.declaration(selectedSize)), "", render(term(selectedSize)));
        var emptyGet = (Function) VerifiedSequences.declaration(selectedIndexed);
        emitSlot(body, true, "java.lang.Void", emptyGet.getName(), "long "
                + emptyGet.getFirstParameterList().getParameters().getFirst().getName(), render(term(selectedIndexed)));
        emitSlot(body, true, empty.getName(), getter((Value) VerifiedSequences.declaration(selectedRest)), "", render(term(selectedRest)));
        var iteratorType = cursor.getName() + "<java.lang.Void>";
        emitSlot(body, true, iteratorType, VerifiedSequences.declaration(selectedIterator).getName(), "", render(term(selectedIterator)));
        if (stringInput) {
            var syntax = (Tree.MethodDeclaration) checkedBody(checked.empty(), "map");
            var map = syntax.getDeclarationModel();
            require(map.isActual() && map.getRefinedDeclaration() == unit.getIterableDeclaration().getDirectMember("map", null, false)
                    && term(syntax) instanceof Tree.This && map.getType().isExactly(empty.getType()), "Empty.map refinement");
            body.append("""
                        @Override
                        @SuppressWarnings("unchecked")
                        default <Result> Iterable<Result, Null> map(
                                org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor resultType,
                                Callable<? extends Result> collecting) {
                            // Empty has no elements, which makes the Ceylon Nothing view valid for every Result.
                            return (Iterable<Result, Null>) (Iterable<?, Null>) this;
                        }
                    """);
        }
        put(generated, empty.getName(), body);

        singleton(generated, emptyValue.getName(), empty.getName(), empty.getName(), "");
        require(term(next) instanceof Tree.BaseMemberExpression finished
                && finished.getDeclaration() == unit.getLanguageModuleDeclaration("finished"), "emptyIterator.next body");
        singleton(generated, iteratorValue.getName(), iteratorType, iteratorType,
                "    @Override public java.lang.Object " + nextModel.getName() + "() { return " + render(term(next)) + "; }\n");

        return """
                source\tselection\towner\tmember\tdescriptor
                language/src/ceylon/language/List.ceylon\tpublic slots through the Empty refinements\tceylon.language.List\tgetSize,getRest,iterator,getFromFirst\t()J,()Lceylon/language/List;,()Lceylon/language/Iterator;,(J)Ljava/lang/Object;
                language/src/ceylon/language/List.ceylon\tchecked delegation to getFromFirst\tceylon.language.List\tget\t(J)Ljava/lang/Object;
                language/src/ceylon/language/Sequential.ceylon\tformal slots\tceylon.language.Sequential\tgetSize,getRest\t()J,()Lceylon/language/Sequential;
                language/src/ceylon/language/Empty.ceylon\tchecked refinements\tceylon.language.Empty\tgetSize,getRest,iterator,getFromFirst\t()J,()Lceylon/language/Empty;,()Lceylon/language/Iterator;,(J)Ljava/lang/Void;
                language/src/ceylon/language/Empty.ceylon\tchecked object\tceylon.language.empty_\tget_\t()Lceylon/language/Empty;
                language/src/ceylon/language/Empty.ceylon\tchecked empty iterator body\tceylon.language.emptyIterator_\tnext\t()Ljava/lang/Object;
                language/runtime/ceylon/language/Callable.java\tunchanged native source\tceylon.language.Callable\tall 15 overloads\tclassfile and generic signatures retained
                """;
    }

    private static void emitSlot(StringBuilder body, boolean override, String type, String name, String arguments, String value) {
        body.append("    ");
        if (override) body.append("@Override ");
        if (value != null) body.append("default ");
        body.append(type).append(' ').append(name).append('(').append(arguments).append(')');
        body.append(value == null ? ";\n" : " { return " + value + "; }\n");
    }

    private static void put(Map<String, String> generated, String name, StringBuilder body) {
        generated.put("ceylon/language/" + name + ".java", body.append("}\n").toString());
    }

    private static void singleton(Map<String, String> generated, String name, String parent, String result, String members) {
        var owner = name + "_";
        generated.put("ceylon/language/" + owner + ".java", """
                package ceylon.language;
                public final class %s implements %s {
                    private static final %s INSTANCE = new %s();
                    private %s() {}
                    public static %s get_() { return INSTANCE; }
                %s}
                """.formatted(owner, parent, owner, owner, owner, result, members));
    }

    private static String getter(TypedDeclaration model) { return SourceLibrarySymbols.getter(model.getName()); }

    private static Tree.Statement checkedBody(VerifiedSequences.Owner owner, String name) {
        return owner.bodies().stream().filter(body -> VerifiedSequences.declaration(body).getName().equals(name))
                .findFirst().orElseThrow();
    }

    private static Tree.Term term(Tree.Statement body) {
        return switch (body) {
            case Tree.AttributeDeclaration attribute -> attribute.getSpecifierOrInitializerExpression().getExpression().getTerm();
            case Tree.MethodDeclaration method -> method.getSpecifierExpression().getExpression().getTerm();
            case Tree.SpecifierStatement refinement -> refinement.getSpecifierExpression().getExpression().getTerm();
            default -> throw new IllegalStateException("Unexpected Empty body: " + body);
        };
    }

    private static String render(Tree.Term term) {
        return switch (term) {
            case Tree.This ignored -> "this";
            case Tree.NaturalLiteral number -> Long.parseLong(number.getText()) + "L";
            case Tree.BaseMemberExpression read -> read.getDeclaration() == read.getUnit().getNullValueDeclaration()
                    ? "null" : read.getDeclaration().getName() + "_.get_()";
            default -> throw new IllegalStateException("Unexpected Empty expression: " + term);
        };
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var sequence = loader.loadClass(LanguageRuntime.SEQUENTIAL);
        var list = loader.loadClass(LanguageRuntime.LIST);
        var empty = loader.loadClass(LanguageRuntime.EMPTY);
        var cursor = loader.loadClass(LanguageRuntime.ITERATOR);
        var emptyOwner = loader.loadClass(LanguageRuntime.EMPTY_SINGLETON);
        var cursorOwner = loader.loadClass(LanguageRuntime.EMPTY_ITERATOR);
        var finishedOwner = loader.loadClass(LanguageRuntime.SINGLETON);
        var value = emptyOwner.getMethod("get_").invoke(null);
        var iterator = list.getMethod("iterator").invoke(value);
        var finished = finishedOwner.getMethod("get_").invoke(null);
        var next = cursor.getMethod("next");
        require(list.isAssignableFrom(sequence) && sequence.isAssignableFrom(empty) && empty.isInstance(value)
                && empty.isSealed() && Arrays.equals(empty.getPermittedSubclasses(), new Class<?>[] {emptyOwner})
                && emptyOwner.getMethod("get_").invoke(null) == value && sequence.getMethod("getRest").invoke(value) == value
                && list.getMethod("getRest").invoke(value) == value && list.getMethod("get", long.class).invoke(value, 0L) == null
                && list.getMethod("getFromFirst", long.class).invoke(value, 0L) == null
                && sequence.getMethod("getSize").invoke(value).equals(0L)
                && cursorOwner.getMethod("get_").invoke(null) == iterator
                && next.invoke(iterator) == finished && next.invoke(iterator) == finished, "empty sequence linkage");
        verifyCallable(loader.loadClass(LanguageRuntime.CALLABLE), sequence);
    }

    private static void verifyCallable(Class<?> callable, Class<?> sequence) throws ReflectiveOperationException {
        var variables = callable.getTypeParameters();
        require(variables.length == 1 && variables[0].getName().equals("Return")
                && Arrays.equals(variables[0].getBounds(), new Type[] {Object.class})
                && callable.getDeclaredMethods().length == 15, "native Callable declaration");
        for (int arity = 0; arity <= 3; arity++) {
            var fixed = new Class<?>[arity];
            Arrays.fill(fixed, Object.class);
            callableMethod(callable.getDeclaredMethod("$call$", fixed), variables[0], false, null);
            callableMethod(callable.getDeclaredMethod("$callvariadic$", fixed), variables[0], false, null);
            var trailing = Arrays.copyOf(fixed, arity + 1);
            trailing[arity] = sequence;
            callableMethod(callable.getDeclaredMethod("$callvariadic$", trailing), variables[0], false, sequence);
        }
        callableMethod(callable.getDeclaredMethod("$call$", Object[].class), variables[0], true, null);
        callableMethod(callable.getDeclaredMethod("$callvariadic$", Object[].class), variables[0], true, null);
        callableMethod(callable.getDeclaredMethod("$getVariadicParameterIndex$"), short.class, false, null);
    }

    private static void callableMethod(Method method, Type result, boolean varargs, Class<?> sequence) {
        int flags = method.getModifiers();
        require(Modifier.isPublic(flags) && Modifier.isAbstract(flags) && !method.isBridge() && !method.isSynthetic()
                && method.getTypeParameters().length == 0 && method.isVarArgs() == varargs
                && method.getReturnType() == (result == short.class ? short.class : Object.class)
                && method.getGenericReturnType().equals(result), method.toString());
        var parameters = method.getGenericParameterTypes();
        int ordinary = parameters.length - (sequence == null ? 0 : 1);
        for (int i = 0; i < ordinary; i++)
            require(parameters[i] == (varargs ? Object[].class : Object.class), method.toString());
        if (sequence != null) {
            require(parameters[ordinary] instanceof ParameterizedType applied && applied.getRawType() == sequence
                    && applied.getActualTypeArguments().length == 1
                    && applied.getActualTypeArguments()[0] instanceof WildcardType wildcard
                    && wildcard.getLowerBounds().length == 0 && Arrays.equals(wildcard.getUpperBounds(), new Type[] {Object.class}),
                    method.toString());
        }
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected empty sequence runtime binding: " + location);
    }
}
