package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Lowering for the checked class bodies used by the selected hash collection family. */
final class CheckedSummaryBody {
    interface Host {
        org.eclipse.ceylon.model.typechecker.model.Class groupEntry();
        Declaration ofSize();
        boolean ownsMember(Declaration declaration);
        boolean isCallback(Declaration declaration);
        void checkedMember(Tree.MemberOrTypeExpression reference);
        Slot callback(Tree.InvocationExpression call, Function target);
        void arrayConstruction(Tree.InvocationExpression call);
        String remainder(Tree.RemainderOp syntax);
        void objectOperation(Node syntax, Declaration target, String member, String descriptor);
        void nativeMagnitude(Tree.QualifiedMemberExpression read);

        default String entryTypeArguments() { return ""; }
        default String entryMember(Declaration member) { return member.getName(); }
        default String additionalCall(CheckedSummaryBody body, Tree.InvocationExpression call, Declaration target) { return null; }
        default void arrayAccess(Tree.IndexExpression syntax, boolean write) {}
        default void arraySize(Tree.QualifiedMemberExpression syntax) {}
        default void traversal(Tree.ValueIterator syntax) {}
    }

    private final Host product;
    private final StringBuilder java = new StringBuilder();
    private final Map<Declaration, String> bindings = new IdentityHashMap<>();
    private int indent = 1;
    private int nextTemporary;

    CheckedSummaryBody(Host product) { this.product = product; }

    String source() { return java.toString(); }
    void bind(Declaration declaration, String target) { bindings.put(declaration, target); }
    String binding(Declaration declaration) {
        while (!bindings.containsKey(declaration) && declaration instanceof TypedDeclaration typed
                && typed.getOriginalDeclaration() != null) declaration = typed.getOriginalDeclaration();
        return bindings.get(declaration);
    }

    void line(String text) { java.append("    ".repeat(indent)).append(text).append('\n'); }
    void open(String text) { line(text + " {"); indent++; }
    void close() { indent--; line("}"); }
    void closeWith(String suffix) { indent--; line("}" + suffix); }

    String local(Declaration declaration) {
        var name = "$" + declaration.getName() + nextTemporary++;
        bind(declaration, name);
        return name;
    }

    static String type(Type original) {
        var model = original.resolveAliases();
        var unit = model.getDeclaration().getUnit();
        if (model.isExactly(unit.getIntegerType())) return "long";
        if (model.isExactly(unit.getBooleanType())) return "boolean";
        if (model.isObject() || model.isAnything() || model.isNull() || model.isNothing()) return "java.lang.Object";
        if (model.getDeclaration() instanceof TypeParameter variable) return variable.getName();
        if (model.isUnion()) {
            var nonNull = model.getCaseTypes().stream().filter(item -> !item.isNull()).toList();
            if (nonNull.size() == 1) return boxed(nonNull.getFirst());
            return "java.lang.Object";
        }
        if (model.isIntersection()) {
            return model.getSatisfiedTypes().stream().filter(part -> part.getDeclaration() instanceof TypeParameter)
                    .findFirst().map(CheckedSummaryBody::boxed).orElse("java.lang.Object");
        }
        var args = model.getTypeArgumentList();
        var name = model.getDeclaration().getName();
        if (model.getDeclaration() == unit.getIterableDeclaration())
            return "Iterable<? extends " + boxed(args.getFirst()) + ",?>";
        if (args.isEmpty()) return name;
        return name + "<" + String.join(",", args.stream().map(CheckedSummaryBody::boxed).toList()) + ">";
    }

    private static String boxed(Type type) {
        return switch (type(type)) {
            case "long" -> "Integer";
            case "boolean" -> "Boolean";
            case String reference -> reference;
        };
    }

    String descriptor(Type checked) {
        var resolved = checked.resolveAliases();
        if (resolved.getDeclaration() instanceof TypeParameter parameter) return "$type" + parameter.getName();
        if (resolved.isUnion()) return "TypeDescriptor.union("
                + String.join(", ", resolved.getCaseTypes().stream().map(this::descriptor).toList()) + ")";
        if (resolved.isNothing()) return "TypeDescriptor.nothing()";
        var name = resolved.isNull() ? "Null" : resolved.isObject() || resolved.isAnything() ? "java.lang.Object"
                : resolved.getDeclaration().getName();
        var args = resolved.getTypeArgumentList();
        return "TypeDescriptor.klass(" + name + ".class"
                + (args.isEmpty() ? "" : ", " + String.join(", ", args.stream().map(this::descriptor).toList())) + ")";
    }

