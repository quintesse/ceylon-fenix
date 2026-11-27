package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

final class KeyViewsRuntimeProduct {
    static final String SET_SOURCE = "language/src/ceylon/language/Set.ceylon";
    static final String IDENTITY_SOURCE = "language/src/ceylon/language/functions.ceylon";
    static final String CORRESPONDENCE_SOURCE = "language/src/ceylon/language/Correspondence.ceylon";
    static final String BINDINGS = "checked-key-views.tsv";
    static final String RECORD = "META-INF/ceylon-fenix/" + BINDINGS;
    static final String SET = "ceylon.language.Set";
    static final String CATEGORY = "ceylon.language.Category";
    static final String SET_FACTORY = "ceylon.language.set_";
    static final String IDENTITY = "ceylon.language.identity_";
    private static final String ITERABLE_SET = "ceylon.language.IterableSet";
    private static final String MAP_KEYS = "ceylon.language.MapKeys";
    private static final String CORRESPONDENCE_KEYS = "ceylon.language.CorrespondenceKeys";
    private static final String MAP = "ceylon.language.Map";
    private static final String CORRESPONDENCE = "ceylon.language.Correspondence";
    private static final String COLLECTION = "ceylon.language.Collection";
    private static final String ITERABLE = "ceylon.language.Iterable";
    private static final String ITERATOR = "()Lceylon/language/Iterator;";
    private static final String TD = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String STREAM = "Lceylon/language/Iterable;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String UNARY = "(" + OBJECT + ")" + OBJECT;
    private static final String BINARY = "(" + OBJECT.repeat(2) + ")" + OBJECT;
    private static final String CONTAINS = "(" + OBJECT + ")Z";
    static final String FACTORY = "(" + TD + STREAM + CALLABLE + ")Lceylon/language/Set;";
    static final String OMITTED = "(" + TD + STREAM + ")Lceylon/language/Set;";
    static final String IDENTITY_DESC = "(" + TD + OBJECT + ")" + OBJECT;
    static final String MAP_KEYS_DESC = "()Lceylon/language/Set;";
    static final String CORRESPONDENCE_KEYS_DESC = "()Lceylon/language/Category;";

    private final CheckedRuntimeAllocation allocation;
    private final CheckedDeclarationGraph graph;
    private List<CheckedRuntimeAllocation.Contribution> contributions;
    private List<CheckedRuntimeAllocation.ContributionCall> calls;
    private final Tree.AttributeDeclaration mapKeys;
    private final Tree.AttributeDeclaration correspondenceKeys;
    private final Tree.InterfaceDefinition set;
    private final Tree.ClassDefinition iterableSet;
    private final Tree.MethodDeclaration factory;
    private final Tree.MethodDeclaration identity;
    private final Unit unit;
    private Slot mapGetter;
    private Slot correspondenceGetter;
    private Slot setFactory;
    private Slot identitySlot;
    private Slot initialize;
    private Slot projectKey;
    private Slot setSummary;
    private Slot viewMap;
    private Slot viewIterator;
    private Slot storedKeys;
    private Slot choose;
    private CheckedRuntimeAllocation.DefaultArgument defaults;

    private KeyViewsRuntimeProduct(CheckedRuntimeAllocation allocation) {
        this.allocation = allocation;
        graph = allocation.graph();
        unit = graph.unit(SET_SOURCE).unit().compilationUnit().getUnit();
        set = (Tree.InterfaceDefinition) graph.root(unit.getLanguageModuleDeclaration("Set")).syntax();
        iterableSet = (Tree.ClassDefinition) graph.root(unit.getPackage().getDirectMember("IterableSet", null, false)).syntax();
        factory = (Tree.MethodDeclaration) graph.root(unit.getLanguageModuleDeclaration("set")).syntax();
        identity = (Tree.MethodDeclaration) graph.root(unit.getLanguageModuleDeclaration("identity")).syntax();
        mapKeys = (Tree.AttributeDeclaration) syntax(member(unit.getMapDeclaration(), "keys"));
        correspondenceKeys = (Tree.AttributeDeclaration) syntax(member(unit.getCorrespondenceDeclaration(), "keys"));
    }

