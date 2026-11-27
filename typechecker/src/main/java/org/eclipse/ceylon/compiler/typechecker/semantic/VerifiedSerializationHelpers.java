package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedPlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked syntax and platform identities for the selected JVM serialization helpers. */
public final class VerifiedSerializationHelpers {
    public static final String MAP = "language/src/ceylon/language/serialization/NativeMap.ceylon";
    public static final String DEQUE = "language/src/ceylon/language/serialization/NativeDeque.ceylon";
    public static final String BASES = "language/src/ceylon/language/impl/bases.ceylon";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String HASH_MAP = "java.util.HashMap";
    private static final String JAVA_DEQUE = "java.util.Deque";
    private static final String JAVA_ITERATOR = "java.util.Iterator";

    public record View(SelectedDeclaration getter, SelectedDeclaration iterator, SelectedDeclaration next,
                       int viewLine, int cursorLine, String element, SelectedPlatformUse collection,
                       SelectedPlatformUse open, SelectedPlatformUse hasNext, SelectedPlatformUse pull) {}
    public record MapBody(SelectedDeclaration owner, SelectedDeclaration field, SelectedDeclaration put,
                          SelectedDeclaration get, SelectedDeclaration contains, SelectedDeclaration size,
                          SelectedDeclaration string, Tree.QualifiedMemberExpression stringUse,
                          SelectedPlatformUse constructor, SelectedPlatformUse store, SelectedPlatformUse lookup,
                          SelectedPlatformUse containsKey, SelectedPlatformUse mapSize, View items, View keys) {}
    public record DequeBody(SelectedDeclaration owner, SelectedDeclaration field, SelectedDeclaration front,
                            SelectedDeclaration back, SelectedDeclaration pop, SelectedDeclaration empty,
                            SelectedDeclaration string, Tree.QualifiedMemberExpression stringUse,
                            SelectedPlatformUse constructor, SelectedPlatformUse addFirst, SelectedPlatformUse addLast,
                            SelectedPlatformUse poll, SelectedPlatformUse isEmpty) {}
    public record Bodies(SelectedDeclaration base, SelectedDeclaration baseIterator, MapBody map, DequeBody deque,
                         List<SelectedPlatformUse> platformUses) {}

    private VerifiedSerializationHelpers() {}

    public static Bodies verify(UnitResult map, UnitResult deque, UnitResult bases) {
        var base = base(bases, "BaseIterable", "Iterable", List.of("Element", "Absent"), 11);
        var baseIterator = base(bases, "BaseIterator", "Iterator", List.of("Element"), 17);
        var mapBody = map(map, base.declaration().getDeclarationModel(), baseIterator.declaration().getDeclarationModel());
        var dequeBody = deque(deque);
        var uses = new ArrayList<>(List.of(mapBody.constructor(), mapBody.store(), mapBody.lookup(), mapBody.containsKey(),
                mapBody.mapSize(), dequeBody.constructor(), dequeBody.addFirst(), dequeBody.addLast(), dequeBody.poll(), dequeBody.isEmpty()));
        for (var view : List.of(mapBody.items(), mapBody.keys()))
            uses.addAll(List.of(view.collection(), view.open(), view.hasNext(), view.pull()));
        require(uses.size() == map.selectedPlatformUses().size() + deque.selectedPlatformUses().size(),
                mapBody.owner().declaration(), "all selected Java use sites");
        return new Bodies(base, baseIterator, mapBody, dequeBody, List.copyOf(uses));
    }

    private static SelectedDeclaration base(UnitResult source, String name, String protocol, List<String> parameters, int line) {
        var site = source.selectedDeclarations().stream().filter(candidate -> candidate.branch().topLevel()
                && candidate.branch().name().equals(name)).findFirst().orElseThrow();
        var node = (Tree.ClassDefinition) site.declaration();
        var declaration = node.getDeclarationModel();
        var unit = node.getUnit();
        var types = declaration.getTypeParameters();
        require(site.branch().line() == line && site.header() == null && declaration.isShared() && declaration.isAbstract()
                && declaration.getExtendedType().isExactly(unit.getObjectType())
                && types.stream().map(Declaration::getName).toList().equals(parameters)
                && types.stream().noneMatch(type -> type.isCovariant() || type.isContravariant())
                && declaration.getSatisfiedTypes().size() == 1
                && declaration.getSatisfiedTypes().getFirst().getDeclaration() == unit.getLanguageModuleDeclaration(protocol)
                && sameArguments(declaration.getSatisfiedTypes().getFirst(), types.stream().map(type -> type.getType()).toList())
                && node.getParameterList().getParameters().isEmpty() && node.getClassBody().getStatements().isEmpty(),
                node, "checked abstract " + protocol + " base");
        if (parameters.size() == 2)
            require(types.getLast().getSatisfiedTypes().size() == 1
                    && types.getLast().getSatisfiedTypes().getFirst().isExactly(unit.getNullType()), node, "Absent satisfies Null");
        return site;
    }

