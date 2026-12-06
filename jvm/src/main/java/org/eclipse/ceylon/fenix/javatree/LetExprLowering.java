package org.eclipse.ceylon.fenix.javatree;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;

/**
 * Statement-expression lowering. Hoisting is restricted to the first evaluated
 * expression of a statement; nested, conditional and repeated evaluations stay
 * at their original site through private methods with explicit local arguments.
 * No closures or effectively-final capture rules are involved.
 */
public final class LetExprLowering {
    private final TreeMaker make = new TreeMaker();
    private final Names names = new Names();
    private final JCClassDecl owner;
    private final ArrayList<JCTree> helpers = new ArrayList<>();
    private int sequence;
    private boolean staticContext;
    private List<JCTypeParameter> methodParameters = List.nil();
    private List<JCExpression> methodThrown = List.nil();
    private JCExpression returnType;
    private final java.util.Set<String> boxedLocals = new java.util.HashSet<>();
    private final java.util.Set<JCIdent> cellArguments = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final java.util.Set<String> reserved;
    private ListBuffer<JCStatement> declarationPrefix;
    private java.util.Set<String> localTypes = new java.util.HashSet<>();

    private LetExprLowering(JCClassDecl owner, java.util.Set<String> reserved) { this.owner = owner; this.reserved = reserved; }
    public static void lower(JCClassDecl declaration) { new LetExprLowering(declaration, new java.util.HashSet<>()).run(); }
    private void lowerNested(JCClassDecl declaration) { new LetExprLowering(declaration, reserved).run(); }

    private void run() {
        scan(owner, node -> {
            if (node instanceof JCClassDecl declaration) reserved.add(declaration.name.toString());
            if (node instanceof JCIdent id) reserved.add(id.name.toString());
            if (node instanceof JCVariableDecl variable) reserved.add(variable.name.toString());
        });
        for (var member : owner.defs) {
            boxedLocals.clear();
            staticContext = false;
            methodParameters = List.nil();
            methodThrown = List.nil();
            returnType = null;
            if (member instanceof JCMethodDecl method) {
                staticContext = (method.mods.flags & Flags.STATIC) != 0;
                methodParameters = method.typarams;
                methodThrown = method.thrown;
                returnType = method.restype;
                var environment = new LinkedHashMap<String, JCExpression>();
                for (var parameter : method.params) environment.put(parameter.name.toString(), parameter.vartype);
                if (method.body != null) {
                    method.body = block(method.body, environment);
                    var active = new java.util.HashSet<String>();
                    var cells = parameterCells(method.params, active);
                    method.body = (JCBlock) rewriteCells(method.body, active);
                    method.body.stats = cells.appendList(method.body.stats);
                }
            } else if (member instanceof JCVariableDecl field) {
                staticContext = (field.mods.flags & Flags.STATIC) != 0;
                field.init = expression(field.init, field.vartype, new LinkedHashMap<>(), null);
            } else if (member instanceof JCBlock initializer) {
                staticContext = (initializer.flags & Flags.STATIC) != 0;
                initializer.stats = block(initializer, new LinkedHashMap<>()).stats;
            } else if (member instanceof JCClassDecl nested) lowerNested(nested);
        }
        owner.defs = owner.defs.appendList(List.from(helpers));
    }

    private JCBlock block(JCBlock block, Map<String, JCExpression> outer) {
        var previousTypes = localTypes;
        localTypes = new java.util.HashSet<>(localTypes);
        var environment = new LinkedHashMap<>(outer);
        var statements = new ListBuffer<JCStatement>();
        for (var statement : block.stats) {
            if (statement instanceof JCClassDecl local) localTypes.add(local.name.toString());
            statements.appendList(statement(statement, environment));
            if (statement instanceof JCVariableDecl variable) environment.put(variable.name.toString(), variable.vartype);
        }
        block.stats = statements.toList();
        localTypes = previousTypes;
        return block;
    }

