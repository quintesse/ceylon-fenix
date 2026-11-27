package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Linked projections for the checked Iterable index loop and live List tail. */
final class FloatIndexedRuntimeProduct {
    static final String BINDINGS = "float-indexed-bindings.tsv";
    static final String RECORD = """
            source	owner	member	descriptor
            Iterable.ceylon	ceylon.language.Iterable	getFromFirst	(J)Ljava/lang/Object;
            List.ceylon	ceylon.language.List	getFromFirst	(J)Ljava/lang/Object;
            List.ceylon	ceylon.language.List	getRest	()Lceylon/language/List;
            List.ceylon	ceylon.language.List$impl	getRest	()Lceylon/language/List;
            List.ceylon	ceylon.language.List$impl$Sublist	getFromFirst	(J)Ljava/lang/Object;
            List.ceylon	ceylon.language.List$impl$Sublist	getRest	()Lceylon/language/List;
            List.ceylon	ceylon.language.List$impl$Sublist	iterator	()Lceylon/language/Iterator;
            """;

    private FloatIndexedRuntimeProduct() {}

    static void emit(VerifiedStreamUnit iterable, VerifiedSequences lists, Map<String, String> generated) {
        emitIterableIndex(iterable.syntax(), generated);
        verifyList((Tree.InterfaceDefinition) lists.list().syntax());
        generated.compute("ceylon/language/List.java", (path, contents) ->
                contents.replace("List<Element> getRest()", "List<? extends Element> getRest()"));
        generated.compute("ceylon/language/List$impl.java", (path, contents) ->
                contents.substring(0, contents.lastIndexOf("}\n")) + REST.formatted(FLOAT_ADAPTERS, BOTTOM_ASSERTION) + "}\n");
    }

    static void emitIterableIndex(Tree.InterfaceDefinition iterable, Map<String, String> generated) {
        verifyIterable(iterable);
        var streamPath = "ceylon/language/Iterable.java";
        var stream = generated.get(streamPath);
        var boundary = stream.indexOf("\n}\n");
        generated.put(streamPath, stream.substring(0, boundary) + "\n" + """

                    @SuppressWarnings("unchecked")
                    default Element getFromFirst(long index) {
                        long current = 0;
                        var cursor = iterator();
                        for (java.lang.Object element; (element = cursor.next()) != finished_.get_();) {
                            if (current++ == index) return (Element) element;
                        }
                        return null;
                    }
                """.stripTrailing() + stream.substring(boundary));
    }

    static void emitSelectedTail(Tree.InterfaceDefinition checked, boolean listPrefix, Map<String, String> generated) {
        verifyList(checked);
        var tail = REST.formatted("", """
                var owner = elementType.getKlass();
                        target = owner.getPackageName() + "::" + owner.getSimpleName();
                """)
                .replace("List<? extends Element>", "List<Element>")
                .replace("private static AssertionError missingElement", "static AssertionError missingElement")
                .replace("private static void invalidBounds", "static void invalidBounds")
                .replace("""
                                        var element = owner.getFromFirst(index++);
                                        if (element == null && !elementType.containsNull()) throw missingElement(elementType);
                                        return element;
                        """, "                return getElement(index++);\n");
        generated.put("ceylon/language/List$impl.java", """
                package ceylon.language;

                """ + (listPrefix ? "import org.eclipse.ceylon.compiler.java.language.AbstractCallable;\n" : "") + """
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class List$impl<Element> {
                    private final TypeDescriptor elementType;
                    private final List<Element> owner;

                    public List$impl(TypeDescriptor elementType, List<Element> owner) {
                        this.elementType = elementType;
                        this.owner = owner;
                    }
                """ + tail + """
                    private Element getElement(long index) {
                        var element = owner.getFromFirst(index);
                        if (element == null && !elementType.containsNull()) throw missingElement(elementType);
                        return element;
                    }
                """ + (listPrefix ? ListPrefixRuntimeProduct.members() : "") + "}\n");
    }

