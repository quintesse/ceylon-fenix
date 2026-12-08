package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/** Shared explicit-file boundary for checking and compilation. */
final class SourceInputs {
    private SourceInputs() {}
    static List<SourceUnit> read(List<String> operands, Path root) throws IOException {
            if (operands.isEmpty()) throw new IllegalArgumentException("Supply at least one .ceylon file");
            var sources = new ArrayList<SourceUnit>();
            var files = new HashSet<Path>();
            var identities = new HashSet<List<String>>();
            for (var operand : operands) {
                if (operand.codePoints().anyMatch(Character::isISOControl))
                    throw new IllegalArgumentException("Control character in source name: " + operand);
                Path file = Path.of(operand).toRealPath();
                if (!Files.isRegularFile(file) || !file.getFileName().toString().endsWith(".ceylon")
                        || file.getFileName().toString().equals(".ceylon"))
                    throw new IllegalArgumentException("Source operand must be a regular .ceylon file: " + operand);
                if (!files.add(file)) throw new IllegalArgumentException("Duplicate canonical source file: " + operand);
                String pkg = "";
                if (root != null) {
                    if (!file.startsWith(root)) throw new IllegalArgumentException("Source is outside --source-root: " + operand);
                    Path parent = root.relativize(file.getParent());
                    // A literal dot in a directory is not an implicit package hierarchy.
                    var segments = new ArrayList<String>();
                    for (var part : parent) {
                        String segment = part.toString();
                        if (segment.isEmpty()) continue;
                        if (segment.contains(".")) throw new IllegalArgumentException("Invalid package directory: " + segment);
                        CeylonTypechecker.validatePackageName(segment);
                        segments.add(segment);
                    }
                    pkg = String.join(".", segments);
                }
                CeylonTypechecker.validatePackageName(pkg);
                if (!identities.add(List.of(pkg, file.getFileName().toString())))
                    throw new IllegalArgumentException("Duplicate package/filename: " + operand);
                sources.add(new SourceUnit(operand, pkg, Files.readString(file, StandardCharsets.UTF_8)));
            }
            return List.copyOf(sources);
    }
}