    private JCStatement controlled(JCStatement statement, Map<String, JCExpression> environment) {
        if (statement == null) return null;
        var lowered = statement(statement, new LinkedHashMap<>(environment));
        return lowered.size() == 1 ? lowered.head : make.Block(0, lowered);
    }

    private List<JCStatement> statement(JCStatement statement, Map<String, JCExpression> environment) {
        var prefix = new ListBuffer<JCStatement>();
        var previousPrefix = declarationPrefix;
        declarationPrefix = prefix;
        switch (statement) {
            case JCBlock b -> block(b, environment);
            case JCVariableDecl v -> v.init = expression(v.init, v.vartype, environment, prefix);
            case JCReturn r -> r.expr = expression(r.expr, returnType, environment, prefix);
            case JCThrow t -> t.expr = expression(t.expr, make.qualified("java.lang.Throwable"), environment, prefix);
            case JCExpressionStatement e -> e.expr = expression(e.expr, null, environment, prefix);
            case JCIf i -> {
                i.cond = expression(i.cond, make.TypeIdent(TypeTag.BOOLEAN), environment, prefix);
                i.thenpart = controlled(i.thenpart, environment);
                i.elsepart = controlled(i.elsepart, environment);
            }
            case JCWhileLoop w -> {
                w.cond = expression(w.cond, make.TypeIdent(TypeTag.BOOLEAN), environment, null);
                w.body = controlled(w.body, environment);
            }
            case JCDoWhileLoop d -> {
                d.body = controlled(d.body, environment);
                d.cond = expression(d.cond, make.TypeIdent(TypeTag.BOOLEAN), environment, null);
            }
            case JCForLoop f -> {
                declarationPrefix = null;
                var loop = new LinkedHashMap<>(environment);
                for (var init : f.init) {
                    if (init instanceof JCVariableDecl v) {
                        v.init = expression(v.init, v.vartype, loop, null);
                        loop.put(v.name.toString(), v.vartype);
                    } else children(init, child -> rewrite(child, loop));
                }
                f.cond = expression(f.cond, make.TypeIdent(TypeTag.BOOLEAN), loop, null);
                for (var step : f.step) step.expr = expression(step.expr, null, loop, null);
                f.body = controlled(f.body, loop);
            }
            case JCEnhancedForLoop f -> {
                f.expr = expression(f.expr, null, environment, prefix);
                var loop = new LinkedHashMap<>(environment);
                loop.put(f.var.name.toString(), f.var.vartype);
                f.body = controlled(f.body, loop);
            }
            case JCLabeledStatement l -> l.body = controlled(l.body, environment);
            case JCSynchronized s -> {
                s.lock = expression(s.lock, null, environment, prefix);
                s.body = block(s.body, environment);
            }
            case JCSwitch s -> {
                s.selector = expression(s.selector, null, environment, prefix);
                for (var c : s.cases) c.stats = block(make.Block(0, c.stats), environment).stats;
            }
            case JCTry t -> {
                var resources = new LinkedHashMap<>(environment);
                for (var resource : t.resources) {
                    if (resource instanceof JCVariableDecl v) {
                        v.init = expression(v.init, v.vartype, resources, null);
                        resources.put(v.name.toString(), v.vartype);
                    } else children(resource, child -> rewrite(child, resources));
                }
                t.body = block(t.body, resources);
                for (var catcher : t.catchers) {
                    var caught = new LinkedHashMap<>(environment);
                    caught.put(catcher.param.name.toString(), catcher.param.vartype);
                    catcher.body = block(catcher.body, caught);
                }
                if (t.finalizer != null) t.finalizer = block(t.finalizer, environment);
            }
            case JCClassDecl c -> lowerNested(c);
            default -> children(statement, child -> rewrite(child, environment));
        }
        declarationPrefix = previousPrefix;
        prefix.append(statement);
        return prefix.toList();
    }