    private static final String REST = """

                public List<? extends Element> getRest() {
                    return owner.getSize() > 1 ? new Sublist(1, owner.getSize() - 1) : empty();
                }

                @SuppressWarnings("unchecked")
                private List<? extends Element> empty() {
                    return (List<? extends Element>) (List<?>) empty_.get_();
                }

            %s    private final class Sublist implements List<Element>, Iterable<Element, Null> {
                    private final long from;
                    private final long to;

                    private Sublist(long from, long to) {
                        if (from < 0 || to < 0 || from > to) invalidBounds(from, to);
                        this.from = from;
                        this.to = to;
                    }

                    public long getSize() { return to - from + 1; }
                    public Integer getLastIndex() { return Integer.instance(to - from); }

                    public List<? extends Element> getRest() {
                        return getSize() == 1 ? empty() : new Sublist(from + 1, to);
                    }

                    public Element getFromFirst(long index) {
                        return 0 <= index && index <= to - from ? owner.getFromFirst(index + from) : null;
                    }

                    public Iterator<Element> iterator() { return new Cursor(); }

                    private final class Cursor implements Iterator<Element> {
                        private long index = from;

                        public java.lang.Object next() {
                            if (index > to) return finished_.get_();
                            var element = owner.getFromFirst(index++);
                            if (element == null && !elementType.containsNull()) throw missingElement(elementType);
                            return element;
                        }
                    }
                }

                private static AssertionError missingElement(TypeDescriptor elementType) {
                    // The supported union descriptors admit null. A rejected null has a nominal or bottom target.
                    java.lang.String target;
                    %s        var nl = System.lineSeparator();
                    return new AssertionError("Assertion failed" + nl + "\\tviolated is Element null" + nl
                            + "\\t\\texpression has type ceylon.language::null which is not a subtype of " + target);
                }

                private static void invalidBounds(long from, long to) {
                    java.lang.String condition;
                    java.lang.String previous = "";
                    long lhs = from;
                    long rhs = 0;
                    java.lang.String later = "";
                    var nl = System.lineSeparator();
                    if (from < 0) {
                        condition = "from>=0";
                        later = nl + "\\tuntested to>=0" + nl + "\\tuntested from<=to";
                    } else if (to < 0) {
                        previous = nl + "\\tunviolated from>=0";
                        condition = "to>=0";
                        lhs = to;
                        later = nl + "\\tuntested from<=to";
                    } else {
                        previous = nl + "\\tunviolated from>=0" + nl + "\\tunviolated to>=0";
                        condition = "from<=to";
                        rhs = to;
                    }
                    throw new AssertionError("Assertion failed" + previous + nl + "\\tviolated " + condition + later
                            + nl + "\\t\\tleft-hand expression is " + lhs + nl + "\\t\\tright-hand expression is " + rhs);
                }
            """;

    private static final String FLOAT_ADAPTERS = """
                @SuppressWarnings("unchecked")
                public static Iterable<Float, Null> $floatIterable(List<Float> list) {
                    return (Iterable<Float, Null>) (java.lang.Object) list;
                }

                @SuppressWarnings("unchecked")
                public static List<Float> $floatRest(List<Float> list) {
                    return (List<Float>) list.getRest();
                }

            """;

    private static final String BOTTOM_ASSERTION = """
            if (elementType == TypeDescriptor.nothing()) target = "ceylon.language::Nothing";
                    else {
                        var owner = elementType.getKlass();
                        target = owner.getPackageName() + "::" + owner.getSimpleName();
                    }
            """;

    static String omissions(String previous) {
        return previous
                .replace("Only the iterator formal and map default are projected",
                        "The iterator formal and map and getFromFirst defaults are projected")
                .replace("Empty exposes its original map refinement and String uses this JVM interface for construction and traversal.",
                        "Empty retains its map refinement. String, source Float lists and Sublist expose the JVM Iterable interface.")
                .replace("Both adapters delegate to the public List.iterator slot.",
                        "The prefix adapter delegates to List.iterator. Exact source Float lists and Sublist implement both interfaces directly.")
                .replace("List companions outside prefix matching", "List companions outside prefix and live rest")
                .replace("The bounded companion supplies only startsWith and its original binary predicate. Other List defaults remain open.",
                        "The companion supplies startsWith, its original predicate and the live rest and Sublist paths. Other List defaults remain open.")
                .replace("List defaults for size, rest and iterator", "List defaults outside the selected size, rest and cursor paths")
                .replace("The bounded projection uses the checked Empty refinements; other nonempty List defaults are outside this product",
                        "The selected List rest and source Float size defaults use the checked bodies. Other List defaults remain open.");
    }

