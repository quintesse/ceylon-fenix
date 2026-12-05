package org.eclipse.ceylon.fenix.javatree;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.function.Consumer;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;

/** Adapts fork-only flow rules after LetExpr lowering, without changing Ceylon models. */
public final class JavaSourceLowering {
    private JavaSourceLowering() {}

    public static void lower(JCClassDecl declaration) {
        normalizeForwardLocals(declaration);
        eraseReferenceCastChecks(declaration);
        relaxRecoveryFields(declaration);
        for (var member : declaration.defs) scan(member, tree -> {
            if (tree instanceof JCClassDecl nested) lower(nested);
        });
        uncheckedBoundaries(declaration);
    }

    // Fork Attr allowed local class references before their declaration. Java source
    // needs the capture cell first, the class next, then its allocation. The cell's
    // erased Object carrier breaks the circular source scope; reads retain casts.
    private static void normalizeForwardLocals(JCTree tree) {
        if (tree == null) return;
        if (tree instanceof JCBlock block) {
            var stats = new java.util.ArrayList<JCStatement>();
            for (var statement : block.stats) stats.add(statement);
            for (int i = 0; i + 2 < stats.size(); i++) {
                if (!(stats.get(i) instanceof JCVariableDecl cell)
                        || !(cell.vartype instanceof JCTypeApply application)
                        || application.arguments.size() != 1
                        || !(stats.get(i + 1) instanceof JCExpressionStatement initialize)
                        || !(initialize.expr instanceof JCAssign assignment)
                        || !(assignment.lhs instanceof JCFieldAccess target)
                        || !(target.selected instanceof JCIdent id) || !id.name.equals(cell.name)
                        || !(assignment.rhs instanceof JCNewClass allocation)
                        || !(stats.get(i + 2) instanceof JCClassDecl local)) continue;
                if (!new JavaPrinter().print(application.arguments.head).equals(local.name.toString())
                        || !new JavaPrinter().print(allocation.clazz).equals(local.name.toString())) continue;
                var originalType = application.arguments.head;
                application.arguments = List.of(new TreeMaker().qualified("java.lang.Object"));
                if (cell.init instanceof JCNewClass constructor) constructor.clazz = TreeCopier.copy(application);
                stats.set(i + 1, local); stats.set(i + 2, initialize);
                for (int j = i + 1; j < stats.size(); j++)
                    stats.set(j, (JCStatement) castCellReads(stats.get(j), cell.name, target.name, originalType, false));
            }
            // Legacy singleton constructors put their empty capture boxes before
            // the local class too, with allocation already after the class. A
            // captured variable may also precede the class that types its value.
            for (int i = 0; i < stats.size(); i++) {
                if (!(stats.get(i) instanceof JCVariableDecl cell)
                        || !(cell.vartype instanceof JCTypeApply application)
                        || application.arguments.size() != 1
                        || !new JavaPrinter().print(application.clazz)
                            .equals("org.eclipse.ceylon.compiler.java.language.VariableBox")) continue;
                JCExpression valueType = application.arguments.head;
                JCExpression nominal = valueType instanceof JCTypeApply applied ? applied.clazz : valueType;
                if (!(nominal instanceof JCIdent typeName)) continue;
                int declaration = -1;
                for (int j = i + 1; j < stats.size(); j++) {
                    if (stats.get(j) instanceof JCClassDecl local && local.name.equals(typeName.name)) {
                        declaration = j;
                        break;
                    }
                }
                if (declaration < 0) continue;
                application.arguments = List.of(new TreeMaker().qualified("java.lang.Object"));
                if (cell.init instanceof JCNewClass constructor) constructor.clazz = TreeCopier.copy(application);
                for (int j = declaration; j < stats.size(); j++)
                    stats.set(j, (JCStatement) castCellReads(stats.get(j), cell.name,
                            new Names().fromString("ref"), valueType, false));
            }
            block.stats = List.from(stats);
        }
        for (Field field : tree.getClass().getFields()) {
            try {
                var value = field.get(tree);
                if (value instanceof JCTree child) normalizeForwardLocals(child);
                else if (value instanceof List<?> list) for (Object child : list)
                    if (child instanceof JCTree syntax) normalizeForwardLocals(syntax);
            } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
        }
    }

