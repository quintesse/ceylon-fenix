package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.Opcode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;

final class CheckedNestedIterableBody {
    private static final String OWNER = LanguageRuntime.ITERABLE;
    private static final String CHAINED = IterableNestedProduct.CHAINED;
    private static final Slot OPEN = new Slot(OWNER, "iterator", "()" + ITERATOR);
    private static final Slot NEXT = new Slot(LanguageRuntime.ITERATOR, "next", "()" + OBJECT);
    private static final Slot FINISHED = new Slot("ceylon.language.finished_", "get_", "()Lceylon/language/Finished;");
    private static final Slot EMPTY_CURSOR = new Slot("ceylon.language.emptyIterator_", "get_", "()" + ITERATOR);
    private static final Slot PAIR = new Slot(LanguageRuntime.TUPLE, "pair", "(" + TYPE + TYPE + OBJECT + OBJECT + ")Lceylon/language/Tuple;");

    record Clause(String role, Node syntax, Tree.Expression expression, Slot consumer, Slot target) {}

    static String nested(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Tree.Declaration syntax,
            Slot body, boolean expand, StringBuilder objects, java.util.function.Consumer<Clause> trace) {
        var expression = specification(syntax);
        if (!(expression instanceof Tree.SequenceEnumeration listing)) throw missing(expression, "a nested comprehension");
        var checked = CheckedProducerSyntax.nested(listing);
        if (checked == null) throw missing(listing, "two checked for clauses and a yield");
        var outer = checked.outerIterator().getVariable().getDeclarationModel();
        var inner = checked.innerIterator().getVariable().getDeclarationModel();
        var outerSource = checked.outerIterator().getSpecifierExpression().getExpression();
        var innerSource = checked.innerIterator().getSpecifierExpression().getExpression();
        if (outer.isVariable() || inner.isVariable() || !iteratorInput(outerSource) || !iteratorInput(innerSource))
            throw missing(listing, "checked immutable nested bindings");
        var formal = ((Tree.MethodDeclaration)syntax).getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        var yield = checked.yield().getExpression().getTerm();
        if (expand) {
            read(outerSource.getTerm(), formal);
            read(innerSource.getTerm(), outer);
            read(yield, inner);
        } else {
            if (!(outerSource.getTerm() instanceof Tree.This) || !(yield instanceof Tree.Tuple tuple))
                throw missing(listing, "the original product receiver and tuple yield");
            read(innerSource.getTerm(), formal);
            var operands = tuple.getSequencedArgument().getPositionalArguments();
            if (operands.size() != 2) throw missing(tuple, "two tuple positions");
            read(((Tree.ListedArgument) operands.getFirst()).getExpression().getTerm(), outer);
            read(((Tree.ListedArgument) operands.getLast()).getExpression().getTerm(), inner);
        }
        var simple = expand ? "Iterable$expand" : "Iterable$product";
        var view = "ceylon.language." + simple + "$View";
        var cursor = "ceylon.language." + simple + "$Cursor";
        var ctor = new Slot(view, "<init>", "(" + TYPE + TYPE + TYPE + TYPE + ITERABLE + ITERABLE + ")V");
        var opened = new Slot(view, "iterator", "()" + ITERATOR);
        var cursorCtor = new Slot(cursor, "<init>", "(" + TYPE + TYPE + TYPE + ITERATOR + ITERABLE + ")V");
        var next = new Slot(cursor, "next", "()" + OBJECT);
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, view, source.path());
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, cursor, source.path());
        for (var slot : List.of(ctor, opened, cursorCtor, next)) IterableNestedProduct.derived(allocation, source, syntax, slot);
        audit(allocation, body, ctor, Opcode.INVOKESPECIAL);
        audit(allocation, opened, OPEN, Opcode.INVOKEINTERFACE);
        audit(allocation, opened, cursorCtor, Opcode.INVOKESPECIAL);
        audit(allocation, next, OPEN, Opcode.INVOKEINTERFACE);
        audit(allocation, next, NEXT, Opcode.INVOKEINTERFACE);
        audit(allocation, next, FINISHED, Opcode.INVOKESTATIC);
        if (!expand) edge(allocation, yield, yield.getUnit().getTupleDeclaration(), next, PAIR, Opcode.INVOKESTATIC);
        trace.accept(new Clause("outer-generator", checked.outer(), outerSource, opened, OPEN));
        trace.accept(new Clause("inner-generator", checked.inner(), innerSource, next, OPEN));
        trace.accept(new Clause("yield", checked.yield(), checked.yield().getExpression(), next, expand ? null : PAIR));
        objects.append("""
                final class %1$s$View extends ceylon.language.impl.BaseIterable<java.lang.Object,Null> {
                    private final TypeDescriptor result;
                    private final TypeDescriptor leftElement;
                    private final TypeDescriptor rightElement;
                    private final Iterable<?,?> left;
                    private final Iterable<?,?> right;

                    %1$s$View(TypeDescriptor result, TypeDescriptor absence, TypeDescriptor leftElement,
                            TypeDescriptor rightElement, Iterable<?,?> left, Iterable<?,?> right) {
                        super(result, absence);
                        this.result = result;
                        this.leftElement = leftElement;
                        this.rightElement = rightElement;
                        this.left = left;
                        this.right = right;
                    }

                    @Override public Iterator<java.lang.Object> iterator() {
                        return new %1$s$Cursor(result, leftElement, rightElement, left.iterator(), right);
                    }
                }

                final class %1$s$Cursor extends ceylon.language.impl.BaseIterator<java.lang.Object> {
                    private final TypeDescriptor leftElement;
                    private final TypeDescriptor rightElement;
                    private final Iterator<?> outer;
                    private final Iterable<?,?> right;
                    private Iterator<?> inner;
                    private java.lang.Object leftValue;
                    private boolean exhausted;

                    %1$s$Cursor(TypeDescriptor result, TypeDescriptor leftElement, TypeDescriptor rightElement,
                            Iterator<?> outer, Iterable<?,?> right) {
                        super(result);
                        this.leftElement = leftElement;
                        this.rightElement = rightElement;
                        this.outer = outer;
                        this.right = right;
                    }

                    @Override public java.lang.Object next() {
                        if (exhausted) return finished_.get_();
                        while (true) {
                            if (inner != null) {
                                var value = inner.next();
                                if (value != finished_.get_()) return %2$s;
                            }
                            leftValue = outer.next();
                            if (leftValue == finished_.get_()) {
                                inner = null;
                                exhausted = true;
                                return leftValue;
                            }
                            inner = %3$s.iterator();
                        }
                    }
                }
                """.formatted(simple, expand ? "value" : "Tuple.pair(leftElement, rightElement, leftValue, value)",
                        expand ? "((Iterable<?,?>) leftValue)" : "right"));
        var result = expand ? "element" : "TypeDescriptor.klass(Tuple.class, TypeDescriptor.tupleUnion(element, otherElement), element, "
                + "TypeDescriptor.klass(Tuple.class, otherElement, otherElement, TypeDescriptor.klass(Empty.class)))";
        return "        return new " + simple + "$View(" + result + ", TypeDescriptor.tupleUnion("
                + (expand ? "outerAbsent, innerAbsent), null, null, receiver, null" : "absent, otherAbsent), element, otherElement, receiver, other") + ");\n";
    }

    static String flatMap(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Tree.Declaration syntax, Slot body) {
        var expression = specification(syntax);
        if (!(expression instanceof Tree.InvocationExpression outer) || !(operand(outer) instanceof Tree.InvocationExpression map))
            throw missing(expression, "expand of a virtual map call");
        var unit = syntax.getUnit();
        var expand = unit.getLanguageModuleDeclaration("expand");
        var mapped = unit.getIterableDeclaration().getDirectMember("map", null, false);
        target(outer, expand);
        target(map, mapped);
        var formal = ((Tree.MethodDeclaration)syntax).getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        read(operand(map), formal);
        edge(allocation, map, mapped, body, new Slot(OWNER, "map", IterableCompanionProduct.Operation.MAP.publicDescriptor), Opcode.INVOKEINTERFACE);
        edge(allocation, outer, expand, body, IterableNestedProduct.EXPAND_SLOT, Opcode.INVOKESTATIC);
        return """
                        var mappedElement = TypeDescriptor.klass(Iterable.class, result, otherAbsent);
                        return expand_.expand(result, absent, otherAbsent, receiver.map(mappedElement, collecting));
                """;
    }

    static String chain(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Tree.Declaration syntax, Slot body, StringBuilder objects) {
        var expression = specification(syntax);
        if (!(expression instanceof Tree.ObjectExpression object)) throw missing(expression, "the chain refinement object");
        var name = "ceylon.language.Iterable$Chain";
        var ctor = new Slot(name, "<init>", "(" + TYPE + TYPE + TYPE + TYPE + ITERABLE + ITERABLE + ")V");
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, name, source.path());
        IterableNestedProduct.derived(allocation, source, syntax, ctor);
        audit(allocation, body, ctor, Opcode.INVOKESPECIAL);
        var formal = ((Tree.MethodDeclaration)syntax).getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        var members = new StringBuilder();
        var expected = new java.util.HashSet<>(List.of("empty", "size", "any", "contains", "count", "each", "every", "find", "findLast", "iterator"));
        for (var statement : object.getClassBody().getStatements()) {
            Declaration model = statement instanceof Tree.SpecifierStatement specifier ? specifier.getDeclaration()
                    : ((Tree.Declaration)statement).getDeclarationModel();
            var member = model.getName();
            if (!expected.remove(member)) throw missing(statement, "one original chain refinement");
            var root = syntax.getUnit().getIterableDeclaration().getDirectMember(member, null, false);
            if (model.getRefinedDeclaration() != root && model.getRefinedDeclaration() != root.getRefinedDeclaration())
                throw missing(statement, "the checked Iterable refinement " + member);
            var slot = refinement(name, member);
            var origin = IterablePredicateProduct.scopeAnchor(allocation, syntax, statement);
            IterableNestedProduct.derived(allocation, source, origin, slot);
            var descriptor = slot.descriptor();
            var parameter = descriptor.startsWith("(" + CALLABLE) ? "Callable<? extends "
                    + (member.equals("each") ? "java.lang.Object" : "Boolean") + "> argument"
                    : descriptor.startsWith("(" + OBJECT) ? "java.lang.Object argument" : "";
            var result = descriptor.endsWith("Z") ? "boolean" : descriptor.endsWith("J") ? "long" : member.equals("iterator")
                    ? "Iterator<java.lang.Object>" : "java.lang.Object";
            members.append("    @Override public ").append(result).append(' ').append(slot.member()).append('(').append(parameter).append(") {\n");
            var callback = model instanceof org.eclipse.ceylon.model.typechecker.model.Function function
                    && !function.getFirstParameterList().getParameters().isEmpty()
                    ? function.getFirstParameterList().getParameters().getFirst().getModel() : null;
            if (statement instanceof Tree.SpecifierStatement specifier) {
                var checked = specifier.getSpecifierExpression().getExpression().getTerm();
                if (member.equals("iterator")) {
                    if (!(checked instanceof Tree.InvocationExpression invocation)
                            || !(invocation.getPrimary() instanceof Tree.BaseTypeExpression constructor)
                            || !constructor.getDeclaration().getName().equals("ChainedIterator")) throw missing(checked, "the checked ChainedIterator constructor");
                    var operands = invocation.getPositionalArgumentList().getPositionalArguments();
                    if (operands.size() != 2 || !(((Tree.ListedArgument)operands.getFirst()).getExpression().getTerm() instanceof Tree.Outer))
                        throw missing(checked, "the original chain cursor operands");
                    read(((Tree.ListedArgument)operands.getLast()).getExpression().getTerm(), formal);
                    edge(allocation, invocation, constructor.getDeclaration(), slot, IterableNestedProduct.CHAINED_CTOR, Opcode.INVOKESPECIAL);
                    members.append("        return new ChainedIterator(leftElement, rightElement, left, right);\n");
                } else if (checked instanceof Tree.DefaultOp defaulted) {
                    var left = chainAccess(allocation, defaulted.getLeftTerm(), formal, root, slot, callback);
                    var right = chainAccess(allocation, defaulted.getRightTerm(), formal, root, slot, callback);
                    members.append("        var present = ").append(left).append(";\n        return present == null ? ")
                            .append(right).append(" : present;\n");
                } else if (checked instanceof Tree.BinaryOperatorExpression binary) {
                    var operator = switch (binary) {
                        case Tree.AndOp ignored -> " && ";
                        case Tree.OrOp ignored -> " || ";
                        case Tree.SumOp ignored -> " + ";
                        default -> throw missing(binary, "a checked chain binary refinement");
                    };
                    members.append("        return ").append(chainAccess(allocation, binary.getLeftTerm(), formal, root, slot, callback))
                            .append(operator).append(chainAccess(allocation, binary.getRightTerm(), formal, root, slot, callback)).append(";\n");
                } else throw missing(checked, "an original chain expression refinement");
            } else if (statement instanceof Tree.MethodDefinition method && member.equals("each")) {
                for (var effect : method.getBlock().getStatements()) {
                    if (!(effect instanceof Tree.ExpressionStatement call)) throw missing(effect, "a checked chain each effect");
                    members.append("        ").append(chainAccess(allocation, call.getExpression().getTerm(), formal, root, slot, callback)).append(";\n");
                }
                members.append("        return null;\n");
            } else throw missing(statement, "an executable checked chain refinement");
            members.append("    }\n");
        }
        if (!expected.isEmpty()) throw missing(object, "all chain refinements " + expected);
        objects.append("""
                final class Iterable$Chain extends ceylon.language.impl.BaseIterable<java.lang.Object,Null> {
                    private final TypeDescriptor leftElement;
                    private final TypeDescriptor rightElement;
                    private final Iterable<?,?> left;
                    private final Iterable<?,?> right;

                    Iterable$Chain(TypeDescriptor element, TypeDescriptor absence, TypeDescriptor leftElement,
                            TypeDescriptor rightElement, Iterable<?,?> left, Iterable<?,?> right) {
                        super(element, absence);
                        this.leftElement = leftElement;
                        this.rightElement = rightElement;
                        this.left = left;
                        this.right = right;
                    }
                """).append(members).append("}\n");
        return """
                        var intersection = absent.containsNull() && otherAbsent.containsNull() ? Null.$TypeDescriptor$ : TypeDescriptor.NothingType;
                        return new Iterable$Chain(TypeDescriptor.tupleUnion(element, otherElement), intersection, element, otherElement, receiver, other);
                """;
    }

    private static String chainAccess(CheckedRuntimeAllocation allocation, Tree.Term term, Declaration other,
            Declaration root, Slot caller, Declaration argument) {
        var primary = term instanceof Tree.InvocationExpression invocation ? invocation.getPrimary() : term;
        if (!(primary instanceof Tree.QualifiedMemberExpression member)
                || member.getDeclaration() != root && member.getDeclaration() != root.getRefinedDeclaration())
            throw missing(primary, "an original virtual chain target");
        if (argument != null) read(operand((Tree.InvocationExpression)term), argument);
        var receiver = member.getPrimary() instanceof Tree.Outer ? "left" : "right";
        if (receiver.equals("right")) read(member.getPrimary(), other);
        var slot = refinement(OWNER, root.getName());
        if (root.getName().equals("contains")) {
            var target = IterableNestedProduct.CHECKED_CONTAINS;
            edge(allocation, term, member.getDeclaration(), caller, target, Opcode.INVOKESTATIC);
            return "Iterable." + target.member() + "(" + receiver + ", " + receiver + "Element, argument)";
        }
        edge(allocation, term, member.getDeclaration(), caller, slot, Opcode.INVOKEINTERFACE);
        return receiver + "." + slot.member() + "(" + (argument != null ? "argument" : "") + ")";
    }

    private static Slot refinement(String owner, String member) {
        return switch (member) {
            case "empty" -> new Slot(owner, "getEmpty", "()Z");
            case "size" -> new Slot(owner, "getSize", "()J");
            case "contains" -> new Slot(owner, member, "(" + OBJECT + ")Z");
            case "any", "every" -> new Slot(owner, member, "(" + CALLABLE + ")Z");
            case "count" -> new Slot(owner, member, "(" + CALLABLE + ")J");
            case "each", "find", "findLast" -> new Slot(owner, member, "(" + CALLABLE + ")" + OBJECT);
            case "iterator" -> new Slot(owner, member, "()" + ITERATOR);
            default -> throw new IllegalArgumentException(member);
        };
    }

    static String chained(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Tree.Declaration syntax) {
        if (!(syntax instanceof Tree.ClassDefinition checked)) throw missing(syntax, "the checked ChainedIterator class");
        var declarations = declarations(checked.getClassBody().getStatements());
        var iter = (Tree.AttributeDeclaration) declarations.get("iter");
        var more = (Tree.AttributeDeclaration) declarations.get("more");
        var next = (Tree.MethodDefinition) declarations.get("next");
        var text = (Tree.SpecifierStatement) declarations.get("string");
        if (declarations.size() != 4 || !(term(iter) instanceof Tree.InvocationExpression open)
                || !(open.getPrimary() instanceof Tree.QualifiedMemberExpression first)
                || next.getBlock().getStatements().size() != 2
                || !(text.getSpecifierExpression().getExpression().getTerm() instanceof Tree.StringTemplate template))
            throw missing(checked, "checked ChainedIterator initializers and cursor body");
        var formals = checked.getParameterList().getParameters();
        read(first.getPrimary(), formals.getFirst().getParameterModel().getModel());
        var nextStatements = next.getBlock().getStatements();
        if (!(nextStatements.getFirst() instanceof Tree.AttributeDeclaration saved) || !(term(saved) instanceof Tree.InvocationExpression pull)
                || !(nextStatements.getLast() instanceof Tree.IfStatement switched)
                || !(switched.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition condition)
                || !(condition.getExpression().getTerm() instanceof Tree.AndOp conjunction)
                || !(conjunction.getRightTerm() instanceof Tree.IsOp finished)
                || finished.getType().getTypeModel().getDeclaration() != syntax.getUnit().getLanguageModuleDeclaration("Finished"))
            throw missing(next, "the checked one-time Finished switch");
        read(conjunction.getLeftTerm(), more.getDeclarationModel());
        read(finished.getTerm(), saved.getDeclarationModel());
        checkCursor(pull, iter.getDeclarationModel(), "next");
        var switchBody = switched.getIfClause().getBlock().getStatements();
        if (switchBody.size() != 3 || !(switchBody.getFirst() instanceof Tree.SpecifierStatement second)
                || second.getDeclaration() != iter.getDeclarationModel()
                || !(second.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression secondOpen)
                || !(switchBody.get(1) instanceof Tree.SpecifierStatement clear) || clear.getDeclaration() != more.getDeclarationModel()
                || !(switchBody.getLast() instanceof Tree.Return fresh) || !(fresh.getExpression().getTerm() instanceof Tree.InvocationExpression nextPull)
                || !(switched.getElseClause().getBlock().getStatements().getFirst() instanceof Tree.Return unchanged))
            throw missing(switched, "the checked second acquisition, switch update and exact return values");
        checkCursor(secondOpen, formals.getLast().getParameterModel().getModel(), "iterator");
        checkCursor(nextPull, iter.getDeclarationModel(), "next");
        read(unchanged.getExpression().getTerm(), saved.getDeclarationModel());
        read(clear.getSpecifierExpression().getExpression().getTerm(), syntax.getUnit().getLanguageModuleDeclaration("false"));
        var actualNext = new Slot(CHAINED, "next", "()" + OBJECT);
        var string = new Slot(CHAINED, "toString", "()Ljava/lang/String;");
        for (var member : List.of(actualNext, string)) IterableNestedProduct.derived(allocation, source, syntax, member);
        edge(allocation, open, first.getDeclaration(), IterableNestedProduct.CHAINED_CTOR, OPEN, Opcode.INVOKEINTERFACE);
        edge(allocation, secondOpen, first.getDeclaration(), actualNext, OPEN, Opcode.INVOKEINTERFACE);
        for (var site : List.of(pull, nextPull))
            edge(allocation, site, syntax.getUnit().getIteratorDeclaration().getDirectMember("next", null, false), actualNext, NEXT, Opcode.INVOKEINTERFACE);
        var literal = template.getStringLiterals();
        return """
                package ceylon.language;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                final class ChainedIterator extends ceylon.language.impl.BaseIterator<java.lang.Object> {
                    private final TypeDescriptor leftElement;
                    private final TypeDescriptor rightElement;
                    private final Iterable<?,?> first;
                    private final Iterable<?,?> second;
                    private Iterator<?> iter;
                    private boolean more;

                    ChainedIterator(TypeDescriptor leftElement, TypeDescriptor rightElement, Iterable<?,?> first, Iterable<?,?> second) {
                        super(TypeDescriptor.tupleUnion(leftElement, rightElement));
                        this.leftElement = leftElement;
                        this.rightElement = rightElement;
                        this.first = first;
                        this.second = second;
                        iter = first.iterator();
                        more = %s;
                    }

                    @Override public java.lang.Object next() {
                        var element = iter.next();
                        if (more && element == finished_.get_()) {
                            iter = second.iterator();
                            more = false;
                            return iter.next();
                        }
                        return element;
                    }

                    @Override public java.lang.String toString() {
                        return %s + Iterable.$sourceViewString$(leftElement, first) + %s
                                + Iterable.$sourceViewString$(rightElement, second) + %s;
                    }
                }
                """.formatted(((Tree.BaseMemberExpression)term(more)).getDeclaration().getName(),
                        quote(literal.getFirst().getText()), quote(literal.get(1).getText()), quote(literal.getLast().getText()));
    }

    static String cycled(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Tree.Declaration syntax, Slot body, StringBuilder objects) {
        if (!(specification(syntax) instanceof Tree.ObjectExpression object)) throw missing(syntax, "a cycled producer");
        var members = declarations(object.getClassBody().getStatements());
        var size = (Tree.AttributeGetterDefinition)members.get("size");
        if (members.size() != 4 || size.getBlock().getStatements().size() != 1
                || !(size.getBlock().getStatements().getFirst() instanceof Tree.Assertion assertion)
                || !(assertion.getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition condition))
            throw missing(object, "the original cycled getter and size assertion");
        var cycleText = stringTemplate(members.get("string"));
        var iteratorBody = ((Tree.SpecifierStatement) members.get("iterator")).getSpecifierExpression().getExpression().getTerm();
        if (!(iteratorBody instanceof Tree.ObjectExpression instance)) throw missing(iteratorBody, "the checked cycled cursor");
        var cursorMembers = declarations(instance.getClassBody().getStatements());
        var state = (Tree.AttributeDeclaration) cursorMembers.get("iter");
        var cursorNext = (Tree.MethodDefinition) cursorMembers.get("next");
        var cursorString = ((Tree.SpecifierStatement) cursorMembers.get("string")).getSpecifierExpression().getExpression().getTerm();
        if (!(cursorString instanceof Tree.SumOp textAppend) || !(textAppend.getRightTerm() instanceof Tree.StringLiteral cursorSuffix))
            throw missing(cursorString, "the checked cycled cursor string suffix");
        var sourceEmpty = syntax.getUnit().getLanguageModuleDeclaration("emptyIterator");
        read(term(state), sourceEmpty);
        if (cursorNext.getBlock().getStatements().size() != 1
                || !(cursorNext.getBlock().getStatements().getFirst() instanceof Tree.IfStatement branch)
                || !(branch.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.IsCondition conditionNext)
                || !conditionNext.getNot() || !(conditionNext.getVariable().getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression oldPull))
            throw missing(cursorNext, "the checked non-Finished guard");
        checkCursor(oldPull, state.getDeclarationModel(), "next");
        var fallback = branch.getElseClause().getBlock().getStatements();
        if (fallback.size() != 2 || !(fallback.getFirst() instanceof Tree.SpecifierStatement restart)
                || restart.getDeclaration() != state.getDeclarationModel()
                || !(restart.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression open)
                || !(fallback.getLast() instanceof Tree.Return result)
                || !(result.getExpression().getTerm() instanceof Tree.InvocationExpression firstPull))
            throw missing(branch, "the single checked restart and pull");
        checkCursor(open, ((Tree.Declaration) members.get("orig")).getDeclarationModel(), "iterator");
        checkCursor(firstPull, state.getDeclarationModel(), "next");
        var objectNames = List.of("ceylon.language.Iterable$Cycled", "ceylon.language.Iterable$Cycled$Cursor");
        for (var owner : objectNames) allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, owner, source.path());
        var view = objectNames.getFirst();
        var cursor = objectNames.getLast();
        var constructor = new Slot(view, "<init>", "(" + TYPE + TYPE + ITERABLE + ")V");
        var cursorCtor = new Slot(cursor, "<init>", "(" + TYPE + ITERABLE + ")V");
        var iterator = new Slot(view, "iterator", "()" + ITERATOR);
        var next = new Slot(cursor, "next", "()" + OBJECT);
        for (var slot : List.of(constructor, cursorCtor, iterator, next,
                new Slot(view, "getSize", "()J"), new Slot(view, "toString", "()Ljava/lang/String;"),
                new Slot(cursor, "toString", "()Ljava/lang/String;"))) IterableNestedProduct.derived(allocation, source, syntax, slot);
        audit(allocation, body, constructor, Opcode.INVOKESPECIAL);
        audit(allocation, iterator, cursorCtor, Opcode.INVOKESPECIAL);
        audit(allocation, cursorCtor, EMPTY_CURSOR, Opcode.INVOKESTATIC);
        edge(allocation, open, syntax.getUnit().getIterableDeclaration().getDirectMember("iterator", null, false), next, OPEN, Opcode.INVOKEINTERFACE);
        for (var pull : List.of(oldPull, firstPull))
            edge(allocation, pull, syntax.getUnit().getIteratorDeclaration().getDirectMember("next", null, false), next, NEXT, Opcode.INVOKEINTERFACE);
        var reason = assertion.getAnnotationList().getAnonymousAnnotation().getStringLiteral().getText();
        var test = ((Tree.BaseMemberExpression) condition.getExpression().getTerm()).getDeclaration().getName();
        if (!test.equals("false")) throw missing(condition, "the original infinite-size prohibition");
        objects.append("""
                final class Iterable$Cycled extends ceylon.language.impl.BaseIterable<java.lang.Object,Null> {
                    private final TypeDescriptor element;
                    private final Iterable<?,?> outer;

                    Iterable$Cycled(TypeDescriptor element, TypeDescriptor absent, Iterable<?,?> outer) {
                        super(element, absent);
                        this.element = element;
                        this.outer = outer;
                    }

                    @Override public long getSize() { throw new AssertionError(%s); }

                    @Override public java.lang.String toString() {
                        return %s + Iterable.$sourceViewString$(element, outer) + %s;
                    }

                    @Override public Iterator<java.lang.Object> iterator() { return new Cursor(element, outer); }

                    static final class Cursor extends ceylon.language.impl.BaseIterator<java.lang.Object> {
                        private final TypeDescriptor element;
                        private final Iterable<?,?> outer;
                        private Iterator<?> iter = emptyIterator_.get_();

                        Cursor(TypeDescriptor element, Iterable<?,?> outer) {
                            super(element);
                            this.element = element;
                            this.outer = outer;
                        }

                        @Override public java.lang.Object next() {
                            var next = iter.next();
                            if (next != finished_.get_()) return next;
                            iter = outer.iterator();
                            return iter.next();
                        }

                        @Override public java.lang.String toString() {
                            return %s + Iterable.$sourceViewString$(element, outer) + %s + %s;
                        }
                    }
                }
                """.formatted(quote(reason), quote(cycleText.getFirst().getText()), quote(cycleText.getLast().getText()),
                        quote(cycleText.getFirst().getText()), quote(cycleText.getLast().getText()), quote(cursorSuffix.getText())));
        return "        return (Iterable) new Iterable$Cycled(element, absent, receiver);\n";
    }

    static String contains(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Tree.Declaration syntax, Slot body, StringBuilder objects) {
        var term = specification(syntax);
        if (!(term instanceof Tree.InvocationExpression call) || !(operand(call) instanceof Tree.FunctionArgument predicate)
                || !(predicate.getExpression().getTerm() instanceof Tree.IfExpression guarded)
                || !(guarded.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.ExistsCondition guard)
                || !(guard.getVariable() instanceof Tree.Variable narrowed)
                || !(guarded.getIfClause().getExpression().getTerm() instanceof Tree.EqualOp equality))
            throw missing(term, "the original guarded equality passed to any");
        var unit = syntax.getUnit();
        var any = unit.getIterableDeclaration().getDirectMember("any", null, false);
        target(call, any);
        var sought = ((Tree.MethodDeclaration) syntax).getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        read(equality.getLeftTerm(), narrowed.getDeclarationModel());
        read(equality.getRightTerm(), sought);
        read(guarded.getElseClause().getExpression().getTerm(), unit.getLanguageModuleDeclaration("false"));
        edge(allocation, call, any, body, refinement(OWNER, "any"), Opcode.INVOKEINTERFACE);
        var predicateOwner = "ceylon.language.Iterable$ContainsPredicate";
        var ctor = new Slot(predicateOwner, "<init>", "(" + TYPE + OBJECT + ")V");
        var invoke = new Slot(predicateOwner, "$call$", "(" + OBJECT + ")Lceylon/language/Boolean;");
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, predicateOwner, source.path());
        IterableNestedProduct.derived(allocation, source, syntax, ctor);
        IterableNestedProduct.derived(allocation, source, syntax, invoke);
        audit(allocation, body, ctor, Opcode.INVOKESPECIAL);
        audit(allocation, invoke, new Slot("java.lang.Object", "equals", "(" + OBJECT + ")Z"), Opcode.INVOKEVIRTUAL);
        objects.append("""
                final class Iterable$ContainsPredicate extends org.eclipse.ceylon.compiler.java.language.AbstractCallable<Boolean> {
                    private final java.lang.Object element;

                    Iterable$ContainsPredicate(TypeDescriptor input, java.lang.Object element) {
                        super(Boolean.$TypeDescriptor$, TypeDescriptor.klass(Tuple.class, input, input, TypeDescriptor.klass(Empty.class)),
                                "Iterable.contains", (short)-1);
                        this.element = element;
                    }

                    @Override public Boolean $call$(java.lang.Object value) {
                        return Boolean.instance(value != null && value.equals(element));
                    }
                }
                """);
        return """
                    default boolean contains(java.lang.Object element) { return $contains$nested$(this, element); }

                    static boolean $contains$nestedChecked$(Iterable<?,?> receiver, TypeDescriptor input, java.lang.Object element) {
                        return Iterable$ViewBinding.call(receiver, input, null, () -> receiver.contains(element));
                    }

                    static boolean $contains$nested$(Iterable<?,?> receiver, java.lang.Object element) {
                        TypeDescriptor input;
                        try { input = receiver.$viewElementType$(); }
                        catch (IllegalArgumentException unavailable) { input = TypeDescriptor.klass(java.lang.Object.class); }
                        return receiver.any(new Iterable$ContainsPredicate(input, element));
                    }
                """;
    }

    private static Tree.Term specification(Tree.Declaration syntax) {
        return switch (syntax) {
            case Tree.MethodDeclaration method -> method.getSpecifierExpression().getExpression().getTerm();
            case Tree.AttributeDeclaration attribute -> term(attribute);
            default -> throw missing(syntax, "a checked expression body");
        };
    }

    private static List<Tree.StringLiteral> stringTemplate(Tree.Statement syntax) {
        var expression = ((Tree.SpecifierStatement)syntax).getSpecifierExpression().getExpression().getTerm();
        if (!(expression instanceof Tree.StringTemplate template) || template.getExpressions().size() != 1)
            throw missing(expression, "one checked string interpolation");
        return template.getStringLiterals();
    }

    private static void checkCursor(Tree.InvocationExpression call, Declaration receiver, String name) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !member.getDeclaration().getName().equals(name) || !call.getPositionalArgumentList().getPositionalArguments().isEmpty())
            throw missing(call, "the checked cursor call " + name);
        read(member.getPrimary(), receiver);
    }

    private static Tree.Term term(Tree.AttributeDeclaration syntax) {
        return syntax.getSpecifierOrInitializerExpression().getExpression().getTerm();
    }

    private static boolean iteratorInput(Tree.Expression expression) {
        return expression.getTypeModel().getSupertype(expression.getUnit().getIterableDeclaration()) != null;
    }

    private static Tree.Term operand(Tree.InvocationExpression invocation) {
        return ((Tree.ListedArgument)invocation.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression().getTerm();
    }

    private static void target(Tree.InvocationExpression invoke, Declaration expected) {
        if (!(invoke.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member) || member.getDeclaration() != expected)
            throw missing(invoke, "the checked invocation " + expected);
    }

    private static void read(Tree.Term syntax, Declaration expected) {
        if (!(syntax instanceof Tree.BaseMemberExpression member) || member.getDeclaration() != expected)
            throw missing(syntax, "the checked binding " + expected);
    }

    private static Map<String,Tree.Statement> declarations(List<Tree.Statement> statements) {
        var result = new HashMap<String,Tree.Statement>();
        for (var member : statements) {
            var model = member instanceof Tree.SpecifierStatement specifier ? specifier.getDeclaration() : ((Tree.Declaration)member).getDeclarationModel();
            result.put(model.getName(), member);
        }
        return result;
    }

    private static void edge(CheckedRuntimeAllocation allocation, Node site, Declaration declaration, Slot from, Slot to, Opcode opcode) {
        var anchor = allocation.graph().expressionSite(site);
        if (anchor != null && allocation.graph().expressions(anchor).stream().anyMatch(e -> e.syntax() == site && e.target() == declaration))
            allocation.contributionCall(anchor.syntax(), site, declaration, from, to, opcode);
        else audit(allocation, from, to, opcode);
    }

    private static void audit(CheckedRuntimeAllocation allocation, Slot caller, Slot target, Opcode opcode) {
        allocation.checkDerivedInvocation(caller, target, opcode);
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    private static IllegalStateException missing(Node syntax, String what) {
        return new IllegalStateException("Nested Iterable source line " + syntax.getToken().getLine() + " requires " + what);
    }
}