    private JCTree rewrite(JCTree tree, Map<String, JCExpression> environment) {
        if (tree instanceof JCExpression expression) return expression(expression, null, environment, null);
        if (tree instanceof JCStatement statement) return controlled(statement, environment);
        if (tree instanceof JCClassDecl declaration) { lowerNested(declaration); return declaration; }
        children(tree, child -> rewrite(child, environment));
        return tree;
    }

    private JCExpression expression(JCExpression expression, JCExpression expected,
            Map<String, JCExpression> environment, ListBuffer<JCStatement> prefix) {
        if (expression == null) return null;
        make.at(expression.pos);
        if (expression instanceof LetExpr let) {
            // Let scopes may reuse names and syntax nodes. Give each evaluation
            // independent bindings before either hoisting or helper extraction.
            let = freshBindings(TreeCopier.copy(let));
            // A class declaration has no evaluation. Keep metadata carriers in
            // the enclosing lexical scope even inside an argument expression;
            // extracting a member helper would lose access to local types.
            if (prefix == null && declarationPrefix != null && !let.defs.isEmpty()
                    && let.defs.stream().allMatch(d -> d instanceof JCClassDecl)) {
                for (var definition : let.defs) declarationPrefix.appendList(statement(definition, environment));
                return expression((JCExpression) let.expr, expected, environment, null);
            }
            if (prefix == null) return helper(let, expected, environment);
            var local = new LinkedHashMap<>(environment);
            for (var definition : let.defs) {
                prefix.appendList(statement(definition, local));
                if (definition instanceof JCVariableDecl v) local.put(v.name.toString(), v.vartype);
            }
            return expression((JCExpression) let.expr, expected, local, prefix);
        }
        if (expression instanceof JCParens p) {
            p.expr = expression(p.expr, expected, environment, prefix);
        } else if (expression instanceof JCTypeCast c) {
            c.expr = expression(c.expr, (JCExpression) c.clazz, environment, prefix);
        } else if (expression instanceof JCBinary b) {
            // No movement across the left operand, including short-circuit operators.
            b.lhs = expression(b.lhs, inferred(b.rhs, environment), environment, prefix);
            b.rhs = expression(b.rhs, inferred(b.lhs, environment), environment, null);
        } else if (expression instanceof JCConditional c) {
            c.cond = expression(c.cond, make.TypeIdent(TypeTag.BOOLEAN), environment, prefix);
            c.truepart = expression(c.truepart, expected, environment, null);
            c.falsepart = expression(c.falsepart, expected, environment, null);
        } else if (expression instanceof JCMethodInvocation call) {
            boolean delegation = call.meth instanceof JCIdent id
                    && (id.name.contentEquals("this") || id.name.contentEquals("super"));
            boolean previous = staticContext;
            var previousParameters = methodParameters;
            var previousDeclarationPrefix = declarationPrefix;
            if (delegation) {
                // Constructor arguments cannot invoke an instance helper before super.
                staticContext = true;
                methodParameters = owner.typarams.appendList(methodParameters);
                declarationPrefix = null;
            }
            call.meth = expression(call.meth, null, environment, prefix);
            call.args = mapExpressions(call.args, environment);
            staticContext = previous;
            methodParameters = previousParameters;
            declarationPrefix = previousDeclarationPrefix;
        } else if (expression instanceof JCNewClass n) {
            var packed = packLargeCapture(n, environment);
            if (packed != null) return expression(packed, expected, environment, prefix);
            n.encl = expression(n.encl, null, environment, prefix);
            n.args = mapExpressions(n.args, environment);
            if (n.def != null) lowerNested(n.def);
        } else {
            // Argument lists, assignments (including their lvalues), array indices,
            // assertions and resource expressions retain their exact evaluation sites.
            children(expression, child -> rewrite(child, environment));
        }
        return expression;
    }

