import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Read-only frontend inspection. IDs denote object identity within one check. */
public class ModelProbe {
    static final IdentityHashMap<Declaration,Integer> ids = new IdentityHashMap<>();
    static String id(Declaration d) {
        return d == null ? "null" : d.getQualifiedNameString()+"#"+ids.computeIfAbsent(d,k->ids.size());
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); boolean expected=Boolean.parseBoolean(args[1]);
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root)) {
            for(var p:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()) {
                var rel=root.relativize(p);
                String pkg=rel.getParent()==null?"":rel.getParent().toString().replace('\\','.').replace('/','.');
                sources.add(new SourceUnit(rel.toString(),pkg,Files.readString(p)));
            }
        }
        if(args.length>2 && args[2].equals("reverse")) Collections.reverse(sources);
        var result=CeylonTypechecker.check(sources);
        System.out.println("CHECK="+result.successful()+" completed="+result.analysisCompleted());
        result.diagnostics().forEach(System.out::println);
        if(result.successful()!=expected) throw new AssertionError("Unexpected checker result");
        if(!result.successful()) {
            if(result.diagnostics().stream().noneMatch(d->d.origin().toString().equals("SEMANTIC")))
                throw new AssertionError("Expected semantic failure, not malformed fixture");
            return;
        }
        for(var u:result.units()) u.compilationUnit().visit(new Visitor(){
            @Override public void visit(Tree.Declaration n) {
                Declaration d=n.getDeclarationModel();
                System.out.println("DECL "+n.getNodeType()+" "+id(d)+" formal="+d.isFormal()
                    +" default="+d.isDefault()+" actual="+d.isActual()+" refined="+id(d.getRefinedDeclaration()));
                if(d instanceof TypeDeclaration t) {
                    System.out.println(" SATISFIES "+t.getSatisfiedTypes().stream().map(x->id(x.getDeclaration())).toList());
                    for(String name:List.of("render","name","decorate","self","f","get")) {
                        var inherited=t.getInheritedMembers(name);
                        if(!inherited.isEmpty()) System.out.println(" LOOKUP "+name+" selected="+id(t.getMember(name,null,false))
                            +" inherited="+inherited.stream().map(ModelProbe::id).toList());
                    }
                }
                super.visit(n);
            }
            @Override public void visit(Tree.MemberOrTypeExpression n) {
                if(n.getDeclaration()!=null) System.out.println("USE "+n.getNodeType()+" "+n.getLocation()+" "+id(n.getDeclaration())
                    +" type="+(n.getTypeModel()==null?"null":n.getTypeModel().asString()));
                super.visit(n);
            }
            @Override public void visit(Tree.This n) {
                System.out.println("THIS "+n.getLocation()+" "+id(n.getTypeModel().getDeclaration())); super.visit(n);
            }
        }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
    }
}