    private static JCTree castCellReads(JCTree tree, Name cell, Name member, JCExpression type, boolean target) {
        if (tree == null) return null;
        if (!target && tree instanceof JCFieldAccess access && access.name.contentEquals(member)
                && access.selected instanceof JCIdent id && id.name.equals(cell))
            return new TreeMaker().TypeCast(TreeCopier.copy(type), access);
        for (Field field : tree.getClass().getFields()) {
            try {
                var value = field.get(tree);
                boolean lhs = (tree instanceof JCAssign || tree instanceof JCAssignOp) && field.getName().equals("lhs");
                if (value instanceof JCTree child) field.set(tree, castCellReads(child, cell, member, type, lhs));
                else if (value instanceof List<?> list) {
                    var rewritten = new ListBuffer<JCTree>();
                    boolean trees = true;
                    for (Object child : list) {
                        if (!(child instanceof JCTree syntax)) { trees = false; break; }
                        rewritten.append(castCellReads(syntax, cell, member, type, false));
                    }
                    if (trees) field.set(tree, rewritten.toList());
                }
            } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
        }
        return tree;
    }

    // The checked Ceylon conversion may relate covariant instantiations that
    // Java considers disjoint. Keep the runtime target check through Object.
    private static void eraseReferenceCastChecks(JCClassDecl declaration) {
        var make = new TreeMaker();
        for (var member : declaration.defs) scan(member, tree -> {
            if (!(tree instanceof JCTypeCast cast) || cast.clazz instanceof JCPrimitiveTypeTree
                    || new JavaPrinter().print(cast.clazz).equals("java.lang.Object")) return;
            if (!(cast.expr instanceof JCTypeCast inner) || !new JavaPrinter().print(inner.clazz).equals("java.lang.Object"))
                cast.expr = make.TypeCast(make.qualified("java.lang.Object"), cast.expr);
        });
    }

    private static void relaxRecoveryFields(JCClassDecl declaration) {
        var fields = new LinkedHashMap<String, JCVariableDecl>();
        for (var member : declaration.defs) {
            if (member instanceof JCVariableDecl field && field.init == null
                    && (field.mods.flags & (Flags.PRIVATE | Flags.STATIC | Flags.FINAL))
                        == (Flags.PRIVATE | Flags.STATIC | Flags.FINAL))
                fields.put(field.name.toString(), field);
        }
        for (var member : declaration.defs) {
            if (!(member instanceof JCBlock initializer) || (initializer.flags & Flags.STATIC) == 0) continue;
            var shadowed = new HashSet<String>();
            scan(initializer, tree -> {
                if (tree instanceof JCVariableDecl local) shadowed.add(local.name.toString());
            });
            scan(initializer, tree -> {
                if (!(tree instanceof JCTry attempt)) return;
                var assigned = assignedNames(attempt.body);
                for (var catcher : attempt.catchers) {
                    var recovered = assignedNames(catcher.body);
                    for (String name : assigned) {
                        if (recovered.contains(name) && !shadowed.contains(name) && fields.containsKey(name))
                            fields.get(name).mods.flags &= ~Flags.FINAL;
                    }
                }
            });
        }
    }