    private static MapBody map(UnitResult source, Declaration base, Declaration baseIterator) {
        var owner = owner(source, "NativeMap", 28, 17, List.of("Key", "Element"));
        var node = (Tree.ClassDefinition) owner.declaration();
        var unit = node.getUnit();
        var types = node.getDeclarationModel().getTypeParameters();
        var key = types.getFirst().getType();
        var element = types.getLast().getType();
        var field = member(source, owner, "m", 34, 0);
        var storage = (Tree.AttributeDeclaration) field.declaration();
        var storageModel = storage.getDeclarationModel();
        require(!storageModel.isShared() && !storageModel.isVariable() && sameArguments(storageModel.getType(), List.of(key, element)),
                storage, "private invariant map backing field");
        var initialize = invocation(storage.getSpecifierOrInitializerExpression().getExpression().getTerm());
        var constructor = platform(source, initialize.getPrimary(), HASH_MAP, "<init>", "()V", 34, HASH_MAP, false);
        require(arguments(initialize).isEmpty() && initialize.getTypeModel().isExactly(storageModel.getType()),
                initialize, "fresh zero-argument HashMap<Key,Element>");

        var put = member(source, owner, "put", 36, 19);
        var get = member(source, owner, "get", 40, 18);
        var contains = member(source, owner, "contains", 44, 20);
        var size = member(source, owner, "size", 48, 23);
        var string = member(source, owner, "string", 91, 24);
        var storeBody = (Tree.ExpressionStatement) only(block(put));
        var store = invocation(storeBody.getExpression().getTerm());
        var lookup = invocation(returned(block(get)));
        var membership = invocation(returned(block(contains)));
        var count = invocation(returned(block(size)));
        var putParameters = parameters(put, List.of(key, element));
        var getParameter = parameters(get, List.of(key)).getFirst();
        var containsParameter = parameters(contains, List.of(key)).getFirst();
        var putArgs = arguments(store);
        require(putArgs.size() == 2 && reads(putArgs.getFirst(), putParameters.getFirst())
                && reads(putArgs.getLast(), putParameters.getLast()), store, "discarded put with original key and value");
        mapKeyArgument(lookup, getParameter, unit);
        mapKeyArgument(membership, containsParameter, unit);
        require(arguments(count).isEmpty() && count.getTypeModel().isExactly(unit.getIntegerType())
                && ((Tree.AttributeGetterDefinition) size.declaration()).getDeclarationModel().getType().isExactly(unit.getIntegerType()),
                count, "size with Ceylon Integer result");
        var items = view(source, member(source, owner, "items", 52, 22), storageModel,
                base, baseIterator, element, "Element", "values", "Collection", 56);
        var keys = view(source, member(source, owner, "keys", 72, 21), storageModel,
                base, baseIterator, key, "Key", "keySet", "Set", 76);
        return new MapBody(owner, field, put, get, contains, size, string, stringRead(string, storageModel),
                constructor, call(source, store, storageModel, HASH_MAP, "put", "(" + OBJECT + OBJECT + ")" + OBJECT, 37, true),
                call(source, lookup, storageModel, HASH_MAP, "get", "(" + OBJECT + ")" + OBJECT, 41, true),
                call(source, membership, storageModel, HASH_MAP, "containsKey", "(" + OBJECT + ")Z", 45, false),
                call(source, count, storageModel, HASH_MAP, "size", "()I", 49, false), items, keys);
    }

