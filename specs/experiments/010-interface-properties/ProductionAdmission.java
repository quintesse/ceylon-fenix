package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** M10 excluded-property batches must stop before emission and publication. */
public class ProductionAdmission {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        int count = 0;
        try (var folders = Files.list(root)) {
            for (var folder : folders.filter(Files::isDirectory).sorted().toList()) {
                var units = new ArrayList<SourceUnit>();
                try (var files = Files.list(folder)) {
                    for (var file : files.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList())
                        units.add(new SourceUnit(file.toString(), "", Files.readString(file)));
                }
                for (int order = 0; order < 2; order++) {
                    if (order == 1) Collections.reverse(units);
                    Path output = folder.resolve("api-" + order);
                    var result = CeylonJvmCompiler.compile(units,
                            new JvmCompileOptions(new EntryPoint("", "run"), output),
                            app -> { throw new AssertionError("rejected batch reached emission"); },
                            stage -> { throw new AssertionError("rejected batch reached publication"); });
                    if (result.successful() || !result.artifacts().isEmpty() || Files.exists(output))
                        throw new AssertionError("published rejected batch: " + folder);
                    var expected = folder.getFileName().toString().startsWith("semantic-")
                            ? Diagnostic.Origin.SEMANTIC : Diagnostic.Origin.UNSUPPORTED;
                    if (result.diagnostics().stream().noneMatch(d -> d.origin() == expected
                            && d.line() > 0 && d.column() > 0))
                        throw new AssertionError("missing located diagnostic: " + folder + result.diagnostics());
                    if (result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.LEXER
                            || d.origin() == Diagnostic.Origin.PARSER
                            || (expected == Diagnostic.Origin.UNSUPPORTED && d.origin() == Diagnostic.Origin.SEMANTIC)))
                        throw new AssertionError("invalid negative fixture: " + folder + result.diagnostics());
                    count++;
                }
            }
        }
        if (count != Integer.parseInt(args[1])) throw new AssertionError("incomplete matrix " + count);
        System.out.println("PASS " + count + " rejected API batches; no emission/publication");
    }
}
