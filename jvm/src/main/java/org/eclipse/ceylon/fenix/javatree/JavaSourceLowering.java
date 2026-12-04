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
        eraseReferenceCastChecks(declaration);
        relaxRecoveryFields(declaration);
        for (var member : declaration.defs) scan(member, tree -> {
            if (tree instanceof JCClassDecl nested) lower(nested);
        });
        uncheckedBoundaries(declaration);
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
        var method = make.MethodDef(make.Modifiers(Flags.PRIVATE | Flags.STATIC, annotations), helper,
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
