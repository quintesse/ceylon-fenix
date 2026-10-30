package org.eclipse.ceylon.compiler.typechecker.semantic;

/** An explicit source label, package identity, and immutable source text; no file lookup. */
public record SourceUnit(String sourceName, String packageName, String source) {}