    // Stock javac does not diagnose an anonymous constructor whose synthetic
    // capture parameters exceed the classfile limit. Pack primitive captures into
    // immutable arrays before Java chooses that constructor's descriptor.
    private LetExpr packLargeCapture(JCNewClass allocation, Map<String, JCExpression> environment) {
        if (allocation.def == null) return null;
        var used = new java.util.LinkedHashSet<String>();
        scan(allocation.def, node -> {
            if (node instanceof JCIdent id && environment.get(id.name.toString()) instanceof JCPrimitiveTypeTree)
                used.add(id.name.toString());
        });
        int slots = 1 + allocation.args.size() + (staticContext ? 0 : 1);
        for (String name : used) {
            var type = (JCPrimitiveTypeTree) environment.get(name);
            slots += type.typetag == TypeTag.LONG || type.typetag == TypeTag.DOUBLE ? 2 : 1;
        }
        if (slots <= 255 || used.isEmpty()) return null;
        var groups = new LinkedHashMap<TypeTag, java.util.List<String>>();
        for (String name : used) groups.computeIfAbsent(((JCPrimitiveTypeTree)environment.get(name)).typetag,
                ignored -> new ArrayList<>()).add(name);
        var definitions = new ListBuffer<JCStatement>();
        var replacements = new LinkedHashMap<String, JCExpression>();
        for (var group : groups.entrySet()) {
            Name array = freshBinding();
            var values = new ListBuffer<JCExpression>();
            int index = 0;
            for (String name : group.getValue()) {
                values.append(make.Ident(names.fromString(name)));
                replacements.put(name, make.Indexed(make.Ident(array), make.Literal(index++)));
            }
            var element = make.TypeIdent(group.getKey());
            definitions.append(make.VarDef(make.Modifiers(Flags.FINAL), array, make.TypeArray(element),
                    make.NewArray(element, List.nil(), values.toList())));
        }
        allocation.def = (JCClassDecl) replaceCaptures(allocation.def, replacements);
        return new LetExpr(definitions.toList(), allocation).withResultType(TreeCopier.copy(allocation.clazz));
    }

    private JCTree replaceCaptures(JCTree tree, Map<String, JCExpression> replacements) {
        if (tree == null) return null;
        if (tree instanceof JCIdent id && replacements.containsKey(id.name.toString()))
            return TreeCopier.copy(replacements.get(id.name.toString()));
        if (tree instanceof JCBlock block) {
            var scope = new LinkedHashMap<>(replacements);
            for (var statement : block.stats) replaceCaptures(statement, scope);
            return block;
        }
        if (tree instanceof JCVariableDecl variable) {
            variable.init = (JCExpression) replaceCaptures(variable.init, replacements);
            replacements.remove(variable.name.toString());
            return variable;
        }
        if (tree instanceof JCMethodDecl method) {
            var scope = new LinkedHashMap<>(replacements);
            for (var parameter : method.params) scope.remove(parameter.name.toString());
            method.body = (JCBlock) replaceCaptures(method.body, scope);
            return method;
        }
        if (tree instanceof JCClassDecl declaration) {
            var scope = new LinkedHashMap<>(replacements);
            for (var member : declaration.defs) if (member instanceof JCVariableDecl field) scope.remove(field.name.toString());
            for (var member : declaration.defs) replaceCaptures(member, new LinkedHashMap<>(scope));
            return declaration;
        }
        children(tree, child -> replaceCaptures(child, replacements));
        return tree;
    }

    private Name freshBinding() {
        Name name;
        do { name = names.fromString("$fenix$binding$" + sequence++); } while (!reserved.add(name.toString()));
        return name;
    }

