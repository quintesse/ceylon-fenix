package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Opcode;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;
import static org.eclipse.ceylon.fenix.jvm.IterableTableProduct.*;

final class CheckedIterableTableBody implements CheckedSummaryBody.Host {
    private static final String ELEMENT = "ceylon.language.ElementEntry";
    private static final String ENTRY = "Lceylon/language/ElementEntry;";
    private static final String ARRAY = "Lceylon/language/Array;";
    private static final String SEQUENCE = "Lceylon/language/Sequence;";
    private static final String VIEW = OWNER + "$DistinctView";
    private static final String CURSOR = OWNER + "$DistinctCursor";
    private static final String A = "ceylon.language.Array";
    private static final Slot ITERATOR_SLOT = new Slot(OWNER, "iterator", "()" + ITERATOR);
    private static final Slot NEXT_SLOT = new Slot(LanguageRuntime.ITERATOR, "next", "()" + OBJECT);
    private static final Slot ARRAY_CTOR = new Slot(A, "<init>", "(" + TYPE + "Lceylon/language/Array$ofSize_;J" + OBJECT + ")V");
    private static final Slot ENTRY_CTOR = new Slot(ELEMENT, "<init>", "(" + TYPE + ENTRY + OBJECT + ")V");
    private static final Slot SUMMARY = new Slot(OWNER, "summarize", "(" + TYPE.repeat(3) + CALLABLE.repeat(2) + ")" + MAP);

    private final CheckedRuntimeAllocation allocation;
    private final CheckedRuntimeAllocation.SourceUnit source;
    private final TypeDeclaration iterable;
    private final Trace trace;
    private final Class entry;
    private final Declaration arraySize;
    private final StringBuilder objects = new StringBuilder();
    private Node anchor;
    private Slot emitted;

    CheckedIterableTableBody(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            TypeDeclaration iterable, Trace trace) throws IOException {
        this.allocation = allocation;
        this.source = source;
        this.iterable = iterable;
        this.trace = trace;
        var unit = iterable.getUnit();
        entry = (Class) unit.getPackage().getDirectMember("ElementEntry", null, false);
        arraySize = unit.getArrayDeclaration().getDirectMember("ofSize", null, false);
        var entrySource = allocation.reserveDerivedSource(entry, ELEMENT);
        allocation.define(entrySource, entrySource(entrySource, (Tree.ClassDefinition) allocation.graph().root(entry).syntax()));
    }

    String objects() { return objects.toString(); }

    String lower(Operation op, Tree.Declaration syntax) {
        var lowered = switch (op) {
            case DISTINCT -> distinct((Tree.AttributeDeclaration) syntax);
            case TABULATE -> tabulate((Tree.MethodDeclaration) syntax);
            case GROUP -> group((Tree.MethodDeclaration) syntax);
        };
        return "    static <Element" + switch (op) {
            case DISTINCT -> "";
            case TABULATE -> ",Result";
            case GROUP -> ",Group";
        } + "> " + op.javaResult + " " + op.body().member()
                + "(Iterable<Element,?> receiver, TypeDescriptor $typeElement, TypeDescriptor absent"
                + op.declarations() + ") {\n" + lowered + "    }\n";
    }

