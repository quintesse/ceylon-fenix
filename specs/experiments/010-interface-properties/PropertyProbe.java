package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Investigation only. Real frontend identities and fail-fast backend rejection hooks. */
public class PropertyProbe {
    static final IdentityHashMap<Declaration,Integer> ids=new IdentityHashMap<>();
    static String id(Declaration d) {
        return d==null?"null":d.getQualifiedNameString()+"#"+ids.computeIfAbsent(d,k->ids.size());
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); boolean ok=Boolean.parseBoolean(args[1]);
        var origin=Diagnostic.Origin.valueOf(args[2]);
        var dependencies=new JavaDependencyInputs(args.length>4?List.of(Path.of(args[4])):List.of());
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root)) {
            for(var path:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()) {
                Path rel=root.relativize(path);
                String pkg=rel.getParent()==null?"":rel.getParent().toString().replace('\\','.').replace('/','.');
                sources.add(new SourceUnit(rel.toString(),pkg,Files.readString(path)));
            }
        }
        if(args[3].equals("reverse"))Collections.reverse(sources);
        var checked=CeylonTypechecker.check(sources,dependencies);
        System.out.println("CHECK="+checked.successful()+" completed="+checked.analysisCompleted());
        checked.diagnostics().forEach(System.out::println);
        if(checked.successful()!=ok)throw new AssertionError("Unexpected frontend result");
        if(!ok && checked.diagnostics().stream().noneMatch(d->d.origin()==Diagnostic.Origin.SEMANTIC))
            throw new AssertionError("Expected semantic error");
        if(ok)for(var unit:checked.units())unit.compilationUnit().visit(new Visitor(){
            @Override public void visit(Tree.Declaration n) {
                var d=n.getDeclarationModel();
                System.out.println("DECL "+n.getNodeType()+" "+id(d)+" owner="+d.getContainer()
                    +" formal="+d.isFormal()+" default="+d.isDefault()+" actual="+d.isActual()+" refined="+id(d.getRefinedDeclaration()));
                if(n instanceof Tree.AttributeDeclaration a) {
                    var v=a.getDeclarationModel(); var spec=a.getSpecifierOrInitializerExpression();
                    System.out.println(" VALUE transient="+v.isTransient()+" variable="+v.isVariable()
                        +" implemented="+v.isImplemented()+" specifier="+(spec==null?"none":spec.getNodeType()));
                    if(spec instanceof Tree.LazySpecifierExpression && (!v.isTransient()||!v.isImplemented()))
                        throw new AssertionError("Lazy property must be transient and implemented");
                }
                if(d instanceof TypeDeclaration t)for(String name:List.of("size","empty","caption","doubled")) {
                    var member=t.getMember(name,null,false);
                    if(member!=null)System.out.println(" LOOKUP "+id(t)+"."+name+"="+id(member));
                }
                super.visit(n);
            }
            @Override public void visit(Tree.MemberOrTypeExpression n) {
                System.out.println("USE "+n.getLocation()+" "+id(n.getDeclaration()));super.visit(n);
            }
            @Override public void visit(Tree.This n) {
                System.out.println("THIS "+id(n.getTypeModel().getDeclaration()));super.visit(n);
            }
        }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
        if(ok && sources.stream().anyMatch(s->s.packageName().equals("api"))) {
            var declarations=new HashMap<String,Declaration>();
            for(var u:checked.units())for(var n:u.compilationUnit().getDeclarations())
                declarations.put(n.getDeclarationModel().getQualifiedNameString(),n.getDeclarationModel());
            var iface=(TypeDeclaration)declarations.get("api::Sized");
            var zero=(TypeDeclaration)declarations.get("impl::Zero");
            var special=(TypeDeclaration)declarations.get("impl::Special");
            for(String name:List.of("empty","caption","doubled")) {
                var base=iface.getMember(name,null,false); var actual=special.getMember(name,null,false);
                if(base!=zero.getMember(name,null,false)||base==actual||actual.getRefinedDeclaration()!=base)
                    throw new AssertionError("Incorrect inherited/refined identity: "+name);
            }
            var other=(TypeDeclaration)declarations.get("other::Sized");
            if(other.getMember("empty",null,false)==iface.getMember("empty",null,false))
                throw new AssertionError("Unrelated slot merged");
            System.out.println("PASS inherited/refined/unrelated identity assertions");
        }
        Path output=root.resolve("rejected-"+args[3]);
        var result=CeylonJvmCompiler.compile(sources,
            new JvmCompileOptions(new EntryPoint(sources.stream().anyMatch(s->s.packageName().equals("app"))?"app":"","run"),output,dependencies),
            app->{throw new AssertionError("Rejected source reached emission");},
            stage->{throw new AssertionError("Rejected source reached publication");});
        result.diagnostics().forEach(System.out::println);
        if(result.successful()||!result.artifacts().isEmpty()||Files.exists(output))throw new AssertionError("Published rejection");
        if(result.diagnostics().stream().noneMatch(d->d.origin()==origin&&d.line()>0&&d.column()>0))
            throw new AssertionError("Missing located "+origin);
        if(result.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.LEXER||d.origin()==Diagnostic.Origin.PARSER
                ||ok&&d.origin()==Diagnostic.Origin.SEMANTIC))throw new AssertionError("Malformed backend fixture");
        try(var paths=Files.list(root)) {
            if(paths.anyMatch(p->p.getFileName().toString().startsWith(".fenix-staging-")))throw new AssertionError("Staging residue");
        }
        System.out.println("PASS backend "+origin+"; no emission/publication/artifacts");
    }
}
