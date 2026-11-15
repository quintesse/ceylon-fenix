package org.eclipse.ceylon.fenix.jvm;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.interop.*;
/** Same former negative, adjacent typed rejection, explicit layout/entry and fail-fast proof. */
public final class MigrationProof {
 static void require(boolean b,Object x){if(!b)throw new AssertionError(x);}
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]);String kind=args[1];int layouts=kind.equals("m13")?2:6;
  String good=kind.equals("m17")||kind.equals("m18")?"class Good(){}Boolean ok(Good g)=>true;shared void run(){print(not<Good>(ok)(Good()));}":"shared void run(){}";
  int positives=0,rejections=0,ordinary=0,preparedCount=0;
  for(String row:Files.readAllLines(root.resolve("cases.tsv"))){
   var fields=row.split("\t",-1);String id=fields[0];
   for(int layout=0;layout<layouts;layout++)for(int polarity=0;polarity<2;polarity++){
    boolean success=polarity==0;String source=fields[polarity+1];
    boolean pair=kind.equals("m17")||kind.equals("m18");
    String pkg=kind.equals("m13")||kind.equals("m16")?"":layout%2==0?"alpha":"zeta";
    var units=new ArrayList<SourceUnit>();
    Path folder=root.resolve(id+(success?"-success":"-replacement")+"/layout-"+layout);
    Files.createDirectories(folder);
    if(pair){
     String firstName=(layout%2==0?"a":"z")+"-bad.ceylon",secondName=(layout%2==0?"z":"a")+"-entry.ceylon";
     String first=source;
     // Historical layouts 4/5 anchor the last (bad) unit after reversal. Keep imports first.
     if(layout>=4)first=first.startsWith("import ")?first+" shared Integer anchor()=>1;":"shared Integer anchor()=>1; "+first;
     units.add(new SourceUnit(folder.resolve(pkg+"/"+firstName).toString(),pkg,first));
     units.add(new SourceUnit(folder.resolve(pkg+"/"+secondName).toString(),pkg,good));
     if(layout>=2)Collections.reverse(units);
     Path cli=folder.getParent().resolve("cli-original/app");Files.createDirectories(cli);
     Files.writeString(cli.resolve("a.ceylon"),source);Files.writeString(cli.resolve("z.ceylon"),good);
     Files.writeString(cli.getParent().resolve("entry.txt"),"app::run");
    }else if(kind.equals("m13")){
     units.add(new SourceUnit(folder.resolve("bad.ceylon").toString(),"",source+" "+good));
    }else{
     // M16 order 1 reverses the input list persistently for every subsequent layout.
     var original=new ArrayList<>(List.of(new SourceUnit("bad.ceylon","",source+" "+good),new SourceUnit("good.ceylon","","shared Integer valid()=>1;")));
     if(layout>=1)Collections.reverse(original);
     String base=layout%2==0?"alpha":"zeta";
     for(int i=0;i<original.size();i++){
      var u=original.get(i);String unitPackage=layout<2?"":i==0?base:base.equals("alpha")?"zeta":"alpha";
      String name=layout<2?u.sourceName():(layout%2==0?i:original.size()-i)+".ceylon";
      String text=u.source();int entry=text.lastIndexOf("shared void run(");
      if(layout>=4&&entry>0)text=text.substring(entry)+" "+text.substring(0,entry);
      Path path=folder.resolve(unitPackage).resolve(name);Files.createDirectories(path.getParent());Files.writeString(path,text);
      if(layout==0&&u.sourceName().equals("good.ceylon"))continue;
      units.add(new SourceUnit(path.toString(),unitPackage,text));
      if(entry>=0)pkg=unitPackage;
     }
    }
    for(var u:units){Path path=Path.of(u.sourceName());Files.createDirectories(path.getParent());Files.writeString(path,u.source());}
    boolean needsJava=kind.equals("m17")&&!success;
    var deps=new JavaDependencyInputs(needsJava?List.of(root.resolve("dependency/classes")):List.of());
    var prepared=PreparedJavaDependencies.prepare(deps,units);
    var frontend=CeylonTypechecker.checkPrepared(units,prepared);require(frontend.successful(),id+" frontend "+frontend.diagnostics());
    var out=folder.resolveSibling("api-"+layout);var options=new JvmCompileOptions(new EntryPoint(pkg,"run"),out,deps);
    int[] checkerCalls={0};
    var result=CeylonJvmCompiler.compile(units,options,
      app->{require(success,"emission "+id);return new JavaEmitter().emit(app);},
      stage->{require(success,"publication "+id);},
      input->{checkerCalls[0]++;return CeylonTypechecker.check(input);});
    require(checkerCalls[0]==(needsJava?0:1),id+" checker calls="+checkerCalls[0]);
    if(needsJava)preparedCount++;else ordinary++;
    require(result.successful()==success,id+result.diagnostics());
    Files.writeString(folder.resolve("entry.txt"),pkg.isEmpty()?"run":pkg+"::run");
    if(success){
     String map=Files.readString(out.resolve("source-map.tsv"));String op=kind.equals("m17")?"not":kind.equals("m18")?id.split("-")[0]:"";
     if(!op.isEmpty())require(map.contains("/"+op+".ceylon\t"+(op.equals("not")?17:19)+"\t"),map);
     var p=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin/java").toString(),"-cp",out.resolve("classes").toString(),result.mainClass()).start();
     String text=new String(p.getInputStream().readAllBytes()).replace("\r\n","\n");require(p.waitFor()==0&&p.getErrorStream().readAllBytes().length==0&&text.equals(pair?"false\n":""),id+text);positives++;
    }else{
     require(result.artifacts().isEmpty()&&!Files.exists(out),id);
     require(result.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.line()>0&&d.column()>0),result.diagnostics());
     String expected=kind.equals("m17")?"nullable storage or exists narrowing":"Generic arguments require";
     require(result.diagnostics().stream().anyMatch(d->d.message().contains(expected)),id+result.diagnostics());rejections++;
    }
    System.out.println(id+" "+(success?"success":"replacement")+" layout="+layout+" "+result.diagnostics());
   }
  }
  require(ordinary==(kind.equals("m13")?4:kind.equals("m17")?12:kind.equals("m18")?48:24)&&preparedCount==(kind.equals("m17")?12:0),"route totals "+ordinary+"/"+preparedCount);
  Files.writeString(root.resolve("api-summary.txt"),"PASS positives="+positives+" replacements="+rejections+" ordinary="+ordinary+" prepared="+preparedCount+"\n");
 }
}