    private String distinct(Tree.AttributeDeclaration syntax) {
        var outer = syntax.getSpecifierOrInitializerExpression().getExpression().getTerm();
        if (!(outer instanceof Tree.ObjectExpression view) || view.getClassBody().getStatements().size() != 1
                || !(view.getClassBody().getStatements().getFirst() instanceof Tree.SpecifierStatement iterator)
                || !(iterator.getSpecifierExpression().getExpression().getTerm() instanceof Tree.LetExpression let)
                || let.getLetClause().getVariables().size() != 1
                || !(let.getLetClause().getVariables().getFirst() instanceof Tree.Variable elements)
                || !(elements.getSpecifierExpression().getExpression().getTerm() instanceof Tree.Outer)
                || !(let.getLetClause().getExpression().getTerm() instanceof Tree.ObjectExpression cursor))
            throw CheckedSummaryBody.unsupported(outer);
        var cursorMembers = cursor.getClassBody().getStatements();
        if (cursorMembers.size() != 7 || !(cursorMembers.getFirst() instanceof Tree.TypeAliasDeclaration))
            throw CheckedSummaryBody.unsupported(cursor);
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, VIEW, source.path());
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, CURSOR, source.path());
        var viewCtor = new Slot(VIEW, "<init>", "(" + TYPE + TYPE + ITERABLE + ")V");
        var cursorCtor = new Slot(CURSOR, "<init>", "(" + TYPE + ITERABLE + ")V");
        var open = new Slot(VIEW, "iterator", "()" + ITERATOR);
        for (var slot : List.of(viewCtor, cursorCtor, open)) derived(allocation, source, syntax, slot, "checked-distinct-view");
        audit(Operation.DISTINCT.body(), viewCtor, Opcode.INVOKESPECIAL);
        audit(open, cursorCtor, Opcode.INVOKESPECIAL);

        var body = new CheckedSummaryBody(this);
        body.line("private final TypeDescriptor $typeElement;");
        body.bind(elements.getDeclarationModel(), "elements");
        var fields = new ArrayList<Tree.AttributeDeclaration>();
        for (var statement : cursorMembers.subList(1, 4)) {
            if (!(statement instanceof Tree.AttributeDeclaration field)) throw CheckedSummaryBody.unsupported(statement);
            var model = field.getDeclarationModel();
            body.bind(model, "this." + model.getName());
            fields.add(field);
            var type = model.getType().getDeclaration() == syntax.getUnit().getIteratorDeclaration()
                    ? "Iterator<? extends Element>" : CheckedSummaryBody.type(model.getType());
            body.line("private " + (model.isVariable() ? "" : "final ") + type + " " + model.getName() + ";");
        }
        body.open("Iterable$DistinctCursor(TypeDescriptor elementType, Iterable<Element,?> elements)");
        body.line("super(elementType);");
        body.line("this.$typeElement = elementType;");
        cursorSite(syntax, cursorCtor);
        for (var field : fields) body.line("this." + field.getDeclarationModel().getName() + " = "
                + body.expression(field.getSpecifierOrInitializerExpression().getExpression()) + ";");
        body.close();

        for (var statement : cursorMembers.subList(4, cursorMembers.size())) {
            if (!(statement instanceof Tree.AnyMethod method)) throw CheckedSummaryBody.unsupported(statement);
            var model = method.getDeclarationModel();
            var slot = localSlot(model);
            allocation.contribution(method, slot, "checked-distinct-cursor-body");
            allocation.requireBody(source, method, slot);
            cursorSite(method, slot);
            var result = model.getName().equals("next") ? "java.lang.Object" : CheckedSummaryBody.type(model.getType());
            body.open((model.getName().equals("next") ? "@Override public " : "private ")
                    + result + " " + slot.member() + "(" + body.parameters(model.getFirstParameterList().getParameters()) + ")");
            if (method instanceof Tree.MethodDeclaration shorthand)
                body.line("return " + body.expression(shorthand.getSpecifierExpression().getExpression()) + ";");
            else body.block(((Tree.MethodDefinition) method).getBlock());
            body.close();
        }
        objects.append("""
                final class Iterable$DistinctView<Element> extends ceylon.language.impl.BaseIterable<Element,Null> {
                    private final TypeDescriptor element;
                    private final Iterable<Element,?> receiver;
                    Iterable$DistinctView(TypeDescriptor element, TypeDescriptor absent, Iterable<Element,?> receiver) {
                        super(element, absent);
                        this.element = element;
                        this.receiver = receiver;
                    }
                    @Override public Iterator<Element> iterator() {
                        return new Iterable$DistinctCursor<>(element, receiver);
                    }
                }

                final class Iterable$DistinctCursor<Element> extends ceylon.language.impl.BaseIterator<Element> {
                """).append(body.source()).append("}\n");
        return "        return new Iterable$DistinctView<>($typeElement, absent, receiver);\n";
    }

    private String entrySource(CheckedRuntimeAllocation.SourceUnit unit, Tree.ClassDefinition syntax) {
        derived(allocation, unit, syntax, ENTRY_CTOR, "checked-element-entry-constructor");
        var body = new CheckedSummaryBody(this);
        var parameters = entry.getParameterList().getParameters();
        body.line("private final TypeDescriptor $typeElement;");
        for (var parameter : parameters)
            body.line("final " + CheckedSummaryBody.type(parameter.getType()) + " " + parameter.getName() + ";");
        body.open("ElementEntry(TypeDescriptor $typeElement, " + body.parameters(parameters) + ")");
        body.line("this.$typeElement = $typeElement;");
        for (var parameter : parameters)
            body.line("this." + parameter.getName() + " = " + body.binding(parameter.getModel()) + ";");
        body.close();
        for (var parameter : parameters) body.bind(parameter.getModel(), "this." + parameter.getName());
        for (var statement : syntax.getClassBody().getStatements()) {
            if (!(statement instanceof Tree.Declaration member)) throw CheckedSummaryBody.unsupported(statement);
            var name = member.getDeclarationModel().getName();
            if (parameters.stream().anyMatch(p -> p.getName().equals(name))) continue;
            var slot = switch (name) {
                case "first" -> new Slot(ELEMENT, "getFirst", "()" + OBJECT);
                case "has" -> new Slot(ELEMENT, name, "(" + OBJECT + ")Z");
                case "size" -> new Slot(ELEMENT, "getSize", "()J");
                case "reversedSequence" -> new Slot(ELEMENT, name, "()" + SEQUENCE);
                default -> throw CheckedSummaryBody.unsupported(member);
            };
            var abi = switch (name) {
                case "first" -> "Element";
                case "has" -> "boolean";
                case "size" -> "long";
                case "reversedSequence" -> "Sequence<Element>";
                default -> throw CheckedSummaryBody.unsupported(member);
            };
            var methodParameters = member instanceof Tree.MethodDefinition method
                    ? body.parameters(method.getDeclarationModel().getFirstParameterList().getParameters()) : "";
            allocation.contribution(member, slot, "checked-element-entry-body");
            allocation.requireBody(unit, member, slot);
            cursorSite(member, slot);
            body.open(abi + " " + slot.member() + "(" + methodParameters + ")");
            if (member instanceof Tree.AttributeDeclaration attribute)
                body.line("return " + body.expression(attribute.getSpecifierOrInitializerExpression().getExpression()) + ";");
            else if (member instanceof Tree.AttributeGetterDefinition getter) body.block(getter.getBlock());
            else body.block(((Tree.MethodDefinition) member).getBlock());
            body.close();
        }
        return """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                final class ElementEntry<Element> {
                """ + body.source() + "}\n";
    }

    private String tabulate(Tree.MethodDeclaration syntax) {
        var target = ((Tree.QualifiedMemberExpression) call(syntax).getPrimary());
        if (target.getDeclaration() != member(iterable, "summarize")
                || !(target.getPrimary() instanceof Tree.BaseMemberExpression coalesced)
                || coalesced.getDeclaration() != member(iterable, "coalesced")) throw CheckedSummaryBody.unsupported(syntax);
        var operands = args(call(syntax));
        if (operands.size() != 2 || !(operands.getFirst() instanceof Tree.BaseMemberExpression identity)
                || identity.getDeclaration() != syntax.getUnit().getLanguageModuleDeclaration("identity")
                || !(operands.getLast() instanceof Tree.FunctionArgument continuation)
                || !(continuation.getExpression().getTerm() instanceof Tree.IfExpression conditional))
            throw CheckedSummaryBody.unsupported(syntax);
        var collecting = syntax.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        var choose = conditional.getElseClause().getExpression().getTerm();
        if (!(choose instanceof Tree.InvocationExpression invoke)
                || ((Tree.MemberOrTypeExpression) invoke.getPrimary()).getDeclaration() != collecting
                || !(conditional.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.ExistsCondition))
            throw CheckedSummaryBody.unsupported(conditional);
        cursorSite(syntax, Operation.TABULATE.body());
        edge(coalesced, coalesced.getDeclaration(), new Slot(OWNER, "getCoalesced", "()" + ITERABLE), Opcode.INVOKEINTERFACE);
        edge(call(syntax), target.getDeclaration(), SUMMARY, Opcode.INVOKEINTERFACE);
        var identityClass = OWNER + "$TabulateIdentity";
        var accumulation = OWNER + "$TabulateAccumulator";
        var identityCall = new Slot(identityClass, "$call$", "(" + OBJECT + ")" + OBJECT);
        var accumulateCall = new Slot(accumulation, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT);
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, identityClass, source.path());
        allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, accumulation, source.path());
        derived(allocation, source, syntax, identityCall, "checked-identity-reference");
        derived(allocation, source, syntax, accumulateCall, "checked-tabulate-closure");
        cursorSite(syntax, identityCall);
        edge(identity, identity.getDeclaration(), new Slot("ceylon.language.identity_", "identity", "(" + TYPE + OBJECT + ")" + OBJECT),
                Opcode.INVOKESTATIC);
        cursorSite(syntax, accumulateCall);
        edge(invoke, collecting, new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + ")" + OBJECT), Opcode.INVOKEINTERFACE);
        objects.append("""
                final class Iterable$TabulateIdentity extends org.eclipse.ceylon.compiler.java.language.AbstractCallable<java.lang.Object> {
                    private final TypeDescriptor key;
                    Iterable$TabulateIdentity(TypeDescriptor key) {
                        super(key, set_.$one(key), "identity", (short) -1);
                        this.key = key;
                    }
                    @Override public java.lang.Object $call$(java.lang.Object key) {
                        return identity_.identity(this.key, key);
                    }
                }

                final class Iterable$TabulateAccumulator extends org.eclipse.ceylon.compiler.java.language.AbstractCallable<java.lang.Object> {
                    private final Callable<?> collecting;
                    Iterable$TabulateAccumulator(TypeDescriptor element, TypeDescriptor key, TypeDescriptor result, Callable<?> collecting) {
                        super(result, set_.$two(TypeDescriptor.union(result, Null.$TypeDescriptor$), key), "tabulate result", (short) -1);
                        this.collecting = collecting;
                    }
                    @Override public java.lang.Object $call$(java.lang.Object item, java.lang.Object key) {
                        return item != null ? item : collecting.$call$(key);
                    }
                }
                """);
        return """
                        var key = $typeElement.$withoutNull$();
                        var present = receiver.getCoalesced();
                        return (Map) present.summarize(key, key, result, new Iterable$TabulateIdentity(key),
                                new Iterable$TabulateAccumulator($typeElement, key, result, collecting));
                """;
    }

    private String group(Tree.MethodDeclaration syntax) {
        var outer = call(syntax);
        var member = (Tree.QualifiedMemberExpression) outer.getPrimary();
        var unit = syntax.getUnit();
        if (member.getDeclaration() != member(unit.getMapDeclaration(), "mapItems")
                || !(member.getPrimary() instanceof Tree.InvocationExpression summary)
                || ((Tree.MemberOrTypeExpression) summary.getPrimary()).getDeclaration() != member(iterable, "summarize")
                || args(summary).size() != 2
                || !(args(summary).getLast() instanceof Tree.BaseTypeExpression ctor)
                || ctor.getDeclaration() != entry || args(outer).size() != 1
                || !(args(outer).getFirst() instanceof Tree.FunctionArgument sequence)
                || !(sequence.getExpression().getTerm() instanceof Tree.InvocationExpression reverse)
                || ((Tree.MemberOrTypeExpression) reverse.getPrimary()).getDeclaration() != member(entry, "reversedSequence"))
            throw CheckedSummaryBody.unsupported(outer);
        cursorSite(syntax, Operation.GROUP.body());
        edge(summary, ((Tree.MemberOrTypeExpression) summary.getPrimary()).getDeclaration(), SUMMARY, Opcode.INVOKEINTERFACE);
        edge(outer, member.getDeclaration(), CheckedMappedItemsBody.MAP_ITEMS, Opcode.INVOKEINTERFACE);
        var construction = OWNER + "$GroupEntryConstructor";
        var mapping = OWNER + "$GroupSequenceMapper";
        var constructionInvoke = new Slot(construction, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT);
        var mappingInvoke = new Slot(mapping, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT);
        for (var slot : List.of(constructionInvoke, mappingInvoke)) {
            allocation.claimAnchoredOwner(syntax, CheckedRuntimeAllocation.Writer.SHARED, slot.owner(), source.path());
            derived(allocation, source, syntax, slot, "checked-group-callback");
        }
        cursorSite(syntax, constructionInvoke);
        edge(ctor, entry, ENTRY_CTOR, Opcode.INVOKESPECIAL);
        cursorSite(syntax, mappingInvoke);
        edge(reverse, member(entry, "reversedSequence"), new Slot(ELEMENT, "reversedSequence", "()" + SEQUENCE), Opcode.INVOKEVIRTUAL);
        objects.append("""
                final class Iterable$GroupEntryConstructor extends org.eclipse.ceylon.compiler.java.language.AbstractCallable<java.lang.Object> {
                    private final TypeDescriptor element;
                    Iterable$GroupEntryConstructor(TypeDescriptor element, TypeDescriptor entry) {
                        super(entry, set_.$two(TypeDescriptor.union(entry, Null.$TypeDescriptor$), element), "ElementEntry", (short) -1);
                        this.element = element;
                    }
                    @Override public java.lang.Object $call$(java.lang.Object next, java.lang.Object value) {
                        return new ElementEntry<>(element, (ElementEntry<java.lang.Object>) next, value);
                    }
                }

                final class Iterable$GroupSequenceMapper extends org.eclipse.ceylon.compiler.java.language.AbstractCallable<java.lang.Object> {
                    Iterable$GroupSequenceMapper(TypeDescriptor key, TypeDescriptor entry, TypeDescriptor sequence) {
                        super(sequence, set_.$two(key, entry), "ElementEntry.reversedSequence", (short) -1);
                    }
                    @Override public java.lang.Object $call$(java.lang.Object ignored, java.lang.Object item) {
                        return ((ElementEntry<?>) item).reversedSequence();
                    }
                }
                """);
        return """
                        var entry = TypeDescriptor.klass(ElementEntry.class, $typeElement);
                        var sequence = TypeDescriptor.klass(Sequence.class, $typeElement);
                        var summary = receiver.summarize($typeElement, group, entry, grouping,
                                new Iterable$GroupEntryConstructor($typeElement, entry));
                        return (Map) summary.mapItems(sequence, new Iterable$GroupSequenceMapper(group, entry, sequence));
                """;
    }

    private static Declaration member(TypeDeclaration owner, String name) { return owner.getDirectMember(name, null, false); }

    private static Tree.InvocationExpression call(Tree.MethodDeclaration method) {
        return (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
    }

    private static List<Tree.Term> args(Tree.InvocationExpression call) {
        return call.getPositionalArgumentList().getPositionalArguments().stream()
                .map(argument -> ((Tree.ListedArgument) argument).getExpression().getTerm()).toList();
    }

    private static Slot localSlot(Function method) {
        return new Slot(CURSOR, method.getName(), switch (method.getName()) {
            case "hash" -> "(" + OBJECT + "J)J";
            case "rebuild" -> "(" + ARRAY + ")" + ARRAY;
            case "next" -> "()" + OBJECT;
            default -> throw new IllegalStateException("Unexpected checked distinct cursor member " + method);
        });
    }

    private void cursorSite(Node syntax, Slot slot) { anchor = syntax; emitted = slot; }

    private void audit(Slot from, Slot target, Opcode opcode) {
        allocation.checkDerivedInvocation(from, target, opcode);
    }

    private void edge(Node syntax, Declaration target, Slot slot, Opcode opcode) {
        allocation.contributionCall(anchor, syntax, target, emitted, slot, opcode);
        trace.row("invoke", IterableTableProduct.SOURCE, syntax, emitted, slot.symbol() + slot.descriptor());
    }

    @Override public Class groupEntry() { return entry; }
    @Override public Declaration ofSize() { return arraySize; }
    @Override public boolean isCallback(Declaration unused) { return false; }
    @Override public boolean ownsMember(Declaration member) { return member.getContainer() == entry; }
    @Override public String entryTypeArguments() { return "$typeElement, "; }
    @Override public String entryMember(Declaration member) {
        return switch (member.getName()) {
            case "first", "size" -> SourceLibrarySymbols.getter(member.getName()) + "()";
            default -> member.getName();
        };
    }
    @Override public void checkedMember(Tree.MemberOrTypeExpression reference) {}
    @Override public Slot callback(Tree.InvocationExpression call, Function target) { throw CheckedSummaryBody.unsupported(call); }

    @Override public void arrayConstruction(Tree.InvocationExpression syntax) {
        edge(syntax, arraySize, ARRAY_CTOR, Opcode.INVOKESPECIAL);
    }

    @Override public String remainder(Tree.RemainderOp syntax) {
        var checked = member(syntax.getUnit().getIntegerDeclaration(), "remainder");
        edge(syntax, checked, new Slot("ceylon.language.Integer", "remainder", "(JJ)J"), Opcode.LREM);
        return "%";
    }

    @Override public void objectOperation(Node syntax, Declaration target, String member, String descriptor) {
        edge(syntax, target, new Slot("java.lang.Object", member, descriptor), Opcode.INVOKEVIRTUAL);
    }

    @Override public void nativeMagnitude(Tree.QualifiedMemberExpression syntax) {
        edge(syntax, syntax.getDeclaration(), new Slot("ceylon.language.Integer", "getMagnitude", "(J)J"), Opcode.INVOKESTATIC);
    }

    @Override public void arrayAccess(Tree.IndexExpression syntax, boolean write) {
        audit(emitted, new Slot(A, write ? "set" : "getFromFirst",
                (write ? "(J" + OBJECT + ")" : "(J)") + OBJECT), Opcode.INVOKEVIRTUAL);
    }

    @Override public void arraySize(Tree.QualifiedMemberExpression syntax) {
        edge(syntax, syntax.getDeclaration(), new Slot(A, "getSize", "()J"), Opcode.INVOKEVIRTUAL);
    }

    @Override public void traversal(Tree.ValueIterator syntax) {
        audit(emitted, new Slot(A, "iterator", "()" + ITERATOR), Opcode.INVOKEVIRTUAL);
        audit(emitted, NEXT_SLOT, Opcode.INVOKEINTERFACE);
    }

    @Override public String additionalCall(CheckedSummaryBody body, Tree.InvocationExpression call, Declaration target) {
        if (target == entry) {
            edge(call, entry, ENTRY_CTOR, Opcode.INVOKESPECIAL);
        } else if (target instanceof Function method && method.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.ClassOrInterface owner
                && owner.isAnonymous() && (method.getName().equals("hash") || method.getName().equals("rebuild"))) {
            var slot = localSlot(method);
            edge(call, target, slot, Opcode.INVOKEVIRTUAL);
            return slot.member() + "(" + body.arguments(call, method.getFirstParameterList().getParameters()) + ")";
        } else if (target == iterable.getUnit().getLanguageModuleDeclaration("ArraySequence")) {
            var argument = ((Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression();
            edge(call, target, new Slot("ceylon.language.ArraySequence", "<init>", "(" + TYPE + ARRAY + ")V"), Opcode.INVOKESPECIAL);
            return "new ArraySequence<>($typeElement, " + body.expression(argument) + ")";
        } else if (target == member(iterable, "iterator") || target == member(iterable.getUnit().getIteratorDeclaration(), "next")) {
            var primary = (Tree.QualifiedMemberExpression) call.getPrimary();
            var slot = target == member(iterable, "iterator") ? ITERATOR_SLOT : NEXT_SLOT;
            edge(call, target, slot, Opcode.INVOKEINTERFACE);
            return body.expression(primary.getPrimary()) + "." + slot.member() + "()";
        } else if (target == member(entry, "has")) {
            var primary = (Tree.QualifiedMemberExpression) call.getPrimary();
            var slot = new Slot(ELEMENT, "has", "(" + OBJECT + ")Z");
            edge(call, target, slot, Opcode.INVOKEVIRTUAL);
            return body.expression(primary.getPrimary()) + ".has("
                    + body.arguments(call, ((Function) target).getFirstParameterList().getParameters()) + ")";
        }
        return null;
    }
}
