package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.common.Backends;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;

/** Experiment-only access to the existing semantic pipeline. Never shipped. */
public class LibraryModelProbe {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]), out=Path.of(args[1]); Files.createDirectories(out);
        var language=new Module(); language.setName(List.of("ceylon","language"));
        language.setVersion("1.3.4-SNAPSHOT"); language.setLanguageModule(language); language.setAvailable(true);
        var packages=new TreeMap<String,Package>(); var units=new ArrayList<CheckedUnit>();
        var nodes=new TreeMap<String,Map<String,Integer>>();
        try(var walk=Files.walk(root)) {
            for(Path p:walk.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()) {
                if(Set.of("module.ceylon","package.ceylon").contains(p.getFileName().toString())) continue;
                String name=root.relativize(p).toString().replace('\\','/');
                String pkg=root.relativize(p.getParent()).toString().replace('\\','.').replace('/','.');
                var parsed=CeylonParserFacade.parse(name,Files.readString(p));
                if(!parsed.successful()) throw new AssertionError(parsed.diagnostics());
                var unit=new CheckedUnit(name,pkg,parsed.compilationUnit());
                LanguageBootstrap.bind(unit,packages.computeIfAbsent(pkg,n->LanguageBootstrap.newPackage(language,n)));
                unit.compilationUnit().getUnit().setSupportedBackends(args[2].equals("jvm")?Backend.Java.asSet():Backends.ANY);
                units.add(unit);
                var counts=new TreeMap<String,Integer>(); nodes.put(name,counts);
                unit.compilationUnit().visit(new Visitor(){@Override public void visitAny(Node n) {
                    counts.merge(n.getNodeType(),1,Integer::sum); super.visitAny(n);
                }}.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
            }
        }
        var rows=new ArrayList<String>(); rows.add("source\tnode_kind\tcount");
        nodes.forEach((name,counts)->counts.forEach((kind,n)->rows.add(name+"\t"+kind+"\t"+n)));
        Files.write(out.resolve("ast-features.tsv"),rows);
        boolean old=TypeCache.isEnabled();
        try {
            TypeCache.setEnabled(false);
            SemanticPipeline.declarations(units); SemanticPipeline.remaining(units);
            var diagnostics=new SemanticDiagnostics(); diagnostics.collect(units);
            System.out.println("files="+units.size()+" backend="+args[2]+" errors="+diagnostics.sorted().stream().filter(d->d.severity().toString().equals("ERROR")).count());
            for(var d:diagnostics.sorted()) if(d.severity().toString().equals("ERROR")) System.out.println(d);
            var edges=new TreeSet<String>(); edges.add("from\tto\tsymbol");
            for(var u:units) u.compilationUnit().visit(new Visitor(){
                void add(Declaration d) {
                    if(d!=null&&d.getUnit()!=null&&d.getUnit().getFullPath()!=null)
                        edges.add(u.sourceName()+"\t"+d.getUnit().getFullPath()+"\t"+d.getQualifiedNameString());
                }
                @Override public void visit(Tree.MemberOrTypeExpression n) {add(n.getDeclaration());super.visit(n);}
                @Override public void visit(Tree.SimpleType n) {add(n.getDeclarationModel());super.visit(n);}
            }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
            Files.write(out.resolve("semantic-edges.tsv"),edges);
        } finally {TypeCache.setEnabled(old);Type.resetDepth(0);}
    }
}
