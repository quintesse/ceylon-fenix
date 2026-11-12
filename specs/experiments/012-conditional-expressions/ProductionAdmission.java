package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** M12 excluded-expression batches must stop before emission and publication. */
public class ProductionAdmission {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var dependencies = args.length > 2
                ? new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(Path.of(args[2])))
                : org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.empty();
        int count = 0;
        try (var folders = Files.list(root)) {
            for (var folder : folders.filter(Files::isDirectory).sorted().toList()) {
                var units = new ArrayList<SourceUnit>();
                try (var files = Files.list(folder)) {
                    for (var file : files.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList())
                        units.add(new SourceUnit(file.toString(), "", Files.readString(file)));
                }
                for (var source : units)
                    if (!org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade.parse(source.sourceName(), source.source()).successful())
                        throw new AssertionError("Parser rejected fixture: " + folder);
                var syntax = ScalarLowering.originalSyntax(units);
                var frontend = org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.check(units, dependencies);
                boolean semanticFailure = folder.getFileName().toString().startsWith("semantic-");
                if (frontend.successful() == semanticFailure)
                    throw new AssertionError("incorrect independent semantic fixture: " + folder + frontend.diagnostics());
                frontend.diagnostics().forEach(d -> System.out.println("FRONTEND=" + d));
                String boundary = !syntax.isEmpty() ? "syntax" : !frontend.successful() ? "semantic" : "typed";
                System.out.println(folder.getFileName() + " boundary=" + boundary + " direct-semantic=" + frontend.successful());
                for (int order = 0; order < 2; order++) {
                    if (order == 1) Collections.reverse(units);
                    Path output = folder.resolve("api-" + order);
                    boolean[] checkerCalled = {false};
                    var result = CeylonJvmCompiler.compile(units,
                            new JvmCompileOptions(new EntryPoint("", "run"), output, dependencies),
                            app -> { throw new AssertionError("rejected batch reached emission"); },
                            stage -> { throw new AssertionError("rejected batch reached publication"); },
                            batch -> {
                                checkerCalled[0] = true;
                                if (!syntax.isEmpty()) throw new AssertionError("syntax rejection reached semantic checker");
                                return org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.check(batch);
                            });
                    if (dependencies.classPath().isEmpty() && checkerCalled[0] != syntax.isEmpty())
                        throw new AssertionError("incorrect compiler semantic boundary: " + folder);
                    if (result.successful() || !result.artifacts().isEmpty() || Files.exists(output))
                        throw new AssertionError("published rejected batch: " + folder);
                    var expected = folder.getFileName().toString().startsWith("semantic-")
                            ? Diagnostic.Origin.SEMANTIC : Diagnostic.Origin.UNSUPPORTED;
                    if (result.diagnostics().stream().noneMatch(d -> d.severity() == Diagnostic.Severity.ERROR && d.origin() == expected
                            && d.line() > 0 && d.column() > 0))
                        throw new AssertionError("missing located diagnostic: " + folder + result.diagnostics());
                    if (result.diagnostics().stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR && (d.origin() == Diagnostic.Origin.LEXER
                            || d.origin() == Diagnostic.Origin.PARSER
                            || (expected == Diagnostic.Origin.UNSUPPORTED && d.origin() == Diagnostic.Origin.SEMANTIC))))
                        throw new AssertionError("invalid negative fixture: " + folder + result.diagnostics());
                    if (semanticFailure && folder.getFileName().toString().equals("semantic-unresolved")
                            && result.diagnostics().stream().noneMatch(d -> d.code() == 100))
                        throw new AssertionError("missing stable unresolved-name code: " + result.diagnostics());
                    count++;
                }
            }
        }
        if (count != Integer.parseInt(args[1])) throw new AssertionError("incomplete matrix " + count);
        System.out.println("PASS " + count + " rejected API batches; no emission/publication");
    }
}
