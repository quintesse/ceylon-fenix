package org.eclipse.ceylon.ceylondoc;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Package;

/** Invocation-owned source access for the historical documentation renderers. */
final class DocUnit {
    private final CheckedUnit checked;
    private final Charset encoding;
    DocUnit(CheckedUnit checked, Charset encoding) { this.checked = checked; this.encoding = encoding; }
    Tree.CompilationUnit getCompilationUnit() { return checked.compilationUnit(); }
    Unit getUnit() { return getCompilationUnit().getUnit(); }
    Package getPackage() { return getUnit().getPackage(); }
    String getPathRelativeToSrcDir() { return checked.packageName().replace('.', '/') + "/" + getUnitFile().getName(); }
    SourceFile getUnitFile() { return new SourceFile(); }
    final class SourceFile {
        String getName() { return Path.of(checked.sourceName()).getFileName().toString(); }
        InputStream getInputStream() throws IOException {
            return Files.newInputStream(Path.of(checked.sourceName()));
        }
    }
}
