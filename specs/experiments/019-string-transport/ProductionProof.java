package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.interop.*;

/** Production API proof and fail-fast whole-batch matrix. Never joins or edits checked trees. */
public final class ProductionProof {
    static void require(boolean condition, Object detail) { if (!condition) throw new AssertionError(detail); }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        var sources = List.of(new SourceUnit("app/run.ceylon", "app", Files.readString(root.resolve("candidate/app/run.ceylon"))));
        var previous=new HashMap<String,Object>();
        for(int i=0;i<2;i++) {
            TypecheckResult[] observed={null};
            var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),root.resolve("api-canonical-"+i)),
                    new JavaEmitter()::emit,stage->{},inputs->observed[0]=CeylonTypechecker.check(inputs));
            require(result.successful(),result.diagnostics());
            var checked=observed[0];require(checked.units().size()==1,"user units");
            for(var handle:checked.executableLanguageFunctions()) {
                String name=handle.declaration().getName();
                require(previous.put(name,handle.declaration())!=handle.declaration(),"fresh identity");
                require(checked.units().getFirst().compilationUnit().getUnit().getLanguageModuleDeclaration(name)==handle.declaration(),"package identity");
                checked.units().getFirst().compilationUnit().visit(new Visitor(){
                    @Override public void visit(Tree.BaseMemberExpression n){
                        if(n.getIdentifier().getText().equals(name.equals("or")?"either":name))require(n.getDeclaration()==handle.declaration(),"use identity");
                        super.visit(n);
                    }
                    @Override public void visit(Tree.ImportMemberOrType n){
                        if(n.getIdentifier().getText().equals(name))require(n.getDeclarationModel()==handle.declaration(),"import identity");
                        super.visit(n);
                    }
                });
                if(name.equals("not")) {
                    var m=handle.method();require(m.getAnnotationList().getAnonymousAnnotation()!=null&&m.getAnnotationList().getAnnotations().size()==3,"not intact metadata");
                    var negation=(Tree.NotOp)m.getSpecifierExpression().getExpression().getTerm();var call=(Tree.InvocationExpression)negation.getTerm();
                    require(((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration()==m.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getModel(),"not callback binding");
                    var arg=(Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst();
                    require(((Tree.BaseMemberExpression)arg.getExpression().getTerm()).getDeclaration()==m.getParameterLists().getLast().getParameters().getFirst().getParameterModel().getModel(),"not val binding");
                    require(call.getToken().getLine()==17,"not original line");continue;
                }
                var m=handle.method();require(m.getAnnotationList().getAnnotations().size()==3 && m.getAnnotationList().getAnonymousAnnotation()!=null,"intact metadata");
                var op=(Tree.BinaryOperatorExpression)m.getSpecifierExpression().getExpression().getTerm();
                require(op.getClass()==(name.equals("and")?Tree.AndOp.class:Tree.OrOp.class),"operator");
                int slot=0;
                for(var term:List.of(op.getLeftTerm(),op.getRightTerm())){
                    var call=(Tree.InvocationExpression)term;
                    var p=m.getParameterLists().getFirst().getParameters().get(slot++);
                    require(((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration()==p.getParameterModel().getModel(),"callback binding");
                    var arg=(Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst();
                    require(((Tree.BaseMemberExpression)arg.getExpression().getTerm()).getDeclaration()==m.getParameterLists().getLast().getParameters().getFirst().getParameterModel().getModel(),"same val binding");
                    require(call.getToken().getLine()==19,"source line");
                    require(((Tree.ValueParameterDeclaration)p).getTypedDeclaration().getAnnotationList().getAnonymousAnnotation()!=null,"intact parameter metadata");
                }
                System.out.println("IDENTITY "+name+" callbacks=2 source=19 AST=intact invocation="+i);
            }
            require(new TypecheckResult(checked.units(),checked.diagnostics(),true).executableLanguageFunctions().isEmpty(),"no public trust");
        }
        var publicResult=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),root.resolve("api-public")));
        require(publicResult.successful(),publicResult.diagnostics());
        var prepared=CeylonTypechecker.checkPrepared(sources,PreparedJavaDependencies.prepare(JavaDependencyInputs.empty(),sources));
        require(prepared.successful() && prepared.executableLanguageFunctions().size()==3,"prepared route");
        for(var h:prepared.executableLanguageFunctions())require(h.declaration()==prepared.units().getFirst().compilationUnit().getUnit().getLanguageModuleDeclaration(h.declaration().getName()),"prepared identity");
        for(var d:VerifiedLanguageFunction.DESCRIPTORS){
            var batch=List.of(new SourceUnit(d.source(),"app","shared void run(){print(true);}"));
            var output=root.resolve("forged-"+d.name());
            var r=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint("app","run"),output));
            require(r.successful(),r.diagnostics());require(Files.readString(output.resolve("source-map.tsv")).contains("user:"+d.source()),"forged origin");
        }
        for(String op:List.of("and","or")) {
            String source="class Sample(){}Boolean yes(Sample s)=>true;shared Boolean "+op+"<in T>(Boolean(T) p,Boolean(T) q)(T x)=>false;";
            String path=VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d->d.name().equals(op)).findFirst().orElseThrow().source();
            var batch=List.of(new SourceUnit(path,"user",source),new SourceUnit("run.ceylon","app",
                    "import user {local="+op+"} import ceylon.language {original="+op+"} class X(){}Boolean p(X x)=>true;shared void run(){print(local(p,p)(X()));print(original(p,p)(X()));}"));
            var output=root.resolve("mixed-forged-"+op);
            var r=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint("app","run"),output));
            require(r.successful(),r.diagnostics());
            String map=Files.readString(output.resolve("source-map.tsv"));require(map.contains("user:"+path) && map.contains("\t"+path+"\t19\t"),map);
        }
        for(String op:List.of("and","or")) {
            var batch=List.of(new SourceUnit("java-actual.ceylon","app","import demo {Fail} Boolean p(Fail x)=>true;void unused(){"+op+"<Fail>(p,p);}shared void run(){}"));
            var deps=new JavaDependencyInputs(List.of(root.resolve("throw-helper/classes")));
            var frontend=CeylonTypechecker.checkPrepared(batch,PreparedJavaDependencies.prepare(deps,batch));
            require(!frontend.successful() && frontend.diagnostics().stream().anyMatch(d->d.message().contains("Unsupported Java owner use")),frontend.diagnostics());
            var output=root.resolve("java-actual-"+op);
            var r=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint("app","run"),output,deps),
                    app->{throw new AssertionError("Java actual emitted");},stage->{throw new AssertionError("Java actual published");});
            require(!r.successful() && r.artifacts().isEmpty() && !Files.exists(output),r.diagnostics());
            require(r.diagnostics().stream().anyMatch(d->d.sourceName().equals("java-actual.ceylon") && d.line()>0 && d.column()>0),r.diagnostics());
        }
        var existing=root.resolve("api-canonical-0");
        var preserved=new TreeMap<String,byte[]>();
        try(var files=Files.walk(existing)){for(var file:files.filter(Files::isRegularFile).toList())preserved.put(file.toString(),Files.readAllBytes(file));}
        var invalid=List.of(new SourceUnit("bad.ceylon","app","Boolean p(Integer x)=>true;shared void run(){and<Integer>(p,p);}"));
        try {
            CeylonJvmCompiler.compile(invalid,new JvmCompileOptions(new EntryPoint("app","run"),existing),
                    app->{throw new AssertionError("emitter on invalid replacement");},stage->{throw new AssertionError("publication");});
            throw new AssertionError("existing output accepted");
        } catch(FileAlreadyExistsException expected) { /* Output validation precedes source admission. */ }
        for(var item:preserved.entrySet())require(Arrays.equals(item.getValue(),Files.readAllBytes(Path.of(item.getKey()))),"preserved output");
        for (String pkg : List.of("ceylon.language","ceylon.language.forged")) {
            try {
                CeylonJvmCompiler.compile(List.of(new SourceUnit("not.ceylon",pkg,"shared void run(){}")),
                        new JvmCompileOptions(new EntryPoint("app","run"),root.resolve("reserved-api")));
                throw new AssertionError("reserved package accepted");
            } catch (IllegalArgumentException e) { require(e.getMessage().contains("Reserved bootstrap package"),e); }
        }
        int count=0;
        for(var row:Files.readAllLines(root.resolve("negative-cases.tsv"))) {
            String[] fields=row.split("\t");String id=fields[0];boolean semantic=fields[1].equals("semantic");
            String bad=Files.readString(root.resolve("negatives/"+id+".ceylon"));
            for(int layout=0;layout<6;layout++) {
                String pkg=layout%2==0?"alpha":"zeta";
                String badName=(layout%2==0?"a":"z")+"-bad.ceylon";
                String good="class Good(){}Boolean ok(Good g)=>true;shared void run(){print(not<Good>(ok)(Good()));}";
                int entry=bad.indexOf("shared void run()"); // All bad uses stay in supplied unused declarations.
                require(entry<0,"negative fixture must not define entry");
                var batch=new ArrayList<>(List.of(new SourceUnit(badName,pkg,bad),
                        new SourceUnit((layout%2==0?"z":"a")+"-entry.ceylon",pkg,good)));
                if(layout>=2) Collections.reverse(batch);
                if(layout>=4) {
                    var last=batch.getLast();String text=last.source();
                    text=text.startsWith("import ")?text+" shared Integer anchor()=>1;":"shared Integer anchor()=>1; "+text;
                    batch.set(batch.size()-1,new SourceUnit(last.sourceName(),pkg,text));
                }
                var syntax=ScalarLowering.originalSyntax(batch);
                TypecheckResult[] observed={null};
                if(!syntax.isEmpty() && layout==0) {
                    var frontend=CeylonTypechecker.check(batch);
                    require(frontend.successful()!=semantic,id+" frontend "+frontend.diagnostics());
                }
                Path out=root.resolve("rejected-api-"+id+"-"+layout);
                var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint(pkg,"run"),out),
                        app->{throw new AssertionError("emission: "+id);},stage->{throw new AssertionError("publication: "+id);},
                        inputs->observed[0]=CeylonTypechecker.check(inputs));
                if(syntax.isEmpty()) require(observed[0]!=null && observed[0].successful()!=semantic,id+" actual frontend "+(observed[0]==null?"missing":observed[0].diagnostics()));
                else require(observed[0]==null,"syntax must precede checker");
                require(!result.successful() && result.artifacts().isEmpty() && !Files.exists(out),id+result.diagnostics());
                require(result.diagnostics().stream().noneMatch(d->d.message().contains("Entry function not found")),result.diagnostics());
                var origin=semantic && syntax.isEmpty()?org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.SEMANTIC
                        : org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED;
                require(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(badName) && d.line()>0 && d.column()>0 && d.origin()==origin),id+result.diagnostics());
                if(syntax.isEmpty() && semantic) require(result.diagnostics().containsAll(observed[0].diagnostics()),"preserved frontend diagnostics "+id);
                System.out.println("REJECT "+id+" layout="+layout+" "+result.diagnostics());count++;
            }
        }
        Files.writeString(root.resolve("api-summary.txt"),"PASS "+count+" rejected API batches; identity and original annotated AST verified\n");
        System.out.println("PASS "+count+" rejected API batches; no emission/publication");
    }
}
