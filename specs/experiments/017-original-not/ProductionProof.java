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
        VerifiedLanguageFunction[] previous = {null};
        for (int i=0;i<2;i++) {
            TypecheckResult[] observed = {null};
            Path out = root.resolve("api-canonical-"+i);
            var result = CeylonJvmCompiler.compile(sources, new JvmCompileOptions(new EntryPoint("app","run"),out),
                    new JavaEmitter()::emit, stage -> {}, inputs -> observed[0] = CeylonTypechecker.check(inputs));
            require(result.successful(),result.diagnostics());
            var checked = observed[0]; var library = checked.executableLanguageFunction();
            require(checked.units().size()==1 && library!=null,"user inventory/origin");
            require(previous[0]==null || previous[0].declaration()!=library.declaration(),"fresh identity");
            previous[0]=library;
            require(library.declaration()==checked.units().getFirst().compilationUnit().getUnit().getLanguageModuleDeclaration("not"),"package identity");
            int[] uses = {0};
            checked.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.BaseMemberExpression n) {
                    if (n.getIdentifier().getText().equals("not")) {
                        require(n.getDeclaration()==library.declaration(),"call identity");uses[0]++;
                    }
                    super.visit(n);
                }
            });
            require(uses[0]==1,"call count");
            var method=library.method();
            require(method.getAnnotationList().getAnonymousAnnotation()!=null && method.getAnnotationList().getAnnotations().size()==3,"intact method metadata");
            var negation=(Tree.NotOp)method.getSpecifierExpression().getExpression().getTerm();
            var call=(Tree.InvocationExpression)negation.getTerm();
            require(((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration()==method.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getModel(),"callback binding");
            var arg=(Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst();
            require(((Tree.BaseMemberExpression)arg.getExpression().getTerm()).getDeclaration()==method.getParameterLists().getLast().getParameters().getFirst().getParameterModel().getModel(),"argument binding");
            require(call.getToken().getLine()==17,"original call line");
            require(((Tree.ValueParameterDeclaration)method.getParameterLists().getFirst().getParameters().getFirst()).getTypedDeclaration().getAnnotationList().getAnonymousAnnotation()!=null,"intact parameter doc");
            require(new TypecheckResult(checked.units(),checked.diagnostics(),true,checked.javaBindings()).executableLanguageFunction()==null,"public result cannot grant trust");
            System.out.println("IDENTITY raw-sha256="+VerifiedLanguageFunction.SHA256+" user-units=1 checked-source="+library.unit().sourceName()+" call=17 annotations=intact invocation="+i);
        }
        var deps=new JavaDependencyInputs(List.of(root.resolve("throw-helper/classes")));
        var checked=CeylonTypechecker.checkPrepared(sources,PreparedJavaDependencies.prepare(deps,sources));
        require(checked.successful() && checked.executableLanguageFunction()!=null,"prepared checker route");
        require(checked.executableLanguageFunction().declaration()==checked.units().getFirst().compilationUnit().getUnit().getLanguageModuleDeclaration("not"),"prepared package identity");
        for (String pkg : List.of("ceylon.language","ceylon.language.forged")) {
            try {
                CeylonJvmCompiler.compile(List.of(new SourceUnit("not.ceylon",pkg,"shared void run(){}")),
                        new JvmCompileOptions(new EntryPoint("app","run"),root.resolve("reserved-api")));
                throw new AssertionError("reserved package accepted");
            } catch (IllegalArgumentException e) { require(e.getMessage().contains("Reserved bootstrap package"),e); }
        }
        String prefix="class Sample(){}Boolean yes(Sample s)=>true;";
        // A forged display path remains a user origin even in an application that also selects the library.
        var forged=List.of(new SourceUnit(VerifiedLanguageFunction.SOURCE,"user",
                "shared Boolean not<in Value>(Boolean(Value) p)(Value val)=>p(val);"),
                new SourceUnit("run.ceylon","app","import user {userNot=not} "+prefix+
                        "shared void run(){print(userNot<Sample>(yes)(Sample()));print(not<Sample>(yes)(Sample()));}"));
        var forgedResult=CeylonJvmCompiler.compile(forged,new JvmCompileOptions(new EntryPoint("app","run"),root.resolve("api-forged")));
        require(forgedResult.successful(),forgedResult.diagnostics());
        var map=Files.readString(root.resolve("api-forged/source-map.tsv"));
        require(map.contains("user:"+VerifiedLanguageFunction.SOURCE) && map.contains("\t"+VerifiedLanguageFunction.SOURCE+"\t17\t13"),map);
        int migratedCount=0;
        for(var row:Files.readAllLines(root.resolve("migrated-cases.tsv"))) {
            String[] fields=row.split("\t",2);String id=fields[0];String body=fields[1];
            for(int layout=0;layout<6;layout++) {
                String pkg=layout%2==0?"alpha":"zeta";
                var batch=new ArrayList<>(List.of(new SourceUnit((layout%2==0?"a":"z")+"-bad.ceylon",pkg,body),
                        new SourceUnit((layout%2==0?"z":"a")+"-entry.ceylon",pkg,"class Good(){}Boolean ok(Good g)=>true;shared void run(){print(not<Good>(ok)(Good()));}")));
                if(layout>=2)Collections.reverse(batch);
                if(layout>=4)batch.set(batch.size()-1,new SourceUnit(batch.getLast().sourceName(),pkg,"shared Integer anchor()=>1; "+batch.getLast().source()));
                var output=root.resolve("migrated-api-"+id+"-"+layout);
                String selected="org/eclipse/ceylon/fenix/bootstrap/ceylon/language/"+id.split("-")[0]+".ceylon";
                var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint(pkg,"run"),output),app->{
                    require(app.functions().stream().filter(f->f.location().source().equals(selected)).count()==1,"selected original factory "+id);
                    return new JavaEmitter().emit(app);
                },stage->{});
                require(result.successful(),id+result.diagnostics());
                String migratedMap=Files.readString(output.resolve("source-map.tsv"));
                require(migratedMap.contains("/"+id.split("-")[0]+".ceylon\t19\t"),migratedMap);
                var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),"-cp",output.resolve("classes").toString(),result.mainClass()).start();
                String stdout=new String(process.getInputStream().readAllBytes()).replace("\r\n","\n");
                require(process.waitFor()==0 && stdout.equals("false\n") && process.getErrorStream().readAllBytes().length==0,id+stdout);
                System.out.println("MIGRATED "+id+" layout="+layout);migratedCount++;
            }
        }
        Files.writeString(root.resolve("migrated-api-summary.txt"),"PASS "+migratedCount+" migrated API batches\n");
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
                if(layout>=4) batch.set(batch.size()-1,new SourceUnit(batch.getLast().sourceName(),pkg,"shared Integer anchor()=>1; "+batch.getLast().source()));
                var syntax=ScalarLowering.originalSyntax(batch);
                var frontend=CeylonTypechecker.check(batch);
                require(frontend.successful()!=semantic,id+" frontend "+frontend.diagnostics());
                Path out=root.resolve("rejected-api-"+id+"-"+layout);
                var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint(pkg,"run"),out),
                        app->{throw new AssertionError("emission: "+id);},stage->{throw new AssertionError("publication: "+id);});
                require(!result.successful() && result.artifacts().isEmpty() && !Files.exists(out),id+result.diagnostics());
                require(result.diagnostics().stream().noneMatch(d->d.message().contains("Entry function not found")),result.diagnostics());
                var origin=semantic && syntax.isEmpty()?org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.SEMANTIC
                        : org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED;
                require(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(badName) && d.line()>0 && d.column()>0 && d.origin()==origin),id+result.diagnostics());
                if(syntax.isEmpty() && semantic) require(result.diagnostics().containsAll(frontend.diagnostics()),"preserved frontend diagnostics "+id);
                System.out.println("REJECT "+id+" layout="+layout+" "+result.diagnostics());count++;
            }
        }
        Files.writeString(root.resolve("api-summary.txt"),"PASS "+count+" rejected API batches; identity and original annotated AST verified\n");
        System.out.println("PASS "+count+" rejected API batches; no emission/publication");
    }
}
