package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/** M14 whole-batch negatives must stop before Java emission and publication. */
public final class ProductionAdmission {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); int expected=Integer.parseInt(args[1]); int count=0;
        int shard=args.length>2?Integer.parseInt(args[2]):0, shards=args.length>3?Integer.parseInt(args[3]):1, index=0;
        try(var folders=Files.list(root)) {
            for(var folder:folders.filter(Files::isDirectory).sorted().toList()) {
                if(index++%shards!=shard) continue;
                var units=new ArrayList<SourceUnit>();
                try(var files=Files.list(folder)) {
                    for(var file:files.filter(p->p.toString().endsWith(".ceylon")).sorted().toList())
                        units.add(new SourceUnit(file.toString(),"",Files.readString(file)));
                }
                var syntax=ScalarLowering.originalSyntax(units);
                var frontend=CeylonTypechecker.check(units);
                boolean semantic=folder.getFileName().toString().startsWith("semantic-");
                if(frontend.successful()==semantic) throw new AssertionError(folder+" frontend="+frontend.diagnostics());
                String boundary=!syntax.isEmpty()?"syntax":!frontend.successful()?"semantic":"typed";
                System.out.println(folder.getFileName()+" boundary="+boundary);
                for(int order=0;order<6;order++) {
                    if(order==1) Collections.reverse(units);
                    // Renaming source files and packages changes sorted traversal, unlike
                    // merely reversing argv. The source declarations retain their bodies.
                    var batch=new ArrayList<SourceUnit>();
                    String pkg=order<2?"":order%2==0?"alpha":"zeta";
                    for(int i=0;i<units.size();i++) {
                        var u=units.get(i);
                        String name=order<2?u.sourceName():folder.resolve(pkg+"/"+(order%2==0?i:units.size()-i)+".ceylon").toString();
                        String source=u.source();
                        if(order>=4 && source.endsWith(" shared void run(){}"))
                            source="shared void run(){} "+source.substring(0,source.length()-" shared void run(){}".length());
                        batch.add(new SourceUnit(name,pkg,source));
                    }
                    Path output=folder.resolve("api-"+order); boolean[] checked={false};
                    var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint(pkg,"run"),output),
                            app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");},
                            input->{checked[0]=true;return CeylonTypechecker.check(input);});
                    if(checked[0]==!syntax.isEmpty() || result.successful() || !result.artifacts().isEmpty() || Files.exists(output))
                        throw new AssertionError("barrier failed "+folder+" "+result.diagnostics());
                    var origin=semantic?Diagnostic.Origin.SEMANTIC:Diagnostic.Origin.UNSUPPORTED;
                    if(result.diagnostics().stream().noneMatch(d->d.origin()==origin&&d.line()>0&&d.column()>0))
                        throw new AssertionError("missing located diagnostic "+folder+result.diagnostics());
                    if (order<2 && folder.getFileName().toString().contains("generic-print-")) {
                        var bad=units.stream().filter(u->u.sourceName().endsWith("bad.ceylon")).findFirst().orElseThrow();
                        if (result.diagnostics().size()!=1 || result.diagnostics().stream().noneMatch(d->
                                d.origin()==Diagnostic.Origin.UNSUPPORTED && d.sourceName().equals(bad.sourceName())
                                && d.line()==1 && d.column()==bad.source().indexOf("print(x)")+1
                                && d.message().contains("stringification")))
                            throw new AssertionError("generic print diagnostic "+result.diagnostics());
                    }
                    count++;
                }
            }
        }
        if(count!=expected) throw new AssertionError("expected "+expected+" batches, got "+count);
        System.out.println("PASS "+count+" rejected API batches; no emission/publication");
    }
}
