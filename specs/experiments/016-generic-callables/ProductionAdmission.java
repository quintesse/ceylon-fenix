package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/** M16 whole-batch negatives must stop before Java emission and publication. */
public final class ProductionAdmission {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); int expected=Integer.parseInt(args[1]); int count=0;
        int shard=args.length>2?Integer.parseInt(args[2]):0, shards=args.length>3?Integer.parseInt(args[3]):1, index=0;
        if(shard==0) validControls(root.resolveSibling("valid-permutations"));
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
                boolean semantic=folder.getFileName().toString().startsWith("semantic-")
                        || folder.getFileName().toString().startsWith("frontend-");
                if(frontend.successful()==semantic) throw new AssertionError(folder+" frontend="+frontend.diagnostics());
                String boundary=!syntax.isEmpty()?"syntax":!frontend.successful()?"semantic":"typed";
                System.out.println(folder.getFileName()+" boundary="+boundary);
                Set<String> intended=new HashSet<>();
                for(int order=0;order<6;order++) {
                    if(order==1) Collections.reverse(units);
                    // Renaming source files and packages changes sorted traversal, unlike
                    // merely reversing argv. The source declarations retain their bodies.
                    var batch=layout(units,folder,order,true);
                    String pkg=entryPackage(batch);
                    if(order>=2) Files.writeString(folder.resolve("permutation-"+order).resolve("entry.txt"),pkg.isEmpty()?"run":pkg+"::run");
                    Path output=folder.resolve("api-"+order); boolean[] checked={false};
                    var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint(pkg,"run"),output),
                            app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");},
                            input->{checked[0]=true;return CeylonTypechecker.check(input);});
                    if(checked[0]==!syntax.isEmpty() || result.successful() || !result.artifacts().isEmpty() || Files.exists(output))
                        throw new AssertionError("barrier failed "+folder+" "+result.diagnostics());
                    if(result.diagnostics().stream().anyMatch(d->d.message().contains("Entry function not found")))
                        throw new AssertionError("wrong entry "+folder+result.diagnostics());
                    var origin=semantic && syntax.isEmpty()?Diagnostic.Origin.SEMANTIC:Diagnostic.Origin.UNSUPPORTED;
                    if(result.diagnostics().stream().noneMatch(d->d.origin()==origin&&d.line()>0&&d.column()>0))
                        throw new AssertionError("missing located diagnostic "+folder+result.diagnostics());
                    var located=result.diagnostics().stream().filter(d->d.origin()==origin&&d.line()>0&&d.column()>0).toList();
                    if(order==0) located.forEach(d->intended.add(d.message()));
                    if(located.stream().noneMatch(d->intended.contains(d.message())))
                        throw new AssertionError("intended diagnostic missing "+folder+result.diagnostics());
                    if(order>=2) Files.writeString(folder.resolve("permutation-"+order).resolve("diagnostics.txt"),
                            String.join("\n",located.stream().map(Diagnostic::message).toList()));
                    if (order==0 && semantic && syntax.isEmpty() && !result.diagnostics().containsAll(frontend.diagnostics().stream()
                            .filter(d->d.severity()==Diagnostic.Severity.ERROR).toList()))
                        throw new AssertionError("frontend diagnostic changed "+folder+result.diagnostics());
                    if (order==0 && folder.getFileName().toString().equals("mutable-read")) {
                        var bad=units.getFirst();
                        if(result.diagnostics().stream().noneMatch(d->d.sourceName().equals(bad.sourceName())
                                && d.line()==1 && d.column()==bad.source().indexOf("()=>n")+5
                                && d.message().contains("Mutable lexical capture")))
                            throw new AssertionError("capture location changed "+result.diagnostics());
                    }
                    count++;
                }
            }
        }
        if(count!=expected) throw new AssertionError("expected "+expected+" batches, got "+count);
        System.out.println("PASS "+count+" rejected API batches; no emission/publication");
    }
    private static String entryPackage(List<SourceUnit> units) { return entryUnit(units).packageName(); }
    private static SourceUnit entryUnit(List<SourceUnit> units) {
        var entries=units.stream().filter(u->java.util.regex.Pattern.compile("\\bshared\\s+void\\s+run\\s*\\(").matcher(u.source()).find()).toList();
        if(entries.size()!=1) throw new AssertionError("expected one fixture entry: "+entries);
        return entries.getFirst();
    }
    private static List<SourceUnit> layout(List<SourceUnit> units,Path folder,int order,boolean negative) throws Exception {
        var batch=new ArrayList<SourceUnit>();
        String pkg=order<2?"":order%2==0?"alpha":"zeta";
        for(int i=0;i<units.size();i++) {
            var u=units.get(i);
            if(negative && order==0 && u.sourceName().endsWith("good.ceylon")) continue;
            String unitPackage=order<2?"":i==0?pkg:pkg.equals("alpha")?"zeta":"alpha";
            Path renamed=folder.resolve("permutation-"+order).resolve(unitPackage)
                    .resolve((order%2==0?i:units.size()-i)+".ceylon");
            String name=order<2?u.sourceName():renamed.toString();
            String source=u.source();
            int entry=source.lastIndexOf("shared void run(");
            if(order>=4 && entry>0)
                source=source.substring(entry)+" "+source.substring(0,entry);
            if(order>=2){Files.createDirectories(renamed.getParent());Files.writeString(renamed,source);}
            batch.add(new SourceUnit(name,unitPackage,source));
        }
        return batch;
    }
    private static void validControls(Path folder) throws Exception {
        Files.createDirectories(folder);
        var units=new ArrayList<>(List.of(new SourceUnit(folder.resolve("bad.ceylon").toString(),"","shared Integer anchor()=>1; shared void run(){print(true);}"),
                new SourceUnit(folder.resolve("good.ceylon").toString(),"","shared Integer valid()=>1;")));
        for(int order=0;order<6;order++) {
            if(order==1) Collections.reverse(units);
            var batch=layout(units,folder,order,false);
            String pkg=entryPackage(batch);
            Path output=folder.resolve("api-"+order);
            var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint(pkg,"run"),output));
            if(!result.successful()) throw new AssertionError("valid entry control "+order+result.diagnostics());
            var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),"-cp",
                    output.resolve("classes").toString(),result.mainClass()).redirectErrorStream(true).start();
            String text=new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n");
            if(process.waitFor()!=0 || !text.equals("true\n")) throw new AssertionError("valid launch "+text);
            if(order>=2) Files.writeString(folder.resolve("permutation-"+order).resolve("entry.txt"),pkg+"::run");
            System.out.println("PASS valid layout "+order+" entry="+pkg+"::run entry-unit="+entryUnit(batch).sourceName()+" entry-index="+batch.indexOf(entryUnit(batch)));
        }
    }

}
