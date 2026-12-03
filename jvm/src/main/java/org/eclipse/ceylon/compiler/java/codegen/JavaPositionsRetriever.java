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

// Fenix: source-tree positions are retained; printed offsets require printer instrumentation.
package org.eclipse.ceylon.compiler.java.codegen;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.fenix.javatree.JCTree.JCCompilationUnit;
import org.eclipse.ceylon.fenix.javatree.Position;

public class JavaPositionsRetriever {
    private final Map<Integer, Set<Node>> ceylonNodesAtPosition = new TreeMap<>();
    private static UnsupportedOperationException deferred() {
        return new UnsupportedOperationException("Fenix: Java output position mapping needs printer instrumentation");
    }
    public Position.LineMap getJavaLineMap() { throw deferred(); }
    public Position.LineMap getCeylonLineMap() { throw deferred(); }
    public void retrieve(JCCompilationUnit unit) { throw deferred(); }
    public String getSourceCode() { throw deferred(); }
    public String getJavaSourceCodeWithCeylonLines() { throw deferred(); }
    public String getJavaSourceCodeWithCeylonPositions() { throw deferred(); }
    public Map<Integer, Set<Integer>> getCeylonToJavaLineMap() { throw deferred(); }
    public void addCeylonNode(int tokenStartPosition, Node node) {
        ceylonNodesAtPosition.computeIfAbsent(tokenStartPosition, p -> new LinkedHashSet<>()).add(node);
    }
}
