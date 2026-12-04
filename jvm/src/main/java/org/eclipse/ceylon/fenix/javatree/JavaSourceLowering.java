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
        relaxRecoveryFields(declaration);
        for (var member : declaration.defs) scan(member, tree -> {
            if (tree instanceof JCClassDecl nested) lower(nested);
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