    private static void uncheckedBoundaries(JCClassDecl declaration) {
        var make = new TreeMaker();
        var names = new Names();
        var used = new HashSet<String>();
        for (var member : declaration.defs) scan(member, tree -> {
            if (tree instanceof JCIdent id) used.add(id.name.toString());
            if (tree instanceof JCVariableDecl variable) used.add(variable.name.toString());
            if (tree instanceof JCMethodDecl method) used.add(method.name.toString());
            if (tree instanceof JCTypeParameter parameter) used.add(parameter.name.toString());
        });
        Name helper = fresh(names, used, "$fenix$rethrow$");
        Name caught = fresh(names, used, "$fenix$caught$");
        boolean needed = false;
        for (var member : declaration.defs) {
            // Ceylon permits catching a checked Java exception even when a Ceylon
            // call does not advertise Java throws. Dispatch in source order without
            // imposing javac's checked-catch reachability rule.
            scan(member, tree -> {
                if (!(tree instanceof JCTry attempt) || attempt.catchers.isEmpty()) return;
                Name dispatch = fresh(names, used, "$fenix$catch$");
                JCStatement next = make.Throw(make.Apply(List.nil(), make.Ident(helper), List.of(make.Ident(dispatch))));
                var catches = new java.util.ArrayList<JCCatch>();
                for (var catcher : attempt.catchers) catches.add(catcher);
                for (int i = catches.size() - 1; i >= 0; i--) {
                    var catcher = catches.get(i);
                    var binding = TreeCopier.copy(catcher.param);
                    binding.init = make.TypeCast(binding.vartype, make.Ident(dispatch));
                    var body = make.Block(0, catcher.body.stats.prepend(binding));
                    next = make.If(make.TypeTest(make.Ident(dispatch), catcher.param.vartype), body, next);
                }
                var parameter = make.VarDef(make.Modifiers(Flags.FINAL), dispatch, make.qualified("java.lang.Throwable"), null);
                attempt.catchers = List.of(make.Catch(parameter, make.Block(0, List.of(next))));
            });
            if (member instanceof JCMethodDecl method && method.body != null && method.body.stats.nonEmpty()) {
                // JDK 25 permits a constructor prologue, but delegation cannot be inside a try.
                var prefix = new ListBuffer<JCStatement>();
                var remaining = method.body.stats;
                if (method.name.contentEquals("<init>")) {
                    int delegation = -1;
                    int index = 0;
                    for (var statement : remaining) {
                        if (isDelegation(statement)) delegation = index;
                        index++;
                    }
                    for (int i = 0; i <= delegation; i++) {
                        prefix.append(remaining.head);
                        remaining = remaining.tail;
                    }
                }
                if (remaining.nonEmpty()) {
                    prefix.append(boundary(make, helper, caught, make.Block(0, remaining)));
                    method.body.stats = prefix.toList();
                    needed = true;
                }
            } else if (member instanceof JCBlock initializer && initializer.stats.nonEmpty()) {
                initializer.stats = List.of(boundary(make, helper, caught, make.Block(0, initializer.stats)));
                needed = true;
            }
        }
        if (!needed) return;
        Name thrown = fresh(names, used, "$fenix$Thrown$");
        var exception = make.Ident(caught);
        List<JCAnnotation> annotations = List.nil();
        // Match legacy DISABLE_MODEL_ANNOS: annotation-free owners stay annotation-free.
        for (var annotation : declaration.mods.annotations) {
            if (new JavaPrinter().print(annotation.annotationType).equals("org.eclipse.ceylon.compiler.java.metadata.Ceylon")) {
                annotations = List.of(make.Annotation(make.qualified("org.eclipse.ceylon.compiler.java.metadata.Ignore"), List.nil()));
                break;
            }
        }
        var method = make.MethodDef(make.Modifiers(Flags.PRIVATE | Flags.STATIC | Flags.SYNTHETIC, annotations), helper,
                make.qualified("java.lang.RuntimeException"),
                List.of(make.TypeParameter(thrown, List.of(make.qualified("java.lang.Throwable")))),
                List.of(make.VarDef(make.Modifiers(Flags.PARAMETER), caught, make.qualified("java.lang.Throwable"), null)),
                List.of(make.Ident(thrown)), make.Block(0, List.of(make.Throw(make.TypeCast(make.Ident(thrown), exception)))), null);
        declaration.defs = declaration.defs.append(method);
    }

    private static Name fresh(Names names, Set<String> used, String prefix) {
        int index = 0;
        while (!used.add(prefix + index)) index++;
        return names.fromString(prefix + index);
    }

    private static boolean isDelegation(JCStatement statement) {
        if (!(statement instanceof JCExpressionStatement exec) || !(exec.expr instanceof JCMethodInvocation invocation)) return false;
        Name name = invocation.meth instanceof JCIdent id ? id.name
                : invocation.meth instanceof JCFieldAccess access ? access.name : null;
        return name != null && (name.contentEquals("this") || name.contentEquals("super"));
    }

    private static JCTry boundary(TreeMaker make, Name helper, Name caught, JCBlock body) {
        var parameter = make.VarDef(make.Modifiers(0), caught, make.qualified("java.lang.Throwable"), null);
        // A throws-only type variable infers RuntimeException (JLS 18.4); no wrapper is allocated.
        var rethrow = make.Throw(make.Apply(List.nil(), make.Ident(helper), List.of(make.Ident(caught))));
        return make.Try(body, List.of(make.Catch(parameter, make.Block(0, List.of(rethrow)))), null);
    }

    private static Set<String> assignedNames(JCTree tree) {
        var names = new HashSet<String>();
        scan(tree, child -> {
            if (child instanceof JCAssign assignment && assignment.lhs instanceof JCIdent target)
                names.add(target.name.toString());
        });
        return names;
    }

    // Nested classes own separate fields/scopes; callers explicitly lower them.
    private static void scan(JCTree tree, Consumer<JCTree> visitor) {
        if (tree == null) return;
        visitor.accept(tree);
        if (tree instanceof JCClassDecl) return;
        for (Field field : tree.getClass().getFields()) {
            try {
                Object value = field.get(tree);
                if (value instanceof JCTree child) scan(child, visitor);
                else if (value instanceof List<?> list)
                    for (Object item : list) if (item instanceof JCTree child) scan(child, visitor);
            } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
        }
    }
}