    private LetExpr freshBindings(LetExpr let) {
        var substitutions = new LinkedHashMap<String, Name>();
        for (var definition : let.defs) {
            if (definition instanceof JCVariableDecl variable) {
                variable.init = (JCExpression)rename(variable.init, substitutions);
                variable.vartype = (JCExpression)rename(variable.vartype, substitutions);
                Name original = variable.name;
                variable.name = freshBinding();
                substitutions.put(original.toString(), variable.name);
            } else if (definition instanceof JCClassDecl declaration) {
                // A metadata-bearing local class has an observable binary name
                // recorded by LocalDeclarations. Compiler-only classes may be fresh.
                boolean metadata = false;
                for (var annotation : declaration.mods.annotations)
                    metadata |= new JavaPrinter().print(annotation.annotationType)
                            .equals("org.eclipse.ceylon.compiler.java.metadata.Ceylon");
                if (!metadata) {
                    Name original = declaration.name;
                    declaration.name = freshBinding();
                    substitutions.put(original.toString(), declaration.name);
                }
                rename(declaration, substitutions);
            } else rename(definition, substitutions);
        }
        let.expr = rename(let.expr, substitutions);
        let.withResultType((JCExpression)rename(let.resultType(), substitutions));
        return let;
    }

    private JCTree rename(JCTree tree, Map<String, Name> substitutions) {
        if (tree == null) return null;
        if (tree instanceof JCIdent id) {
            Name replacement = substitutions.get(id.name.toString());
            if (replacement != null) id.name = replacement;
            return id;
        }
        if (tree instanceof JCBlock block) {
            var scope = new LinkedHashMap<>(substitutions);
            for (var statement : block.stats) rename(statement, scope);
            return block;
        }
        if (tree instanceof JCVariableDecl variable) {
            variable.init = (JCExpression)rename(variable.init, substitutions);
            variable.vartype = (JCExpression)rename(variable.vartype, substitutions);
            substitutions.remove(variable.name.toString());
            return variable;
        }
        if (tree instanceof JCClassDecl declaration) {
            var scope = new LinkedHashMap<>(substitutions);
            for (var member : declaration.defs) if (member instanceof JCVariableDecl field) scope.remove(field.name.toString());
            declaration.extending = (JCExpression)rename(declaration.extending, scope);
            for (var implemented : declaration.implementing) rename(implemented, scope);
            for (var member : declaration.defs) rename(member, new LinkedHashMap<>(scope));
            return declaration;
        }
        if (tree instanceof JCMethodDecl method) {
            method.restype = (JCExpression)rename(method.restype, substitutions);
            var scope = new LinkedHashMap<>(substitutions);
            for (var parameter : method.params) {
                parameter.vartype = (JCExpression)rename(parameter.vartype, substitutions);
                scope.remove(parameter.name.toString());
            }
            method.body = (JCBlock)rename(method.body, scope);
            return method;
        }
        if (tree instanceof JCForLoop loop) {
            var scope = new LinkedHashMap<>(substitutions);
            for (var init : loop.init) rename(init, scope);
            rename(loop.cond, scope);
            for (var step : loop.step) rename(step, scope);
            rename(loop.body, scope);
            return loop;
        }
        children(tree, child -> rename(child, new LinkedHashMap<>(substitutions)));
        return tree;
    }

    private List<JCExpression> mapExpressions(List<JCExpression> expressions, Map<String, JCExpression> environment) {
        var result = new ListBuffer<JCExpression>();
        for (var expression : expressions) result.append(expression(expression, null, environment, null));
        return result.toList();
    }

