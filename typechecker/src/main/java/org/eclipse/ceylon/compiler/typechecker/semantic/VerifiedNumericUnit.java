package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Invocation-owned complete original self protocols, verified after byte-pinned parsing. */
public final class VerifiedNumericUnit {
    public record Resource(String name, int bytes, String sha256, List<String> parents, List<String> members) {
        public String source() { return LanguageBootstrap.ROOT+"ceylon/language/"+name+".ceylon"; }
    }
    public static final List<Resource> RESOURCES=List.of(
        new Resource("Summable",1936,"24db457adcf25064cdf37e0f2c4d93ace21094122efcd298f687ef5d683812d9",List.of(),List.of("plus")),
        new Resource("Invertible",1524,"d9571ac6326bc60e97fbac775a03b3bb53d6ac879616f0b7bb2b836caa189764",List.of("Summable"),List.of("negated","minus")),
        new Resource("Multiplicable",1805,"9ec1121c8d918f9fff5b8ead086355f848d78b7054df52182a2f0c99dff38067",List.of(),List.of("times")),
        new Resource("Numeric",2983,"f2f8f8cf82be1b70b2cbcc9a5446ed1526d808052e4f131fc6d8bd8b3a6074d0",List.of("Invertible","Multiplicable"),List.of("divided")),
        new Resource("Number",4108,"f3a9746b22d3e5118072ca8acbbdf5f71add75081febca3cdda329dd64c8e324",List.of("Numeric","Comparable"),
            List.of("magnitude","sign","positive","negative","fractionalPart","wholePart","timesInteger","plusInteger","powerOfInteger","compare")));
    private final CheckedUnit unit;
    private final Tree.InterfaceDefinition syntax;
    private final List<Tree.Declaration> owners;
    private final Set<Node> metadata;
    private VerifiedNumericUnit(CheckedUnit unit, Tree.InterfaceDefinition syntax, List<Tree.Declaration> owners, Set<Node> metadata) {
        this.unit=unit; this.syntax=syntax; this.owners=List.copyOf(owners); this.metadata=Set.copyOf(metadata);
    }
    static VerifiedNumericUnit verified(Resource resource,List<CheckedUnit> units,Module module) {
        var selected=units.stream().filter(u->u.sourceName().equals(resource.source())).toList();
        require(selected.size()==1); var unit=selected.getFirst(); var ds=unit.compilationUnit().getDeclarations();
        require(ds.size()==1 && ds.getFirst() instanceof Tree.InterfaceDefinition);
        var syntax=(Tree.InterfaceDefinition)ds.getFirst(); var model=syntax.getDeclarationModel(); var pkg=module.getPackage("ceylon.language");
        require(model==pkg.getDirectMember(resource.name(),null,false) && model.isShared() && model.getTypeParameters().size()==1);
        var t=model.getTypeParameters().getFirst();
        require(t.getContainer()==model && !t.isCovariant() && !t.isContravariant() && !t.isDefaulted()
            && t.getSelfTypedDeclaration()==model && model.getSelfType().getDeclaration()==t
            && model.getCaseTypes().size()==1 && model.getCaseTypes().getFirst().getDeclaration()==t
            && t.getSatisfiedTypes().size()==1);
        var bound=t.getSatisfiedTypes().getFirst();
        require(bound.getDeclaration()==model && bound.getVarianceOverrides().isEmpty()
            && bound.getTypeArgumentList().size()==1 && bound.getTypeArgumentList().getFirst().getDeclaration()==t);
        require(model.getSatisfiedTypes().size()==resource.parents().size());
        for(int i=0;i<resource.parents().size();i++) {
            var edge=model.getSatisfiedTypes().get(i);
            require(edge.getDeclaration()==pkg.getDirectMember(resource.parents().get(i),null,false)
                && edge.getVarianceOverrides().isEmpty() && edge.getTypeArgumentList().size()==1
                && edge.getTypeArgumentList().getFirst().getDeclaration()==t);
        }
        var owners=new ArrayList<Tree.Declaration>(); owners.add(syntax);
        var body=syntax.getInterfaceBody().getStatements(); require(body.size()==resource.members().size());
        for(int i=0;i<body.size();i++) {
            require(body.get(i) instanceof Tree.Declaration); var d=(Tree.Declaration)body.get(i); var m=d.getDeclarationModel();
            require(m==model.getDirectMember(resource.members().get(i),null,false) && m.getContainer()==model && m.isShared());
            if(resource.name().equals("Number")) {
                verifyNumberMember(d,t,pkg);
                owners.add(d);
                continue;
            }
            require(((TypedDeclaration)m).getType().getDeclaration()==t);
            if(m instanceof Function f) {
                require(f.getTypeParameters().isEmpty() && f.getParameterLists().size()==1 && f.getFirstParameterList().getParameters().size()==1);
                var p=f.getFirstParameterList().getParameters().getFirst();
                require(!p.isDefaulted() && !p.isSequenced() && p.getType().getDeclaration()==t);
                var method=(Tree.MethodDeclaration)d;
                if(resource.name().equals("Invertible")) {
                    require(f.isDefault() && method.getSpecifierExpression().getExpression().getTerm() instanceof Tree.SumOp);
                    var sum=(Tree.SumOp)method.getSpecifierExpression().getExpression().getTerm();
                    require(sum.getLeftTerm() instanceof Tree.This && sum.getLeftTerm().getTypeModel().getDeclaration()==model
                        && sum.getRightTerm() instanceof Tree.NegativeOp && sum.getTypeModel().getDeclaration()==t);
                    var neg=(Tree.NegativeOp)sum.getRightTerm();
                    require(neg.getTerm() instanceof Tree.BaseMemberExpression read && read.getDeclaration()==p.getModel()
                        && neg.getTypeModel().getDeclaration()==t);
                } else require(f.isFormal() && method.getSpecifierExpression()==null);
            } else require(m instanceof Value v && v.isFormal() && !v.isVariable()
                && ((Tree.AttributeDeclaration)d).getSpecifierOrInitializerExpression()==null);
            owners.add(d);
        }
        Set<Node> metadata=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var owner:owners) {
            var annotations=owner.getAnnotationList(); require(annotations!=null && annotations.getAnonymousAnnotation()!=null);
            for(var annotation:annotations.getAnnotations()) {
                require(annotation.getPrimary() instanceof Tree.BaseMemberExpression a
                    && a.getDeclaration()==unit.compilationUnit().getUnit().getLanguageModuleDeclaration(a.getDeclaration().getName()));
            }
            annotations.visit(new Visitor(){ @Override public void visitAny(Node n){metadata.add(n);super.visitAny(n);} });
        }
        return new VerifiedNumericUnit(unit,syntax,owners,metadata);
    }
    private static void verifyNumberMember(Tree.Declaration d, TypeParameter t, org.eclipse.ceylon.model.typechecker.model.Package pkg) {
        var m=(TypedDeclaration)d.getDeclarationModel(); var name=m.getName();
        var result=switch(name) { case "positive","negative" -> pkg.getDirectMember("Boolean",null,false);
            case "sign" -> pkg.getDirectMember("Integer",null,false); case "compare" -> pkg.getDirectMember("Comparison",null,false); default -> t; };
        require(m.getType().getDeclaration()==result && m.isActual()==name.equals("compare"));
        if(m instanceof Function f) {
            require(f.getTypeParameters().isEmpty() && f.getParameterLists().size()==1 && f.getFirstParameterList().getParameters().size()==1);
            var p=f.getFirstParameterList().getParameters().getFirst();
            require(!p.isDefaulted() && !p.isSequenced() && p.getType().getDeclaration()==(name.equals("compare") ? t : pkg.getDirectMember("Integer",null,false)));
            var method=(Tree.MethodDeclaration)d;
            if(name.equals("compare")) {
                require(f.isDefault() && f.getRefinedDeclaration()==((TypeDeclaration)pkg.getDirectMember("Comparable",null,false)).getDirectMember("compare",null,false)
                    && method.getSpecifierExpression().getExpression().getTerm() instanceof Tree.LetExpression);
            } else require(f.isFormal() && method.getSpecifierExpression()==null);
        } else {
            var v=(Value)m; var expression=((Tree.AttributeDeclaration)d).getSpecifierOrInitializerExpression();
            require(!v.isVariable());
            if(name.equals("magnitude")) require(v.isDefault() && expression.getExpression().getTerm() instanceof Tree.DefaultOp);
            else if(name.equals("sign")) require(v.isDefault() && expression.getExpression().getTerm() instanceof Tree.IfExpression);
            else require(v.isFormal() && expression==null);
        }
    }
    private static void require(boolean condition) { if(!condition) throw new IllegalStateException("Unexpected pinned Numeric hierarchy model"); }
    public CheckedUnit unit(){return unit;}
    public org.eclipse.ceylon.model.typechecker.model.Interface declaration(){return syntax.getDeclarationModel();}
    public List<Tree.Declaration> metadataOwners(){return owners;}
    public Set<Node> metadata(){return metadata;}
    public boolean owns(Declaration d){return owners.stream().anyMatch(o->o.getDeclarationModel()==d);}
}