    private static void verifyIterable(Tree.InterfaceDefinition checked) {
        var model = checked.getDeclarationModel();
        var unit = model.getUnit();
        var indexed = (Function) model.getDirectMember("getFromFirst", null, false);
        var body = checked.getInterfaceBody().getStatements().stream()
                .filter(Tree.MethodDefinition.class::isInstance).map(Tree.MethodDefinition.class::cast)
                .filter(node -> node.getDeclarationModel() == indexed).findFirst().orElseThrow();
        var parameter = indexed.getFirstParameterList().getParameters().getFirst();
        require(indexed.isDefault() && indexed.isShared() && !indexed.isFormal()
                && indexed.getType().isExactly(unit.getOptionalType(model.getTypeParameters().getFirst().getType()))
                && parameter.getType().isExactly(unit.getIntegerType()), "Iterable indexed signature");
        var statements = body.getBlock().getStatements();
        require(statements.size() == 2, "Iterable indexed statements");
        var counter = (Tree.AttributeDeclaration) statements.getFirst();
        var loop = (Tree.ForStatement) statements.getLast();
        var iteration = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var branch = (Tree.IfStatement) loop.getForClause().getBlock().getStatements().getFirst();
        var matched = (Tree.EqualOp) term(condition(branch));
        require(counter.getDeclarationModel().isVariable() && number(value(counter), "0")
                && term(iteration.getSpecifierExpression().getExpression()) instanceof Tree.This
                && matched.getLeftTerm() instanceof Tree.PostfixIncrementOp advance
                && reads(advance.getTerm(), counter.getDeclarationModel()) && reads(matched.getRightTerm(), parameter.getModel())
                && branch.getElseClause() == null
                && reads(result(branch.getIfClause().getBlock()), iteration.getVariable().getDeclarationModel())
                && reads(result(loop.getElseClause().getBlock()), unit.getNullValueDeclaration()), "Iterable cursor, match and miss");
    }

    private static void verifyList(Tree.InterfaceDefinition syntax) {
        var list = syntax.getDeclarationModel();
        var unit = list.getUnit();
        var element = list.getTypeParameters().getFirst().getType();
        var indexed = (Function) list.getDirectMember("getFromFirst", null, false);
        require(indexed.isActual() && indexed.isFormal() && indexed.isShared()
                && indexed.getRefinedDeclaration() == unit.getIterableDeclaration().getDirectMember("getFromFirst", null, false)
                && indexed.getType().isExactly(unit.getOptionalType(element)), "List indexed actual formal");
        var size = list.getDirectMember("size", null, false);
        var last = list.getDirectMember("lastIndex", null, false);
        var sizeBody = (Tree.SumOp) term(value((Tree.AttributeDeclaration) site(syntax.getInterfaceBody(), "size")));
        var lastOrMissing = (Tree.DefaultOp) term(sizeBody.getRightTerm());
        var missing = (Tree.NegativeOp) term(lastOrMissing.getRightTerm());
        require(size.isDefault() && last.isFormal() && number(sizeBody.getLeftTerm(), "1")
                && reads(lastOrMissing.getLeftTerm(), last) && number(missing.getTerm(), "1"), "List size from lastIndex");
        var rest = (Tree.AttributeDeclaration) site(syntax.getInterfaceBody(), "rest");
        var sublist = (Tree.ClassDefinition) site(syntax.getInterfaceBody(), "Sublist");
        var restBody = (Tree.DefaultOp) term(value(rest));
        var choose = (Tree.ThenOp) term(restBody.getLeftTerm());
        var enough = (Tree.LargerOp) term(choose.getLeftTerm());
        var newTail = (Tree.InvocationExpression) term(choose.getRightTerm());
        var bounds = arguments(newTail);
        var upper = (Tree.DifferenceOp) term(bounds.getLast());
        require(reads(enough.getLeftTerm(), size) && number(enough.getRightTerm(), "1")
                && target(newTail) == sublist.getDeclarationModel() && bounds.size() == 2 && number(bounds.getFirst(), "1")
                && reads(upper.getLeftTerm(), size) && number(upper.getRightTerm(), "1") && empty(restBody.getRightTerm()),
                "two ordered size reads and canonical empty");
        verifySublist(sublist, list, indexed, unit.getNullValueDeclaration());
        var getElement = (Tree.MethodDefinition) site(syntax.getInterfaceBody(), "getElement");
        var getElementBody = (Tree.IfStatement) getElement.getBlock().getStatements().getFirst();
        var exists = (Tree.ExistsCondition) getElementBody.getIfClause().getConditionList().getConditions().getFirst();
        var read = (Tree.InvocationExpression) term(((Tree.Variable) exists.getVariable()).getSpecifierExpression().getExpression());
        var miss = getElementBody.getElseClause().getBlock().getStatements();
        var check = (Tree.IsCondition) ((Tree.Assertion) miss.getFirst()).getConditionList().getConditions().getFirst();
        require(!exists.getNot() && target(read) == indexed
                && reads(arguments(read).getFirst(), getElement.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel())
                && reads(result(getElementBody.getIfClause().getBlock()), ((Tree.Variable) exists.getVariable()).getDeclarationModel())
                && !check.getNot() && check.getType().getTypeModel().isExactly(element)
                && reads(check.getVariable().getSpecifierExpression().getExpression(), unit.getNullValueDeclaration())
                && reads(((Tree.Return) miss.getLast()).getExpression(), unit.getNullValueDeclaration()), "getElement presence and null assertion");
    }