    String parameters(List<Parameter> parameters) {
        return String.join(", ", parameters.stream().map(parameter -> {
            var model = parameter.getModel();
            var name = local(model);
            return (model instanceof Function function ? "Callable<? extends " + boxed(function.getType()) + ">"
                    : type(parameter.getType())) + " " + name;
        }).toList());
    }

    void block(Tree.Block block) {
        for (var statement : block.getStatements()) statement(statement);
    }

    void statement(Tree.Statement statement) {
        switch (statement) {
            case Tree.AttributeDeclaration value -> {
                var model = value.getDeclarationModel();
                var name = local(model);
                var specifier = value.getSpecifierOrInitializerExpression();
                var initialized = specifier == null ? "" : " = " + expression(specifier.getExpression());
                line(type(model.getType()) + " " + name + initialized + ";");
            }
            case Tree.Return returning -> {
                var value = expression(returning.getExpression());
                line("return " + value + ";");
            }
            case Tree.SpecifierStatement assignment when !assignment.getRefinement() ->
                line(expression(assignment.getBaseMemberExpression()) + " = "
                        + expression(assignment.getSpecifierExpression().getExpression()) + ";");
            case Tree.ExpressionStatement effect -> line(expression(effect.getExpression()) + ";");
            case Tree.Break ignored -> line("break;");
            case Tree.IfStatement conditional -> {
                var test = conditions(conditional.getIfClause().getConditionList());
                open("if (" + test + ")");
                block(conditional.getIfClause().getBlock());
                close();
                if (conditional.getElseClause() != null) {
                    open("else");
                    block(conditional.getElseClause().getBlock());
                    close();
                }
            }
            case Tree.WhileStatement loop -> {
                var clause = loop.getWhileClause();
                open("while (true)");
                var test = conditions(clause.getConditionList());
                if (!test.equals("true")) line("if (!(" + test + ")) break;");
                block(clause.getBlock());
                close();
            }
            case Tree.ForStatement loop when loop.getForClause().getForIterator() instanceof Tree.ValueIterator iterator -> {
                if (loop.getElseClause() != null) throw unsupported(loop);
                var cursor = "$cursor" + nextTemporary++;
                var next = "$next" + nextTemporary++;
                var collection = expression(iterator.getSpecifierExpression().getExpression());
                product.traversal(iterator);
                line("var " + cursor + " = " + collection + ".iterator();");
                open("while (true)");
                line("var " + next + " = " + cursor + ".next();");
                line("if (" + next + " == finished_.get_()) break;");
                var declaration = iterator.getVariable().getDeclarationModel();
                var kind = type(declaration.getType());
                line(kind + " " + local(declaration) + " = (" + kind + ") " + next + ";");
                block(loop.getForClause().getBlock());
                close();
            }
            case Tree.SwitchStatement selection -> finishedSwitch(selection);
            default -> throw unsupported(statement);
        }
    }

    private void finishedSwitch(Tree.SwitchStatement selection) {
        var switched = selection.getSwitchClause().getSwitched();
        var cases = selection.getSwitchCaseList();
        if (!(switched.getVariable() instanceof Tree.Variable variable)
                || cases.getCaseClauses().size() != 1 || cases.getElseClause() == null)
            throw unsupported(selection);
        var done = cases.getCaseClauses().getFirst();
        if (!(done.getCaseItem() instanceof Tree.IsCase test)
                || test.getType().getTypeModel().getDeclaration() != selection.getUnit().getLanguageModuleDeclaration("Finished"))
            throw unsupported(selection);
        var value = expression(variable.getSpecifierExpression().getExpression());
        var original = variable.getDeclarationModel();
        var name = local(original);
        line("java.lang.Object " + name + " = " + value + ";");
        open("if (" + name + " instanceof Finished)");
        block(done.getBlock());
        close();
        var otherwise = cases.getElseClause();
        if (otherwise.getVariable() == null) throw unsupported(otherwise);
        var narrowed = otherwise.getVariable().getDeclarationModel();
        var narrowedName = local(narrowed);
        var type = type(narrowed.getType());
        open("else");
        line(type + " " + narrowedName + " = (" + type + ") " + name + ";");
        block(otherwise.getBlock());
        close();
    }

