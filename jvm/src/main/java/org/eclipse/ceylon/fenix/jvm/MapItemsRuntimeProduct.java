package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Checked nested Items and the collection/sequence bodies reached by the native list helpers. */
final class MapItemsRuntimeProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-map-items.tsv";
    static final String GET_ITEMS = "()Lceylon/language/Collection;";
    static final String GENERIC = "ceylon.language.meta.model.Generic";
    private static final String MAP = "ceylon.language.Map";
    private static final String ITEMS = MAP + "$Items";
    private static final String ITERABLE = "ceylon.language.Iterable";
    private static final String SEQUENCE = "ceylon.language.sequence_";
    private static final String CLONE = "$clone";
    private static final String TD = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String OBJ = "Ljava/lang/Object;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    private static final String SEQ = "Lceylon/language/Sequential;";
    private static final String STREAM = "Lceylon/language/Iterable;";
    private static final String MAP_DESC = "Lceylon/language/Map;";
    private static final String CURSOR = "()Lceylon/language/Iterator;";
    private static final String SEQUENCE_DESC = "(" + TD.repeat(2) + STREAM + ")Lceylon/language/Sequence;";
    private final CheckedRuntimeAllocation allocation;
    private final CheckedDeclarationGraph graph;
    private final Map<String, String> digests;
    private List<CheckedRuntimeAllocation.Contribution> contributions;
    private List<CheckedRuntimeAllocation.ContributionCall> calls;

    private MapItemsRuntimeProduct(CheckedRuntimeAllocation allocation, Map<String, String> digests) {
        this.allocation = allocation;
        graph = allocation.graph();
        this.digests = digests;
    }

    static MapItemsRuntimeProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated,
                                      Map<String, String> digests) {
        var product = new MapItemsRuntimeProduct(allocation, digests);
        int first = allocation.contributions().size();
        int firstCall = allocation.contributionCalls().size();
        product.allocate(generated);
        var rows = allocation.contributions();
        product.contributions = List.copyOf(rows.subList(first, rows.size()));
        var calls = allocation.contributionCalls();
        product.calls = List.copyOf(calls.subList(firstCall, calls.size()));
        return product;
    }

    private void allocate(Map<String, String> generated) {
        var unit = graph.unit(SummaryRuntimeProduct.MAP).unit().compilationUnit().getUnit();
        var map = unit.getMapDeclaration();
        var iterable = unit.getIterableDeclaration();
        var items = (ClassOrInterface) member(map, "Items");
        var itemType = map.getTypeParameters().getLast().getType();
        var getter = syntax(member(map, "items"));
        var sequence = unit.getLanguageModuleDeclaration("sequence");
        var generic = EntryTupleMetamodelProduct.model(unit, "ceylon.language.meta.model", "Generic");
        var empty = (ClassOrInterface) unit.getLanguageModuleDeclaration("Empty");
        var arraySequence = (ClassOrInterface) unit.getLanguageModuleDeclaration("ArraySequence");
        if (!items.isMember() || items.getContainer() != map
                || !items.getType().getSupertype(unit.getCollectionDeclaration()).getTypeArgumentList().getFirst().isExactly(itemType))
            throw new IllegalStateException("Unexpected checked Items collection");
        allocation.claimAnchoredOwner(syntax(items), CheckedRuntimeAllocation.Writer.SHARED, ITEMS, source(MAP));
        claim(sequence, SEQUENCE, source(SEQUENCE));
        claim(generic, GENERIC, source(GENERIC));
        allocation.claimContributionOwner(empty, CheckedRuntimeAllocation.Writer.SHARED, "ceylon.language.Empty",
                source("ceylon.language.Empty"));
        allocation.claimContributionOwner(arraySequence, CheckedRuntimeAllocation.Writer.SHARED, "ceylon.language.ArraySequence",
                source("ceylon.language.ArraySequence"));
        bind(syntax(items), ITEMS, "<type>", "Lceylon/language/Map$Items;", "checked-owner");
        var ctor = bind(syntax(items), ITEMS, "<init>", "(" + MAP_DESC + ")V", "checked-constructor");
        link(getter, items, bind(getter, MAP, "getItems", GET_ITEMS, "checked-default"), ctor, Opcode.INVOKESPECIAL);
        allocation.claimAnonymous(syntax(items), ITEMS + "$1");
        allocation.claimAnonymous(syntax(items), ITEMS + "$2");
        allocation.claimAnonymous(syntax(iterable), ITERABLE + "$1");
        allocation.claimAnonymous(syntax(iterable), ITERABLE + "$2");
        allocation.claimContributionOwner(iterable, CheckedRuntimeAllocation.Writer.SHARED,
                ITERABLE + "$Coalesced", source(ITERABLE));
        allocation.claimAnonymous(syntax(iterable), ITERABLE + "$Coalesced$1");
        var iterMethod = member(iterable, "iterator");
        var anyMethod = member(iterable, "any");
        var collectMethod = member(iterable, "map");
        var contains = syntax(member(items, "contains"));
        var cursor = syntax(member(items, "iterator"));
        verifyMembership(contains);
        verifyProjection(cursor, unit.getEntryDeclaration());
        var itemProjection = member(unit.getEntryDeclaration(), "item");
        var containsSlot = bind(contains, ITEMS, "contains", "(" + OBJ + ")Z", "checked-refinement");
        var cursorSlot = bind(cursor, ITEMS, "iterator", CURSOR, "checked-refinement");
        link(contains, anyMethod, containsSlot, new Slot(ITERABLE, "any", "(" + CALLABLE + ")Z"), Opcode.INVOKEINTERFACE);
        link(cursor, collectMethod, cursorSlot, new Slot(ITERABLE, "map", "(" + TD + CALLABLE + ")" + STREAM), Opcode.INVOKEINTERFACE);
        link(cursor, iterMethod, cursorSlot, new Slot(ITERABLE, "iterator", CURSOR), Opcode.INVOKEINTERFACE);
        link(contains, itemProjection, new Slot(ITEMS + "$1", "$call$", "(" + OBJ + ")Lceylon/language/Boolean;"),
                new Slot("ceylon.language.Entry", "getItem", "()" + OBJ), Opcode.INVOKEVIRTUAL);
        link(cursor, itemProjection, new Slot(ITEMS + "$2", "$call$", "(" + OBJ + ")" + OBJ),
                new Slot("ceylon.language.Entry", "getItem", "()" + OBJ), Opcode.INVOKEVIRTUAL);
        for (var name : List.of("size", "empty")) {
            var own = syntax(member(items, name));
            var getterName = SourceLibrarySymbols.getter(name);
            var descriptor = name.equals("size") ? "()J" : "()Z";
            var actual = bind(own, ITEMS, getterName, descriptor, "checked-refinement");
            link(own, map.getMember(name, null, false), actual,
                    new Slot("ceylon.language.Collection", getterName, descriptor), Opcode.INVOKEINTERFACE);
        }
        var sequenceMethod = member(iterable, "sequence");
        var virtual = bind(syntax(sequenceMethod), ITERABLE, "sequence", "()" + SEQ, "checked-virtual-entry");
        var holder = bind(syntax(sequence), SEQUENCE, "sequence", SEQUENCE_DESC, "checked-static");
        link(syntax(sequence), sequenceMethod, holder, virtual, Opcode.INVOKEINTERFACE);
        var cloneSyntax = syntax(member(items, "clone"));
        verifyClone(cloneSyntax);
        var clone = bind(cloneSyntax, ITEMS, CLONE, GET_ITEMS, "checked-refinement");
        var shallow = new Slot("ceylon.language.Array", "$itemsSnapshot$", "(" + TD + STREAM + ")" + SEQ);
        bind(cloneSyntax, shallow.owner(), shallow.member(), shallow.descriptor(), "derived-reference-snapshot");
        var itemsSequence = new Slot(ITEMS, "sequence", "()" + SEQ);
        allocation.checkDerivedInvocation(clone, itemsSequence, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(itemsSequence, shallow, Opcode.INVOKESTATIC);
        var any = bind(syntax(anyMethod), ITERABLE, "any", "(" + CALLABLE + ")Z", "checked-default");
        allocation.checkDerivedInvocation(any, new Slot("ceylon.language.Callable", "$call$", "(" + OBJ + ")" + OBJ), Opcode.INVOKEINTERFACE);
        var coalesced = member(iterable, "coalesced");
        var frequencies = member(iterable, "frequencies");
        verifyFrequencies(syntax(coalesced), syntax(frequencies));
        var coalescedSlot = bind(syntax(coalesced), ITERABLE, "getCoalesced", "()" + STREAM, "checked-default");
        var frequencySlot = bind(syntax(frequencies), ITERABLE, "frequencies", "(" + TD + ")" + MAP_DESC, "checked-concrete");
        var frequencyBody = IterableCompanionProduct.Operation.FREQUENCIES.implementation();
        link(syntax(frequencies), coalesced, frequencyBody, coalescedSlot, Opcode.INVOKEINTERFACE);
        link(syntax(frequencies), member(iterable, "summarize"), frequencyBody, new Slot(ITERABLE, "summarize",
                SummaryRuntimeProduct.SUMMARIZE), Opcode.INVOKEINTERFACE);
        var mapEquals = syntax(member(map, "equals"));
        var mapHash = syntax(member(map, "hash"));
        var itemsEquals = syntax(member(items, "equals"));
        var itemsHash = syntax(member(items, "hash"));
        verifyMapOperations(mapEquals, mapHash);
        verifyItemsTest(itemsEquals, items, map);
        var equalsSlot = bind(mapEquals, MAP, "$mapEquals$", "(" + OBJ + ")Z", "checked-default");
        var hashSlot = bind(mapHash, MAP, "getHash", "()J", "checked-default");
        var itemEqualsSlot = bind(itemsEquals, ITEMS, "equals", "(" + OBJ + ")Z", "checked-refinement");
        var itemHashSlot = bind(itemsHash, ITEMS, "getHash", "()J", "checked-refinement");
        link(itemsEquals, frequencies, itemEqualsSlot, new Slot(ITEMS, frequencySlot.member(), frequencySlot.descriptor()),
                Opcode.INVOKEVIRTUAL, frequencySlot);
        link(itemsHash, frequencies, itemHashSlot, new Slot(ITEMS, frequencySlot.member(), frequencySlot.descriptor()),
                Opcode.INVOKEVIRTUAL, frequencySlot);
        link(itemsHash, member(map, "hash"), itemHashSlot, hashSlot, Opcode.INVOKEINTERFACE);
        for (String implementation : List.of("ceylon.language.Summary", "ceylon.language.impl.BaseMap")) {
            // Both concrete Java Object bridges call the same checked Map defaults.
            verifyBridge(implementation, equalsSlot, hashSlot);
        }
        for (var owner : List.of(empty, arraySequence)) {
            var binary = allocation.binary(owner);
            var inherited = owner.getMember("clone", null, false);
            bind(syntax(inherited), binary, CLONE, GET_ITEMS, "derived-collection-bridge");
        }
        var model = (ClassOrInterface) generic;
        bind(syntax(model), GENERIC, "<type>", "Lceylon/language/meta/model/Generic;", "checked-owner");
        for (var name : List.of("typeArguments", "typeArgumentList", "typeArgumentWithVariances", "typeArgumentWithVarianceList")) {
            var declaration = member(model, name);
            if (!declaration.isFormal()) throw new IllegalStateException("Unexpected Generic slot " + declaration);
            bind(syntax(declaration), GENERIC, SourceLibrarySymbols.getter(name),
                    "()" + (name.endsWith("List") ? SEQ : MAP_DESC), "checked-formal");
        }
        allocation.publish(CheckedRuntimeAllocation.Writer.ITEMS,
                Map.of(source(SEQUENCE), MapItemsSources.sequence(holder.member()),
                       source(GENERIC), MapItemsSources.generic(CheckedEmissionRuntimeProduct.checkedTypeMetadata(model))), generated);
        MapItemsSources.extend(generated);
    }

    String mapMembers() { return MapItemsSources.MAP_MEMBERS; }
    String baseMembers() { return MapItemsSources.OBJECT_BRIDGES; }

    private void claim(Declaration declaration, String binary, String source) {
        allocation.claimContributionOwner(declaration, CheckedRuntimeAllocation.Writer.ITEMS, binary, source);
    }

    private static String source(String binary) { return binary.replace('.', '/') + ".java"; }

    private static Declaration member(ClassOrInterface owner, String name) {
        var model = owner.getDirectMember(name, null, false);
        if (model == null) throw new IllegalStateException("Missing checked member " + owner + "." + name);
        return model;
    }

    private Node syntax(Declaration declaration) {
        return graph.sites(declaration).stream().filter(CheckedDeclarationGraph.Site::executable)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing checked syntax for " + declaration)).syntax();
    }

    private Slot bind(Node syntax, String owner, String name, String descriptor, String role) {
        return allocation.contribution(syntax, new Slot(owner, name, descriptor), role);
    }

    private static Tree.Term body(Node syntax) {
        return unwrap(switch (syntax) {
            case Tree.SpecifierStatement statement -> statement.getSpecifierExpression().getExpression().getTerm();
            case Tree.AttributeDeclaration attribute -> attribute.getSpecifierOrInitializerExpression().getExpression().getTerm();
            case Tree.MethodDeclaration method -> method.getSpecifierExpression().getExpression().getTerm();
            default -> throw new IllegalStateException("Unexpected checked Items expression " + syntax);
        });
    }

    private static Tree.Term unwrap(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term;
    }

    private static void expect(boolean condition, Node syntax) {
        if (!condition) throw new IllegalStateException("Unexpected checked Items recipe at line " + syntax.getToken().getLine());
    }

    private static void verifyMembership(Node contains) {
        var invocation = (Tree.InvocationExpression) body(contains);
        var receiver = (Tree.QualifiedMemberExpression) invocation.getPrimary();
        var predicate = (Tree.FunctionArgument) CheckedArguments.singleListed(invocation).getTerm();
        var let = ((Tree.LetExpression) predicate.getExpression().getTerm()).getLetClause();
        var destructure = (Tree.Destructure) let.getVariables().getFirst();
        var pattern = (Tree.KeyValuePattern) destructure.getPattern();
        var stored = ((Tree.VariablePattern) pattern.getValue()).getVariable().getDeclarationModel();
        var condition = (Tree.IfExpression) unwrap(let.getExpression().getTerm());
        var exists = (Tree.ExistsCondition) condition.getIfClause().getConditionList().getConditions().getFirst();
        var equal = (Tree.EqualOp) condition.getIfClause().getExpression().getTerm();
        var absent = (Tree.BaseMemberExpression) condition.getElseClause().getExpression().getTerm();
        expect(receiver.getPrimary() instanceof Tree.Outer && !exists.getNot()
                && equal.getLeftTerm() instanceof Tree.BaseMemberExpression item
                && exists.getVariable() instanceof Tree.Variable narrowed && item.getDeclaration() == narrowed.getDeclarationModel()
                && narrowed.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression original
                && original.getDeclaration() == stored
                && equal.getRightTerm() instanceof Tree.BaseMemberExpression operand
                && operand.getDeclaration().getName().equals("item")
                && absent.getDeclaration() == contains.getUnit().getLanguageModuleDeclaration("false"), contains);
    }

    private static void verifyProjection(Node cursor, ClassOrInterface entry) {
        var invocation = (Tree.InvocationExpression) body(cursor);
        var mapped = (Tree.InvocationExpression) ((Tree.QualifiedMemberExpression) invocation.getPrimary()).getPrimary();
        var call = (Tree.QualifiedMemberExpression) mapped.getPrimary();
        var reference = (Tree.QualifiedMemberExpression) CheckedArguments.singleListed(mapped).getTerm();
        expect(call.getPrimary() instanceof Tree.Outer && reference.getStaticMethodReference()
                && reference.getDeclaration() == member(entry, "item"), cursor);
    }

    private static void verifyClone(Node clone) {
        var sequence = (Tree.Tuple) body(clone);
        var arguments = sequence.getSequencedArgument().getPositionalArguments();
        expect(arguments.size() == 1 && arguments.getFirst() instanceof Tree.SpreadArgument argument
                && argument.getExpression().getTerm() instanceof Tree.This, clone);
    }

    private static void verifyFrequencies(Node coalesced, Node frequencies) {
        var stream = (Tree.SequenceEnumeration) body(coalesced);
        var comprehension = (Tree.Comprehension) stream.getSequencedArgument().getPositionalArguments().getFirst();
        var loop = (Tree.ForComprehensionClause) comprehension.getInitialComprehensionClause();
        var iterator = (Tree.ValueIterator) loop.getForIterator();
        var condition = (Tree.IfComprehensionClause) loop.getComprehensionClause();
        var exists = (Tree.ExistsCondition) condition.getConditionList().getConditions().getFirst();
        var yield = (Tree.ExpressionComprehensionClause) condition.getComprehensionClause();
        expect(iterator.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This
                && !exists.getNot() && yield.getExpression().getTerm() instanceof Tree.BaseMemberExpression element
                && exists.getVariable() instanceof Tree.Variable narrowed
                && element.getDeclaration() == narrowed.getDeclarationModel(), coalesced);
        var invocation = (Tree.InvocationExpression) body(frequencies);
        var arguments = invocation.getPositionalArgumentList().getPositionalArguments();
        var identity = (Tree.BaseMemberExpression) ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
        var accumulator = (Tree.FunctionArgument) ((Tree.ListedArgument) arguments.getLast()).getExpression().getTerm();
        var plus = (Tree.SumOp) unwrap(accumulator.getExpression().getTerm());
        expect(arguments.size() == 2 && identity.getDeclaration() == frequencies.getUnit().getLanguageModuleDeclaration("identity")
                && plus.getRightTerm() instanceof Tree.NaturalLiteral one && one.getText().equals("1"), frequencies);
    }

    private static void verifyMapOperations(Node equals, Node hash) {
        var equalsBody = ((Tree.MethodDefinition) equals).getBlock().getStatements();
        var guard = (Tree.IfStatement) equalsBody.getFirst();
        var tests = guard.getIfClause().getConditionList().getConditions();
        var loop = (Tree.ForStatement) guard.getIfClause().getBlock().getStatements().getFirst();
        expect(tests.size() == 2 && tests.getFirst() instanceof Tree.IsCondition map
                && map.getType().getTypeModel().getDeclaration() == equals.getUnit().getMapDeclaration()
                && loop.getForClause().getForIterator() instanceof Tree.PatternIterator
                && loop.getElseClause() != null, equals);
        var hashBody = ((Tree.AttributeGetterDefinition) hash).getBlock().getStatements();
        var traversal = (Tree.ForStatement) hashBody.get(1);
        var operation = (Tree.ExpressionStatement) traversal.getForClause().getBlock().getStatements().getFirst();
        expect(hashBody.size() == 3 && operation.getExpression().getTerm() instanceof Tree.AddAssignOp, hash);
    }

    private static void verifyItemsTest(Node equals, ClassOrInterface items, ClassOrInterface map) {
        var choice = (Tree.IfExpression) body(equals);
        var tested = (Tree.IsCondition) choice.getIfClause().getConditionList().getConditions().getFirst();
        var type = tested.getType().getTypeModel();
        expect(type.getDeclaration() == items && type.getQualifyingType() != null
                && type.getQualifyingType().isExactly(map.getType())
                && choice.getIfClause().getExpression().getTerm() instanceof Tree.EqualOp, equals);
    }

    private void verifyBridge(String implementation, Slot equals, Slot hash) {
        allocation.checkInheritedInvocation(new Slot(implementation, "equals", equals.descriptor()),
                new Slot(implementation, equals.member(), equals.descriptor()), equals, Opcode.INVOKEVIRTUAL);
        allocation.checkInheritedInvocation(new Slot(implementation, "hashCode", "()I"),
                new Slot(implementation, hash.member(), hash.descriptor()), hash, Opcode.INVOKEVIRTUAL);
    }

    private void link(Node home, Declaration target, Slot from, Slot to, Opcode opcode) {
        link(home, target, from, to, opcode, to);
    }

    private void link(Node home, Declaration target, Slot from, Slot to, Opcode opcode, Slot provider) {
        var site = graph.site(home);
        var edges = graph.expressions(site);
        var resolved = edges.stream().filter(edge -> edge.target() == target).findFirst().orElse(null);
        if (resolved != null) {
            allocation.contributionCall(home, resolved.syntax(), target, from, to, opcode, provider);
        } else {
            // Destructuring has no explicit member expression. Its getter is the checked Entry refinement.
            if (!target.getName().equals("item") || !target.getContainer().equals(home.getUnit().getEntryDeclaration()))
                throw new IllegalStateException(site.location() + ": missing checked expression " + target);
            var pattern = new boolean[1];
            home.visit(new Visitor() {
                @Override public void visit(Tree.KeyValuePattern node) { pattern[0] = true; }
            });
            if (!pattern[0]) throw new IllegalStateException(site.location() + ": missing checked Entry pattern");
            allocation.checkDerivedInvocation(from, to, opcode);
        }
    }

    void record(Path classes, Map<String, String> provenance) throws IOException {
        var ledger = new StringBuilder("kind\tsource\tsha256\tline\tdeclaration\towner\tmember\tdescriptor\n");
        for (var row : contributions) {
            var source = row.site().unit().sourceName();
            provenance.put(source, digests.get(source));
            var slot = row.slot();
            var model = ClassFile.of().parse(classes.resolve(slot.owner().replace('.', '/') + ".class"));
            if (!slot.member().equals("<type>") && model.methods().stream().noneMatch(m ->
                    m.methodName().equalsString(slot.member()) && m.methodType().equalsString(slot.descriptor())))
                throw new IOException("Missing checked Items classfile slot " + slot);
            ledger.append(String.join("\t", row.role(), source, digests.get(source),
                    Integer.toString(row.syntax().getToken().getLine()), row.declaration().getQualifiedNameString(),
                    slot.owner(), slot.member(), slot.descriptor())).append('\n');
        }
        for (var call : calls) ledger.append("invoke\t").append(call.from()).append('\t').append(call.opcode())
                .append('\t').append(call.target()).append('\n');
        MapItemsSources.recordNative(classes, ledger);
        Files.writeString(classes.resolve(RECORD), ledger, StandardCharsets.UTF_8);
    }
}