    private static void verifySublist(Tree.ClassDefinition sublist, org.eclipse.ceylon.model.typechecker.model.Interface list,
            Function indexed, Declaration nil) {
        var body = sublist.getClassBody();
        var formals = sublist.getDeclarationModel().getParameterList().getParameters();
        var from = formals.getFirst().getModel();
        var to = formals.getLast().getModel();
        var bounds = ((Tree.Assertion) body.getStatements().getFirst()).getConditionList().getConditions();
        require(bounds.size() == 3, "Sublist constructor guards");
        var left = (Tree.LargeAsOp) term(((Tree.BooleanCondition) bounds.get(0)).getExpression());
        var right = (Tree.LargeAsOp) term(((Tree.BooleanCondition) bounds.get(1)).getExpression());
        var order = (Tree.SmallAsOp) term(((Tree.BooleanCondition) bounds.get(2)).getExpression());
        require(reads(left.getLeftTerm(), from) && reads(right.getLeftTerm(), to)
                && number(left.getRightTerm(), "0") && number(right.getRightTerm(), "0")
                && reads(order.getLeftTerm(), from) && reads(order.getRightTerm(), to), "ordered Sublist bounds");
        var subSize = (Tree.SumOp) term(value(refinement(body, "size")));
        require(difference(subSize.getLeftTerm(), to, from) && number(subSize.getRightTerm(), "1")
                && difference(value(refinement(body, "lastIndex")), to, from), "captured size and last index");
        var subRest = (Tree.DefaultOp) term(value(refinement(body, "rest")));
        var restGate = (Tree.ThenOp) term(subRest.getLeftTerm());
        var restTest = (Tree.EqualOp) term(restGate.getLeftTerm());
        var deeper = (Tree.InvocationExpression) term(subRest.getRightTerm());
        var shifted = (Tree.SumOp) term(arguments(deeper).getFirst());
        require(reads(restTest.getLeftTerm(), sublist.getDeclarationModel().getDirectMember("size", null, false))
                && number(restTest.getRightTerm(), "1") && empty(restGate.getRightTerm())
                && target(deeper) == sublist.getDeclarationModel()
                && term(((Tree.QualifiedTypeExpression) deeper.getPrimary()).getPrimary()) instanceof Tree.Outer
                && reads(shifted.getLeftTerm(), from) && number(shifted.getRightTerm(), "1")
                && reads(arguments(deeper).getLast(), to), "nested live tail");
        var subIndex = refinement(body, "getFromFirst");
        var index = ((Function) subIndex.getDeclaration()).getFirstParameterList().getParameters().getFirst().getModel();
        var choice = (Tree.IfExpression) term(value(subIndex));
        var within = (Tree.WithinOp) term(((Tree.BooleanCondition) choice.getIfClause().getConditionList().getConditions().getFirst()).getExpression());
        var read = (Tree.InvocationExpression) term(choice.getIfClause().getExpression());
        var offset = (Tree.SumOp) term(arguments(read).getFirst());
        require(number(within.getLowerBound().getTerm(), "0") && reads(within.getTerm(), index)
                && difference(within.getUpperBound().getTerm(), to, from) && target(read) == indexed
                && term(((Tree.QualifiedMemberExpression) read.getPrimary()).getPrimary()) instanceof Tree.Outer
                && reads(offset.getLeftTerm(), index) && reads(offset.getRightTerm(), from)
                && reads(choice.getElseClause().getExpression(), nil), "bounded virtual index");
        var let = (Tree.LetExpression) term(value(refinement(body, "iterator")));
        var saved = (Tree.Variable) let.getLetClause().getVariables().getFirst();
        require(term(saved.getSpecifierExpression().getExpression()) instanceof Tree.Outer, "captured original list");
        var object = (Tree.ObjectExpression) term(let.getLetClause().getExpression());
        var position = (Tree.AttributeDeclaration) site(object.getClassBody(), "i");
        var pull = (Tree.IfExpression) term(value(refinement(object.getClassBody(), "next")));
        var branch = pull.getIfClause();
        var range = (Tree.SmallAsOp) term(((Tree.BooleanCondition) branch.getConditionList().getConditions().getFirst()).getExpression());
        var step = (Tree.InvocationExpression) term(branch.getExpression());
        require(position.getDeclarationModel().isVariable() && reads(value(position), from)
                && reads(range.getLeftTerm(), position.getDeclarationModel()) && reads(range.getRightTerm(), to)
                && target(step) == list.getDirectMember("getElement", null, false)
                && reads(((Tree.QualifiedMemberExpression) step.getPrimary()).getPrimary(), saved.getDeclarationModel())
                && term(arguments(step).getFirst()) instanceof Tree.PostfixIncrementOp advance
                && reads(advance.getTerm(), position.getDeclarationModel())
                && reads(pull.getElseClause().getExpression(), list.getUnit().getLanguageModuleDeclaration("finished")), "fresh cursor and canonical exhaustion");
    }