    private JCExpression helper(LetExpr let, JCExpression expected, Map<String, JCExpression> environment) {
        var local = new LinkedHashMap<>(environment);
        for (var definition : let.defs) if (definition instanceof JCVariableDecl v) local.put(v.name.toString(), v.vartype);
        JCExpression resultType = let.resultType() == null ? inferred((JCExpression) let.expr, local) : let.resultType();
        if (resultType == null) resultType = expected;
        if (resultType == null && let.expr instanceof JCLiteral literal && literal.typetag == TypeTag.BOT)
            resultType = make.qualified("java.lang.Object");
        if (resultType == null) throw unsupported("helper result requires a syntax type or enclosing expected type in "
                + owner.name + " at " + let.pos + ": " + describe(let.expr));
        var used = new java.util.LinkedHashSet<String>();
        scan(let, node -> {
            if (node instanceof JCIdent id && environment.containsKey(id.name.toString())) used.add(id.name.toString());
        });
        // A shared array cell preserves binding updates, including writes before an
        // exception. Read-only captures remain ordinary arguments.
        scan(let, node -> {
            JCExpression target = switch (node) {
                case JCAssign a -> a.lhs;
                case JCAssignOp a -> (JCExpression) a.lhs;
                case JCUnary u when java.util.Set.of(JCTree.Tag.PREINC, JCTree.Tag.PREDEC,
                        JCTree.Tag.POSTINC, JCTree.Tag.POSTDEC).contains(u.opcode) -> u.arg;
                default -> null;
            };
            if (target instanceof JCIdent id && used.contains(id.name.toString()))
                boxedLocals.add(id.name.toString());
        });
        var capturedCells = new java.util.HashSet<String>();
        var params = new ListBuffer<JCVariableDecl>();
        var args = new ListBuffer<JCExpression>();
        for (String name : used) {
            JCExpression type = environment.get(name);
            JCIdent argument = make.Ident(names.fromString(name));
            if (boxedLocals.contains(name)) {
                type = make.TypeArray(type);
                capturedCells.add(name);
                cellArguments.add(argument);
            }
            params.append(make.VarDef(make.Modifiers(Flags.PARAMETER), names.fromString(name), type, null));
            args.append(argument);
        }
        boolean[] needsLocalScope = {false};
        java.util.function.Consumer<JCTree> checkLocal = node -> {
            if (node instanceof JCIdent id && localTypes.contains(id.name.toString())) needsLocalScope[0] = true;
        };
        scan(let, checkLocal);
        scan(resultType, checkLocal);
        for (var parameter : params) scan(parameter.vartype, checkLocal);
        var localPrefix = declarationPrefix;
        boolean lexical = needsLocalScope[0] && localPrefix != null;
        Name name;
        do { name = names.fromString("$fenix$let$" + sequence++); } while (hasMember(name));
        var body = make.at(let.pos).Block(0, let.defs.append(make.Return((JCExpression) let.expr)));
        var previousReturn = returnType;
        returnType = resultType;
        body = block(body, environment);
        body = (JCBlock) rewriteCells(body, capturedCells);
        returnType = previousReturn;
        // Recursive body lowering changes the maker cursor. The extracted method
        // and replacement call belong to the LetExpr, not its last definition.
        var method = make.at(let.pos).MethodDef(make.Modifiers(Flags.PRIVATE | Flags.SYNTHETIC | (staticContext ? Flags.STATIC : 0)), name,
                resultType, methodParameters, params.toList(), methodThrown, body, null);
        if (lexical) {
            // A member helper cannot name method-local classes. A declaration-only
            // local helper preserves their lexical identity; evaluation and explicit
            // capture arguments stay at the original expression site.
            Name helperName = freshBinding();
            method.mods.flags &= ~Flags.STATIC;
            method.typarams = List.nil(); // The enclosing method's parameters remain in scope.
            if (!staticContext) method.body = (JCBlock) qualifyEnclosingThis(method.body);
            var helper = make.ClassDef(make.Modifiers(Flags.FINAL), helperName, List.nil(), null, List.nil(), List.of(method));
            localPrefix.append(helper);
            JCExpression receiver = make.NewClass(null, List.nil(), make.Ident(helperName), List.nil(), null);
            return make.at(let.pos).Apply(List.nil(), make.Select(receiver, name), args.toList());
        }
        helpers.add(method);
        JCExpression receiver = staticContext ? make.Ident(owner.name) : make.Ident(names.fromString("this"));
        return make.Apply(List.nil(), make.Select(receiver, name), args.toList());
    }

    private JCTree qualifyEnclosingThis(JCTree tree) {
        if (tree instanceof JCClassDecl) return tree;
        if (tree instanceof JCIdent id && (id.name.contentEquals("this") || id.name.contentEquals("super")))
            return make.Select(make.Ident(owner.name), id.name);
        children(tree, this::qualifyEnclosingThis);
        return tree;
    }