    private static DequeBody deque(UnitResult source) {
        var owner = owner(source, "NativeDeque", 19, 11, List.of());
        var unit = owner.declaration().getUnit();
        var field = member(source, owner, "deque", 25, 0);
        var storage = (Tree.AttributeDeclaration) field.declaration();
        var storageModel = storage.getDeclarationModel();
        var initialize = invocation(storage.getSpecifierOrInitializerExpression().getExpression().getTerm());
        var constructor = platform(source, initialize.getPrimary(), "java.util.ArrayDeque", "<init>", "()V", 25, "java.util.ArrayDeque", false);
        require(!storageModel.isShared() && !storageModel.isVariable() && arguments(initialize).isEmpty()
                && storageModel.getType().getDeclaration().getQualifiedNameString().equals("java.util::Deque")
                && sameArguments(storageModel.getType(), List.of(unit.getAnythingType()))
                && storageModel.getType().isExactly(initialize.getTypeModel().getSupertype(storageModel.getType().getDeclaration())),
                initialize, "fresh ArrayDeque through Deque<Anything>");
        var front = member(source, owner, "pushFront", 26, 12);
        var back = member(source, owner, "pushBack", 29, 13);
        var pop = member(source, owner, "popFront", 32, 14);
        var empty = member(source, owner, "empty", 35, 15);
        var string = member(source, owner, "string", 38, 16);
        var addFirst = push(front, unit);
        var addLast = push(back, unit);
        var poll = invocation(returned(block(pop)));
        var isEmpty = memberRead(returned(block(empty)), storageModel);
        require(arguments(poll).isEmpty() && parameters(pop, List.of()).isEmpty()
                && isEmpty.getTypeModel().isExactly(unit.getBooleanType()), poll, "empty and poll preserve the deque carrier");
        return new DequeBody(owner, field, front, back, pop, empty, string, stringRead(string, storageModel), constructor,
                call(source, addFirst, storageModel, JAVA_DEQUE, "addFirst", "(" + OBJECT + ")V", 27, false),
                call(source, addLast, storageModel, JAVA_DEQUE, "addLast", "(" + OBJECT + ")V", 30, false),
                call(source, poll, storageModel, JAVA_DEQUE, "pollFirst", "()" + OBJECT, 33, true),
                platform(source, isEmpty, JAVA_DEQUE, "isEmpty", "()Z", 36, "java.util.Collection", true));
    }

    private static View view(UnitResult source, SelectedDeclaration getter, Declaration storage, Declaration base,
                             Declaration baseIterator, Type type, String parameter, String collection, String javaView, int line) {
        var unit = getter.declaration().getUnit();
        var object = object(returned(block(getter)), base, List.of(type, unit.getNullType()), line - 3);
        var iterator = (Tree.MethodDefinition) only(object.getClassBody());
        var statements = iterator.getBlock().getStatements();
        require(statements.size() == 2 && iterator.getDeclarationModel().isActual()
                && iterator.getParameterLists().getFirst().getParameters().isEmpty(), iterator, "fresh cursor after Java iterator acquisition");
        var capture = (Tree.AttributeDeclaration) statements.getFirst();
        var open = invocation(capture.getSpecifierOrInitializerExpression().getExpression().getTerm());
        var member = (Tree.QualifiedMemberExpression) open.getPrimary();
        var read = invocation(member.getPrimary());
        require(arguments(open).isEmpty() && arguments(read).isEmpty()
                && sameArguments(read.getTypeModel(), List.of(type)) && sameArguments(open.getTypeModel(), List.of(type))
                && open.getTypeModel().isExactly(capture.getDeclarationModel().getType()), open, "checked Java iterator type argument");
        var cursor = object(returned(statements.getLast()), baseIterator, List.of(type), line + 1);
        var next = (Tree.MethodDefinition) only(cursor.getClassBody());
        require(next.getDeclarationModel().isActual() && next.getParameterLists().getFirst().getParameters().isEmpty(),
                next, "checked cursor next refinement");
        var nextBody = (Tree.IfStatement) only(next.getBlock());
        var condition = nextBody.getIfClause().getConditionList().getConditions();
        require(condition.size() == 1, nextBody, "single cursor availability guard");
        var test = invocation(((Tree.BooleanCondition) condition.getFirst()).getExpression().getTerm());
        var pull = invocation(returned(nextBody.getIfClause().getBlock()));
        var finish = returned(nextBody.getElseClause().getBlock());
        require(arguments(test).isEmpty() && arguments(pull).isEmpty() && pull.getTypeModel().isExactly(type)
                && reads(finish, unit.getLanguageModuleDeclaration("finished")), nextBody, "checked pull or canonical Finished");
        return new View(getter, site(source, iterator), site(source, next), line - 3, line + 1, parameter,
                call(source, read, storage, HASH_MAP, collection, "()Ljava/util/" + javaView + ";", line, true),
                platform(source, member, "java.util." + javaView, "iterator", "()Ljava/util/Iterator;", line, "java.util." + javaView, false),
                call(source, test, capture.getDeclarationModel(), JAVA_ITERATOR, "hasNext", "()Z", line + 4, false),
                call(source, pull, capture.getDeclarationModel(), JAVA_ITERATOR, "next", "()" + OBJECT, line + 5, true));
    }

