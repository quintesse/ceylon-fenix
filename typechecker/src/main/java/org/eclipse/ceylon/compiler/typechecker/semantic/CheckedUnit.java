package org.eclipse.ceylon.compiler.typechecker.semantic;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** AST and models are mutable and owned by this invocation. Syntax failure may leave a null AST. */
public record CheckedUnit(String sourceName, String packageName, Tree.CompilationUnit compilationUnit) {}