    private List<JCStatement> parameterCells(List<JCVariableDecl> parameters, java.util.Set<String> active) {
        var cells = new ListBuffer<JCStatement>();
        for (var parameter : parameters) {
            String original = parameter.name.toString();
            if (!boxedLocals.contains(original)) continue;
            Name argument;
            do { argument = names.fromString("$fenix$cellarg$" + sequence++); } while (!reserved.add(argument.toString()));
            parameter.name = argument;
            var cell = make.VarDef(make.Modifiers(Flags.FINAL), names.fromString(original), parameter.vartype, make.Ident(argument));
            boxVariable(cell);
            active.add(original);
            cells.append(cell);
        }
        return cells.toList();
    }

    private void boxVariable(JCVariableDecl variable) {
        JCExpression component = erasedComponent(variable.vartype, new java.util.HashSet<>());
        JCExpression value = variable.init == null
                ? make.NewArray(component, List.of(make.Literal(1)), null)
                : make.NewArray(component, List.nil(), List.of(variable.init));
        variable.vartype = make.TypeArray(variable.vartype);
        if (!new JavaPrinter().print(component).equals(new JavaPrinter().print(((JCArrayTypeTree)variable.vartype).elemtype)))
            value = make.TypeCast(variable.vartype, value);
        variable.init = value;
        variable.mods.flags |= Flags.FINAL;
    }

    private JCExpression erasedComponent(JCExpression type, java.util.Set<String> seen) {
        if (type instanceof JCTypeApply application) return application.clazz;
        if (type instanceof JCArrayTypeTree array) return make.TypeArray(erasedComponent(array.elemtype, seen));
        if (type instanceof JCIdent id && seen.add(id.name.toString())) {
            for (var parameter : methodParameters.appendList(owner.typarams)) if (parameter.name.contentEquals(id.name))
                return parameter.bounds.isEmpty() ? make.qualified("java.lang.Object")
                        : erasedComponent(parameter.bounds.head, seen);
        }
        return type;
    }

    private JCTree rewriteCells(JCTree tree, java.util.Set<String> active) {
        if (tree == null) return null;
        if (tree instanceof JCIdent id)
            return active.contains(id.name.toString()) && !cellArguments.contains(id)
                    ? make.Indexed(id, make.Literal(0)) : id;
        if (tree instanceof JCBlock block) {
            var scope = new java.util.HashSet<>(active);
            var statements = new ListBuffer<JCStatement>();
            for (var statement : block.stats) statements.append((JCStatement)rewriteCells(statement, scope));
            block.stats = statements.toList();
            return block;
        }
        if (tree instanceof JCVariableDecl variable) {
            variable.init = (JCExpression)rewriteCells(variable.init, active);
            String name = variable.name.toString();
            if (boxedLocals.contains(name)) { boxVariable(variable); active.add(name); }
            else active.remove(name);
            return variable;
        }
        if (tree instanceof JCForLoop loop) {
            var scope = new java.util.HashSet<>(active);
            for (var init : loop.init) rewriteCells(init, scope);
            loop.cond = (JCExpression)rewriteCells(loop.cond, scope);
            for (var step : loop.step) rewriteCells(step, scope);
            loop.body = (JCStatement)rewriteCells(loop.body, scope);
            return loop;
        }
        if (tree instanceof JCEnhancedForLoop loop) {
            loop.expr = (JCExpression)rewriteCells(loop.expr, active);
            var scope = new java.util.HashSet<>(active);
            scope.remove(loop.var.name.toString());
            var cells = parameterCells(List.of(loop.var), scope);
            loop.body = make.Block(0, cells.append((JCStatement)rewriteCells(loop.body, scope)));
            return loop;
        }
        if (tree instanceof JCClassDecl declaration) {
            var scope = new java.util.HashSet<>(active);
            for (var member : declaration.defs) if (member instanceof JCVariableDecl field) scope.remove(field.name.toString());
            for (var member : declaration.defs) {
                if (member instanceof JCMethodDecl method) {
                    var nested = new java.util.HashSet<>(scope);
                    for (var parameter : method.params) nested.remove(parameter.name.toString());
                    method.body = (JCBlock)rewriteCells(method.body, nested);
                } else if (member instanceof JCVariableDecl field) field.init = (JCExpression)rewriteCells(field.init, scope);
                else rewriteCells(member, new java.util.HashSet<>(scope));
            }
            return declaration;
        }
        children(tree, child -> rewriteCells(child, new java.util.HashSet<>(active)));
        return tree;
    }

