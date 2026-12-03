/*
 * Copyright Red Hat Inc. and/or its affiliates and other contributors
 * as indicated by the authors tag. All rights reserved.
 *
 * This copyrighted material is made available to anyone wishing to use,
 * modify, copy, or redistribute it subject to the terms and conditions
 * of the GNU General Public License version 2.
 * 
 * This particular file is subject to the "Classpath" exception as provided in the 
 * LICENSE file that accompanied this code.
 * 
 * This program is distributed in the hope that it will be useful, but WITHOUT A
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License,
 * along with this distribution; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA  02110-1301, USA.
 */
// Fenix: use the Java source syntax tree API in place of forked javac.
package org.eclipse.ceylon.compiler.java.codegen;

import java.util.IdentityHashMap;

import org.eclipse.ceylon.fenix.javatree.JCTree;

public class TreeValidator<P>  {

    IdentityHashMap<JCTree , Object> trees = new IdentityHashMap<JCTree , Object>();

    protected void check(JCTree node) {
        if (trees.containsKey(node)) {
            new RuntimeException("not a tree! " + node + " occurs twice").printStackTrace();;
        }
        trees.put(node, null);
    }
    public void scan(JCTree tree) {
        if(tree!=null) check(tree);
        // Fenix: syntax fields contain no Symbol/Type graph; traverse their children directly.
        if (tree == null) return;
        try {
            for (java.lang.reflect.Field field : tree.getClass().getFields()) {
                Object value = field.get(tree);
                if (value instanceof JCTree child) scan(child);
                else if (value instanceof Iterable<?> children)
                    for (Object child : children) if (child instanceof JCTree node) scan(node);
            }
        } catch (IllegalAccessException e) { throw new IllegalStateException(e); }

    }
    public void visitTopLevel(JCTree.JCCompilationUnit tree) {
        scan(tree);
    }

    
}
