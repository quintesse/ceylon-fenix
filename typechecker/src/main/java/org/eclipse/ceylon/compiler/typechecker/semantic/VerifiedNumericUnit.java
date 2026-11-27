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
            List.of("magnitude","sign","positive","negative","fractionalPart","wholePart","timesInteger","plusInteger","powerOfInteger","compare")),
        new Resource("Ordinal",2097,"ebd0df864f4f3bddad7ec6e11a4174b66d1b9beb138914c5048d7c9b4b2e608f",List.of(),List.of("successor","predecessor")),
        new Resource("Enumerable",3399,"8a1a0434750235703fa3f31eaa38cf2de24048880fbce83d3a3dd8595dac57bb",List.of("Ordinal"),List.of("neighbour","successor","predecessor","offset","offsetSign")),
        new Resource("Integral",3519,"dba18690bff58dfd931d35f24b9c3d57ee97e16311b325814fec2ff72c9632d5",List.of("Number","Enumerable"),List.of("remainder","modulo","zero","unit","divides")),
        new Resource("Exponentiable",1652,"940fa1123af8e4d954141239995c9abae0e5a4f63a4a1df77467ea659f3a4951",List.of("Numeric"),List.of("power")),
        new Resource("Binary",3363,"538bd1f4d08fcbdb6125764d0a5eea9b762ceef4b76ccc8da8dde20bd6a18025",List.of(),List.of("not","leftLogicalShift","rightLogicalShift","rightArithmeticShift","and","or","xor","get","set","clear","flip")),
        new Resource("Scalable",1763,"0f8cf8f10d461c0063ab8f67cef9cf1dba9cd34018b78bc5358e48144b9d2c2c",List.of(),List.of("scale")));
    public static final List<Resource> EXPORT_PROTOCOLS = RESOURCES.stream()
            .filter(resource -> !Set.of("Ordinal", "Enumerable").contains(resource.name())).toList();

    static void addExportRoots(Set<Declaration> roots, org.eclipse.ceylon.model.typechecker.model.Package language) {
        for (var protocol : EXPORT_PROTOCOLS)
            roots.add(Objects.requireNonNull(language.getDirectMember(protocol.name(), null, false), protocol.name()));
        for (var function : List.of("plus", "times"))
            roots.add(Objects.requireNonNull(language.getDirectMember(function, null, false), function));
    }

    private final CheckedUnit unit;
    private final Tree.InterfaceDefinition syntax;
    private final List<Tree.Declaration> owners;
    private final Set<Node> metadata;
    private VerifiedNumericUnit(CheckedUnit unit, Tree.InterfaceDefinition syntax, List<Tree.Declaration> owners, Set<Node> metadata) {
        this.unit=unit; this.syntax=syntax; this.owners=List.copyOf(owners); this.metadata=Set.copyOf(metadata);
    }
    static VerifiedNumericUnit verified(Resource resource,List<CheckedUnit> units,Module module) {
        var selected=units.stream().filter(u->u.sourceName().equals(resource.source())).toList();
        require(selected.size()==1);
        return verified(resource, selected.getFirst(), module);
    }
    public static VerifiedNumericUnit verifiedExport(Resource resource, VerifiedLanguageSourceSet.Result selection) {
        var path = "language/src/ceylon/language/" + resource.name() + ".ceylon";
        require(resource.sha256().equals(selection.sourceDigests().get(path)));
        var unit = selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit)
                .filter(candidate -> candidate.sourceName().equals(path)).findFirst().orElseThrow();
        return verified(resource, unit, unit.compilationUnit().getUnit().getPackage().getModule());
    }
    private static VerifiedNumericUnit verified(Resource resource, CheckedUnit unit, Module module) {
        var ds=unit.compilationUnit().getDeclarations();
        require(ds.size()==1 && ds.getFirst() instanceof Tree.InterfaceDefinition);
        var syntax=(Tree.InterfaceDefinition)ds.getFirst(); var model=syntax.getDeclarationModel(); var pkg=module.getPackage("ceylon.language");
        require(model==pkg.getDirectMember(resource.name(),null,false) && model.isShared());
        if(RESOURCES.indexOf(resource)>=5) return verifyProtocol(resource,unit,syntax,pkg);
        require(model.getTypeParameters().size()==1);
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
    private static VerifiedNumericUnit verifyProtocol(Resource resource, CheckedUnit unit, Tree.InterfaceDefinition syntax,
            org.eclipse.ceylon.model.typechecker.model.Package pkg) {
        var model=syntax.getDeclarationModel(); var ps=model.getTypeParameters();
        boolean pair=resource.name().equals("Exponentiable") || resource.name().equals("Scalable");
        require(ps.size()==(pair?2:1)); int self=resource.name().equals("Scalable")?1:0;
        require(model.getSelfType().getDeclaration()==ps.get(self) && model.getCaseTypes().size()==1
            && model.getCaseTypes().getFirst().getDeclaration()==ps.get(self));
        for(int i=0;i<ps.size();i++) {
            var p=ps.get(i);
            require(p.getContainer()==model && !p.isDefaulted() && !p.isTypeConstructor()
                && p.isCovariant()==(resource.name().equals("Ordinal") || resource.name().equals("Scalable") && i==1)
                && p.isContravariant()==(resource.name().equals("Scalable") && i==0) && p.getSatisfiedTypes().size()==1);
            var bound=p.getSatisfiedTypes().getFirst();
            require(bound.getVarianceOverrides().isEmpty());
            if(i==self) {
                require(p.getSelfTypedDeclaration()==model && bound.getDeclaration()==model && bound.getTypeArgumentList().size()==ps.size());
                for(int j=0;j<ps.size();j++) require(bound.getTypeArgumentList().get(j).getDeclaration()==ps.get(j));
            } else require(bound.getDeclaration()==pkg.getDirectMember("Numeric",null,false)
                && bound.getTypeArgumentList().size()==1 && bound.getTypeArgumentList().getFirst().getDeclaration()==p);
        }
        require(model.getSatisfiedTypes().size()==resource.parents().size());
        for(int i=0;i<resource.parents().size();i++) {
            var edge=model.getSatisfiedTypes().get(i);
            require(edge.getDeclaration()==pkg.getDirectMember(resource.parents().get(i),null,false)
                && edge.getVarianceOverrides().isEmpty() && edge.getTypeArgumentList().size()==1
                && edge.getTypeArgumentList().getFirst().getDeclaration()==ps.get(self));
        }
        var owners=new ArrayList<Tree.Declaration>(); owners.add(syntax);
        var body=syntax.getInterfaceBody().getStatements(); require(body.size()==resource.members().size());
        for(int i=0;i<body.size();i++) {
            require(body.get(i) instanceof Tree.Declaration); var d=(Tree.Declaration)body.get(i);
            require(d.getDeclarationModel()==model.getDirectMember(resource.members().get(i),null,false)
                && d.getDeclarationModel().getContainer()==model && d.getDeclarationModel().isShared()); owners.add(d);
        }
        if (resource.name().equals("Exponentiable")) {
            var power = (Tree.MethodDeclaration) owners.getLast();
            var method = power.getDeclarationModel();
            require(method.isFormal() && !method.isActual() && power.getSpecifierExpression() == null
                    && method.getType().getDeclaration() == ps.getFirst()
                    && method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1);
            var parameters = method.getFirstParameterList().getParameters();
            require(parameters.size() == 1);
            var exponent = parameters.getFirst();
            require(!exponent.isDefaulted() && !exponent.isSequenced()
                    && exponent.getType().getDeclaration() == ps.getLast());
        }
        if (resource.name().equals("Binary")) verifyBinary(owners, ps.getFirst(), unit.compilationUnit().getUnit());
        Set<Node> metadata=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var d:owners) if(d.getAnnotationList()!=null)
            d.getAnnotationList().visit(new Visitor(){@Override public void visitAny(Node n){metadata.add(n);super.visitAny(n);}});
        return new VerifiedNumericUnit(unit,syntax,owners,metadata);
    }

    private static void verifyBinary(List<Tree.Declaration> owners, TypeParameter self, Unit unit) {
        var integer = unit.getIntegerDeclaration();
        var bool = unit.getBooleanDeclaration();
        for (var owner : owners.subList(1, owners.size())) {
            var member = (TypedDeclaration) owner.getDeclarationModel();
            var name = member.getName();
            require(member.getType().getDeclaration() == (name.equals("get") ? bool : self) && !member.isActual());
            if (name.equals("not")) {
                require(member instanceof Value value && value.isFormal() && !value.isVariable()
                        && owner instanceof Tree.AttributeDeclaration getter && getter.getSpecifierOrInitializerExpression() == null);
                continue;
            }
            var method = (Tree.MethodDeclaration) owner;
            var function = method.getDeclarationModel();
            require(function.getTypeParameters().isEmpty() && function.getParameterLists().size() == 1);
            var parameters = function.getFirstParameterList().getParameters();
            var types = switch (name) {
                case "and", "or", "xor" -> List.of(self);
                case "set" -> List.of(integer, bool);
                default -> List.of(integer);
            };
            require(parameters.size() == types.size());
            for (int i = 0; i < parameters.size(); i++) {
                var parameter = parameters.get(i);
                require(parameter.getType().getDeclaration() == types.get(i) && !parameter.isSequenced()
                        && parameter.isDefaulted() == (name.equals("set") && i == 1));
            }
            if (name.equals("clear")) {
                require(function.isDefault());
                var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
                var set = ((ClassOrInterface) function.getContainer()).getDirectMember("set", null, false);
                require(call.getPrimary() instanceof Tree.BaseMemberExpression target && target.getDeclaration() == set
                        && call.getNamedArgumentList() == null && call.getTypeModel().getDeclaration() == self);
                var arguments = call.getPositionalArgumentList().getPositionalArguments();
                require(arguments.size() == 2
                        && arguments.getFirst() instanceof Tree.ListedArgument index
                        && index.getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                        && read.getDeclaration() == parameters.getFirst().getModel()
                        && arguments.getLast() instanceof Tree.ListedArgument bit
                        && bit.getExpression().getTerm() instanceof Tree.BaseMemberExpression falsity
                        && falsity.getDeclaration() == unit.getFalseValueDeclaration());
            } else {
                require(function.isFormal() && method.getSpecifierExpression() == null);
            }
            if (name.equals("set")) {
                var bit = (Tree.AttributeDeclaration) ((Tree.ValueParameterDeclaration)
                        method.getParameterLists().getFirst().getParameters().getLast()).getTypedDeclaration();
                require(bit.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression truth
                        && truth.getDeclaration() == unit.getTrueValueDeclaration());
            }
        }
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