    private String conditions(Tree.ConditionList conditions) {
        var tests = new ArrayList<String>();
        for (var condition : conditions.getConditions()) {
            if (condition instanceof Tree.BooleanCondition test) tests.add(expression(test.getExpression()));
            else if (condition instanceof Tree.ExistsCondition test && test.getVariable() instanceof Tree.Variable variable
                    && !test.getNot()) {
                var value = expression(variable.getSpecifierExpression().getExpression());
                var declaration = variable.getDeclarationModel();
                var name = local(declaration);
                line(type(declaration.getType()) + " " + name + ";");
                tests.add("(" + name + " = " + value + ") != null");
            } else throw unsupported(condition);
        }
        return String.join(" && ", tests);
    }

    String expression(Tree.Term term) {
        return switch (term) {
            case Tree.Expression expression -> expression(expression.getTerm());
            case Tree.OfOp of -> expression(of.getTerm());
            case Tree.This ignored -> "this";
            case Tree.NaturalLiteral value -> Long.parseLong(value.getText()) + "L";
            case Tree.BaseMemberExpression read -> read(read);
            case Tree.QualifiedMemberExpression read -> qualified(read);
            case Tree.InvocationExpression call -> invoke(call);
            case Tree.IndexExpression index -> indexed(index, null);
            case Tree.AssignOp assignment -> {
                var left = assignment.getLeftTerm();
                var right = expression(assignment.getRightTerm());
                yield left instanceof Tree.IndexExpression index ? indexed(index, right) : expression(left) + " = " + right;
            }
            case Tree.PostfixIncrementOp increment -> expression(increment.getTerm()) + "++";
            case Tree.DecrementOp decrement -> "--" + expression(decrement.getTerm());
            case Tree.Exists exists -> "(" + expression(exists.getTerm()) + " != null)";
            case Tree.NotOp negation -> "!(" + expression(negation.getTerm()) + ")";
            case Tree.IfExpression conditional -> "(" + conditions(conditional.getIfClause().getConditionList()) + " ? "
                    + expression(conditional.getIfClause().getExpression()) + " : "
                    + expression(conditional.getElseClause().getExpression()) + ")";
            case Tree.EntryOp entry -> {
                var left = entry.getLeftTerm();
                var right = entry.getRightTerm();
                yield "new Entry<>(" + descriptor(left.getTypeModel()) + ", " + descriptor(right.getTypeModel())
                        + ", " + expression(left) + ", " + expression(right) + ")";
            }
            case Tree.EqualOp equality -> {
                product.objectOperation(equality, equality.getUnit().getObjectDeclaration().getDirectMember("equals", null, false),
                        "equals", "(Ljava/lang/Object;)Z");
                yield expression(equality.getLeftTerm()) + ".equals(" + expression(equality.getRightTerm()) + ")";
            }
            case Tree.ProductOp product -> binary(product, "*");
            case Tree.RemainderOp remainder -> binary(remainder, product.remainder(remainder));
            case Tree.LargerOp greater -> binary(greater, ">");
            case Tree.LargeAsOp greaterOrEqual -> binary(greaterOrEqual, ">=");
            default -> throw unsupported(term);
        };
    }

    private String binary(Tree.BinaryOperatorExpression expression, String operator) {
        var integer = expression.getUnit().getIntegerDeclaration();
        if (!expression.getLeftTerm().getTypeModel().isExactly(integer.getType())
                || !expression.getRightTerm().getTypeModel().isExactly(integer.getType())) throw unsupported(expression);
        return "(" + expression(expression.getLeftTerm()) + " " + operator + " " + expression(expression.getRightTerm()) + ")";
    }

    private String read(Tree.BaseMemberExpression read) {
        var model = read.getDeclaration();
        var unit = read.getUnit();
        if (model == unit.getNullValueDeclaration()) return "null";
        if (model == unit.getTrueValueDeclaration()) return "true";
        if (model == unit.getFalseValueDeclaration()) return "false";
        if (model == unit.getLanguageModuleDeclaration("finished")) return "finished_.get_()";
        var binding = binding(model);
        if (binding != null) return binding;
        if (model.getContainer() == product.groupEntry() && model instanceof TypedDeclaration) {
            product.checkedMember(read);
            return "this." + product.entryMember(model);
        }
        throw unsupported(read);
    }

