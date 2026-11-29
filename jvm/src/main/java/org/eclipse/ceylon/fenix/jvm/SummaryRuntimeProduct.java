package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedSummaryBody.unsupported;

/** Checked member contributions and the independent owners of the eager hash collection. */
final class SummaryRuntimeProduct implements CheckedSummaryBody.Host {
    static final String BINDINGS = "checked-summary-map.tsv";
    static final String RECORD = "META-INF/ceylon-fenix/" + BINDINGS;
    static final String ITERABLE = "language/src/ceylon/language/Iterable.ceylon";
    static final String MAP = "language/src/ceylon/language/Map.ceylon";
    private static final String ARRAY = "language/src/ceylon/language/Array.ceylon";
    private static final String TYPES = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String SUMMARY = "ceylon.language.Summary";
    private static final String GROUP = "ceylon.language.GroupEntry";
    private static final String MAP_HOLDER = "ceylon.language.map_";
    private static final String ONE = "(Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String TWO = "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String SUMMARY_CONSTRUCTOR = "(" + TYPES.repeat(3) + "Lceylon/language/Iterable;" + CALLABLE.repeat(2) + ")V";
    static final String SUMMARIZE = "(" + TYPES.repeat(3) + CALLABLE.repeat(2) + ")Lceylon/language/Map;";
    static final String FACTORY = "(" + TYPES.repeat(2) + "Lceylon/language/Iterable;" + CALLABLE + ")Lceylon/language/Map;";
    static final String DEFAULT_FACTORY = "(" + TYPES.repeat(2) + "Lceylon/language/Iterable;)Lceylon/language/Map;";

    private final CheckedRuntimeAllocation allocation;
    private final CheckedDeclarationGraph graph;
    private final Tree.ClassDefinition group;
    private final Tree.ClassDefinition summary;
    private final Tree.MethodDeclaration summarize;
    private final Tree.MethodDeclaration map;
    private final Tree.MethodDeclaration clone;
    private final Tree.Constructor size;
    private final Set<Declaration> callbacks = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    private Slot bodySlot;
    private List<CheckedRuntimeAllocation.Contribution> contributions;
    private List<CheckedRuntimeAllocation.ContributionCall> calls;

    private SummaryRuntimeProduct(CheckedRuntimeAllocation allocation) {
        this.allocation = allocation;
        graph = allocation.graph();
        var models = graph.unit(ITERABLE).unit().compilationUnit().getUnit();
        group = (Tree.ClassDefinition) graph.root(models.getPackage().getDirectMember("GroupEntry", null, false)).syntax();
        summary = (Tree.ClassDefinition) graph.root(models.getPackage().getDirectMember("Summary", null, false)).syntax();
        var iterable = models.getIterableDeclaration();
        var mapType = models.getMapDeclaration();
        summarize = (Tree.MethodDeclaration) syntax(iterable.getDirectMember("summarize", null, false));
        map = (Tree.MethodDeclaration) graph.root(models.getLanguageModuleDeclaration("map")).syntax();
        clone = (Tree.MethodDeclaration) syntax(mapType.getDirectMember("clone", null, false));
        size = FloatArrayRuntimeProduct.verifyOfSize((Tree.ClassDefinition) graph.root(models.getArrayDeclaration()).syntax());
        var formals = summary.getDeclarationModel().getParameterList().getParameters();
        for (var formal : formals) if (formal.getModel() instanceof Function) callbacks.add(formal.getModel());
        if (callbacks.size() != 2 || summary.getDeclarationModel().getType().getSupertype(mapType) == null
                || summarize.getDeclarationModel().getTypeParameters().getFirst().getSatisfiedTypes().stream().noneMatch(type -> type.isObject())
                || !map.getDeclarationModel().getTypeParameters().getFirst().getSatisfiedTypes().getFirst().isObject())
            throw unsupported(summary);
        verifyDelegation();
    }

