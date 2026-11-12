package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Investigation only: independent frontend results and production rejection barriers. */
public class BoundaryProbe {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        for (String row : Files.readAllLines(root.resolve("cases.tsv"))) {
            var fields = row.split("\t");
            var name = fields[0];
            var dir = root.resolve(name);
            var sources = new ArrayList<SourceUnit>();
            try (var paths = Files.walk(dir)) {
                for (var p : paths.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                    var rel = dir.relativize(p);
                    sources.add(new SourceUnit(rel.toString(), rel.getParent() == null ? ""
                            : rel.getParent().toString().replace('\\', '.'), Files.readString(p)));
                }
            }
            boolean parse = sources.stream().allMatch(s -> CeylonParserFacade.parse(s.sourceName(), s.source()).successful());
            if (!parse) throw new AssertionError("Parse: " + name);
            var syntax = ScalarLowering.originalSyntax(sources);
            var checked = CeylonTypechecker.check(sources);
            System.out.println("CASE=" + name + " PARSE=" + parse + " SYNTAX_ADMITTED=" + syntax.isEmpty()
                    + " INDEPENDENT_SEMANTIC=" + checked.successful());
            checked.diagnostics().forEach(d -> System.out.println("SEMANTIC=" + d));
            if (checked.successful() != Boolean.parseBoolean(fields[1])) throw new AssertionError(name);
            if (name.equals("candidate") && checked.successful()) for (var u : checked.units())
                u.compilationUnit().visit(new Visitor() {
                    @Override public void visit(Tree.QualifiedMemberExpression n) {
                        if (n.getDeclaration() instanceof TypedDeclaration d)
                            System.out.println("MEMBER=" + d.getName() + " DECLARED=" + d.getType().asString()
                                    + " APPLIED=" + n.getTypeModel().asString());
                        super.visit(n);
                    }
                });
            for (int order = 0; order < 2; order++) {
                if (order == 1) Collections.reverse(sources);
                Path output = root.resolve("rejected-" + name + "-" + order);
                boolean[] checker = {false};
                var result = CeylonJvmCompiler.compile(sources,
                        new JvmCompileOptions(new EntryPoint(name.equals("candidate") ? "app" : "", "run"), output),
                        app -> { throw new AssertionError("Emission reached"); },
                        stage -> { throw new AssertionError("Publication reached"); },
                        input -> { checker[0] = true; return CeylonTypechecker.check(input); });
                result.diagnostics().forEach(d -> System.out.println("COMPILE=" + d));
                if (result.successful() || !result.artifacts().isEmpty() || Files.exists(output)
                        || checker[0] != syntax.isEmpty()
                        || result.diagnostics().stream().noneMatch(d -> d.line() > 0 && d.column() > 0))
                    throw new AssertionError("Rejection barrier: " + name);
                System.out.println("ORDER=" + order + " CHECKER=" + checker[0] + " EMITTER=false PUBLICATION=false ARTIFACTS=0");
            }
        }
    }
}
