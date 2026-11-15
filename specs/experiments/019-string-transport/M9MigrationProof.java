package org.eclipse.ceylon.fenix.jvm;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
/** M9's omitted String-only data-transport mapping; preserve all four layouts/two orders. */
public final class M9MigrationProof {
 static void require(boolean b,Object x){if(!b)throw new AssertionError(x);}
 public static void main(String[]args)throws Exception{
  Path root=Path.of(args[0]),replacements=Path.of(args[1]);int count=0;
  try(var folders=Files.list(root)){
   for(var folder:folders.filter(Files::isDirectory).sorted().toList()){
    var sources=new ArrayList<SourceUnit>();
    try(var files=Files.list(folder)){for(var file:files.filter(p->p.toString().endsWith(".ceylon")).sorted().toList())sources.add(new SourceUnit(file.toString(),"",Files.readString(file)));}
    var adjacent=new ArrayList<SourceUnit>();Path replacement=replacements.resolve(folder.getFileName().toString().replace("generic-interface-","generic-interface-optional-"));
    try(var files=Files.list(replacement)){for(var file:files.filter(p->p.toString().endsWith(".ceylon")).sorted().toList())adjacent.add(new SourceUnit(file.toString(),"",Files.readString(file)));}
    for(int order=0;order<2;order++){
     if(order==1){Collections.reverse(sources);Collections.reverse(adjacent);}
     require(CeylonTypechecker.check(sources).successful(),"success frontend "+folder);
     var frontend=CeylonTypechecker.check(adjacent);require(frontend.successful(),"replacement frontend "+frontend.diagnostics());
     var output=folder.resolve("api-"+order);var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("","run"),output));
     require(result.successful(),result.diagnostics());
     var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin/java").toString(),"-cp",output.resolve("classes").toString(),result.mainClass()).start();
     String text=new String(process.getInputStream().readAllBytes());require(process.waitFor()==0&&text.isEmpty()&&process.getErrorStream().readAllBytes().length==0,folder+text);
     System.out.println(folder.getFileName()+"-success order="+order+" entry-only PASS");count++;
    }
   }
  }
  require(count==8,"expected 8 positive layouts, got "+count);
  Files.writeString(root.resolve("api-summary.txt"),"PASS 8 original dormant String successes; 8 frontend-valid optional replacements\n");
 }
}