    private String qualified(Tree.QualifiedMemberExpression read) {
        var model = read.getDeclaration();
        var unit = read.getUnit();
        var primary = expression(read.getPrimary());
        if (model == unit.getObjectDeclaration().getDirectMember("hash", null, false)) {
            product.objectOperation(read, model, "hashCode", "()I");
            return "(long) " + primary + ".hashCode()";
        }
        if (model == unit.getIntegerDeclaration().getDirectMember("magnitude", null, false)) {
            product.nativeMagnitude(read);
            return "Integer.getMagnitude(" + primary + ")";
        }
        if (model.getContainer() == product.groupEntry()) {
            product.checkedMember(read);
            var field = "." + product.entryMember(model);
            return read.getMemberOperator() instanceof Tree.SafeMemberOp
                    ? "$safe(" + primary + ", $entry -> $entry" + field + ")" : primary + field;
        }
        if (model == unit.getArrayDeclaration().getDirectMember("size", null, false)) {
            product.arraySize(read);
            return primary + ".getSize()";
        }
        if (model.getContainer() == unit.getEntryDeclaration()
                && (model.getName().equals("key") || model.getName().equals("item")))
            return primary + "." + SourceLibrarySymbols.getter(model.getName()) + "()";
        throw unsupported(read);
    }

    private String invoke(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.MemberOrTypeExpression primary)) throw unsupported(call);
        var target = primary.getDeclaration();
        var additional = product.additionalCall(this, call, target);
        if (additional != null) return additional;
        if (target == product.groupEntry()) {
            var args = arguments(call, product.groupEntry().getParameterList().getParameters());
            return "new " + target.getName() + "<>(" + product.entryTypeArguments() + args + ")";
        }
        if (!(target instanceof Function function)) throw unsupported(call);
        var args = arguments(call, function.getFirstParameterList().getParameters());
        if (target == product.ofSize()) {
            var qualifier = ((Tree.QualifiedMemberExpression) primary).getPrimary().getTypeModel();
            var arrayType = call.getUnit().getCallableReturnType(qualifier).getSupertype(call.getUnit().getArrayDeclaration());
            if (arrayType == null || arrayType.getTypeArgumentList().size() != 1) throw unsupported(call);
            var element = arrayType.getTypeArgumentList().getFirst();
            product.arrayConstruction(call);
            return "new Array<>(" + descriptor(element) + ", Array.ofSize_, " + args + ")";
        }
        if (product.isCallback(target)) {
            var slot = product.callback(call, function);
            return bindings.get(target) + "." + slot.member() + "(" + args + ")";
        }
        if (product.ownsMember(target)) {
            product.checkedMember(primary);
            if (primary instanceof Tree.QualifiedMemberExpression qualified) {
                var receiver = expression(qualified.getPrimary());
                if (qualified.getMemberOperator() instanceof Tree.SafeMemberOp)
                    return "$safe(" + receiver + ", $entry -> $entry." + target.getName() + "(" + args + "))";
                return receiver + "." + target.getName() + "(" + args + ")";
            }
            return target.getName() + "(" + args + ")";
        }
        throw unsupported(call);
    }

    private String indexed(Tree.IndexExpression index, String assigned) {
        var receiver = index.getPrimary();
        var type = receiver.getTypeModel().resolveAliases();
        if (type.getDeclaration() != index.getUnit().getArrayDeclaration()
                || !(index.getElementOrRange() instanceof Tree.Element element)) throw unsupported(index);
        product.arrayAccess(index, assigned != null);
        return expression(receiver) + (assigned == null ? ".getFromFirst(" : ".set(")
                + expression(element.getExpression()) + (assigned == null ? ")" : ", " + assigned + ")");
    }

    String arguments(Tree.InvocationExpression call, List<Parameter> parameters) {
        var written = CheckedArguments.written(call, parameters);
        if (written == null || !List.copyOf(written.keySet()).equals(parameters)) throw unsupported(call);
        return String.join(", ", written.values().stream().map(this::expression).toList());
    }

    static IllegalStateException unsupported(Node syntax) {
        return new IllegalStateException("Unsupported checked summary body at " + syntax.getUnit().getFullPath()
                + ":" + syntax.getToken().getLine() + " (" + syntax.getNodeType() + ")");
    }
}