    static KeyViewsRuntimeProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated) {
        int firstContribution = allocation.contributions().size();
        int firstCall = allocation.contributionCalls().size();
        var product = new KeyViewsRuntimeProduct(allocation);
        product.allocate();
        allocation.publish(CheckedRuntimeAllocation.Writer.KEYS, product.sources(), generated);
        var contributions = allocation.contributions();
        var calls = allocation.contributionCalls();
        product.contributions = List.copyOf(contributions.subList(firstContribution, contributions.size()));
        product.calls = List.copyOf(calls.subList(firstCall, calls.size()));
        return product;
    }

    private Map<String,String> sources() {
        var result = new TreeMap<String, String>();
        result.put(allocation.source(set.getDeclarationModel()), KeyViewsSources.set(
                CheckedEmissionRuntimeProduct.checkedTypeMetadata(set.getDeclarationModel()), defaults.overload().member()));
        result.put(allocation.source(iterableSet.getDeclarationModel()), KeyViewsSources.iterableSet(identitySlot.member(),
                choose.member(), setSummary.member(), storedKeys.member(), viewIterator.member()));
        result.put(allocation.source(factory.getDeclarationModel()), KeyViewsSources.factory(setFactory.member(),
                defaults.overload().member(), defaults.supplier().member()));
        result.put(allocation.source(identity.getDeclarationModel()), KeyViewsSources.identity(identitySlot.member()));
        result.put(source(MAP_KEYS), KeyViewsSources.map(projectKey.member(), viewMap.member(), viewIterator.member(), defaults.overload().member()));
        result.put(source(CORRESPONDENCE_KEYS), KeyViewsSources.correspondence());
        return result;
    }

    private Node syntax(Declaration declaration) {
        return graph.sites(declaration).stream().filter(CheckedDeclarationGraph.Site::executable)
                .findFirst().orElseThrow().syntax();
    }

    private static Declaration member(ClassOrInterface host, String name) {
        var model = host.getDirectMember(name, null, false);
        if (model == null) throw new IllegalStateException("Missing checked keys member " + host.getName() + "." + name);
        return model;
    }

    private Slot method(Node syntax, String owner, String name, String descriptor, String role) {
        return allocation.contribution(syntax, new Slot(owner, name, descriptor), role);
    }

    private static String source(String owner) { return owner.replace('.', '/') + ".java"; }

    private void allocate() {
        var protocol = set.getDeclarationModel();
        var element = protocol.getTypeParameters().getFirst();
        var parent = protocol.getType().getSupertype(unit.getCollectionDeclaration());
        require(element.isCovariant() && element.getDefaultTypeArgument().isObject()
                && element.getSatisfiedTypes().getFirst().isObject()
                && parent.getTypeArgumentList().getFirst().isExactly(element.getType()), set);
        require(mapKeys.getDeclarationModel().getRefinedDeclaration() == correspondenceKeys.getDeclarationModel()
                && mapKeys.getDeclarationModel().getType().getDeclaration() == protocol
                && correspondenceKeys.getDeclarationModel().getType().getDeclaration() == unit.getCategoryDeclaration(), mapKeys);
        for (var node : List.of(set, iterableSet, factory, identity)) {
            var model = node.getDeclarationModel();
            var binary = CheckedRuntimeAllocation.canonicalBinary(model);
            allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.KEYS, binary, source(binary));
        }
        method(set, SET, "<type>", "Lceylon/language/Set;", "checked-owner");
        method(iterableSet, ITERABLE_SET, "<type>", "Lceylon/language/IterableSet;", "checked-owner");
        for (int i = 1; i <= 2; i++) allocation.claimAnonymous(iterableSet.getDeclarationModel(), ITERABLE_SET + "$" + i);
        allocation.claimAnonymous(factory.getDeclarationModel(), SET_FACTORY + "$1");
        allocation.claimContributionOwner(unit.getCorrespondenceDeclaration(), CheckedRuntimeAllocation.Writer.SHARED,
                CORRESPONDENCE, source(CORRESPONDENCE));
        allocation.claimAnchoredOwner(mapKeys, MAP_KEYS, source(MAP_KEYS));
        allocation.claimAnchoredOwner(correspondenceKeys, CORRESPONDENCE_KEYS, source(CORRESPONDENCE_KEYS));
        allocation.claimAnonymous(mapKeys, MAP_KEYS + "$1");

        mapGetter = method(mapKeys, allocation.binary(unit.getMapDeclaration()), "getKeys", MAP_KEYS_DESC, "checked-refinement");
        correspondenceGetter = method(correspondenceKeys, CORRESPONDENCE, "getKeys", CORRESPONDENCE_KEYS_DESC, "checked-default");
        setFactory = method(factory, SET_FACTORY, factory.getDeclarationModel().getName(), FACTORY, "checked-static");
        identitySlot = method(identity, IDENTITY, identity.getDeclarationModel().getName(), IDENTITY_DESC, "checked-static");
        var chooser = (Tree.MethodDeclaration) ((Tree.FunctionalParameterDeclaration) factory.getParameterLists()
                .getFirst().getParameters().getLast()).getTypedDeclaration();
        defaults = allocation.staticDefault(factory.getDeclarationModel(), chooser,
                new Slot(SET_FACTORY, setFactory.member() + "$" + chooser.getDeclarationModel().getName(), "(" + TD + ")" + CALLABLE),
                new Slot(SET_FACTORY, setFactory.member(), OMITTED));
        initialize = method(iterableSet, ITERABLE_SET, "<init>", "(" + TD + STREAM + CALLABLE + ")V", "checked-constructor");
        allocation.checkDerivedInvocation(defaults.overload(), defaults.supplier(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(defaults.overload(), setFactory, Opcode.INVOKESTATIC);
        require(readsFirst(identity), identity);
        require(readsFirst(chooser), chooser);
        link(factory, body(factory), iterableSet.getDeclarationModel(), setFactory, initialize, Opcode.INVOKESPECIAL);

        var mapView = view(mapKeys);
        var baseView = view(correspondenceKeys);
        require(mapView.getTypeModel().getSupertype(protocol) != null
                && baseView.getTypeModel().getSupertype(unit.getCategoryDeclaration()) != null, mapKeys);
        method(mapKeys, MAP_KEYS, "<type>", "Lceylon/language/MapKeys;", "derived-owner");
        method(correspondenceKeys, CORRESPONDENCE_KEYS, "<type>", "Lceylon/language/CorrespondenceKeys;", "derived-owner");
        var mapCtor = method(mapKeys, MAP_KEYS, "<init>", "(Lceylon/language/Map;)V", "derived-constructor");
        var baseCtor = method(correspondenceKeys, CORRESPONDENCE_KEYS, "<init>", "(Lceylon/language/Correspondence;)V", "derived-constructor");
        allocation.checkDerivedInvocation(mapGetter, mapCtor, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(correspondenceGetter, baseCtor, Opcode.INVOKESPECIAL);
        allocateView(mapView, baseView);
        allocateIterableSet();
        allocateProtocol();
    }

    private void allocateView(Tree.ObjectExpression mapView, Tree.ObjectExpression baseView) {
        var m = unit.getMapDeclaration();
        var c = unit.getCorrespondenceDeclaration();
        var stream = unit.getIterableDeclaration();
        var category = new Slot(CORRESPONDENCE_KEYS, "$ceylon$language$Category$impl", "()Lceylon/language/Category$impl;");
        allocation.checkDerivedInvocation(category, new Slot("ceylon.language.Category$impl", "<init>", "(Lceylon/language/Category;)V"),
                Opcode.INVOKESPECIAL);
        for (var name : List.of("containsAny", "containsEvery")) {
            var descriptor = "(" + STREAM + ")Z";
            var forwarding = new Slot(CORRESPONDENCE_KEYS, name, descriptor);
            allocation.checkDerivedInvocation(forwarding, category, Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(forwarding, new Slot("ceylon.language.Category$impl", name, descriptor), Opcode.INVOKEVIRTUAL);
        }
        var contains = refinement(baseView.getClassBody(), "contains");
        var baseContains = method(contains, CORRESPONDENCE_KEYS, "contains", CONTAINS, "checked-shortcut");
        link(contains, body(contains), member(c, "defines"), baseContains, new Slot(CORRESPONDENCE, "defines", CONTAINS), Opcode.INVOKEINTERFACE);
        contains = refinement(mapView.getClassBody(), "contains");
        var mapContains = method(contains, MAP_KEYS, "contains", CONTAINS, "checked-shortcut");
        link(contains, body(contains), member(m, "defines"), mapContains, new Slot(MAP, "defines", CONTAINS), Opcode.INVOKEINTERFACE);
        var iterator = refinement(mapView.getClassBody(), "iterator");
        var viewCursor = method(iterator, MAP_KEYS, "iterator", ITERATOR, "checked-shortcut");
        var cursorCall = (Tree.InvocationExpression) body(iterator);
        var projected = (Tree.InvocationExpression) ((Tree.QualifiedMemberExpression) cursorCall.getPrimary()).getPrimary();
        viewIterator = link(iterator, cursorCall, member(stream, "iterator"), viewCursor, new Slot(ITERABLE, "iterator", ITERATOR), Opcode.INVOKEINTERFACE);
        viewMap = link(iterator, projected, member(stream, "map"), viewCursor,
                new Slot(ITERABLE, "map", "(" + TD + CALLABLE + ")" + STREAM), Opcode.INVOKEINTERFACE);
        var getter = (Tree.QualifiedMemberExpression) ((Tree.ListedArgument) projected.getPositionalArgumentList()
                .getPositionalArguments().getFirst()).getExpression().getTerm();
        require(getter.getStaticMethodReference(), getter);
        projectKey = link(iterator, getter, member(unit.getEntryDeclaration(), "key"), new Slot(MAP_KEYS + "$1", "$call$", UNARY),
                new Slot("ceylon.language.Entry", "getKey", "()" + OBJECT), Opcode.INVOKEVIRTUAL);
        for (var name : List.of("size", "empty")) {
            var refinement = refinement(mapView.getClassBody(), name);
            var target = new Slot(COLLECTION, SourceLibrarySymbols.getter(name), name.equals("size") ? "()J" : "()Z");
            var from = method(refinement, MAP_KEYS, target.member(), target.descriptor(), "checked-shortcut");
            link(refinement, body(refinement), property(body(refinement), name), from, target, Opcode.INVOKEINTERFACE);
        }
        var clone = refinement(mapView.getClassBody(), "clone");
        var copy = method(clone, MAP_KEYS, "$clone", MAP_KEYS_DESC, "checked-shortcut");
        link(clone, body(clone), factory.getDeclarationModel(), copy, defaults.overload(), Opcode.INVOKESTATIC);
    }

    private void allocateIterableSet() {
        var model = iterableSet.getDeclarationModel();
        var values = (Tree.AttributeDeclaration) syntax(member(model, "elements"));
        var summarize = (Tree.InvocationExpression) values.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var stream = unit.getIterableDeclaration();
        setSummary = link(values, summarize, member(stream, "summarize"), initialize,
                allocation.member(member(stream, "summarize")), Opcode.INVOKEINTERFACE);
        var arguments = summarize.getPositionalArgumentList().getPositionalArguments();
        var identityReference = ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
        link(values, identityReference, identity.getDeclarationModel(), new Slot(ITERABLE_SET + "$1", "$call$", UNARY),
                identitySlot, Opcode.INVOKESTATIC);
        var accumulator = (Tree.FunctionArgument) ((Tree.ListedArgument) arguments.getLast()).getExpression().getTerm();
        var arms = (Tree.IfExpression) accumulator.getExpression().getTerm();
        require(arms.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.ExistsCondition e && !e.getNot(), arms);
        choose = link(values, arms.getIfClause().getExpression().getTerm(), member(model, "choosing"),
                new Slot(ITERABLE_SET + "$2", "$call$", BINARY),
                new Slot("ceylon.language.Callable", "$call$", BINARY), Opcode.INVOKEINTERFACE);
        require(arms.getElseClause().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == accumulator.getDeclarationModel().getFirstParameterList().getParameters().getLast().getModel(), arms);
        for (var name : List.of("contains", "iterator", "size", "empty", "clone")) {
            var refinement = refinement(iterableSet.getClassBody(), name);
            var expression = body(refinement);
            var from = switch (name) {
                case "contains" -> method(refinement, ITERABLE_SET, name, CONTAINS, "checked-shortcut");
                case "iterator" -> method(refinement, ITERABLE_SET, name, ITERATOR, "checked-shortcut");
                case "clone" -> method(refinement, ITERABLE_SET, "$clone", MAP_KEYS_DESC, "checked-shortcut");
                default -> method(refinement, ITERABLE_SET, SourceLibrarySymbols.getter(name),
                        name.equals("size") ? "()J" : "()Z", "checked-shortcut");
            };
            switch (name) {
                case "contains" -> link(refinement, expression, member(unit.getMapDeclaration(), "defines"), from,
                        new Slot(MAP, "defines", CONTAINS), Opcode.INVOKEINTERFACE);
                case "iterator" -> {
                    var getter = ((Tree.QualifiedMemberExpression) ((Tree.InvocationExpression) expression).getPrimary()).getPrimary();
                    storedKeys = link(refinement, getter, mapKeys.getDeclarationModel(), from, mapGetter, Opcode.INVOKEINTERFACE);
                    link(refinement, expression, member(stream, "iterator"), from, viewIterator, Opcode.INVOKEINTERFACE);
                }
                case "clone" -> require(expression instanceof Tree.This, expression);
                default -> link(refinement, expression, property(body(refinement), name), from,
                        new Slot(COLLECTION, from.member(), from.descriptor()), Opcode.INVOKEINTERFACE);
            }
        }
    }

    private void allocateProtocol() {
        var model = set.getDeclarationModel();
        var contains = (Tree.MethodDeclaration) syntax(member(model, "contains"));
        var from = method(contains, SET, "contains", CONTAINS, "checked-default");
        link(contains, body(contains), member(unit.getCollectionDeclaration(), "contains"), from,
                new Slot(COLLECTION, "contains", CONTAINS), Opcode.INVOKESPECIAL);
        var clone = (Tree.MethodDeclaration) syntax(member(model, "clone"));
        from = method(clone, SET, "$clone", MAP_KEYS_DESC, "checked-default");
        link(clone, body(clone), factory.getDeclarationModel(), from, defaults.overload(), Opcode.INVOKESTATIC);
        for (var name : List.of("subset", "superset", "equals", "hash")) {
            var original = syntax(member(model, name));
            var descriptor = switch (name) {
                case "equals" -> "(Lceylon/language/Set;Ljava/lang/Object;)Z";
                case "hash" -> "(Lceylon/language/Set;)J";
                default -> "(Lceylon/language/Set;)Z";
            };
            boolean helper = name.equals("equals") || name.equals("hash");
            var method = method(original, SET, helper ? "$" + name + "$" : name, descriptor, "checked-default");
            protocolBody(original, model, name, method);
            if (helper) {
                for (var owner : List.of(MAP_KEYS, ITERABLE_SET))
                    allocation.checkDerivedInvocation(new Slot(owner, name.equals("hash") ? "hashCode" : name,
                            name.equals("hash") ? "()I" : CONTAINS), method, Opcode.INVOKESTATIC);
            }
        }
    }

    private static Declaration property(Tree.Term expression, String name) {
        var read = (Tree.QualifiedMemberExpression) expression;
        var model = read.getDeclaration();
        require(model.getName().equals(name) && model.isClassOrInterfaceMember(), expression);
        return model;
    }

    private void protocolBody(Node original, ClassOrInterface model, String name, Slot from) {
        var block = switch (original) {
            case Tree.MethodDefinition function -> function.getBlock();
            case Tree.AttributeGetterDefinition getter -> getter.getBlock();
            default -> throw new IllegalStateException("Unsupported original Set body " + original);
        };
        var first = block.getStatements().getFirst();
        if (name.equals("hash")) {
            require(first instanceof Tree.AttributeDeclaration && block.getStatements().size() == 3, original);
            var loop = (Tree.ForStatement) block.getStatements().get(1);
            var addition = (Tree.AddAssignOp) ((Tree.ExpressionStatement) loop.getForClause().getBlock()
                    .getStatements().getFirst()).getExpression().getTerm();
            var access = (Tree.QualifiedMemberExpression) addition.getRightTerm();
            link(original, access, member(unit.getObjectDeclaration(), "hash"), from,
                    new Slot("java.lang.Object", "hashCode", "()I"), Opcode.INVOKEVIRTUAL);
        } else {
            Tree.ForStatement loop;
            if (name.equals("equals")) {
                var guard = (Tree.IfStatement) first;
                var tests = guard.getIfClause().getConditionList().getConditions();
                require(tests.size() == 2 && tests.getFirst() instanceof Tree.IsCondition, guard);
                var sizeTest = (Tree.EqualOp) ((Tree.BooleanCondition) tests.getLast()).getExpression().getTerm();
                var size = (Tree.QualifiedMemberExpression) sizeTest.getLeftTerm();
                link(original, size, property(size, "size"), from, new Slot(COLLECTION, "getSize", "()J"), Opcode.INVOKEINTERFACE);
                loop = (Tree.ForStatement) guard.getIfClause().getBlock().getStatements().getFirst();
                require(block.getStatements().size() == 2 && block.getStatements().getLast() instanceof Tree.Return, original);
            } else {
                loop = (Tree.ForStatement) first;
                require(block.getStatements().size() == 1, original);
            }
            var test = (Tree.IfStatement) loop.getForClause().getBlock().getStatements().getFirst();
            var negation = (Tree.NotOp) ((Tree.BooleanCondition) test.getIfClause().getConditionList().getConditions()
                    .getFirst()).getExpression().getTerm();
            var checked = negation.getTerm();
            require((name.equals("superset") ? checked instanceof Tree.InvocationExpression : checked instanceof Tree.InOp)
                    && loop.getElseClause() != null && test.getIfClause().getBlock().getStatements().getFirst() instanceof Tree.Return,
                    checked);
            link(original, checked, member(model, "contains"), from, new Slot(SET, "contains", CONTAINS), Opcode.INVOKEINTERFACE);
        }
        allocation.checkDerivedInvocation(from, new Slot(ITERABLE, "iterator", ITERATOR), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(from, new Slot("ceylon.language.Iterator", "next", "()" + OBJECT), Opcode.INVOKEINTERFACE);
    }

    private Slot link(Node anchor, Node expression, Declaration model, Slot from, Slot target, Opcode opcode) {
        return allocation.contributionCall(anchor, expression, model, from, target, opcode).target();
    }

    private static Tree.ObjectExpression view(Tree.AttributeDeclaration getter) {
        return (Tree.ObjectExpression) getter.getSpecifierOrInitializerExpression().getExpression().getTerm();
    }

    private static Tree.SpecifierStatement refinement(Tree.ClassBody body, String name) {
        return body.getStatements().stream().filter(Tree.SpecifierStatement.class::isInstance)
                .map(Tree.SpecifierStatement.class::cast).filter(node -> node.getRefinement() && node.getDeclaration().getName().equals(name))
                .findFirst().orElseThrow();
    }

    private static Tree.Term body(Tree.MethodDeclaration method) {
        return method.getSpecifierExpression().getExpression().getTerm();
    }

    private static Tree.Term body(Tree.SpecifierStatement refinement) {
        return refinement.getSpecifierExpression().getExpression().getTerm();
    }

    private static boolean readsFirst(Tree.MethodDeclaration method) {
        return body(method) instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == method.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
    }

    private static void require(boolean condition, Node syntax) {
        if (!condition) throw new IllegalStateException(syntax.getUnit().getFullPath() + ":" + syntax.getToken().getLine()
                + ": unexpected original keys or Set body");
    }

    String mapGetter() {
        return "    @Override default Set<Key> " + mapGetter.member() + "() { return new MapKeys<>(this); }";
    }

    String correspondenceGetter() {
        return "    default Category<Key> " + correspondenceGetter.member() + "() { return new CorrespondenceKeys<>(this); }";
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        var lines = new StringBuilder("kind\tsource\tline\tdeclaration\towner\tmember\tdescriptor\topcode\n");
        for (var item : contributions) {
            var method = CheckedOrderingRuntimeProduct.verify(classes, models, item.slot());
            row(lines, item.role(), item.syntax(), item.declaration().getQualifiedNameString(), item.slot(), "");
            if (method != null) method.findAttribute(Attributes.signature()).ifPresent(signature ->
                    row(lines, "jvm-signature", item.syntax(), signature.signature().stringValue(), item.slot(), ""));
            for (var edge : item.signature().stream().filter(edge -> edge.kind() == CheckedDeclarationGraph.EdgeKind.BOUND
                    || edge.kind() == CheckedDeclarationGraph.EdgeKind.SATISFIES
                    || edge.kind() == CheckedDeclarationGraph.EdgeKind.REFINES).toList())
                row(lines, "checked-signature-edge", item.syntax(), edge.kind() + " " + edge.target().getQualifiedNameString(), item.slot(), "");
            for (var link : allocation.derivedInvocations(item.slot()))
                row(lines, "checked-derived-invoke", item.syntax(), item.declaration().getQualifiedNameString(), link.slot(), link.opcode().name());
        }
        for (var call : calls) {
            row(lines, "checked-invoke", call.syntax(), call.declaration().getQualifiedNameString(), call.target(), call.opcode().name());
            if (call.reference() != null)
                row(lines, "checked-applied-call", call.syntax(), call.reference().getFullType().asString(), call.from(), call.opcode().name());
        }
        for (var name : List.of("union", "intersection", "complement", "exclusiveUnion", "distinct", "defaultNullElements"))
            omitted(lines, syntax(member(set.getDeclarationModel(), name)));
        var empty = graph.root(unit.getLanguageModuleDeclaration("emptySet"));
        omitted(lines, empty.syntax());
        var anonymous = ((Tree.ObjectDefinition) empty.syntax()).getAnonymousClass();
        for (var site : graph.sites()) if (site.declaration().getContainer() == anonymous)
            row(lines, "omitted-specialization", site.syntax(), site.declaration().getName(), new Slot("", "", ""), "");
        var path = classes.resolve(RECORD);
        Files.createDirectories(path.getParent());
        Files.writeString(path, lines, StandardCharsets.UTF_8);
    }

    private static void omitted(StringBuilder lines, Node syntax) {
        var name = syntax instanceof Tree.Declaration declaration ? declaration.getDeclarationModel().getName()
                : ((Tree.SpecifierStatement) syntax).getDeclaration().getName();
        row(lines, "omitted", syntax, name, new Slot("", "", ""), "");
    }

    private static void row(StringBuilder lines, String kind, Node syntax, String name, Slot slot, String opcode) {
        lines.append(kind).append('\t').append(syntax.getUnit().getFullPath()).append('\t').append(syntax.getToken().getLine())
                .append('\t').append(name).append('\t').append(slot.owner()).append('\t').append(slot.member())
                .append('\t').append(slot.descriptor()).append('\t').append(opcode).append('\n');
    }
}