    static SummaryRuntimeProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated) {
        var product = new SummaryRuntimeProduct(allocation);
        product.allocate();
        var ownSources = new java.util.TreeMap<String, String>();
        ownSources.put(allocation.source(product.groupEntry()), product.emitGroupEntry());
        ownSources.put(allocation.source(product.summary()), product.emitSummary());
        ownSources.put(allocation.source(product.map.getDeclarationModel()), product.emitMap());
        allocation.publish(CheckedRuntimeAllocation.Writer.SUMMARY, ownSources, generated);
        generated.compute("ceylon/language/Iterable.java", (path, prior) -> {
            int close = prior.indexOf("\n}\n");
            if (close < 0) throw new IllegalStateException("Missing selected Iterable writer");
            return prior.substring(0, close) + """

                        default <Group,Result> Map<Group,Result> %s(
                                org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor element,
                                org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor group,
                                org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor result,
                                Callable<? extends Group> grouping, Callable<? extends Result> accumulating) {
                            return new Summary<>(element, group, result, this, grouping, accumulating);
                        }
                    """.stripTrailing().formatted(allocation.slot(product.summarize).member()) + prior.substring(close);
        });
        product.contributions = allocation.contributions();
        product.calls = allocation.contributionCalls();
        return product;
    }

    private Node syntax(Declaration model) {
        return graph.sites(model).stream().filter(CheckedDeclarationGraph.Site::executable).findFirst().orElseThrow().syntax();
    }

    @Override public Class groupEntry() { return group.getDeclarationModel(); }
    Class summary() { return summary.getDeclarationModel(); }
    @Override public Declaration ofSize() { return size.getDeclarationModel(); }
    @Override public boolean ownsMember(Declaration model) {
        return model.getContainer() == summary() || model.getContainer() == groupEntry();
    }
    @Override public boolean isCallback(Declaration model) { return callbacks.contains(model); }

    private void verifyDelegation() {
        if (!(summarize.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression summaryCall)
                || !(summaryCall.getPrimary() instanceof Tree.BaseTypeExpression constructor)
                || constructor.getDeclaration() != summary()
                || !(clone.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression cloneCall)
                || !(cloneCall.getPrimary() instanceof Tree.MemberOrTypeExpression callee) || callee.getDeclaration() != map.getDeclarationModel()
                || !(CheckedArguments.singleListed(cloneCall).getTerm() instanceof Tree.This))
            throw unsupported(summarize);
        var checked = CheckedArguments.written(summaryCall, summary().getParameterList().getParameters());
        if (checked == null || checked.size() != 3 || !(checked.firstEntry().getValue().getTerm() instanceof Tree.This))
            throw unsupported(summaryCall);
        var arguments = List.copyOf(checked.values());
        var parameters = summarize.getDeclarationModel().getFirstParameterList().getParameters();
        for (int i = 0; i < parameters.size(); i++)
            if (!(arguments.get(i + 1).getTerm() instanceof Tree.BaseMemberExpression ref)
                    || ref.getDeclaration() != parameters.get(i).getModel()) throw unsupported(summaryCall);
    }

    private void allocate() {
        for (var owner : List.of(groupEntry(), summary(), map.getDeclarationModel())) {
            var binary = CheckedRuntimeAllocation.canonicalBinary(owner);
            allocation.claimContributionOwner(owner, CheckedRuntimeAllocation.Writer.SUMMARY, binary, binary.replace('.', '/') + ".java");
        }
        allocation.claimAnonymous(summary(), SUMMARY + "$1");
        for (int i = 1; i <= 3; i++) allocation.claimAnonymous(map.getDeclarationModel(), MAP_HOLDER + "$" + i);
        var unit = summarize.getUnit();
        for (var owner : List.of(unit.getIterableDeclaration(), unit.getMapDeclaration(), unit.getArrayDeclaration())) {
            var binary = CheckedRuntimeAllocation.canonicalBinary(owner);
            allocation.claimContributionOwner(owner, CheckedRuntimeAllocation.Writer.SHARED, binary, binary.replace('.', '/') + ".java");
        }
        allocation.claimContributionOwner(unit.getArrayDeclaration(), CheckedRuntimeAllocation.Writer.SHARED,
                "ceylon.language.Array$ofSize_", "ceylon/language/Array.java");
        allocation.contribution(group, new Slot(GROUP, "<type>", "Lceylon/language/GroupEntry;"), "checked-owner");
        allocation.contribution(summary, new Slot(SUMMARY, "<type>", "Lceylon/language/Summary;"), "checked-owner");
        var constructor = allocation.contribution(summary, new Slot(SUMMARY, "<init>", SUMMARY_CONSTRUCTOR), "checked-constructor");
        allocation.contribution(summarize, new Slot("ceylon.language.Iterable", summarize.getDeclarationModel().getName(), SUMMARIZE),
                "checked-default");
        var cloneSlot = allocation.contribution(clone, new Slot("ceylon.language.Map", "$" + clone.getDeclarationModel().getName(),
                "()Lceylon/language/Map;"), "checked-default");
        var model = map.getDeclarationModel();
        var factory = allocation.contribution(map, new Slot(MAP_HOLDER, model.getName(), FACTORY), "checked-static");
        allocation.contribution(size, new Slot("ceylon.language.Array", "<init>", "(" + TYPES + "Lceylon/language/Array$ofSize_;J" + OBJECT + ")V"),
                "native-constructor");
        var choosing = chooser();
        var defaultName = factory.member() + "$" + choosing.getDeclarationModel().getName();
        var omitted = allocation.staticDefault(model, choosing, new Slot(MAP_HOLDER, defaultName, "(" + TYPES + ")" + CALLABLE),
                new Slot(MAP_HOLDER, factory.member(), DEFAULT_FACTORY));
        var summaryCall = summarize.getSpecifierExpression().getExpression().getTerm();
        allocation.contributionCall(summarize, summaryCall, summary(), IterableCompanionProduct.Operation.SUMMARIZE.implementation(),
                constructor, Opcode.INVOKESPECIAL);
        var cloneCall = clone.getSpecifierExpression().getExpression().getTerm();
        allocation.contributionCall(clone, cloneCall, model, cloneSlot, omitted.overload(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(omitted.overload(), omitted.supplier(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(omitted.overload(), factory, Opcode.INVOKESTATIC);
    }

    private Tree.MethodDeclaration chooser() {
        return (Tree.MethodDeclaration) ((Tree.FunctionalParameterDeclaration) map.getParameterLists()
                .getFirst().getParameters().getLast()).getTypedDeclaration();
    }

    private static final String HEADER = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            """;

    private String emitGroupEntry() {
        var body = new CheckedSummaryBody(this);
        var ctor = groupEntry().getParameterList().getParameters();
        for (var statement : group.getClassBody().getStatements()) {
            if (statement instanceof Tree.AttributeDeclaration field) {
                var model = field.getDeclarationModel();
                if (ctor.stream().noneMatch(parameter -> parameter.getModel() == model)
                        || field.getSpecifierOrInitializerExpression() != null) throw unsupported(field);
                body.line((model.isVariable() ? "" : "final ") + CheckedSummaryBody.type(model.getType()) + " " + model.getName() + ";");
            }
        }
        var parameters = body.parameters(ctor);
        body.open("GroupEntry(" + parameters + ")");
        for (var parameter : ctor) {
            var model = parameter.getModel();
            body.line("this." + model.getName() + " = " + body.binding(model) + ";");
        }
        body.close();
        for (var statement : group.getClassBody().getStatements())
            if (statement instanceof Tree.MethodDefinition method) method(body, method, "", "");
        return HEADER + "\nfinal class GroupEntry<Group,Result> {\n" + body.source() + "}\n";
    }

    private String emitSummary() {
        var body = new CheckedSummaryBody(this);
        var ctor = summary().getParameterList().getParameters();
        for (var parameter : summary().getTypeParameters())
            body.line("private final TypeDescriptor $type" + parameter.getName() + ";");
        var statements = summary.getClassBody().getStatements();
        for (var statement : statements) if (statement instanceof Tree.AttributeDeclaration field) {
            var model = field.getDeclarationModel();
            body.bind(model, model.getName());
            body.line("private " + CheckedSummaryBody.type(model.getType()) + " " + model.getName() + ";");
        }
        var parameters = body.parameters(ctor);
        bodySlot = allocation.contributions().stream().filter(binding -> binding.role().equals("checked-constructor"))
                .findFirst().orElseThrow().slot();
        body.open("Summary(TypeDescriptor element, TypeDescriptor group, TypeDescriptor result, " + parameters + ")");
        body.line("$typeElement = element;");
        body.line("$typeGroup = group;");
        body.line("$typeResult = result;");
        for (var statement : statements) {
            switch (statement) {
                case Tree.AttributeDeclaration field -> {
                    var value = body.expression(field.getSpecifierOrInitializerExpression().getExpression());
                    body.line(field.getDeclarationModel().getName() + " = " + value + ";");
                }
                case Tree.TypeAliasDeclaration ignored -> { }
                case Tree.AnyMethod ignored -> { }
                case Tree.SpecifierStatement refinement when refinement.getRefinement() -> { }
                default -> body.statement(statement);
            }
        }
        body.close();
        for (var statement : statements) {
            if (statement instanceof Tree.AnyMethod method)
                method(body, method, method.getDeclarationModel().isActual() ? "public " : "private ",
                        method.getDeclarationModel().getTypeParameters().isEmpty() ? "" : "<Default> ");
            if (statement instanceof Tree.SpecifierStatement shortcut && shortcut.getRefinement()) shortcut(body, shortcut);
        }
        body.line("public TypeDescriptor $correspondenceItem$() { return $typeResult; }");
        body.line("public TypeDescriptor $mapKey$() { return $typeGroup; }");
        body.line("public TypeDescriptor $getType$() { return TypeDescriptor.klass(Summary.class, $typeElement, $typeGroup, $typeResult); }");
        body.line("private static <Value,Result> Result $safe(Value value, java.util.function.Function<Value,Result> access) {");
        body.line("    return value == null ? null : access.apply(value);");
        body.line("}");
        return HEADER + "\nfinal class Summary<Element,Group,Result> implements Map<Group,Result> {\n" + body.source() + "}\n";
    }

    private void method(CheckedSummaryBody body, Tree.AnyMethod syntax, String access, String generics) {
        var model = syntax.getDeclarationModel();
        var result = model.getName().equals("next") || !generics.isEmpty() ? "java.lang.Object" : CheckedSummaryBody.type(model.getType());
        var parameters = body.parameters(model.getFirstParameterList().getParameters());
        bodySlot = new Slot(model.getContainer() == groupEntry() ? GROUP : model.getContainer() == summary() ? SUMMARY : SUMMARY + "$1",
                model.getName(), "(" + (generics.isEmpty() ? "" : TYPES)
                        + String.join("", model.getFirstParameterList().getParameters().stream()
                                .map(parameter -> erased(CheckedSummaryBody.type(parameter.getType()))).toList())
                        + ")" + erased(result));
        body.open(access + generics + result + " " + model.getName() + "("
                + (generics.isEmpty() ? "" : "TypeDescriptor $typeDefault, ") + parameters + ")");
        if (syntax instanceof Tree.MethodDefinition definition) body.block(definition.getBlock());
        else if (syntax instanceof Tree.MethodDeclaration declaration) {
            var value = body.expression(declaration.getSpecifierExpression().getExpression());
            body.line("return " + value + ";");
        } else throw unsupported(syntax);
        body.close();
        allocation.contribution(syntax, bodySlot, "checked-method");
    }

    private static String erased(String java) {
        return switch (java) {
            case "long" -> "J";
            case "boolean" -> "Z";
            case "java.lang.Object", "Element", "Group", "Result", "Default" -> OBJECT;
            default -> "Lceylon/language/" + java.split("<", 2)[0] + ";";
        };
    }

    private void shortcut(CheckedSummaryBody body, Tree.SpecifierStatement syntax) {
        var declaration = syntax.getDeclaration();
        var expression = syntax.getSpecifierExpression().getExpression().getTerm();
        if (expression instanceof Tree.ObjectExpression cursor) {
            var iterator = new Slot(SUMMARY, "iterator", "()Lceylon/language/Iterator;");
            allocation.contribution(syntax, iterator, "checked-shortcut");
            body.open("public Iterator<Entry<? extends Group,? extends Result>> iterator()");
            body.open("return new ceylon.language.impl.BaseIterator<Entry<? extends Group,? extends Result>>(TypeDescriptor.klass(Entry.class, $typeGroup, $typeResult))");
            for (var statement : cursor.getClassBody().getStatements()) {
                if (statement instanceof Tree.AttributeDeclaration field) {
                    var model = field.getDeclarationModel();
                    body.bind(model, model.getName());
                    var value = body.expression(field.getSpecifierOrInitializerExpression().getExpression());
                    body.line("private " + CheckedSummaryBody.type(model.getType()) + " " + model.getName() + " = " + value + ";");
                } else if (statement instanceof Tree.MethodDefinition method) method(body, method, "public ", "");
                else throw unsupported(statement);
            }
            body.closeWith(";");
            body.close();
            return;
        }
        var signature = switch (declaration.getName()) {
            case "size" -> "public long getSize()";
            case "clone" -> "public Map<Group,Result> $clone()";
            case "defines", "get" -> {
                var model = (Function) declaration;
                yield "public " + CheckedSummaryBody.type(model.getType()) + " " + model.getName() + "("
                        + body.parameters(model.getFirstParameterList().getParameters()) + ")";
            }
            default -> throw unsupported(syntax);
        };
        bodySlot = switch (declaration.getName()) {
            case "size" -> new Slot(SUMMARY, "getSize", "()J");
            case "clone" -> new Slot(SUMMARY, "$clone", "()Lceylon/language/Map;");
            case "defines" -> new Slot(SUMMARY, "defines", "(Ljava/lang/Object;)Z");
            case "get" -> new Slot(SUMMARY, "get", ONE);
            default -> throw unsupported(syntax);
        };
        allocation.contribution(syntax, bodySlot, "checked-shortcut");
        body.open(signature);
        var value = body.expression(expression);
        body.line("return " + value + ";");
        body.close();
    }

    private String emitMap() {
        var body = new CheckedSummaryBody(this);
        var function = map.getDeclarationModel();
        var inputs = function.getFirstParameterList().getParameters();
        var choosing = chooser();
        var chooser = choosing.getDeclarationModel();
        callbacks.add(chooser);
        var defaults = allocation.defaultArgument(chooser);
        var factory = allocation.slot(map);
        var invocation = (Tree.InvocationExpression) map.getSpecifierExpression().getExpression().getTerm();
        var target = (Tree.QualifiedMemberExpression) invocation.getPrimary();
        var supplied = invocation.getPositionalArgumentList().getPositionalArguments();
        var group = ((Tree.ListedArgument) supplied.getFirst()).getExpression().getTerm();
        var accum = (Tree.FunctionArgument) ((Tree.ListedArgument) supplied.getLast()).getExpression().getTerm();
        if (target.getDeclaration() != summarize.getDeclarationModel() || supplied.size() != 2
                || !(group instanceof Tree.QualifiedMemberExpression key) || !key.getStaticMethodReference()
                || key.getDeclaration() != function.getUnit().getEntryDeclaration().getDirectMember("key", null, false)
                || ((Tree.BaseMemberExpression) target.getPrimary()).getDeclaration() != inputs.getFirst().getModel())
            throw unsupported(invocation);

        var summarizeSlot = allocation.slot(summarize);
        allocation.contributionCall(map, invocation, summarize.getDeclarationModel(), factory, summarizeSlot, Opcode.INVOKEINTERFACE);
        var entryKey = (Tree.QualifiedMemberExpression) group;
        var keyCall = allocation.contributionCall(map, entryKey, entryKey.getDeclaration(), new Slot(MAP_HOLDER + "$1", "$call$", ONE),
                new Slot("ceylon.language.Entry", SourceLibrarySymbols.getter(entryKey.getDeclaration().getName()), "()" + OBJECT),
                Opcode.INVOKEVIRTUAL);
        var header = "public static <Key,Item> Map<Key,Item> " + factory.member()
                + "(TypeDescriptor $typeKey, TypeDescriptor $typeItem, "
                + "Iterable<? extends Entry<? extends Key,? extends Item>,?> stream";
        body.open(header + ", Callable<? extends Item> choosing)");
        body.bind(chooser, "choosing");
        body.line("var entryType = TypeDescriptor.klass(Entry.class, $typeKey, $typeItem);");
        body.open("var grouping = new AbstractCallable<Key>($typeKey, $one(entryType), \"Entry.key\", (short) -1)");
        body.open("public Key $call$(java.lang.Object input)");
        body.line("return ((Entry<? extends Key,?>) input)." + keyCall.target().member() + "();");
        body.close();
        body.closeWith(";");
        body.open("var accumulating = new AbstractCallable<Item>($typeItem, $two(TypeDescriptor.union($typeItem, $null()), entryType), \"map accumulator\", (short) -1)");
        body.open("public Item $call$(java.lang.Object partial, java.lang.Object element)");
        bodySlot = new Slot(MAP_HOLDER + "$2", "$call$", TWO);
        var accumulator = accum.getDeclarationModel().getFirstParameterList().getParameters();
        var partial = body.local(accumulator.getFirst().getModel());
        var entry = body.local(accumulator.getLast().getModel());
        body.line("Item " + partial + " = (Item) partial;");
        body.line("Entry<Key,Item> " + entry + " = (Entry<Key,Item>) element;");
        var value = body.expression(accum.getExpression());
        body.line("return " + value + ";");
        body.close();
        body.closeWith(";");
        body.line("return stream." + summarizeSlot.member() + "(entryType, $typeKey, $typeItem, grouping, accumulating);");
        body.close();
        body.open(header + ")");
        body.line("return " + factory.member() + "($typeKey, $typeItem, stream, " + defaults.supplier().member() + "($typeItem));");
        body.close();
        body.open("public static <Item> Callable<Item> " + defaults.supplier().member() + "(TypeDescriptor $typeItem)");
        body.open("return new AbstractCallable<Item>($typeItem, $two($typeItem, $typeItem), \"map choosing\", (short) -1)");
        body.open("public Item $call$(java.lang.Object first, java.lang.Object second)");
        var choice = chooser.getFirstParameterList().getParameters();
        body.bind(choice.getFirst().getModel(), "(Item) first");
        body.bind(choice.getLast().getModel(), "(Item) second");
        body.line("return " + body.expression(choosing.getSpecifierExpression().getExpression()) + ";");
        body.close();
        body.closeWith(";");
        body.close();
        body.line("private static TypeDescriptor $null() { return TypeDescriptor.klass(Null.class); }");
        body.line("private static TypeDescriptor $one(TypeDescriptor first) {");
        body.line("    return TypeDescriptor.klass(Tuple.class, first, first, TypeDescriptor.klass(Empty.class));");
        body.line("}");
        body.line("private static TypeDescriptor $two(TypeDescriptor first, TypeDescriptor second) {");
        body.line("    return TypeDescriptor.klass(Tuple.class, TypeDescriptor.union(first, second), first, $one(second));");
        body.line("}");
        return HEADER + "import org.eclipse.ceylon.compiler.java.language.AbstractCallable;\n\npublic final class map_ {\n"
                + "    private map_() {}\n" + body.source() + "}\n";
    }

    String mapClone() {
        var overload = allocation.defaultArgument(chooser().getDeclarationModel()).overload();
        return """
                    TypeDescriptor $mapKey$();
                    @Override default Map<? extends Key, ? extends Item> $clone() {
                        return %s.%s($mapKey$(), $correspondenceItem$(), this);
                    }
                """.stripTrailing().formatted(overload.owner().substring("ceylon.language.".length()), overload.member());
    }

    @Override public void checkedMember(Tree.MemberOrTypeExpression reference) {
        var scope = graph.expressionSite(reference);
        if (scope != null && graph.expressions(scope).stream().noneMatch(edge -> edge.syntax() == reference
                && edge.target() == reference.getDeclaration())) throw unsupported(reference);
    }

    @Override public Slot callback(Tree.InvocationExpression call, Function callback) {
        var arity = callback.getFirstParameterList().getParameters().size();
        var slot = new Slot("ceylon.language.Callable", "$call$", "(" + OBJECT.repeat(arity) + ")" + OBJECT);
        return edge(call, callback, slot, Opcode.INVOKEINTERFACE);
    }

    @Override public void arrayConstruction(Tree.InvocationExpression call) {
        edge(call, ofSize(), allocation.slot(size), Opcode.INVOKESPECIAL);
    }

    @Override public String remainder(Tree.RemainderOp syntax) {
        var integer = syntax.getUnit().getIntegerDeclaration();
        var target = (Function) integer.getDirectMember("remainder", null, false);
        var formals = target.getFirstParameterList().getParameters();
        if (formals.size() != 1 || !formals.getFirst().getType().isExactly(integer.getType())
                || !target.getType().isExactly(integer.getType())
                || !graph.root(integer).nativeProviders().contains("language/runtime/ceylon/language/Integer.java"))
            throw unsupported(syntax);
        edge(syntax, target, new Slot("ceylon.language.Integer", target.getName(), "(JJ)J"), Opcode.LREM);
        return "%";
    }

    @Override public void objectOperation(Node expression, Declaration target, String member, String descriptor) {
        if (graph.sites(target).isEmpty()) throw unsupported(expression);
        edge(expression, target, new Slot("java.lang.Object", member, descriptor), Opcode.INVOKEVIRTUAL);
    }

    @Override public void nativeMagnitude(Tree.QualifiedMemberExpression expression) {
        edge(expression, expression.getDeclaration(), new Slot("ceylon.language.Integer", "getMagnitude", "(J)J"), Opcode.INVOKESTATIC);
    }

    private Slot edge(Node syntax, Declaration target, Slot slot, Opcode opcode) {
        var scope = graph.expressionSite(syntax);
        if (scope == null) throw unsupported(syntax);
        return allocation.contributionCall(scope.syntax(), syntax, target,
                java.util.Objects.requireNonNull(bodySlot), slot, opcode).target();
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        var out = new StringBuilder("kind\tsource\tline\tdeclaration\towner\tmember\tdescriptor\topcode\n");
        for (var contribution : contributions) {
            var slot = contribution.slot();
            var method = CheckedOrderingRuntimeProduct.verify(classes, models, slot);
            row(out, contribution.role(), contribution.syntax(), contribution.declaration(), slot, "");
            if (method != null)
                method.findAttribute(Attributes.signature()).ifPresent(signature -> row(out, "jvm-signature", contribution.syntax(),
                        signature.signature().stringValue(), slot, ""));
            var roles = Set.of(CheckedDeclarationGraph.EdgeKind.CONTAINER, CheckedDeclarationGraph.EdgeKind.PARAMETER,
                    CheckedDeclarationGraph.EdgeKind.RESULT, CheckedDeclarationGraph.EdgeKind.BOUND,
                    CheckedDeclarationGraph.EdgeKind.SATISFIES, CheckedDeclarationGraph.EdgeKind.REFINES);
            for (var invocation : allocation.derivedInvocations(slot))
                row(out, "checked-derived-invoke", contribution.syntax(), contribution.declaration(), invocation.slot(), invocation.opcode().name());
            contribution.signature().stream().filter(edge -> roles.contains(edge.kind())).map(edge ->
                    edge.kind().name() + " " + edge.lexicalOwner().getQualifiedNameString() + " " + edge.target().getQualifiedNameString())
                    .distinct().forEach(edge -> row(out, "checked-signature-edge", contribution.syntax(), edge, slot, ""));
        }
        for (var call : calls) {
            row(out, "checked-invoke", call.syntax(), call.declaration(), call.target(), call.opcode().name());
            if (call.reference() != null)
                row(out, "checked-applied-call", call.syntax(), call.reference().getFullType().asString(),
                        call.from(), call.opcode().name());
        }
        var record = classes.resolve(RECORD);
        Files.createDirectories(record.getParent());
        Files.writeString(record, out.toString(), StandardCharsets.UTF_8);
    }

    private static void row(StringBuilder out, String kind, Node syntax, Declaration declaration, Slot slot, String opcode) {
        row(out, kind, syntax, declaration.getQualifiedNameString(), slot, opcode);
    }

    private static void row(StringBuilder out, String kind, Node syntax, String declaration, Slot slot, String opcode) {
        out.append(kind).append('\t').append(syntax.getUnit().getFullPath()).append('\t').append(syntax.getToken().getLine())
                .append('\t').append(declaration).append('\t').append(slot.owner()).append('\t')
                .append(slot.member()).append('\t').append(slot.descriptor()).append('\t').append(opcode).append('\n');
    }
}
