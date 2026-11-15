package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** Production M9 whole-batch checks; historical AdmissionProbe remains unchanged. */
public class ProductionAdmission {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); int count=0;
        try(var folders=Files.list(root)) {
            for(var folder:folders.filter(Files::isDirectory).sorted().toList()) {
                List<SourceUnit> sources=new ArrayList<>();
                try(var files=Files.list(folder)) {
                    for(var file:files.filter(p->p.toString().endsWith(".ceylon")).sorted().toList())
                        sources.add(new SourceUnit(file.toString(),"",Files.readString(file)));
                }
                for(int order=0;order<2;order++) {
                    if(order==1) Collections.reverse(sources);
                    Path output=folder.resolve("api-"+order);
                    var result=CeylonJvmCompiler.compile(sources,
                        new JvmCompileOptions(new EntryPoint("","run"),output),
                        app->{throw new AssertionError("rejected batch reached emission");},
                        stage->{throw new AssertionError("rejected batch reached publication");});
                    if(result.successful()||!result.artifacts().isEmpty()||Files.exists(output))
                        throw new AssertionError("published rejected batch: "+folder);
                    // No implicit Java loading: this import retains the existing missing-package semantic error.
                    var expected=folder.getFileName().toString().startsWith("java-instance-")
                        ? Diagnostic.Origin.SEMANTIC : Diagnostic.Origin.UNSUPPORTED;
                    if(result.diagnostics().stream().noneMatch(d->d.origin()==expected &&d.line()>0&&d.column()>0))
                        throw new AssertionError(folder+" "+result.diagnostics());
                    if(result.diagnostics().stream().anyMatch(d->(d.origin()==Diagnostic.Origin.SEMANTIC && expected!=Diagnostic.Origin.SEMANTIC)
                        ||d.origin()==Diagnostic.Origin.LEXER||d.origin()==Diagnostic.Origin.PARSER))
                        throw new AssertionError("invalid negative fixture: "+folder+" "+result.diagnostics());
                    if(folder.getFileName().toString().startsWith("generic-interface-optional-")
                        && result.diagnostics().stream().noneMatch(d->d.message().contains("Generic arguments require")))
                        throw new AssertionError("wrong optional-actual boundary "+folder+result.diagnostics());
                    if((folder.getFileName().toString().startsWith("default-") || folder.getFileName().toString().startsWith("sequence-"))
                        && !folder.getFileName().toString().endsWith("declaration")
                        && ScalarLowering.originalSyntax(sources).isEmpty()) {
                        long calls=result.diagnostics().stream().filter(d->d.origin()==Diagnostic.Origin.UNSUPPORTED
                            &&d.message().contains("Defaulted and sequenced") && d.sourceName().endsWith("part"+(sources.size()==3?1:0)+".ceylon")
                            && d.line()>0).count();
                        if(calls<1)throw new AssertionError("missing invocation diagnostic: "+result.diagnostics());
                    }
                    System.out.println(folder.getFileName()+" order="+order+" "+result.diagnostics()); count++;
                }
            }
        }
        if(count!=Integer.parseInt(args[1]))throw new AssertionError("incomplete matrix: "+count);
        System.out.println("PASS "+count+" rejected batches; no emission/publication");
    }
}
