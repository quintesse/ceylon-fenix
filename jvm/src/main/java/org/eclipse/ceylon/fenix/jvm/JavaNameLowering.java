package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Predicate;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;

/** Preserve resolved type owners across Java's expression and package namespaces. */
final class JavaNameLowering {
    static Set<String> lower(JCClassDecl declaration, Predicate<String> owners) {
        var bindings = new HashSet<String>();
        walk(declaration, node -> { if (node instanceof JCVariableDecl variable) bindings.add(variable.name.toString()); });
        var references = new HashSet<String>();
        rewrite(declaration, false, false, bindings, owners, references);
        return references;
    }

    private static String name(JCTree tree) {
        if (tree instanceof JCIdent id) return id.name.toString();
        if (tree instanceof JCFieldAccess access) {
            String prefix = name(access.selected);
            return prefix == null ? null : prefix.isEmpty() ? access.name.toString() : prefix + "." + access.name;
        }
        return null;
    }

    private static void rewrite(JCTree tree, boolean type, boolean qualifier, Set<String> bindings,
            Predicate<String> owners, Set<String> references) {
        if (tree == null) return;
        if (!qualifier) {
            String owner = name(tree);
            while (owner != null && !owners.test(owner)) {
                int dot = owner.lastIndexOf('.'); owner = dot < 0 ? null : owner.substring(0, dot);
            }
            if (owner != null) references.add(owner);
        }
        if (!type && tree instanceof JCFieldAccess access
                && !Set.of("class", "this", "super").contains(access.name.toString())) {
            String owner = name(access.selected);
            if (owner != null && owners.test(owner) && bindings.contains(owner.contains(".") ? owner.substring(0, owner.indexOf('.')) : owner)) {
                var make = new TreeMaker();
                // Type positions ignore expression bindings. Static selection through
                // this side-effect-free null cast keeps initialization and call order.
                access.selected = make.Parens(make.TypeCast(TreeCopier.copy(access.selected), make.Literal(null)));
            }
        }
        for (Field field : tree.getClass().getFields()) try {
            Object value = field.get(tree); String slot = field.getName();
            boolean childType = type || Set.of("vartype", "restype", "typeargs", "typarams", "bounds", "thrown",
                    "implementing", "extending", "elemtype").contains(slot)
                    || slot.equals("clazz") && (tree instanceof JCTypeApply || tree instanceof JCTypeCast || tree instanceof JCNewClass)
                    || tree instanceof JCFieldAccess access && Set.of("class", "this", "super").contains(access.name.toString());
            boolean childQualifier = tree instanceof JCFieldAccess && slot.equals("selected");
            if (value instanceof JCTree child) rewrite(child, childType, childQualifier, bindings, owners, references);
            else if (value instanceof org.eclipse.ceylon.fenix.javatree.List<?> list)
                for (Object item : list) if (item instanceof JCTree child) rewrite(child, childType, false, bindings, owners, references);
        } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
    }

    private static void walk(JCTree tree, java.util.function.Consumer<JCTree> action) {
        if (tree == null) return;
        action.accept(tree);
        for (Field field : tree.getClass().getFields()) try {
            Object value = field.get(tree);
            if (value instanceof JCTree child) walk(child, action);
            else if (value instanceof org.eclipse.ceylon.fenix.javatree.List<?> list)
                for (Object item : list) if (item instanceof JCTree child) walk(child, action);
        } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
    }
}
