package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/** Read-only compiler experiment. The diagnostic-only joined inventory never reaches emission. */
public final class BoundaryProbe {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        for (var row : Files.readAllLines(root.resolve("cases.tsv"))) {
            var fields = row.split("\t");
            var id = fields[0];
            var source = new SourceUnit(id + ".ceylon", "app", Files.readString(root.resolve(id + ".ceylon")));
            var sources = List.of(source);
            var syntax = ScalarLowering.originalSyntax(sources);
            var checked = CeylonTypechecker.check(sources);
            System.out.printf("CASE %s syntax=%s frontend=%s%n", id, syntax.isEmpty(), checked.successful());
            if (checked.successful() != !id.equals("wrong-callback")) throw new AssertionError(checked.diagnostics());
            if (fields.length > 2) {
                var snapshot = BootstrapProbe.inspect(source, List.of(fields[2].split(",")));
                var joined = new ArrayList<>(snapshot.user().units());
                joined.addAll(snapshot.selected());
                var diagnostics = new ArrayList<Diagnostic>();
                new ScalarLowering(diagnostics).lower(new TypecheckResult(joined, List.of(), true),
                        new EntryPoint("app", "run"));
                diagnostics.forEach(d -> System.out.println("JOIN " + d));
                for (var selected : snapshot.selected()) {
                    if (diagnostics.stream().noneMatch(d -> d.sourceName().equals(selected.sourceName())
                            && d.message().contains("Documentation annotations"))) throw new AssertionError(id);
                }
            }
            var output = root.resolve(id + "-out");
            var result = CeylonJvmCompiler.compile(sources, new JvmCompileOptions(new EntryPoint("app", "run"), output),
                    app -> { throw new AssertionError("emitter reached"); },
                    stage -> { throw new AssertionError("publication reached"); });
            result.diagnostics().forEach(d -> System.out.println("COMPILER " + d));
            if (result.successful() || Files.exists(output) || !result.artifacts().isEmpty()
                    || result.diagnostics().stream().noneMatch(d -> d.line() > 0 && d.column() > 0
                        && d.message().contains(fields[1]))) throw new AssertionError(id);
        }
        var reserved = new SourceUnit("not.ceylon", "ceylon.language", "shared void run() {}");
        try {
            CeylonJvmCompiler.compile(List.of(reserved), new JvmCompileOptions(new EntryPoint("", "run"), root.resolve("reserved")));
            throw new AssertionError("reserved source accepted");
        } catch (IllegalArgumentException e) {
            if (!e.getMessage().contains("Reserved bootstrap package")) throw e;
            System.out.println("RESERVED " + e.getMessage());
        }
    }
}
