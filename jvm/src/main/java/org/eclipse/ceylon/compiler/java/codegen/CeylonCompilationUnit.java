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

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree.CompilationUnit;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.fenix.javatree.JCTree;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCCompilationUnit;
import org.eclipse.ceylon.fenix.javatree.List;

/**
 * Stupid wrapper to store a ceylon CU in a javac CU.
 */
public class CeylonCompilationUnit extends JCCompilationUnit {

    public final CompilationUnit ceylonTree;

    protected CeylonCompilationUnit(List<JCAnnotation> packageAnnotations, JCExpression pid, List<JCTree> defs, JavaFileObject sourcefile, Tree.CompilationUnit ceylonTree) {
        super(packageAnnotations, pid, defs);
        // Fenix: syntax carries source and Ceylon tree; no javac attribution scopes.
        this.sourcefile = sourcefile;
        this.ceylonTree = ceylonTree;
    }

}
