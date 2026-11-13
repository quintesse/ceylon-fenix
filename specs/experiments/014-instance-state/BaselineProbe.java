package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/** Planning evidence only. Uses the unmodified production pipeline and independent checker. */
public class BaselineProbe {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        int batches = 0;
        for (String row : Files.readAllLines(root.resolve("cases.tsv"))) {
            var fields = row.split("\t");
            var dir = root.resolve(fields[0]);
            var sources = new ArrayList<SourceUnit>();
            try (var paths = Files.walk(dir)) {
                for (var path : paths.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                    var relative = dir.relativize(path);
                    sources.add(new SourceUnit(relative.toString(), relative.getParent() == null ? ""
                            : relative.getParent().toString().replace('\\', '.'), Files.readString(path)));
                }
            }
            boolean parse = sources.stream().allMatch(s -> CeylonParserFacade.parse(s.sourceName(), s.source()).successful());
            if (!parse) throw new AssertionError("parse: " + fields[0]);
            var syntax = ScalarLowering.originalSyntax(sources);
            var checked = CeylonTypechecker.check(sources);
            System.out.println("CASE=" + fields[0] + " PARSE=true SYNTAX=" + syntax.isEmpty()
                    + " SEMANTIC=" + checked.successful());
            checked.diagnostics().forEach(d -> System.out.println("SEMANTIC=" + d));
            if (checked.successful() != Boolean.parseBoolean(fields[1])) throw new AssertionError(fields[0]);
            // Add a valid unused source to every batch; no supported-only partial emission.
            sources.add(new SourceUnit("good.ceylon", "", "Integer good()=>1;"));
            for (int order = 0; order < 2; order++) {
                if (order == 1) Collections.reverse(sources);
                Path output = root.resolve("rejected-" + fields[0] + "-" + order);
                boolean[] checker = {false};
                var result = CeylonJvmCompiler.compile(sources,
                        new JvmCompileOptions(new EntryPoint(fields[0].equals("candidate") ? "app" : "", "run"), output),
                        app -> { throw new AssertionError("Emission reached"); },
                        stage -> { throw new AssertionError("Publication reached"); },
                        input -> { checker[0] = true; return CeylonTypechecker.check(input); });
                result.diagnostics().forEach(d -> System.out.println("COMPILE=" + d));
                if (result.successful() || !result.artifacts().isEmpty() || Files.exists(output)
                        || checker[0] != syntax.isEmpty()
                        || result.diagnostics().stream().noneMatch(d -> d.line() > 0 && d.column() > 0))
                    throw new AssertionError("barrier: " + fields[0]);
                System.out.println("ORDER=" + order + " CHECKER=" + checker[0] + " EMITTER=false PUBLICATION=false ARTIFACTS=0");
                batches++;
            }
        }
        System.out.println("PASS " + batches + " rejected mixed API batches");
    }
}