    private static Tree.ObjectExpression object(Tree.Term term, Declaration base, List<Type> arguments, int line) {
        var object = (Tree.ObjectExpression) term;
        var model = object.getAnonymousClass();
        require(object.getToken().getLine() == line && model.getExtendedType().getDeclaration() == base
                && sameArguments(model.getExtendedType(), arguments) && model.getSatisfiedTypes().size() == 1
                && model.getSatisfiedTypes().getFirst().isExactly(object.getUnit().getIdentifiableType()),
                object, "selected identifiable object and descriptor arguments");
        return object;
    }

    private static SelectedDeclaration owner(UnitResult source, String name, int line, int header, List<String> parameters) {
        var selected = source.selectedDeclarations().stream().filter(site -> site.branch().topLevel()
                && site.branch().name().equals(name)).findFirst().orElseThrow();
        var node = (Tree.ClassDefinition) selected.declaration();
        var model = node.getDeclarationModel();
        require(!model.isShared() && !selected.header().getDeclarationModel().isShared()
                && node.getUnit().getPackage().getNameAsString().equals("ceylon.language.serialization")
                && node.getUnit().getPackage().isShared()
                && model.getTypeParameters().stream().map(Declaration::getName).toList().equals(parameters)
                && model.getTypeParameters().stream().noneMatch(type -> type.isCovariant() || type.isContravariant())
                && node.getParameterList().getParameters().isEmpty()
                && ((Tree.ClassDefinition) selected.header()).getParameterList().getParameters().isEmpty()
                && selected.branch().line() == line && selected.branch().headerLine() == header
                && selected.branch().declaredBackend() == BackendSelection.JVM, node, "native header and JVM owner");
        return selected;
    }

    private static SelectedDeclaration member(UnitResult source, SelectedDeclaration owner, String name, int line, int header) {
        var body = ((Tree.ClassDefinition) owner.declaration()).getClassBody().getStatements();
        var selected = source.selectedDeclarations().stream().filter(site -> site.branch().name().equals(name)
                && body.contains(site.declaration())).findFirst().orElseThrow();
        require(selected.branch().line() == line && selected.branch().headerLine() == header
                && (header == 0 ? selected.header() == null
                    : selected.header() != null && selected.declaration().getDeclarationModel().isShared()
                       && selected.header().getDeclarationModel().isShared()
                       && ((Tree.ClassDefinition) owner.header()).getClassBody().getStatements().contains(selected.header())),
                selected.declaration(), "verified owner member and native header");
        return selected;
    }

    private static SelectedDeclaration site(UnitResult source, Tree.Declaration node) {
        return source.selectedDeclarations().stream().filter(site -> site.declaration() == node).findFirst().orElseThrow();
    }

    private static Tree.QualifiedMemberExpression stringRead(SelectedDeclaration declaration, Declaration storage) {
        var read = memberRead(returned(block(declaration)), storage);
        var unit = read.getUnit();
        require(read.getDeclaration() == unit.getObjectDeclaration().getDirectMember("string", null, false)
                && read.getTypeModel().isExactly(unit.getStringType()), read, "original Object.string receiver");
        return read;
    }

    private static Tree.InvocationExpression push(SelectedDeclaration declaration, Unit unit) {
        var call = invocation(((Tree.ExpressionStatement) only(block(declaration))).getExpression().getTerm());
        require(arguments(call).size() == 1 && reads(arguments(call).getFirst(),
                parameters(declaration, List.of(unit.getAnythingType())).getFirst()), call, "push original element");
        return call;
    }