    private static Tree.Declaration site(Tree.Body body, String name) {
        return body.getStatements().stream().filter(Tree.Declaration.class::isInstance).map(Tree.Declaration.class::cast)
                .filter(node -> node.getDeclarationModel().getName().equals(name)).findFirst().orElseThrow();
    }

    private static Tree.SpecifierStatement refinement(Tree.Body body, String name) {
        return body.getStatements().stream().filter(Tree.SpecifierStatement.class::isInstance).map(Tree.SpecifierStatement.class::cast)
                .filter(node -> node.getRefinement() && node.getDeclaration().getName().equals(name)).findFirst().orElseThrow();
    }

    private static Tree.Term value(Tree.SpecifierStatement site) {
        return site.getSpecifierExpression().getExpression();
    }

    private static Tree.Term result(Tree.Block body) {
        require(body.getStatements().size() == 1, "single original return");
        return ((Tree.Return) body.getStatements().getFirst()).getExpression();
    }

    private static Tree.Term value(Tree.AttributeDeclaration site) {
        return site.getSpecifierOrInitializerExpression().getExpression();
    }

    private static Tree.Term condition(Tree.IfStatement branch) {
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1, "single original condition");
        return ((Tree.BooleanCondition) conditions.getFirst()).getExpression();
    }

    private static List<Tree.Term> arguments(Tree.InvocationExpression call) {
        require(call.getNamedArgumentList() == null, "original listed operands");
        return call.getPositionalArgumentList().getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                .map(argument -> (Tree.Term) argument.getExpression()).toList();
    }

    private static Declaration target(Tree.InvocationExpression call) {
        return ((Tree.MemberOrTypeExpression) call.getPrimary()).getDeclaration();
    }

    private static boolean empty(Tree.Term input) {
        return term(input) instanceof Tree.Tuple tuple && tuple.getSequencedArgument() == null;
    }

    private static boolean difference(Tree.Term input, Declaration left, Declaration right) {
        return term(input) instanceof Tree.DifferenceOp subtract
                && reads(subtract.getLeftTerm(), left) && reads(subtract.getRightTerm(), right);
    }

    private static boolean number(Tree.Term input, String number) {
        return term(input) instanceof Tree.NaturalLiteral literal && literal.getText().equals(number);
    }

    private static boolean reads(Tree.Term input, Declaration expected) {
        if (!(term(input) instanceof Tree.StaticMemberOrTypeExpression read)) return false;
        var declaration = read.getDeclaration();
        while (declaration instanceof TypedDeclaration typed && typed.getOriginalDeclaration() != null)
            declaration = typed.getOriginalDeclaration();
        return declaration == expected;
    }

    private static Tree.Term term(Tree.Term input) {
        while (input instanceof Tree.Expression expression) input = expression.getTerm();
        return input;
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var list = loader.loadClass(LanguageRuntime.LIST);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var companion = loader.loadClass(ListPrefixRuntimeProduct.OWNER);
        var lookup = MethodHandles.publicLookup();
        var indexed = MethodType.methodType(Object.class, long.class);
        lookup.findVirtual(list, "getFromFirst", indexed);
        lookup.findVirtual(iterable, "getFromFirst", indexed);
        lookup.findVirtual(companion, "getRest", MethodType.methodType(list));
        require(iterable.getDeclaredMethod("getFromFirst", long.class).isDefault()
                && java.lang.reflect.Modifier.isAbstract(list.getDeclaredMethod("getFromFirst", long.class).getModifiers())
                && !iterable.isAssignableFrom(list), "independent indexed dispatch owners");
    }

    private static void require(boolean okay, String subject) {
        if (!okay) throw new IllegalStateException("Unexpected checked Float indexed projection: " + subject);
    }
}
