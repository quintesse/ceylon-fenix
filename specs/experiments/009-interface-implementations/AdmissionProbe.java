package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** Investigation-only access to existing no-emission/no-publication test hooks. */
public class AdmissionProbe {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); int count=0;
        try(var files=Files.list(root)) {
            for(var file:files.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()) {
                Path output=root.resolve(file.getFileName()+"-api-output");
                var result=CeylonJvmCompiler.compile(
                    List.of(new SourceUnit(file.getFileName().toString(),"",Files.readString(file))),
                    new JvmCompileOptions(new EntryPoint("","run"),output),
                    app->{throw new AssertionError("rejected source reached emission");},
                    stage->{throw new AssertionError("rejected source reached publication");});
                if(result.successful()||!result.artifacts().isEmpty()||Files.exists(output))
                    throw new AssertionError("published rejected source: "+file);
                if(result.diagnostics().stream().noneMatch(d->d.origin()==Diagnostic.Origin.UNSUPPORTED
                    &&d.line()>0&&d.column()>0))throw new AssertionError(result.diagnostics());
                if(result.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.SEMANTIC
                    ||d.origin()==Diagnostic.Origin.LEXER||d.origin()==Diagnostic.Origin.PARSER))
                    throw new AssertionError("invalid negative fixture: "+result.diagnostics());
                System.out.println(file.getFileName()+" "+result.diagnostics()); count++;
            }
        }
        if(count!=10)throw new AssertionError("expected ten paired negatives, got "+count);
        System.out.println("PASS "+count+" UNSUPPORTED cases; emission/publication hooks not reached");
    }
}