    private static void mapKeyArgument(Tree.InvocationExpression invocation, Declaration parameter, Unit unit) {
        var argument = arguments(invocation);
        require(argument.size() == 1 && argument.getFirst() instanceof Tree.OfOp upcast
                && upcast.getType().getTypeModel().isExactly(unit.getOptionalType(unit.getObjectType()))
                && reads(upcast.getTerm(), parameter), invocation, "original key through Object? boundary");
    }

    private static SelectedPlatformUse call(UnitResult source, Tree.InvocationExpression invocation, Declaration receiver,
                                            String owner, String name, String descriptor, int line, boolean nullable) {
        return platform(source, memberRead(invocation.getPrimary(), receiver), owner, name, descriptor, line, owner, false, nullable);
    }

    private static SelectedPlatformUse platform(UnitResult source, Tree.Term expression, String owner, String name,
                                                String descriptor, int line, String declaring, boolean property) {
        return platform(source, expression, owner, name, descriptor, line, declaring, property, false);
    }

    private static SelectedPlatformUse platform(UnitResult source, Tree.Term expression, String owner, String name,
                                                String descriptor, int line, String declaring, boolean property, boolean nullable) {
        var selected = source.selectedPlatformUses().stream().filter(site -> site.expression() == expression)
                .findFirst().orElseThrow();
        var use = selected.use();
        var member = use.member();
        require(use.line() == line && member.key().equals(new Key(owner, name, descriptor))
                && member.declaringOwner().equals(declaring) && !member.isStatic() && !member.field() && member.property() == property
                && use.classLocation().equals("jrt:/java.base/" + owner.replace('.', '/') + ".class"),
                expression, "verified Java receiver and member " + owner + "." + name);
        if (nullable) require(selected.expression().getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed
                && typed.hasUncheckedNullType(), expression, "unchecked Java nullable result");
        return selected;
    }

    private static boolean sameArguments(Type type, List<Type> expected) {
        var actual = type.getTypeArgumentList();
        return actual.size() == expected.size() && java.util.stream.IntStream.range(0, actual.size())
                .allMatch(index -> actual.get(index).isExactly(expected.get(index)));
    }

    private static List<Declaration> parameters(SelectedDeclaration selected, List<Type> expected) {
        var node = (Tree.MethodDefinition) selected.declaration();
        var parameters = node.getDeclarationModel().getFirstParameterList().getParameters();
        require(parameters.size() == expected.size() && java.util.stream.IntStream.range(0, parameters.size())
                .allMatch(index -> parameters.get(index).getType().isExactly(expected.get(index))), node, "checked parameter carriers");
        return parameters.stream().map(parameter -> (Declaration) parameter.getModel()).toList();
    }

    private static Tree.QualifiedMemberExpression memberRead(Tree.Term term, Declaration receiver) {
        var member = (Tree.QualifiedMemberExpression) term;
        require(member.getMemberOperator() instanceof Tree.MemberOp && reads(member.getPrimary(), receiver),
                member, "original receiver " + receiver.getName());
        return member;
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static Tree.InvocationExpression invocation(Tree.Term term) { return (Tree.InvocationExpression) term; }

    private static List<Tree.Term> arguments(Tree.InvocationExpression invocation) {
        require(invocation.getNamedArgumentList() == null && invocation.getPositionalArgumentList() != null,
                invocation, "original positional call");
        return invocation.getPositionalArgumentList().getPositionalArguments().stream()
                .map(argument -> ((Tree.ListedArgument) argument).getExpression().getTerm()).toList();
    }

    private static Tree.Block block(SelectedDeclaration declaration) {
        return switch (declaration.declaration()) {
            case Tree.MethodDefinition method -> method.getBlock();
            case Tree.AttributeGetterDefinition getter -> getter.getBlock();
            default -> throw new IllegalStateException("Unexpected " + declaration.branch().name());
        };
    }

    private static Tree.Statement only(Tree.Body body) {
        require(body.getStatements().size() == 1, body, "single selected statement");
        return body.getStatements().getFirst();
    }

    private static Tree.Term returned(Tree.Body body) { return returned(only(body)); }
    private static Tree.Term returned(Tree.Statement statement) { return ((Tree.Return) statement).getExpression().getTerm(); }

    private static void require(boolean condition, Node node, String detail) {
        if (!condition) throw new IllegalStateException("Unexpected checked serialization projection at "
                + node.getUnit().getFilename() + ":" + node.getToken().getLine() + ": " + detail);
    }
}
