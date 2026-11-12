package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;

/** Planning-only independent boundary measurements against the unchanged compiler. */
public class AdmissionProbe {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        if (args.length > 1 && args[1].equals("originals")) {
            try (var paths = Files.walk(root)) {
                for (var p : paths.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                    var source = new SourceUnit(p.getFileName().toString(), "ceylon.language", Files.readString(p));
                    var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
                    if (!parsed.successful()) throw new AssertionError("Original parse: " + p);
                    var gate = ScalarLowering.originalSyntax(List.of(source));
                    System.out.println("ORIGINAL=" + p.getFileName() + " PARSE=true ORIGINAL_SYNTAX=" + gate.isEmpty()
                            + " SEMANTIC=not-tested BACKEND=not-reached EXECUTION=none");
                    gate.stream().limit(3).forEach(System.out::println);
                }
            }
            return;
        }
        for (String row : Files.readAllLines(root.resolve("cases.tsv"))) {
            String[] fields = row.split("\t");
            String name = fields[0];
            boolean expectedSemantic = Boolean.parseBoolean(fields[1]);
            Path dir = root.resolve(name);
            var sources = new ArrayList<SourceUnit>();
            try (var paths = Files.walk(dir)) {
                for (var p : paths.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                    var rel = dir.relativize(p);
                    sources.add(new SourceUnit(rel.toString(), rel.getParent() == null ? ""
                            : rel.getParent().toString().replace('\\', '.'), Files.readString(p)));
                }
            }
            boolean parse = sources.stream().allMatch(s -> CeylonParserFacade.parse(s.sourceName(), s.source()).successful());
            if (!parse) throw new AssertionError("Parser fixture: " + name);
            var gate = ScalarLowering.originalSyntax(sources);
            var checked = CeylonTypechecker.check(sources);
            System.out.println("CASE=" + name + " PARSE=" + parse + " ORIGINAL_SYNTAX=" + gate.isEmpty()
                    + " SEMANTIC=" + checked.successful() + " COMPLETED=" + checked.analysisCompleted());
            if (checked.successful() != expectedSemantic) throw new AssertionError(name + checked.diagnostics());
            checked.diagnostics().forEach(d -> System.out.println("SEMANTIC_DIAGNOSTIC=" + d));
            if (checked.successful()) for (var u : checked.units()) u.compilationUnit().visit(new Visitor() {
                @Override public void visitAny(Node n) {
                    if (n instanceof Tree.IfExpression || n instanceof Tree.ThenOp || n instanceof Tree.DefaultOp) {
                        var term = (Tree.Term)n;
                        System.out.println("MODEL=" + n.getNodeType() + " TYPE=" + term.getTypeModel().asString());
                    }
                    super.visitAny(n);
                }
            }.setExceptionHandler((e,n) -> { throw new AssertionError(e); }));
            Path output = root.resolve("rejected-" + name);
            boolean[] checkerCalled = {false};
            var compiled = CeylonJvmCompiler.compile(sources,
                    new JvmCompileOptions(new EntryPoint(name.equals("candidate") ? "app" : "", "run"), output),
                    app -> { throw new AssertionError("Emitter reached: " + name); },
                    stage -> { throw new AssertionError("Publication reached: " + name); },
                    input -> { checkerCalled[0] = true; return CeylonTypechecker.check(input); });
            compiled.diagnostics().forEach(d -> System.out.println("COMPILE_DIAGNOSTIC=" + d));
            if (compiled.successful() || !compiled.artifacts().isEmpty() || Files.exists(output)
                    || checkerCalled[0] != gate.isEmpty()
                    || compiled.diagnostics().stream().noneMatch(d -> d.line() > 0 && d.column() > 0))
                throw new AssertionError("Rejection barrier: " + name);
            System.out.println("BACKEND_ADMITTED=false CHECKER_CALLED=" + checkerCalled[0]
                    + " EMITTER_CALLED=false ARTIFACTS=0");
        }
    }
}