    private boolean hasMember(Name name) {
        for (var member : owner.defs) {
            if (member instanceof JCMethodDecl m && m.name.contentEquals(name)) return true;
            if (member instanceof JCVariableDecl v && v.name.contentEquals(name)) return true;
        }
        return false;
    }

    private JCExpression inferred(JCExpression expression, Map<String, JCExpression> environment) {
        if (expression != null && expression.checkedType() != null) return expression.checkedType();
        return switch (expression) {
            case null -> null;
            case JCIdent id -> environment.get(id.name.toString());
            case JCTypeCast cast -> (JCExpression) cast.clazz;
            case JCParens parens -> inferred(parens.expr, environment);
            case LetExpr let -> {
                var local = new LinkedHashMap<>(environment);
                for (var definition : let.defs) if (definition instanceof JCVariableDecl v) local.put(v.name.toString(), v.vartype);
                yield let.resultType() == null ? inferred((JCExpression)let.expr, local) : let.resultType();
            }
            case JCAssign assignment -> inferred(assignment.lhs, environment);
            case JCArrayAccess access -> inferred(access.indexed, environment) instanceof JCArrayTypeTree array ? array.elemtype : null;
            case JCConditional conditional -> {
                JCExpression type = inferred(conditional.truepart, environment);
                yield type == null ? inferred(conditional.falsepart, environment) : type;
            }
            case JCNewClass creation -> creation.clazz;
            case JCLiteral literal -> literal.typetag == TypeTag.CLASS ? make.qualified("java.lang.String")
                    : literal.typetag == TypeTag.BOT ? null : make.TypeIdent(literal.typetag);
            case JCInstanceOf test -> make.TypeIdent(TypeTag.BOOLEAN);
            case JCUnary unary -> unary.opcode == JCTree.Tag.NOT ? make.TypeIdent(TypeTag.BOOLEAN) : inferred(unary.arg, environment);
            case JCBinary binary -> switch (binary.opcode) {
                case AND, OR, EQ, NE, LT, GT, LE, GE -> make.TypeIdent(TypeTag.BOOLEAN);
                default -> inferred(binary.lhs, environment);
            };
            default -> null;
        };
    }

    // Syntax-only fields are public by design. Traverse those fields without
    // sourcefile/line-map metadata, preserving node identity and source positions.
    private static void children(JCTree tree, UnaryOperator<JCTree> transform) {
        for (Field field : tree.getClass().getFields()) {
            try {
                Object value = field.get(tree);
                if (value instanceof JCTree child) field.set(tree, transform.apply(child));
                else if (value instanceof List<?> list) {
                    var rewritten = new ListBuffer<JCTree>();
                    boolean trees = true;
                    for (Object item : list) {
                        if (!(item instanceof JCTree child)) { trees = false; break; }
                        rewritten.append(transform.apply(child));
                    }
                    if (trees) field.set(tree, rewritten.toList());
                }
            } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
        }
    }

    private static void scan(JCTree tree, java.util.function.Consumer<JCTree> visitor) {
        visitor.accept(tree);
        children(tree, child -> { scan(child, visitor); return child; });
    }

    private static String describe(JCTree tree) {
        try { return new JavaPrinter().print(tree); }
        catch (UnsupportedOperationException unsupported) { return tree.getClass().getSimpleName(); }
    }

    private static UnsupportedOperationException unsupported(String detail) {
        return new UnsupportedOperationException("Fenix: D4 LetExpr " + detail);
    }
}
