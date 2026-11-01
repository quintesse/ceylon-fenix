package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Planning-only: measure each boundary independently; baseline must reject. */
public class ChainProbe {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]);
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root)) {
            for(var p:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()) {
                var rel=root.relativize(p);
                sources.add(new SourceUnit(rel.toString(), rel.getParent()==null?"":rel.getParent().toString().replace('\\','.'),Files.readString(p)));
            }
        }
        if(args[1].equals("reverse")) Collections.reverse(sources);
        for(var s:sources) if(!CeylonParserFacade.parse(s.sourceName(),s.source()).successful())
            throw new AssertionError("Invalid parser fixture: "+s.sourceName());
        System.out.println("PARSE=true");
        var gate=ScalarLowering.originalSyntax(sources);
        System.out.println("SYNTAX_GATE="+gate.isEmpty()); gate.forEach(System.out::println);
        var checked=CeylonTypechecker.check(sources);
        System.out.println("SEMANTIC="+checked.successful()+" completed="+checked.analysisCompleted());
        checked.diagnostics().forEach(System.out::println);
        if(checked.successful()) {
            var types=new HashMap<String,TypeDeclaration>();
            for(var u:checked.units()) u.compilationUnit().visit(new Visitor(){
                @Override public void visit(Tree.Declaration n) {
                    var d=n.getDeclarationModel();
                    if(d instanceof TypeDeclaration t) types.put(d.getQualifiedNameString(),t);
                    if(d.isActual()) System.out.println("ACTUAL "+d.getQualifiedNameString()+" ROOT="+d.getRefinedDeclaration().getQualifiedNameString());
                    super.visit(n);
                }
            }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
            if(types.containsKey("api::Root")) {
                var base=types.get("api::Root"); var mid=types.get("api::Child"); var leaf=types.get("api::Leaf");
                for(var name:List.of("caption","empty","weight")) {
                    var rootMember=base.getMember(name,null,false);
                    if(mid.getMember(name,null,false).getRefinedDeclaration()!=rootMember)
                        throw new AssertionError("Middle root identity "+name);
                }
                if(leaf.getMember("caption",null,false).getRefinedDeclaration()!=base.getMember("caption",null,false)
                    ||leaf.getMember("weight",null,false)!=mid.getMember("weight",null,false)
                    ||types.get("impl::Special").getMember("caption",null,false).getRefinedDeclaration()!=base.getMember("caption",null,false)
                    ||types.get("other::Root").getMember("caption",null,false)==base.getMember("caption",null,false))
                    throw new AssertionError("Transitive/unrelated identity");
                System.out.println("IDENTITY_ASSERTIONS=true");
            }
        }
        Path output=root.resolve("rejected-"+args[1]);
        var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(
            new EntryPoint(sources.stream().anyMatch(s->s.packageName().equals("app"))?"app":"","run"),output),
            app->{throw new AssertionError("Reached emitter");}, stage->{throw new AssertionError("Reached publication");});
        result.diagnostics().forEach(System.out::println);
        if(result.successful()||!result.artifacts().isEmpty()||Files.exists(output)) throw new AssertionError("Baseline admitted fixture");
        if(result.diagnostics().stream().noneMatch(d->d.line()>0&&d.column()>0)) throw new AssertionError("Unlocated rejection");
        System.out.println("BACKEND=false hooks=unreached artifacts=0");
    }
}
