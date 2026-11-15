package org.eclipse.ceylon.fenix.jvm;
import java.nio.file.*;import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.interop.*;
/** Physical null provenance under both explicit dependency forms, before erased crossings. */
public final class TextProof {
 static void require(boolean b,Object x){if(!b)throw new AssertionError(x);}
 static String prefix="import demo {Text} T carry<T>(T x)=>x;class Box<T>(shared T item){}class Sink<T>(){shared void put(T x){}}T apply<T>(T(T) f,T x)=>f(x);T() hold<T>(T x)=>()=>x;Boolean p(String x)=>true;";
 public static void main(String[]args)throws Exception{
  Path root=Path.of(args[0]);int count=0;
  for(Path dep:List.of(root.resolve("throw-helper/classes"),root.resolve("text-dependency.jar"))){
   var deps=new JavaDependencyInputs(List.of(dep));String form=dep.getFileName().toString();
   var canonical=List.of(new SourceUnit("app/run.ceylon","app",Files.readString(root.resolve("candidate/app/run.ceylon"))));
   var canonicalResult=CeylonJvmCompiler.compile(canonical,new JvmCompileOptions(new EntryPoint("app","run"),root.resolve("api-prepared-"+form),deps));require(canonicalResult.successful(),canonicalResult.diagnostics());
   int id=0;
   for(String body:List.of("carry<String>(Text.read(false));","value raw=Text.read(false);carry<String>(raw);",
    "value raw=if(true) then Text.read(false) else \"present\";carry<String>(raw);",
    "Box<String>(Text.read(false));","Box(Text.read(false));","Sink<String>().put(Text.read(false));",
    "apply<String>((String x)=>x,Text.read(false));","hold<String>(Text.read(false));",
    "value raw=Text.read(false);value callback=()=>Box<String>(raw);",
    "not<String>(p)(Text.read(false));")){
    for(boolean untaken:List.of(false,true)){
     String text=prefix+"void unused(){"+(untaken?"if(false){":"")+body+(untaken?"}":"")+"}shared void run(){}";
     var units=List.of(new SourceUnit("null-"+id+".ceylon","app",text));
     var frontend=CeylonTypechecker.checkPrepared(units,PreparedJavaDependencies.prepare(deps,units));require(frontend.successful(),frontend.diagnostics());
     Path out=root.resolve("text-rejected-"+form+"-"+id++);
     var r=CeylonJvmCompiler.compile(units,new JvmCompileOptions(new EntryPoint("app","run"),out,deps),
      app->{throw new AssertionError("null emitted");},stage->{throw new AssertionError("null published");});
     require(!r.successful()&&r.artifacts().isEmpty()&&!Files.exists(out),r.diagnostics());
     require(r.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.line()>0&&d.column()>0&&(d.message().contains("nullable storage or exists narrowing")||d.message().contains("Unchecked nullable capture"))),r.diagnostics());count++;
    }
   }
   var source=new SourceUnit("snapshot.ceylon","app",prefix+"""
shared void run(){variable String? raw=Text.read(true);
 if(exists saved=raw){value a=hold<String>(saved);value b=Box(saved);raw=null;print(a());print(b.item);}
 if(exists absent=Text.read(false)){print(carry<String>(absent));}else{print("absent");}
 if(exists empty=Text.echo("")){print(Box(empty).item);}print(Text.calls());}
""");
   var out=root.resolve("snapshot-"+form);var r=CeylonJvmCompiler.compile(List.of(source),new JvmCompileOptions(new EntryPoint("app","run"),out,deps));require(r.successful(),r.diagnostics());
   var p=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin/java").toString(),"-cp",out.resolve("classes")+java.io.File.pathSeparator+dep,r.mainClass()).start();
   String text=new String(p.getInputStream().readAllBytes()).replace("\r\n","\n");require(p.waitFor()==0&&p.getErrorStream().readAllBytes().length==0&&text.equals("read\nvalue\nvalue\nread\nabsent\n\n2\n"),text);
   System.out.println("PASS narrowed snapshots "+form);
  }
  Files.writeString(root.resolve("text-summary.txt"),"PASS "+count+" frontend-valid physical-null API rejections; directory/JAR snapshots executed\n");
 }
}
